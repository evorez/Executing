@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.executing.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.core.DateLedger
import com.executing.app.core.MoodDefaults
import com.executing.app.core.MoodLabelSet
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.GridHairlines
import com.executing.app.ui.components.MonthSwitcher
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.StatBadge
import com.executing.app.ui.components.WaterDroplet
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun TrackersScreen(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val settings by container.settings.settings.collectAsState(initial = Settings())
    val bounds = DateLedger.monthBounds(month)
    val notes by remember(bounds.first, bounds.last) {
        dao.observeNotesInRange(bounds.first, bounds.last)
    }.collectAsState(initial = emptyList())
    val labels = MoodLabels.decode(settings.moodLabelsJson)
    val levels = MoodLabels.levels(settings.moodScale, labels)
    val moodMax = MoodLabels.max(settings.moodScale)
    val scope = rememberCoroutineScope()
    var moodDay by remember { mutableStateOf<Long?>(null) }
    var sleepDay by remember { mutableStateOf<Long?>(null) }
    var waterDay by remember { mutableStateOf<Long?>(null) }
    var showMoodLabels by remember { mutableStateOf(false) }
    val noteByDay = notes.associateBy { it.epochDay }
    val moodValues = notes.mapNotNull { it.moodScore?.toDouble() }
    val sleepValues = notes.mapNotNull { it.sleepHours }
    val moodAverage = if (moodValues.isEmpty()) "–" else "%.1f".format(moodValues.average())
    val sleepAverage = if (sleepValues.isEmpty()) "–" else "%.1f h".format(sleepValues.average())
    val waterDaysAtGoal = notes.count { it.waterGlasses >= settings.waterGoal }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 8.dp),
    ) {
        MonthSwitcher(month, onMonthChange)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StatBadge("avg mood", moodAverage, PillTone.LAVENDER, Modifier.weight(1f))
            StatBadge("avg sleep", sleepAverage, PillTone.MINT, Modifier.weight(1f))
            StatBadge("water goal", "$waterDaysAtGoal d", PillTone.CYAN, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Mood tracker", PillTone.LAVENDER) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = settings.moodScale == MoodScale.CLEAN_5,
                    onClick = { scope.launch { container.settings.setMoodScale(MoodScale.CLEAN_5) } },
                    label = { Text("Clean 5-Level") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = settings.moodScale == MoodScale.RAW_6,
                    onClick = { scope.launch { container.settings.setMoodScale(MoodScale.RAW_6) } },
                    label = { Text("Raw 6-Level") },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Monthly average: $moodAverage / $moodMax", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                SmallAction("Edit raw labels", { showMoodLabels = true }, tone = PillTone.PINK)
            }
            Spacer(Modifier.height(9.dp))
            MoodChart(
                month = month,
                max = moodMax,
                levels = levels,
                faces = MoodLabels.faces(settings.moodScale),
                notes = notes,
                onDayTap = { moodDay = it },
            )
            Spacer(Modifier.height(5.dp))
            Text("Tap a day column to plot or change its dot. Dots connect in day order.", style = MaterialTheme.typography.bodySmall, color = LocalLedgerPalette.current.muted)
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Sleep tracker (hours)", PillTone.MINT) {
            Text("Monthly average: $sleepAverage · target ${formatSleep(settings.sleepTarget)}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(9.dp))
            SleepChart(
                month = month,
                notes = notes,
                targetHours = settings.sleepTarget.toFloat(),
                onDayTap = { sleepDay = it },
            )
            Spacer(Modifier.height(5.dp))
            Text("Tap a bar to log sleep in 0.5-hour steps (0–14h). Dashed line is your target.", style = MaterialTheme.typography.bodySmall, color = LocalLedgerPalette.current.muted)
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Water tracker (glasses)", PillTone.CYAN) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Goal ${settings.waterGoal} glasses · tap +1 · long-press exact", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = settings.autoMarkWaterHabit,
                    onCheckedChange = { scope.launch { container.settings.setAutoMarkWaterHabit(it) } },
                )
            }
            Text("Auto-mark the Drink Water habit when the goal is reached", style = MaterialTheme.typography.labelSmall, color = LocalLedgerPalette.current.muted)
            Spacer(Modifier.height(10.dp))
            DateLedger.splitMonth(month.year, month.monthValue).forEach { range ->
                Text("Days ${range.first}–${range.last}", style = MaterialTheme.typography.labelMedium, fontFamily = NumericFont)
                Spacer(Modifier.height(5.dp))
                WaterHalfGrid(
                    range = range,
                    month = month,
                    noteByDay = noteByDay,
                    goal = settings.waterGoal,
                    onTap = { day -> scope.launch { container.repository.incrementWater(day) } },
                    onLongPress = { waterDay = it },
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    moodDay?.let { day ->
        val current = noteByDay[day]?.moodScore
        MoodEntryDialog(
            day = DateLedger.fromEpochDay(day),
            max = moodMax,
            levels = levels,
            faces = MoodLabels.faces(settings.moodScale),
            current = current,
            onDismiss = { moodDay = null },
            onSave = { score ->
                scope.launch { container.repository.setMood(day, score) }
                moodDay = null
            },
        )
    }
    sleepDay?.let { day ->
        SleepEntryDialog(
            day = DateLedger.fromEpochDay(day),
            current = noteByDay[day]?.sleepHours,
            onDismiss = { sleepDay = null },
            onSave = { hours ->
                scope.launch { container.repository.setSleepHours(day, hours) }
                sleepDay = null
            },
        )
    }
    waterDay?.let { day ->
        WaterEntryDialog(
            day = DateLedger.fromEpochDay(day),
            current = noteByDay[day]?.waterGlasses ?: 0,
            goal = settings.waterGoal,
            onDismiss = { waterDay = null },
            onSave = { count ->
                scope.launch { container.repository.setWaterGlasses(day, count) }
                waterDay = null
            },
        )
    }
    if (showMoodLabels) {
        MoodLabelsDialog(
            initial = labels,
            onDismiss = { showMoodLabels = false },
            onSave = { updated ->
                scope.launch {
                    container.settings.setMoodLabelsJson(MoodLabels.encode(updated))
                    container.settings.setMoodScale(MoodScale.RAW_6)
                }
                showMoodLabels = false
            },
        )
    }
}

@Composable
private fun MoodChart(
    month: YearMonth,
    max: Int,
    levels: List<String>,
    faces: List<String>,
    notes: List<DailyNoteEntity>,
    onDayTap: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val days = month.lengthOfMonth()
    val cellWidth = 22.dp
    val chartHeight = 210.dp
    val chartWidth = cellWidth * days
    val bandColors = listOf(palette.mint, palette.cyan, palette.sky, palette.peach, palette.pink, palette.lavender)
    val scrollState = rememberScrollState()
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.width(116.dp).height(chartHeight)) {
            levels.forEachIndexed { index, label ->
                val score = max - index
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    Column {
                        Text("${faces.getOrNull(score - 1) ?: ""} $score", fontFamily = NumericFont, style = MaterialTheme.typography.labelMedium)
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.muted)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).horizontalScroll(scrollState)) {
            Canvas(
                Modifier
                    .width(chartWidth)
                    .height(chartHeight)
                    .pointerInput(days, max) {
                        detectTapGestures { offset ->
                            val cell = cellWidth.toPx()
                            val day = (offset.x / cell).toInt() + 1
                            onDayTap(month.atDay(day.coerceIn(1, days)).toEpochDay())
                        }
                    },
            ) {
                val bandHeight = size.height / max
                val cell = cellWidth.toPx()
                for (row in 0 until max) {
                    drawRect(
                        color = bandColors[row % bandColors.size].copy(alpha = if (palette.ink == androidx.compose.ui.graphics.Color(0xFFF1F3F5)) 0.22f else 0.34f),
                        topLeft = Offset(0f, row * bandHeight),
                        size = Size(size.width, bandHeight),
                    )
                    drawLine(palette.grid, Offset(0f, row * bandHeight), Offset(size.width, row * bandHeight), 1.dp.toPx())
                }
                drawLine(palette.grid, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                for (column in 0..days) {
                    drawLine(palette.grid, Offset(column * cell, 0f), Offset(column * cell, size.height), 1.dp.toPx())
                }
                val points = notes.mapNotNull { note ->
                    val score = note.moodScore ?: return@mapNotNull null
                    val day = DateLedger.fromEpochDay(note.epochDay).dayOfMonth
                    val clamped = score.coerceIn(1, max)
                    val y = size.height - ((clamped - 1 + 0.5f) / max) * size.height
                    Offset((day - 0.5f) * cell, y)
                }.sortedBy { it.x }
                if (points.size > 1) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (index in 1 until points.size) {
                            val previous = points[index - 1]
                            val current = points[index]
                            val midX = (previous.x + current.x) / 2f
                            cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                        }
                    }
                    drawPath(path, color = palette.ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }
                points.forEach { point ->
                    drawCircle(palette.surface, radius = 4.2.dp.toPx(), center = point)
                    drawCircle(palette.ink, radius = 2.8.dp.toPx(), center = point)
                }
            }
            Row(Modifier.width(chartWidth).height(18.dp)) {
                repeat(days) { index ->
                    Text(
                        "${index + 1}",
                        modifier = Modifier.width(cellWidth),
                        fontFamily = NumericFont,
                        fontSize = 7.sp,
                        textAlign = TextAlign.Center,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepChart(
    month: YearMonth,
    notes: List<DailyNoteEntity>,
    targetHours: Float,
    onDayTap: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val days = month.lengthOfMonth()
    val cellWidth = 22.dp
    val chartHeight = 210.dp
    val chartWidth = cellWidth * days
    val scrollState = rememberScrollState()
    Row(Modifier.fillMaxWidth()) {
        Column(
            Modifier.width(36.dp).height(chartHeight),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            listOf(12, 10, 8, 6, 4, 2, 0).forEach { label ->
                Text(label.toString(), fontFamily = NumericFont, fontSize = 9.sp, color = palette.muted)
            }
        }
        Column(Modifier.weight(1f).horizontalScroll(scrollState)) {
            Canvas(
                Modifier
                    .width(chartWidth)
                    .height(chartHeight)
                    .pointerInput(days) {
                        detectTapGestures { offset ->
                            val cell = cellWidth.toPx()
                            val day = (offset.x / cell).toInt() + 1
                            onDayTap(month.atDay(day.coerceIn(1, days)).toEpochDay())
                        }
                    },
            ) {
                val cell = cellWidth.toPx()
                val barWidth = cell * 0.60f
                for (hour in 0..12 step 2) {
                    val y = size.height - (hour / 12f) * size.height
                    drawLine(palette.grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                for (column in 0..days) {
                    drawLine(palette.grid.copy(alpha = 0.55f), Offset(column * cell, 0f), Offset(column * cell, size.height), 1.dp.toPx())
                }
                val targetY = size.height - (targetHours.coerceIn(0f, 12f) / 12f) * size.height
                drawLine(
                    palette.targetLine,
                    Offset(0f, targetY),
                    Offset(size.width, targetY),
                    1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 7.dp.toPx()), 0f),
                )
                notes.forEach { note ->
                    val hours = note.sleepHours ?: return@forEach
                    val day = DateLedger.fromEpochDay(note.epochDay).dayOfMonth
                    val clamped = hours.coerceIn(0.0, 12.0).toFloat()
                    val barHeight = (clamped / 12f) * size.height
                    drawRect(
                        color = palette.sleepBar,
                        topLeft = Offset((day - 1) * cell + (cell - barWidth) / 2f, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                    )
                }
            }
            Row(Modifier.width(chartWidth).height(18.dp)) {
                repeat(days) { index ->
                    Text(
                        "${index + 1}",
                        modifier = Modifier.width(cellWidth),
                        fontFamily = NumericFont,
                        fontSize = 7.sp,
                        textAlign = TextAlign.Center,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterHalfGrid(
    range: IntRange,
    month: YearMonth,
    noteByDay: Map<Long, DailyNoteEntity>,
    goal: Int,
    onTap: (Long) -> Unit,
    onLongPress: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val days = range.toList()
    val cellWidth = 36.dp
    val rowHeight = 60.dp
    val today = LocalDate.now().toEpochDay()
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            Box(Modifier.width(cellWidth * days.size).height(rowHeight)) {
                GridHairlines(columns = days.size, rows = 1, cellWidth = cellWidth, rowHeight = rowHeight)
                Row(Modifier.width(cellWidth * days.size).height(rowHeight)) {
                    days.forEach { day ->
                        val epochDay = month.atDay(day).toEpochDay()
                        val glasses = noteByDay[epochDay]?.waterGlasses ?: 0
                        val isToday = epochDay == today
                        Column(
                            Modifier
                                .width(cellWidth)
                                .height(rowHeight)
                                .then(if (isToday) Modifier.background(palette.now.copy(alpha = 0.12f)) else Modifier)
                                .combinedClickable(
                                    onClick = { onTap(epochDay) },
                                    onLongClick = { onLongPress(epochDay) },
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("$day", fontSize = 8.sp, fontFamily = NumericFont, color = palette.muted)
                            WaterDroplet(fill = glasses / goal.coerceAtLeast(1).toFloat())
                            Text("$glasses", fontSize = 8.sp, fontFamily = NumericFont)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodEntryDialog(
    day: LocalDate,
    max: Int,
    levels: List<String>,
    faces: List<String>,
    current: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mood · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                levels.forEachIndexed { index, level ->
                    val score = max - index
                    FilterChip(
                        selected = current == score,
                        onClick = { onSave(score) },
                        label = { Text("$score  ${faces.getOrNull(score - 1) ?: ""}  $level") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(null) }) { Text("Clear day") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MoodLabelsDialog(
    initial: MoodLabelSet,
    onDismiss: () -> Unit,
    onSave: (MoodLabelSet) -> Unit,
) {
    var labels by remember { mutableStateOf(initial) }
    fun update(index: Int, value: String) {
        val raw = labels.raw.toMutableList()
        while (raw.size < 6) raw.add("")
        raw[index] = value
        labels = labels.copy(raw = raw.take(6))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize raw 6 mood labels") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                (6 downTo 1).forEachIndexed { index, score ->
                    OutlinedTextField(
                        value = labels.raw.getOrNull(index) ?: "",
                        onValueChange = { update(index, it) },
                        label = { Text("Level $score") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(5.dp))
                }
                SmallAction(
                    "Use notebook labels (including F***ed up)",
                    { labels = labels.copy(raw = MoodDefaults.NOTEBOOK_RAW) },
                    tone = PillTone.PINK,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(labels) }) { Text("Save labels") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SleepEntryDialog(
    day: LocalDate,
    current: Double?,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit,
) {
    var hours by rememberSaveable(day.toEpochDay()) { mutableStateOf(current ?: 8.0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(formatSleep(hours), fontFamily = NumericFont, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { hours = (it * 2.0).roundToInt() / 2.0 },
                    valueRange = 0f..14f,
                    steps = 27,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("-0.5h", { hours = (hours - 0.5).coerceIn(0.0, 14.0) }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
                    SmallAction("+0.5h", { hours = (hours + 0.5).coerceIn(0.0, 14.0) }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(hours) }) { Text("Save sleep") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null) }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun WaterEntryDialog(
    day: LocalDate,
    current: Int,
    goal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var count by rememberSaveable(day.toEpochDay()) { mutableStateOf(current.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Water · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = count,
                    onValueChange = { count = it.filter(Char::isDigit) },
                    label = { Text("Exact glasses") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("Goal $goal", { count = goal.toString() }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    SmallAction("0", { count = "0" }, tone = PillTone.LAVENDER, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { Button(onClick = { onSave((count.toIntOrNull() ?: 0).coerceIn(0, 99)) }) { Text("Save water") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatSleep(hours: Double): String {
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}
