package `in`.evorez.executing

import `in`.evorez.executing.ui.savePlannerBlock
import `in`.evorez.executing.ui.saveTask
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.platform.notifications.BootTimezoneReceiver
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.AppLockToggleDecision
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.navigation.DeepLinkValidator
import `in`.evorez.executing.ui.navigation.ValidatedDeepLink
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LauncherWidgetConfig
import `in`.evorez.executing.widget.LauncherWidgetMetadata
import `in`.evorez.executing.widget.LauncherWidgetPrivacyPolicy
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase8SecurityRegressionTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val fixedClock = FixedExecutingClock(fixedDate)
    private lateinit var repo: ExecutingRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
        repo = ExecutingRepository(db, clock = fixedClock)
        AppLockManager.clearSuppressRelock()
        AppLockManager.lock()
    }

    @After
    fun tearDown() {
        AppLockManager.clearSuppressRelock()
        AppLockManager.lock()
        db.close()
    }

    // --- E8-A: App Lock ---

    @Test
    fun `app lock toggle evaluation enforces device auth and lockout safety`() {
        assertThat(
            AppLockManager.evaluateToggle(
                desiredEnabled = true,
                deviceAuthAvailable = false,
                hasActivity = true
            )
        ).isInstanceOf(AppLockToggleDecision.Rejected::class.java)

        val enableReq = AppLockManager.evaluateToggle(
            desiredEnabled = true,
            deviceAuthAvailable = true,
            hasActivity = true
        )
        assertThat(enableReq).isInstanceOf(AppLockToggleDecision.RequireAuthentication::class.java)
        assertThat((enableReq as AppLockToggleDecision.RequireAuthentication).targetEnabled).isTrue()

        val disableReq = AppLockManager.evaluateToggle(
            desiredEnabled = false,
            deviceAuthAvailable = true,
            hasActivity = true
        )
        assertThat(disableReq).isInstanceOf(AppLockToggleDecision.RequireAuthentication::class.java)
        assertThat((disableReq as AppLockToggleDecision.RequireAuthentication).targetEnabled).isFalse()

        assertThat(
            AppLockManager.evaluateToggle(
                desiredEnabled = false,
                deviceAuthAvailable = false,
                hasActivity = true
            )
        ).isEqualTo(AppLockToggleDecision.ApplyDirectly(targetEnabled = false))
    }

    @Test
    fun `relock suppression expires after timeout and clears on explicit failure cleanup`() {
        AppLockManager.unlock()
        val startNs = 1_000_000_000L
        AppLockManager.suppressNextRelockForSystemActivityAt(nowNs = startNs)

        // Within 10s system picker window -> stays unlocked and consumes suppression
        AppLockManager.onActivityStoppedAt(
            isChangingConfigurations = false,
            appLockEnabled = true,
            nowNs = startNs + 1_000_000_000L
        )
        assertThat(AppLockManager.isUnlocked.value).isTrue()

        // Expired (> SUPPRESS_RELOCK_TIMEOUT_NS) -> locks as expected
        AppLockManager.suppressNextRelockForSystemActivityAt(nowNs = startNs)
        AppLockManager.onActivityStoppedAt(
            isChangingConfigurations = false,
            appLockEnabled = true,
            nowNs = startNs + AppLockManager.SUPPRESS_RELOCK_TIMEOUT_NS + 1L
        )
        assertThat(AppLockManager.isUnlocked.value).isFalse()

        // Failed external launch clears suppression immediately
        AppLockManager.unlock()
        AppLockManager.suppressNextRelockForSystemActivityAt(nowNs = startNs)
        AppLockManager.clearSuppressRelock()
        AppLockManager.onActivityStoppedAt(
            isChangingConfigurations = false,
            appLockEnabled = true,
            nowNs = startNs + 500_000L
        )
        assertThat(AppLockManager.isUnlocked.value).isFalse()
    }

    // --- E8-B: Privacy ---

    @Test
    fun `app lock takes precedence over per-widget reveal overrides across widgets and previews`() {
        val revealedOverride = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.MOCHI_DAILY_PROGRESS)
            .copy(hideSensitiveOverride = false)

        val lockedPrefs = AppSettings(appLockEnabled = true, hideSensitiveWidgets = false)
        assertThat(LauncherWidgetPrivacyPolicy.resolveHideDetails(revealedOverride, lockedPrefs)).isTrue()

        val unlockedPrefs = AppSettings(appLockEnabled = false, hideSensitiveWidgets = true)
        assertThat(LauncherWidgetPrivacyPolicy.resolveHideDetails(revealedOverride, unlockedPrefs)).isFalse()

        val journalCfg = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.JOURNAL_REFLECTION)
            .copy(hideSensitiveOverride = false)
        val journalUnlockedButHidden = AppSettings(
            appLockEnabled = false,
            hideSensitiveWidgets = false,
            showJournalPreviews = false
        )
        assertThat(
            LauncherWidgetPrivacyPolicy.resolveJournalHideDetails(journalCfg, journalUnlockedButHidden)
        ).isTrue()

        // Verify previously missing progress/focus/tracker widgets support privacy override
        assertThat(LauncherWidgetMetadata.specFor(UniversalWidgetKind.MOCHI_DAILY_PROGRESS).supportsPrivacyOverride).isTrue()
        assertThat(LauncherWidgetMetadata.specFor(UniversalWidgetKind.AURA_FOCUS_DISCIPLINE).supportsPrivacyOverride).isTrue()
        assertThat(LauncherWidgetMetadata.specFor(UniversalWidgetKind.MOCHI_HYDRATION_PULSE).supportsPrivacyOverride).isTrue()
    }

    // --- E8-C: Backup Safety ---

    @Test
    fun `bounded backup stream reader rejects oversized payloads without reading unbounded memory`() {
        val overLimitBytes = ByteArray(1024) { 'a'.code.toByte() }
        val result = BackupManager.readBoundedBackupUtf8(
            input = ByteArrayInputStream(overLimitBytes),
            maxBytes = 512L
        )
        assertThat(result.isFailure).isTrue()

        val emptyResult = BackupManager.readBoundedBackupUtf8(
            input = ByteArrayInputStream(ByteArray(0)),
            maxBytes = 512L
        )
        assertThat(emptyResult.isFailure).isTrue()

        val validJson = """{"app":"EXECUTING"}"""
        val okResult = BackupManager.readBoundedBackupUtf8(
            input = ByteArrayInputStream(validJson.toByteArray(Charsets.UTF_8)),
            maxBytes = 512L
        )
        assertThat(okResult.getOrNull()).isEqualTo(validJson)
    }

    @Test
    fun `backup validation rejects invalid or implausible watermark dates`() = runTest {
        val baseJson = BackupManager.createBackupJson(db, prefs)
        val parsed = Json.parseToJsonElement(baseJson).jsonObject

        fun resignWithWatermark(watermark: String): String {
            val dataObj = parsed["data"]!!.jsonObject.toMutableMap()
            val settingsObj = dataObj["settings"]!!.jsonObject.toMutableMap()
            settingsObj["streakHighestObservedDateIso"] = JsonPrimitive(watermark)
            dataObj["settings"] = JsonObject(settingsObj)
            val newData = JsonObject(dataObj)
            val canonical = Json { encodeDefaults = false }.encodeToString(JsonObject.serializer(), newData)
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(canonical.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val env = parsed.toMutableMap()
            env["data"] = newData
            env["checksumSha256"] = JsonPrimitive(hash)
            return Json.encodeToString(JsonObject.serializer(), JsonObject(env))
        }

        val malformed = resignWithWatermark("not-a-date")
        assertThat(BackupManager.validateAndPreview(malformed, fixedDate))
            .isInstanceOf(BackupValidationResult.Invalid::class.java)

        val futureWatermark = resignWithWatermark("2099-01-01")
        assertThat(BackupManager.validateAndPreview(futureWatermark, fixedDate))
            .isInstanceOf(BackupValidationResult.Invalid::class.java)

        val ancientWatermark = resignWithWatermark("1999-01-01")
        assertThat(BackupManager.validateAndPreview(ancientWatermark, fixedDate))
            .isInstanceOf(BackupValidationResult.Invalid::class.java)
    }

    @Test
    fun `backup restore preserves local app lock, keeps higher watermark, and scrubs local paths`() = runTest {
        val backupJson = BackupManager.createBackupJson(
            db = db,
            prefs = prefs.also {
                it.replaceAll(
                    AppSettings(
                        appLockEnabled = false,
                        profilePhotoPath = "/data/user/0/evil/files/avatar.jpg",
                        cloudSyncEnabled = true,
                        cloudSyncUri = "content://evil/sync.json",
                        lastCloudSyncAtMillis = 123456L,
                        streakHighestObservedDateIso = "2026-12-05"
                    )
                )
            }
        )

        // Local device has App Lock enabled and a higher clock watermark
        prefs.replaceAll(
            AppSettings(
                appLockEnabled = true,
                streakHighestObservedDateIso = "2026-12-11"
            )
        )

        val res = BackupManager.restoreFromJson(backupJson, db, prefs)
        assertThat(res.isSuccess).isTrue()

        val after = prefs.getSnapshot()
        assertThat(after.appLockEnabled).isTrue()
        assertThat(after.streakHighestObservedDateIso).isEqualTo("2026-12-11")
        assertThat(after.profilePhotoPath).isEmpty()
        assertThat(after.cloudSyncEnabled).isFalse()
        assertThat(after.cloudSyncUri).isEmpty()
        assertThat(after.lastCloudSyncAtMillis).isEqualTo(0L)
    }

    // --- E8-D: Smart Paste Stability ---

    @Test
    fun `smart paste enforces limits with explicit feedback and never silently truncates`() = runTest {
        val overCharInput = "a".repeat(SmartPasteParser.MAX_INPUT_CHARS + 1)
        val overCharResult = SmartPasteParser.parse(overCharInput)
        assertThat(overCharResult.items).isEmpty()
        assertThat(overCharResult.limitExceededMessage).isNotNull()

        val overBatchInput = (1..(SmartPasteParser.MAX_PARSED_ITEMS + 1)).joinToString("\n") { "Task $it" }
        val overBatchResult = SmartPasteParser.parse(overBatchInput)
        assertThat(overBatchResult.items).isEmpty()
        assertThat(overBatchResult.limitExceededMessage).isNotNull()

        val overBatchEntries = (1..(SmartPasteParser.MAX_PARSED_ITEMS + 1)).map {
            SmartPasteImportEntry("Task $it")
        }
        val repoOutcome = repo.importSmartPasteBatch(
            entries = overBatchEntries,
            bulkSettings = SmartPasteBulkSettings(dateIso = fixedDate.toString())
        )
        assertThat(repoOutcome).isInstanceOf(SmartPasteBatchOutcome.InvalidInput::class.java)
    }

    // --- E8-E: Complete Data Deletion ---

    @Test
    fun `clearAllUserData removes local artifacts, journals, and widget goal links without touching external backups`() = runTest {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val reportFile = File(reportsDir, "executing_report_1.png").apply { writeText("png") }
        val shareCard = File(reportsDir, "executing_rank_card_1.png").apply { writeText("card") }
        val avatarFile = File(context.filesDir, "profile_12345.jpg").apply { writeText("jpg") }
        val journalFile = BackupManager.defaultRestoreJournalFile(context).apply {
            parentFile?.mkdirs()
            writeText("{corrupt_or_pending}")
        }
        val externalBackup = File(context.noBackupFilesDir, "user_external_backup.json").apply {
            writeText("""{"external":true}""")
        }

        LauncherWidgetBindingStore.saveConfig(
            context,
            appWidgetId = 777,
            config = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.GOALS_PROGRESS).copy(selectedGoalId = 42L)
        )
        prefs.replaceAll(AppSettings(appLockEnabled = true, profilePhotoPath = avatarFile.absolutePath))

        BackupManager.clearAllUserData(db, prefs, context = context, journalFile = journalFile)

        assertThat(reportFile.exists()).isFalse()
        assertThat(shareCard.exists()).isFalse()
        assertThat(avatarFile.exists()).isFalse()
        assertThat(journalFile.exists()).isFalse()
        assertThat(externalBackup.exists()).isTrue()
        assertThat(LauncherWidgetBindingStore.getConfig(context, 777)?.selectedGoalId).isNull()
        assertThat(prefs.getSnapshot().appLockEnabled).isFalse()

        externalBackup.delete()
    }

    // --- E8-F: Input & Repository Integrity ---

    @Test
    fun `csvEscape neutralizes formula injection while preserving legitimate numeric fields`() {
        assertThat(CsvExporter.csvEscape("=SUM(A1:A2)")).isEqualTo("'=SUM(A1:A2)")
        assertThat(CsvExporter.csvEscape("+cmd|' /C calc'!A0")).isEqualTo("'+cmd|' /C calc'!A0")
        assertThat(CsvExporter.csvEscape("-1+1")).isEqualTo("'-1+1")
        assertThat(CsvExporter.csvEscape("@SUM(1+1)")).isEqualTo("'@SUM(1+1)")
        assertThat(CsvExporter.csvEscape("\t=1+1")).isEqualTo("'\t=1+1")
        assertThat(CsvExporter.csvEscape(" =1+1")).isEqualTo("' =1+1")

        // Legitimate numeric values remain untouched
        assertThat(CsvExporter.csvEscape("-5")).isEqualTo("-5")
        assertThat(CsvExporter.csvEscape("-12.5")).isEqualTo("-12.5")
        assertThat(CsvExporter.csvEscape("+3.14")).isEqualTo("+3.14")
        assertThat(CsvExporter.csvEscape("42.0")).isEqualTo("42.0")
    }

    @Test
    fun `deep link validator rejects malformed calendar dates, tracker keys, and unknown routes`() {
        assertThat(DeepLinkValidator.sanitizeCalendarDateIso("2026-12-11")).isEqualTo("2026-12-11")
        assertThat(DeepLinkValidator.sanitizeCalendarDateIso("not-a-date")).isNull()
        assertThat(DeepLinkValidator.sanitizeCalendarDateIso("1899-01-01")).isNull()

        assertThat(DeepLinkValidator.sanitizeTrackerKey("water")).isEqualTo("water")
        assertThat(DeepLinkValidator.sanitizeTrackerKey("custom_1700000000")).isEqualTo("custom_1700000000")
        assertThat(DeepLinkValidator.sanitizeTrackerKey("../bad/Key!")).isNull()

        assertThat(DeepLinkValidator.parseRoute("trackers/water"))
            .isEqualTo(ValidatedDeepLink.Trackers("water"))
        assertThat(DeepLinkValidator.parseRoute("trackers/BAD!KEY"))
            .isEqualTo(ValidatedDeepLink.Trackers(null))
        assertThat(DeepLinkValidator.parseRoute("calendar/invalid"))
            .isEqualTo(ValidatedDeepLink.Calendar(null))
        assertThat(DeepLinkValidator.parseRoute("goal_detail/-5"))
            .isEqualTo(ValidatedDeepLink.Static("goals"))
        assertThat(DeepLinkValidator.parseRoute("arbitrary/unknown/route")).isNull()
    }

    @Test
    fun `planner blocks and saveTask enforce today-yesterday and clock-rollback completion limits`() = runTest {
        val oldBlockId = repo.savePlannerBlock(
            PlannerBlockEntity(
                title = "Old Block",
                dateIso = "2026-12-08",
                startMinutes = 540,
                endMinutes = 600,
                isCompleted = true
            )
        )
        val savedOldBlock = db.plannerBlockDao().getBlock(oldBlockId)!!
        assertThat(savedOldBlock.isCompleted).isFalse()

        val oldToggle = repo.togglePlannerBlockGuarded(savedOldBlock)
        assertThat(oldToggle.allowed).isFalse()
        assertThat(oldToggle.reason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY)

        val todayBlockId = repo.savePlannerBlock(
            PlannerBlockEntity(
                title = "Today Block",
                dateIso = "2026-12-11",
                startMinutes = 600,
                endMinutes = 660
            )
        )
        val todayBlock = db.plannerBlockDao().getBlock(todayBlockId)!!
        // Clock rolled back below watermark (2026-12-15 > 2026-12-11)
        val rollbackOutcome = repo.togglePlannerBlockGuarded(
            todayBlock,
            highestObservedDate = LocalDate.of(2026, 12, 15)
        )
        assertThat(rollbackOutcome.allowed).isFalse()
        assertThat(rollbackOutcome.reason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED)

        // Direct saveTask cannot pre-complete a future or stale task
        val futureTaskId = repo.saveTask(
            TaskEntity(title = "Future Task", dateIso = "2026-12-12", isCompleted = true)
        )
        assertThat(db.taskDao().getTask(futureTaskId)!!.isCompleted).isFalse()
    }

    @Test
    fun `boot timezone receiver handles exact alarm permission change and ignores locked boot`() {
        assertThat(
            BootTimezoneReceiver.isSupportedAction("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")
        ).isTrue()
        assertThat(
            BootTimezoneReceiver.isSupportedAction(Intent.ACTION_LOCKED_BOOT_COMPLETED)
        ).isFalse()

        val lockedBootIntent = Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED)
        // Returns immediately before goAsync() because LOCKED_BOOT_COMPLETED is not supported
        BootTimezoneReceiver().onReceive(context, lockedBootIntent)
    }
}
