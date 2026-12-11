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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.material3.OutlinedButton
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
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.domain.engine.OverlapDetector
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRolloverTasks: (List<Long>, String) -> Unit,
    onSaveBlock: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (Long) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedIso = selectedDate.toString()

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val dayTasks = remember(allTasks, selectedIso) { allTasks.filter { it.dateIso == selectedIso } }
    val topThree = remember(dayTasks) { dayTasks.filter { it.isTopThree } }
    val generalTasks = remember(dayTasks) { dayTasks.filter { !it.isTopThree } }

    val pastUnfinished = remember(allTasks, todayIso) {
        allTasks.filter { !it.isCompleted && it.dateIso < todayIso }
    }

    val dayBlocks = remember(allBlocks, selectedIso) {
        allBlocks.filter { it.dateIso == selectedIso }.sortedBy { it.startMinutes }
    }
    val overlaps = remember(dayBlocks) { OverlapDetector.detectOverlaps(dayBlocks) }

    var showTaskDialog by remember { mutableStateOf(false) }
    var taskIsTop3Default by remember { mutableStateOf(true) }
    var editingBlock by remember { mutableStateOf<PlannerBlockEntity?>(null) }
    var showCreateBlock by remember { mutableStateOf(false) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showPlannerTemplates by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Planner",
            subtitle = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
            actions = {
                IconButton(onClick = onOpenGoals, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.Flag, contentDescription = "Goals", tint = colors.textPrimary)
                }
                IconButton(onClick = onOpenCalendar, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Full Calendar", tint = colors.textPrimary)
                }
                IconButton(onClick = { showCreateBlock = true }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Time Block", tint = colors.accent)
                }
            }
        )

        // Week Strip + Today shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDays.forEach { d ->
                val iso = d.toString()
                val isSelected = d == selectedDate
                val hasActivity = allBlocks.any { it.dateIso == iso } || allTasks.any { it.dateIso == iso }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.accentSoft else colors.surface)
                        .border(
                            1.dp,
                            if (isSelected) colors.accentBorder else colors.borderSubtle,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedDate = d }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = d.dayOfWeek.name.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.accent else colors.textTertiary
                    )
                    Text(
                        text = d.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = if (d == today) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.accent else colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (hasActivity) colors.accent else colors.surface)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pastUnfinished.isNotEmpty() && selectedDate == today) {
                item(key = "rollover_prompt") {
                    ExecutingCard(elevated = true, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${pastUnfinished.size} unfinished past tasks", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("Review and choose which items to roll over to today.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            TextButton(onClick = { showRolloverDialog = true }) {
                                Text("Review", color = colors.accent)
                            }
                        }
                    }
                }
            }

            // Top 3 Priorities
            item(key = "top3_section") {
                Column {
                    SectionHeader(
                        title = "Top 3 Priorities",
                        actionLabel = if (topThree.size < 3) "+ Add Priority" else null,
                        onAction = {
                            taskIsTop3Default = true
                            showTaskDialog = true
                        }
                    )
                    ExecutingCard {
                        if (topThree.isEmpty()) {
                            Text(
                                text = "Lock in your top three priorities for ${if (selectedDate == today) "today" else selectedIso}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                topThree.forEach { task ->
                                    TaskRowItem(
                                        task = task,
                                        onToggle = { onToggleTask(task) },
                                        onDelete = { onDeleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // General Tasks
            item(key = "general_tasks") {
                Column {
                    SectionHeader(
                        title = "Tasks",
                        actionLabel = "+ Add Task",
                        onAction = {
                            taskIsTop3Default = false
                            showTaskDialog = true
                        }
                    )
                    ExecutingCard {
                        if (generalTasks.isEmpty()) {
                            Text(
                                text = "No general tasks for this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                generalTasks.forEach { task ->
                                    TaskRowItem(
                                        task = task,
                                        onToggle = { onToggleTask(task) },
                                        onDelete = { onDeleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timeline Time Blocks
            item(key = "timeline_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Time Blocks (Drag vertically to shift)",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showPlannerTemplates = true }) {
                        Text("Templates", color = colors.accent)
                    }
                }
            }

            if (overlaps.isNotEmpty()) {
                item(key = "overlap_warning") {
                    ExecutingCard(accentBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning)
                            Text(
                                text = "Overlap detected: ${overlaps.first().firstTitle} & ${overlaps.first().secondTitle} (${overlaps.first().overlapMinutes} min)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warning
                            )
                        }
                    }
                }
            }

            if (dayBlocks.isEmpty()) {
                item(key = "empty_blocks") {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Schedule,
                        title = "No time blocks scheduled",
                        message = "Protect deep work by blocking time on your daily timeline.",
                        actionLabel = "Add Time Block",
                        onAction = { showCreateBlock = true }
                    )
                }
            } else {
                items(dayBlocks, key = { it.id }) { block ->
                    var dragAccumPx by remember(block.id) { mutableFloatStateOf(0f) }
                    ExecutingCard(
                        elevated = true,
                        modifier = Modifier.pointerInput(block.id, block.startMinutes) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    val deltaQuarterHours = (dragAccumPx / 36f).roundToInt()
                                    dragAccumPx = 0f
                                    if (deltaQuarterHours != 0) {
                                        val shift = deltaQuarterHours * 15
                                        val duration = (block.endMinutes - block.startMinutes).coerceAtLeast(15)
                                        val newStart = (block.startMinutes + shift).coerceIn(0, 1440 - duration)
                                        onSaveBlock(
                                            block.copy(
                                                startMinutes = newStart,
                                                endMinutes = newStart + duration
                                            )
                                        )
                                    }
                                },
                                onDragCancel = { dragAccumPx = 0f }
                            ) { _, dragAmount ->
                                dragAccumPx += dragAmount
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.width(68.dp)) {
                                Text(
                                    text = formatMin(block.startMinutes),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = colors.accent
                                )
                                Text(
                                    text = formatMin(block.endMinutes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textTertiary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(block.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = buildString {
                                        append(block.category)
                                        if (block.notes.isNotBlank()) append(" · ${block.notes}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { editingBlock = block }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit block", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onDeleteBlock(block.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete block", tint = colors.danger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        CreateTaskDialog(
            defaultTopThree = taskIsTop3Default,
            dateIso = selectedIso,
            habits = activeHabits,
            goals = goals,
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                onSaveTask(task)
                showTaskDialog = false
            }
        )
    }

    if (showCreateBlock || editingBlock != null) {
        TimeBlockEditorSheet(
            initial = editingBlock,
            dateIso = selectedIso,
            onDismiss = {
                showCreateBlock = false
                editingBlock = null
            },
            onSave = { block ->
                onSaveBlock(block)
                showCreateBlock = false
                editingBlock = null
            }
        )
    }

    if (showRolloverDialog) {
        val checkedIds = remember {
            mutableStateListOf<Long>().apply { addAll(pastUnfinished.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = { showRolloverDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Rollover Unfinished Tasks", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Select which past tasks you want to move to today ($todayIso):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    pastUnfinished.forEach { t ->
                        val checked = t.id in checkedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (checked) checkedIds.remove(t.id) else checkedIds.add(t.id) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { if (checked) checkedIds.remove(t.id) else checkedIds.add(t.id) })
                            Column {
                                Text(t.title, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("From ${t.dateIso}", color = colors.textTertiary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRolloverTasks(checkedIds.toList(), todayIso)
                        showRolloverDialog = false
                    },
                    enabled = checkedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Move Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRolloverDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showPlannerTemplates) {
        ModalBottomSheet(onDismissRequest = { showPlannerTemplates = false }, containerColor = colors.surfaceElevated) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Load Planner Blocks", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                BuiltInTemplates.ALL.filter { it.timeBlocks.isNotEmpty() }.forEach { tpl ->
                    ExecutingCard(
                        onClick = {
                            tpl.timeBlocks.forEach { b ->
                                onSaveBlock(
                                    PlannerBlockEntity(
                                        title = b.title,
                                        category = b.category,
                                        dateIso = selectedIso,
                                        startMinutes = b.startMinutes,
                                        endMinutes = b.endMinutes
                                    )
                                )
                            }
                            showPlannerTemplates = false
                        }
                    ) {
                        Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            tpl.timeBlocks.joinToString(" · ") { "${formatMin(it.startMinutes)} ${it.title}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TaskRowItem(
    task: TaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = if (task.isCompleted) "Completed" else "Pending",
            tint = if (task.isCompleted) colors.success else colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (task.isCompleted) colors.textTertiary else colors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateTaskDialog(
    defaultTopThree: Boolean,
    dateIso: String,
    habits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var title by remember { mutableStateOf("") }
    var isTop3 by remember { mutableStateOf(defaultTopThree) }
    var linkedGoalId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        title = { Text(if (isTop3) "Add Top Priority" else "Add Task", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark as Top 3 Priority", color = colors.textPrimary)
                    Switch(checked = isTop3, onCheckedChange = { isTop3 = it })
                }
                if (goals.isNotEmpty()) {
                    Text("Link Goal (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExecutingPillChip("None", linkedGoalId == null, { linkedGoalId = null })
                        goals.forEach { g ->
                            ExecutingPillChip(g.goal.title, linkedGoalId == g.goal.id, { linkedGoalId = g.goal.id })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(TaskEntity(title = title.trim(), dateIso = dateIso, isTopThree = isTop3, linkedGoalId = linkedGoalId))
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeBlockEditorSheet(
    initial: PlannerBlockEntity?,
    dateIso: String,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Deep Work") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var startMin by remember { mutableIntStateOf(initial?.startMinutes ?: (9 * 60)) }
    var durationMin by remember { mutableIntStateOf(initial?.let { it.endMinutes - it.startMinutes } ?: 60) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "New Time Block" else "Edit Time Block", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { startMin = (startMin - 30).coerceAtLeast(0) }) { Text("-30m") }
                Text("Start: ${formatMin(startMin)}", color = colors.textPrimary, style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { startMin = (startMin + 30).coerceAtMost(23 * 60) }) { Text("+30m") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(30, 45, 60, 90, 120).forEach { dur ->
                    ExecutingPillChip(label = "${dur}m", selected = durationMin == dur, onClick = { durationMin = dur })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Block Reminder (10 min before)", color = colors.textPrimary)
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val end = (startMin + durationMin).coerceAtMost(1440)
                    onSave(
                        (initial ?: PlannerBlockEntity(
                            title = title.trim(),
                            dateIso = dateIso,
                            startMinutes = startMin,
                            endMinutes = end
                        )).copy(
                            title = title.trim(),
                            category = category.trim().ifBlank { "Deep Work" },
                            notes = notes.trim(),
                            startMinutes = startMin,
                            endMinutes = end,
                            reminderEnabled = reminderEnabled
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("Save Time Block")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private fun formatMin(minutes: Int): String {
    val safe = minutes.coerceIn(0, 1439)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
