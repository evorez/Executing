@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.core.BlockColorTag
import com.executing.app.core.DateLedger
import com.executing.app.core.HomeMetrics
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.TaskSlot
import com.executing.app.core.TimeLedger
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.DailyTaskEntity
import com.executing.app.data.DailyTimeBlockEntity
import com.executing.app.data.Settings
import com.executing.app.data.TimeBlockTemplateEntity
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.BlockTagColor
import com.executing.app.ui.components.DateSwitcher
import com.executing.app.ui.components.DebouncedTextField
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.EmptyHint
import com.executing.app.ui.components.GlassWeekStrip
import com.executing.app.ui.components.MantraCard
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PaperLines
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.theme.LocalAppFontFamily
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val epochDay = date.toEpochDay()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsState = container.settings.settings.collectAsLoadState()
    val blocksState = remember(epochDay) { dao.observeTimeBlocks(epochDay) }.collectAsLoadState()
    val tasksState = remember(epochDay) { dao.observeTasks(epochDay) }.collectAsLoadState()
    val noteState = remember(epochDay) { dao.observeNote(epochDay) }.collectAsLoadState()
    val isWeekend = DateLedger.isWeekend(epochDay)
    val templatesState = remember(isWeekend) { dao.observeTemplates(isWeekend) }.collectAsLoadState()
    val weekStart = DateLedger.weekStart(date)
    val habitsState = dao.observeHabits().collectAsLoadState()
    val weekLogsState = remember(weekStart) {
        dao.observeHabitLogs(weekStart.toEpochDay(), weekStart.plusDays(6).toEpochDay())
    }.collectAsLoadState()
    val settingsReady = settingsState.readyState()
    val blocksReady = blocksState.readyState()
    val tasksReady = tasksState.readyState()
    val noteReady = noteState.readyState()
    val templatesReady = templatesState.readyState()
    val habitsReady = habitsState.readyState()
    val weekLogsReady = weekLogsState.readyState()
    if (
        settingsReady == null || blocksReady == null || tasksReady == null ||
        noteReady == null || templatesReady == null || habitsReady == null || weekLogsReady == null
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 8.dp),
        ) {
            GlassWeekStrip(
                selectedDate = date,
                completionForDay = { 0f },
                onSelectDate = onDateChange,
                onMonthSelected = { selected -> onDateChange(selected.atDay(date.dayOfMonth.coerceAtMost(selected.lengthOfMonth()))) },
                compact = compact,
            )
            Spacer(Modifier.height(10.dp))
            BlankLoadingCard()
        }
        return
    }
    val settings = settingsReady.value
    val blocks = blocksReady.value
    val tasks = tasksReady.value
    val note = noteReady.value
    val templates = templatesReady.value
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000L)
        }
    }
    val today = LocalDate.now()
    val habits = habitsReady.value
    val weekLogs = weekLogsReady.value
    var showTemplateEditor by remember { mutableStateOf(false) }
    var blockEditor by remember { mutableStateOf<DailyTimeBlockEntity?>(null) }
    var showAddBlock by remember { mutableStateOf(false) }
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 8.dp),
    ) {
        GlassWeekStrip(
            selectedDate = date,
            completionForDay = { day -> HomeMetrics.completionForDay(habits, weekLogs, day.toEpochDay()) },
            onSelectDate = onDateChange,
            onMonthSelected = { selected ->
                onDateChange(selected.atDay(date.dayOfMonth.coerceAtMost(selected.lengthOfMonth())))
            },
            compact = compact,
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
        PaperCard("Daily plan • time blocks", PillTone.SKY) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallAction("Load template", {
                    scope.launch {
                        val loaded = container.repository.loadTemplateForDay(epochDay)
                        toast(if (loaded) "Template loaded into this empty day." else "This day already has blocks; nothing was overwritten.")
                    }
                }, tone = PillTone.SKY, modifier = Modifier.weight(1f))
                SmallAction("Save as template", {
                    scope.launch {
                        container.repository.saveTodayAsTemplate(epochDay)
                        toast("${if (isWeekend) "Weekend" else "Weekday"} template saved.")
                    }
                }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallAction("Edit ${if (isWeekend) "weekend" else "weekday"} template", { showTemplateEditor = true }, tone = PillTone.LAVENDER, modifier = Modifier.weight(1f))
                SmallAction("+ Add block", { showAddBlock = true }, tone = PillTone.PEACH, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            if (blocks.isEmpty()) {
                EmptyState(
                    title = "No time blocks yet",
                    body = "Load the editable template or add a custom block to shape this day.",
                    icon = com.executing.app.ui.icons.LucideIcons.CalendarDays,
                    actions = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallAction("Load template", {
                                scope.launch {
                                    val loaded = container.repository.loadTemplateForDay(epochDay)
                                    toast(if (loaded) "Template loaded into this empty day." else "This day already has blocks; nothing was overwritten.")
                                }
                            }, tone = PillTone.SKY, modifier = Modifier.weight(1f))
                            SmallAction("+ Add block", { showAddBlock = true }, tone = PillTone.PEACH, modifier = Modifier.weight(1f))
                        }
                    },
                )
            } else {
                TimeBlockTable(
                    blocks = blocks,
                    date = date,
                    today = today,
                    now = now,
                    compact = compact,
                    onEdit = { blockEditor = it },
                    onToggle = { block -> scope.launch { container.repository.toggleTimeBlock(block) } },
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Top 3 tasks (today)", PillTone.PINK) {
            TaskSlot.TOP3.forEachIndexed { index, slot ->
                val task = tasks.firstOrNull { it.slotType == slot }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}.", fontFamily = NumericFont, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(28.dp))
                    DebouncedTextField(
                        value = task?.title ?: "",
                        onDebouncedChange = { text -> scope.launch { container.repository.setTop3Task(epochDay, slot, text) } },
                        label = "Focus ${index + 1}",
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(
                        checked = task?.isCompleted ?: false,
                        onCheckedChange = { if (task != null) scope.launch { container.repository.toggleTask(task) } },
                        enabled = task != null && task.title.isNotBlank(),
                        modifier = Modifier.size(42.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Other tasks", PillTone.LAVENDER, trailing = {
            SmallAction("Roll over yesterday", {
                scope.launch {
                    val count = container.repository.rolloverTasksFromYesterday(epochDay)
                    toast(if (count == 0) "No unfinished tasks to roll over." else "Rolled over $count unfinished task${if (count == 1) "" else "s"}.")
                }
            }, tone = PillTone.PEACH)
        }) {
            var newTask by rememberSaveable(epochDay) { mutableStateOf("") }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newTask,
                    onValueChange = { newTask = it },
                    label = { Text("+ Add task") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Button(onClick = {
                    if (newTask.isNotBlank()) {
                        scope.launch { container.repository.addOtherTask(epochDay, newTask) }
                        newTask = ""
                    }
                }) { Text("Add") }
            }
            Spacer(Modifier.height(8.dp))
            val otherTasks = tasks.filter { it.slotType == TaskSlot.OTHER }
            if (otherTasks.isEmpty()) {
                EmptyHint("No other tasks. Add one, or roll over unfinished tasks from yesterday.")
            } else {
                otherTasks.forEachIndexed { index, task ->
                    SwipeableTaskRow(
                        task = task,
                        onToggle = { scope.launch { container.repository.toggleTask(task) } },
                        onDelete = { scope.launch { container.repository.deleteTask(task) } },
                        onMoveUp = if (index == 0) null else {
                            { scope.launch { swapTaskOrder(container, otherTasks[index - 1], task) } }
                        },
                        onMoveDown = if (index == otherTasks.lastIndex) null else {
                            { scope.launch { swapTaskOrder(container, task, otherTasks[index + 1]) } }
                        },
                    )
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        PaperCard("Notes / ideas", PillTone.LAVENDER) {
            LinedNotesField(
                value = note?.notesText ?: "",
                onDebouncedChange = { text -> scope.launch { container.repository.setNoteText(epochDay, text) } },
            )
        }
        Spacer(Modifier.height(12.dp))

        QuickCheckInStrip(
            note = note,
            settings = settings,
            onMood = { score -> scope.launch { container.repository.setMood(epochDay, score) } },
            onSleep = { hours -> scope.launch { container.repository.setSleepHours(epochDay, hours) } },
            onWater = { scope.launch { container.repository.incrementWater(epochDay) } },
        )
        Spacer(Modifier.height(12.dp))
        MantraCard(container)
        Spacer(Modifier.height(8.dp))
        }
    }

    if (showTemplateEditor) {
        TemplateEditorDialog(
            isWeekend = isWeekend,
            templates = templates,
            onDismiss = { showTemplateEditor = false },
            onSave = { rows ->
                scope.launch { container.repository.saveTemplateRows(isWeekend, rows) }
                showTemplateEditor = false
                toast("${if (isWeekend) "Weekend" else "Weekday"} template updated.")
            },
        )
    }
    if (showAddBlock || blockEditor != null) {
        TimeBlockEditorDialog(
            initial = blockEditor,
            epochDay = epochDay,
            sortOrder = (blocks.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            onDismiss = {
                showAddBlock = false
                blockEditor = null
            },
            onSave = { block ->
                scope.launch { container.repository.saveTimeBlock(block) }
                showAddBlock = false
                blockEditor = null
            },
            onDelete = { block ->
                scope.launch { container.repository.deleteTimeBlock(block) }
                showAddBlock = false
                blockEditor = null
            },
        )
    }
}

@Composable
private fun TimeBlockTable(
    blocks: List<DailyTimeBlockEntity>,
    date: LocalDate,
    today: LocalDate,
    now: LocalTime,
    compact: Boolean,
    onEdit: (DailyTimeBlockEntity) -> Unit,
    onToggle: (DailyTimeBlockEntity) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val rowHeight = 50.dp
    val timeWidth = if (compact) 84.dp else 100.dp
    val checkWidth = 44.dp
    Box(Modifier.fillMaxWidth().height(rowHeight * (blocks.size + 1))) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val rh = rowHeight.toPx()
            val stroke = 1.dp.toPx()
            for (row in 0..(blocks.size + 1)) {
                val y = row * rh
                drawLine(palette.grid, Offset(0f, y), Offset(size.width, y), stroke)
            }
            drawLine(palette.grid, Offset(timeWidth.toPx(), 0f), Offset(timeWidth.toPx(), size.height), stroke)
            drawLine(palette.grid, Offset(size.width - checkWidth.toPx(), 0f), Offset(size.width - checkWidth.toPx(), size.height), stroke)
            if (date == today) {
                blocks.forEachIndexed { index, block ->
                    if (!TimeLedger.isNowInBlock(now, block.startTime, block.endTime)) return@forEachIndexed
                    val start = TimeLedger.parseMinutes(block.startTime) ?: return@forEachIndexed
                    val end = TimeLedger.parseMinutes(block.endTime) ?: return@forEachIndexed
                    val nowMinute = now.hour * 60 + now.minute
                    val duration = if (end > start) end - start else 24 * 60 - start + end
                    val elapsed = if (nowMinute >= start) nowMinute - start else nowMinute + 24 * 60 - start
                    val fraction = if (duration == 0) 0f else elapsed.toFloat() / duration
                    val y = (index + 1) * rh + rh * fraction.coerceIn(0f, 1f)
                    drawLine(
                        color = palette.now,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawCircle(
                        color = palette.now,
                        radius = 3.dp.toPx(),
                        center = Offset(timeWidth.toPx(), y),
                    )
                }
            }
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(timeWidth), contentAlignment = Alignment.Center) { Text("TIME", fontFamily = NumericFont, style = MaterialTheme.typography.labelSmall) }
                Box(Modifier.weight(1f).padding(start = 8.dp), contentAlignment = Alignment.CenterStart) { Text("ACTIVITY", style = MaterialTheme.typography.labelSmall) }
                Box(Modifier.width(checkWidth), contentAlignment = Alignment.Center) { Text("✓", style = MaterialTheme.typography.labelSmall) }
            }
            blocks.forEach { block ->
                val isNow = date == today && TimeLedger.isNowInBlock(now, block.startTime, block.endTime)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .clickable { onEdit(block) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(4.dp).height(rowHeight).background(if (isNow) palette.now else Color.Transparent))
                    Box(Modifier.width(timeWidth - 4.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BlockTagColor(block.colorTag),
                            contentColor = palette.ink,
                        ) {
                            Text(
                                TimeLedger.formatRange(block.startTime, block.endTime),
                                fontFamily = NumericFont,
                                fontSize = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Row(Modifier.weight(1f).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            block.title,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isNow) {
                            Surface(shape = RoundedCornerShape(50), color = palette.now.copy(alpha = 0.18f), contentColor = palette.now) {
                                Text("NOW", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Box(Modifier.width(checkWidth), contentAlignment = Alignment.Center) {
                        Checkbox(checked = block.isCompleted, onCheckedChange = { onToggle(block) }, modifier = Modifier.size(38.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableTaskRow(
    task: DailyTaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val palette = LocalLedgerPalette.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.missed.copy(alpha = 0.18f), RoundedCornerShape(9.dp))
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Text("Delete", color = palette.missed, style = MaterialTheme.typography.labelMedium) }
        },
        content = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(palette.surface, RoundedCornerShape(9.dp))
                    .border(1.dp, palette.grid, RoundedCornerShape(9.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggle) {
                    Icon(
                        if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (task.isCompleted) "Mark incomplete" else "Complete task",
                        tint = if (task.isCompleted) palette.done else palette.muted,
                    )
                }
                Text(
                    task.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task.isCompleted) palette.muted else palette.ink,
                )
                if (onMoveUp != null) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move task up")
                    }
                }
                if (onMoveDown != null) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move task down")
                    }
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete task") }
            }
        },
    )
}

@Composable
private fun LinedNotesField(
    value: String,
    onDebouncedChange: (String) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    var text by rememberSaveable(value) { mutableStateOf(value) }
    LaunchedEffect(text) {
        if (text == value) return@LaunchedEffect
        delay(500L)
        onDebouncedChange(text)
    }
    Box(Modifier.fillMaxWidth().height(26.dp * 6)) {
        PaperLines(lines = 6, lineHeight = 26.dp, bullets = true)
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxSize().padding(start = 20.dp, top = 2.dp, end = 6.dp),
            textStyle = LocalTextStyle.current.copy(
                color = palette.ink,
                fontFamily = LocalAppFontFamily.current,
                lineHeight = 26.sp,
            ),
            cursorBrush = SolidColor(palette.ink),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text("Write it down…", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                inner()
            },
        )
    }
}

@Composable
private fun QuickCheckInStrip(
    note: DailyNoteEntity?,
    settings: Settings,
    onMood: (Int?) -> Unit,
    onSleep: (Double?) -> Unit,
    onWater: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val moodLabels = MoodLabels.decode(settings.moodLabelsJson)
    val moodLevels = MoodScale.levels(settings.moodScale, moodLabels)
    val currentMood = note?.moodScore?.let { MoodScale.levelForScore(settings.moodScale, it, moodLabels) }
    PaperCard("10-second today strip", PillTone.CYAN, trailing = {
        SmallAction(if (expanded) "Collapse" else "Open", { expanded = !expanded }, tone = PillTone.CYAN)
    }) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Mood ${currentMood?.let { "${it.emoji} ${it.score}" } ?: "–"} · Sleep ${formatHours(note?.sleepHours)} · Water ${note?.waterGlasses ?: 0}/${settings.waterGoal}",
                fontFamily = NumericFont,
                style = MaterialTheme.typography.bodyMedium,
            )
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Text("Mood", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                moodLevels.forEach { level ->
                    FilterChip(
                        selected = note?.moodScore == level.score,
                        onClick = { onMood(level.score) },
                        label = { Text("${level.emoji} ${level.score} ${level.label}") },
                    )
                }
                SmallAction("Clear", { onMood(null) }, tone = PillTone.LAVENDER)
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sleep ${formatHours(note?.sleepHours)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                SmallAction("-0.5h", {
                    onSleep(((note?.sleepHours ?: 0.0) - 0.5).coerceIn(0.0, 14.0))
                }, tone = PillTone.MINT)
                Spacer(Modifier.width(5.dp))
                SmallAction("+0.5h", {
                    onSleep(((note?.sleepHours ?: 0.0) + 0.5).coerceIn(0.0, 14.0))
                }, tone = PillTone.MINT)
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Water ${note?.waterGlasses ?: 0} / ${settings.waterGoal} glasses", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onWater) { Text("+1 glass") }
            }
        }
    }
}

private suspend fun swapTaskOrder(
    container: AppContainer,
    first: DailyTaskEntity,
    second: DailyTaskEntity,
) {
    container.repository.saveTask(first.copy(sortOrder = second.sortOrder))
    container.repository.saveTask(second.copy(sortOrder = first.sortOrder))
}

private fun formatHours(hours: Double?): String {
    if (hours == null) return "–"
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}

@Composable
private fun TimeBlockEditorDialog(
    initial: DailyTimeBlockEntity?,
    epochDay: Long,
    sortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (DailyTimeBlockEntity) -> Unit,
    onDelete: (DailyTimeBlockEntity) -> Unit,
) {
    var start by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.startTime ?: "08:00") }
    var end by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.endTime ?: "09:00") }
    var title by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.title ?: "") }
    var tag by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.colorTag ?: BlockColorTag.ROUTINE.name) }
    var error by remember { mutableStateOf("") }
    val palette = LocalLedgerPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add time block" else "Edit time block") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity title") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(9.dp))
                Text("Color block", style = MaterialTheme.typography.labelMedium)
                BlockColorTag.entries.chunked(3).forEach { chunk ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        chunk.forEach { color ->
                            FilterChip(
                                selected = tag == color.name,
                                onClick = { tag = color.name },
                                label = { Text(color.label.substringBefore(" /"), fontSize = 10.sp) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                if (error.isNotBlank()) Text(error, color = palette.missed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.isBlank() -> error = "Give this block an activity."
                    !TimeLedger.isValidTime(start) || !TimeLedger.isValidTime(end) -> error = "Use 24-hour HH:mm times, for example 23:15."
                    else -> onSave(
                        initial?.copy(startTime = start, endTime = end, title = title.trim(), colorTag = tag)
                            ?: DailyTimeBlockEntity(
                                epochDay = epochDay,
                                startTime = start,
                                endTime = end,
                                title = title.trim(),
                                colorTag = tag,
                                sortOrder = sortOrder,
                            ),
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = { onDelete(initial) }) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun TemplateEditorDialog(
    isWeekend: Boolean,
    templates: List<TimeBlockTemplateEntity>,
    onDismiss: () -> Unit,
    onSave: (List<TimeBlockTemplateEntity>) -> Unit,
) {
    var rows by remember { mutableStateOf(templates) }
    fun update(index: Int, row: TimeBlockTemplateEntity) {
        rows = rows.toMutableList().also { it[index] = row }.toList()
    }
    fun nextTag(current: String): String {
        val tags = BlockColorTag.entries
        val index = tags.indexOfFirst { it.name == current }
        return tags[(index + 1).coerceAtLeast(0) % tags.size].name
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
        title = { Text("${if (isWeekend) "Weekend" else "Weekday"} template") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                SmallAction(
                    "+ Add template block",
                    {
                        rows = rows + TimeBlockTemplateEntity(
                            id = 0,
                            isWeekend = isWeekend,
                            startTime = "08:00",
                            endTime = "09:00",
                            title = "",
                            colorTag = BlockColorTag.ROUTINE.name,
                            sortOrder = rows.size,
                        )
                    },
                    tone = PillTone.MINT,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                rows.forEachIndexed { index, row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, LocalLedgerPalette.current.grid, RoundedCornerShape(9.dp))
                            .padding(7.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = row.startTime, onValueChange = { update(index, row.copy(startTime = it)) }, label = { Text("Start") }, modifier = Modifier.width(76.dp), singleLine = true)
                            Spacer(Modifier.width(5.dp))
                            OutlinedTextField(value = row.endTime, onValueChange = { update(index, row.copy(endTime = it)) }, label = { Text("End") }, modifier = Modifier.width(76.dp), singleLine = true)
                            Spacer(Modifier.width(5.dp))
                            SmallAction("Color: ${BlockColorTag.from(row.colorTag).label.substringBefore(" /")}", {
                                update(index, row.copy(colorTag = nextTag(row.colorTag)))
                            }, tone = PillTone.SKY, modifier = Modifier.weight(1f))
                            IconButton(onClick = { rows = rows.toMutableList().also { it.removeAt(index) }.toList() }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove template row")
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        OutlinedTextField(value = row.title, onValueChange = { update(index, row.copy(title = it)) }, label = { Text("Activity") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text("Times use 24-hour HH:mm. Overnight blocks such as 23:15 → 05:00 are supported.", style = MaterialTheme.typography.bodySmall, color = LocalLedgerPalette.current.muted)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(rows.filter { it.title.isNotBlank() }.mapIndexed { index, row -> row.copy(id = 0, sortOrder = index) })
            }) { Text("Save template") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
