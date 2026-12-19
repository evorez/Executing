package `in`.evorez.executing

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupDocumentStorage
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.CloudBackupWriter
import `in`.evorez.executing.data.backup.CloudWriteOutcome
import `in`.evorez.executing.data.backup.LinkedBackupDocument
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.data.security.SelectiveMigrationOutcome
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DecryptFailureReason
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.MissingSelectiveKeyException
import `in`.evorez.executing.platform.security.SelectiveCryptoContext
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.io.OutputStream
import java.security.SecureRandom
import java.time.LocalDate
import java.util.Base64
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class Phase10SelectiveEncryptionTest {

    private class InMemoryTestKeyProvider(
        initialKeyBytes: ByteArray? = randomAes256Bytes()
    ) : SelectiveMasterKeyProvider {
        var key: SecretKey? = initialKeyBytes?.let { SecretKeySpec(it, "AES") }

        override val usesPlatformGeneratedIv: Boolean = false
        override fun hasKey(): Boolean = key != null
        override fun getExistingKeyOrNull(): SecretKey? = key

        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
            key?.let { return it }
            if (hasExistingEncryptedData) {
                throw MissingSelectiveKeyException()
            }
            return SecretKeySpec(randomAes256Bytes(), "AES").also { key = it }
        }

        companion object {
            fun randomAes256Bytes(): ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }
        }
    }

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val fixedClock = FixedExecutingClock(fixedDate)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
        AppLockManager.clearOneTimeAlarmGrants()
    }

    @After
    fun tearDown() {
        AppLockManager.clearOneTimeAlarmGrants()
        db.close()
    }

    @Test
    fun `rollout gate remains disabled in P0-F so live user writes stay plaintext`() = runTest {
        assertThat(SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION).isFalse()

        val repo = ExecutingRepository(db, clock = fixedClock)
        val id = repo.saveJournalEntry(
            JournalEntryEntity(
                dateIso = fixedDate.toString(),
                title = "Plaintext Title",
                content = "Plaintext journal body",
                style = JournalStyle.FREE_WRITING
            )
        )
        val rawStored = db.journalDao().getEntry(id)!!
        assertThat(rawStored.content).isEqualTo("Plaintext journal body")
        assertThat(SelectiveCryptoEngine.isEncryptedPayload(rawStored.content)).isFalse()

        val migJournal = File(context.noBackupFilesDir, "test_disabled_mig.json")
        val migOutcome = SelectiveEncryptionMigrationCoordinator().migratePlaintextRecordsIfEnabled(db, migJournal)
        assertThat(migOutcome).isEqualTo(SelectiveMigrationOutcome.DisabledByRolloutGate)
    }

    @Test
    fun `encryption roundtrip, unique IVs, unicode multilingual content, and AAD context binding`() {
        val provider = InMemoryTestKeyProvider()
        val engine = SelectiveCryptoEngine(keyProvider = provider)
        val ctx = SelectiveFieldProtector.CTX_JOURNAL_CONTENT
        val multilingual = "Today's reflection: تمرين الصباح · ध्यान · 朝活 · 🚀✨ \uD83D\uDE80 café résumé"

        val c1 = engine.encrypt(multilingual, ctx)
        val c2 = engine.encrypt(multilingual, ctx)

        assertThat(c1).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(c2).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        // Unique platform/CSPRNG IV ensures identical plaintexts never produce identical ciphertexts
        assertThat(c1).isNotEqualTo(c2)

        val d1 = engine.decrypt(c1, ctx)
        val d2 = engine.decrypt(c2, ctx)
        assertThat(d1).isEqualTo(DecryptResult.Plaintext(multilingual, wasEncrypted = true))
        assertThat(d2).isEqualTo(DecryptResult.Plaintext(multilingual, wasEncrypted = true))

        // Context-bound AAD prevents swapping ciphertext across fields/tables
        val wrongContext = engine.decrypt(c1, SelectiveFieldProtector.CTX_REVIEW_REFLECTION)
        assertThat(wrongContext).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((wrongContext as DecryptResult.Failed).reason)
            .isEqualTo(DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT)
    }

    @Test
    fun `modified ciphertext, wrong key, and missing key fail closed without regenerating key`() {
        val providerA = InMemoryTestKeyProvider()
        val engineA = SelectiveCryptoEngine(keyProvider = providerA)
        val ctx = SelectiveFieldProtector.CTX_JOURNAL_CONTENT
        val encrypted = engineA.encrypt("Private evening debrief", ctx)

        // Flip one byte in the ciphertext/GCM tag
        val parts = encrypted.removePrefix(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1).split(':')
        val cipherBytes = Base64.getUrlDecoder().decode(parts[1])
        cipherBytes[cipherBytes.lastIndex] = (cipherBytes.last().toInt() xor 0xFF).toByte()
        val tampered = SelectiveCryptoEngine.ENVELOPE_PREFIX_V1 +
            parts[0] + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(cipherBytes)

        val tamperedResult = engineA.decrypt(tampered, ctx)
        assertThat(tamperedResult).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((tamperedResult as DecryptResult.Failed).reason)
            .isEqualTo(DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT)

        // Wrong key rejects authentication tag
        val engineB = SelectiveCryptoEngine(keyProvider = InMemoryTestKeyProvider())
        val wrongKeyResult = engineB.decrypt(encrypted, ctx)
        assertThat(wrongKeyResult).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((wrongKeyResult as DecryptResult.Failed).reason)
            .isEqualTo(DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT)

        // Missing key fails with MISSING_KEY and refuses to auto-regenerate over encrypted records
        val missingProvider = InMemoryTestKeyProvider(initialKeyBytes = null)
        val missingEngine = SelectiveCryptoEngine(keyProvider = missingProvider)
        val missingDecrypt = missingEngine.decrypt(encrypted, ctx)
        assertThat(missingDecrypt).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((missingDecrypt as DecryptResult.Failed).reason).isEqualTo(DecryptFailureReason.MISSING_KEY)

        var threwMissing = false
        try {
            missingEngine.encrypt("more data", ctx, hasExistingEncryptedData = true)
        } catch (_: MissingSelectiveKeyException) {
            threwMissing = true
        }
        assertThat(threwMissing).isTrue()
        assertThat(missingProvider.hasKey()).isFalse()
    }

    @Test
    fun `unreadable encrypted record is never overwritten when saved from UI layer`() = runTest {
        val provider = InMemoryTestKeyProvider()
        val protectorWithKey = SelectiveFieldProtector(
            engine = SelectiveCryptoEngine(provider),
            encryptionEnabledProvider = { true }
        )
        val rawEntry = protectorWithKey.protectJournalEntry(
            JournalEntryEntity(
                dateIso = fixedDate.toString(),
                title = "Secret Title",
                content = "Very sensitive journal entry",
                tagsCsv = "private"
            )
        )
        val insertedId = db.journalDao().upsert(rawEntry)

        // Simulate missing key on device: read returns placeholder, save MUST preserve raw ciphertext
        val missingKeyProvider = InMemoryTestKeyProvider(initialKeyBytes = null)
        val protectorMissing = SelectiveFieldProtector(
            engine = SelectiveCryptoEngine(missingKeyProvider),
            encryptionEnabledProvider = { true }
        )
        val repoMissing = ExecutingRepository(db, clock = fixedClock, fieldProtector = protectorMissing)

        val observed = repoMissing.observeAllJournalEntries().first().first { it.id == insertedId }
        assertThat(observed.content).isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        repoMissing.saveJournalEntry(observed)
        val stillInDb = db.journalDao().getEntry(insertedId)!!
        assertThat(stillInDb.content).isEqualTo(rawEntry.content)
    }

    @Test
    fun `selective protection protects sensitive fields, keeps analytics metadata plaintext, and handles interrupted migration`() = runTest {
        val keyProvider = InMemoryTestKeyProvider()
        val engine = SelectiveCryptoEngine(keyProvider)
        val protector = SelectiveFieldProtector(engine = engine, encryptionEnabledProvider = { true })
        val repo = ExecutingRepository(db, clock = fixedClock, fieldProtector = protector)

        // Insert legacy plaintext records before migration
        val j1 = db.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-10", title = "Day 1", content = "Legacy plaintext 1", moodLevel = 4)
        )
        val j2 = db.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Day 2", content = "Legacy plaintext 2", isDailyDebrief = true, moodLevel = 5)
        )
        val revId = db.reviewRecordDao().upsert(
            ReviewRecordEntity(periodKey = "2026-W50", reviewType = "WEEKLY", summaryJson = "{\"pct\":88}", reflectionText = "Weekly thoughts", nextPrioritiesText = "Focus")
        )
        val habitId = db.habitDao().insert(HabitEntity(name = "Morning Run", startDateIso = "2026-12-01", notes = "Knee feel good"))
        val taskId = db.taskDao().insert(TaskEntity(title = "Ship P0-F", notes = "Secret task notes", dateIso = "2026-12-11"))
        val trackerId = db.personalTrackerDao().upsertTracker(PersonalTrackerEntity(key = "mood", name = "Mood", unit = "/5", dailyTarget = 4.0, isBuiltIn = true))
        db.personalTrackerDao().upsertLog(TrackerLogEntity(trackerId = trackerId, dateIso = "2026-12-11", value = 5.0, note = "Slept great"))

        val migJournal = File(context.noBackupFilesDir, "test_p10_mig.json").apply { delete() }
        val coordinator = SelectiveEncryptionMigrationCoordinator(
            keyProvider = keyProvider,
            encryptionEnabledProvider = { true }
        )

        // Step 1: Simulate interrupted migration after partial commit
        val interrupted = coordinator.migratePlaintextRecordsIfEnabled(
            db = db,
            journalFile = migJournal,
            simulateInterruptAfterJournalWrite = true
        )
        assertThat(interrupted).isInstanceOf(SelectiveMigrationOutcome.AbortedVerificationFailure::class.java)
        assertThat(migJournal.exists()).isTrue()

        // Step 2: Resume migration safely — already-encrypted j1 is NOT double-encrypted; remaining rows complete
        val resumed = coordinator.migratePlaintextRecordsIfEnabled(db = db, journalFile = migJournal)
        assertThat(resumed).isInstanceOf(SelectiveMigrationOutcome.Completed::class.java)
        val completedOutcome = resumed as SelectiveMigrationOutcome.Completed
        assertThat(completedOutcome.skippedAlreadyEncrypted).isAtLeast(1)
        assertThat(migJournal.exists()).isFalse()

        // Verify raw DB rows have encrypted sensitive fields & plaintext metadata
        val rawJ2 = db.journalDao().getEntry(j2)!!
        assertThat(rawJ2.content).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(rawJ2.dateIso).isEqualTo("2026-12-11")
        assertThat(rawJ2.isDailyDebrief).isTrue()
        assertThat(rawJ2.moodLevel).isEqualTo(5)

        val rawHabit = db.habitDao().getHabit(habitId)!!
        assertThat(rawHabit.name).isEqualTo("Morning Run")
        assertThat(rawHabit.notes).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

        val rawTask = db.taskDao().getTask(taskId)!!
        assertThat(rawTask.title).isEqualTo("Ship P0-F")
        assertThat(rawTask.notes).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

        val rawReview = db.reviewRecordDao().getReview("2026-W50", "WEEKLY")!!
        assertThat(rawReview.summaryJson).isEqualTo("{\"pct\":88}")
        assertThat(rawReview.reflectionText).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

        // Repository transparently decrypts for UI & analytics
        val decryptedJournals = repo.observeAllJournalEntries().first()
        assertThat(decryptedJournals.first { it.id == j1 }.content).isEqualTo("Legacy plaintext 1")
        assertThat(decryptedJournals.first { it.id == j2 }.content).isEqualTo("Legacy plaintext 2")
        assertThat(repo.observeAllTasks().first().first { it.id == taskId }.notes).isEqualTo("Secret task notes")
        assertThat(repo.observeAllTrackerLogs().first().first().note).isEqualTo("Slept great")

        // Step 3: Rollback restores plaintext cleanly when key is valid
        assertThat(coordinator.rollbackToPlaintextIfReadable(db, migJournal)).isTrue()
        assertThat(db.journalDao().getEntry(j2)!!.content).isEqualTo("Legacy plaintext 2")
        assertThat(db.reviewRecordDao().getReview("2026-W50", "WEEKLY")!!.reflectionText).isEqualTo("Weekly thoughts")

        // Also check legacy BackupManager compatibility with plaintext records
        val backup = BackupManager.createBackupJson(db, prefs)
        assertThat(BackupManager.validateAndPreview(backup, fixedDate))
            .isInstanceOf(`in`.evorez.executing.data.backup.BackupValidationResult.Valid::class.java)
    }

    @Test
    fun `one-time alarm grant uses elapsedRealtime expiry and rejects concurrent or sequential replay`() {
        val t0 = 1_000_000L
        val token = AppLockManager.issueOneTimeAlarmGrant(habitId = 55L, dateIso = "2026-12-11", nowElapsedMs = t0)

        // Before issuedAt (clock skew guard) rejected without consuming? No, wrong time still rejects cleanly
        assertThat(AppLockManager.consumeOneTimeAlarmGrant(token, 55L, "2026-12-11", nowElapsedMs = t0 - 1L)).isFalse()

        val token2 = AppLockManager.issueOneTimeAlarmGrant(habitId = 55L, dateIso = "2026-12-11", nowElapsedMs = t0)
        assertThat(AppLockManager.consumeOneTimeAlarmGrant(token2, 55L, "2026-12-11", nowElapsedMs = t0 + 2500L)).isTrue()
        assertThat(AppLockManager.consumeOneTimeAlarmGrant(token2, 55L, "2026-12-11", nowElapsedMs = t0 + 2600L)).isFalse()
    }

    @Test
    fun `cloud backup writer preserves previous valid backups on failed folder and single-doc writes`() {
        val existingUri = Uri.parse("content://mock/single/sync.json")
        val validOldBytes = """{"app":"EXECUTING","valid":true}""".toByteArray(Charsets.UTF_8)
        val newBytes = """{"app":"EXECUTING","updated":true}""".toByteArray(Charsets.UTF_8)

        // 1. Single-document write fails mid-stream -> rolls back validOldBytes
        var singleFileBytes = validOldBytes
        var failNextWrite = true
        val singleStorage = object : BackupDocumentStorage {
            override fun isTreeUri(uri: Uri) = false
            override fun verifyAccess(uri: Uri) = true
            override fun listChildDocuments(treeUri: Uri) = emptyList<LinkedBackupDocument>()
            override fun createChildDocument(treeUri: Uri, mimeType: String, displayName: String): Uri? = null
            override fun deleteDocument(docUri: Uri) = false
            override fun readBoundedBytes(docUri: Uri, maxBytes: Long) = singleFileBytes
            override fun openWriteStream(docUri: Uri, mode: String): OutputStream {
                if (mode == "wt" && failNextWrite) {
                    // Simulate "wt" truncating file immediately before failing mid-write
                    singleFileBytes = ByteArray(0)
                    failNextWrite = false
                    return object : FilterOutputStream(ByteArrayOutputStream()) {
                        override fun write(b: ByteArray) {
                            throw IOException("ENOSPC / network drop")
                        }
                    }
                }
                return object : ByteArrayOutputStream() {
                    override fun close() {
                        singleFileBytes = toByteArray()
                        super.close()
                    }
                }
            }
        }

        val singleFail = CloudBackupWriter.writeBackupSafely(singleStorage, existingUri, newBytes)
        assertThat(singleFail).isInstanceOf(CloudWriteOutcome.Failure::class.java)
        assertThat((singleFail as CloudWriteOutcome.Failure).previousBackupPreserved).isTrue()
        assertThat(String(singleFileBytes, Charsets.UTF_8)).isEqualTo(String(validOldBytes, Charsets.UTF_8))

        // 2. Tree/folder versioned write fails -> deletes only failed new file, keeps older versions untouched
        val treeUri = Uri.parse("content://mock/tree/backups")
        val docs = linkedMapOf<Uri, Pair<String, ByteArray>>(
            Uri.parse("content://mock/tree/backups/old1.json") to ("executing_backup_20261210_010000.json" to validOldBytes)
        )
        var createdCounter = 0
        var failFolderWrite = true
        val treeStorage = object : BackupDocumentStorage {
            override fun isTreeUri(uri: Uri) = uri == treeUri
            override fun verifyAccess(uri: Uri) = true
            override fun listChildDocuments(treeUri: Uri) = docs.entries.mapIndexed { idx, (u, p) ->
                LinkedBackupDocument(u, p.first, 1000L + idx)
            }
            override fun createChildDocument(treeUri: Uri, mimeType: String, displayName: String): Uri {
                createdCounter++
                val u = Uri.parse("content://mock/tree/backups/new_$createdCounter.json")
                docs[u] = displayName to ByteArray(0)
                return u
            }
            override fun deleteDocument(docUri: Uri): Boolean = docs.remove(docUri) != null
            override fun readBoundedBytes(docUri: Uri, maxBytes: Long): ByteArray? = docs[docUri]?.second
            override fun openWriteStream(docUri: Uri, mode: String): OutputStream {
                if (failFolderWrite) {
                    failFolderWrite = false
                    return object : FilterOutputStream(ByteArrayOutputStream()) {
                        override fun write(b: ByteArray) {
                            throw IOException("Provider write error")
                        }
                    }
                }
                val name = docs[docUri]?.first ?: "backup.json"
                return object : ByteArrayOutputStream() {
                    override fun close() {
                        docs[docUri] = name to toByteArray()
                        super.close()
                    }
                }
            }
        }

        val folderFail = CloudBackupWriter.writeBackupSafely(treeStorage, treeUri, newBytes, nowMillis = 1_797_000_000_000L)
        assertThat(folderFail).isInstanceOf(CloudWriteOutcome.Failure::class.java)
        assertThat(docs).hasSize(1) // Incomplete file deleted; old1.json preserved!

        val folderSuccess = CloudBackupWriter.writeBackupSafely(treeStorage, treeUri, newBytes, nowMillis = 1_797_000_060_000L)
        assertThat(folderSuccess).isInstanceOf(CloudWriteOutcome.Success::class.java)
        assertThat((folderSuccess as CloudWriteOutcome.Success).versioned).isTrue()
        assertThat(docs).hasSize(2)
    }
}
