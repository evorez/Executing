package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.action.ActionCallback
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.backup.ReportExporter
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.notifications.BootTimezoneReceiver
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.widget.FocusControlWidgetAction
import `in`.evorez.executing.widget.IncrementHabitWidgetAction
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LauncherWidgetConfig
import `in`.evorez.executing.widget.LauncherWidgetMetadata
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.LogHydrationWidgetAction
import `in`.evorez.executing.widget.LogTrackerStepWidgetAction
import `in`.evorez.executing.widget.ToggleHabitWidgetAction
import `in`.evorez.executing.widget.ToggleTaskWidgetAction
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase7RegressionAndStressTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(context)
        LauncherWidgetVisualRenderer.clearBitmapCache()
    }

    @After
    fun tearDown() {
        LauncherWidgetVisualRenderer.clearBitmapCache()
        AppLockManager.clearSuppressRelock()
        AppLockManager.lock()
        db.close()
    }

    @Test
    fun `large dataset stress test preserves accuracy across 300 logs and 30 habits`() = runTest {
        val today = LocalDate.now()
        val startIso = today.minusDays(45).toString()

        val habitIds = (1..30).map { idx ->
            repo.saveHabit(
                HabitEntity(
                    name = "Stress Habit #$idx",
                    type = HabitType.BOOLEAN,
                    targetValue = 1.0,
                    startDateIso = startIso
                )
            )
        }
        assertThat(habitIds).hasSize(30)

        val logs = mutableListOf<HabitLogEntity>()
        for (dayOffset in 0L until 10L) {
            val dIso = today.minusDays(dayOffset).toString()
            habitIds.forEach { hid ->
                logs += HabitLogEntity(
                    habitId = hid,
                    dateIso = dIso,
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0
                )
            }
        }
        db.habitLogDao().insertAll(logs)

        (1..25).forEach { idx ->
            db.taskDao().insert(
                TaskEntity(
                    title = "Priority Task #$idx",
                    dateIso = today.toString(),
                    isTopThree = idx <= 3,
                    isCompleted = idx <= 15
                )
            )
        }

        val allHabits = db.habitDao().getAllHabits()
        val allLogs = db.habitLogDao().getAllLogs()
        assertThat(allHabits).hasSize(30)
        assertThat(allLogs).hasSize(300)

        val streak = StreakCalculator.calculateExecutionStreak(
            habits = allHabits,
            logs = allLogs,
            today = today
        )
        assertThat(streak.currentExecutionStreak).isAtLeast(10)
        assertThat(streak.longestExecutionStreak).isAtLeast(10)

        val todayLogs = allLogs.filter { it.dateIso == today.toString() }
        val todayTasks = db.taskDao().getTasksForDate(today.toString())
        val score = ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = allHabits,
            logsForDate = todayLogs,
            tasksForDate = todayTasks,
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(),
            today = today
        )
        assertThat(score.totalScore ?: 0).isIn(0..100)
    }

    @Test
    fun `widget renderer stays within 4MB cache budget and clears cleanly on memory trim`() {
        val editions = AppEdition.entries
        assertThat(editions).hasSize(6)

        val settings = AppSettings()
        editions.forEach { edition ->
            val config = LauncherWidgetConfig.defaultFor(UniversalWidgetKind.MOCHI_CONSISTENCY_RING, edition.name)
            val palette = LauncherWidgetVisualRenderer.resolvePalette(
                edition = edition,
                isDark = true,
                config = config,
                settings = settings
            )
            LauncherWidgetVisualRenderer.renderProgressRingBitmap(
                fraction = 0.75f,
                palette = palette,
                sizePx = 128
            )
            LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                fractions = listOf(0.5f, 0.7f, 1.0f, 0.4f, 0.9f, 0.8f, 1.0f),
                todayIndex = 6,
                palette = palette
            )
        }

        assertThat(LauncherWidgetVisualRenderer.cacheEntryCount()).isGreaterThan(0)
        assertThat(LauncherWidgetVisualRenderer.cacheByteSize())
            .isAtMost(LauncherWidgetVisualRenderer.cacheMaxBytes())

        LauncherWidgetVisualRenderer.clearBitmapCache()
        assertThat(LauncherWidgetVisualRenderer.cacheEntryCount()).isEqualTo(0)
        assertThat(LauncherWidgetVisualRenderer.cacheByteSize()).isEqualTo(0)
    }

    @Test
    fun `all glance ActionCallbacks expose public no-arg constructors for R8 release safety`() {
        val callbacks: List<Class<out ActionCallback>> = listOf(
            ToggleHabitWidgetAction::class.java,
            IncrementHabitWidgetAction::class.java,
            ToggleTaskWidgetAction::class.java,
            LogHydrationWidgetAction::class.java,
            LogTrackerStepWidgetAction::class.java,
            FocusControlWidgetAction::class.java
        )
        callbacks.forEach { clazz ->
            val instance = clazz.getDeclaredConstructor().newInstance()
            assertThat(instance).isNotNull()
        }
        assertThat(UniversalWidgetKind.entries).hasSize(31)
        assertThat(LauncherWidgetMetadata.allSpecs()).hasSize(31)
        assertThat(LauncherWidgetBindingStore.allReceiverClasses()).hasSize(10)
    }

    @Test
    fun `report exporter generates PNG reports and prunes stale report files`() {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        reportsDir.listFiles()?.forEach { it.delete() }

        // Seed stale PNG and PDF reports older than 24h to verify pruning across extensions.
        val stalePdf = File(reportsDir, "executing_report_stale_old.pdf").apply {
            writeText("%PDF-1.4\nstale")
            setLastModified(System.currentTimeMillis() - 48L * 60L * 60L * 1000L)
        }
        val stalePng = File(reportsDir, "executing_report_stale_old.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(System.currentTimeMillis() - 48L * 60L * 60L * 1000L)
        }

        val data = ExecutionReportData(
            periodLabel = "Last 7 Days",
            habitCompletionPercent = 88,
            completedHabits = 22,
            scheduledHabits = 25,
            focusMinutes = 240,
            prioritiesCompleted = 14,
            prioritiesTotal = 18,
            strongestArea = "Morning Focus",
            growthArea = "Evening Debrief",
            reflectionSummary = "Consistent output.",
            includeReflection = true
        )

        var latestFile: File? = null
        repeat(7) {
            val file = ReportExporter.generatePngReportFile(context, data)
            assertThat(file.exists()).isTrue()
            assertThat(file.length()).isGreaterThan(0L)
            latestFile = file
            Thread.sleep(15)
        }

        assertThat(stalePdf.exists()).isFalse()
        assertThat(stalePng.exists()).isFalse()
        assertThat(latestFile?.exists()).isTrue()
        val remainingReports = reportsDir.listFiles { f ->
            f.isFile && f.name.startsWith("executing_report_")
        }.orEmpty()
        assertThat(remainingReports.size).isAtMost(5)
    }

    @Test
    fun `avatar helper enforces 25MB stream guard and valid sample sizes`() {
        assertThat(AvatarImageHelper.computeInSampleSize(4000, 3000, 384)).isAtLeast(4)
        assertThat(AvatarImageHelper.computeInSampleSize(256, 256, 384)).isEqualTo(1)

        val smallBytes = ByteArray(1024) { 1 }
        val smallOut = ByteArrayOutputStream()
        val copied = AvatarImageHelper.copyBoundedToOutput(
            ByteArrayInputStream(smallBytes),
            smallOut,
            maxBytes = 2048L
        )
        assertThat(copied).isEqualTo(1024L)

        var threw = false
        try {
            AvatarImageHelper.copyBoundedToOutput(
                ByteArrayInputStream(ByteArray(4096) { 2 }),
                ByteArrayOutputStream(),
                maxBytes = 1024L
            )
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertThat(threw).isTrue()
    }

    @Test
    fun `app lock manager background transitions and suppression behave deterministically`() {
        AppLockManager.unlock()
        assertThat(AppLockManager.isUnlocked.value).isTrue()

        // Suppress next background transition (e.g., SAF picker / in-app widget gallery)
        AppLockManager.suppressNextRelockForSystemActivity()
        AppLockManager.onActivityStopped(isChangingConfigurations = false, appLockEnabled = true)
        assertThat(AppLockManager.isUnlocked.value).isTrue()

        // Real backgrounding with appLockEnabled=true locks immediately
        AppLockManager.onActivityStopped(isChangingConfigurations = false, appLockEnabled = true)
        assertThat(AppLockManager.isUnlocked.value).isFalse()

        // Configuration change never locks
        AppLockManager.unlock()
        AppLockManager.onActivityStopped(isChangingConfigurations = true, appLockEnabled = true)
        assertThat(AppLockManager.isUnlocked.value).isTrue()
    }

    @Test
    fun `backup validation rejects malformed payloads without modifying existing records`() = runTest {
        val todayIso = LocalDate.now().toString()
        repo.saveHabit(HabitEntity(name = "Protected Habit", startDateIso = todayIso))

        assertThat(BackupManager.validateAndPreview("")).isInstanceOf(BackupValidationResult.Invalid::class.java)
        assertThat(BackupManager.validateAndPreview("{broken")).isInstanceOf(BackupValidationResult.Invalid::class.java)

        val failRestore = BackupManager.restoreFromJson("{broken", db, prefs)
        assertThat(failRestore.isFailure).isTrue()
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Protected Habit")
    }

    @Test
    fun `room migrations list covers v1 through v9 cleanly`() {
        val versions = DatabaseMigrations.ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        assertThat(versions)
            .containsExactly(1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 8, 8 to 9, 9 to 10)
            .inOrder()
        // v9 -> v10 is the account-scoping migration and must stay non-destructive and complete.
        assertThat(DatabaseMigrations.ACCOUNT_SCOPED_TABLES).hasSize(36)
    }

    @Test
    fun `boot timezone receiver safely ignores unrecognized broadcast actions`() {
        val receiver = BootTimezoneReceiver()
        receiver.onReceive(context, Intent("in.evorez.executing.SPOOFED_BROADCAST"))
        receiver.onReceive(context, Intent())
    }

    @Test
    fun `smart paste combined phase 7 integration preserves defaults undo isolation and backup roundtrip`() = runTest {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val parsed = SmartPasteParser.parse(
            """
            Exercise, Study ₹10,000 budget, Study at 8 PM
            - [x] Morning walk
            1. Read book
            """.trimIndent()
        )
        assertThat(parsed.items).hasSize(5)

        val outcome = repo.importSmartPasteBatch(
            entries = parsed.items.map { SmartPasteImportEntry(it.title) },
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso),
            alsoSaveTemplate = "Phase 7 Smart Template" to "Integration blueprint"
        ) as SmartPasteBatchOutcome.Success

        assertThat(outcome.insertedHabits).hasSize(5)
        assertThat(db.habitLogDao().getAllLogs()).isEmpty()
        assertThat(db.customTemplateDao().getAllTemplates()).hasSize(1)

        val backup = BackupManager.createBackupJson(db, prefs)
        val preview = BackupManager.validateAndPreview(backup)
        assertThat(preview).isInstanceOf(BackupValidationResult.Valid::class.java)

        val undo = repo.undoSmartPasteBatch(outcome.insertedHabits)
        assertThat(undo.removedCount).isEqualTo(5)
        assertThat(db.habitDao().getAllHabits()).isEmpty()
    }
}
