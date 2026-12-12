package `in`.evorez.executing.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.screens.home.taskBadgeEmoji
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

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
    onUpdateScoreWeights: (ExecutionScoreWeights) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }

    // 0 = Week, 1 = Month, 2 = Year (matching Images 6 & 7)
    var periodTab by remember { mutableIntStateOf(0) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var showWeightDialog by remember { mutableStateOf(false) }

    val (rangeStart, rangeEnd, rangeLabel) = remember(periodTab, periodOffset, today) {
        when (periodTab) {
            0 -> {
                val mon = today.plusWeeks(periodOffset.toLong()).with(DayOfWeek.MONDAY)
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

    // Compute daily scores across range
    val periodScores = remember(rangeStart, effectiveEnd, allHabits, allLogs, allTasks, journalEntries, trackerLogs, settings.scoreWeights, today) {
        if (rangeStart.isAfter(today)) emptyList()
        else {
            val out = mutableListOf<Int>()
            var cursor = rangeStart
            while (!cursor.isAfter(effectiveEnd)) {
                val dIso = cursor.toString()
                val res = ExecutionScoreCalculator.calculateForDate(
                    date = cursor,
                    habits = allHabits,
                    logsForDate = allLogs.filter { it.dateIso == dIso },
                    tasksForDate = allTasks.filter { it.dateIso == dIso },
                    journalEntriesForDate = journalEntries.filter { it.dateIso == dIso },
                    trackerLogsForDate = trackerLogs.filter { it.dateIso == dIso },
                    weights = settings.scoreWeights,
                    today = today
                )
                if (res.totalScore != null) out += res.totalScore
                cursor = cursor.plusDays(1)
            }
            out
        }
    }

    val avgScore = if (periodScores.isEmpty()) null else periodScores.average().roundToInt()

    // Breakdown metrics for the range
    val taskRate = remember(allHabits, allLogs, rangeStart, effectiveEnd, today) {
        if (rangeStart.isAfter(today)) 0
        else AnalyticsCalculator.completionRateForRange(allHabits, allLogs, rangeStart, effectiveEnd, today) ?: 0
    }
    val rangeTopTasks = remember(allTasks, rangeStart, effectiveEnd) {
        allTasks.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(rangeStart) && !d.isAfter(effectiveEnd) && it.isTopThree
        }
    }
    val topTasksDone = rangeTopTasks.count { it.isCompleted }
    val top3Pct = if (rangeTopTasks.isEmpty()) 0 else (topTasksDone * 100) / rangeTopTasks.size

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

    val daysInPeriod = (java.time.temporal.ChronoUnit.DAYS.between(rangeStart, effectiveEnd.coerceAtLeast(rangeStart)) + 1).toInt().coerceAtLeast(1)
    val loggedDays = rangeTrackerLogs.map { it.dateIso }.distinct().size
    val logsPct = ((loggedDays * 100) / daysInPeriod).coerceIn(0, 100)

    val normW = settings.scoreWeights.normalized()
    val taskPts = (taskRate * normW.habitWeight) / 100
    val top3Pts = (top3Pct * normW.priorityWeight) / 100
    val logsPts = (logsPct * normW.reflectionWeight) / 100
    val periodTotalPts = taskPts + top3Pts + logsPts

    val avgMood = moodLogs.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
    val avgSleep = sleepLogs.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
    val waterGoalDays = waterTracker?.let { wt ->
        val tgt = wt.dailyTarget ?: 2.0
        waterLogs.count { it.value >= tgt }
    } ?: 0

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val topStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val bestStreak365 = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }

    val heatmap12Weeks = remember(allHabits, allLogs, today) {
        AnalyticsCalculator.buildAnnualHeatmap(allHabits, allLogs, today, daysBack = 83)
    }

    // Eight-week trend
    val eightWeekTrend = remember(allHabits, allLogs, today) {
        (7 downTo 0).map { w ->
            val wEnd = today.minusWeeks(w.toLong())
            val wStart = wEnd.minusDays(6)
            AnalyticsCalculator.completionRateForRange(allHabits, allLogs, wStart, wEnd, today) ?: 0
        }
    }

    // Discipline days (days >= 80% completion)
    val disciplineDaysThisMonth = remember(activeHabits, allLogs, today) {
        if (activeHabits.isEmpty()) 0
        else {
            var c = today.withDayOfMonth(1)
            var count = 0
            while (!c.isAfter(today)) {
                val r = AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, c, c, today) ?: 0
                if (r >= 80) count++
                c = c.plusDays(1)
            }
            count
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Insights",
            subtitle = "Execution ledger & analytics",
            actions = {
                IconButton(onClick = onOpenWeeklyReview, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Assessment, contentDescription = "Reports", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Week | Month | Year Pill (matching Image 1)
            item(key = "period_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(colors.surface)
                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Week", "Month", "Year").forEachIndexed { idx, label ->
                        val selected = periodTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .background(if (selected) colors.accent else colors.surface)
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
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onAccent else colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Date Navigator Bar (<  7 Dec – 13 Dec, 2026  >  Today)
            item(key = "date_nav") {
                ExecutingCard(customPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { periodOffset-- }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = colors.textPrimary)
                        }
                        Text(
                            text = rangeLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (periodOffset < 0) periodOffset++ }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next",
                                    tint = if (periodOffset < 0) colors.textPrimary else colors.textTertiary
                                )
                            }
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable { periodOffset = 0 }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick Studio Links Dock
            item(key = "quick_dock") {
                ExecutingCard(customPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        DockTile("Reports", Icons.Outlined.Assessment, onOpenWeeklyReview, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(24.dp).background(colors.borderSubtle))
                        DockTile("Focus", Icons.Outlined.Bolt, onOpenFocus, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(24.dp).background(colors.borderSubtle))
                        DockTile("Journal", Icons.Outlined.EditNote, onOpenJournal, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(24.dp).background(colors.borderSubtle))
                        DockTile("Tracker", Icons.Outlined.WaterDrop, onOpenTrackers, Modifier.weight(1f))
                    }
                }
            }

            // Execution Score Card
            item(key = "execution_score") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = (avgScore ?: 0) / 100f,
                            centerLabel = avgScore?.let { "$it" } ?: "—",
                            centerSubLabel = if (avgScore == null) "No data" else "/ 100",
                            size = 96.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Execution Score", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Customize weights",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp).clickable { showWeightDialog = true }
                                )
                            }
                            Text(
                                text = if (avgScore == null) {
                                    "Complete a task or log today and your score for this period starts here."
                                } else {
                                    "Computed from real check-ins, priorities, and lifestyle logs."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Score Breakdown Card
            item(key = "score_breakdown") {
                ExecutingCard {
                    StatsSectionTitle("Score breakdown")
                    Text(
                        text = "Tasks ${normW.habitWeight}% · Top 3 ${normW.priorityWeight}% · Mood, sleep & water ${normW.reflectionWeight}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BreakdownRow("Tasks · ${normW.habitWeight}%", taskRate, taskPts)
                    Spacer(modifier = Modifier.height(10.dp))
                    BreakdownRow("Top 3 · ${normW.priorityWeight}%", top3Pct, top3Pts)
                    Spacer(modifier = Modifier.height(10.dp))
                    BreakdownRow("Logs · ${normW.reflectionWeight}%", logsPct, logsPts)
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
                            text = "$periodTotalPts",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }
            }

            // 12-week heatmap
            item(key = "heatmap_12w") {
                ExecutingCard {
                    StatsSectionTitle("12-week heatmap")
                    Text("Each cell is a day; brighter means more active tasks done.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    val cols = (heatmap12Weeks.size + 6) / 7
                    Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                        val cell = 9.dp.toPx()
                        val gap = 3.dp.toPx()
                        val totalW = cols * (cell + gap) - gap
                        val startX = ((size.width - totalW) / 2f).coerceAtLeast(0f)
                        heatmap12Weeks.forEachIndexed { idx, c ->
                            val col = idx / 7
                            val row = idx % 7
                            val fill = when {
                                c.scheduledCount == 0 || c.intensity <= 0f -> colors.surfaceMuted
                                c.intensity < 0.4f -> colors.accent.copy(alpha = 0.35f)
                                c.intensity < 0.75f -> colors.accent.copy(alpha = 0.68f)
                                else -> colors.accent
                            }
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(startX + col * (cell + gap), row * (cell + gap)),
                                size = Size(cell, cell),
                                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Eight-week execution trend
            item(key = "eight_week_trend") {
                ExecutingCard {
                    StatsSectionTitle("Eight-week execution trend")
                    Text("Weekly completion trajectory across the last eight weeks.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (eightWeekTrend.all { it == 0 }) {
                        Text("Log your first day to see your trend.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else {
                        Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                            val gap = 8.dp.toPx()
                            val barW = (size.width - gap * 7) / 8f
                            eightWeekTrend.forEachIndexed { idx, pct ->
                                val frac = (pct / 100f).coerceIn(0.08f, 1f)
                                val h = size.height * frac
                                drawRoundRect(
                                    color = if (pct == 0) colors.surfaceMuted else colors.accent,
                                    topLeft = Offset(idx * (barW + gap), size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // Period Scorecard (5 Tiles matching Image 6)
            item(key = "scorecard") {
                ExecutingCard {
                    StatsSectionTitle("Period scorecard")
                    Text("Computed from real check-ins, tasks, and logs.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScoreTile("$taskRate%", "task execution", Modifier.weight(1f))
                        ScoreTile("$topStreak d", "top streak", Modifier.weight(1f))
                        ScoreTile(avgSleep?.let { "%.1fh".format(it) } ?: "—", "avg sleep", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScoreTile(avgMood?.let { "%.1f/5".format(it) } ?: "—", "avg mood", Modifier.weight(1f))
                        ScoreTile("$topTasksDone/${rangeTopTasks.size}", "top 3 tasks", Modifier.weight(1f))
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Discipline & Streaks
            item(key = "discipline_streaks") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExecutingCard(modifier = Modifier.weight(1f)) {
                        StatsSectionTitle("Discipline")
                        Text("80%+ day rate", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("$disciplineDaysThisMonth", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.accent)
                                Text("this month", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            Column {
                                Text("${focusSessions.sumOf { it.elapsedSeconds } / 60}m", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
                                Text("focus", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                        }
                    }
                    ExecutingCard(modifier = Modifier.weight(1f)) {
                        StatsSectionTitle("Streaks")
                        Text("Skips stay neutral", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("$topStreak", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
                                Text("current", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            Column {
                                Text("$bestStreak365", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
                                Text("best", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                        }
                    }
                }
            }

            // Task Consistency List (Image 7 style)
            if (activeHabits.isNotEmpty()) {
                item(key = "task_consistency") {
                    ExecutingCard {
                        StatsSectionTitle("Task consistency")
                        Text("Archived tasks preserve the history they earned.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(12.dp))
                        activeHabits.forEachIndexed { idx, task ->
                            if (idx > 0) Spacer(modifier = Modifier.height(10.dp))
                            val rate = remember(task, allLogs, rangeStart, effectiveEnd, today) {
                                AnalyticsCalculator.completionRateForRange(listOf(task), allLogs, rangeStart, effectiveEnd, today) ?: 0
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenHabitDetail(task.id) }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Text(taskBadgeEmoji(task.iconKey, task.category), style = MaterialTheme.typography.bodyMedium)
                                        Text(task.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("$rate%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.accent)
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { rate / 100f },
                                    modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(RoundedCornerShape(99.dp)),
                                    color = colors.accent,
                                    trackColor = colors.surfaceMuted
                                )
                            }
                        }
                    }
                }
            }

            // Mood, Sleep, Water Summary & Quick Log CTA (Image 7)
            item(key = "lifestyle_summary") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScoreTile(avgMood?.let { "%.1f/5".format(it) } ?: "—", "avg mood", Modifier.weight(1f))
                    ScoreTile(avgSleep?.let { "%.1fh".format(it) } ?: "—", "avg sleep", Modifier.weight(1f))
                    ScoreTile("${waterGoalDays}d", "water goal", Modifier.weight(1f))
                }
            }

            if (rangeTrackerLogs.isEmpty()) {
                item(key = "empty_trackers_cta") {
                    ExecutingCard(recessed = true) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("No Personal Tracker logs in this range", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Log mood, sleep, water, energy, or custom metrics to view period charts.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenTrackers()
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) { Text("Open Personal Tracker") }
                        }
                    }
                }
            } else {
                // Unified Personal Tracker section covering all enabled trackers
                item(key = "personal_tracker_trends") {
                    val enabledTrackers = remember(trackers) { trackers.filter { it.isEnabled }.sortedBy { it.sortOrder } }
                    ExecutingCard(onClick = {
                        haptics.buttonPress()
                        onOpenTrackers()
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatsSectionTitle("Personal Tracker")
                            Text("Open →", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        }
                        val chartDays = remember(effectiveEnd) { (13 downTo 0).map { effectiveEnd.minusDays(it.toLong()) } }
                        enabledTrackers.forEachIndexed { idx, tracker ->
                            val tLogs = rangeTrackerLogs.filter { it.trackerId == tracker.id }
                            if (tLogs.isNotEmpty()) {
                                if (idx > 0) Spacer(modifier = Modifier.height(12.dp))
                                val avgVal = tLogs.map { it.value }.average()
                                val avgFmt = "%.1f".format(avgVal).trimEnd('0').trimEnd('.')
                                val tMap = tLogs.associateBy { it.dateIso }
                                val rangeSpan = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = tracker.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Avg $avgFmt ${tracker.unit} · ${tLogs.size}d".trim(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                if (tracker.key == "mood") {
                                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                                        val stepX = size.width / 13f
                                        val pts = chartDays.mapIndexedNotNull { i, d ->
                                            tMap[d.toString()]?.value?.let { v ->
                                                Offset(i * stepX, size.height * (1f - ((v - tracker.minScale) / rangeSpan).toFloat().coerceIn(0.08f, 0.92f)))
                                            }
                                        }
                                        if (pts.size >= 2) {
                                            val path = Path().apply {
                                                moveTo(pts.first().x, pts.first().y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, color = colors.accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                        }
                                        pts.forEach { drawCircle(colors.accent, radius = 3.5.dp.toPx(), center = it) }
                                    }
                                } else {
                                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                                        val gap = 4.dp.toPx()
                                        val bw = (size.width - gap * 13) / 14f
                                        chartDays.forEachIndexed { i, d ->
                                            val v = tMap[d.toString()]?.value
                                            if (v == null) {
                                                drawRoundRect(
                                                    color = colors.surfaceMuted.copy(alpha = 0.6f),
                                                    topLeft = Offset(i * (bw + gap), size.height - 3.dp.toPx()),
                                                    size = Size(bw, 3.dp.toPx()),
                                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                                )
                                            } else {
                                                val frac = ((v - tracker.minScale) / rangeSpan).toFloat().coerceIn(0.14f, 1f)
                                                val h = size.height * frac
                                                drawRoundRect(
                                                    color = colors.accent,
                                                    topLeft = Offset(i * (bw + gap), size.height - h),
                                                    size = Size(bw, h),
                                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeightDialog) {
        var hW by remember { mutableIntStateOf(settings.scoreWeights.habitWeight) }
        var pW by remember { mutableIntStateOf(settings.scoreWeights.priorityWeight) }
        var rW by remember { mutableIntStateOf(settings.scoreWeights.reflectionWeight) }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Execution Score Weights", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Weights normalize automatically to 100%.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("Cancel", color = colors.textSecondary) } }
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
private fun BreakdownRow(label: String, percent: Int, points: Int) {
    val colors = ExecutingTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
        Text("$percent% → $points pts", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
    }
    Spacer(modifier = Modifier.height(5.dp))
    LinearProgressIndicator(
        progress = { percent / 100f },
        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
        color = colors.accent,
        trackColor = colors.surfaceMuted
    )
}

@Composable
private fun ScoreTile(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.sm))
            .background(colors.surfaceRecessed)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.sm))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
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
