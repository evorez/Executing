package `in`.evorez.executing.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.ui.components.HomeBlockLabel
import `in`.evorez.executing.ui.components.HomeCompletionRing
import `in`.evorez.executing.ui.components.HomeEmptyLine
import `in`.evorez.executing.ui.components.HomeHabitRow
import `in`.evorez.executing.ui.components.HomeNumeral
import `in`.evorez.executing.ui.theme.EditionDesignTokens
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalEditionDesignTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Phase 02 — CLASSIC home, rebuilt as Apple Reminders / Things 3.
 *
 * The direction: one calm list, generous whitespace, a circular completion ring as the single
 * statement on the page, and nothing else competing for attention. No decorative chrome, no
 * repeated dashboards, no borders everywhere. The list is the interface.
 *
 * It reads the phase 01 tokens rather than hardcoding sizes, so changing the CLASSIC direction
 * means changing [EditionDesignTokens], not this file.
 */
@Composable
internal fun ClassicHomeBody(
    settings: AppSettings,
    today: LocalDate,
    selectedDate: LocalDate,
    scheduledToday: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>,
    completedCount: Int,
    totalCount: Int,
    streakDays: Int,
    topPriorityHabits: List<HabitEntity>,
    allTasks: List<`in`.evorez.executing.data.db.TaskEntity>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onOpenTasks: () -> Unit,
    onCustomizeWidgets: (() -> Unit)? = null,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    /**
     * The edition-agnostic quick-access strip (Quick Capture, Brain Dump Inbox, Timetable
     * Import, evening review), passed in by the caller so CLASSIC stays a calm list and the
     * strip still sits at the top of it on every edition. Renders nothing when its actions
     * are absent.
     */
    header: (@Composable () -> Unit)? = null
) {
    val tokens = LocalEditionDesignTokens.current
    val colors = ExecutingTheme.colors
    val fraction = if (totalCount <= 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val weekDays = androidx.compose.runtime.remember(today) { weekOf(today) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = tokens.pagePadding,
            end = tokens.pagePadding,
            top = 8.dp,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(tokens.blockGap)
    ) {
        item(key = "classic_masthead") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = selectedDate.format(
                        DateTimeFormatter.ofPattern("EEEE, d MMMM", java.util.Locale.getDefault())
                    ),
                    style = tokens.caption,
                    color = colors.textTertiary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (selectedDate == today) {
                            stringResource(R.string.ui_today_s_title_placeholder)
                        } else {
                            stringResource(R.string.a11y_today)
                        },
                        style = tokens.display,
                        color = colors.textPrimary
                    )
                    if (onCustomizeWidgets != null) {
                        Text(
                            text = stringResource(R.string.ui_home_customize_widgets),
                            style = tokens.caption,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onCustomizeWidgets)
                                .padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }
                }
            }
        }

        // A 0% ring over an empty day is a dashboard reporting nothing; the empty line below
        // already says it once, in words.
        if (totalCount > 0) {
            if (header != null) {
                item(key = "smart_productivity_strip") { header() }
            }

            item(key = "classic_ring") {
                ClassicRingBlock(
                    fraction = fraction,
                    completedCount = completedCount,
                    totalCount = totalCount,
                    streakDays = streakDays
                )
            }
        }

        item(key = "classic_week") {
            ClassicWeekStrip(
                weekDays = weekDays,
                today = today,
                selectedDate = selectedDate,
                logs = todayLogsMap,
                habits = scheduledToday,
                onSelectDate = onSelectDate
            )
        }

        if (topPriorityHabits.isNotEmpty()) {
            item(key = "classic_top_priorities_label") {
                HomeBlockLabel(
                    text = stringResource(R.string.ui_top_3_priorities),
                    trailing = {
                        Text(
                            text = stringResource(R.string.ui_all_tasks),
                            style = tokens.caption,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onOpenTasks)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                )
            }
            items(items = topPriorityHabits, key = { habit -> "classic_top_${habit.id}" }) { habit ->
                HomeHabitRow(
                    habit = habit,
                    state = HabitScheduleEngine.resolveDayState(
                        habit = habit,
                        date = selectedDate,
                        log = todayLogsMap[habit.id],
                        today = today
                    ),
                    onClick = { onOpenHabitDetail(habit.id) },
                    onToggle = { onToggleHabit(habit) }
                )
            }
        }

        item(key = "classic_habits_label") {
            HomeBlockLabel(text = stringResource(R.string.ui_home_habits))
        }

        if (scheduledToday.isEmpty()) {
            item(key = "classic_empty") {
                HomeEmptyLine(text = stringResource(R.string.ui_today_s_nothing_planned))
            }
        } else {
            item(key = "classic_habit_list") {
                Column(verticalArrangement = Arrangement.spacedBy(tokens.rowGap)) {
                    scheduledToday.forEach { habit ->
                        val log = todayLogsMap[habit.id]
                        val state = HabitScheduleEngine.resolveDayState(
                            habit = habit,
                            date = selectedDate,
                            log = log,
                            today = today
                        )
                        val stateText = when (state) {
                            `in`.evorez.executing.domain.model.HabitDayState.MISSED ->
                                stringResource(R.string.ui_home_missed)
                            `in`.evorez.executing.domain.model.HabitDayState.INTENTIONALLY_SKIPPED ->
                                stringResource(R.string.ui_skipped)
                            else -> null
                        }
                        val line = stateText ?: if (habit.type == `in`.evorez.executing.domain.model.HabitType.DURATION) {
                            val minutes = habit.durationMinutes
                            val logged = log?.recordedValue?.toInt() ?: 0
                            stringResource(
                                R.string.ui_home_min_of,
                                logged.toString(),
                                minutes.toString()
                            )
                        } else if (habit.unit.isNotEmpty()) {
                            val logged = log?.recordedValue ?: 0.0
                            "${formatNum(logged)} / ${formatNum(habit.targetValue)} ${habit.unit}"
                        } else null
                        HomeHabitRow(
                            habit = habit,
                            state = state,
                            detail = line,
                            onClick = { onOpenHabitDetail(habit.id) },
                            onToggle = { onToggleHabit(habit) }
                        )
                    }
                }
            }
        }

        if (allTasks.isNotEmpty()) {
            item(key = "classic_tasks_label") {
                HomeBlockLabel(text = stringResource(R.string.ui_home_tasks))
            }
            items(items = allTasks, key = { task -> "classic_task_${task.id}" }) { task ->
                ClassicTaskRow(task = task)
            }
        }
    }
}

@Composable
private fun ClassicRingBlock(
    fraction: Float,
    completedCount: Int,
    totalCount: Int,
    streakDays: Int
) {
    val tokens = LocalEditionDesignTokens.current
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerCard))
            .background(colors.surfaceElevated)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        HomeCompletionRing(
            fraction = fraction,
            size = 84.dp,
            stroke = 9.dp,
            trackColor = colors.surfaceMuted,
            progressColor = colors.accent
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = tokens.numeral.copy(fontWeight = FontWeight.Bold, fontSize = tokens.display.fontSize),
                    color = colors.textPrimary
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.ui_today_s_progress),
                style = tokens.heading,
                color = colors.textPrimary
            )
            Text(
                text = if (totalCount <= 0) {
                    stringResource(R.string.ui_today_s_nothing_planned)
                } else if (completedCount >= totalCount) {
                    stringResource(R.string.ui_home_all_done)
                } else {
                    stringResource(
                        R.string.ui_home_done_of,
                        completedCount.toString(),
                        totalCount.toString()
                    )
                },
                style = tokens.body,
                color = colors.textSecondary
            )
            if (streakDays > 0) {
                Text(
                    text = stringResource(R.string.ui_home_day_streak, streakDays.toString()),
                    style = tokens.caption,
                    color = colors.textTertiary
                )
            }
        }
    }
}

@Composable
private fun ClassicWeekStrip(
    weekDays: List<LocalDate>,
    today: LocalDate,
    selectedDate: LocalDate,
    logs: Map<Long, HabitLogEntity>,
    habits: List<HabitEntity>,
    onSelectDate: (LocalDate) -> Unit
) {
    val tokens = LocalEditionDesignTokens.current
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerCard))
            .background(colors.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        weekDays.forEach { day ->
            val selected = day == selectedDate
            val isToday = day == today
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onSelectDate(day) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = day.dayOfWeek.getDisplayName(
                        java.time.format.TextStyle.NARROW,
                        java.util.Locale.getDefault()
                    ),
                    style = tokens.caption,
                    color = if (selected) colors.accent else colors.textTertiary
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.accent else colors.surfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    HomeNumeral(
                        text = day.dayOfMonth.toString(),
                        color = if (selected) colors.onAccent else if (isToday) colors.textPrimary else colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicTaskRow(task: `in`.evorez.executing.data.db.TaskEntity) {
    val tokens = LocalEditionDesignTokens.current
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerSmall))
            .background(colors.surfaceElevated)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (task.isCompleted) colors.accent else colors.surfaceMuted)
        )
        Text(
            text = task.title,
            style = tokens.title,
            color = if (task.isCompleted) colors.textTertiary else colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun weekOf(date: LocalDate): List<LocalDate> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0..6).map { monday.plusDays(it.toLong()) }
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
