package com.evorez.executing.ui.screens.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.db.CustomTemplateEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.templates.BuiltInTemplates
import com.evorez.executing.data.templates.StarterTemplate
import com.evorez.executing.data.templates.TemplateTimeBlockItem
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.OverlapDetector
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingPillChip
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.SectionHeader
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.formatFriendlyDate
import com.evorez.executing.ui.components.formatFriendlyDateIso
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlannerScreen(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInTemplateIds: Set<String> = emptySet(),
    onSaveTask: (HabitEntity) -> Unit,
    onToggleTask: (HabitEntity, String) -> Unit,
    onToggleTopThree: (HabitEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRolloverTasks: (List<Long>, String) -> Unit,
    onApplyTemplateDay: (StarterTemplate, String) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit = {},
    onRestoreDefaultTemplates: () -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedIso = selectedDate.toString()
    val friendlySelected = remember(selectedDate, today) { formatFriendlyDateWithDay(selectedDate, today) }

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.minusDays(((selectedDate.dayOfWeek.value - 1).toLong()))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logsForSelectedDate = remember(allLogs, selectedIso) {
        allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
    }
    val completedOnceIds = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.habitId }.toSet()
    }

    val dayTasks = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }
    val topThree = remember(dayTasks) {
        dayTasks.filter { it.isTopThree }
    }
    val untimedOnceTasks = remember(dayTasks) {
        dayTasks.filter { it.scheduleType == ScheduleType.ONCE && it.startTimeMinutes == null }
    }
    val timedTasks = remember(dayTasks) {
        dayTasks.filter { it.startTimeMinutes != null }.sortedBy { it.startTimeMinutes!! }
    }
    val overlaps = remember(timedTasks) {
        OverlapDetector.detectTimedTaskOverlaps(timedTasks)
    }
    val pastIncompleteOnceTasks = remember(activeHabits, completedOnceIds, selectedIso) {
        activeHabits.filter {
            it.scheduleType == ScheduleType.ONCE &&
                it.startDateIso < selectedIso &&
                it.id !in completedOnceIds
        }
    }

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HabitEntity?>(null) }
    var sheetDefaultSchedule by remember { mutableStateOf(ScheduleType.ONCE) }
    var sheetDefaultStartMin by remember { mutableStateOf<Int?>(null) }
    var sheetDefaultTopThree by remember { mutableStateOf(false) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    fun openNewTaskSheet(
        schedule: ScheduleType = ScheduleType.ONCE,
        startMinutes: Int? = null,
        topThree: Boolean = false
    ) {
        editingTask = null
        sheetDefaultSchedule = schedule
        sheetDefaultStartMin = startMinutes
        sheetDefaultTopThree = topThree
        showTaskSheet = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Plan",
            subtitle = friendlySelected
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

        // Single Navigation Pill Row inside Plan
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { ExecutingPillChip("Templates", false, { showTemplatesSheet = true }) }
            item { ExecutingPillChip("Calendar", false, onOpenCalendar) }
            item { ExecutingPillChip("Goals", false, onOpenGoals) }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pastIncompleteOnceTasks.isNotEmpty()) {
                item(key = "rollover_banner") {
                    ExecutingCard(onClick = { showRolloverDialog = true }, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Unfinished Past Tasks (${pastIncompleteOnceTasks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    "Review and move selected items to ${formatFriendlyDate(selectedDate, today)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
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

            // Top 3 Priorities (starred tasks)
            item(key = "top3_header") {
                SectionHeader(
                    title = "Top 3 Priorities (${topThree.size})",
                    actionLabel = "+ Add",
                    onAction = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = null, topThree = true) }
                )
            }
            if (topThree.isEmpty()) {
                item(key = "top3_empty") {
                    ExecutingCard(
                        recessed = true,
                        onClick = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = null, topThree = true) }
                    ) {
                        Text(
                            text = "Star any task to lock your top priorities for ${formatFriendlyDate(selectedDate, today)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(topThree, key = { "top_${it.id}" }) { task ->
                    val isDone = logsForSelectedDate[task.id]?.state == HabitDayState.COMPLETED
                    UnifiedPlanTaskRow(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        indexNumber = topThree.indexOf(task) + 1,
                        task = task,
                        isCompleted = isDone,
                        onToggle = { onToggleTask(task, selectedIso) },
                        onToggleTopThree = { onToggleTopThree(task) },
                        onEdit = { editingTask = task; showTaskSheet = true },
                        onDelete = if (task.scheduleType == ScheduleType.ONCE) ({ onDeleteTask(task.id) }) else null
                    )
                }
            }

            // Untimed Once Tasks To-Do List
            item(key = "todo_header") {
                SectionHeader(
                    title = "To-Do (${untimedOnceTasks.size})",
                    actionLabel = "+ Task",
                    onAction = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = null, topThree = false) }
                )
            }
            if (untimedOnceTasks.isEmpty()) {
                item(key = "todo_empty") {
                    ExecutingCard(recessed = true) {
                        Text("No untimed one-time tasks for this day.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    }
                }
            } else {
                items(untimedOnceTasks, key = { "todo_${it.id}" }) { task ->
                    val isDone = logsForSelectedDate[task.id]?.state == HabitDayState.COMPLETED
                    UnifiedPlanTaskRow(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        indexNumber = null,
                        task = task,
                        isCompleted = isDone,
                        onToggle = { onToggleTask(task, selectedIso) },
                        onToggleTopThree = { onToggleTopThree(task) },
                        onEdit = { editingTask = task; showTaskSheet = true },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            // Timeline (Timed Tasks)
            item(key = "timeline_header") {
                SectionHeader(
                    title = "Timeline (${timedTasks.size})",
                    actionLabel = "+ Timed",
                    onAction = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = 9 * 60, topThree = false) }
                )
            }
            if (timedTasks.isEmpty()) {
                item(key = "timeline_empty") {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Add,
                        title = "No timed tasks scheduled",
                        message = "Add a time to any task or apply a day template.",
                        actionLabel = "New Timed Task",
                        onAction = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = 9 * 60, topThree = false) }
                    )
                }
            } else {
                items(timedTasks, key = { "time_${it.id}" }) { task ->
                    val startMin = task.startTimeMinutes ?: 0
                    val endMin = (startMin + task.durationMinutes).coerceAtMost(1440)
                    val isDone = logsForSelectedDate[task.id]?.state == HabitDayState.COMPLETED
                    var dragAcc by remember(task.id) { mutableFloatStateOf(0f) }

                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        onClick = { editingTask = task; showTaskSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isDone) colors.success else colors.accent)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.DragIndicator,
                                contentDescription = "Drag up or down to shift by 15 min",
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .pointerInput(task) {
                                        detectVerticalDragGestures(
                                            onDragEnd = { dragAcc = 0f }
                                        ) { _, dragAmount ->
                                            dragAcc += dragAmount
                                            if (kotlin.math.abs(dragAcc) > 28f) {
                                                val step = if (dragAcc > 0) 15 else -15
                                                dragAcc = 0f
                                                val dur = task.durationMinutes.coerceIn(15, 720)
                                                val nextStart = (startMin + step).coerceIn(0, 1440 - dur)
                                                onSaveTask(task.copy(startTimeMinutes = nextStart))
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) colors.success else colors.surface)
                                    .border(ExecutingBorders.standard, if (isDone) colors.success else colors.border, CircleShape)
                                    .clickable { onToggleTask(task, selectedIso) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        textDecoration = if (isDone) TextDecoration.LineThrough else null
                                    ),
                                    color = if (isDone) colors.textTertiary else colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${formatMin(startMin)} – ${formatMin(endMin)} · ${task.durationMinutes}m",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                    if (task.reminderMode == ReminderMode.ALARM) {
                                        Icon(Icons.Outlined.Alarm, contentDescription = "Alarm", tint = colors.accent, modifier = Modifier.size(13.dp))
                                    } else if (task.reminderMode == ReminderMode.NOTIFICATION) {
                                        Icon(Icons.Outlined.Notifications, contentDescription = "Notification", tint = colors.textSecondary, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { onToggleTopThree(task) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (task.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "Toggle Top 3",
                                    tint = if (task.isTopThree) colors.accent else colors.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Journal Card lower on Plan screen
            item(key = "journal_card") {
                ExecutingCard(onClick = onOpenJournal, elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text("Journal", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "Private local notebook & daily debrief",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Text("Open →", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                    }
                }
            }
        }
    }

    if (showTaskSheet) {
        TaskEditorSheet(
            initial = editingTask,
            goals = goals,
            defaultDateIso = selectedIso,
            defaultScheduleType = sheetDefaultSchedule,
            defaultStartMinutes = sheetDefaultStartMin,
            defaultTopThree = sheetDefaultTopThree,
            onDismiss = {
                showTaskSheet = false
                editingTask = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveTask(saved)
                showTaskSheet = false
                editingTask = null
            }
        )
    }

    if (showRolloverDialog) {
        val selectedIds = remember(pastIncompleteOnceTasks) {
            mutableStateListOf<Long>().apply { addAll(pastIncompleteOnceTasks.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = { showRolloverDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Move Unfinished Tasks", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Select tasks to roll over to ${formatFriendlyDate(selectedDate, today)}:", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    pastIncompleteOnceTasks.take(10).forEach { t ->
                        val checked = t.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id) }
                            )
                            Column {
                                Text(t.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("From ${formatFriendlyDateIso(t.startDateIso, today)}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
            timedTasks = timedTasks,
            customTemplates = customTemplates,
            deletedBuiltInIds = deletedBuiltInTemplateIds,
            onDismiss = { showTemplatesSheet = false },
            onApply = { tpl ->
                onApplyTemplateDay(tpl, selectedIso)
                showTemplatesSheet = false
            },
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            onDeleteBuiltInTemplate = onDeleteBuiltInTemplate,
            onRestoreDefaultTemplates = onRestoreDefaultTemplates
        )
    }
}

@Composable
private fun UnifiedPlanTaskRow(
    modifier: Modifier = Modifier,
    indexNumber: Int?,
    task: HabitEntity,
    isCompleted: Boolean,
    onToggle: () -> Unit,
    onToggleTopThree: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(modifier = modifier, onClick = onEdit, elevated = task.isTopThree) {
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
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isCompleted) colors.success else colors.surface)
                    .border(ExecutingBorders.standard, if (isCompleted) colors.success else colors.border, CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else null
                    ),
                    color = if (isCompleted) colors.textTertiary else colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val timeMeta = task.startTimeMinutes?.let { s ->
                    "${formatMin(s)} · ${task.durationMinutes}m"
                }
                val meta = listOfNotNull(
                    timeMeta,
                    task.description.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onToggleTopThree, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (task.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Toggle Top 3",
                    tint = if (task.isTopThree) colors.accent else colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colors.danger, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlannerTemplatesSheet(
    selectedIso: String,
    timedTasks: List<HabitEntity>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInIds: Set<String>,
    onDismiss: () -> Unit,
    onApply: (StarterTemplate) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit,
    onRestoreDefaultTemplates: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching { entity to Json.decodeFromString<StarterTemplate>(entity.payloadJson) }.getOrNull()
        }
    }
    val visibleBuiltIns = remember(deletedBuiltInIds) {
        BuiltInTemplates.ALL.filterNot { it.id in deletedBuiltInIds }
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
                    Text("Apply or manage blueprints for ${formatFriendlyDateIso(selectedIso)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                                    text = "${tpl.timeBlocks.size} timed items · ${tpl.description}",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BUILT-IN TEMPLATES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                if (deletedBuiltInIds.isNotEmpty()) {
                    TextButton(onClick = onRestoreDefaultTemplates) {
                        Text("Restore defaults", color = colors.accent)
                    }
                }
            }
            if (visibleBuiltIns.isEmpty()) {
                ExecutingCard(recessed = true) {
                    Text(
                        text = "All built-in templates hidden. Tap Restore defaults above to bring them back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            } else {
                visibleBuiltIns.forEach { tpl ->
                    ExecutingCard(onClick = { onApply(tpl) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = if (tpl.timeBlocks.isNotEmpty()) "${tpl.timeBlocks.size} timed tasks · ${tpl.description}" else tpl.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteBuiltInTemplate(tpl.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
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
                        text = if (timedTasks.isNotEmpty()) {
                            "Saves today's ${timedTasks.size} timed task(s) as a reusable template."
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
                            val blocks = if (timedTasks.isNotEmpty()) {
                                timedTasks.mapNotNull { t ->
                                    val s = t.startTimeMinutes ?: return@mapNotNull null
                                    TemplateTimeBlockItem(t.name, t.category, s, (s + t.durationMinutes).coerceAtMost(1440))
                                }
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
