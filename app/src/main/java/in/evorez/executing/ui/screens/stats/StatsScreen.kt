package `in`.evorez.executing.ui.screens.stats

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HeatmapDayCell
import `in`.evorez.executing.domain.engine.PeriodExecutionScore
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.ui.components.premium.PremiumFeatureCard
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.pressableClick
import `in`.evorez.executing.ui.components.sharedTaskBounds
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

private data class StatsComputedSnapshot(
    val periodScore: PeriodExecutionScore,
    val previousPeriodScore: PeriodExecutionScore,
    val topStreak: Int,
    val bestStreak365: Int,
    val heatmap12Weeks: List<HeatmapDayCell>,
    val eightWeekTrend: List<Pair<String, Int?>>,
    val disciplineDaysThisMonth: Int,
    val taskRates: Map<Long, Int?>,
    val taskHasSufficientHistory: Map<Long, Boolean>,
    val sufficientAppHistory: Boolean,
    val yearRate: Int?,
    val monthlyRates: List<Pair<YearMonth, Int?>>,
    val totalYearCompleted: Int,
    val yearCells: List<HeatmapDayCell>
)

@Composable
fun StatsScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    routines: List<RoutineWithHabits>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    onOpenWeeklyReview: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onUpdateScoreWeights: (ExecutionScoreWeights) -> Unit,
    onUpdateSettings: (((AppSettings) -> AppSettings) -> Unit)? = null,
    initialPeriodTab: Int? = null,
    initialSection: String? = null,
    onConsumeInitialFocus: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val statsListState = rememberLazyListState()
    var statsWidgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showStatsWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var statsReplacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    val statsWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.CLASSIC)
    }
    val statsBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, focusSessions, trackers, trackerLogs, journalEntries, goals) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal }
        )
    }

    // 0 = Week, 1 = Month, 2 = Year
    var periodTab by remember { mutableIntStateOf(initialPeriodTab?.coerceIn(0, 2) ?: 0) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialPeriodTab, initialSection) {
        if (initialPeriodTab != null || initialSection != null) {
            initialPeriodTab?.let {
                periodTab = it.coerceIn(0, 2)
                periodOffset = 0
            }
            if (initialSection == "score") {
                moreInsightsExpanded = true
                statsListState.animateScrollToItem(4)
            }
            onConsumeInitialFocus()
        }
    }

    val firstDayOfWeek = settings.resolvedFirstDayOfWeek()
    val (rangeStart, rangeEnd, rangeLabel) = remember(periodTab, periodOffset, today, firstDayOfWeek) {
        when (periodTab) {
            0 -> {
                val mon = today.plusWeeks(periodOffset.toLong()).with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                val sun = mon.plusDays(6)
                val fmtStart = DateTimeFormatter.ofPattern("d MMM")
                val fmtEnd = DateTimeFormatter.ofPattern("d MMM, yyyy")
                Triple(mon, sun, "${mon.format(fmtStart)} – ${sun.format(fmtEnd)}")
            }
            1 -> {
                val base = today.plusMonths(periodOffset.toLong())
                val start = base.withDayOfMonth(1)
                val end = base.withDayOfMonth(base.lengthOfMonth())
                Triple(start, end, base.format(DateTimeFormatter.ofPattern("MMMM yyyy")))
            }
            else -> {
                val base = today.plusYears(periodOffset.toLong())
                val start = base.withDayOfYear(1)
                val end = base.withDayOfYear(base.lengthOfYear())
                Triple(start, end, "${base.year}")
            }
        }
    }

    val effectiveEnd = if (rangeEnd.isAfter(today)) today else rangeEnd
    val bottomClearance = LocalExecutingBottomClearance.current

    val emptyScore = remember(rangeStart, rangeEnd, settings.scoreWeights) {
        val norm = settings.scoreWeights.normalized()
        PeriodExecutionScore(
            startDateIso = rangeStart.toString(),
            endDateIso = rangeEnd.toString(),
            totalScore = null,
            habitScore = null,
            priorityScore = null,
            reflectionScore = null,
            habitPointsContributed = 0,
            priorityPointsContributed = 0,
            reflectionPointsContributed = 0,
            scheduledHabitsCount = 0,
            completedHabitsCount = 0,
            prioritiesCount = 0,
            completedPrioritiesCount = 0,
            loggedDaysCount = 0,
            elapsedDaysCount = 0,
            baseWeights = norm,
            effectiveHabitWeight = 0,
            effectivePriorityWeight = 0,
            effectiveReflectionWeight = 0,
            explanation = "Calculating period metrics..."
        )
    }

    var snapshot by remember {
        mutableStateOf(
            StatsComputedSnapshot(
                periodScore = emptyScore,
                previousPeriodScore = emptyScore,
                topStreak = 0,
                bestStreak365 = 0,
                heatmap12Weeks = emptyList(),
                eightWeekTrend = emptyList(),
                disciplineDaysThisMonth = 0,
                taskRates = emptyMap(),
                taskHasSufficientHistory = emptyMap(),
                sufficientAppHistory = false,
                yearRate = null,
                monthlyRates = emptyList(),
                totalYearCompleted = 0,
                yearCells = emptyList()
            )
        )
    }

    LaunchedEffect(
        periodTab,
        rangeStart,
        rangeEnd,
        allHabits,
        allLogs,
        activeHabits,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights
    ) {
        snapshot = withContext(Dispatchers.Default) {
            val periodScore = ExecutionScoreCalculator.calculateForRange(
                startDate = rangeStart,
                endDate = rangeEnd,
                habits = allHabits,
                logs = allLogs,
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                today = today
            )
            val (prevStart, prevEnd) = when (periodTab) {
                0 -> rangeStart.minusWeeks(1) to rangeStart.minusDays(1)
                1 -> {
                    val pm = rangeStart.minusMonths(1)
                    pm.withDayOfMonth(1) to pm.withDayOfMonth(pm.lengthOfMonth())
                }
                else -> {
                    val py = rangeStart.minusYears(1)
                    py.withDayOfYear(1) to py.withDayOfYear(py.lengthOfYear())
                }
            }
            val previousPeriodScore = ExecutionScoreCalculator.calculateForRange(
                startDate = prevStart,
                endDate = prevEnd,
                habits = allHabits,
                logs = allLogs,
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                today = today
            )
            val activeStats = ExecutionStatsCalculator.computeStats(activeHabits, allLogs, today, today, today = today)
            val topStreak = activeStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
            val bestStreak365 = activeStats.habitStats.values.maxOfOrNull { it.longestStreak } ?: 0

            val heatmap12Weeks = if (periodTab == 2) emptyList() else AnalyticsCalculator.buildAnnualHeatmap(allHabits, allLogs, today, daysBack = 83)
            val eightWeekTrend = (7 downTo 0).map { w ->
                val wEnd = today.minusWeeks(w.toLong())
                val wStart = wEnd.minusDays(6)
                val label = wStart.format(DateTimeFormatter.ofPattern("d/M"))
                label to AnalyticsCalculator.completionRateForRange(allHabits, allLogs, wStart, wEnd, today)
            }
            val disciplineDaysThisMonth = if (activeHabits.isEmpty()) 0 else {
                var c = today.withDayOfMonth(1)
                var count = 0
                while (!c.isAfter(today)) {
                    val r = AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, c, c, today) ?: 0
                    if (r >= 80) count++
                    c = c.plusDays(1)
                }
                count
            }
            val taskRates = activeHabits.associate { task ->
                val r = if (rangeStart.isAfter(today)) null
                else AnalyticsCalculator.completionRateForRange(listOf(task), allLogs, rangeStart, effectiveEnd, today)
                task.id to r
            }
            val taskHasSufficientHistory = activeHabits.associate { task ->
                task.id to ExecutionStatsCalculator.hasSufficientHistory(task, allLogs, today)
            }
            val sufficientAppHistory = ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
            val year = rangeStart.year
            val yearStart = LocalDate.of(year, 1, 1)
            val yearEnd = minOf(LocalDate.of(year, 12, 31), today)
            val yearRate = if (periodTab != 2 || yearStart.isAfter(today)) null
            else AnalyticsCalculator.completionRateForRange(allHabits, allLogs, yearStart, yearEnd, today)
            val monthlyRates = if (periodTab != 2) emptyList() else (1..12).map { m ->
                val ym = YearMonth.of(year, m)
                val s = ym.atDay(1)
                val e = minOf(ym.atEndOfMonth(), today)
                val rate = if (s.isAfter(today)) null else AnalyticsCalculator.completionRateForRange(allHabits, allLogs, s, e, today)
                ym to rate
            }
            val totalYearCompleted = if (periodTab != 2) 0 else {
                val prefix = "$year-"
                allLogs.count { it.dateIso.startsWith(prefix) && it.state == HabitDayState.COMPLETED }
            }
            val yearCells = if (periodTab != 2) emptyList() else {
                val end = if (year == today.year) today else LocalDate.of(year, 12, 31)
                val daysInYear = if (end.isBefore(yearStart)) 0 else ChronoUnit.DAYS.between(yearStart, end).toInt()
                if (daysInYear < 0 || yearStart.isAfter(today)) emptyList()
                else AnalyticsCalculator.buildAnnualHeatmap(allHabits, allLogs, end, daysBack = daysInYear)
            }
            StatsComputedSnapshot(
                periodScore = periodScore,
                previousPeriodScore = previousPeriodScore,
                topStreak = topStreak,
                bestStreak365 = bestStreak365,
                heatmap12Weeks = heatmap12Weeks,
                eightWeekTrend = eightWeekTrend,
                disciplineDaysThisMonth = disciplineDaysThisMonth,
                taskRates = taskRates,
                taskHasSufficientHistory = taskHasSufficientHistory,
                sufficientAppHistory = sufficientAppHistory,
                yearRate = yearRate,
                monthlyRates = monthlyRates,
                totalYearCompleted = totalYearCompleted,
                yearCells = yearCells
            )
        }
    }

    val periodScore = snapshot.periodScore
    val previousPeriodScore = snapshot.previousPeriodScore
    val avgScore = periodScore.totalScore
    val normW = periodScore.baseWeights

    val moodTracker = remember(trackers) { trackers.firstOrNull { it.key == "mood" } }
    val sleepTracker = remember(trackers) { trackers.firstOrNull { it.key == "sleep" } }
    val waterTracker = remember(trackers) { trackers.firstOrNull { it.key == "water" } }

    val rangeTrackerLogs = remember(trackerLogs, rangeStart, effectiveEnd) {
        trackerLogs.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(rangeStart) && !d.isAfter(effectiveEnd)
        }
    }
    val moodLogs = moodTracker?.let { m -> rangeTrackerLogs.filter { it.trackerId == m.id } }.orEmpty()
    val sleepLogs = sleepTracker?.let { s -> rangeTrackerLogs.filter { it.trackerId == s.id } }.orEmpty()
    val waterLogs = waterTracker?.let { w -> rangeTrackerLogs.filter { it.trackerId == w.id } }.orEmpty()

    val avgMood = moodLogs.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
    val avgSleep = sleepLogs.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
    val waterGoalDays = waterTracker?.let { wt ->
        val tgt = wt.dailyTarget ?: 2.0
        waterLogs.count { it.value >= tgt }
    } ?: 0

    val topStreak = snapshot.topStreak
    val bestStreak365 = snapshot.bestStreak365
    val heatmap12Weeks = snapshot.heatmap12Weeks
    val eightWeekTrend = snapshot.eightWeekTrend
    val disciplineDaysThisMonth = snapshot.disciplineDaysThisMonth

    val periodFocusMinutes = remember(focusSessions, rangeStart, effectiveEnd) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, rangeStart, effectiveEnd).totalMinutes
    }

    var ios18TrajectoryIndex by remember { mutableIntStateOf(1) }

    if (settings.appEdition == AppEdition.CLASSIC) {
        val ios18Palette = if (colors.isDark) `in`.evorez.executing.ui.theme.Ios18Dark
            else `in`.evorez.executing.ui.theme.Ios18Light
        val ios18EightWeekValues = remember(eightWeekTrend) {
            eightWeekTrend.map { (_, pct) -> if (pct == null) 0.06f else (pct / 100f).coerceIn(0.06f, 1f) }
        }
        val ios18EightWeekLabels = remember(eightWeekTrend) {
            eightWeekTrend.map { (label, _) -> label.take(5) }
        }
        val ios18EightWeekAverage = remember(eightWeekTrend) {
            val present = eightWeekTrend.mapNotNull { it.second }
            if (present.isEmpty()) null else present.average().toInt()
        }
        val ios18Stability = remember(snapshot, allHabits) {
            val enoughHistory = snapshot.sufficientAppHistory
            if (!enoughHistory) 0.35f else {
                val rate = (avgScore ?: 0).toFloat() / 100f
                rate.coerceIn(0.2f, 1f)
            }
        }
        val ios18ScheduledCount = remember(activeHabits, allLogs, today) {
            val logs = allLogs.filter { it.dateIso == today.toString() }.associateBy { it.habitId }
            HabitScheduleEngine.habitsForDate(activeHabits, logs, today).size
        }
        val ios18StableCount = remember(activeHabits, allLogs, today) {
            val todayIsoStats = today.toString()
            allLogs.count {
                it.dateIso == todayIsoStats && it.state == HabitDayState.COMPLETED
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ios18Palette.canvas)
                .executingTopSafePadding()
        ) {
            Ios18InsightsBody(
                palette = ios18Palette,
                periodTab = periodTab,
                onSelectPeriodTab = { tab ->
                    periodTab = tab
                    periodOffset = 0
                },
                rangeLabel = rangeLabel,
                onPrevious = { periodOffset -= 1 },
                onNext = { periodOffset += 1 },
                score = avgScore,
                scoreDelta = if (avgScore != null && previousPeriodScore.totalScore != null) {
                    avgScore - previousPeriodScore.totalScore
                } else { null },
                completionPercent = periodScore.habitScore,
                currentStreakDays = snapshot.topStreak,
                bestStreakDays = snapshot.bestStreak365,
                eightWeekValues = ios18EightWeekValues,
                eightWeekLabels = ios18EightWeekLabels,
                eightWeekAverage = ios18EightWeekAverage,
                trajectorySelectedIndex = ios18TrajectoryIndex,
                onSelectTrajectory = { ios18TrajectoryIndex = it },
                stabilityRatio = ios18Stability,
                stableHabitCount = ios18StableCount,
                scheduledHabitCount = ios18ScheduledCount,
                onOpenWeeklyReview = onOpenWeeklyReview,
                onOpenFocus = onOpenFocus,
                onOpenJournal = onOpenJournal,
                onOpenTrackers = onOpenTrackers,
                bottomClearance = bottomClearance
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .executingTopSafePadding()
    ) {
        val densityTokens = ExecutingTheme.density
        LazyColumn(
            state = statsListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(densityTokens.sectionSpacing)
        ) {
            item(key = "classic_stats_top_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.CLASSIC,
                    layout = statsWidgetLayout,
                    data = statsBoardData,
                    editMode = statsWidgetEditMode,
                    sectionTitle = "INSIGHTS WIDGETS",
                    lazyListState = statsListState,
                    placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                    showHeaderWhenEmpty = false,
                    onEnterEditMode = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                            statsWidgetEditMode = true
                        }
                    },
                    onExitEditMode = { statsWidgetEditMode = false },
                    onOpenGalleryForPlacement = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                            statsReplacingWidgetId = null
                            showStatsWidgetGallery = true
                        }
                    },
                    onReplaceWidget = { id, _ ->
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                            statsReplacingWidgetId = id
                            showStatsWidgetGallery = true
                        }
                    },
                    onUpdateLayout = { next ->
                        onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                    },
                    onToggleHabitToday = {},
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus
                )
            }

            // Segmented Weekly | Monthly Pill
            item(key = "period_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(colors.surfaceRecessed)
                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Weekly", "Monthly").forEachIndexed { idx, label ->
                        val selected = periodTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .background(if (selected) colors.accent else colors.surfaceRecessed)
                                .clickable {
                                    haptics.segmentSwitch()
                                    periodTab = idx
                                    periodOffset = 0
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) colors.onAccent else colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Minimal Date Navigator Bar (<  7 Dec – 13 Dec, 2026  >  Today)
            item(key = "date_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { periodOffset-- }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.a11y_previous), tint = colors.textPrimary)
                    }
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { if (periodOffset < 0) periodOffset++ }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.a11y_next),
                                tint = if (periodOffset < 0) colors.textPrimary else colors.textTertiary
                            )
                        }
                        if (periodOffset != 0) {
                            Text(stringResource(R.string.a11y_today),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .background(colors.accentSoft)
                                    .clickable { periodOffset = 0 }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick Studio Links Dock
            item(key = "quick_dock") {
                ExecutingCard(customPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        DockTile("Reports", Icons.Outlined.Assessment, onOpenWeeklyReview, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(22.dp).background(colors.borderSubtle))
                        DockTile("Focus", Icons.Outlined.Bolt, onOpenFocus, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(22.dp).background(colors.borderSubtle))
                        DockTile("Journal", Icons.Outlined.EditNote, onOpenJournal, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(22.dp).background(colors.borderSubtle))
                        DockTile("Tracker", Icons.Outlined.WaterDrop, onOpenTrackers, Modifier.weight(1f))
                    }
                }
            }

            // Execution Score Hero Card
            item(key = "execution_score") {
                val displayScore = if (snapshot.sufficientAppHistory) avgScore else null
                ExecutingCard(elevated = true, customPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = (displayScore ?: 0) / 100f,
                            centerLabel = displayScore?.let { "$it" } ?: "",
                            centerSubLabel = when {
                                !snapshot.sufficientAppHistory -> "Collecting"
                                displayScore == null -> "No Data"
                                else -> "/ 100"
                            },
                            size = 92.dp,
                            strokeWidth = 7.dp,
                            progressColor = if ((displayScore ?: 0) >= 80) colors.success else colors.accent
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.a11y_execution_score),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colors.surfaceRecessed)
                                        .clickable { showScoreInfoDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = stringResource(R.string.a11y_how_execution_score_is_calculated),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            if (!snapshot.sufficientAppHistory) {
                                Text(
                                    text = "Collecting data · needs at least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            } else {
                                val scoreDelta = if (displayScore != null && previousPeriodScore.totalScore != null) {
                                    displayScore - previousPeriodScore.totalScore
                                } else {
                                    null
                                }
                                if (scoreDelta != null) {
                                    val sign = if (scoreDelta > 0) "+" else ""
                                    val periodWord = when (periodTab) {
                                        0 -> "last week"
                                        1 -> "last month"
                                        else -> "last year"
                                    }
                                    val deltaTint = when {
                                        scoreDelta > 0 -> colors.success
                                        scoreDelta < 0 -> colors.warning
                                        else -> colors.textSecondary
                                    }
                                    Text(
                                        text = "$sign$scoreDelta pts vs $periodWord",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                        color = deltaTint,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                                            .background(deltaTint.copy(alpha = 0.12f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                } else if (displayScore == null) {
                                    Text(stringResource(R.string.ui_no_scheduled_tasks_or_priorities_in_this_period),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Overview Strip: Rate + Current Streak + Best Streak
            item(key = "overview_kpis") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val phase4Actions = LocalPhase4Actions.current
                    val execDisplay = periodScore.habitScore?.let { "$it%" } ?: "—"
                    ExecutingCard(customPadding = PaddingValues(12.dp), modifier = Modifier.weight(1f)) {
                        ScoreMetric(execDisplay, "Completion", Modifier.fillMaxWidth())
                    }
                    ExecutingCard(customPadding = PaddingValues(12.dp), modifier = Modifier.weight(1f)) {
                        ScoreMetric(
                            "${topStreak}d",
                            "Current streak",
                            Modifier.fillMaxWidth(),
                            onClick = { phase4Actions?.openStreakDetails?.invoke() }
                        )
                    }
                    ExecutingCard(customPadding = PaddingValues(12.dp), modifier = Modifier.weight(1f)) {
                        ScoreMetric(
                            "${bestStreak365}d",
                            "Best streak",
                            Modifier.fillMaxWidth(),
                            onClick = { phase4Actions?.openStreakDetails?.invoke() }
                        )
                    }
                }
            }

            // Primary Chart: Eight-week execution trend (or Yearly consistency when periodTab == 2)
            if (periodTab == 2) {
                item(key = "yearly_consistency") {
                    val year = rangeStart.year
                    val yearRate = snapshot.yearRate
                    val monthlyRates = snapshot.monthlyRates
                    val totalYearCompleted = snapshot.totalYearCompleted
                    val yearCells = snapshot.yearCells
                    var inspectedYearCell by remember(year) { mutableStateOf<Int?>(null) }
                    var inspectedMonthIdx by remember(year) { mutableStateOf<Int?>(null) }

                    ExecutingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatsSectionTitle("$year consistency")
                            Text(
                                text = yearRate?.let { "$it%" } ?: "—",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        if (yearCells.isNotEmpty()) {
                            val cols = ((yearCells.size + 6) / 7).coerceAtLeast(1)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val density = LocalDensity.current
                                val gapPx = with(density) { 2.5.dp.toPx() }
                                val availPx = with(density) { maxWidth.toPx() }
                                val cellPx = ((availPx - gapPx * (cols - 1)) / cols).coerceAtLeast(4f)
                                val canvasHeightDp = with(density) { (cellPx * 7 + gapPx * 6).toDp() }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(canvasHeightDp)
                                        .pointerInput(yearCells) {
                                            detectTapGestures { offset ->
                                                val cStep = cellPx + gapPx
                                                val col = (offset.x / cStep).toInt().coerceIn(0, cols - 1)
                                                val row = (offset.y / cStep).toInt().coerceIn(0, 6)
                                                val idx = col * 7 + row
                                                if (idx in yearCells.indices) {
                                                    haptics.calendarSelect()
                                                    inspectedYearCell = if (inspectedYearCell == idx) null else idx
                                                }
                                            }
                                        }
                                ) {
                                    yearCells.forEachIndexed { idx, cell ->
                                        val col = idx / 7
                                        val row = idx % 7
                                        val fill = when {
                                            cell.scheduledCount == 0 -> colors.surfaceRecessed
                                            cell.intensity <= 0f -> colors.dangerSoft
                                            cell.intensity < 0.4f -> colors.accent.copy(alpha = 0.35f)
                                            cell.intensity < 0.75f -> colors.accent.copy(alpha = 0.68f)
                                            else -> colors.accent
                                        }
                                        val topLeft = Offset(col * (cellPx + gapPx), row * (cellPx + gapPx))
                                        drawRoundRect(
                                            color = fill,
                                            topLeft = topLeft,
                                            size = Size(cellPx, cellPx),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                        if (inspectedYearCell == idx) {
                                            drawRoundRect(
                                                color = colors.textPrimary,
                                                topLeft = topLeft,
                                                size = Size(cellPx, cellPx),
                                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                                style = Stroke(width = 1.5.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                            inspectedYearCell?.let { idx ->
                                yearCells.getOrNull(idx)?.let { cell ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val desc = if (cell.scheduledCount == 0) "No tasks scheduled"
                                    else "${cell.completedCount}/${cell.scheduledCount} done (${(cell.intensity * 100).toInt()}%)"
                                    Text(
                                        text = "${cell.date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))} · $desc",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.accent
                                    )
                                }
                            }
                        } else {
                            Text("No elapsed dates in $year yet.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(stringResource(R.string.ui_monthly_breakdown), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .pointerInput(monthlyRates) {
                                    detectTapGestures { offset ->
                                        val step = size.width / 12f
                                        val idx = (offset.x / step).toInt().coerceIn(0, 11)
                                        haptics.calendarSelect()
                                        inspectedMonthIdx = if (inspectedMonthIdx == idx) null else idx
                                    }
                                }
                        ) {
                            val gap = 6.dp.toPx()
                            val barW = (size.width - gap * 11) / 12f
                            monthlyRates.forEachIndexed { idx, (_, rate) ->
                                val frac = ((rate ?: 0) / 100f).coerceIn(0.08f, 1f)
                                val h = size.height * frac
                                val selected = inspectedMonthIdx == idx
                                drawRoundRect(
                                    color = when {
                                        selected -> colors.textPrimary
                                        rate == null || rate == 0 -> colors.surfaceMuted
                                        else -> colors.accent
                                    },
                                    topLeft = Offset(idx * (barW + gap), size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            monthlyRates.forEachIndexed { idx, (ym, _) ->
                                Text(
                                    text = ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (inspectedMonthIdx == idx) colors.accent else colors.textTertiary,
                                    modifier = Modifier.clickable {
                                        haptics.calendarSelect()
                                        inspectedMonthIdx = if (inspectedMonthIdx == idx) null else idx
                                    }
                                )
                            }
                        }
                        inspectedMonthIdx?.let { idx ->
                            val (ym, rate) = monthlyRates[idx]
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${ym.format(DateTimeFormatter.ofPattern("MMMM yyyy"))}: ${rate?.let { "$it%" } ?: "No data"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.accent
                            )
                        }
                    }
                }
            } else {
                // Eight-week execution trend (primary chart)
                item(key = "eight_week_trend") {
                    var inspectedWeek by remember { mutableStateOf<Int?>(null) }
                    val trendPolicy = ExecutingTheme.motionPolicy
                    val animFractions = eightWeekTrend.mapIndexed { idx, (_, pct) ->
                        val target = if (pct == null) 0f else (pct / 100f).coerceIn(0.08f, 1f)
                        animateFloatAsState(
                            targetValue = target,
                            animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(trendPolicy),
                            label = "trendBar_$idx"
                        ).value
                    }
                    ExecutingCard(customPadding = PaddingValues(16.dp)) {
                        StatsSectionTitle("Eight-week trend")
                        Spacer(modifier = Modifier.height(10.dp))
                        if (eightWeekTrend.all { it.second == null }) {
                            Text(stringResource(R.string.ui_no_scheduled_tasks_yet), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                        } else {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                                    .pointerInput(eightWeekTrend) {
                                        detectTapGestures { offset ->
                                            val idx = ((offset.x / size.width) * 8).toInt().coerceIn(0, 7)
                                            haptics.calendarSelect()
                                            inspectedWeek = if (inspectedWeek == idx) null else idx
                                        }
                                    }
                            ) {
                                val targetY = size.height * 0.2f
                                drawLine(
                                    color = colors.borderSubtle,
                                    start = Offset(0f, targetY),
                                    end = Offset(size.width, targetY),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                )
                                val gap = 8.dp.toPx()
                                val barW = (size.width - gap * 7) / 8f
                                eightWeekTrend.forEachIndexed { idx, (_, pct) ->
                                    val x = idx * (barW + gap)
                                    if (pct == null) {
                                        drawRoundRect(
                                            color = colors.surfaceRecessed,
                                            topLeft = Offset(x, size.height - 4.dp.toPx()),
                                            size = Size(barW, 4.dp.toPx()),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                    } else {
                                        val frac = animFractions.getOrElse(idx) { (pct / 100f).coerceIn(0.08f, 1f) }
                                        val h = size.height * frac
                                        drawRoundRect(
                                            color = when {
                                                inspectedWeek == idx -> colors.textPrimary
                                                pct == 0 -> colors.dangerSoft
                                                pct >= 80 -> colors.success
                                                else -> colors.accent
                                            },
                                            topLeft = Offset(x, size.height - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                eightWeekTrend.forEachIndexed { idx, (lbl, _) ->
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (inspectedWeek == idx) colors.accent else colors.textTertiary
                                    )
                                }
                            }
                            inspectedWeek?.let { idx ->
                                val (lbl, pct) = eightWeekTrend[idx]
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Week of $lbl · ${pct?.let { "$it%" } ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }

            // Vs Past You & At-Risk Predictor (P1-B10.0.6)
            item(key = "vs_past_you_card") {
                `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                    allHabits = allHabits,
                    allLogs = allLogs,
                    focusSessions = focusSessions,
                    routines = routines,
                    tasks = allTasks,
                    journalEntries = journalEntries,
                    trackerLogs = trackerLogs,
                    weights = settings.scoreWeights,
                    firstDayOfWeek = firstDayOfWeek
                )
            }
            item(key = "at_risk_habits_card") {
                val phase4 = LocalPhase4Actions.current
                `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                    habits = activeHabits,
                    logs = allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onDismissRisk = { key ->
                        if (phase4 != null) phase4.dismissAtRiskHabit(key)
                        else onUpdateSettings?.invoke { cur ->
                            cur.copy(dismissedRiskHabitKeys = (cur.dismissedRiskHabitKeys + key).toList().takeLast(200).toSet())
                        }
                    }
                )
            }

            // Task Consistency List (concise breakdown)
            if (activeHabits.isNotEmpty()) {
                item(key = "task_consistency") {
                    ExecutingCard(customPadding = PaddingValues(16.dp)) {
                        StatsSectionTitle("Task consistency")
                        Spacer(modifier = Modifier.height(10.dp))
                        activeHabits.forEachIndexed { idx, task ->
                            if (idx > 0) Spacer(modifier = Modifier.height(12.dp))
                            val sufficient = snapshot.taskHasSufficientHistory[task.id] ?: false
                            val rate = if (sufficient) snapshot.taskRates[task.id] else null
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressableClick { onOpenHabitDetail(task.id) }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        TaskIconTile(
                                            iconKey = task.iconKey,
                                            category = task.category,
                                            emoji = task.emoji,
                                            colorKey = task.colorKey,
                                            customColorHex = task.customColorHex,
                                            size = 26.dp,
                                            habitName = task.name
                                        )
                                        Text(
                                            text = task.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.sharedTaskBounds("task_title_${task.id}")
                                        )
                                    }
                                    Text(
                                        text = when {
                                            !sufficient -> "—"
                                            rate != null -> "$rate%"
                                            else -> "—"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                        color = if (sufficient && rate != null) colors.accent else colors.textTertiary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { if (sufficient) (rate ?: 0) / 100f else 0f },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                    color = if (sufficient && rate != null) colors.accent else colors.surfaceMuted,
                                    trackColor = colors.surfaceMuted
                                )
                            }
                        }
                    }
                }
            }

            // Secondary Insights collapsed by default ("More Insights")
            item(key = "more_insights_toggle") {
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics.buttonPress()
                                moreInsightsExpanded = !moreInsightsExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.ui_more_insights),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Icon(
                            imageVector = if (moreInsightsExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                            contentDescription = if (moreInsightsExpanded) "Collapse more insights" else "Expand more insights",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (moreInsightsExpanded) {
                // Score Breakdown
                item(key = "score_breakdown") {
                    val hasScoreData = snapshot.sufficientAppHistory && avgScore != null
                    val habitRowLabel = if (hasScoreData && periodScore.habitScore != null) {
                        "Tasks · ${periodScore.effectiveHabitWeight}% active"
                    } else {
                        "Tasks · ${normW.habitWeight}%"
                    }
                    val priorityRowLabel = if (hasScoreData && periodScore.priorityScore != null) {
                        "Top 3 · ${periodScore.effectivePriorityWeight}% active"
                    } else {
                        "Top 3 · ${normW.priorityWeight}%"
                    }
                    val reflectionRowLabel = if (hasScoreData && periodScore.reflectionScore != null) {
                        "Logs · ${periodScore.effectiveReflectionWeight}% active"
                    } else {
                        "Logs · ${normW.reflectionWeight}%"
                    }
                    val pendingNote = if (!snapshot.sufficientAppHistory) "Collecting data" else "No items"

                    ExecutingCard(customPadding = PaddingValues(16.dp)) {
                        StatsSectionTitle("Score breakdown")
                        Spacer(modifier = Modifier.height(10.dp))
                        BreakdownRow(
                            label = habitRowLabel,
                            percent = if (snapshot.sufficientAppHistory) periodScore.habitScore else null,
                            points = if (snapshot.sufficientAppHistory) periodScore.habitPointsContributed else null,
                            emptyNote = pendingNote
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        BreakdownRow(
                            label = priorityRowLabel,
                            percent = if (snapshot.sufficientAppHistory) periodScore.priorityScore else null,
                            points = if (snapshot.sufficientAppHistory) periodScore.priorityPointsContributed else null,
                            emptyNote = pendingNote
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        BreakdownRow(
                            label = reflectionRowLabel,
                            percent = if (snapshot.sufficientAppHistory) periodScore.reflectionScore else null,
                            points = if (snapshot.sufficientAppHistory) periodScore.reflectionPointsContributed else null,
                            emptyNote = pendingNote
                        )
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = when (periodTab) {
                                    0 -> "Week total"
                                    1 -> "Month total"
                                    else -> "Year total"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = if (hasScoreData) "$avgScore / 100" else if (!snapshot.sufficientAppHistory) "Collecting data" else "No data",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                color = if (hasScoreData) colors.accent else colors.textTertiary
                            )
                        }
                    }
                }

                if (periodTab != 2) {
                    item(key = "heatmap_12w") {
                        var inspectedIdx by remember { mutableStateOf<Int?>(null) }
                        ExecutingCard {
                            StatsSectionTitle("12-week heatmap")
                            Spacer(modifier = Modifier.height(8.dp))
                            val cols = ((heatmap12Weeks.size + 6) / 7).coerceAtLeast(1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.padding(end = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf("M", "", "W", "", "F", "", "S").forEach { lbl ->
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary,
                                            modifier = Modifier.height(12.dp)
                                        )
                                    }
                                }
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val density = LocalDensity.current
                                    val gapPx = with(density) { 3.dp.toPx() }
                                    val availPx = with(density) { maxWidth.toPx() }
                                    val cellPx = ((availPx - gapPx * (cols - 1)) / cols).coerceAtLeast(6f)
                                    val canvasHeightDp = with(density) { (cellPx * 7 + gapPx * 6).toDp() }
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(canvasHeightDp)
                                            .pointerInput(heatmap12Weeks) {
                                                detectTapGestures { offset ->
                                                    val step = cellPx + gapPx
                                                    val col = (offset.x / step).toInt().coerceIn(0, cols - 1)
                                                    val row = (offset.y / step).toInt().coerceIn(0, 6)
                                                    val idx = col * 7 + row
                                                    if (idx in heatmap12Weeks.indices) {
                                                        haptics.calendarSelect()
                                                        inspectedIdx = if (inspectedIdx == idx) null else idx
                                                    }
                                                }
                                            }
                                    ) {
                                        heatmap12Weeks.forEachIndexed { idx, c ->
                                            val col = idx / 7
                                            val row = idx % 7
                                            val fill = when {
                                                c.scheduledCount == 0 -> colors.surfaceRecessed
                                                c.intensity <= 0f -> colors.dangerSoft
                                                c.intensity < 0.4f -> colors.accent.copy(alpha = 0.35f)
                                                c.intensity < 0.75f -> colors.accent.copy(alpha = 0.68f)
                                                else -> colors.accent
                                            }
                                            val topLeft = Offset(col * (cellPx + gapPx), row * (cellPx + gapPx))
                                            drawRoundRect(
                                                color = fill,
                                                topLeft = topLeft,
                                                size = Size(cellPx, cellPx),
                                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                            )
                                            if (inspectedIdx == idx) {
                                                drawRoundRect(
                                                    color = colors.textPrimary,
                                                    topLeft = topLeft,
                                                    size = Size(cellPx, cellPx),
                                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                                    style = Stroke(width = 1.5.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(today.minusDays(83).format(fmt), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.ui_rest), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(colors.surfaceRecessed))
                                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(colors.dangerSoft))
                                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(colors.accent.copy(alpha = 0.4f)))
                                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(colors.accent))
                                    Text("100%", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                }
                                Text(today.format(fmt), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            inspectedIdx?.let { idx ->
                                heatmap12Weeks.getOrNull(idx)?.let { c ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val desc = if (c.scheduledCount == 0) "No tasks scheduled"
                                    else "${c.completedCount}/${c.scheduledCount} done (${(c.intensity * 100).toInt()}%)"
                                    Text(
                                        text = "${c.date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))} · $desc",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }
                }

                // Discipline & Wellness Scorecard (no duplicated completion % or top streak)
                item(key = "scorecard") {
                    ExecutingCard(customPadding = PaddingValues(16.dp)) {
                        StatsSectionTitle("Focus & wellness")
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScoreMetric("$disciplineDaysThisMonth", "80%+ days", Modifier.weight(1f))
                            ScoreMetric("${periodFocusMinutes}m", "Focus", Modifier.weight(1f))
                            ScoreMetric(
                                value = if (periodScore.prioritiesCount == 0) "—" else "${periodScore.completedPrioritiesCount}/${periodScore.prioritiesCount}",
                                label = "Top 3",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScoreMetric(avgSleep?.let { "%.1fh".format(it) } ?: "—", "Avg sleep", Modifier.weight(1f))
                            ScoreMetric(avgMood?.let { MoodEmojis.emojiFor(it.roundToInt()) } ?: "—", "Avg mood", Modifier.weight(1f))
                            ScoreMetric("${waterGoalDays}d", "Water goal", Modifier.weight(1f))
                        }
                    }
                }

                // Personal Tracker Charts Card
                if (rangeTrackerLogs.isEmpty()) {
                    item(key = "empty_trackers_cta") {
                        ExecutingCard(recessed = true) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(stringResource(R.string.ui_no_personal_tracker_logs_in_this_range), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        haptics.buttonPress()
                                        onOpenTrackers()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) { Text(stringResource(R.string.ui_open_personal_tracker)) }
                            }
                        }
                    }
                } else {
                    item(key = "personal_tracker_trends") {
                        val enabledTrackers = remember(trackers) { trackers.filter { it.isEnabled }.sortedBy { it.sortOrder } }
                        val chartDays = remember(effectiveEnd) { (13 downTo 0).map { effectiveEnd.minusDays(it.toLong()) } }
                        ExecutingCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatsSectionTitle("Personal Tracker")
                                Text(stringResource(R.string.ui_open),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                                        .clickable {
                                            haptics.buttonPress()
                                            onOpenTrackers()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            enabledTrackers.forEachIndexed { idx, tracker ->
                                val tLogs = rangeTrackerLogs.filter { it.trackerId == tracker.id }
                                if (idx > 0) ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                                if (tLogs.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenTrackers() }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tracker.name, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                        Text(stringResource(R.string.ui_no_entries_log), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    }
                                } else {
                                    val isMood = tracker.key == "mood"
                                    val avgVal = tLogs.map { it.value }.average()
                                    val avgFmt = "%.1f".format(avgVal).trimEnd('0').trimEnd('.')
                                    val tMap = tLogs.associateBy { it.dateIso }
                                    val rangeSpan = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
                                    var inspectedDayIdx by remember(tracker.id, effectiveEnd) { mutableStateOf<Int?>(null) }

                                    val unitStr = if (isMood) "" else if (tracker.unit.isNotBlank()) " ${tracker.unit}" else ""
                                    val targetStr = if (isMood) "" else tracker.dailyTarget?.let {
                                        " · Target ${"%.1f".format(it).trimEnd('0').trimEnd('.')}$unitStr"
                                    }.orEmpty()
                                    val avgDisplay = if (isMood) MoodEmojis.emojiFor(avgVal.roundToInt()) else "$avgFmt$unitStr"

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tracker.name, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                        Text(
                                            text = "Avg $avgDisplay$targetStr · ${tLogs.size}d",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .pointerInput(chartDays, tMap) {
                                                detectTapGestures { offset ->
                                                    val dayIdx = ((offset.x / size.width) * chartDays.size).toInt().coerceIn(0, chartDays.lastIndex)
                                                    haptics.calendarSelect()
                                                    inspectedDayIdx = if (inspectedDayIdx == dayIdx) null else dayIdx
                                                }
                                            }
                                    ) {
                                        tracker.dailyTarget?.let { tgt ->
                                            val frac = ((tgt - tracker.minScale) / rangeSpan).toFloat().coerceIn(0f, 1f)
                                            val y = size.height * (1f - frac)
                                            drawLine(
                                                color = colors.accent.copy(alpha = 0.45f),
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = 1.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                            )
                                        }

                                        if (tracker.key == "mood") {
                                            val stepX = size.width / (chartDays.size - 1).coerceAtLeast(1)
                                            var prevCenter: Offset? = null
                                            var prevIdx = -2
                                            chartDays.forEachIndexed { i, d ->
                                                val v = tMap[d.toString()]?.value
                                                if (v == null) {
                                                    prevCenter = null
                                                } else {
                                                    val norm = ((v - tracker.minScale) / rangeSpan).toFloat().coerceIn(0.10f, 0.90f)
                                                    val pt = Offset(i * stepX, size.height * (1f - norm))
                                                    if (prevCenter != null && prevIdx == i - 1) {
                                                        drawLine(
                                                            color = colors.accent.copy(alpha = 0.55f),
                                                            start = prevCenter!!,
                                                            end = pt,
                                                            strokeWidth = 2.dp.toPx(),
                                                            cap = StrokeCap.Round
                                                        )
                                                    }
                                                    drawCircle(
                                                        color = if (inspectedDayIdx == i) colors.textPrimary else colors.accent,
                                                        radius = if (inspectedDayIdx == i) 5.dp.toPx() else 3.5.dp.toPx(),
                                                        center = pt
                                                    )
                                                    prevCenter = pt
                                                    prevIdx = i
                                                }
                                            }
                                        } else {
                                            val gap = 4.dp.toPx()
                                            val bw = (size.width - gap * (chartDays.size - 1)) / chartDays.size
                                            chartDays.forEachIndexed { i, d ->
                                                val v = tMap[d.toString()]?.value
                                                val x = i * (bw + gap)
                                                if (v == null) {
                                                    drawRoundRect(
                                                        color = if (inspectedDayIdx == i) colors.textSecondary else colors.surfaceMuted.copy(alpha = 0.6f),
                                                        topLeft = Offset(x, size.height - 3.dp.toPx()),
                                                        size = Size(bw, 3.dp.toPx()),
                                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                                    )
                                                } else {
                                                    val frac = ((v - tracker.minScale) / rangeSpan).toFloat().coerceIn(0.14f, 1f)
                                                    val h = size.height * frac
                                                    drawRoundRect(
                                                        color = if (inspectedDayIdx == i) colors.textPrimary else colors.accent,
                                                        topLeft = Offset(x, size.height - h),
                                                        size = Size(bw, h),
                                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    inspectedDayIdx?.let { dIdx ->
                                        val d = chartDays[dIdx]
                                        val rec = tMap[d.toString()]?.value
                                        val valTxt = rec?.let {
                                            if (isMood) MoodEmojis.emojiFor(it.roundToInt())
                                            else "${"%.1f".format(it).trimEnd('0').trimEnd('.')}$unitStr"
                                        } ?: "Not recorded"
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${d.format(DateTimeFormatter.ofPattern("EEE, d MMM"))} · $valTxt",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "insights_premium_discovery") {
                PremiumFeatureCard(
                    showcase = PremiumPlanCatalog.capabilityShowcases.first { it.previewKind == CapabilityPreviewKind.INSIGHTS },
                    actionLabel = "Explore Executing Premium",
                    onActionClick = onOpenPremiumPlans
                )
            }

        }
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text(stringResource(R.string.ui_how_execution_score_works), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_your_execution_score_0_100_combines_three_weighted_signal),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Tasks (${normW.habitWeight}% base): Scheduled completions & partial progress (rest days and skips excluded).\n" +
                            "• Top 3 Priorities (${normW.priorityWeight}% base): Completed priority tasks.\n" +
                            "• Logs (${normW.reflectionWeight}% base): Days with a journal note or tracker entry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (!snapshot.sufficientAppHistory) {
                            "Status: Collecting data. At least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days are needed before scoring begins."
                        } else {
                            periodScore.explanation
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showScoreInfoDialog = false },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text(stringResource(R.string.ui_got_it)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showScoreInfoDialog = false
                        showWeightDialog = true
                    }
                ) { Text(stringResource(R.string.ui_customize_weights), color = colors.accent) }
            }
        )
    }

    if (showWeightDialog) {
        var hW by remember { mutableIntStateOf(settings.scoreWeights.habitWeight) }
        var pW by remember { mutableIntStateOf(settings.scoreWeights.priorityWeight) }
        var rW by remember { mutableIntStateOf(settings.scoreWeights.reflectionWeight) }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text(stringResource(R.string.ui_execution_score_weights), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_weights_normalize_automatically_to_100), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Tasks: $hW", color = colors.textPrimary)
                    Slider(value = hW.toFloat(), onValueChange = { hW = it.roundToInt() }, valueRange = 0f..100f)
                    Text("Top 3 Priorities: $pW", color = colors.textPrimary)
                    Slider(value = pW.toFloat(), onValueChange = { pW = it.roundToInt() }, valueRange = 0f..100f)
                    Text("Logs / Reflection: $rW", color = colors.textPrimary)
                    Slider(value = rW.toFloat(), onValueChange = { rW = it.roundToInt() }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateScoreWeights(ExecutionScoreWeights(hW, pW, rW))
                        showWeightDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text(stringResource(R.string.ui_apply)) }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) } }
        )
    }

    if (showStatsWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.CLASSIC,
            currentLayout = statsWidgetLayout,
            data = statsBoardData,
            initialPlacement = UniversalWidgetPlacement.INSIGHTS_TOP,
            replacingWidgetId = statsReplacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(statsWidgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                showStatsWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(statsWidgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                statsReplacingWidgetId = null
                showStatsWidgetGallery = false
            },
            onDismiss = {
                statsReplacingWidgetId = null
                showStatsWidgetGallery = false
            }
        )
    }
}

@Composable
private fun StatsSectionTitle(title: String) {
    val colors = ExecutingTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.width(2.5.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(colors.accent))
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun BreakdownRow(label: String, percent: Int?, points: Int?, emptyNote: String) {
    val colors = ExecutingTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
        Text(
            text = if (percent != null && points != null) "$percent% · $points pts" else emptyNote,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
            color = if (percent != null) colors.textSecondary else colors.textTertiary
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
    val animPct by animateFloatAsState(
        targetValue = (percent ?: 0) / 100f,
        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(ExecutingTheme.motionPolicy),
        label = "breakdownProgress"
    )
    LinearProgressIndicator(
        progress = { animPct },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
        color = if (percent != null) colors.accent else colors.surfaceMuted,
        trackColor = colors.surfaceRecessed
    )
}

@Composable
private fun ScoreMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceRecessed)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(14.dp))
            .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        `in`.evorez.executing.ui.components.ExecutingAnimatedCounter(
            valueText = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
            color = if (value == "—") colors.textTertiary else colors.textPrimary,
            maxLines = 1
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DockTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.sm))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}
