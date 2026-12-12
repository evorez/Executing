package Com.Evorez.executing.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.EvoSheetDialog
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import java.time.LocalDate

/**
 * HABIT-01: one habit's whole history - heatmap, streaks, completion and the actions that
 * respect the ledger (edit, archive). It is read-only apart from those two actions; every
 * check-in still happens in the grid, where the day lives.
 */
@Composable
fun HabitDetailScreen(
    habitId: Long,
    container: AppContainer,
    onBack: () -> Unit,
    onEdit: (HabitEntity) -> Unit,
    onArchive: (HabitEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val habitsState = dao.observeHabits().collectAsLoadState()
    val habits = habitsState.readyState()?.value
    val habit = habits?.firstOrNull { it.id == habitId }
    val today = remember { LocalDate.now() }
    val rangeStart = remember(today) { today.minusDays(365) }
    val logsState = remember(habitId, rangeStart) {
        dao.observeHabitLogs(rangeStart.toEpochDay(), today.toEpochDay())
    }.collectAsLoadState()
    val logs = logsState.readyState()?.value.orEmpty().filter { it.habitId == habitId }
    var confirmArchive by rememberSaveable { mutableStateOf(false) }
    val tokens = LocalExecutingTokens.current

    BackHandler { onBack() }

    Column(
        modifier
            .fillMaxSize()
            .background(tokens.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    LucideIcons.ChevronLeft,
                    contentDescription = "Back",
                    tint = tokens.textSecondary,
                )
            }
            Text(
                "Habit detail",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (habit != null) {
                TextButton(onClick = { onEdit(habit) }) { Text("Edit", color = tokens.accentText) }
            }
        }
        if (habits == null) {
            Text(
                "Loading…",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            return@Column
        }
        if (habit == null) {
            Text(
                "This habit is no longer in the ledger.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            return@Column
        }

        Text(
            "${habit.icon} ${habit.title}",
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            buildString {
                append(if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) "Time / value" else "Check / cross")
                if (habit.targetHint.isNotBlank()) append(" · ${habit.targetHint}")
                if (habit.isArchived) append(" · Archived")
            },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        Spacer(Modifier.height(EvoTokens.Space16))

        val currentStreak = habitStreak(logs, today, endingToday = true)
        val bestStreak = habitBestStreak(logs, rangeStart, today)
        val thirtyDay = habitCompletionPercent(logs, today.minusDays(29), today)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
            DetailStat(
                value = "$currentStreak",
                caption = "Day streak",
                modifier = Modifier.weight(1f),
            )
            DetailStat(
                value = "$bestStreak",
                caption = "Best (365d)",
                modifier = Modifier.weight(1f),
            )
            DetailStat(
                value = "$thirtyDay%",
                caption = "Last 30 days",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(EvoTokens.Space16))

        EvoCard(modifier = Modifier.fillMaxWidth()) {
            Text("12-WEEK HEATMAP", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
            Spacer(Modifier.height(10.dp))
            HabitHeatmap(logs = logs, today = today)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    DateLedger.formatDate(today.minusDays(83)),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    DateLedger.formatDate(today),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                )
            }
        }
        Spacer(Modifier.height(EvoTokens.Space16))

        EvoCard(modifier = Modifier.fillMaxWidth()) {
            Text("LAST 14 DAYS", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.Space8)) {
                (13 downTo 0).forEach { offset ->
                    val day = today.minusDays(offset.toLong())
                    val status = logs.firstOrNull { it.epochDay == day.toEpochDay() }?.status
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when (status) {
                                        HabitStatus.DONE -> tokens.success.copy(alpha = 0.22f)
                                        HabitStatus.MISSED -> tokens.danger.copy(alpha = 0.18f)
                                        HabitStatus.SKIPPED -> tokens.hairline
                                        else -> tokens.surface
                                    },
                                )
                                .semantics {
                                    contentDescription = "$day, ${status ?: "not logged"}"
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when (status) {
                                    HabitStatus.DONE -> "✓"
                                    HabitStatus.MISSED -> "✗"
                                    HabitStatus.SKIPPED -> "–"
                                    else -> "·"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (status) {
                                    HabitStatus.DONE -> tokens.success
                                    HabitStatus.MISSED -> tokens.danger
                                    else -> tokens.textMuted
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${day.dayOfMonth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(EvoTokens.Space16))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.Space8)) {
            TextButton(
                onClick = { confirmArchive = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(if (habit.isArchived) "Unarchive habit" else "Archive habit", color = tokens.accentText)
            }
        }
        Text(
            "Archiving hides this habit from future days and keeps every past cell intact. " +
                "Skipping a day is neutral: it never counts against completion or streaks.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(EvoTokens.ScrollEndClearance))
    }

    val archivedHabit = habit
    if (confirmArchive && archivedHabit != null) {
        EvoSheetDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text(if (archivedHabit.isArchived) "Unarchive this habit?" else "Archive this habit?") },
            text = {
                Text(
                    if (archivedHabit.isArchived) {
                        "It will return to future days with all of its history."
                    } else {
                        "It disappears from future days. Past check-ins stay in the ledger."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onArchive(archivedHabit)
                    confirmArchive = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmArchive = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DetailStat(
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = modifier) {
        Text(
            value,
            fontFamily = LocalNumericFontFamily.current,
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            caption,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
        )
    }
}

@Composable
private fun HabitHeatmap(logs: List<Com.Evorez.executing.data.HabitLogEntity>, today: LocalDate) {
    val tokens = LocalExecutingTokens.current
    val weeks = 12
    val daysPerWeek = 7
    val start = remember(today) { today.minusDays((weeks * daysPerWeek - 1).toLong()) }
    val byDay = remember(logs) { logs.associateBy { it.epochDay } }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics {
                contentDescription = "Twelve week heatmap for this habit"
            },
    ) {
        val gap = 2.dp.toPx()
        val cell = ((size.width - gap * (weeks - 1)) / weeks)
            .coerceAtMost((size.height - gap * (daysPerWeek - 1)) / daysPerWeek)
        val gridWidth = cell * weeks + gap * (weeks - 1)
        val left = ((size.width - gridWidth) / 2f).coerceAtLeast(0f)
        (0 until weeks * daysPerWeek).forEach { index ->
            val day = start.plusDays(index.toLong())
            val status = byDay[day.toEpochDay()]?.status
            val colour = when (status) {
                HabitStatus.DONE -> tokens.accent
                HabitStatus.MISSED -> tokens.danger.copy(alpha = 0.45f)
                HabitStatus.SKIPPED -> tokens.hairline
                else -> tokens.hairline.copy(alpha = 0.35f)
            }
            val week = index / daysPerWeek
            val dayIndex = index % daysPerWeek
            drawRoundRect(
                color = colour,
                topLeft = Offset(left + week * (cell + gap), dayIndex * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f),
            )
        }
    }
}

/** Current streak for one habit: consecutive DONE days ending today, or yesterday if today is open. */
internal fun habitStreak(
    logs: List<Com.Evorez.executing.data.HabitLogEntity>,
    today: LocalDate,
    endingToday: Boolean,
): Int {
    val byDay = logs.associateBy { it.epochDay }
    var day = if (endingToday && byDay[today.toEpochDay()]?.status != HabitStatus.DONE) {
        today.minusDays(1)
    } else {
        today
    }
    var streak = 0
    while (true) {
        when (byDay[day.toEpochDay()]?.status) {
            HabitStatus.DONE -> {
                streak++
                day = day.minusDays(1)
            }
            // A skipped day is neutral: it neither continues nor breaks the run.
            HabitStatus.SKIPPED -> day = day.minusDays(1)
            else -> return streak
        }
    }
}

internal fun habitBestStreak(
    logs: List<Com.Evorez.executing.data.HabitLogEntity>,
    start: LocalDate,
    end: LocalDate,
): Int {
    val byDay = logs.associateBy { it.epochDay }
    var best = 0
    var current = 0
    var day = start
    while (!day.isAfter(end)) {
        when (byDay[day.toEpochDay()]?.status) {
            HabitStatus.DONE -> current++
            HabitStatus.SKIPPED -> Unit
            else -> current = 0
        }
        best = maxOf(best, current)
        day = day.plusDays(1)
    }
    return best
}

/** DONE days over non-skipped days; skipped days are neutral, never a miss. */
internal fun habitCompletionPercent(
    logs: List<Com.Evorez.executing.data.HabitLogEntity>,
    start: LocalDate,
    end: LocalDate,
): Int {
    val byDay = logs.associateBy { it.epochDay }
    var done = 0
    var counted = 0
    var day = start
    while (!day.isAfter(end)) {
        when (byDay[day.toEpochDay()]?.status) {
            HabitStatus.DONE -> {
                done++
                counted++
            }
            HabitStatus.SKIPPED -> Unit
            else -> counted++
        }
        day = day.plusDays(1)
    }
    return if (counted == 0) 0 else (done * 100f / counted).toInt()
}
