package `in`.evorez.executing

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupCoordinator
import `in`.evorez.executing.data.cloud.CloudBackupCredentialStore
import `in`.evorez.executing.data.cloud.CloudBackupOutcome
import `in`.evorez.executing.data.cloud.CloudBackupRemoteStorage
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.cloud.CloudBackupUploadMetadata
import `in`.evorez.executing.data.cloud.CloudDiscoveryOutcome
import `in`.evorez.executing.data.cloud.CloudRestoreOutcome
import `in`.evorez.executing.data.cloud.GoogleAuthConfig
import `in`.evorez.executing.data.cloud.GoogleIdJwtDecoder
import `in`.evorez.executing.data.cloud.RemoteCloudError
import `in`.evorez.executing.data.cloud.RemoteCloudResult
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.AccountLinkConflictKind
import `in`.evorez.executing.domain.engine.AccountSwitchIsolationRequirement
import `in`.evorez.executing.domain.engine.AuthStartupPolicy
import `in`.evorez.executing.domain.engine.StartupDestination
import `in`.evorez.executing.domain.model.CloudAccountExtensionSettings
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class P21GoogleAuthAndCloudBackupTest {

    private class InMemoryKeyProvider : SelectiveMasterKeyProvider {
        private val key: SecretKey = SecretKeySpec(ByteArray(32).also { SecureRandom().nextBytes(it) }, "AES")
        override val usesPlatformGeneratedIv: Boolean = false
        override fun hasKey(): Boolean = true
        override fun getExistingKeyOrNull(): SecretKey = key
        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey = key
    }

    private class FakeCloudBackupRemoteStorage : CloudBackupRemoteStorage {
        data class StoredFile(
            val summary: CloudBackupGenerationSummary,
            val bytes: ByteArray
        )

        private var seq = 1
        val files = linkedMapOf<String, StoredFile>()
        var listError: RemoteCloudError? = null
        var uploadError: RemoteCloudError? = null
        var downloadError: RemoteCloudError? = null
        var uploadCount = 0

        override suspend fun listBackups(
            accessToken: String,
            accountKey: String
        ): RemoteCloudResult<List<CloudBackupGenerationSummary>> {
            listError?.let { return RemoteCloudResult.Failure(it) }
            val matching = files.values
                .map { it.summary }
                .filter { it.accountKey == accountKey }
                .sortedByDescending { it.displayTimestampMillis }
            return RemoteCloudResult.Success(matching)
        }

        override suspend fun uploadBackup(
            accessToken: String,
            fileName: String,
            mimeType: String,
            payloadBytes: ByteArray,
            metadata: CloudBackupUploadMetadata
        ): RemoteCloudResult<CloudBackupGenerationSummary> {
            uploadError?.let { return RemoteCloudResult.Failure(it) }
            uploadCount++
            val id = "drive_file_${seq++}"
            val summary = CloudBackupGenerationSummary(
                fileId = id,
                fileName = fileName,
                exportedAtMillis = metadata.exportedAtMillis,
                modifiedAtMillis = metadata.exportedAtMillis,
                sizeBytes = payloadBytes.size.toLong(),
                encryptionMode = metadata.encryptionMode,
                schemaVersion = metadata.schemaVersion,
                sha256Hex = metadata.sha256Hex,
                md5Checksum = CloudBackupCoordinator.md5Hex(payloadBytes),
                habitCount = metadata.habitCount,
                journalCount = metadata.journalCount,
                voiceAttachmentCount = metadata.voiceAttachmentCount,
                deviceLabel = metadata.deviceLabel,
                accountKey = metadata.accountKey
            )
            files[id] = StoredFile(summary, payloadBytes)
            return RemoteCloudResult.Success(summary)
        }

        override suspend fun downloadBackup(
            accessToken: String,
            fileId: String,
            maxBytes: Long
        ): RemoteCloudResult<ByteArray> {
            downloadError?.let { return RemoteCloudResult.Failure(it) }
            val stored = files[fileId] ?: return RemoteCloudResult.Failure(RemoteCloudError.NotFound())
            return RemoteCloudResult.Success(stored.bytes)
        }

        override suspend fun deleteBackup(
            accessToken: String,
            fileId: String
        ): RemoteCloudResult<Unit> {
            files.remove(fileId)
            return RemoteCloudResult.Success(Unit)
        }
    }

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private lateinit var remote: FakeCloudBackupRemoteStorage

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
        remote = FakeCloudBackupRemoteStorage()
        CloudBackupCredentialStore.clearAll(context)
    }

    @After
    fun tearDown() {
        db.close()
        CloudBackupCredentialStore.clearAll(context)
    }

    @Test
    fun `1 first authentication routes fresh install to AUTH_GATE and signed-in to ONBOARDING`() {
        val fresh = AppSettings(onboardingCompleted = false)
        assertThat(AuthStartupPolicy.resolveStartupDestination(fresh, hasPopulatedLocalData = false))
            .isEqualTo(StartupDestination.AUTH_GATE)

        val signedInFresh = fresh.copy(
            cloudAccountV1 = CloudAccountExtensionSettings(
                signedInAccountKey = "acct_123",
                signedInEmail = "user@example.com"
            )
        )
        assertThat(AuthStartupPolicy.resolveStartupDestination(signedInFresh, hasPopulatedLocalData = false))
            .isEqualTo(StartupDestination.ONBOARDING)
    }

    @Test
    fun `2 returning account restoration restores Mode A backup into empty install and skips onboarding`() = runTest {
        val acct = "acct_returning_01"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Deep Work", startDateIso = "2026-12-11"))
        db.journalDao().upsert(JournalEntryEntity(id = 1L, dateIso = "2026-12-11", title = "Day 1", content = "Focused", style = JournalStyle.FREE_WRITING))
        prefs.replaceAll(
            AppSettings(
                onboardingCompleted = true,
                cloudAccountV1 = CloudAccountExtensionSettings(
                    signedInAccountKey = acct,
                    signedInEmail = "alice@example.com",
                    driveAuthorized = true
                )
            )
        )

        val up = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok_1",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD,
            context = context
        )
        assertThat(up).isInstanceOf(CloudBackupOutcome.Uploaded::class.java)

        // Wipe local device to simulate fresh reinstall
        BackupManager.clearAllUserData(db, prefs, context = context, preserveCloudAccount = true)
        assertThat(BackupManager.hasPopulatedDatabase(db)).isFalse()

        val discovery = CloudBackupCoordinator.discoverBackups("tok_1", acct, remote) as CloudDiscoveryOutcome.Found
        val decision = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = false,
            discoverySucceeded = true,
            remoteBackups = discovery.generations,
            isFreshInstallFlow = true
        )
        assertThat(decision).isEqualTo(AccountLinkConflictKind.AUTO_RESTORE_EMPTY_LOCAL)

        val restore = CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok_1",
            generation = discovery.generations.first(),
            context = context,
            journalCryptoEngine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        )
        assertThat(restore).isInstanceOf(CloudRestoreOutcome.Success::class.java)
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Deep Work")
        assertThat(db.journalDao().getAllEntries().map { it.title }).containsExactly("Day 1")
        assertThat(prefs.getSnapshot().onboardingCompleted).isTrue()
    }

    @Test
    fun `3 empty installation protection never overwrites remote backup with empty DB`() = runTest {
        val acct = "acct_empty_guard"
        assertThat(BackupManager.hasPopulatedDatabase(db)).isFalse()

        val outcome = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD
        )
        assertThat(outcome).isEqualTo(CloudBackupOutcome.BlockedEmptyDatabase)
        assertThat(remote.files).isEmpty()
    }

    @Test
    fun `4 existing populated database never gets overwritten and upgrading user is never locked out`() {
        val upgradingUnsigned = AppSettings(
            onboardingCompleted = false,
            cloudAccountV1 = CloudAccountExtensionSettings()
        )
        assertThat(AuthStartupPolicy.resolveStartupDestination(upgradingUnsigned, hasPopulatedLocalData = true))
            .isEqualTo(StartupDestination.HOME)

        val existingGen = CloudBackupGenerationSummary(fileId = "f1", fileName = "b1.json", accountKey = "acct")
        val decision = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = true,
            discoverySucceeded = true,
            remoteBackups = listOf(existingGen),
            isFreshInstallFlow = false
        )
        assertThat(decision).isEqualTo(AccountLinkConflictKind.RESOLVE_LOCAL_VS_CLOUD_CONFLICT)

        val noRemoteDecision = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = true,
            discoverySucceeded = true,
            remoteBackups = emptyList(),
            isFreshInstallFlow = false
        )
        assertThat(noRemoteDecision).isEqualTo(AccountLinkConflictKind.CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD)
    }

    @Test
    fun `5 wrong backup password fails Mode B restore safely without touching local data`() = runTest {
        val acct = "acct_enc"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Original Habit", startDateIso = "2026-12-11"))
        prefs.replaceAll(AppSettings(onboardingCompleted = true))

        val up = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
            passwordChars = "correct-passphrase".toCharArray()
        ) as CloudBackupOutcome.Uploaded

        // Replace local habit with different data and attempt restore with wrong password
        db.habitDao().insert(HabitEntity(id = 2L, name = "Local Unsaved Habit", startDateIso = "2026-12-11"))
        val res = CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            generation = up.generation,
            passwordChars = "wrong-passphrase".toCharArray(),
            journalCryptoEngine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        )
        assertThat(res).isInstanceOf(CloudRestoreOutcome.WrongPassword::class.java)
        assertThat(db.habitDao().getAllHabits().map { it.name })
            .containsExactly("Original Habit", "Local Unsaved Habit")
    }

    @Test
    fun `6 corrupted cloud backup fails checksum verification safely without touching local data`() = runTest {
        val acct = "acct_corrupt"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Safe Habit", startDateIso = "2026-12-11"))
        val up = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD
        ) as CloudBackupOutcome.Uploaded

        // Corrupt stored bytes in Drive
        val stored = remote.files[up.generation.fileId]!!
        remote.files[up.generation.fileId] = stored.copy(bytes = "CORRUPTED_BYTES".toByteArray())

        val res = CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            generation = up.generation,
            journalCryptoEngine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        )
        assertThat(res).isInstanceOf(CloudRestoreOutcome.Corrupted::class.java)
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Safe Habit")
    }

    @Test
    fun `7 interrupted restoration recovers cleanly via PendingRestoreJournal`() = runTest {
        db.habitDao().insert(HabitEntity(id = 1L, name = "Pre-Restore Habit", startDateIso = "2026-12-11"))
        prefs.replaceAll(AppSettings(onboardingCompleted = true))

        val incomingDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            incomingDb.habitDao().insert(HabitEntity(id = 1L, name = "Incoming Cloud Habit", startDateIso = "2026-12-11"))
            val snapshotJson = BackupManager.createBackupJson(incomingDb, prefs)
            val journalFile = File(context.noBackupFilesDir, "test_p21_restore_journal.json")
            if (journalFile.exists()) journalFile.delete()

            val engine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())

            // Simulate crash between DB commit and DataStore prefs replacement
            val simulated = BackupManager.restoreFromJson(
                rawJson = snapshotJson,
                db = db,
                prefs = prefs,
                journalFile = journalFile,
                journalCryptoEngine = engine,
                onAfterDbCommit = { throw RuntimeException("Simulated process death before prefs commit") }
            )
            assertThat(simulated.isFailure).isTrue()
            assertThat(journalFile.exists()).isTrue()

            val recovered = BackupManager.recoverPendingRestoreIfNeeded(
                db = db,
                prefs = prefs,
                journalFile = journalFile,
                journalCryptoEngine = engine
            )
            assertThat(recovered).isTrue()
            assertThat(journalFile.exists()).isFalse()
            assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Pre-Restore Habit")
        } finally {
            incomingDb.close()
        }
    }

    @Test
    fun `8 account switching isolation detects different account and clears previous wrapped password`() {
        val reqSame = AuthStartupPolicy.checkAccountSwitchIsolation("acct_A", "acct_A")
        assertThat(reqSame).isEqualTo(AccountSwitchIsolationRequirement.SAME_ACCOUNT)

        val reqDiff = AuthStartupPolicy.checkAccountSwitchIsolation("acct_A", "acct_B")
        assertThat(reqDiff).isEqualTo(AccountSwitchIsolationRequirement.DIFFERENT_ACCOUNT_REQUIRES_ISOLATION)

        val engine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        CloudBackupCredentialStore.saveWrappedPassword(context, "acct_A", "secretA".toCharArray(), engine)
        assertThat(CloudBackupCredentialStore.hasWrappedPassword(context, "acct_A")).isTrue()

        CloudBackupCredentialStore.clearForAccount(context, "acct_A")
        assertThat(CloudBackupCredentialStore.hasWrappedPassword(context, "acct_A")).isFalse()
        assertThat(CloudBackupCredentialStore.loadUnwrappedPassword(context, "acct_A", engine)).isNull()
    }

    @Test
    fun `9 revoked Drive consent reports InsufficientDriveConsent without losing local data`() = runTest {
        val acct = "acct_revoked"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Local Preserved", startDateIso = "2026-12-11"))
        remote.listError = RemoteCloudError.InsufficientDriveConsent()

        val outcome = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD
        )
        assertThat(outcome).isInstanceOf(CloudBackupOutcome.Failed::class.java)
        assertThat((outcome as CloudBackupOutcome.Failed).error)
            .isInstanceOf(RemoteCloudError.InsufficientDriveConsent::class.java)
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Local Preserved")
    }

    @Test
    fun `10 network failure is never treated as absence of cloud backups`() = runTest {
        remote.listError = RemoteCloudError.NetworkOrTransient("Offline")
        val discovery = CloudBackupCoordinator.discoverBackups("tok", "acct_net", remote)
        assertThat(discovery).isInstanceOf(CloudDiscoveryOutcome.Failed::class.java)

        val decisionEmptyLocal = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = false,
            discoverySucceeded = false,
            remoteBackups = emptyList(),
            isFreshInstallFlow = true
        )
        assertThat(decisionEmptyLocal).isEqualTo(AccountLinkConflictKind.RETRY_DISCOVERY_EMPTY_LOCAL)

        val decisionPopulatedLocal = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = true,
            discoverySucceeded = false,
            remoteBackups = emptyList(),
            isFreshInstallFlow = false
        )
        assertThat(decisionPopulatedLocal).isEqualTo(AccountLinkConflictKind.KEEP_LOCAL_ON_DISCOVERY_ERROR)
    }

    @Test
    fun `11 WorkManager job names are account-scoped and identical content skips duplicate uploads`() = runTest {
        assertThat(CloudBackupScheduler.dailyWorkName("acct_A"))
            .isNotEqualTo(CloudBackupScheduler.dailyWorkName("acct_B"))
        assertThat(CloudBackupScheduler.debouncedWorkName("acct_A"))
            .isNotEqualTo(CloudBackupScheduler.debouncedWorkName("acct_B"))

        val acct = "acct_dedupe"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Hydrate", startDateIso = "2026-12-11"))
        val first = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD
        )
        assertThat(first).isInstanceOf(CloudBackupOutcome.Uploaded::class.java)

        val second = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD,
            force = false
        )
        assertThat(second).isInstanceOf(CloudBackupOutcome.SkippedDuplicate::class.java)
        assertThat(remote.uploadCount).isEqualTo(1)
    }

    @Test
    fun `12 cloud snapshot conflict detects populated local and remote snapshots cleanly`() {
        val remoteSnapshot = CloudBackupGenerationSummary(fileId = "g1", fileName = "snap.json", accountKey = "acct_1")
        val conflict = AuthStartupPolicy.resolvePostDiscoveryDecision(
            hasPopulatedLocalData = true,
            discoverySucceeded = true,
            remoteBackups = listOf(remoteSnapshot),
            isFreshInstallFlow = false
        )
        assertThat(conflict).isEqualTo(AccountLinkConflictKind.RESOLVE_LOCAL_VS_CLOUD_CONFLICT)
    }

    @Test
    fun `13 generation retention keeps latest 3 backups and Mode B switch purges Mode A plaintext copies`() = runTest {
        val acct = "acct_retain"
        for (i in 1..4) {
            db.habitDao().insert(HabitEntity(id = i.toLong(), name = "Habit $i", startDateIso = "2026-12-11"))
            val res = CloudBackupCoordinator.performBackup(
                db = db,
                prefs = prefs,
                remoteStorage = remote,
                accessToken = "tok",
                accountKey = acct,
                mode = CloudBackupEncryptionMode.STANDARD,
                force = true
            )
            assertThat(res).isInstanceOf(CloudBackupOutcome.Uploaded::class.java)
        }
        assertThat(remote.files.size).isEqualTo(3)

        // Switching to Mode B must verify encrypted upload and purge all earlier Mode A plaintext files
        val encRes = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
            passwordChars = "strong-mode-b".toCharArray(),
            force = true
        ) as CloudBackupOutcome.Uploaded
        assertThat(remote.files.values.all { it.summary.encryptionMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED }).isTrue()
        assertThat(encRes.activeGenerations).hasSize(1)
    }

    @Test
    fun `14 legacy manual JSON and encrypted backup compatibility remains intact`() = runTest {
        db.habitDao().insert(HabitEntity(id = 1L, name = "Legacy Habit", startDateIso = "2026-12-11"))
        val plain = BackupManager.createBackupJson(db, prefs)
        val encrypted = BackupManager.createEncryptedBackup(db, prefs, "legacy-pwd".toCharArray())

        BackupManager.clearAllUserData(db, prefs, context)
        val r1 = BackupManager.restoreFromJson(plain, db, prefs, context = context)
        assertThat(r1.isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Legacy Habit")

        BackupManager.clearAllUserData(db, prefs, context)
        val r2 = BackupManager.restoreFromEncryptedBackup(encrypted, "legacy-pwd".toCharArray(), db, prefs, context = context)
        assertThat(r2.isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Legacy Habit")
    }

    @Test
    fun `15 voice attachment metadata and audio bytes restore cleanly when voice backup enabled`() = runTest {
        val acct = "acct_voice"
        val jId = db.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Voice Entry", content = "Note", style = JournalStyle.FREE_WRITING)
        )
        val audioBytes = "FAKE_M4A_AUDIO_PAYLOAD".toByteArray()
        val relPath = VoiceJournalStorage.createNewSavedRelativePath("m4a")
        VoiceJournalStorage.writeImportedAudioBytes(context, relPath, audioBytes, encryptAtRest = false)
        db.voiceJournalDao().upsert(
            VoiceJournalAttachmentEntity(
                journalEntryId = jId,
                dateIso = "2026-12-11",
                relativePath = relPath,
                durationMs = 4500L,
                sizeBytes = audioBytes.size.toLong()
            )
        )

        val up = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD,
            includeVoiceAudio = true,
            context = context
        ) as CloudBackupOutcome.Uploaded

        BackupManager.clearAllUserData(db, prefs, context = context, preserveCloudAccount = true)
        val restore = CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            generation = up.generation,
            context = context,
            journalCryptoEngine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        )
        assertThat(restore).isInstanceOf(CloudRestoreOutcome.Success::class.java)
        val restoredAtt = db.voiceJournalDao().getAllAttachments()
        assertThat(restoredAtt).hasSize(1)
        val readBack = VoiceJournalStorage.readAudioBytes(context, restoredAtt.first())
        assertThat(readBack).isEqualTo(audioBytes)
    }

    @Test
    fun `16 unverified premium entitlements are sanitized on cloud restore`() = runTest {
        val acct = "acct_ent"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Consistency", startDateIso = "2026-12-11"))
        db.rewardDao().upsertAll(
            listOf(
                RewardRecordEntity(
                    rewardId = "rew_temp_prem_forged",
                    milestoneId = "m1",
                    rewardType = RewardType.TEMPORARY_PREMIUM,
                    durationDays = 7,
                    status = RewardLifecycleStatus.ACTIVE,
                    verificationStatus = RewardVerificationStatus.UNVERIFIED,
                    verificationProofId = null
                )
            )
        )
        val up = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.STANDARD
        ) as CloudBackupOutcome.Uploaded

        BackupManager.clearAllUserData(db, prefs, context = context, preserveCloudAccount = true)
        CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            generation = up.generation,
            context = context,
            journalCryptoEngine = SelectiveCryptoEngine(masterKeyProvider = InMemoryKeyProvider())
        )
        val restoredReward = db.rewardDao().getAllRewards().single()
        assertThat(restoredReward.status).isEqualTo(RewardLifecycleStatus.PENDING_VERIFICATION)
        assertThat(restoredReward.verificationStatus).isEqualTo(RewardVerificationStatus.UNVERIFIED)
    }

    @Test
    fun `17 privacy and security boundary prevents hardcoded secrets, tracking, and credential logging`() {
        assertThat(GoogleAuthConfig.isValidWebClientId("")).isFalse()
        assertThat(GoogleAuthConfig.isValidWebClientId("YOUR_CLIENT_ID.apps.googleusercontent.com")).isFalse()
        assertThat(GoogleAuthConfig.isValidWebClientId("123456789012-sample.apps.googleusercontent.com")).isFalse()
        assertThat(GoogleAuthConfig.isValidWebClientId("987654321098-realclientid12345.apps.googleusercontent.com")).isTrue()

        // Verify JWT extraction never exposes raw idToken inside GoogleAccountProfile
        val header = Base64.encodeToString("""{"alg":"RS256"}""".toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val payload = Base64.encodeToString(
            """{"sub":"sub_42","email":"dev@example.com","name":"Dev User"}""".toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val profile = GoogleIdJwtDecoder.extractProfile(
            idToken = "$header.$payload.sig",
            fallbackId = "dev@example.com",
            fallbackDisplayName = null,
            fallbackGivenName = null,
            fallbackPictureUrl = null
        )!!
        assertThat(profile.email).isEqualTo("dev@example.com")
        assertThat(profile.accountKey).doesNotContain("sub_42")
        assertThat(profile.accountKey).hasLength(64)

        // Static check across new cloud package: zero Log.* calls and zero client_secret / analytics strings
        val root = resolveRepoRoot()
        val cloudDir = File(root, "app/src/main/java/in/evorez/executing/data/cloud")
        cloudDir.listFiles()?.forEach { f ->
            val src = f.readText()
            assertThat(src).doesNotContain("android.util.Log")
            assertThat(src).doesNotContain("Log.d(")
            assertThat(src).doesNotContain("Log.e(")
            assertThat(src).doesNotContain("client_secret")
        }

        // Manifest must never include AD_ID or unrestricted Drive scope
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertThat(manifest).doesNotContain("AD_ID")
        assertThat(GoogleAuthConfig.DRIVE_APPDATA_SCOPE).isEqualTo("https://www.googleapis.com/auth/drive.appdata")
    }

    @Test
    fun `18 encrypted Mode B duplicate detection skips unchanged payloads without losing encryption randomness`() = runTest {
        val acct = "acct_mode_b_dedupe"
        db.habitDao().insert(HabitEntity(id = 1L, name = "Read 20 pages", startDateIso = "2026-12-11"))
        val first = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
            passwordChars = "mode-b-passphrase".toCharArray(),
            force = false
        )
        assertThat(first).isInstanceOf(CloudBackupOutcome.Uploaded::class.java)

        val second = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
            passwordChars = "mode-b-passphrase".toCharArray(),
            force = false
        )
        assertThat(second).isInstanceOf(CloudBackupOutcome.SkippedDuplicate::class.java)
        assertThat(remote.uploadCount).isEqualTo(1)

        // Forced encrypted backups produce distinct ciphertexts (random salt + IV)
        val forced = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remote,
            accessToken = "tok",
            accountKey = acct,
            mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
            passwordChars = "mode-b-passphrase".toCharArray(),
            force = true
        ) as CloudBackupOutcome.Uploaded
        val firstBytes = remote.files[(first as CloudBackupOutcome.Uploaded).generation.fileId]!!.bytes
        val forcedBytes = remote.files[forced.generation.fileId]!!.bytes
        assertThat(firstBytes).isNotEqualTo(forcedBytes)
    }

    @Test
    fun `19 release builds cannot bypass missing OAuth configuration`() {
        val unconfiguredBypassed = AppSettings(
            onboardingCompleted = false,
            cloudAccountV1 = CloudAccountExtensionSettings(unconfiguredAuthBypassed = true)
        )
        assertThat(
            AuthStartupPolicy.resolveStartupDestination(
                settings = unconfiguredBypassed,
                hasPopulatedLocalData = false,
                allowUnconfiguredDevBypass = false
            )
        ).isEqualTo(StartupDestination.AUTH_GATE)

        assertThat(
            AuthStartupPolicy.resolveStartupDestination(
                settings = unconfiguredBypassed,
                hasPopulatedLocalData = false,
                allowUnconfiguredDevBypass = true
            )
        ).isEqualTo(StartupDestination.ONBOARDING)
    }

    @Test
    fun `20 settings observer triggers backup on user preferences but ignores cloud metadata updates`() {
        val base = AppSettings(onboardingCompleted = true)
        val cloudMetadataOnly = base.copy(
            lastForegroundVisitEpochMs = 999_999L,
            cloudAccountV1 = base.cloudAccountV1.copy(
                lastCloudBackupAtMillis = 123_456L,
                lastCloudStatusMessage = "Synced"
            )
        )
        assertThat(CloudBackupChangeObserver.shouldTriggerBackupForSettingsChange(base, cloudMetadataOnly)).isFalse()

        val themeChanged = base.copy(accentPalette = AccentPalette.AMBER)
        assertThat(CloudBackupChangeObserver.shouldTriggerBackupForSettingsChange(base, themeChanged)).isTrue()

        val privacyChanged = base.copy(hideSensitiveWidgets = true)
        assertThat(CloudBackupChangeObserver.shouldTriggerBackupForSettingsChange(base, privacyChanged)).isTrue()
    }

    @Test
    fun `21 network and privacy invariants enforce allowed destinations, scopes, and zero ad or telemetry SDKs`() {
        val root = resolveRepoRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertThat(manifest).contains("android.permission.INTERNET")
        assertThat(manifest).contains("android.permission.ACCESS_NETWORK_STATE")
        listOf(
            "com.google.android.gms.permission.AD_ID",
            "android.permission.CAMERA",
            "android.permission.READ_CONTACTS",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.BIND_VPN_SERVICE",
            "android.permission.WRITE_SETTINGS"
        ).forEach { forbidden ->
            assertThat(manifest).doesNotContain(forbidden)
        }

        val libsToml = File(root, "gradle/libs.versions.toml").readText()
        val buildGradle = File(root, "app/build.gradle.kts").readText()
        val combinedBuild = "$libsToml\n$buildGradle".lowercase()
        listOf(
            "firebase-analytics",
            "play-services-ads",
            "crashlytics",
            "mixpanel",
            "amplitude",
            "appsflyer",
            "adjust",
            "facebook-android-sdk"
        ).forEach { bannedSdk ->
            assertThat(combinedBuild).doesNotContain(bannedSdk)
        }

        val urlRegex = Regex("""https?://[^\s"']+""")
        val cloudDir = File(root, "app/src/main/java/in/evorez/executing/data/cloud")
        cloudDir.listFiles()?.forEach { file ->
            val urls = urlRegex.findAll(file.readText()).map { it.value }.toList()
            urls.forEach { url ->
                val allowed = url.startsWith("https://www.googleapis.com/") ||
                    url == "https://oauth2.googleapis.com/revoke"
                assertThat(allowed).isTrue()
            }
        }
        val driveClientSrc = File(cloudDir, "GoogleDriveAppDataClient.kt").readText()
        assertThat(driveClientSrc).contains("spaces=appDataFolder")
        assertThat(driveClientSrc).contains("\"appDataFolder\"")
    }

    private fun resolveRepoRoot(): File {
        var cur = File(System.getProperty("user.dir") ?: ".")
        repeat(5) {
            if (File(cur, "app/src/main/AndroidManifest.xml").exists()) return cur
            cur = cur.parentFile ?: return cur
        }
        return cur
    }
}
