package com.evorez.executing.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.pressableClick
import com.evorez.executing.ui.components.sharedTaskBounds
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.LocalTime

@Suppress("UNUSED_PARAMETER")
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
        formatFriendlyDateWithDay(today, today)
    }
    val bottomClearance = LocalExecutingBottomClearance.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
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
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            // 1. Daily Progress Ring Card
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

            // 2. Top 3 & Next Up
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
                                        maxLines = 2,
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

            // 3. Today's Tasks List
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
                                        .sharedTaskBounds("task_card_${habit.id}")
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.6f))
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .pressableClick { onOpenHabitDetail(habit.id) }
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.sharedTaskBounds("task_title_${habit.id}")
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
        }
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

private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
