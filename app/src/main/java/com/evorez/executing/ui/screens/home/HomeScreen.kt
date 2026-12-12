package com.evorez.executing.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.evorez.executing.R
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.ReviewRecordEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.db.TrackerLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingSpacing
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.theme.MountainSunriseArt
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

@Composable
fun HomeScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    reviews: List<ReviewRecordEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onLogHabitDelta: (HabitEntity, Double) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitCreator: () -> Unit,
    onOpenHabitNumericLog: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenQuickTaskCreator: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogMood: (Int) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val todayLogsMap = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }

    val scheduledToday = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val todayUnifiedStats = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.computeStats(activeHabits, allLogs, today, today, today = today)
    }
    val todaySummary = todayUnifiedStats.completionSummary
    val completedToday = todaySummary.completedCount
    val effectiveScheduledToday = todaySummary.scheduledCount
    val completionFraction = todaySummary.fraction
    val todayRatePercent = todaySummary.ratePercent

    val topThreeTasks = remember(scheduledToday) {
        scheduledToday.filter { it.isTopThree }.take(3)
    }

    val nextTimedTask = remember(scheduledToday, nowMinutes) {
        scheduledToday.filter {
            val start = it.startTimeMinutes ?: return@filter false
            (start + it.durationMinutes) >= nowMinutes
        }.minByOrNull { it.startTimeMinutes!! }
    }

    val bestStreak = remember(todayUnifiedStats) {
        todayUnifiedStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
    }

    val monthRate = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.withDayOfMonth(1), today, today).ratePercent
    }

    val weekKey = "${today.year}-W${today.get(WeekFields.ISO.weekOfWeekBasedYear())}"
    val weeklyFocusText = remember(reviews, weekKey) {
        reviews.firstOrNull { it.periodKey == weekKey }?.nextPrioritiesText?.takeIf { it.isNotBlank() }
    }

    val heatmap12Weeks = remember(activeHabits, allLogs, today) {
        AnalyticsCalculator.buildAnnualHeatmap(activeHabits, allLogs, today, daysBack = 83)
    }

    val sevenDays = remember(today, activeHabits, allLogs) {
        val sunday = today.minusDays((today.dayOfWeek.value % 7).toLong())
        (0..6).map { offset ->
            val day = sunday.plusDays(offset.toLong())
            val summary = AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, day, day, today)
            Triple(day, summary.completedCount, summary.fraction)
        }
    }

    val moodTracker = remember(trackers) { trackers.firstOrNull { it.key == "mood" } }
    val todayMood = remember(trackerLogs, moodTracker, todayIso) {
        moodTracker?.let { mt -> trackerLogs.firstOrNull { it.trackerId == mt.id && it.dateIso == todayIso }?.value?.toInt() }
    }

    var showQuoteDialog by remember { mutableStateOf(false) }

    val (greetingTitle, greetingSub) = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning." to "Start sharp. Execute the first block."
            hour < 17 -> "Good afternoon." to "Stay steady. Protect your focus."
            hour < 21 -> "Good evening." to "Close open loops with intention."
            else -> "Good night." to "Rest well. Tomorrow is another page."
        }
    }
    val dateLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Brand Header Bar with custom Metallic/Crimson E Logo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(androidx.compose.ui.graphics.Color(0xFF000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = "EXECUTING logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = executingWordmark("EXECUTING"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary
                )
            }
            IconButton(
                onClick = {
                    haptics.buttonPress()
                    onOpenSettings()
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(ExecutingBorders.hairline, colors.borderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Settings",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = ExecutingSpacing.navClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Greeting
            if (settings.showGreetings) {
                item(key = "greeting") {
                    Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)) {
                        Text(
                            text = greetingTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$greetingSub · $dateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 2. Mountain Sunrise Art Card
            if (settings.backgroundIllustrationEnabled) {
                item(key = "horizon_art") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(colors.surface)
                            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.md))
                    ) {
                        MountainSunriseArt(modifier = Modifier.fillMaxSize())
                        Text(
                            text = "EXECUTE THE DAY",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = colors.textPrimary.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        )
                    }
                }
            }

            // 3. Daily Progress Ring Card
            item(key = "progress_ring") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = completionFraction,
                            centerLabel = todayRatePercent?.let { "$it%" } ?: "—",
                            centerSubLabel = if (todayRatePercent == null) "No data" else null,
                            size = 86.dp,
                            strokeWidth = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (effectiveScheduledToday == 0) "No tasks" else "$completedToday / $effectiveScheduledToday",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (effectiveScheduledToday == 0) "no tasks scheduled today" else "tasks completed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // 4. Weekly Focus (clean borderless callout)
            item(key = "weekly_focus") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                        .clickable(onClick = onOpenWeeklyReview)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.accent)
                        )
                        Text("WEEKLY FOCUS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("Review →", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = weeklyFocusText ?: "Set one line to steer the week.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 12.dp))
                }
            }

            // 5. Top 3 & Next Up (clean borderless hierarchy)
            item(key = "top_3_and_next_up") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.accent)
                            )
                            Text("Top 3", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Text(
                            text = "Plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable(onClick = onOpenPlanner)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (topThreeTasks.isEmpty()) {
                        Text(
                            text = "Star up to 3 tasks that would make today count.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.clickable(onClick = onOpenQuickTaskCreator)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topThreeTasks.forEachIndexed { idx, task ->
                                val isDone = todayLogsMap[task.id]?.state == HabitDayState.COMPLETED
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleHabit(task) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "0${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isDone) colors.textTertiary else colors.accent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = task.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (isDone) TextDecoration.LineThrough else null
                                        ),
                                        color = if (isDone) colors.textTertiary else colors.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    ExecutingHairlineDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExecutingRadii.sm))
                            .clickable(onClick = onOpenPlanner)
                            .padding(vertical = 2.dp)
                    ) {
                        Text("NEXT UP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(3.dp))
                        if (nextTimedTask != null && nextTimedTask.startTimeMinutes != null) {
                            val startMin = nextTimedTask.startTimeMinutes
                            val endMin = (startMin + nextTimedTask.durationMinutes).coerceAtMost(1440)
                            Text(
                                text = "${nextTimedTask.name} · %02d:%02d – %02d:%02d".format(
                                    startMin / 60, startMin % 60,
                                    endMin / 60, endMin % 60
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                        } else {
                            Text(
                                text = "No timed tasks left today. Open Plan to schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 2.dp))
                }
            }

            // 7. Today's Tasks List
            item(key = "today_tasks_list") {
                if (scheduledToday.isEmpty()) {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.EventAvailable,
                        title = "No tasks scheduled for today",
                        message = "Create a daily task to start building your execution ledger.",
                        actionLabel = "Create First Task",
                        onAction = onOpenHabitCreator
                    )
                } else {
                    ExecutingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TODAY'S TASKS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text(
                                text = "$completedToday/$effectiveScheduledToday",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            scheduledToday.forEach { habit ->
                                val log = todayLogsMap[habit.id]
                                val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
                                val done = state == HabitDayState.COMPLETED
                                val partial = state == HabitDayState.PARTIALLY_COMPLETED

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.6f))
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .clickable { onOpenHabitDetail(habit.id) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceMuted),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = taskBadgeEmoji(habit.iconKey, habit.category),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (done) TextDecoration.LineThrough else null
                                            ),
                                            color = if (done) colors.textTertiary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = when {
                                            habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> {
                                                val v = log?.recordedValue ?: 0.0
                                                if (v > 0) "${v.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim()
                                                else "${habit.targetValue.toInt()} ${habit.unit}".trim()
                                            }
                                            habit.description.isNotBlank() -> habit.description
                                            else -> habit.category
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surface)
                                                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val step = if (habit.type == HabitType.DURATION) 15.0 else 1.0
                                                    onLogHabitDelta(habit, step)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = if (habit.type == HabitType.DURATION) "+15m" else "+1",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = colors.accent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    done -> colors.accent
                                                    partial -> colors.accentSoft
                                                    else -> colors.surfaceMuted
                                                }
                                            )
                                            .border(
                                                ExecutingBorders.hairline,
                                                if (done) colors.accent else colors.border,
                                                CircleShape
                                            )
                                            .clickable {
                                                if (habit.type == HabitType.NUMERICAL && !done) {
                                                    haptics.buttonPress()
                                                    onOpenHabitNumericLog(habit)
                                                } else {
                                                    haptics.habitCheck(!done)
                                                    onToggleHabit(habit)
                                                }
                                            }
                                            .semantics { contentDescription = "Complete ${habit.name}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (done) colors.onAccent else colors.textTertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Mood Today (clean borderless section)
            item(key = "mood_today") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text("Mood today", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Tap one to log today's mood.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    val moods = listOf(5 to "😄", 4 to "🙂", 3 to "😐", 2 to "🙁", 1 to "😞")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moods.forEach { (level, emoji) ->
                            val selected = todayMood == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accentSoft else colors.surfaceRecessed)
                                    .border(
                                        width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                        color = if (selected) colors.accent else colors.borderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onLogMood(level)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 14.dp))
                }
            }

            // 9. Quote (clean borderless editorial quote)
            item(key = "quote") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                        .clickable {
                            haptics.buttonPress()
                            showQuoteDialog = true
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text("QUOTE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    val quoteText = settings.userMantra.trim()
                    val lines = quoteText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val firstPart = lines.dropLast(1).joinToString(" ")
                    val lastLine = lines.lastOrNull().orEmpty()
                    if (firstPart.isNotBlank()) {
                        Text(
                            text = firstPart,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (lastLine.isNotBlank()) {
                        Text(
                            text = buildAnnotatedString {
                                val words = lastLine.split(Regex("\\s+")).filter { it.isNotEmpty() }
                                if (words.size >= 3) {
                                    withStyle(SpanStyle(color = colors.textPrimary)) {
                                        append(words.dropLast(2).joinToString(" "))
                                        append(" ")
                                    }
                                    withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)) {
                                        append(words.takeLast(2).joinToString(" "))
                                    }
                                } else {
                                    withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)) {
                                        append(lastLine)
                                    }
                                }
                            },
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to edit your quote",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 14.dp))
                }
            }

            // 10. Quick Actions Row (clean borderless icon actions)
            item(key = "quick_actions") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.accent)
                        )
                        Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickActionSquare("Add task", Icons.Outlined.Add, onOpenHabitCreator, Modifier.weight(1f))
                        QuickActionSquare("Insights", Icons.Outlined.Analytics, onOpenStats, Modifier.weight(1f))
                        QuickActionSquare("Plan day", Icons.Outlined.CalendarMonth, onOpenPlanner, Modifier.weight(1f))
                        QuickActionSquare("Debrief", Icons.Outlined.DarkMode, onOpenDebrief, Modifier.weight(1f))
                    }
                    ExecutingHairlineDivider()
                }
            }

            // 11. 3-Stat Row (clean 3-column metric strip separated by vertical hairlines)
            item(key = "three_stats") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniStatTile(Icons.Outlined.LocalFireDepartment, "$bestStreak", "Day Streak", onOpenStats, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(42.dp).background(colors.borderSubtle))
                        MiniStatTile(Icons.Outlined.EventAvailable, monthRate?.let { "$it%" } ?: "—", "This Month %", onOpenStats, Modifier.weight(1f))
                        Box(modifier = Modifier.width(ExecutingBorders.hairline).height(42.dp).background(colors.borderSubtle))
                        MiniStatTile(Icons.Outlined.TrackChanges, "${goals.size}", "Goals", onOpenGoals, Modifier.weight(1f))
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 8.dp))
                }
            }

            // 12. 12-Week Heatmap Card (full-width responsive cells, weekday labels, legend, tap-to-inspect)
            item(key = "heatmap_12w") {
                var inspectedIdx by remember { mutableStateOf<Int?>(null) }
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("12-WEEK HEATMAP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text(
                            text = "Full Insights →",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            modifier = Modifier.clickable(onClick = onOpenStats)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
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
                            val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { 3.dp.toPx() }
                            val availPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }
                            val cellPx = ((availPx - gapPx * (cols - 1)) / cols).coerceAtLeast(6f)
                            val canvasHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) {
                                (cellPx * 7 + gapPx * 6).toDp()
                            }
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
                            Text("Rest", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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

            // 13. Seven Days Row (clean borderless strip)
            item(key = "seven_days") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text("SEVEN DAYS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        sevenDays.forEach { (date, done, pct) ->
                            val letter = date.dayOfWeek.name.first().toString()
                            val isToday = date == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(
                                            color = colors.surfaceMuted,
                                            style = Stroke(width = 3.dp.toPx())
                                        )
                                        if (pct > 0f) {
                                            drawArc(
                                                color = colors.accent,
                                                startAngle = -90f,
                                                sweepAngle = 360f * pct,
                                                useCenter = false,
                                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$done",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isToday) colors.accent else colors.textPrimary
                                    )
                                }
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuoteDialog) {
        var draft by remember(settings.userMantra) { mutableStateOf(settings.userMantra) }
        AlertDialog(
            onDismissRequest = { showQuoteDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Quote Editor", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Your quote") },
                    minLines = 3,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            haptics.saveSuccess()
                            onUpdateSettings { it.copy(userMantra = draft.trim()) }
                        }
                        showQuoteDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showQuoteDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun QuickActionSquare(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun MiniStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
    }
}

fun taskBadgeEmoji(iconKey: String, category: String): String = when (iconKey.lowercase()) {
    "sun" -> "☀️"
    "bolt" -> "🧠"
    "book" -> "📖"
    "edit" -> "✍️"
    "moon" -> "🌙"
    "water" -> "💧"
    "run" -> "🏃"
    "dumbbell" -> "💪"
    "lotus" -> "🧘"
    "code" -> "💻"
    "shield" -> "🛡️"
    "target" -> "🎯"
    else -> when (category.lowercase()) {
        "health" -> "💧"
        "study" -> "📚"
        "fitness" -> "🏃"
        "mindfulness" -> "🧘"
        "focus", "deep work" -> "🧠"
        "planning" -> "🗓️"
        else -> "✅"
    }
}

private val Int.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
