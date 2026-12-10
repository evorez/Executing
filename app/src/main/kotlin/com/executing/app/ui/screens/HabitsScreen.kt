@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.executing.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitCellMode
import com.executing.app.core.HabitStats
import com.executing.app.core.HabitStatus
import com.executing.app.core.HabitViewMode
import com.executing.app.data.AppContainer
import com.executing.app.data.HabitEntity
import com.executing.app.data.HabitLogEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.EmptyHint
import com.executing.app.ui.components.InfoTooltip
import com.executing.app.ui.components.MonthSwitcher
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.components.StatBadge
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.YearMonth

@Composable
private fun StarterHabitChips(
    onAdd: (title: String, mode: String, target: String, valueFirst: Boolean) -> Unit,
) {
    val starters = listOf(
        StarterHabit("Drink water", HabitCellMode.CHECK_CROSS, "", false),
        StarterHabit("Read 20 pages", HabitCellMode.TIME_OR_VALUE, "20p", true),
        StarterHabit("Move 20 min", HabitCellMode.TIME_OR_VALUE, "20m", true),
        StarterHabit("Sleep 8 h", HabitCellMode.TIME_OR_VALUE, "8h", true),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        starters.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { starter ->
                    SmallAction(
                        text = "+ ${starter.title}",
                        onClick = { onAdd(starter.title, starter.mode, starter.target, starter.valueFirst) },
                        tone = PillTone.MINT,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class StarterHabit(
    val title: String,
    val mode: String,
    val target: String,
    val valueFirst: Boolean,
)

internal data class CellEditorState(
    val habit: HabitEntity,
    val epochDay: Long,
    val current: HabitLogEntity?,
)

@Composable
fun HabitsScreen(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit = {},
) {
    val dao = container.database.dao()
    val settingsState = container.settings.settings.collectAsLoadState()
    val allHabitsState = dao.observeHabits().collectAsLoadState()
    val bounds = DateLedger.monthBounds(month)
    val logsState = dao.observeHabitLogs(bounds.first, bounds.last).collectAsLoadState()
    val today = LocalDate.now()
    val streakLogsState = dao.observeHabitLogs(today.minusDays(60).toEpochDay(), today.toEpochDay())
        .collectAsLoadState()
    val settingsReady = settingsState.readyState()
    val allHabitsReady = allHabitsState.readyState()
    val logsReady = logsState.readyState()
    val streakLogsReady = streakLogsState.readyState()
    if (settingsReady == null || allHabitsReady == null || logsReady == null || streakLogsReady == null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 8.dp),
        ) {
            MonthSwitcher(month, onMonthChange, onOpenCalendar = onOpenCalendar)
            Spacer(Modifier.height(10.dp))
            BlankLoadingCard()
        }
        return
    }
    val settings = settingsReady.value
    val allHabits = allHabitsReady.value
    val logs = logsReady.value
    val streakLogs = streakLogsReady.value
    val visibleHabits = HabitStats.habitsForMonth(allHabits, month)
    val throughDay = if (YearMonth.from(today) == month) today.toEpochDay() else bounds.last
    val completion = HabitStats.monthlyCompletion(visibleHabits, logs, bounds.first, bounds.last, throughDay)
    val streak = HabitStats.currentDailyStreak(allHabits, streakLogs, today.toEpochDay())
    val scope = rememberCoroutineScope()
    var showManage by remember { mutableStateOf(false) }
    var cellEditor by remember { mutableStateOf<CellEditorState?>(null) }

    fun onCellClick(habit: HabitEntity, epochDay: Long, current: HabitLogEntity?) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE && habit.valueFirst) {
            cellEditor = CellEditorState(habit, epochDay, current)
        } else {
            scope.launch { container.repository.cycleHabitLog(habit, epochDay) }
        }
    }

    fun onCellLongPress(habit: HabitEntity, epochDay: Long, current: HabitLogEntity?) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) {
            cellEditor = CellEditorState(habit, epochDay, current)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 8.dp),
    ) {
        MonthSwitcher(month, onMonthChange, onOpenCalendar = onOpenCalendar)
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBadge("month complete", "$completion%", PillTone.MINT, Modifier.weight(1f))
            StatBadge("daily streak", "$streak d", PillTone.PEACH, Modifier.weight(1f))
            StatBadge("habits", "${visibleHabits.size}", PillTone.SKY, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = settings.habitViewMode == HabitViewMode.SPLIT,
                onClick = { scope.launch { container.settings.setHabitViewMode(HabitViewMode.SPLIT) } },
                label = { Text("Split 1–15 / 16–${month.lengthOfMonth()}") },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = settings.habitViewMode == HabitViewMode.CONTINUOUS,
                onClick = { scope.launch { container.settings.setHabitViewMode(HabitViewMode.CONTINUOUS) } },
                label = { Text("Full sheet") },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showManage = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Manage habits")
            }
        }
        Spacer(Modifier.height(10.dp))

        if (visibleHabits.isEmpty()) {
            EmptyState(
                title = "Start with one small habit",
                body = "Pick a starter chip or open Manage habits. Starter habits can be edited or archived later.",
                icon = com.executing.app.ui.icons.LucideIcons.ListChecks,
                actions = {
                    StarterHabitChips { title, mode, target, valueFirst ->
                        scope.launch {
                            container.repository.addHabit(
                                title = title,
                                icon = "•",
                                cellMode = mode,
                                targetHint = target,
                                valueFirst = valueFirst,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SmallAction(
                        "Open Manage habits",
                        { showManage = true },
                        tone = PillTone.MINT,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        } else if (settings.habitViewMode == HabitViewMode.CONTINUOUS) {
            PaperCard("Habit tracker • continuous sheet", PillTone.MINT) {
                HabitTable(
                    range = 1..month.lengthOfMonth(),
                    month = month,
                    habits = visibleHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = ::onCellClick,
                    onCellLongPress = ::onCellLongPress,
                )
            }
        } else {
            val ranges = DateLedger.splitMonth(month.year, month.monthValue)
            PaperCard("Habit tracker • days ${ranges[0].first}–${ranges[0].last}", PillTone.MINT) {
                HabitTable(
                    range = ranges[0],
                    month = month,
                    habits = visibleHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = ::onCellClick,
                    onCellLongPress = ::onCellLongPress,
                )
            }
            Spacer(Modifier.height(12.dp))
            PaperCard("Habit tracker • days ${ranges[1].first}–${ranges[1].last}", PillTone.MINT) {
                HabitTable(
                    range = ranges[1],
                    month = month,
                    habits = visibleHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = ::onCellClick,
                    onCellLongPress = ::onCellLongPress,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Tap: blank → ✓ → ✗ → blank. Long-press a time/value habit to write compact values like 6:30 or 7.5h directly in its cell.",
            style = MaterialTheme.typography.bodySmall,
            color = LocalLedgerPalette.current.muted,
        )
        Spacer(Modifier.height(8.dp))
        }
    }

    if (showManage) {
        HabitManagementDialog(
            habits = allHabits,
            onDismiss = { showManage = false },
            onSaveHabit = { habit ->
                scope.launch {
                    if (habit.id == 0L) {
                        container.repository.addHabit(
                            title = habit.title,
                            icon = habit.icon,
                            cellMode = habit.cellMode,
                            targetHint = habit.targetHint,
                            valueFirst = habit.valueFirst,
                        )
                    } else {
                        container.repository.saveHabit(habit)
                    }
                }
            },
            onArchive = { habit, archived ->
                scope.launch { container.repository.archiveHabit(habit, archived) }
            },
            onReorder = { habit, direction ->
                scope.launch { container.repository.reorderHabit(habit, direction) }
            },
        )
    }

    cellEditor?.let { state ->
        ValueCellEditorDialog(
            state = state,
            onDismiss = { cellEditor = null },
            onSave = { status, value ->
                scope.launch {
                    container.repository.setHabitLog(state.habit, state.epochDay, status, value)
                    cellEditor = null
                }
            },
        )
    }
}

@Composable
private fun HabitTable(
    range: IntRange,
    month: YearMonth,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    compact: Boolean,
    onCellClick: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onCellLongPress: (HabitEntity, Long, HabitLogEntity?) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val days = range.toList()
    val cellWidth = 44.dp
    val rowHeight = 52.dp
    val leftWidth = if (compact) 136.dp else 164.dp
    val summaryWidth = if (compact) 44.dp else 52.dp
    val gridWidth = cellWidth * days.size
    val tableHeight = rowHeight * (habits.size + 1)
    val logsByKey = logs.associateBy { it.habitId to it.epochDay }
    val todayEpoch = LocalDate.now().toEpochDay()
    val dayStart = month.atDay(range.first).toEpochDay()
    val dayEnd = month.atDay(range.last).toEpochDay()
    val scrollState = rememberHabitGridScroll(month, range, cellWidth)

    Box(Modifier.fillMaxWidth().height(tableHeight)) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(leftWidth).fillMaxHeight()) {
                Box(
                    Modifier
                        .width(leftWidth)
                        .height(rowHeight)
                        .background(palette.surface)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        "  #  Habit",
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                habits.forEachIndexed { index, habit ->
                    Box(
                        Modifier
                            .width(leftWidth)
                            .height(rowHeight)
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        InfoTooltip(
                            text = habit.title,
                            showOnLongPress = true,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "${index + 1}. ${habit.icon} ${habit.title}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 15.sp,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = if (habit.isArchived) palette.muted else palette.ink,
                            )
                        }
                    }
                }
            }
            Row(Modifier.weight(1f).horizontalScroll(scrollState)) {
                Box(Modifier.width(gridWidth).fillMaxHeight()) {
                    Column(Modifier.width(gridWidth)) {
                    Row(Modifier.width(gridWidth).height(rowHeight)) {
                        days.forEach { day ->
                            val isToday = month.atDay(day).toEpochDay() == todayEpoch
                            Box(
                                Modifier
                                    .width(cellWidth)
                                    .height(rowHeight)
                                    .then(
                                        if (isToday) {
                                            Modifier.background(palette.now.copy(alpha = 0.16f))
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    day.toString(),
                                    fontFamily = NumericFont,
                                    fontSize = 12.sp,
                                    color = palette.ink,
                                )
                            }
                        }
                    }
                    habits.forEach { habit ->
                        Row(Modifier.width(gridWidth).height(rowHeight)) {
                            days.forEach { day ->
                                val epochDay = month.atDay(day).toEpochDay()
                                val log = logsByKey[habit.id to epochDay]
                                val isToday = epochDay == todayEpoch
                                HabitCell(
                                    log = log,
                                    width = cellWidth,
                                    height = rowHeight,
                                    today = isToday,
                                    onClick = { onCellClick(habit, epochDay, log) },
                                    onLongClick = { onCellLongPress(habit, epochDay, log) },
                                )
                            }
                        }
                        }
                    }
                }
            }
            Column(Modifier.width(summaryWidth).fillMaxHeight()) {
                Box(
                    Modifier
                        .width(summaryWidth)
                        .height(rowHeight)
                        .background(palette.surface),
                    contentAlignment = Alignment.Center,
                ) { Text("Σ", fontFamily = NumericFont) }
                habits.forEach { habit ->
                    val done = HabitStats.rowDoneCount(habit, logs, dayStart..dayEnd)
                    Box(
                        Modifier
                            .width(summaryWidth)
                            .height(rowHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$done/${days.size}",
                            fontFamily = NumericFont,
                            fontSize = 12.sp,
                            color = palette.ink,
                        )
                    }
                }
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val stroke = 1.dp.toPx()
            val left = leftWidth.toPx()
            val summary = summaryWidth.toPx()
            val cell = cellWidth.toPx()
            val row = rowHeight.toPx()
            val centerRight = (size.width - summary).coerceAtLeast(left)
            val line = palette.grid
            drawLine(line, Offset(0f, 0f), Offset(0f, size.height), stroke)
            drawLine(line, Offset(left, 0f), Offset(left, size.height), stroke)
            drawLine(line, Offset(centerRight, 0f), Offset(centerRight, size.height), stroke)
            drawLine(line, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
            if (centerRight > left) {
                val scroll = scrollState.value.toFloat()
                clipRect(left = left, top = 0f, right = centerRight, bottom = size.height) {
                    for (column in 1 until days.size) {
                        val x = left + column * cell - scroll
                        if (x > left && x < centerRight) {
                            drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                        }
                    }
                }
            }
            for (rowIndex in 0..habits.size) {
                val y = rowIndex * row
                drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
            }
        }
    }
}

@Composable
private fun rememberHabitGridScroll(
    month: YearMonth,
    range: IntRange,
    cellWidth: Dp,
): ScrollState {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val viewport = scrollState.viewportSize
    LaunchedEffect(month, range, viewport) {
        val today = LocalDate.now()
        val target = if (YearMonth.from(today) == month && today.dayOfMonth in range && viewport > 0) {
            val cell = with(density) { cellWidth.toPx() }
            val index = today.dayOfMonth - range.first
            (index * cell - (viewport - cell) / 2f).roundToInt()
        } else {
            0
        }
        scrollState.scrollTo(target.coerceAtLeast(0))
    }
    return scrollState
}

@Composable
private fun HabitCell(
    log: HabitLogEntity?,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    today: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val text = log?.shortValue?.takeIf { it.isNotBlank() }
        ?: when (log?.status) {
            HabitStatus.DONE -> "✓"
            HabitStatus.MISSED -> "✗"
            else -> ""
        }
    val targetInk = when (log?.status) {
        HabitStatus.DONE -> palette.done
        HabitStatus.MISSED -> palette.missed
        else -> palette.ink
    }
    val reduced = rememberReducedMotion()
    val ink by animateColorAsState(
        targetValue = targetInk,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "habit-cell-ink",
    )
    val todayColor by animateColorAsState(
        targetValue = if (today) palette.now.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "habit-cell-today",
    )
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(todayColor)
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = NumericFont,
            fontSize = if ((text.length) > 3) 12.sp else 13.sp,
            color = ink,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ValueCellEditorDialog(
    state: CellEditorState,
    onDismiss: () -> Unit,
    onSave: (String?, String) -> Unit,
) {
    var value by rememberSaveable(state.habit.id, state.epochDay) {
        mutableStateOf(state.current?.shortValue ?: "")
    }
    var status by rememberSaveable(state.habit.id, state.epochDay) {
        mutableStateOf(state.current?.status ?: HabitStatus.DONE)
    }
    val quickValues = listOf("5:00", "5:30", "6:00", "7.5h", "8h", "2-3L")
    val keypad = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(":", ".", "h", "⌫"),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${state.habit.icon} ${state.habit.title}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text("Day ${DateLedger.fromEpochDay(state.epochDay).dayOfMonth} · compact cell value", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value / time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    quickValues.take(3).forEach { quick ->
                        SmallAction(quick, { value = quick }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    quickValues.drop(3).forEach { quick ->
                        SmallAction(quick, { value = quick }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                keypad.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { key ->
                            Button(
                                onClick = {
                                    value = if (key == "⌫") value.dropLast(1) else value + key
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                                shape = RoundedCornerShape(8.dp),
                            ) { Text(key, fontFamily = NumericFont) }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == HabitStatus.DONE,
                        onClick = { status = HabitStatus.DONE },
                        label = { Text("✓ Done") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = status == HabitStatus.MISSED,
                        onClick = { status = HabitStatus.MISSED },
                        label = { Text("✗ Missed") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(status, value) }) { Text("Save cell") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null, "") }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun HabitManagementDialog(
    habits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onArchive: (HabitEntity, Boolean) -> Unit,
    onReorder: (HabitEntity, Int) -> Unit,
) {
    var editor by remember { mutableStateOf<HabitEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp),
        title = { Text("Manage habits") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                SmallAction("+ Add habit", { showAdd = true }, tone = PillTone.MINT, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                habits.forEachIndexed { index, habit ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, LocalLedgerPalette.current.grid, RoundedCornerShape(8.dp))
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${index + 1}.", fontFamily = NumericFont, modifier = Modifier.width(25.dp))
                        Text(habit.icon, fontSize = 17.sp)
                        Spacer(Modifier.width(5.dp))
                        Column(Modifier.weight(1f)) {
                            Text(habit.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) "Time / value" else "Check / cross"}${if (habit.targetHint.isBlank()) "" else " · ${habit.targetHint}"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalLedgerPalette.current.muted,
                            )
                        }
                        IconButton(onClick = { onReorder(habit, -1) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up")
                        }
                        IconButton(onClick = { onReorder(habit, 1) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down")
                        }
                        IconButton(onClick = { editor = habit }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit habit")
                        }
                        IconButton(onClick = { onArchive(habit, !habit.isArchived) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (habit.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                contentDescription = if (habit.isArchived) "Unarchive habit" else "Archive habit",
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
                Text(
                    "Archiving hides a habit from future months while keeping all past cell history intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalLedgerPalette.current.muted,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
    if (showAdd || editor != null) {
        HabitEditorDialog(
            initial = editor,
            onDismiss = {
                showAdd = false
                editor = null
            },
            onSave = { habit ->
                onSaveHabit(habit)
                showAdd = false
                editor = null
            },
        )
    }
}

@Composable
internal fun HabitEditorDialog(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
) {
    var title by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.title ?: "") }
    var icon by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.icon ?: "✅") }
    var targetHint by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.targetHint ?: "") }
    var mode by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.cellMode ?: HabitCellMode.CHECK_CROSS) }
    var valueFirst by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.valueFirst ?: false) }
    val emojiChoices = listOf("✅", "⏰", "😴", "🧘", "🏃", "☀️", "🥗", "💧", "📚", "🎬", "🧠", "📖", "✍️", "🌙")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add habit" else "Edit habit") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit title") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = icon, onValueChange = { icon = it }, label = { Text("Icon / emoji") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    emojiChoices.take(7).forEach { emoji ->
                        SmallAction(emoji, { icon = emoji }, tone = PillTone.SKY)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    emojiChoices.drop(7).forEach { emoji ->
                        SmallAction(emoji, { icon = emoji }, tone = PillTone.SKY)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = targetHint, onValueChange = { targetHint = it }, label = { Text("Target note (5:00 AM, 2–3L…)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == HabitCellMode.CHECK_CROSS,
                        onClick = { mode = HabitCellMode.CHECK_CROSS },
                        label = { Text("✓ / ✗") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = mode == HabitCellMode.TIME_OR_VALUE,
                        onClick = { mode = HabitCellMode.TIME_OR_VALUE },
                        label = { Text("Time / value") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = valueFirst && mode == HabitCellMode.TIME_OR_VALUE,
                        onCheckedChange = { valueFirst = it },
                        enabled = mode == HabitCellMode.TIME_OR_VALUE,
                    )
                    Text("Tap opens value keypad first", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val cleanMode = mode
                    val base = initial?.copy(
                        title = title.trim(),
                        icon = icon.ifBlank { "•" },
                        targetHint = targetHint.trim(),
                        cellMode = cleanMode,
                        valueFirst = valueFirst && cleanMode == HabitCellMode.TIME_OR_VALUE,
                    ) ?: HabitEntity(
                        title = title.trim(),
                        icon = icon.ifBlank { "•" },
                        targetHint = targetHint.trim(),
                        cellMode = cleanMode,
                        createdAtEpochDay = LocalDate.now().toEpochDay(),
                        valueFirst = valueFirst && cleanMode == HabitCellMode.TIME_OR_VALUE,
                    )
                    onSave(base)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
