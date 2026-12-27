package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateTimeBlockItem
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateIso
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksScreenModals(
    props: TasksScreenProps,
    colors: `in`.evorez.executing.ui.theme.ExecutingColors,
    haptics: `in`.evorez.executing.platform.haptics.ExecutingHapticsController,
    today: LocalDate,
    selectedDate: LocalDate,
    selectedIso: String,
    logsByHabit: Map<Long, List<HabitLogEntity>>,
    dayTasks: List<HabitEntity>,
    timedTasks: List<HabitEntity>,
    pastIncompleteOnceTasks: List<HabitEntity>,
    tasksWidgetLayout: List<`in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance>,
    tasksBoardData: UniversalWidgetBoardData,
    showTaskSheet: Boolean,
    editingTask: HabitEntity?,
    sheetDefaultSchedule: ScheduleType,
    sheetDefaultStartMin: Int?,
    numericDialogHabit: HabitEntity?,
    numericDialogDateIso: String,
    deleteConfirmHabit: HabitEntity?,
    showRolloverDialog: Boolean,
    showTemplatesSheet: Boolean,
    showFutureDateSheet: Boolean,
    showTasksWidgetGallery: Boolean,
    tasksReplacingWidgetId: String?,
    onDismissTaskSheet: () -> Unit,
    onDismissNumericDialog: () -> Unit,
    onDismissDeleteConfirm: () -> Unit,
    onDismissRolloverDialog: () -> Unit,
    onDismissTemplatesSheet: () -> Unit,
    onDismissFutureDateSheet: () -> Unit,
    onOpenNewTaskOnce: () -> Unit,
    onShowTemplatesSheet: () -> Unit,
    onDismissWidgetGallery: () -> Unit,
    onClearReplacingWidgetId: () -> Unit
) {
    if (showTaskSheet) {
        TaskEditorSheet(
            initial = editingTask,
            goals = props.goals,
            defaultDateIso = selectedIso,
            defaultScheduleType = sheetDefaultSchedule,
            defaultStartMinutes = sheetDefaultStartMin,
            defaultTopThree = editingTask?.isTopThree ?: false,
            trackers = props.trackers,
            habitLogs = props.allLogs,
            trackerLogs = props.trackerLogs,
            waterCupSizeMl = props.settings.waterCupSizeMl,
            onDismiss = onDismissTaskSheet,
            onEnsureRemindersEnabled = props.onEnsureRemindersEnabled,
            onSave = { saved ->
                props.onSaveTask(saved)
                onDismissTaskSheet()
            }
        )
    }

    numericDialogHabit?.let { habit ->
        val p4 = LocalPhase4Actions.current
        if (p4 != null) {
            LaunchedEffect(habit.id, numericDialogDateIso) {
                p4.openQuickLogForHabit(habit, numericDialogDateIso)
                onDismissNumericDialog()
            }
        } else {
            val habitLogs = logsByHabit[habit.id].orEmpty()
            QuickLogBottomSheet(
                target = QuickLogTarget.HabitTarget(
                    habit = habit,
                    logs = habitLogs,
                    linkedTracker = null
                ),
                initialDateIso = numericDialogDateIso,
                waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
                onDismiss = onDismissNumericDialog,
                onSaveHabitValue = { h, dIso, v, _ ->
                    haptics.saveSuccess()
                    props.onLogHabitValue(h, dIso, v)
                },
                onSaveTrackerValue = { _, _, _, _ -> }
            )
        }
    }

    deleteConfirmHabit?.let { habit ->
        ExecutingConfirmDialog(
            title = "Delete \"${habit.name}\"?",
            message = "This permanently removes the task and all historical logs. Consider archiving instead to preserve history.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                props.onDeleteTask(habit.id)
                onDismissDeleteConfirm()
            },
            onDismiss = onDismissDeleteConfirm
        )
    }

    if (showRolloverDialog) {
        val selectedIds = remember(pastIncompleteOnceTasks) {
            mutableStateListOf<Long>().apply { addAll(pastIncompleteOnceTasks.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = onDismissRolloverDialog,
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text(stringResource(R.string.ui_move_unfinished_tasks), color = colors.textPrimary) },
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
                        props.onRolloverTasks(selectedIds.toList(), selectedIso)
                        onDismissRolloverDialog()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text(stringResource(R.string.ui_move)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissRolloverDialog) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }

    if (showTemplatesSheet) {
        TasksTemplatesSheet(
            selectedIso = selectedIso,
            timedTasks = timedTasks,
            customTemplates = props.customTemplates,
            deletedBuiltInIds = props.deletedBuiltInTemplateIds,
            onDismiss = onDismissTemplatesSheet,
            onApply = { tpl ->
                props.onApplyTemplateDay(tpl, selectedIso)
                onDismissTemplatesSheet()
            },
            onSaveCustomTemplate = props.onSaveCustomTemplate,
            onDeleteCustomTemplate = props.onDeleteCustomTemplate,
            onDeleteBuiltInTemplate = props.onDeleteBuiltInTemplate,
            onRestoreDefaultTemplates = props.onRestoreDefaultTemplates
        )
    }

    if (showFutureDateSheet) {
        FutureDateActionsSheet(
            date = selectedDate,
            today = today,
            scheduledCount = dayTasks.size,
            onDismiss = onDismissFutureDateSheet,
            onAddTask = {
                onDismissFutureDateSheet()
                onOpenNewTaskOnce()
            },
            onApplyTemplate = {
                onDismissFutureDateSheet()
                onShowTemplatesSheet()
            },
            onOpenJournal = {
                onDismissFutureDateSheet()
                props.onOpenJournal()
            }
        )
    }

    if (showTasksWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(props.settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.CLASSIC,
            currentLayout = tasksWidgetLayout,
            data = tasksBoardData,
            initialPlacement = UniversalWidgetPlacement.HABITS_TOP,
            replacingWidgetId = tasksReplacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(tasksWidgetLayout, kind, useOriginStyle, slot)
                props.onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                onDismissWidgetGallery()
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(tasksWidgetLayout, targetId, newKind, useOriginStyle)
                props.onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                onClearReplacingWidgetId()
                onDismissWidgetGallery()
            },
            onDismiss = onDismissWidgetGallery
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FutureDateActionsSheet(
    date: LocalDate,
    today: LocalDate,
    scheduledCount: Int,
    onDismiss: () -> Unit,
    onAddTask: () -> Unit,
    onApplyTemplate: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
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
            Text(
                text = formatFriendlyDateWithDay(date, today),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = if (scheduledCount == 0) "Nothing planned for this upcoming date yet."
                else "$scheduledCount task${if (scheduledCount == 1) "" else "s"} scheduled for this date.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            ExecutingCard(onClick = onAddTask, accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_add_task_2), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(stringResource(R.string.ui_includes_time_reminder_alarm_options), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            ExecutingCard(onClick = onApplyTemplate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_apply_day_template), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Load a blueprint onto ${formatFriendlyDate(date, today)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            ExecutingCard(onClick = onOpenJournal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_open_journal), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(stringResource(R.string.ui_write_notes_or_plan_ahead), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.ui_view_scheduled_tasks), color = colors.textSecondary)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun StatusSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.textSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksTemplatesSheet(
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
    val phase4Actions = LocalPhase4Actions.current
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        val parserJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        customTemplates.mapNotNull { entity ->
            runCatching { entity to parserJson.decodeFromString<StarterTemplate>(entity.payloadJson) }.getOrNull()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_day_templates), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text("Apply or manage blueprints for ${formatFriendlyDateIso(selectedIso)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (phase4Actions != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                phase4Actions.openSmartPaste(selectedIso)
                            },
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surface, contentColor = colors.accent),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = stringResource(R.string.a11y_smart_paste), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.a11y_smart_paste), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { showCreateCustom = true },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.ui_add_3), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (parsedCustom.isNotEmpty()) {
                Text(stringResource(R.string.ui_your_templates), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                    text = "${tpl.timeBlocks.size} timed tasks · ${tpl.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteCustomTemplate(entity.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_template), tint = colors.danger, modifier = Modifier.size(18.dp))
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
                Text(stringResource(R.string.ui_built_in_templates), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                if (deletedBuiltInIds.isNotEmpty()) {
                    TextButton(onClick = onRestoreDefaultTemplates) {
                        Text(stringResource(R.string.ui_restore_defaults), color = colors.accent)
                    }
                }
            }
            if (visibleBuiltIns.isEmpty()) {
                ExecutingCard(recessed = true) {
                    Text(stringResource(R.string.ui_all_built_in_templates_hidden_tap_restore_defaults_above),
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
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_template), tint = colors.textTertiary, modifier = Modifier.size(18.dp))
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
            title = { Text(stringResource(R.string.ui_add_day_template), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (timedTasks.isNotEmpty()) {
                            "Saves today's ${timedTasks.size} timed task(s) as a reusable template."
                        } else {
                            "Creates a custom focus template with a 90-minute Deep Work task."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        label = { Text(stringResource(R.string.ui_template_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors()
                    )
                    OutlinedTextField(
                        value = tplDesc,
                        onValueChange = { tplDesc = it },
                        label = { Text(stringResource(R.string.ui_description_optional)) },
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
                                listOf(TemplateTimeBlockItem("${tplName.trim()} Session", "Deep Work", 9 * 60, 10 * 60 + 30))
                            }
                            val tpl = StarterTemplate(
                                id = "tasks_${System.currentTimeMillis()}",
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
                ) { Text(stringResource(R.string.ui_save_template)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }
}

@Composable
internal fun TasksCollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceRecessed)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptics.buttonPress()
                    onToggle()
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TasksScreenHabitRow(
    habit: HabitEntity,
    selLog: HabitLogEntity?,
    state: HabitDayState,
    stats: HabitStatsSummary?,
    showArchived: Boolean,
    showManageActions: Boolean,
    canCompleteDate: Boolean,
    selectedDate: LocalDate,
    selectedIso: String,
    today: LocalDate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onToggleTopThree: () -> Unit,
    onSkip: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenNumeric: () -> Unit,
    onToggleDone: (Boolean) -> Unit,
    onSwipeDone: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = `in`.evorez.executing.ui.theme.LocalAppSettings.current.liteMode
    val phase4Actions = LocalPhase4Actions.current
    var menuOpen by remember { mutableStateOf(false) }
    val done = state == HabitDayState.COMPLETED
    val partial = state == HabitDayState.PARTIALLY_COMPLETED
    val skipped = state == HabitDayState.INTENTIONALLY_SKIPPED

    if (!showArchived && canCompleteDate) {
        ExecutingSwipeActionRow(
            enabled = true,
            isCompleted = done,
            isSkipped = skipped,
            shape = RoundedCornerShape(14.dp),
            liteMode = liteMode,
            reduceMotion = reduceMotion,
            onSwipeComplete = {
                if (phase4Actions != null) {
                    phase4Actions.swipeCompleteHabit(habit, selectedIso)
                } else {
                    onSwipeDone()
                }
            },
            onSwipeSkip = {
                if (phase4Actions != null) {
                    phase4Actions.swipeSkipHabit(habit, selectedIso)
                } else {
                    onSkip()
                }
            },
            onSwipeUnskip = {
                phase4Actions?.unskipHabit?.invoke(habit, selectedIso)
            }
        ) {
            TasksScreenHabitRowInner(
                habit = habit,
                selLog = selLog,
                done = done,
                partial = partial,
                skipped = skipped,
                stats = stats,
                showArchived = showArchived,
                showManageActions = showManageActions,
                canCompleteDate = canCompleteDate,
                selectedDate = selectedDate,
                today = today,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onOpenDetail = onOpenDetail,
                onEdit = onEdit,
                onToggleTopThree = onToggleTopThree,
                onSkip = onSkip,
                onDuplicate = onDuplicate,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onArchive = onArchive,
                onDelete = onDelete,
                onOpenNumeric = onOpenNumeric,
                onToggleDone = onToggleDone
            )
        }
    } else {
        TasksScreenHabitRowInner(
            habit = habit,
            selLog = selLog,
            done = done,
            partial = partial,
            skipped = skipped,
            stats = stats,
            showArchived = showArchived,
            showManageActions = showManageActions,
            canCompleteDate = canCompleteDate,
            selectedDate = selectedDate,
            today = today,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            menuOpen = menuOpen,
            onMenuOpenChange = { menuOpen = it },
            onOpenDetail = onOpenDetail,
            onEdit = onEdit,
            onToggleTopThree = onToggleTopThree,
            onSkip = onSkip,
            onDuplicate = onDuplicate,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onArchive = onArchive,
            onDelete = onDelete,
            onOpenNumeric = onOpenNumeric,
            onToggleDone = onToggleDone
        )
    }
}
