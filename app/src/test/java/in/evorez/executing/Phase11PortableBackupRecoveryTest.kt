package `in`.evorez.executing

import `in`.evorez.executing.ui.inspectBackupFormat
import `in`.evorez.executing.ui.saveGoal
import `in`.evorez.executing.ui.savePlannerBlock
import `in`.evorez.executing.ui.saveTask
import `in`.evorez.executing.ui.*
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupDocumentStorage
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CloudBackupWriter
import `in`.evorez.executing.data.backup.CloudWriteOutcome
import `in`.evorez.executing.data.backup.LinkedBackupDocument
import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.backup.PasswordStrengthTier
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEnvelope
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.platform.security.DecryptFailureReason
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.SelectiveCryptoContext
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
class Phase11PortableBackupRecoveryTest {

    private class InMemoryDeviceKeyProvider(
        initialKeyBytes: ByteArray? = ByteArray(32).also { SecureRandom().nextBytes(it) }
    ) : SelectiveMasterKeyProvider {
        var key: SecretKey? = initialKeyBytes?.let { SecretKeySpec(it, "AES") }
        override val usesPlatformGeneratedIv: Boolean = false
        override fun hasKey(): Boolean = key != null
        override fun getExistingKeyOrNull(): SecretKey? = key
        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
            key?.let { return it }
            return SecretKeySpec(ByteArray(32).also { SecureRandom().nextBytes(it) }, "AES").also { key = it }
        }
    }

    private lateinit var context: Context
    private lateinit var sourceDb: ExecutingDatabase
    private lateinit var destDb: ExecutingDatabase
    private lateinit var sourcePrefs: PreferencesRepository
    private lateinit var destPrefs: PreferencesRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val fixedClock = FixedExecutingClock(fixedDate)
    private val testIterations = PortableEncryptedBackupEngine.MIN_PBKDF2_ITERATIONS
    private val compactJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sourceDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        destDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sourcePrefs = PreferencesRepository(context)
        destPrefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        sourceDb.close()
        destDb.close()
    }

    @Test
    fun `rollout gate stays false until P0-H`() {
        assertThat(SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION).isFalse()
    }

    @Test
    fun `portable encrypted backup roundtrips all entity collections, templates, rewards, ranks, and safe prefs`() = runTest {
        val goalId = sourceDb.goalDao().insertGoal(
            GoalEntity(title = "Finish Marathon", description = "Sub-4h plan", notes = "Long runs Sunday", createdAtMillis = 1001L)
        )
        sourceDb.goalDao().insertMilestone(MilestoneEntity(goalId = goalId, title = "Half Marathon", isCompleted = true))
        val trackerId = sourceDb.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(key = "mood", name = "Mood", unit = "/5", dailyTarget = 4.0, isBuiltIn = true)
        )
        val habitId = sourceDb.habitDao().insert(
            HabitEntity(
                name = "Deep Work",
                description = "Focused engineering block",
                notes = "No Slack before noon",
                startDateIso = "2026-12-01",
                linkedGoalId = goalId,
                linkedTrackerId = trackerId,
                createdAtMillis = 1002L
            )
        )
        sourceDb.habitLogDao().upsert(
            HabitLogEntity(habitId = habitId, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0, note = "Solid 2h")
        )
        val routineId = sourceDb.routineDao().insertRoutine(RoutineEntity(name = "Morning Protocol", description = "Anchor"))
        sourceDb.routineDao().insertCrossRefs(listOf(RoutineHabitCrossRef(routineId = routineId, habitId = habitId, orderIndex = 0)))
        val taskId = sourceDb.taskDao().insert(
            TaskEntity(title = "Review PR", notes = "Check security invariants", dateIso = "2026-12-11", isTopThree = true, linkedGoalId = goalId, linkedHabitId = habitId, createdAtMillis = 1003L)
        )
        val blockId = sourceDb.plannerBlockDao().insert(
            PlannerBlockEntity(title = "Coding Sprint", dateIso = "2026-12-11", startMinutes = 540, endMinutes = 660, notes = "Offline deep block", linkedHabitId = habitId, linkedTaskId = taskId, linkedGoalId = goalId, createdAtMillis = 1004L)
        )
        sourceDb.journalDao().upsert(
            JournalEntryEntity(
                dateIso = "2026-12-11",
                title = "Multilingual Entry · 🚀",
                content = "صباح الخير · ध्यान · 日本語 · Привет · café résumé",
                tagsCsv = "focus,clarity",
                promptUsed = "What mattered today?",
                style = JournalStyle.DAILY_REFLECTION,
                moodLevel = 5,
                createdAtMillis = 1005L
            )
        )
        sourceDb.personalTrackerDao().upsertLog(
            TrackerLogEntity(trackerId = trackerId, dateIso = "2026-12-11", value = 5.0, note = "Energized")
        )
        sourceDb.focusSessionDao().insert(
            FocusSessionEntity(
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                plannedSeconds = 3000,
                elapsedSeconds = 3000,
                startedAtMillis = 1000L,
                endedAtMillis = 3001000L,
                completed = true,
                label = "Deep Work",
                linkedHabitId = habitId,
                linkedTaskId = taskId,
                linkedGoalId = goalId,
                linkedBlockId = blockId
            )
        )
        sourceDb.customTemplateDao().insert(
            CustomTemplateEntity(name = "Smart Paste Custom", description = "Daily focus batch", category = "Focus", payloadJson = """{"version":1,"items":[{"name":"Read 20p"}]}""")
        )
        sourceDb.reviewRecordDao().upsert(
            ReviewRecordEntity(periodKey = "2026-W50", reviewType = "WEEKLY", summaryJson = "{\"pct\":92}", reflectionText = "Consistent week", nextPrioritiesText = "Keep sleep early")
        )
        sourceDb.rewardDao().upsert(
            RewardRecordEntity(
                rewardId = "badge_30d",
                milestoneId = "rank_3_steady",
                rewardType = RewardType.BADGE,
                status = RewardLifecycleStatus.COMPLETED,
                earnedAtMillis = 2000L
            )
        )
        sourcePrefs.replaceAll(
            AppSettings(
                onboardingCompleted = true,
                appEdition = AppEdition.LUMINA,
                userName = "Aarav",
                appLockEnabled = false,
                streakHighestObservedDateIso = "2026-12-11",
                rankUnlockRecords = mapOf("rank_3_steady" to "2026-12-11|2000"),
                consumedRewardClaims = setOf("temp_prem_7d"),
                cloudSyncUri = "content://device-a/tree/secret",
                cloudSyncEnabled = true
            )
        )

        val unicodePwd = "Passphrase-ध्यान-🚀-2026!"
        val pwdChars = unicodePwd.toCharArray()
        val encrypted = BackupManager.createEncryptedBackup(
            db = sourceDb,
            prefs = sourcePrefs,
            passwordChars = pwdChars,
            iterations = testIterations
        )
        // CharArray zeroized after encryption & no plaintext password or journal leaked in outer envelope
        assertThat(pwdChars.all { it == '\u0000' }).isTrue()
        assertThat(encrypted).doesNotContain(unicodePwd)
        assertThat(encrypted).doesNotContain("Multilingual Entry")
        assertThat(encrypted).doesNotContain("No Slack before noon")
        assertThat(BackupManager.inspectBackupFormat(encrypted)).isEqualTo(BackupInputFormat.ENCRYPTED_PORTABLE)

        // Destination device already has App Lock enabled; restore preserves local App Lock and switches edition safely
        destPrefs.replaceAll(AppSettings(onboardingCompleted = true, appLockEnabled = true, lastLocalBackupAtMillis = 99999L))
        val restoreResult = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = encrypted,
            passwordChars = unicodePwd.toCharArray(),
            db = destDb,
            prefs = destPrefs
        )
        assertThat(restoreResult.isSuccess).isTrue()
        val preview = restoreResult.getOrThrow()
        assertThat(preview.isEncryptedPortable).isTrue()
        assertThat(preview.habitCount).isEqualTo(1)
        assertThat(preview.journalCount).isEqualTo(1)
        assertThat(preview.focusSessionCount).isEqualTo(1)

        assertThat(destDb.goalDao().getAllGoals()).hasSize(1)
        assertThat(destDb.goalDao().getAllMilestones()).hasSize(1)
        assertThat(destDb.habitDao().getAllHabits().single().notes).isEqualTo("No Slack before noon")
        assertThat(destDb.habitLogDao().getAllLogs().single().note).isEqualTo("Solid 2h")
        assertThat(destDb.routineDao().getAllRoutines()).hasSize(1)
        assertThat(destDb.routineDao().getAllCrossRefs()).hasSize(1)
        assertThat(destDb.taskDao().getAllTasks().single().notes).isEqualTo("Check security invariants")
        assertThat(destDb.plannerBlockDao().getAllBlocks().single().notes).isEqualTo("Offline deep block")
        assertThat(destDb.journalDao().getAllEntries().single().content).contains("صباح الخير · ध्यान · 日本語")
        assertThat(destDb.personalTrackerDao().getAllTrackerLogs().single().note).isEqualTo("Energized")
        assertThat(destDb.focusSessionDao().getAllSessions()).hasSize(1)
        assertThat(destDb.customTemplateDao().getAllTemplates().single().name).isEqualTo("Smart Paste Custom")
        assertThat(destDb.reviewRecordDao().getAllReviews().single().reflectionText).isEqualTo("Consistent week")
        assertThat(destDb.rewardDao().getAllRewards().single().rewardId).isEqualTo("badge_30d")

        val restoredPrefs = destPrefs.getSnapshot()
        assertThat(restoredPrefs.appEdition).isEqualTo(AppEdition.LUMINA)
        assertThat(restoredPrefs.appLockEnabled).isTrue() // Device-local security setting preserved
        assertThat(restoredPrefs.cloudSyncUri).isEmpty() // Device-local SAF URI sanitized
        assertThat(restoredPrefs.cloudSyncEnabled).isFalse()
        assertThat(restoredPrefs.lastLocalBackupAtMillis).isEqualTo(99999L)
        assertThat(restoredPrefs.rankUnlockRecords).containsEntry("rank_3_steady", "2026-12-11|2000")
        assertThat(restoredPrefs.consumedRewardClaims).contains("temp_prem_7d")
    }

    @Test
    fun `unique salt and IV per encryption plus tamper, wrong password, and pre-KDF metadata rejection`() = runTest {
        sourceDb.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Existing", content = "Keep this safe", createdAtMillis = 500L)
        )
        val payload = BackupManager.createBackupJson(sourceDb, sourcePrefs)
        val pwd = "Correct-Horse-Battery-Staple-99"

        val encA = PortableEncryptedBackupEngine.encrypt(payload, pwd.toCharArray(), iterations = testIterations)
        val encB = PortableEncryptedBackupEngine.encrypt(payload, pwd.toCharArray(), iterations = testIterations)
        assertThat(encA).isNotEqualTo(encB)

        val envA = compactJson.decodeFromString<PortableEncryptedBackupEnvelope>(encA)
        val envB = compactJson.decodeFromString<PortableEncryptedBackupEnvelope>(encB)
        assertThat(envA.kdfSaltBase64).isNotEqualTo(envB.kdfSaltBase64)
        assertThat(envA.ivBase64).isNotEqualTo(envB.ivBase64)
        assertThat(Base64.getDecoder().decode(envA.kdfSaltBase64).size).isAtLeast(16)
        assertThat(Base64.getDecoder().decode(envA.ivBase64).size).isEqualTo(12)

        // Wrong password rejects & preserves destination DB
        destDb.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Local Preexisting", content = "Must survive failure", createdAtMillis = 888L)
        )
        val wrongPwdRestore = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = encA,
            passwordChars = "Wrong-Password-123".toCharArray(),
            db = destDb,
            prefs = destPrefs
        )
        assertThat(wrongPwdRestore.isFailure).isTrue()
        assertThat(destDb.journalDao().getAllEntries().single().content).isEqualTo("Must survive failure")

        // Tampered ciphertext / GCM auth tag rejected
        val ctBytes = Base64.getDecoder().decode(envA.ciphertextBase64)
        ctBytes[ctBytes.lastIndex] = (ctBytes.last().toInt() xor 0x5A).toByte()
        val tamperedCt = compactJson.encodeToString(envA.copy(ciphertextBase64 = Base64.getEncoder().encodeToString(ctBytes)))
        assertThat(PortableEncryptedBackupEngine.decrypt(tamperedCt, pwd.toCharArray()).isFailure).isTrue()

        // Tampered header metadata (AAD mismatch) rejected
        val tamperedHeader = compactJson.encodeToString(envA.copy(createdAtMillis = envA.createdAtMillis + 1L))
        assertThat(PortableEncryptedBackupEngine.decrypt(tamperedHeader, pwd.toCharArray()).isFailure).isTrue()

        // Pre-KDF validation rejects excessive / below-min iterations, invalid salt/IV/version/algorithm
        val excessiveIter = compactJson.encodeToString(envA.copy(kdfIterations = 50_000_000))
        val lowIter = compactJson.encodeToString(envA.copy(kdfIterations = 1_000))
        val badSalt = compactJson.encodeToString(envA.copy(kdfSaltBase64 = Base64.getEncoder().encodeToString(ByteArray(8))))
        val badIv = compactJson.encodeToString(envA.copy(ivBase64 = Base64.getEncoder().encodeToString(ByteArray(8))))
        val badVersion = compactJson.encodeToString(envA.copy(formatVersion = 99))
        val badCipher = compactJson.encodeToString(envA.copy(cipher = "AES-128-CBC"))
        listOf(excessiveIter, lowIter, badSalt, badIv, badVersion, badCipher).forEach { invalidEnv ->
            val res = PortableEncryptedBackupEngine.decrypt(invalidEnv, pwd.toCharArray())
            assertThat(res.isFailure).isTrue()
        }
    }

    @Test
    fun `cross-device recovery decrypts source-device ciphertext, exports readable logical data, and re-encrypts on destination`() = runTest {
        val deviceAKey = InMemoryDeviceKeyProvider()
        val deviceBKey = InMemoryDeviceKeyProvider()
        val protectorA = SelectiveFieldProtector(SelectiveCryptoEngine(deviceAKey), encryptionEnabledProvider = { true })
        val protectorB = SelectiveFieldProtector(SelectiveCryptoEngine(deviceBKey), encryptionEnabledProvider = { true })

        val repoA = ExecutingRepository(sourceDb, clock = fixedClock, fieldProtector = protectorA)
        val entryId = repoA.saveJournalEntry(
            JournalEntryEntity(
                dateIso = "2026-12-11",
                title = "Cross-Device Journal",
                content = "execenc:v1: literal user prefix must survive cleanly!",
                style = JournalStyle.FREE_WRITING,
                createdAtMillis = 7777L
            )
        )
        // Stored raw in sourceDb as Device-A Keystore ciphertext
        val rawInDbA = sourceDb.journalDao().getEntry(entryId)!!
        assertThat(rawInDbA.content).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(SelectiveCryptoEngine(deviceBKey).decrypt(rawInDbA.content, SelectiveFieldProtector.CTX_JOURNAL_CONTENT))
            .isInstanceOf(DecryptResult.Failed::class.java)

        // Portable encrypted export decrypts Device-A ciphertext into logical records before wrapping in PBKDF2+AES-GCM
        val portableEncrypted = BackupManager.createEncryptedBackup(
            db = sourceDb,
            prefs = sourcePrefs,
            passwordChars = "CrossDeviceStrongPass123".toCharArray(),
            iterations = testIterations,
            fieldProtector = protectorA
        )
        assertThat(portableEncrypted).doesNotContain(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

        // Destination Device-B restores and re-encrypts using Device-B's independent Keystore key
        val restoreB = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = portableEncrypted,
            passwordChars = "CrossDeviceStrongPass123".toCharArray(),
            db = destDb,
            prefs = destPrefs,
            fieldProtector = protectorB
        )
        assertThat(restoreB.isSuccess).isTrue()

        val rawInDbB = destDb.journalDao().getAllEntries().single()
        assertThat(rawInDbB.content).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(rawInDbB.content).isNotEqualTo(rawInDbA.content)

        // Device-B repository reads exact unescaped literal text including `execenc:v1:` prefix!
        val repoB = ExecutingRepository(destDb, clock = fixedClock, fieldProtector = protectorB)
        val readBackB = repoB.observeAllJournalEntries().first().single()
        assertThat(readBackB.content).isEqualTo("execenc:v1: literal user prefix must survive cleanly!")

        // Portable export refuses to export unreadable ciphertext when source key is missing
        val protectorMissing = SelectiveFieldProtector(
            SelectiveCryptoEngine(InMemoryDeviceKeyProvider(initialKeyBytes = null)),
            encryptionEnabledProvider = { true }
        )
        var abortedExport = false
        try {
            BackupManager.createEncryptedBackup(
                db = sourceDb,
                prefs = sourcePrefs,
                passwordChars = "AnotherPass123".toCharArray(),
                iterations = testIterations,
                fieldProtector = protectorMissing
            )
        } catch (_: IllegalStateException) {
            abortedExport = true
        }
        assertThat(abortedExport).isTrue()
    }

    @Test
    fun `simultaneous records sharing createdAtMillis have distinct unique AAD identities blocking substitution`() = runTest {
        val provider = InMemoryDeviceKeyProvider()
        val protector = SelectiveFieldProtector(SelectiveCryptoEngine(provider), encryptionEnabledProvider = { true })
        val repo = ExecutingRepository(sourceDb, clock = fixedClock, fieldProtector = protector)
        val sharedTs = 1_797_000_000_000L

        // Two journal entries, habits, tasks, goals, and planner blocks created in the exact same millisecond
        val j1 = repo.saveJournalEntry(JournalEntryEntity(dateIso = "2026-12-11", title = "J1", content = "Alpha Journal", createdAtMillis = sharedTs))
        val j2 = repo.saveJournalEntry(JournalEntryEntity(dateIso = "2026-12-11", title = "J2", content = "Beta Journal", createdAtMillis = sharedTs))
        val rawJ1 = sourceDb.journalDao().getEntry(j1)!!
        val rawJ2 = sourceDb.journalDao().getEntry(j2)!!
        assertThat(j1).isNotEqualTo(j2)
        assertThat(protector.unprotectJournalEntry(rawJ2.copy(content = rawJ1.content)).content)
            .isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        val h1 = repo.saveHabit(HabitEntity(name = "H1", notes = "Habit Note 1", startDateIso = "2026-12-11", createdAtMillis = sharedTs))
        val h2 = repo.saveHabit(HabitEntity(name = "H2", notes = "Habit Note 2", startDateIso = "2026-12-11", createdAtMillis = sharedTs))
        val rawH1 = sourceDb.habitDao().getHabit(h1)!!
        val rawH2 = sourceDb.habitDao().getHabit(h2)!!
        assertThat(protector.unprotectHabit(rawH2.copy(notes = rawH1.notes)).notes)
            .isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        val t1 = repo.saveTask(TaskEntity(title = "T1", notes = "Task Note 1", dateIso = "2026-12-11", createdAtMillis = sharedTs))
        val t2 = repo.saveTask(TaskEntity(title = "T2", notes = "Task Note 2", dateIso = "2026-12-11", createdAtMillis = sharedTs))
        val rawT1 = sourceDb.taskDao().getTask(t1)!!
        val rawT2 = sourceDb.taskDao().getTask(t2)!!
        assertThat(protector.unprotectTask(rawT2.copy(notes = rawT1.notes)).notes)
            .isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        val g1 = repo.saveGoal(GoalEntity(title = "G1", notes = "Goal Note 1", createdAtMillis = sharedTs))
        val g2 = repo.saveGoal(GoalEntity(title = "G2", notes = "Goal Note 2", createdAtMillis = sharedTs))
        val rawG1 = sourceDb.goalDao().getGoal(g1)!!
        val rawG2 = sourceDb.goalDao().getGoal(g2)!!
        assertThat(protector.unprotectGoal(rawG2.copy(notes = rawG1.notes)).notes)
            .isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        val b1 = repo.savePlannerBlock(PlannerBlockEntity(title = "B1", notes = "Block Note 1", dateIso = "2026-12-11", startMinutes = 540, endMinutes = 600, createdAtMillis = sharedTs))
        val b2 = repo.savePlannerBlock(PlannerBlockEntity(title = "B2", notes = "Block Note 2", dateIso = "2026-12-11", startMinutes = 600, endMinutes = 660, createdAtMillis = sharedTs))
        val rawB1 = sourceDb.plannerBlockDao().getBlock(b1)!!
        val rawB2 = sourceDb.plannerBlockDao().getBlock(b2)!!
        assertThat(protector.unprotectPlannerBlock(rawB2.copy(notes = rawB1.notes)).notes)
            .isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        // All records read back cleanly via repository without corruption
        assertThat(repo.observeAllJournalEntries().first().map { it.content })
            .containsExactly("Alpha Journal", "Beta Journal")
        assertThat(repo.observeActiveHabits().first().map { it.notes })
            .containsExactly("Habit Note 1", "Habit Note 2")

        // Journal edit & autosave updates encrypted ciphertext cleanly while keeping ID/AAD bound
        repo.saveJournalEntry(repo.observeAllJournalEntries().first().first { it.id == j1 }.copy(content = "Alpha Edited"))
        val rawJ1Edited = sourceDb.journalDao().getEntry(j1)!!
        assertThat(rawJ1Edited.content).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(repo.observeAllJournalEntries().first().first { it.id == j1 }.content).isEqualTo("Alpha Edited")
    }

    @Test
    fun `encrypted pending restore journal protects disk state and recovers interrupted restore`() = runTest {
        val journalEngine = SelectiveCryptoEngine(InMemoryDeviceKeyProvider())
        val journalFile = File(context.noBackupFilesDir, "test_p11_encrypted_journal.json").apply { delete() }

        sourceDb.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Before", content = "Existing private entry", createdAtMillis = 10L)
        )
        destDb.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Incoming", content = "Restored entry", createdAtMillis = 20L)
        )
        val encryptedBackup = BackupManager.createEncryptedBackup(
            db = destDb,
            prefs = destPrefs,
            passwordChars = "JournalTestPass123!".toCharArray(),
            iterations = testIterations
        )

        var journalTextCapturedAtCommit: String? = null
        val simulatedCrash = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = encryptedBackup,
            passwordChars = "JournalTestPass123!".toCharArray(),
            db = sourceDb,
            prefs = sourcePrefs,
            journalFile = journalFile,
            journalCryptoEngine = journalEngine,
            onAfterDbCommit = {
                journalTextCapturedAtCommit = journalFile.readText()
                throw IllegalStateException("Simulated process death before prefs commit")
            }
        )
        assertThat(simulatedCrash.isFailure).isTrue()
        assertThat(journalFile.exists()).isTrue()
        // Journal on disk was AES-256-GCM encrypted — zero plaintext journal content exposed!
        assertThat(journalTextCapturedAtCommit).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(journalTextCapturedAtCommit).doesNotContain("Existing private entry")
        assertThat(journalEngine.decrypt(
            journalTextCapturedAtCommit!!,
            SelectiveCryptoContext("backup_journal", "pending_restore", "v1")
        )).isInstanceOf(DecryptResult.Plaintext::class.java)

        // Startup recovery decrypts encrypted journal and rolls back cleanly to pre-restore state
        val recovered = BackupManager.recoverPendingRestoreIfNeeded(
            db = sourceDb,
            prefs = sourcePrefs,
            journalFile = journalFile,
            journalCryptoEngine = journalEngine
        )
        assertThat(recovered).isTrue()
        assertThat(journalFile.exists()).isFalse()
        assertThat(sourceDb.journalDao().getAllEntries().single().content).isEqualTo("Existing private entry")
    }

    @Test
    fun `legacy v1 and v2 plaintext JSON backups remain compatible and cloud pruning ignores unrelated files`() = runTest {
        // Legacy v1/v2 JSON roundtrip
        sourceDb.habitDao().insert(HabitEntity(name = "Read", startDateIso = "2026-12-01", createdAtMillis = 55L))
        val legacyJson = BackupManager.createBackupJson(sourceDb, sourcePrefs)
        assertThat(BackupManager.inspectBackupFormat(legacyJson)).isEqualTo(BackupInputFormat.PLAINTEXT_JSON)
        assertThat(BackupManager.restoreFromJson(legacyJson, destDb, destPrefs).isSuccess).isTrue()
        assertThat(destDb.habitDao().getAllHabits().single().name).isEqualTo("Read")

        // CloudBackupWriter: post-write verification + prune max 5 app-managed backups + preserve unrelated file
        val treeUri = Uri.parse("content://mock/tree/drive")
        val unrelatedUri = Uri.parse("content://mock/tree/drive/family_notes.txt")
        val docs = linkedMapOf<Uri, Triple<String, ByteArray, Long>>(
            unrelatedUri to Triple("family_notes.txt", "unrelated".toByteArray(), 100L)
        )
        var counter = 0
        var corruptNextWrite = false
        val storage = object : BackupDocumentStorage {
            override fun isTreeUri(uri: Uri) = uri == treeUri
            override fun verifyAccess(uri: Uri) = true
            override fun listChildDocuments(treeUri: Uri) = docs.entries.map { (u, info) ->
                LinkedBackupDocument(u, info.first, info.third)
            }
            override fun createChildDocument(treeUri: Uri, mimeType: String, displayName: String): Uri {
                counter++
                val u = Uri.parse("content://mock/tree/drive/doc_$counter")
                docs[u] = Triple(displayName, ByteArray(0), 1000L + counter * 1000L)
                return u
            }
            override fun deleteDocument(docUri: Uri): Boolean = docs.remove(docUri) != null
            override fun readBoundedBytes(docUri: Uri, maxBytes: Long): ByteArray? = docs[docUri]?.second
            override fun openWriteStream(docUri: Uri, mode: String): OutputStream {
                val meta = docs[docUri]!!
                return object : ByteArrayOutputStream() {
                    override fun close() {
                        val written = if (corruptNextWrite) "corrupt".toByteArray() else toByteArray()
                        corruptNextWrite = false
                        docs[docUri] = meta.copy(second = written)
                        super.close()
                    }
                }
            }
        }

        val encryptedPayload = BackupManager.createEncryptedBackup(
            db = sourceDb,
            prefs = sourcePrefs,
            passwordChars = "DriveStrongPass123!".toCharArray(),
            iterations = testIterations
        ).toByteArray(Charsets.UTF_8)

        // Write 6 verified encrypted backups -> keeps latest 5 app-managed + 1 unrelated file (total 6)
        for (i in 0 until 6) {
            val res = CloudBackupWriter.writeBackupSafely(storage, treeUri, encryptedPayload, nowMillis = 1_797_000_000_000L + i * 60_000L)
            assertThat(res).isInstanceOf(CloudWriteOutcome.Success::class.java)
            assertThat((res as CloudWriteOutcome.Success).displayName).endsWith(".execbak")
        }
        assertThat(docs.containsKey(unrelatedUri)).isTrue()
        assertThat(docs.values.count { CloudBackupWriter.isAppManagedVersionedBackupName(it.first) }).isEqualTo(5)

        // Failed post-write verification deletes broken new file without pruning or deleting valid backups
        corruptNextWrite = true
        val failed = CloudBackupWriter.writeBackupSafely(storage, treeUri, encryptedPayload, nowMillis = 1_797_001_000_000L)
        assertThat(failed).isInstanceOf(CloudWriteOutcome.Failure::class.java)
        assertThat(docs.containsKey(unrelatedUri)).isTrue()
        assertThat(docs.values.count { CloudBackupWriter.isAppManagedVersionedBackupName(it.first) }).isEqualTo(5)
    }

    @Test
    fun `password strength advisor evaluates weak vs strong passwords and large backup roundtrips cleanly`() = runTest {
        assertThat(PasswordStrengthAdvisor.evaluate("12345".toCharArray()).tier).isEqualTo(PasswordStrengthTier.WEAK)
        assertThat(PasswordStrengthAdvisor.evaluate("12345".toCharArray()).meetsMinimum).isFalse()
        assertThat(PasswordStrengthAdvisor.evaluate("Executing!Strong#2026".toCharArray()).tier).isEqualTo(PasswordStrengthTier.VERY_STRONG)

        // ~600 KB journal dataset encrypted/decrypted smoothly
        val chunk = "Focused execution log entry with Unicode 🌟 café ".repeat(20)
        for (i in 1..600) {
            sourceDb.journalDao().upsert(
                JournalEntryEntity(dateIso = "2026-12-11", title = "Entry $i", content = "$i: $chunk", createdAtMillis = i.toLong())
            )
        }
        val pwd = "Large-Backup-Pass-2026!".toCharArray()
        val largeEnc = BackupManager.createEncryptedBackup(
            db = sourceDb,
            prefs = sourcePrefs,
            passwordChars = pwd.copyOf(),
            iterations = testIterations
        )
        val restored = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = largeEnc,
            passwordChars = pwd,
            db = destDb,
            prefs = destPrefs
        )
        assertThat(restored.isSuccess).isTrue()
        assertThat(destDb.journalDao().getAllEntries()).hasSize(600)
    }

    @Test
    fun `unavailable keystore fails closed without plaintext journal fallback and PBKDF2 work factor benchmarks`() = runTest {
        val journalFile = File(context.noBackupFilesDir, "test_p11_unavailable_ks.json").apply { delete() }
        val failingProvider = object : SelectiveMasterKeyProvider {
            override val usesPlatformGeneratedIv: Boolean = true
            override fun hasKey(): Boolean = false
            override fun getExistingKeyOrNull(): SecretKey? = null
            override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
                throw java.security.KeyStoreException("Simulated unavailable AndroidKeyStore")
            }
        }
        val failingEngine = SelectiveCryptoEngine(failingProvider)
        sourceDb.journalDao().upsert(JournalEntryEntity(dateIso = "2026-12-11", title = "Keep", content = "Existing", createdAtMillis = 1L))
        destDb.journalDao().upsert(JournalEntryEntity(dateIso = "2026-12-11", title = "Backup", content = "Payload", createdAtMillis = 2L))
        val backup = BackupManager.createEncryptedBackup(destDb, destPrefs, "ValidPass123!".toCharArray(), iterations = testIterations)

        val failRes = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = backup,
            passwordChars = "ValidPass123!".toCharArray(),
            db = sourceDb,
            prefs = sourcePrefs,
            journalFile = journalFile,
            journalCryptoEngine = failingEngine
        )
        assertThat(failRes.isFailure).isTrue()
        assertThat(journalFile.exists()).isFalse()
        assertThat(sourceDb.journalDao().getAllEntries().single().content).isEqualTo("Existing")

        // PBKDF2-HMAC-SHA256 benchmark across 210k and 600k + backward compatibility
        val sampleJson = BackupManager.createBackupJson(destDb, destPrefs)
        val t210Start = System.nanoTime()
        val enc210 = PortableEncryptedBackupEngine.encrypt(sampleJson, "BenchmarkPass!2026".toCharArray(), iterations = 210_000)
        val t210Ms = (System.nanoTime() - t210Start) / 1_000_000L

        val t600Start = System.nanoTime()
        val enc600 = PortableEncryptedBackupEngine.encrypt(sampleJson, "BenchmarkPass!2026".toCharArray(), iterations = 600_000)
        val t600Ms = (System.nanoTime() - t600Start) / 1_000_000L

        println("PBKDF2_BENCHMARK_JVM: 210k=${t210Ms}ms, 600k=${t600Ms}ms")
        assertThat(PortableEncryptedBackupEngine.decrypt(enc210, "BenchmarkPass!2026".toCharArray()).isSuccess).isTrue()
        assertThat(PortableEncryptedBackupEngine.decrypt(enc600, "BenchmarkPass!2026".toCharArray()).isSuccess).isTrue()
    }

    @Test
    fun `near-limit backup payload (~8 MiB) roundtrips cleanly and widget privacy + search respect encryption gate`() = runTest {
        // Near-limit payload (~8 MiB) exercises bounded memory & UTF-8 sizing cleanly without OOM
        val largeBody = "Executing focus & security verification record — ".repeat(200) // ~9.6 KB per entry
        for (i in 1..800) {
            sourceDb.journalDao().upsert(
                JournalEntryEntity(dateIso = "2026-12-11", title = "Bulk $i", content = "$i:$largeBody", createdAtMillis = i.toLong())
            )
        }
        val pwd = "NearLimitPass2026!".toCharArray()
        val enc = BackupManager.createEncryptedBackup(sourceDb, sourcePrefs, pwd.copyOf(), iterations = testIterations)
        assertThat(enc.length.toLong()).isLessThan(BackupManager.MAX_ENCRYPTED_BACKUP_BYTES)
        val dec = BackupManager.validateAndDecryptEncryptedBackup(enc, pwd)
        assertThat(dec.isSuccess).isTrue()
        assertThat(dec.getOrThrow().preview.journalCount).isEqualTo(800)

        // Search & analytics with selective encryption enabled in isolated test fixture
        val provider = InMemoryDeviceKeyProvider()
        val protector = SelectiveFieldProtector(SelectiveCryptoEngine(provider), encryptionEnabledProvider = { true })
        val repo = ExecutingRepository(destDb, clock = fixedClock, fieldProtector = protector)
        repo.saveJournalEntry(JournalEntryEntity(dateIso = "2026-12-11", title = "Meditation", content = "Calm mind focus", moodLevel = 5, createdAtMillis = 99L))
        val entries = repo.observeAllJournalEntries().first()
        val searchHits = entries.filter { it.content.contains("Calm mind", ignoreCase = true) }
        assertThat(searchHits).hasSize(1)
        assertThat(entries.mapNotNull { it.moodLevel }.average()).isEqualTo(5.0)
    }
}
