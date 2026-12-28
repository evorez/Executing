package `in`.evorez.executing

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountFlowModal
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupCoordinator
import `in`.evorez.executing.data.cloud.CloudBackupCredentialStore
import `in`.evorez.executing.data.cloud.CloudBackupOutcome
import `in`.evorez.executing.data.cloud.CloudBackupRemoteStorage
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.cloud.CloudBackupUploadMetadata
import `in`.evorez.executing.data.cloud.CloudDiscoveryOutcome
import `in`.evorez.executing.data.cloud.CloudRestoreOutcome
import `in`.evorez.executing.data.cloud.DriveAuthOutcome
import `in`.evorez.executing.data.cloud.DriveAuthorizationClient
import `in`.evorez.executing.data.cloud.GoogleAuthClient
import `in`.evorez.executing.data.cloud.GoogleAuthConfig
import `in`.evorez.executing.data.cloud.GoogleIdJwtDecoder
import `in`.evorez.executing.data.cloud.GoogleSignInOutcome
import `in`.evorez.executing.data.cloud.RemoteCloudError
import `in`.evorez.executing.data.cloud.RemoteCloudResult
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.AccountLinkConflictKind
import `in`.evorez.executing.domain.engine.AccountSwitchIsolationRequirement
import `in`.evorez.executing.domain.engine.AuthStartupPolicy
import `in`.evorez.executing.domain.engine.DailyQuoteCatalog
import `in`.evorez.executing.domain.engine.StartupDestination
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.CloudAccountExtensionSettings
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import `in`.evorez.executing.domain.model.CloudBackupSyncStatus
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.GoogleAccountProfile
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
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
        var verifiedEmailOverride: RemoteCloudResult<String?> = RemoteCloudResult.Success(null)
        var uploadCount = 0

        override suspend fun verifyAccountEmail(accessToken: String): RemoteCloudResult<String?> =
            verifiedEmailOverride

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
            journalCryptoEngine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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
    fun `4 existing populated database is preserved but sign-in is mandatory before the dashboard`() {
        // Sprint 1: an upgrading (populated, not yet signed in) install must authenticate before it
        // can reach HOME. Its data is preserved, never migrated away or deleted, and the very same
        // account reaches HOME immediately after a successful sign-in.
        val upgradingUnsigned = AppSettings(
            onboardingCompleted = false,
            cloudAccountV1 = CloudAccountExtensionSettings()
        )
        assertThat(AuthStartupPolicy.resolveStartupDestination(upgradingUnsigned, hasPopulatedLocalData = true))
            .isEqualTo(StartupDestination.AUTH_GATE)

        val upgradingSignedIn = upgradingUnsigned.copy(
            cloudAccountV1 = upgradingUnsigned.cloudAccountV1.copy(
                signedInAccountKey = "acct_upgrade_01",
                signedInEmail = "user@example.com"
            )
        )
        assertThat(AuthStartupPolicy.resolveStartupDestination(upgradingSignedIn, hasPopulatedLocalData = true))
            .isEqualTo(StartupDestination.HOME)

        // A signed-in install that has not onboarded still goes through onboarding, not HOME.
        assertThat(AuthStartupPolicy.resolveStartupDestination(upgradingSignedIn, hasPopulatedLocalData = false))
            .isEqualTo(StartupDestination.ONBOARDING)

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
            journalCryptoEngine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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
            journalCryptoEngine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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

            val engine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())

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

        val engine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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
            journalCryptoEngine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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
            journalCryptoEngine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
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
        // The DataStore is application-scoped and shared by every test in this class, so the cloud
        // metadata left by the previous test depends on execution order — which differs between the
        // debug and release variants. Start from a clean cloud state so this test proves dedupe for
        // a fresh account on its own evidence, not on whatever ran before it.
        prefs.update { it.copy(cloudAccountV1 = CloudAccountExtensionSettings()) }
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

        val themeChanged = base.copy(accentPalette = AccentPalette.EMERALD)
        assertThat(CloudBackupChangeObserver.shouldTriggerBackupForSettingsChange(base, themeChanged)).isTrue()

        val privacyChanged = base.copy(hideSensitiveWidgets = !base.hideSensitiveWidgets)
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
            "android.permission.BIND_VPN_SERVICE",
            "android.permission.WRITE_SETTINGS"
        ).forEach { forbidden ->
            assertThat(manifest).doesNotContain(forbidden)
        }
        // SYSTEM_ALERT_WINDOW is declared for the opt-in Focus Shield overlay, which cannot read
        // the screen; the screen-reading Accessibility route is what must never appear.
        assertThat(manifest).doesNotContain("BIND_ACCESSIBILITY_SERVICE")
        assertThat(manifest).doesNotContain("android.accessibilityservice")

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

    @Test
    fun `22 official web oauth client id is configured in resources without client secrets`() {
        val configuredId = GoogleAuthConfig.webClientId(context)
        assertThat(configuredId)
            .isEqualTo("584920958681-74m4o49vpe1n718cgs6vhjnt1qpjoluv.apps.googleusercontent.com")
        // Android OAuth Client ID must never be passed to Credential Manager setServerClientId().
        assertThat(configuredId)
            .isNotEqualTo("584920958681-t7i94mf5r0f7i9ju88jotkqchjaa421j.apps.googleusercontent.com")
        assertThat(GoogleAuthConfig.isConfigured(context)).isTrue()

        val root = resolveRepoRoot()
        val mainDir = File(root, "app/src/main")
        val secretPatterns = listOf("GOCSPX-", "client_secret", "BEGIN PRIVATE KEY")
        mainDir.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
            .forEach { file ->
                val text = file.readText()
                secretPatterns.forEach { pat ->
                    assertThat(text).doesNotContain(pat)
                }
            }
    }

    private class FakeGoogleAuthClient(
        var configured: Boolean = true,
        var outcome: GoogleSignInOutcome = GoogleSignInOutcome.Cancelled
    ) : GoogleAuthClient {
        var signOutCalls = 0
        override fun isConfigured(context: Context): Boolean = configured
        override suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome = outcome
        override suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome = outcome
        override suspend fun signOut(context: Context) {
            signOutCalls++
        }
    }

    private class FakeDriveAuthorizationClient(
        var outcome: DriveAuthOutcome = DriveAuthOutcome.Authorized("tok-1")
    ) : DriveAuthorizationClient {
        val invalidatedKeys = mutableListOf<String>()
        var revokeCalls = 0

        override suspend fun authorizeDriveAppData(
            context: Context,
            email: String,
            accountKey: String,
            forceRefresh: Boolean
        ): DriveAuthOutcome = outcome

        override fun parseConsentActivityResult(
            context: Context,
            accountKey: String,
            data: Intent?
        ): DriveAuthOutcome = outcome

        override fun invalidateToken(accountKey: String) {
            invalidatedKeys += accountKey
        }

        override suspend fun disconnectAndRevoke(context: Context, accountKey: String, email: String) {
            revokeCalls++
            invalidatedKeys += accountKey
        }
    }

    private suspend fun awaitControllerIdle(controller: CloudAccountController) {
        repeat(200) {
            if (!controller.uiState.value.isBusy) return
            delay(25)
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 5_000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(25)
        }
    }

    @Test
    fun `23 controller handles missing configuration, sign-in cancellation, and Drive denial safely`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val fakeAuth = FakeGoogleAuthClient(
                configured = false,
                outcome = GoogleSignInOutcome.NotConfigured("Missing OAuth ID")
            )
            val fakeDrive = FakeDriveAuthorizationClient()
            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = fakeAuth,
                driveAuthClient = fakeDrive,
                remoteStorage = remote
            )

            assertThat(controller.uiState.value.isOAuthConfigured).isFalse()
            controller.signInWithGoogle(context)
            awaitUntil { controller.uiState.value.errorMessage == "Missing OAuth ID" && !controller.uiState.value.isBusy }
            assertThat(controller.uiState.value.errorMessage).isEqualTo("Missing OAuth ID")
            assertThat(prefs.getSnapshot().cloudAccountV1.isSignedIn).isFalse()

            // Cancellation preserves unauthenticated state and lets user retry cleanly
            fakeAuth.configured = true
            fakeAuth.outcome = GoogleSignInOutcome.Cancelled
            controller.refreshConfigurationFlag()
            assertThat(controller.uiState.value.isOAuthConfigured).isTrue()
            controller.signInWithGoogle(context)
            awaitUntil { controller.uiState.value.statusMessage?.contains("cancelled") == true && !controller.uiState.value.isBusy }
            assertThat(controller.uiState.value.statusMessage).contains("cancelled")
            assertThat(prefs.getSnapshot().cloudAccountV1.isSignedIn).isFalse()

            // Drive consent denial allows continuing locally without losing local data
            val profile = GoogleAccountProfile("sub_local", "local@example.com", "Local User", "Local", "")
            fakeAuth.outcome = GoogleSignInOutcome.Success(profile)
            fakeDrive.outcome = DriveAuthOutcome.Cancelled
            db.habitDao().insert(HabitEntity(name = "Existing Local Habit", startDateIso = "2026-12-11"))

            controller.signInWithGoogle(context)
            awaitUntil { prefs.getSnapshot().cloudAccountV1.isSignedIn && !controller.uiState.value.isBusy }
            controller.continueLocalSignedInWithoutDrive()
            awaitUntil { prefs.getSnapshot().cloudAccountV1.lastCloudStatus == CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name && !controller.uiState.value.isBusy }

            val snap = prefs.getSnapshot()
            assertThat(snap.cloudAccountV1.isSignedIn).isTrue()
            assertThat(snap.cloudAccountV1.driveAuthorized).isFalse()
            assertThat(snap.cloudAccountV1.autoCloudBackupEnabled).isFalse()
            assertThat(db.habitDao().getAllHabits()).hasSize(1)
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `24 controller rejects account email mismatch and preserves existing local data`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val alice = GoogleAccountProfile("sub_alice", "alice@example.com", "Alice", "Alice", "")
            val fakeAuth = FakeGoogleAuthClient(outcome = GoogleSignInOutcome.Success(alice))
            val fakeDrive = FakeDriveAuthorizationClient(DriveAuthOutcome.Authorized("tok-bob"))
            remote.verifiedEmailOverride = RemoteCloudResult.Success("bob@example.com")
            db.habitDao().insert(HabitEntity(name = "Alice Local Data", startDateIso = "2026-12-11"))

            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = fakeAuth,
                driveAuthClient = fakeDrive,
                remoteStorage = remote
            )

            controller.signInWithGoogle(context)
            awaitUntil {
                prefs.getSnapshot().cloudAccountV1.lastCloudStatus == CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name &&
                    !controller.uiState.value.isBusy
            }

            val snap = prefs.getSnapshot()
            assertThat(fakeDrive.invalidatedKeys).contains("sub_alice")
            assertThat(snap.cloudAccountV1.driveAuthorized).isFalse()
            assertThat(snap.cloudAccountV1.lastCloudStatus).isEqualTo(CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name)
            assertThat(controller.uiState.value.errorMessage).contains("instead of alice@example.com")
            assertThat(db.habitDao().getAllHabits()).hasSize(1)
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `25 fresh install auto-restores Mode B backup and preserves PASSWORD_ENCRYPTED mode without downgrade`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val alice = GoogleAccountProfile("sub_mode_b", "modeb@example.com", "Mode B", "Mode", "")
            db.habitDao().insert(HabitEntity(name = "Encrypted Cloud Habit", startDateIso = "2026-12-11"))
            prefs.update {
                it.copy(
                    onboardingCompleted = true,
                    cloudAccountV1 = CloudAccountExtensionSettings(
                        signedInAccountKey = alice.accountKey,
                        signedInEmail = alice.email,
                        driveAuthorized = true,
                        autoCloudBackupEnabled = true,
                        encryptionMode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED.name
                    )
                )
            }
            val uploaded = CloudBackupCoordinator.performBackup(
                context = context,
                db = db,
                prefs = prefs,
                accessToken = "tok-upload",
                accountKey = alice.accountKey,
                remoteStorage = remote,
                mode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
                passwordChars = "CorrectPass!2026".toCharArray(),
                includeVoiceAudio = false
            )
            assertThat(uploaded).isInstanceOf(CloudBackupOutcome.Uploaded::class.java)

            // Simulate fresh device install
            BackupManager.clearAllUserData(db, prefs, context, preserveCloudAccount = false)
            prefs.update { it.copy(onboardingCompleted = false) }
            assertThat(BackupManager.hasPopulatedDatabase(db)).isFalse()

            val fakeAuth = FakeGoogleAuthClient(outcome = GoogleSignInOutcome.Success(alice))
            val fakeDrive = FakeDriveAuthorizationClient(DriveAuthOutcome.Authorized("tok-restore"))
            remote.verifiedEmailOverride = RemoteCloudResult.Success(alice.email)

            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = fakeAuth,
                driveAuthClient = fakeDrive,
                remoteStorage = remote
            )

            controller.signInWithGoogle(context)
            awaitUntil { controller.uiState.value.activeModal is CloudAccountFlowModal.PasswordPromptForRestore && !controller.uiState.value.isBusy }

            val modal = controller.uiState.value.activeModal
            assertThat(modal).isInstanceOf(CloudAccountFlowModal.PasswordPromptForRestore::class.java)
            val gen = (modal as CloudAccountFlowModal.PasswordPromptForRestore).generation

            // Wrong password must fail safely without corrupting local state or clearing remote
            controller.restoreGeneration(gen, "WrongPassword".toCharArray(), navigateHomeOnSuccess = true)
            awaitUntil {
                val m = controller.uiState.value.activeModal as? CloudAccountFlowModal.PasswordPromptForRestore
                m?.errorMessage != null && !controller.uiState.value.isBusy
            }
            assertThat(controller.uiState.value.activeModal)
                .isInstanceOf(CloudAccountFlowModal.PasswordPromptForRestore::class.java)
            assertThat(db.habitDao().getAllHabits()).isEmpty()

            // Correct password restores data and preserves PASSWORD_ENCRYPTED mode (never silently downgrades to STANDARD)
            controller.restoreGeneration(gen, "CorrectPass!2026".toCharArray(), navigateHomeOnSuccess = true)
            awaitUntil { controller.uiState.value.pendingPostAuthNavigation == StartupDestination.HOME && !controller.uiState.value.isBusy }

            assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Encrypted Cloud Habit")
            val restoredSettings = prefs.getSnapshot()
            assertThat(restoredSettings.onboardingCompleted).isTrue()
            assertThat(restoredSettings.cloudAccountV1.encryptionMode)
                .isEqualTo(CloudBackupEncryptionMode.PASSWORD_ENCRYPTED.name)
            assertThat(restoredSettings.cloudAccountV1.unattendedPasswordConsentGranted).isFalse()
            assertThat(controller.uiState.value.pendingPostAuthNavigation).isEqualTo(StartupDestination.HOME)
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `26 existing local user triggers ConflictPrompt and preserves local data until explicit choice`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val alice = GoogleAccountProfile("sub_conflict", "conflict@example.com", "Alice", "Alice", "")
            db.habitDao().insert(HabitEntity(name = "Cloud Only Habit", startDateIso = "2026-12-11"))
            prefs.update {
                it.copy(
                    onboardingCompleted = true,
                    cloudAccountV1 = CloudAccountExtensionSettings(
                        signedInAccountKey = alice.accountKey,
                        signedInEmail = alice.email,
                        driveAuthorized = true
                    )
                )
            }
            CloudBackupCoordinator.performBackup(
                context = context,
                db = db,
                prefs = prefs,
                accessToken = "tok-c",
                accountKey = alice.accountKey,
                remoteStorage = remote,
                mode = CloudBackupEncryptionMode.STANDARD,
                includeVoiceAudio = false
            )

            // Now simulate a local user who already had different local data before signing in
            BackupManager.clearAllUserData(db, prefs, context, preserveCloudAccount = false)
            db.habitDao().insert(HabitEntity(name = "Local Pre-Auth Habit", startDateIso = "2026-12-11"))

            val fakeAuth = FakeGoogleAuthClient(outcome = GoogleSignInOutcome.Success(alice))
            val fakeDrive = FakeDriveAuthorizationClient(DriveAuthOutcome.Authorized("tok-c2"))
            remote.verifiedEmailOverride = RemoteCloudResult.Success(alice.email)
            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = fakeAuth,
                driveAuthClient = fakeDrive,
                remoteStorage = remote
            )

            controller.signInWithGoogle(context)
            awaitUntil { controller.uiState.value.activeModal is CloudAccountFlowModal.ConflictPrompt && !controller.uiState.value.isBusy }

            val modal = controller.uiState.value.activeModal
            assertThat(modal).isInstanceOf(CloudAccountFlowModal.ConflictPrompt::class.java)
            assertThat((modal as CloudAccountFlowModal.ConflictPrompt).conflictKind)
                .isEqualTo(AccountLinkConflictKind.RESOLVE_LOCAL_VS_CLOUD_CONFLICT)
            // Local data must remain intact while waiting for explicit user choice
            assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Local Pre-Auth Habit")

            // Choosing "Use Local Data & Sync" preserves local data without overwriting from cloud
            controller.updateCloudBackupPreferences(autoEnabled = true)
            awaitUntil { prefs.getSnapshot().cloudAccountV1.autoCloudBackupEnabled }
            controller.backupNow()
            awaitUntil { remote.files.size >= 2 && !controller.uiState.value.isBusy }
            assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Local Pre-Auth Habit")
            assertThat(remote.files.size).isAtLeast(2)
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `27 complete backup and restore covers tasks, goals, timetable, routines, trackers, focus, inbox, diary media, library, programs, commitments, ranks, and quotes`() = runTest {
        val goalId = db.goalDao().insertGoal(GoalEntity(title = "Run Marathon", targetDateIso = "2026-12-31"))
        db.goalDao().insertMilestones(listOf(MilestoneEntity(goalId = goalId, title = "Half Marathon")))
        val trackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(key = "custom_focus_score", name = "Focus Score", unit = "pts", dailyTarget = 10.0, isBuiltIn = false)
        )
        db.personalTrackerDao().insertLogs(
            listOf(TrackerLogEntity(trackerId = trackerId, dateIso = "2026-12-10", value = 9.0))
        )
        val habitId = db.habitDao().insert(
            HabitEntity(name = "Deep Work", startDateIso = "2026-12-11", linkedGoalId = goalId, linkedTrackerId = trackerId)
        )
        val routineId = db.routineDao().insertRoutine(RoutineEntity(name = "Morning Flow"))
        db.routineDao().insertCrossRefs(listOf(RoutineHabitCrossRef(routineId = routineId, habitId = habitId)))
        val taskId = db.taskDao().insert(TaskEntity(title = "Ship P2.1C", dateIso = "2026-12-11", linkedGoalId = goalId))
        db.plannerBlockDao().insert(
            PlannerBlockEntity(
                title = "Release Check",
                dateIso = "2026-12-11",
                startMinutes = 540,
                endMinutes = 600,
                linkedTaskId = taskId
            )
        )
        val batchId = db.timetableDao().insertBatch(
            TimetableBatchEntity(name = "Semester A", startDateIso = "2026-12-01", createdAtMillis = 1_000L)
        )
        db.timetableDao().insertAllEntries(
            listOf(
                TimetableEntryEntity(
                    batchId = batchId,
                    subject = "Algorithms",
                    dayOfWeek = 1,
                    startMinutes = 540,
                    endMinutes = 600,
                    effectiveFromDateIso = "2026-12-01"
                )
            )
        )
        db.focusSessionDao().insert(
            FocusSessionEntity(
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                plannedSeconds = 1500,
                elapsedSeconds = 1500,
                startedAtMillis = 10_000L,
                endedAtMillis = 11_500L,
                completed = true,
                linkedHabitId = habitId
            )
        )
        db.inboxDao().insert(InboxItemEntity(content = "Review OAuth SHA-1", createdAtMillis = 2_000L))
        db.commitmentChallengeDao().upsert(
            CommitmentChallengeEntity(
                habitId = habitId,
                habitNameSnapshot = "Deep Work",
                missedDateIso = "2026-12-01",
                commitmentText = "Complete 25m today",
                status = "ACTIVE"
            )
        )
        db.guidedProgramDao().upsert(
            GuidedProgramEnrollmentEntity(programId = "digital_detox", startDateIso = "2026-12-01", status = "ACTIVE")
        )
        db.libraryDao().insertAllReadingStates(
            listOf(BookReadingStateEntity(bookId = "deep_work", anchorSectionId = "sec_3", progressPercent = 45f))
        )
        db.libraryDao().insertAllHighlights(
            listOf(BookHighlightEntity(bookId = "deep_work", sectionId = "sec_3", selectedText = "Focus cleanly", note = "Important"))
        )
        db.libraryDao().insertAllBookmarks(
            listOf(BookBookmarkEntity(bookId = "deep_work", sectionId = "sec_3", title = "Ch 3"))
        )
        db.libraryDao().insertAllReadingSessions(
            listOf(BookReadingSessionEntity(bookId = "deep_work", dateIso = "2026-12-11", durationSeconds = 1200, startedAtMillis = 1_000L, endedAtMillis = 1_201_000L))
        )
        db.libraryDao().insertAllAppliedActions(
            listOf(BookAppliedActionEntity(bookId = "deep_work", sectionId = "sec_3", lessonKey = "lesson_1", actionType = "HABIT", titleSnapshot = "Time block"))
        )
        val journalId = db.journalDao().upsert(
            JournalEntryEntity(
                dateIso = "2026-12-11",
                title = "Diary Page",
                content = "Full cloud backup test",
                style = JournalStyle.FREE_WRITING
            )
        )
        val coverRel = DiaryMediaStorage.createNewRelativePath("cov", "jpg")
        val photoRel = DiaryMediaStorage.createNewRelativePath("img", "jpg")
        assertThat(
            DiaryMediaStorage.restoreMediaFromBackupBase64(
                context = context,
                relativePath = coverRel,
                payloadBase64 = Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP),
                encryptAtRest = false
            )
        ).isTrue()
        assertThat(
            DiaryMediaStorage.restoreMediaFromBackupBase64(
                context = context,
                relativePath = photoRel,
                payloadBase64 = Base64.encodeToString(byteArrayOf(5, 6, 7, 8), Base64.NO_WRAP),
                encryptAtRest = false
            )
        ).isTrue()
        db.diaryDao().insertAllNotebooks(
            listOf(
                DiaryNotebookEntity(
                    id = 10L,
                    slug = "travel_diary",
                    title = "Travel Diary",
                    customCoverPath = coverRel,
                    isLocked = true
                )
            )
        )
        db.diaryDao().insertAllEntryMeta(listOf(DiaryEntryMetaEntity(journalEntryId = journalId, notebookId = 10L)))
        db.diaryDao().insertAllAttachments(
            listOf(DiaryAttachmentEntity(journalEntryId = journalId, relativePath = photoRel, caption = "Mountain"))
        )
        db.diaryDao().insertAllDecorations(
            listOf(DiaryDecorationEntity(journalEntryId = journalId, decorationType = "STICKER", assetKey = "star_gold"))
        )
        db.diaryDao().insertAllSketches(
            listOf(DiarySketchEntity(journalEntryId = journalId, strokesJson = "[]"))
        )
        db.diaryDao().insertAllBookmarks(
            listOf(DiaryBookmarkEntity(journalEntryId = journalId, notebookId = 10L, label = "Fav Page"))
        )
        db.diaryDao().insertAllTemplates(
            listOf(DiaryTemplateEntity(id = "tpl_custom_1", name = "Evening Reset", bodyTemplate = "What went well?"))
        )
        val sampleQuoteIds = DailyQuoteCatalog.ALL_QUOTES.take(2).map { it.id }.toSet()
        prefs.update {
            it.copy(
                onboardingCompleted = true,
                favoriteQuoteIds = sampleQuoteIds,
                rankUnlockRecords = mapOf("rank_1_initiate" to "2026-12-11"),
                streakFreezeTokens = 2,
                notificationsEnabled = true
            )
        }

        val json = BackupManager.createBackupJson(db = db, prefs = prefs, includeVoiceAudio = true, context = context)
        BackupManager.clearAllUserData(db, prefs, context, preserveCloudAccount = false)

        val restored = BackupManager.restoreFromJson(rawJson = json, db = db, prefs = prefs, context = context)
        assertThat(restored.isSuccess).isTrue()
        assertThat(db.goalDao().getAllGoals().map { it.title }).containsExactly("Run Marathon")
        assertThat(db.goalDao().getAllMilestones().map { it.title }).containsExactly("Half Marathon")
        assertThat(db.routineDao().getAllRoutines().map { it.name }).containsExactly("Morning Flow")
        assertThat(db.taskDao().getAllTasks().map { it.title }).containsExactly("Ship P2.1C")
        assertThat(db.plannerBlockDao().getAllBlocks().map { it.title }).containsExactly("Release Check")
        assertThat(db.timetableDao().getAllBatches().map { it.name }).containsExactly("Semester A")
        assertThat(db.timetableDao().getAllEntries().map { it.subject }).containsExactly("Algorithms")
        assertThat(db.focusSessionDao().getAllSessions()).hasSize(1)
        assertThat(db.inboxDao().getAllItems().map { it.content }).containsExactly("Review OAuth SHA-1")
        assertThat(db.commitmentChallengeDao().getAllChallenges()).hasSize(1)
        assertThat(db.guidedProgramDao().getAllEnrollments().map { it.programId }).containsExactly("digital_detox")
        assertThat(db.libraryDao().getAllReadingStates()).hasSize(1)
        assertThat(db.libraryDao().getAllHighlights().map { it.selectedText }).containsExactly("Focus cleanly")
        assertThat(db.libraryDao().getAllBookmarks().map { it.title }).containsExactly("Ch 3")
        assertThat(db.diaryDao().getAllNotebooks().any { it.slug == "travel_diary" && it.isLocked && it.customCoverPath == coverRel }).isTrue()
        assertThat(DiaryMediaStorage.resolveMediaFile(context, coverRel)?.exists()).isTrue()
        assertThat(DiaryMediaStorage.resolveMediaFile(context, photoRel)?.exists()).isTrue()
        assertThat(db.diaryDao().getAllDecorations().map { it.assetKey }).containsExactly("star_gold")
        assertThat(db.diaryDao().getAllSketches()).hasSize(1)
        assertThat(db.diaryDao().getAllTemplates().map { it.id }).contains("tpl_custom_1")

        val restoredSettings = prefs.getSnapshot()
        assertThat(restoredSettings.favoriteQuoteIds).containsExactlyElementsIn(sampleQuoteIds)
        assertThat(restoredSettings.rankUnlockRecords).containsKey("rank_1_initiate")
        assertThat(restoredSettings.streakFreezeTokens).isEqualTo(2)
        assertThat(restoredSettings.notificationsEnabled).isTrue()
    }

    @Test
    fun `28 p21d error classifier separates true user cancellation from gms config, cooldown, and network errors without PII`() {
        val pureCancel = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.classifyCancellation(
            rawType = "android.credentials.GetCredentialException.TYPE_USER_CANCELED",
            rawMessage = "Activity is cancelled by the user."
        )
        assertThat(pureCancel).isEqualTo(GoogleSignInOutcome.Cancelled)

        val shaMismatch = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.classifyCancellation(
            rawType = "android.credentials.GetCredentialException.TYPE_USER_CANCELED",
            rawMessage = "Caller not whitelisted / [28444] developer_error SHA-1 mismatch"
        )
        assertThat(shaMismatch).isInstanceOf(GoogleSignInOutcome.Failed::class.java)
        assertThat((shaMismatch as GoogleSignInOutcome.Failed).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH)

        val cooldown = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.classifyCancellation(
            rawType = "TYPE_USER_CANCELED",
            rawMessage = "Prompt suppressed due to cooldown [28432]"
        )
        assertThat(cooldown).isInstanceOf(GoogleSignInOutcome.Failed::class.java)
        assertThat((cooldown as GoogleSignInOutcome.Failed).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.GMS_RATE_LIMITED_OR_COOLDOWN)

        val blocked28436 = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.classifyCancellation(
            rawType = "android.credentials.GetCredentialException.TYPE_USER_CANCELED",
            rawMessage = "[28436] Caller has been temporarily blocked due to too many canceled sign-in prompts."
        )
        assertThat(blocked28436).isInstanceOf(GoogleSignInOutcome.Failed::class.java)
        assertThat((blocked28436 as GoogleSignInOutcome.Failed).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.GMS_RATE_LIMITED_OR_COOLDOWN)

        val sanitized = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.sanitizeNonPiiDetail(
            "[28444] Developer console is not set up correctly for user@example.com token eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxMjMifQ.sig"
        )
        assertThat(sanitized).contains("[28444]")
        assertThat(sanitized).doesNotContain("user@example.com")
        assertThat(sanitized).doesNotContain("eyJhbGciOiJSUzI1NiJ9")

        val network = `in`.evorez.executing.data.cloud.GoogleCredentialErrorClassifier.classifyCancellation(
            rawType = "TYPE_USER_CANCELED",
            rawMessage = "7: Network timeout"
        )
        assertThat(network).isInstanceOf(GoogleSignInOutcome.Failed::class.java)
        assertThat((network as GoogleSignInOutcome.Failed).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.NETWORK_ERROR)

        val diag = `in`.evorez.executing.data.cloud.AuthDiagnosticSnapshot(
            code = `in`.evorez.executing.data.cloud.AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH,
            detail = "GetCredentialCancellationException"
        )
        val summary = diag.toCopyableNonPiiSummary()
        assertThat(summary).contains("GMS_CONFIG_OR_TEST_USER")
        assertThat(summary).doesNotContain("@")
    }

    @Test
    fun `29 p21d preflight play services check surfaces unavailable and update required cleanly`() = runTest {
        val unavailableClient = `in`.evorez.executing.data.cloud.AndroidGoogleAuthClient(
            playServicesChecker = object : `in`.evorez.executing.data.cloud.PlayServicesAvailabilityChecker {
                override fun check(context: Context) = `in`.evorez.executing.data.cloud.PlayServicesStatus.UNAVAILABLE
            }
        )
        val resUnavailable = unavailableClient.signInWithChooser(context)
        assertThat(resUnavailable).isInstanceOf(GoogleSignInOutcome.ProviderUnavailable::class.java)
        assertThat((resUnavailable as GoogleSignInOutcome.ProviderUnavailable).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.PLAY_SERVICES_UNAVAILABLE)

        val updateClient = `in`.evorez.executing.data.cloud.AndroidGoogleAuthClient(
            playServicesChecker = object : `in`.evorez.executing.data.cloud.PlayServicesAvailabilityChecker {
                override fun check(context: Context) = `in`.evorez.executing.data.cloud.PlayServicesStatus.UPDATE_REQUIRED
            }
        )
        val resUpdate = updateClient.signInWithChooser(context)
        assertThat(resUpdate).isInstanceOf(GoogleSignInOutcome.ProviderUnavailable::class.java)
        assertThat((resUpdate as GoogleSignInOutcome.ProviderUnavailable).diagnosticCode)
            .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED)
    }

    @Test
    fun `30 p21d single flight guard deduplicates rapid double tap signInWithGoogle and uses explicit chooser`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            var chooserCalls = 0
            val slowAuth = object : GoogleAuthClient {
                override fun isConfigured(context: Context): Boolean = true
                override suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome =
                    GoogleSignInOutcome.Failed("Unexpected fallback call")
                override suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome {
                    chooserCalls++
                    delay(120)
                    return GoogleSignInOutcome.Cancelled
                }
                override suspend fun signOut(context: Context) = Unit
            }
            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = slowAuth,
                driveAuthClient = FakeDriveAuthorizationClient(),
                remoteStorage = remote
            )

            controller.signInWithGoogle(context)
            controller.signInWithGoogle(context)
            controller.signInWithGoogle(context)
            awaitUntil { !controller.uiState.value.isBusy }

            assertThat(chooserCalls).isEqualTo(1)
            assertThat(controller.uiState.value.consecutiveCancelCount).isEqualTo(1)
            assertThat(controller.uiState.value.lastDiagnostic?.code)
                .isEqualTo(`in`.evorez.executing.data.cloud.AuthDiagnosticCode.USER_CANCELLED)
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `31 p21d controller retries expired token on Unauthorized during backup and cleans credentials on signOut delete`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val alice = GoogleAccountProfile("sub_retry", "retry@example.com", "Retry", "Retry", "")
            db.habitDao().insert(HabitEntity(name = "Retry Habit", startDateIso = "2026-12-11"))
            prefs.update {
                it.copy(
                    onboardingCompleted = true,
                    cloudAccountV1 = CloudAccountExtensionSettings(
                        signedInAccountKey = alice.accountKey,
                        signedInEmail = alice.email,
                        driveAuthorized = true
                    )
                )
            }
            val engine = SelectiveCryptoEngine(keyProvider = InMemoryKeyProvider())
            CloudBackupCredentialStore.saveWrappedPassword(context, alice.accountKey, "pw123".toCharArray(), engine)

            var refreshCalls = 0
            val refreshingDrive = object : DriveAuthorizationClient {
                override suspend fun authorizeDriveAppData(
                    context: Context,
                    email: String,
                    accountKey: String,
                    forceRefresh: Boolean
                ): DriveAuthOutcome {
                    if (forceRefresh) {
                        refreshCalls++
                        remote.uploadError = null
                        return DriveAuthOutcome.Authorized("tok-fresh")
                    }
                    return DriveAuthOutcome.Authorized("tok-stale")
                }

                override fun parseConsentActivityResult(context: Context, accountKey: String, data: Intent?) =
                    DriveAuthOutcome.Cancelled
                override fun invalidateToken(accountKey: String) = Unit
                override suspend fun disconnectAndRevoke(context: Context, accountKey: String, email: String) = Unit
            }

            remote.verifiedEmailOverride = RemoteCloudResult.Success(alice.email)
            remote.uploadError = RemoteCloudError.Unauthorized("Expired")

            val controller = CloudAccountController(
                appContext = context,
                db = db,
                prefs = prefs,
                scope = scope,
                googleAuthClient = FakeGoogleAuthClient(outcome = GoogleSignInOutcome.Success(alice)),
                driveAuthClient = refreshingDrive,
                remoteStorage = remote
            )

            controller.backupNow()
            awaitUntil { remote.uploadCount == 1 && !controller.uiState.value.isBusy }
            assertThat(refreshCalls).isEqualTo(1)
            assertThat(controller.uiState.value.statusMessage).contains("verified")

            controller.deleteLocalDataOnly(alsoSignOut = true)
            awaitUntil { !prefs.getSnapshot().cloudAccountV1.isSignedIn && !controller.uiState.value.isBusy }
            assertThat(CloudBackupCredentialStore.hasWrappedPassword(context, alice.accountKey)).isFalse()
        } finally {
            // Join, not just cancel: a coroutine still running when @After closes the database
            // throws inside the test scope and is reported against whatever test starts next.
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `32 p21d external auth flow protects AppLock suppression across transient focus bounces`() {
        val appLock = `in`.evorez.executing.platform.security.AppLockManager
        appLock.clearSuppressRelock()
        appLock.unlock()

        appLock.beginExternalAuthFlow()
        appLock.onActivityWindowFocusGained()
        appLock.onActivityStopped(isChangingConfigurations = false, appLockEnabled = true)
        assertThat(appLock.isUnlocked.value).isTrue()

        appLock.endExternalAuthFlow()
        appLock.onActivityStopped(isChangingConfigurations = false, appLockEnabled = true)
        assertThat(appLock.isUnlocked.value).isFalse()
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
