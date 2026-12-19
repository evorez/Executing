package `in`.evorez.executing

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.SmartPasteParseGuard
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.engine.SmartPasteSeparatorMode
import `in`.evorez.executing.platform.security.AppLockAuthErrorKind
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DeviceCredentialStatus
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LauncherWidgetConfig
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase9SecurityRegressionTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
        AppLockManager.clearSuppressRelock()
        AppLockManager.clearOneTimeAlarmGrants()
        AppLockManager.lock()
    }

    @After
    fun tearDown() {
        AppLockManager.clearSuppressRelock()
        AppLockManager.clearOneTimeAlarmGrants()
        AppLockManager.lock()
        db.close()
    }

    // --- Area 1: App Lock Recovery & Relock Suppression ---

    @Test
    fun `credential classification distinguishes temporary biometric loss from screen lock removal`() {
        assertThat(
            AppLockManager.classifyCredentialSignals(
                biometricCanAuth = BiometricManager.BIOMETRIC_SUCCESS,
                keyguardIsDeviceSecure = true
            )
        ).isEqualTo(DeviceCredentialStatus.AVAILABLE)

        // Biometric hardware unavailable/not enrolled, but PIN/pattern screen lock is still set
        assertThat(
            AppLockManager.classifyCredentialSignals(
                biometricCanAuth = BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
                keyguardIsDeviceSecure = true
            )
        ).isEqualTo(DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE)

        assertThat(
            AppLockManager.classifyCredentialSignals(
                biometricCanAuth = BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
                keyguardIsDeviceSecure = true
            )
        ).isEqualTo(DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE)

        // Both biometric and device credential absent
        assertThat(
            AppLockManager.classifyCredentialSignals(
                biometricCanAuth = BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
                keyguardIsDeviceSecure = false
            )
        ).isEqualTo(DeviceCredentialStatus.CREDENTIAL_REMOVED)

        // Indeterminate KeyguardManager state must not misclassify as removed
        assertThat(
            AppLockManager.classifyCredentialSignals(
                biometricCanAuth = BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
                keyguardIsDeviceSecure = null
            )
        ).isEqualTo(DeviceCredentialStatus.UNKNOWN)
    }

    @Test
    fun `biometric error classification never treats temporary failures or lockouts as credential removal`() {
        assertThat(
            AppLockManager.classifyBiometricError(
                BiometricPrompt.ERROR_USER_CANCELED,
                DeviceCredentialStatus.AVAILABLE
            )
        ).isEqualTo(AppLockAuthErrorKind.CANCELLED)

        assertThat(
            AppLockManager.classifyBiometricError(
                BiometricPrompt.ERROR_LOCKOUT,
                DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
            )
        ).isEqualTo(AppLockAuthErrorKind.LOCKOUT)

        assertThat(
            AppLockManager.classifyBiometricError(
                BiometricPrompt.ERROR_HW_UNAVAILABLE,
                DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
            )
        ).isEqualTo(AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE)

        // Even ERROR_NO_BIOMETRICS stays temporary if device PIN/pattern exists
        assertThat(
            AppLockManager.classifyBiometricError(
                BiometricPrompt.ERROR_NO_BIOMETRICS,
                DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
            )
        ).isEqualTo(AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE)

        assertThat(
            AppLockManager.classifyBiometricError(
                BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                DeviceCredentialStatus.CREDENTIAL_REMOVED
            )
        ).isEqualTo(AppLockAuthErrorKind.CREDENTIAL_REMOVED)
    }

    @Test
    fun `window focus return clears unused relock suppression so a subsequent Home press locks`() {
        AppLockManager.unlock()
        val startNs = 10_000_000_000L
        AppLockManager.suppressNextRelockForSystemActivityAt(nowNs = startNs)

        // Simulates user cancelling an in-window dialog/chooser without stopping the activity
        AppLockManager.onActivityWindowFocusGained()

        // Subsequent background transition must re-lock immediately
        AppLockManager.onActivityStoppedAt(
            isChangingConfigurations = false,
            appLockEnabled = true,
            nowNs = startNs + 100_000L
        )
        assertThat(AppLockManager.isUnlocked.value).isFalse()
    }

    // --- Area 2: Authenticated Alarm & Widget Actions ---

    @Test
    fun `one-time alarm grant authorizes exactly once for matching habit and date and rejects replay or spoofing`() {
        val nowElapsedMs = 500_000L
        val token = AppLockManager.issueOneTimeAlarmGrant(habitId = 42L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs)

        // Wrong habit or date must not succeed
        assertThat(
            AppLockManager.consumeOneTimeAlarmGrant(token = token, habitId = 99L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs + 100L)
        ).isFalse()

        // Fresh valid grant works once
        val validToken = AppLockManager.issueOneTimeAlarmGrant(habitId = 42L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs)
        assertThat(
            AppLockManager.consumeOneTimeAlarmGrant(token = validToken, habitId = 42L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs + 500L)
        ).isTrue()

        // Replay of the same grant is rejected
        assertThat(
            AppLockManager.consumeOneTimeAlarmGrant(token = validToken, habitId = 42L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs + 600L)
        ).isFalse()

        // Expired grant is rejected
        val expiredToken = AppLockManager.issueOneTimeAlarmGrant(habitId = 7L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs)
        assertThat(
            AppLockManager.consumeOneTimeAlarmGrant(
                token = expiredToken,
                habitId = 7L,
                dateIso = "2026-12-11",
                nowElapsedMs = nowElapsedMs + AppLockManager.ALARM_GRANT_TTL_MS + 1L
            )
        ).isFalse()

        // Blank / externally guessed token is rejected
        assertThat(
            AppLockManager.consumeOneTimeAlarmGrant(token = "authenticated=true", habitId = 7L, dateIso = "2026-12-11", nowElapsedMs = nowElapsedMs)
        ).isFalse()
    }

    // --- Area 3: Backup Size Compatibility ---

    @Test
    fun `createBackupJson guarantees exported payload fits MAX_BACKUP_BYTES and validates cleanly`() = runTest {
        val exported = BackupManager.createBackupJson(db, prefs)
        assertThat(exported.toByteArray(Charsets.UTF_8).size.toLong()).isAtMost(BackupManager.MAX_BACKUP_BYTES)
        assertThat(BackupManager.validateAndPreview(exported, fixedDate))
            .isInstanceOf(BackupValidationResult.Valid::class.java)
    }

    // --- Area 4: Interrupted Data Deletion Recovery ---

    @Test
    fun `interrupted deletion marker completes wipe on startup recovery without touching external backups`() = runTest {
        db.habitDao().insert(
            HabitEntity(
                name = "Sensitive Habit",
                startDateIso = "2026-12-11",
                createdAtMillis = 1000L
            )
        )
        prefs.replaceAll(AppSettings(appLockEnabled = true, onboardingCompleted = true))
        LauncherWidgetBindingStore.saveConfig(
            context,
            appWidgetId = 888,
            config = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.GOALS_PROGRESS)
                .copy(selectedGoalId = 12L, selectedTrackerKey = "water")
        )

        val journalFile = BackupManager.defaultRestoreJournalFile(context)
        val deletionFile = BackupManager.pendingDeletionFileFor(journalFile).apply {
            parentFile?.mkdirs()
            writeText("""{"status":"pending"}""")
        }
        // Also simulate a stale restore journal alongside the deletion marker
        journalFile.writeText("""{"stale":true}""")
        val externalBackup = File(context.noBackupFilesDir, "user_external_backup_p9.json").apply {
            writeText("""{"external":true}""")
        }

        val recovered = BackupManager.recoverPendingRestoreIfNeeded(
            db = db,
            prefs = prefs,
            journalFile = journalFile,
            context = context
        )

        assertThat(recovered).isTrue()
        assertThat(deletionFile.exists()).isFalse()
        assertThat(journalFile.exists()).isFalse()
        assertThat(db.habitDao().getAllHabits()).isEmpty()
        assertThat(prefs.getSnapshot().appLockEnabled).isFalse()
        assertThat(LauncherWidgetBindingStore.getConfig(context, 888)?.selectedGoalId).isNull()
        assertThat(LauncherWidgetBindingStore.getConfig(context, 888)?.selectedTrackerKey).isNull()
        assertThat(externalBackup.exists()).isTrue()

        externalBackup.delete()
    }

    // --- Area 5: Smart Paste Race Guard, 1000-Item Parser, and Large Draft Safety ---

    @Test
    fun `smart paste parse guard drops stale out-of-order async results`() {
        assertThat(
            SmartPasteParseGuard.shouldAcceptResult(
                requestGeneration = 2L,
                latestGeneration = 3L,
                requestRawText = "Task A",
                currentRawText = "Task A\nTask B",
                requestSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                currentSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                requestCustomSeparator = "",
                currentCustomSeparator = ""
            )
        ).isFalse()

        assertThat(
            SmartPasteParseGuard.shouldAcceptResult(
                requestGeneration = 3L,
                latestGeneration = 3L,
                requestRawText = "Task A",
                currentRawText = "Task B",
                requestSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                currentSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                requestCustomSeparator = "",
                currentCustomSeparator = ""
            )
        ).isFalse()

        assertThat(
            SmartPasteParseGuard.shouldAcceptResult(
                requestGeneration = 3L,
                latestGeneration = 3L,
                requestRawText = "Task A\nTask B",
                currentRawText = "Task A\nTask B",
                requestSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                currentSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
                requestCustomSeparator = "",
                currentCustomSeparator = ""
            )
        ).isTrue()
    }

    @Test
    fun `smart paste preserves 1000-item capacity and keeps large drafts non-parcelable`() {
        val thousandTasks = (1..SmartPasteParser.MAX_PARSED_ITEMS).joinToString("\n") { "Task $it" }
        val result = SmartPasteParser.parse(thousandTasks)
        assertThat(result.limitExceededMessage).isNull()
        assertThat(result.items).hasSize(SmartPasteParser.MAX_PARSED_ITEMS)

        // SmartPasteDraft is ViewModel-scoped and never Parcelable/Serializable for SavedState bundles
        val largeDraft = SmartPasteDraft(rawText = "x".repeat(SmartPasteParser.MAX_INPUT_CHARS), candidates = result.items)
        assertThat(largeDraft.rawText.length).isEqualTo(SmartPasteParser.MAX_INPUT_CHARS)
        assertThat(android.os.Parcelable::class.java.isAssignableFrom(SmartPasteDraft::class.java)).isFalse()
        assertThat(java.io.Serializable::class.java.isAssignableFrom(SmartPasteDraft::class.java)).isFalse()
    }
}
