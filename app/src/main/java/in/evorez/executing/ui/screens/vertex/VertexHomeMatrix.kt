package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.HomeBlockLabel
import `in`.evorez.executing.ui.components.HomeHabitRow
import `in`.evorez.executing.ui.components.HomeNumeral
import `in`.evorez.executing.ui.theme.LocalEditionDesignTokens
import `in`.evorez.executing.ui.theme.LocalEditionStateTints
import java.time.LocalDate
import java.time.format.TextStyle

/**
 * Phase 02 — VERTEX home, rebuilt as Linear-grade instrumentation.
 *
 * The signature is the weekly habit matrix: a dense grid of habit rows against the seven days of
 * the week, where each cell is a small square of state. Tapping a cell inspects that day — the
 * column header selects the date, and the list below switches to that day's items. That is the
 * one thing this edition is built to do that the others are not.
 *
 * Everything else recedes: monospace numerals, hairline rules, no decorative chrome. The matrix
 * carries the page.
 */
@Composable
internal fun VertexHomeRedesign(
    today: LocalDate,
    selectedDate: LocalDate,
    activeHabits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int?, String, List<Float>>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenScoreStats: () -> Unit,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    /**
     * The edition-agnostic quick-access strip, passed in by the caller so it sits at the top of
     * this edition's list. Renders nothing when its actions are absent.
     */
    header: (@Composable () -> Unit)? = null
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalVertexColors.current
    val tints = LocalEditionStateTints.current
    val weekDays = remember(today) { vertexWeekOf(today) }
    val selectedIso = selectedDate.toString()
    val dayLogs = logsByDate[selectedIso].orEmpty()

    val scheduledForSelected = remember(activeHabits, dayLogs, selectedDate) {
        HabitScheduleEngine.habitsForDate(activeHabits, dayLogs, selectedDate)
    }
    val doneForSelected = remember(scheduledForSelected, dayLogs, selectedDate) {
        scheduledForSelected.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, dayLogs[it.id], today) == HabitDayState.COMPLETED
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = tokens.pagePadding,
            end = tokens.pagePadding,
            top = 10.dp,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(tokens.blockGap)
    ) {
        if (header != null) {
            item(key = "vertex_smart_productivity_strip") { header() }
        }

        // With nothing to plan, a lone "SCORE 0%" card is a meaningless stat; the empty line
        // below says the one true thing about the day.
        if (activeHabits.isNotEmpty()) {
            item(key = "vertex_score_bar") {
                VertexScoreBar(
                    pct = executionSummary.first,
                    deltaLabel = executionSummary.second,
                    bars = executionSummary.third,
                    hasPlan = true,
                    onOpenScoreStats = onOpenScoreStats
                )
            }
        }

        if (activeHabits.isNotEmpty()) {
            item(key = "vertex_matrix") {
                VertexWeeklyMatrix(
                weekDays = weekDays,
                selectedDate = selectedDate,
                today = today,
                habits = activeHabits,
                logsByDate = logsByDate,
                    onSelectDate = onSelectDate,
                    onOpenHabitDetail = onOpenHabitDetail
                )
            }
        }

        if (activeHabits.isNotEmpty()) {
            item(key = "vertex_matrix_label") {
            HomeBlockLabel(
                text = selectedDate.format(
                    java.time.format.DateTimeFormatter.ofPattern(
                        "EEE d MMM",
                        java.util.Locale.getDefault()
                    )
                ).uppercase(java.util.Locale.getDefault()),
                trailing = {
                    HomeNumeral(
                        text = "$doneForSelected/${scheduledForSelected.size}",
                        color = palette.accent
                    )
                }
            )
            }
        }

        if (scheduledForSelected.isEmpty()) {
            item(key = "vertex_empty") {
                Text(
                    text = stringResource(R.string.ui_today_s_nothing_planned),
                    style = tokens.body,
                    color = palette.inkSecondary
                )
            }
        } else {
            items(items = scheduledForSelected, key = { habit -> "vertex_row_${habit.id}" }) { habit ->
                val log = dayLogs[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.cornerSmall))
                            .background(palette.cardBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerSmall))
                            .clickable(role = Role.Button) { onOpenHabitDetail(habit.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when (state) {
                                        HabitDayState.COMPLETED -> tints.done
                                        HabitDayState.INTENTIONALLY_SKIPPED -> tints.skipped
                                        HabitDayState.MISSED -> tints.missed
                                        else -> tints.pending
                                    }
                                )
                        )
                        Text(
                            text = habit.name,
                            style = tokens.title,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                        if (streak > 0) {
                            HomeNumeral(
                                text = "$streak",
                                color = palette.accent
                            )
                        }
                        val done = state == HabitDayState.COMPLETED
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    1.5.dp,
                                    if (done) tints.done else palette.cardBorder,
                                    CircleShape
                                )
                                .background(if (done) tints.done else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable(role = Role.Checkbox) {
                                    onCheckHabit(habit, selectedIso, done)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Text(
                                    text = "✓",
                                    style = tokens.caption,
                                    color = palette.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VertexScoreBar(
    pct: Int?,
    deltaLabel: String,
    bars: List<Float>,
    hasPlan: Boolean,
    onOpenScoreStats: () -> Unit
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerCard))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerCard))
            .clickable(role = Role.Button, onClick = onOpenScoreStats)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.ui_home_score),
                style = tokens.caption,
                color = palette.inkSecondary
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${pct ?: 0}%",
                    style = tokens.display,
                    color = palette.inkPrimary
                )
                if (hasPlan && deltaLabel.isNotEmpty()) {
                    Text(
                        text = deltaLabel,
                        style = tokens.caption,
                        color = palette.accent,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
        if (hasPlan) Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(36.dp)
        ) {
            bars.forEach { value ->
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = (36f * value.coerceIn(0.08f, 1f)).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.accent)
                )
            }
        }
    }
}

@Composable
private fun VertexWeeklyMatrix(
    weekDays: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    habits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalVertexColors.current
    val tints = LocalEditionStateTints.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerCard))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerCard))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ui_home_habit_matrix),
                style = tokens.heading,
                color = palette.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            weekDays.forEach { day ->
                val iso = day.toString()
                val isSelected = day == selectedDate
                val isToday = day == today
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) palette.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable(role = Role.Button) { onSelectDate(day) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, java.util.Locale.getDefault()),
                        style = tokens.caption,
                        color = when {
                            isSelected -> palette.accent
                            isToday -> palette.inkPrimary
                            else -> palette.inkSecondary
                        },
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        habits.forEach { habit ->
            val label = habit.name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = tokens.body,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button) { onOpenHabitDetail(habit.id) }
                        .padding(vertical = 3.dp)
                )
                weekDays.forEach { day ->
                    val iso = day.toString()
                    val dayLogs = logsByDate[iso].orEmpty()
                    val state = HabitScheduleEngine.resolveDayState(habit, day, dayLogs[habit.id], today)
                    val isSelectedDay = day == selectedDate
                    val cellDescription = stringResource(
                        R.string.a11y_home_matrix_cell,
                        habit.name,
                        iso,
                        state.name.lowercase()
                    )
                    val cellShape = RoundedCornerShape(5.dp)
                    val cellModifier = Modifier
                        .size(26.dp)
                        .clip(cellShape)
                        .then(
                            when (state) {
                                HabitDayState.COMPLETED ->
                                    Modifier.background(tints.done)
                                HabitDayState.PARTIALLY_COMPLETED ->
                                    Modifier.background(tints.pending)
                                HabitDayState.MISSED ->
                                    Modifier
                                        .border(1.5.dp, tints.missed, cellShape)
                                HabitDayState.INTENTIONALLY_SKIPPED ->
                                    Modifier.background(palette.cardSoft)
                                HabitDayState.PENDING ->
                                    Modifier.background(palette.cardSoft)
                                else -> Modifier
                            }
                        )
                        .then(
                            if (isSelectedDay) {
                                Modifier.border(1.dp, palette.accent, cellShape)
                            } else Modifier
                        )
                        .clickable(role = Role.Button) { onSelectDate(day) }
                        .semantics { contentDescription = cellDescription }
                    Box(
                        modifier = cellModifier,
                        contentAlignment = Alignment.Center
                    ) {
                        when (state) {
                            HabitDayState.COMPLETED -> Text(
                                text = "✓",
                                style = tokens.caption.copy(fontSize = 9.sp),
                                color = palette.onAccent
                            )
                            HabitDayState.INTENTIONALLY_SKIPPED -> Box(
                                modifier = Modifier
                                    .size(width = 10.dp, height = 2.dp)
                                    .background(tints.skipped, RoundedCornerShape(1.dp))
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

private fun vertexWeekOf(date: LocalDate): List<LocalDate> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0..6).map { monday.plusDays(it.toLong()) }
}
