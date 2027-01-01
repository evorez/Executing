package `in`.evorez.executing.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics
import `in`.evorez.executing.ui.screens.aura.AuraHomeTab
import `in`.evorez.executing.ui.screens.aura.AuraWaveBackdrop
import `in`.evorez.executing.ui.screens.aura.AuraWidgetHostContext
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.home.HomeScreen
import `in`.evorez.executing.ui.screens.neon.LocalNeonColors
import `in`.evorez.executing.ui.screens.neon.NeonBackdropCanvas
import `in`.evorez.executing.ui.screens.neon.NeonHomeTab
import `in`.evorez.executing.ui.screens.neon.NeonWidgetHostContext
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexBackdropCanvas
import `in`.evorez.executing.ui.screens.vertex.VertexHomeTab
import `in`.evorez.executing.ui.screens.vertex.VertexWidgetHostContext
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import androidx.compose.foundation.background
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import java.time.LocalDate

/**
 * Renders the REAL production home page for each editable edition.
 *
 * These are the same composables the router calls — `HomeScreen` (CLASSIC), `VertexHomeTab`,
 * `NeonHomeTab`, `AuraHomeTab` — wrapped in the same `ExecutingTheme` and the same palette
 * provision the edition shells use. Nothing here is a preview-only lookalike. If a redesign changes
 * these files, the screenshots change, because the screenshots *are* these files.
 *
 * `@Composable` lives in `src/test` so it is compiled only for the JVM render harness and never
 * ships in the APK. It only *calls* production composables; it contains no UI of its own apart from
 * the wrapper box.
 */
@Composable
fun ProductionHome(
    edition: AppEdition,
    isDark: Boolean,
    dataSet: ProductionFixtureData.DataSet,
    modifier: Modifier = Modifier
) {
    val settings = ProductionFixtureData.settings(isDark).copy(
        appEdition = edition,
        vertexDarkMode = isDark,
        neonDarkMode = isDark
    )
    val habits = ProductionFixtureData.habits(dataSet)
    val logs = ProductionFixtureData.logs(dataSet)

    ExecutingTheme(settings = settings) {
        val resolved = ExecutingTheme.resolved
        val accentOverride = remember(edition, isDark) {
            ThemeAccentCatalog.resolveAccentOverrideOrNull(
                edition = edition,
                isDark = isDark,
                selectedId = resolved.editionAccentId,
                accentIntensity = resolved.accentIntensity
            )
        }
        // Each edition root paints its own canvas before the tab content. Reproducing that here
        // is what makes the render match the device — AURA on a bare ComposeView previously
        // rasterised onto a transparent (black) backdrop and read as a dark-mode bug.
        val content: @Composable () -> Unit = {
            when (edition) {
                AppEdition.CLASSIC -> Box(modifier.fillMaxSize().background(ExecutingTheme.colors.background)) {
                    ClassicProductionHome(settings, habits, logs)
                }
                AppEdition.VERTEX -> {
                    val palette = vertexColorsFor(isDark = isDark, accentOverride = accentOverride)
                    Box(modifier.fillMaxSize().background(palette.canvasBg)) {
                        VertexBackdropCanvas(modifier = Modifier.fillMaxSize())
                        VertexProductionHome(settings, habits, logs)
                    }
                }
                AppEdition.NEON -> {
                    val palette = neonColorsFor(isDark, accentOverride)
                    Box(modifier.fillMaxSize().background(palette.canvasBg)) {
                        NeonBackdropCanvas()
                        NeonProductionHome(settings, habits, logs)
                    }
                }
                AppEdition.AURA -> AuraWaveBackdrop(modifier = modifier) {
                    AuraProductionHome(settings, habits, logs)
                }
                else -> Unit // LUMINA and MOCHI are frozen and not rendered here.
            }
        }

        when (edition) {
            AppEdition.VERTEX -> CompositionLocalProvider(
                LocalVertexColors provides vertexColorsFor(isDark = isDark, accentOverride = accentOverride),
                LocalAppSettings provides settings
            ) { content() }
            AppEdition.NEON -> CompositionLocalProvider(
                LocalNeonColors provides neonColorsFor(isDark, accentOverride),
                LocalAppSettings provides settings
            ) { content() }
            AppEdition.AURA -> CompositionLocalProvider(
                LocalAuraColors provides buildAuraPalette(isDark, accentOverride = accentOverride)
            ) { content() }
            else -> content()
        }
    }
}

@Composable
private fun ClassicProductionHome(
    settings: AppSettings,
    habits: List<`in`.evorez.executing.data.db.HabitEntity>,
    logs: List<`in`.evorez.executing.data.db.HabitLogEntity>
) {
    HomeScreen(
        settings = settings,
        activeHabits = habits,
        allHabits = habits,
        allLogs = logs,
        goals = emptyList(),
        allTasks = emptyList(),
        allBlocks = emptyList(),
        trackers = emptyList(),
        trackerLogs = emptyList(),
        reviews = emptyList(),
        journalEntries = emptyList(),
        onToggleHabit = {},
        onToggleTopThree = {},
        onLogHabitDelta = { _, _ -> },
        onOpenHabitDetail = {},
        onOpenHabitCreator = {},
        onOpenHabitNumericLog = {},
        onOpenTasks = {},
        onOpenWeeklyReview = {},
        onOpenDebrief = {},
        onOpenStats = {},
        onOpenGoals = {},
        onOpenSettings = {},
        onLogMood = {},
        onUpdateSettings = {}
    )
}

@Composable
private fun VertexProductionHome(
    settings: AppSettings,
    habits: List<`in`.evorez.executing.data.db.HabitEntity>,
    logs: List<`in`.evorez.executing.data.db.HabitLogEntity>
) {
    val today = ProductionFixtureData.TODAY
    val logsByDate = remember(logs) { logs.groupBy { it.dateIso }.mapValues { (_, l) -> l.associateBy { it.habitId } } }
    val statsByHabit = remember(habits, logs, today) {
        habits.associate { habit ->
            habit.id to HabitStatsSummary(
                currentStreak = if (habit.isTopThree) 14 else 6,
                longestStreak = if (habit.isTopThree) 21 else 11,
                completionRatePercent = 86,
                totalCompleted = 52,
                totalScheduled = 60
            )
        }
    }
    val executionSummary = remember(habits, logs, today) {
        val todayLogs = logsByDate[today.toString()].orEmpty()
        val scheduled = HabitScheduleEngine.habitsForDate(habits, todayLogs, today)
        val done = scheduled.count {
            HabitScheduleEngine.resolveDayState(it, today, todayLogs[it.id], today) == HabitDayState.COMPLETED
        }
        val pct = if (scheduled.isEmpty()) 0 else (done * 100) / scheduled.size
        Triple(pct, "+6% vs last week", listOf(0.56f, 0.68f, 0.74f, 0.62f, 0.86f, 0.78f, 0.84f))
    }
    val board = ProductionFixtureData.boardData(settings, habits, logs)
    val metrics = rememberComputedMetrics(board)
    val ctx = VertexWidgetHostContext(
        layout = ProductionFixtureData.layoutFor(AppEdition.VERTEX),
        data = remember(board, metrics) { board.copy(precomputedMetrics = metrics) },
        editMode = false,
        onEnterEditMode = {},
        onExitEditMode = {},
        onOpenGalleryForPlacement = {},
        onReplaceWidget = { _, _ -> },
        onUpdateLayout = {},
        onToggleHabitToday = {},
        onOpenHabitDetail = {},
        onOpenFocus = {},
        onOpenHabits = {},
        onOpenInsights = {},
        onOpenGoals = {},
        onLogHydration = {},
        onToggleDiscipline = {}
    )
    VertexHomeTab(
        settings = settings,
        activeHabits = habits,
        allHabits = habits,
        logsByDate = logsByDate,
        statsByHabit = statsByHabit,
        executionSummary = executionSummary,
        today = today,
        widgetCtx = ctx,
        onCheckHabit = { _, _, _ -> },
        onOpenHabitDetail = {},
        onEditHabit = {},
        onCreateNew = {},
        onOpenScoreStats = {}
    )
}

@Composable
private fun NeonProductionHome(
    settings: AppSettings,
    habits: List<`in`.evorez.executing.data.db.HabitEntity>,
    logs: List<`in`.evorez.executing.data.db.HabitLogEntity>
) {
    val board = ProductionFixtureData.boardData(settings, habits, logs)
    val metrics = rememberComputedMetrics(board)
    val ctx = NeonWidgetHostContext(
        layout = ProductionFixtureData.layoutFor(AppEdition.NEON),
        data = remember(board, metrics) { board.copy(precomputedMetrics = metrics) },
        editMode = false,
        onEnterEditMode = {},
        onExitEditMode = {},
        onOpenGalleryForPlacement = {},
        onReplaceWidget = { _, _ -> },
        onUpdateLayout = {},
        onToggleHabitToday = {},
        onToggleTask = {},
        onOpenHabitDetail = {},
        onOpenFocus = {},
        onOpenHabits = {},
        onOpenInsights = {},
        onOpenGoals = {},
        onLogHydration = {},
        onToggleDiscipline = {}
    )
    NeonHomeTab(
        settings = settings,
        activeHabits = habits,
        allHabits = habits,
        allLogs = logs,
        allTasks = emptyList(),
        journalEntries = emptyList(),
        trackerLogs = emptyList(),
        selectedDateIso = ProductionFixtureData.TODAY.toString(),
        widgetCtx = ctx,
        onSelectDateIso = {},
        onToggleHabitOnDate = { _, _ -> },
        onToggleTask = {},
        onOpenNumericLog = { _, _ -> },
        onOpenHabitDetail = {},
        onOpenAdd = {},
        onOpenFocus = {},
        onOpenPlan = {},
        onOpenProfile = {},
        onOpenStatus = {}
    )
}

@Composable
private fun AuraProductionHome(
    settings: AppSettings,
    habits: List<`in`.evorez.executing.data.db.HabitEntity>,
    logs: List<`in`.evorez.executing.data.db.HabitLogEntity>
) {
    val board = ProductionFixtureData.boardData(settings, habits, logs)
    val metrics = rememberComputedMetrics(board)
    val ctx = AuraWidgetHostContext(
        layout = ProductionFixtureData.layoutFor(AppEdition.AURA),
        data = remember(board, metrics) { board.copy(precomputedMetrics = metrics) },
        editMode = false,
        onEnterEditMode = {},
        onExitEditMode = {},
        onOpenGalleryForPlacement = {},
        onReplaceWidget = { _, _ -> },
        onUpdateLayout = {},
        onToggleHabitToday = {},
        onToggleTask = {},
        onOpenHabitDetail = {},
        onOpenFocus = {},
        onOpenHabits = {},
        onOpenInsights = {},
        onOpenGoals = {},
        onLogHydration = {},
        onToggleDiscipline = {}
    )
    AuraHomeTab(
        settings = settings,
        widgetCtx = ctx,
        bottomClearance = `in`.evorez.executing.ui.theme.ExecutingSpacing.navClearance,
        onQuickAdd = {}
    )
}

/** Convenience alias so tests do not need to import LocalDate. */
internal val fixtureToday: LocalDate get() = ProductionFixtureData.TODAY
