package `in`.evorez.executing.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.input.pointer.pointerInput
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
import `in`.evorez.executing.domain.engine.HeatmapDayCell
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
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
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }

    val todayScore = remember(allHabits, allLogs, allTasks, journalEntries, trackerLogs, settings.scoreWeights, today) {
        ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = allHabits,
            logsForDate = allLogs.filter { it.dateIso == todayIso },
            tasksForDate = allTasks.filter { it.dateIso == todayIso },
            journalEntriesForDate = journalEntries.filter { it.dateIso == todayIso },
            trackerLogsForDate = trackerLogs.filter { it.dateIso == todayIso },
            weights = settings.scoreWeights,
            today = today
        )
    }

    val dailyRate = remember(allHabits, allLogs, today) {
        AnalyticsCalculator.completionRateForRange(allHabits, allLogs, today, today, today)
    }
    val weeklyRate = remember(allHabits, allLogs, today) {
        AnalyticsCalculator.completionRateForRange(allHabits, allLogs, today.minusDays(6), today, today)
    }
    val monthlyRate = remember(allHabits, allLogs, today) {
        AnalyticsCalculator.completionRateForRange(allHabits, allLogs, today.withDayOfMonth(1), today, today)
    }
    val weeklyComp = remember(allHabits, allLogs, focusSessions, today) {
        AnalyticsCalculator.compareWeekly(allHabits, allLogs, focusSessions, today)
    }
    val annualHeatmap = remember(allHabits, allLogs, today) {
        AnalyticsCalculator.buildAnnualHeatmap(allHabits, allLogs, today, daysBack = 363)
    }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    var inspectedCell by remember { mutableStateOf<HeatmapDayCell?>(null) }
    var showWeightDialog by remember { mutableStateOf(false) }

    val totalFocusMinutes = remember(focusSessions) { focusSessions.sumOf { it.elapsedSeconds } / 60 }
    val completedPriorities = remember(allTasks) { allTasks.count { it.isTopThree && it.isCompleted } }
    val totalPriorities = remember(allTasks) { allTasks.count { it.isTopThree } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Insights",
            subtitle = "Local analytics & execution score",
            actions = {
                IconButton(onClick = onOpenWeeklyReview, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.Assessment, contentDescription = "Weekly Review & Reports", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Tool Links (Focus / Journal / Trackers / Weekly Review)
            item(key = "hub_links") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubTile("Review", Icons.Outlined.Assessment, onOpenWeeklyReview, Modifier.weight(1f))
                    HubTile("Focus", Icons.Outlined.Bolt, onOpenFocus, Modifier.weight(1f))
                    HubTile("Journal", Icons.Outlined.EditNote, onOpenJournal, Modifier.weight(1f))
                    HubTile("Trackers", Icons.Outlined.WaterDrop, onOpenTrackers, Modifier.weight(1f))
                }
            }

            // Execution Score Card
            item(key = "execution_score") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Execution Score", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        IconButton(onClick = { showWeightDialog = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Tune, contentDescription = "Customize weights", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (todayScore.totalScore == null) {
                        Text(
                            text = "Unavailable today — complete a habit, priority, or reflection log to compute today's score.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ExecutingProgressRing(
                                progress = todayScore.totalScore / 100f,
                                centerLabel = "${todayScore.totalScore}",
                                centerSubLabel = "/ 100"
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(todayScore.explanation, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            if (activeHabits.isEmpty() && allLogs.isEmpty() && focusSessions.isEmpty()) {
                item(key = "stats_empty") {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Analytics,
                        title = "Insights appear after recording progress",
                        message = "Complete habits, finish focus blocks, or log daily trackers to unlock consistency charts and streaks."
                    )
                }
            } else {
                item(key = "consistency_summary") {
                    ExecutingCard {
                        Text("Consistency & Volume", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatBlock("Daily", dailyRate?.let { "$it%" } ?: "—")
                            StatBlock("7-Day", weeklyRate?.let { "$it%" } ?: "—")
                            StatBlock("Month", monthlyRate?.let { "$it%" } ?: "—")
                            StatBlock("Focus", "${totalFocusMinutes}m")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val deltaSign = if (weeklyComp.deltaPercent >= 0) "+" else ""
                        Text(
                            text = "Week-over-week: $deltaSign${weeklyComp.deltaPercent}% vs prior 7 days · Priorities: $completedPriorities/$totalPriorities · Routines: ${routines.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Annual Activity Heatmap (GitHub-style)
                item(key = "annual_heatmap") {
                    ExecutingCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Annual Activity Heatmap", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("52 weeks", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        val cols = (annualHeatmap.size + 6) / 7
                        val cellDp = 12.dp
                        val gapDp = 3.dp
                        val scrollState = rememberScrollState(initial = Int.MAX_VALUE)

                        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
                            Canvas(
                                modifier = Modifier
                                    .width((cellDp + gapDp) * cols)
                                    .height((cellDp + gapDp) * 7)
                                    .pointerInput(annualHeatmap) {
                                        detectTapGestures { offset ->
                                            val step = (cellDp + gapDp).toPx()
                                            val col = (offset.x / step).toInt()
                                            val row = (offset.y / step).toInt()
                                            val idx = col * 7 + row
                                            inspectedCell = annualHeatmap.getOrNull(idx)
                                        }
                                    }
                            ) {
                                val cellPx = cellDp.toPx()
                                val gapPx = gapDp.toPx()
                                annualHeatmap.forEachIndexed { idx, cell ->
                                    val c = idx / 7
                                    val r = idx % 7
                                    val fill = when {
                                        cell.scheduledCount == 0 -> colors.surfaceElevated
                                        cell.intensity <= 0f -> colors.surfaceMuted
                                        cell.intensity < 0.4f -> colors.accent.copy(alpha = 0.30f)
                                        cell.intensity < 0.75f -> colors.accent.copy(alpha = 0.62f)
                                        else -> colors.accent
                                    }
                                    drawRoundRect(
                                        color = fill,
                                        topLeft = Offset(c * (cellPx + gapPx), r * (cellPx + gapPx)),
                                        size = Size(cellPx, cellPx),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = inspectedCell?.let {
                                "${it.date}: ${it.completedCount} of ${it.scheduledCount} habits completed"
                            } ?: "Tap any cell to inspect a specific date.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Lifestyle Tracker Trends
                val enabledTrackers = trackers.filter { it.isEnabled }
                if (enabledTrackers.isNotEmpty() && trackerLogs.isNotEmpty()) {
                    item(key = "tracker_trends") {
                        ExecutingCard {
                            Text("14-Day Lifestyle Trends", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            enabledTrackers.take(3).forEach { tracker ->
                                val logsMap = trackerLogs.filter { it.trackerId == tracker.id }.associateBy { it.dateIso }
                                val days = (13 downTo 0).map { today.minusDays(it.toLong()) }
                                val avg = days.mapNotNull { logsMap[it.toString()]?.value }.takeIf { it.isNotEmpty() }?.average()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tracker.name, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                    Text(
                                        avg?.let { "Avg: %.1f %s".format(it, tracker.unit) } ?: "No logs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                                    val gap = 4.dp.toPx()
                                    val bw = (size.width - gap * 13) / 14f
                                    val range = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
                                    days.forEachIndexed { idx, d ->
                                        val v = logsMap[d.toString()]?.value
                                        val frac = if (v == null) 0.1f else ((v - tracker.minScale) / range).toFloat().coerceIn(0.15f, 1f)
                                        val h = size.height * frac
                                        drawRoundRect(
                                            color = if (v == null) colors.surfaceMuted else colors.accent,
                                            topLeft = Offset(idx * (bw + gap), size.height - h),
                                            size = Size(bw, h),
                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }

                // Per-Habit Breakdown
                if (activeHabits.isNotEmpty()) {
                    item(key = "habit_stats_header") {
                        SectionHeader("Habit Breakdown")
                    }
                    items(activeHabits, key = { it.id }) { habit ->
                        val stats = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today)
                        ExecutingCard(onClick = { onOpenHabitDetail(habit.id) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("${stats.completionRatePercent}%", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { stats.completionRatePercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                color = colors.accent,
                                trackColor = colors.surfaceMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Current streak: ${stats.currentStreak}d · Best: ${stats.longestStreak}d · ${stats.totalCompleted}/${stats.totalScheduled} completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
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
            containerColor = colors.surfaceElevated,
            title = { Text("Execution Score Weights", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Weights are normalized automatically to 100%.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Habits: $hW", color = colors.textPrimary)
                    Slider(value = hW.toFloat(), onValueChange = { hW = it.roundToInt() }, valueRange = 0f..100f)
                    Text("Top Priorities: $pW", color = colors.textPrimary)
                    Slider(value = pW.toFloat(), onValueChange = { pW = it.roundToInt() }, valueRange = 0f..100f)
                    Text("Reflection / Trackers: $rW", color = colors.textPrimary)
                    Slider(value = rW.toFloat(), onValueChange = { rW = it.roundToInt() }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateScoreWeights(ExecutionScoreWeights(hW, pW, rW))
                        showWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HubTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    val colors = ExecutingTheme.colors
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}
