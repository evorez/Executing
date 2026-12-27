package `in`.evorez.executing.ui.components.widgets

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.TopPriorityItem
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.screens.mochi.MochiClayCheckmark
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
internal fun UniversalWidgetContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    swipeEnabled: Boolean = false,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val compact = widget.mode == UniversalWidgetMode.COMPACT || widget.size == UniversalWidgetSize.SMALL
    val expandedTall = widget.size == UniversalWidgetSize.TALL || widget.size == UniversalWidgetSize.EXPANDED
    val showTitle = widget.style.showTitle

    when (widget.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> UniversalWidgetAuraContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            swipeEnabled = swipeEnabled,
            onToggleHabitToday = onToggleHabitToday,
            onToggleTask = onToggleTask,
            onOpenHabitDetail = onOpenHabitDetail,
            onOpenFocus = onOpenFocus,
            onToggleDiscipline = onToggleDiscipline,
            onOpenHabits = onOpenHabits
        )

        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE -> UniversalWidgetAuraTimelineContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            swipeEnabled = swipeEnabled,
            onToggleHabitToday = onToggleHabitToday,
            onToggleTask = onToggleTask,
            onOpenHabitDetail = onOpenHabitDetail,
            onOpenFocus = onOpenFocus,
            onToggleDiscipline = onToggleDiscipline,
            onOpenHabits = onOpenHabits
        )

        UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.MOCHI_STREAK_FLAME,
        UniversalWidgetKind.MOCHI_QUICK_FOCUS,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> UniversalWidgetMochiContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            onOpenFocus = onOpenFocus,
            onLogHydration = onLogHydration
        )

        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_HERO_RING,
        UniversalWidgetKind.VERTEX_WEEK_STRIP,
        UniversalWidgetKind.NEON_WEEK_MATRIX,
        UniversalWidgetKind.NEON_PROGRESS_BENTO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE,
        UniversalWidgetKind.LUMINA_BEST_TIME,
        UniversalWidgetKind.LUMINA_SUNRISE_RING -> UniversalWidgetVertexNeonLuminaContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            metrics = metrics,
            compact = compact,
            showTitle = showTitle
        )

        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
        UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
        UniversalWidgetKind.GOALS_PROGRESS,
        UniversalWidgetKind.JOURNAL_REFLECTION,
        UniversalWidgetKind.STREAK_REWARDS_BADGE,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU -> UniversalWidgetClassicGoalsContent(
            widget = widget,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            onOpenFocus = onOpenFocus,
            onLogHydration = onLogHydration,
            onOpenHabits = onOpenHabits,
            onOpenGoals = onOpenGoals
        )
    }
}

@Composable
internal fun UniversalWidgetAuraContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    swipeEnabled: Boolean,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE -> {
            val positive = metrics.scoreDelta >= 0
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.a11y_execution_score),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.inkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (positive) tokens.mintSoft else tokens.flameSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${if (positive) "▲ +" else "▼ "}${metrics.scoreDelta}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (positive) tokens.mint else tokens.flame
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${metrics.executionScore}",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 30.sp),
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = " / 100",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkMuted,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                if (widget.style.graphStyle == WidgetGraphStyle.RING) {
                    ExecutingProgressRing(
                        progress = metrics.executionScore / 100f,
                        centerLabel = "${metrics.executionScore}%",
                        size = 56.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((metrics.executionScore / 100f).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(tokens.accentDeep, tokens.accent)))
                        )
                    }
                }
                if (expandedTall) {
                    Text(
                        text = "Today: ${metrics.completedTodayCount}/${metrics.totalTodayCount} · 30d: ${metrics.consistency30Pct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        UniversalWidgetKind.AURA_STAT_TRIO -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniMetricCol(
                    icon = Icons.Outlined.LocalFireDepartment,
                    tint = tokens.flame,
                    value = "${metrics.bestStreak}d",
                    label = "Streak",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricCol(
                    icon = Icons.Outlined.TrackChanges,
                    tint = tokens.accent,
                    value = "${metrics.consistency30Pct}%",
                    label = "Consistency",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricCol(
                    icon = Icons.Outlined.CheckCircle,
                    tint = tokens.mint,
                    value = "${metrics.completedTodayCount}/${metrics.totalTodayCount}",
                    label = "Today",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> {
            val topResolution = remember(
                metrics.today,
                data.activeHabits,
                metrics.todayLogsMap,
                data.allTasks,
                data.settings.skippedTaskKeys
            ) {
                TopPriorityEngine.resolveForDate(
                    targetDate = metrics.today,
                    allHabits = data.activeHabits,
                    logsForTargetDate = metrics.todayLogsMap,
                    allTasks = data.allTasks,
                    skippedTaskKeys = data.settings.skippedTaskKeys,
                    today = metrics.today,
                    maxSlots = TopPriorityEngine.DEFAULT_MAX_SLOTS
                )
            }
            val priorityItems: List<TopPriorityItem> = remember(
                topResolution,
                metrics.scheduledToday,
                widget.style.dataSource
            ) {
                if (widget.style.dataSource == WidgetDataSource.TIMED) {
                    metrics.scheduledToday
                        .filter { it.startTimeMinutes != null || it.reminderTimeMinutes != null }
                        .take(TopPriorityEngine.DEFAULT_MAX_SLOTS)
                        .map { h ->
                            TopPriorityItem.HabitPriority(
                                habit = h,
                                isPinned = h.isTopThree,
                                sortTimeMinutes = h.startTimeMinutes ?: h.reminderTimeMinutes ?: Int.MAX_VALUE,
                                sortCreatedAtMillis = h.createdAtMillis,
                                sortId = h.id
                            )
                        }
                } else {
                    topResolution.topPriorities
                }
            }
            val limit = if (compact) 2 else TopPriorityEngine.DEFAULT_MAX_SLOTS
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.ui_top_priorities),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary
                            )
                        }
                        Text(
                            text = "${priorityItems.size}/${TopPriorityEngine.DEFAULT_MAX_SLOTS}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkMuted
                        )
                    }
                }
                if (priorityItems.isEmpty()) {
                    Text(
                        text = if (topResolution.allPrioritiesCompleted) {
                            "All top priorities completed for today."
                        } else {
                            "Pin habits or add today's tasks to fill your Top 3."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                } else {
                    val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
                    val reduceMotion = ExecutingTheme.reduceMotion
                    val todayIso = metrics.today.toString()
                    priorityItems.take(limit).forEach { item ->
                        when (item) {
                            is TopPriorityItem.HabitPriority -> {
                                val habit = item.habit
                                val dayState = HabitScheduleEngine.resolveDayState(
                                    habit,
                                    metrics.today,
                                    metrics.todayLogsMap[habit.id],
                                    metrics.today
                                )
                                val done = dayState == HabitDayState.COMPLETED
                                val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = swipeEnabled,
                                    isCompleted = done,
                                    isSkipped = skipped,
                                    shape = RoundedCornerShape(10.dp),
                                    liteMode = data.settings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(habit, todayIso)
                                        } else {
                                            onToggleHabitToday(habit)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(habit, todayIso) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenHabitDetail(habit.id) }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                if (habit.emoji.isNotBlank()) append("${habit.emoji} ")
                                                append(habit.name)
                                                if (skipped) append(" · Skipped")
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (done || skipped) TextDecoration.LineThrough else null
                                            ),
                                            color = if (done || skipped) tokens.inkMuted else tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (phase4Actions != null && !done &&
                                            (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                        ) {
                                            val curVal = metrics.todayLogsMap[habit.id]?.recordedValue ?: 0.0
                                            val tgtVal = HabitScheduleEngine.effectiveTargetValue(habit)
                                            Text(
                                                text = "${LinkedTrackerEngine.formatQuantity(curVal)}/${LinkedTrackerEngine.formatQuantity(tgtVal)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tokens.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(tokens.accent.copy(alpha = 0.14f))
                                                    .clickable { phase4Actions.openQuickLogForHabit(habit, todayIso) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        if (renderEdition == AppEdition.MOCHI) {
                                            MochiClayCheckmark(
                                                checked = done,
                                                size = 22.dp,
                                                onClick = { onToggleHabitToday(habit) }
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(if (done) tokens.accent else Color.Transparent)
                                                    .border(1.5.dp, if (done) tokens.accent else tokens.inkMuted.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                                    .clickable { onToggleHabitToday(habit) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (done) {
                                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is TopPriorityItem.TaskPriority -> {
                                val task = item.task
                                val done = task.isCompleted
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleTask(task) }
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (done) TextDecoration.LineThrough else null
                                        ),
                                        color = if (done) tokens.inkMuted else tokens.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (renderEdition == AppEdition.MOCHI) {
                                        MochiClayCheckmark(
                                            checked = done,
                                            size = 22.dp,
                                            onClick = { onToggleTask(task) }
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (done) tokens.accent else Color.Transparent)
                                                .border(1.5.dp, if (done) tokens.accent else tokens.inkMuted.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                                .clickable { onToggleTask(task) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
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

        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> {
            if (widget.size == UniversalWidgetSize.SMALL || widget.size == UniversalWidgetSize.MEDIUM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.trackBg)
                            .clickable { onOpenFocus() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.shortcut_focus_short), style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text("${data.settings.defaultPomodoroWorkMin}:00", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.a11y_focus), tint = tokens.accent, modifier = Modifier.size(18.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.trackBg)
                            .clickable { onToggleDiscipline() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (data.settings.disciplineModeEnabled) "Strict" else "Standard", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Icon(Icons.Outlined.Shield, contentDescription = stringResource(R.string.a11y_discipline), tint = tokens.accent, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg)
                            .clickable { onOpenFocus() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.shortcut_focus_short), style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text("${data.settings.defaultPomodoroWorkMin}:00", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(tokens.accentDeep, tokens.accent))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.a11y_focus), tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg)
                            .clickable { onToggleDiscipline() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.a11y_discipline), style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text(if (data.settings.disciplineModeEnabled) "Strict" else "On", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = stringResource(R.string.a11y_discipline), tint = tokens.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}
