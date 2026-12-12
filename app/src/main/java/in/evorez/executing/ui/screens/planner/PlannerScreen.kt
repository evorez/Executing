package `in`.evorez.executing.ui.screens.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateTimeBlockItem
import `in`.evorez.executing.domain.engine.OverlapDetector
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlannerScreen(
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    customTemplates: List<CustomTemplateEntity>,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRolloverTasks: (List<Long>, String) -> Unit,
    onSaveBlock: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (Long) -> Unit,
    onApplyTemplateDay: (StarterTemplate, String) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedIso = selectedDate.toString()

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.minusDays(((selectedDate.dayOfWeek.value - 1).toLong()))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val dayTasks = remember(allTasks, selectedIso) { allTasks.filter { it.dateIso == selectedIso } }
    val topThree = dayTasks.filter { it.isTopThree }.take(3)
    val regularTasks = dayTasks.filter { !it.isTopThree }
    val dayBlocks = remember(allBlocks, selectedIso) {
        allBlocks.filter { it.dateIso == selectedIso }.sortedBy { it.startMinutes }
    }
    val overlaps = remember(dayBlocks) { OverlapDetector.detectOverlaps(dayBlocks) }

    val pastIncompleteTasks = remember(allTasks, selectedIso) {
        allTasks.filter { !it.isCompleted && it.dateIso < selectedIso }
    }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<PlannerBlockEntity?>(null) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Plan",
            subtitle = if (selectedDate == today) "Today · $selectedIso" else selectedIso,
            actions = {
                IconButton(onClick = onOpenJournal, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.EditNote, contentDescription = "Journal", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onOpenCalendar, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendar", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onOpenGoals, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Flag, contentDescription = "Goals", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { showTemplatesSheet = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.ViewModule, contentDescription = "Day Templates", tint = colors.accent, modifier = Modifier.size(19.dp))
                }
            }
        )

        // Week Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(weekDays) { day ->
                val isSel = day == selectedDate
                val isToday = day == today
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.md))
                        .background(if (isSel) colors.accent else colors.surface)
                        .border(
                            width = ExecutingBorders.hairline,
                            color = when {
                                isSel -> colors.accent
                                isToday -> colors.accentBorder
                                else -> colors.borderSubtle
                            },
                            shape = RoundedCornerShape(ExecutingRadii.md)
                        )
                        .clickable { selectedDate = day }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) colors.onAccent else colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${day.dayOfMonth}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isSel) colors.onAccent else colors.textPrimary
                    )
                }
            }
        }

        // Quick Pill Row inside Plan (Calendar / Goals / Journal / Templates)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { ExecutingPillChip("Journal", false, onOpenJournal) }
            item { ExecutingPillChip("Templates", false, { showTemplatesSheet = true }) }
            item { ExecutingPillChip("Calendar", false, onOpenCalendar) }
            item { ExecutingPillChip("Goals", false, onOpenGoals) }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pastIncompleteTasks.isNotEmpty()) {
                item(key = "rollover_banner") {
                    ExecutingCard(onClick = { showRolloverDialog = true }, accentBorder = true) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Unfinished Past Tasks (${pastIncompleteTasks.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("Review and move selected items to $selectedIso.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Text("Review →", color = colors.accent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (overlaps.isNotEmpty()) {
                item(key = "overlap_warning") {
                    ExecutingCard(recessed = true) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Schedule Overlap Detected", style = MaterialTheme.typography.titleSmall, color = colors.warning)
                                overlaps.forEach { o ->
                                    Text(
                                        text = "\"${o.firstTitle}\" overlaps \"${o.secondTitle}\" by ${o.overlapMinutes}m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "top3_header") {
                SectionHeader(
                    title = "Top 3 Priorities (${topThree.size}/3)",
                    actionLabel = "+ Add",
                    onAction = {
                        editingTask = null
                        showTaskDialog = true
                    }
                )
            }
            if (topThree.isEmpty()) {
                item(key = "top3_empty") {
                    ExecutingCard(recessed = true, onClick = { editingTask = null; showTaskDialog = true }) {
                        Text(
                            text = "Lock up to 3 high-impact outcomes for $selectedIso.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(topThree, key = { "top_${it.id}" }) { task ->
                    PlannerTaskRow(
                        indexNumber = topThree.indexOf(task) + 1,
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task; showTaskDialog = true },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            item(key = "tasks_header") {
                SectionHeader(
                    title = "Tasks (${regularTasks.size})",
                    actionLabel = "+ Task",
                    onAction = {
                        editingTask = null
                        showTaskDialog = true
                    }
                )
            }
            if (regularTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    ExecutingCard(recessed = true) {
                        Text("No secondary tasks queued.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    }
                }
            } else {
                items(regularTasks, key = { "task_${it.id}" }) { task ->
                    PlannerTaskRow(
                        indexNumber = null,
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task; showTaskDialog = true },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            item(key = "blocks_header") {
                SectionHeader(
                    title = "Time Blocks (${dayBlocks.size})",
                    actionLabel = "+ Block",
                    onAction = {
                        editingBlock = null
                        showBlockDialog = true
                    }
                )
            }
            if (dayBlocks.isEmpty()) {
                item(key = "blocks_empty") {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Add,
                        title = "No time blocks scheduled",
                        message = "Reserve focused blocks or apply a day template.",
                        actionLabel = "Add Time Block",
                        onAction = { editingBlock = null; showBlockDialog = true }
                    )
                }
            } else {
                items(dayBlocks, key = { "blk_${it.id}" }) { block ->
                    var dragAcc by remember(block.id) { mutableFloatStateOf(0f) }
                    ExecutingCard(onClick = { editingBlock = block; showBlockDialog = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.accent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Outlined.DragIndicator,
                                contentDescription = "Drag up or down to shift by 15 min",
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .pointerInput(block) {
                                        detectVerticalDragGestures(
                                            onDragEnd = { dragAcc = 0f }
                                        ) { _, dragAmount ->
                                            dragAcc += dragAmount
                                            if (kotlin.math.abs(dragAcc) > 28f) {
                                                val step = if (dragAcc > 0) 15 else -15
                                                dragAcc = 0f
                                                val duration = block.endMinutes - block.startMinutes
                                                val nextStart = (block.startMinutes + step).coerceIn(0, 1440 - duration)
                                                onSaveBlock(block.copy(startMinutes = nextStart, endMinutes = nextStart + duration))
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(block.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "${formatMin(block.startMinutes)} – ${formatMin(block.endMinutes)} · ${block.category}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteBlock(block.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete block", tint = colors.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initial = editingTask,
            dateIso = selectedIso,
            canAddTopThree = topThree.size < 3 || editingTask?.isTopThree == true,
            goals = goals,
            onDismiss = { showTaskDialog = false },
            onSave = { onSaveTask(it); showTaskDialog = false }
        )
    }

    if (showBlockDialog) {
        BlockEditorDialog(
            initial = editingBlock,
            dateIso = selectedIso,
            habits = activeHabits,
            onDismiss = { showBlockDialog = false },
            onSave = { onSaveBlock(it); showBlockDialog = false }
        )
    }

    if (showRolloverDialog) {
        val selectedIds = remember(pastIncompleteTasks) {
            mutableStateListOf<Long>().apply { addAll(pastIncompleteTasks.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = { showRolloverDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Move Unfinished Tasks", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Select tasks to roll over to $selectedIso:", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    pastIncompleteTasks.take(10).forEach { t ->
                        val checked = t.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id) })
                            Column {
                                Text(t.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("From ${t.dateIso}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRolloverTasks(selectedIds.toList(), selectedIso)
                        showRolloverDialog = false
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Move to Today") }
            },
            dismissButton = {
                TextButton(onClick = { showRolloverDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showTemplatesSheet) {
        PlannerTemplatesSheet(
            selectedIso = selectedIso,
            dayBlocks = dayBlocks,
            customTemplates = customTemplates,
            onDismiss = { showTemplatesSheet = false },
            onApply = { tpl ->
                onApplyTemplateDay(tpl, selectedIso)
                showTemplatesSheet = false
            },
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate
        )
    }
}

@Composable
private fun PlannerTaskRow(
    indexNumber: Int?,
    task: TaskEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(onClick = onEdit, elevated = task.isTopThree) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (indexNumber != null) {
                Text(
                    text = "0$indexNumber",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.accent
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) colors.accent else colors.surfaceElevated)
                    .border(
                        width = ExecutingBorders.standard,
                        color = if (task.isCompleted) colors.accent else colors.border,
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(Icons.Outlined.Check, contentDescription = "Done", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                    ),
                    color = if (task.isCompleted) colors.textTertiary else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initial: TaskEntity?,
    dateIso: String,
    canAddTopThree: Boolean,
    goals: List<GoalWithMilestones>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var isTopThree by remember(initial) { mutableStateOf(initial?.isTopThree ?: false) }
    var goalId by remember(initial) { mutableStateOf(initial?.linkedGoalId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(if (initial == null) "New Task" else "Edit Task", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (optional)") },
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Top 3 Priority", color = colors.textPrimary)
                    Switch(checked = isTopThree, enabled = canAddTopThree || isTopThree, onCheckedChange = { isTopThree = it })
                }
                if (goals.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExecutingPillChip("No Goal", goalId == null, { goalId = null })
                        goals.forEach { g ->
                            ExecutingPillChip(g.goal.title, goalId == g.goal.id, { goalId = g.goal.id })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            (initial ?: TaskEntity(title = title.trim(), dateIso = dateIso)).copy(
                                title = title.trim(),
                                notes = note.trim(),
                                isTopThree = isTopThree,
                                linkedGoalId = goalId
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockEditorDialog(
    initial: PlannerBlockEntity?,
    dateIso: String,
    habits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Deep Work") }
    var startHour by remember(initial) { mutableIntStateOf((initial?.startMinutes ?: 9 * 60) / 60) }
    var startMin by remember(initial) { mutableIntStateOf((initial?.startMinutes ?: 0) % 60) }
    var durationMin by remember(initial) { mutableIntStateOf((initial?.let { it.endMinutes - it.startMinutes } ?: 60)) }
    var linkedHabitId by remember(initial) { mutableStateOf(initial?.linkedHabitId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(if (initial == null) "New Time Block" else "Edit Time Block", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Block title") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors()
                )
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Deep Work", "Study", "Admin", "Health", "Planning").forEach { c ->
                        ExecutingPillChip(c, category == c, { category = c })
                    }
                }
                Text("Start: ${formatMin(startHour * 60 + startMin)} · Duration: ${durationMin}m", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExecutingPillChip("-30m", false, {
                        val next = (startHour * 60 + startMin - 30).coerceAtLeast(0)
                        startHour = next / 60; startMin = next % 60
                    })
                    ExecutingPillChip("+30m", false, {
                        val next = (startHour * 60 + startMin + 30).coerceAtMost(23 * 60)
                        startHour = next / 60; startMin = next % 60
                    })
                    ExecutingPillChip("Dur 30m", durationMin == 30, { durationMin = 30 })
                    ExecutingPillChip("Dur 60m", durationMin == 60, { durationMin = 60 })
                    ExecutingPillChip("Dur 90m", durationMin == 90, { durationMin = 90 })
                }
                if (habits.isNotEmpty()) {
                    Text("Link Task", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExecutingPillChip("None", linkedHabitId == null, { linkedHabitId = null })
                        habits.take(4).forEach { h ->
                            ExecutingPillChip(h.name, linkedHabitId == h.id, { linkedHabitId = h.id })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val st = startHour * 60 + startMin
                        val en = (st + durationMin).coerceAtMost(24 * 60)
                        onSave(
                            (initial ?: PlannerBlockEntity(
                                title = title.trim(),
                                dateIso = dateIso,
                                startMinutes = st,
                                endMinutes = en
                            )).copy(
                                title = title.trim(),
                                category = category,
                                startMinutes = st,
                                endMinutes = en,
                                linkedHabitId = linkedHabitId
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlannerTemplatesSheet(
    selectedIso: String,
    dayBlocks: List<PlannerBlockEntity>,
    customTemplates: List<CustomTemplateEntity>,
    onDismiss: () -> Unit,
    onApply: (StarterTemplate) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit
) {
    val colors = ExecutingTheme.colors
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching { entity to Json.decodeFromString<StarterTemplate>(entity.payloadJson) }.getOrNull()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Day Templates", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text("Apply or manage blueprints for $selectedIso", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Button(
                    onClick = { showCreateCustom = true },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("+ Add Template", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (parsedCustom.isNotEmpty()) {
                Text("YOUR TEMPLATES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                parsedCustom.forEach { (entity, tpl) ->
                    ExecutingCard(onClick = { onApply(tpl) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "${tpl.timeBlocks.size} blocks · ${tpl.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteCustomTemplate(entity.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template", tint = colors.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Text("BUILT-IN TEMPLATES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            BuiltInTemplates.ALL.forEach { tpl ->
                ExecutingCard(onClick = { onApply(tpl) }) {
                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(
                        text = if (tpl.timeBlocks.isNotEmpty()) "${tpl.timeBlocks.size} time blocks · ${tpl.description}" else tpl.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreateCustom) {
        var tplName by remember { mutableStateOf("") }
        var tplDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCustom = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Add Planner Template", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (dayBlocks.isNotEmpty()) {
                            "Saves today's ${dayBlocks.size} time block(s) as a reusable template."
                        } else {
                            "Creates a custom focus template with a 90-minute Deep Work block."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        label = { Text("Template Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors()
                    )
                    OutlinedTextField(
                        value = tplDesc,
                        onValueChange = { tplDesc = it },
                        label = { Text("Description (optional)") },
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tplName.isNotBlank()) {
                            val blocks = if (dayBlocks.isNotEmpty()) {
                                dayBlocks.map { TemplateTimeBlockItem(it.title, it.category, it.startMinutes, it.endMinutes) }
                            } else {
                                listOf(TemplateTimeBlockItem("${tplName.trim()} Block", "Deep Work", 9 * 60, 10 * 60 + 30))
                            }
                            val tpl = StarterTemplate(
                                id = "planner_${System.currentTimeMillis()}",
                                name = tplName.trim(),
                                category = "Custom",
                                description = tplDesc.trim().ifBlank { "Custom day blueprint" },
                                habits = emptyList(),
                                timeBlocks = blocks
                            )
                            onSaveCustomTemplate(
                                CustomTemplateEntity(
                                    name = tpl.name,
                                    description = tpl.description,
                                    category = "Custom",
                                    payloadJson = Json.encodeToString(tpl)
                                )
                            )
                            showCreateCustom = false
                        }
                    },
                    enabled = tplName.isNotBlank(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save Template") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

private fun formatMin(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
