package `in`.evorez.executing.ui.screens.templates

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateHabitItem
import `in`.evorez.executing.domain.engine.GuidedProgramDefinition
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.HabitCustomizationCatalog
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val templateJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Composable
fun TemplatesScreen(
    activeHabits: List<HabitEntity>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onImportTemplate: (StarterTemplate, Set<String>, Set<String>, Boolean) -> Unit,
    onImportTemplateWithLinks: ((StarterTemplate, Set<String>, Set<String>, Boolean, Map<String, Long>) -> Unit)? = null,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDuplicateCustomTemplate: (Long) -> Unit = {},
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit = {},
    onRestoreDefaultTemplates: () -> Unit = {},
    programEnrollments: List<GuidedProgramEnrollmentEntity> = emptyList(),
    onStartProgram: (GuidedProgramDefinition, Int, String, List<Long>, Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateProgramEnrollment: (GuidedProgramEnrollmentEntity) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val phase4Actions = LocalPhase4Actions.current
    var previewTemplate by remember { mutableStateOf<StarterTemplate?>(null) }
    var editingCustom by remember { mutableStateOf<Pair<CustomTemplateEntity, StarterTemplate>?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var showProgramsTab by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching {
                entity to templateJson.decodeFromString<StarterTemplate>(entity.payloadJson)
            }.getOrNull()
        }
    }
    val visibleBuiltIns = remember(deletedBuiltInIds) {
        BuiltInTemplates.ALL.filterNot { it.id in deletedBuiltInIds }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Templates",
            subtitle = "Offline discipline blueprints",
            onBack = onBack,
            actions = {
                if (phase4Actions != null) {
                    TextButton(
                        onClick = { phase4Actions.openSmartPaste(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = stringResource(R.string.a11y_smart_paste),
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.a11y_smart_paste), color = colors.accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
                IconButton(onClick = { showCreateCustom = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_save_current_tasks_as_template), tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "templates_mode_toggle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExecutingPillChip(
                        label = "Blueprints",
                        selected = !showProgramsTab,
                        onClick = { showProgramsTab = false },
                        modifier = Modifier.weight(1f)
                    )
                    ExecutingPillChip(
                        label = "Guided Programs (8)",
                        selected = showProgramsTab,
                        onClick = { showProgramsTab = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (showProgramsTab) {
                item(key = "guided_programs_section") {
                    GuidedProgramsSection(
                        activeHabits = activeHabits,
                        enrollments = programEnrollments,
                        onStartProgram = onStartProgram,
                        onUpdateEnrollment = onUpdateProgramEnrollment
                    )
                }
            } else {
            if (phase4Actions != null) {
                item(key = "smart_paste_entry") {
                    ExecutingCard(
                        onClick = { phase4Actions.openSmartPaste(null) },
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.md),
                                    color = colors.accentSoft,
                                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentPaste,
                                            contentDescription = stringResource(R.string.a11y_smart_paste),
                                            tint = colors.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(stringResource(R.string.a11y_smart_paste),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(stringResource(R.string.ui_turn_checklists_lists_or_pasted_text_into_tasks_or_reusab),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (parsedCustom.isNotEmpty()) {
                item {
                    SectionHeader("Your Custom Templates")
                }
                items(parsedCustom, key = { it.first.id }) { (entity, tpl) ->
                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        onClick = { previewTemplate = tpl },
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tpl.habits.size} task${if (tpl.habits.size == 1) "" else "s"}" +
                                        if (tpl.timeBlocks.isNotEmpty()) " · ${tpl.timeBlocks.size} blocks" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingCustom = entity to tpl },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.a11y_edit_template),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDuplicateCustomTemplate(entity.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.a11y_duplicate_template),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustomTemplate(entity.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.a11y_delete_template),
                                        tint = colors.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Starter Blueprints",
                    actionLabel = if (deletedBuiltInIds.isNotEmpty()) "Restore defaults" else null,
                    onAction = if (deletedBuiltInIds.isNotEmpty()) onRestoreDefaultTemplates else null
                )
            }
            if (visibleBuiltIns.isEmpty()) {
                item {
                    ExecutingCard(recessed = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_all_starter_blueprints_hidden),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            TextButton(onClick = onRestoreDefaultTemplates) {
                                Text(stringResource(R.string.ui_restore_defaults), color = colors.accent)
                            }
                        }
                    }
                }
            } else {
                items(visibleBuiltIns, key = { it.id }) { tpl ->
                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        onClick = { previewTemplate = tpl },
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tpl.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Text(
                                        text = "${tpl.habits.size} tasks" +
                                            if (tpl.timeBlocks.isNotEmpty()) " · ${tpl.timeBlocks.size} blocks" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            IconButton(onClick = { onDeleteBuiltInTemplate(tpl.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_starter_template), tint = colors.textTertiary)
                            }
                        }
                    }
                }
            }
            }
        }
    }

    previewTemplate?.let { tpl ->
        TemplatePreviewSheet(
            template = tpl,
            activeHabits = activeHabits,
            onDismiss = { previewTemplate = null },
            onImport = { editedTpl, selHabits, selBlocks, includeRoutine, linkedMap ->
                if (onImportTemplateWithLinks != null) {
                    onImportTemplateWithLinks(editedTpl, selHabits, selBlocks, includeRoutine, linkedMap)
                } else {
                    onImportTemplate(editedTpl, selHabits, selBlocks, includeRoutine)
                }
                previewTemplate = null
            }
        )
    }

    editingCustom?.let { (entity, tpl) ->
        EditCustomTemplateSheet(
            entity = entity,
            template = tpl,
            onDismiss = { editingCustom = null },
            onSave = { updatedEntity ->
                onSaveCustomTemplate(updatedEntity)
                editingCustom = null
            }
        )
    }

    if (showCreateCustom) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCustom = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text(stringResource(R.string.ui_save_workspace_as_template), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saves your ${activeHabits.size} active tasks as a reusable offline blueprint.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.ui_template_name)) }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(stringResource(R.string.ui_description)) }, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val tpl = StarterTemplate(
                                id = "custom_${System.currentTimeMillis()}",
                                name = name.trim(),
                                category = "Custom",
                                description = desc.trim().ifBlank { "Custom user template" },
                                habits = activeHabits.map {
                                    TemplateHabitItem(
                                        name = it.name,
                                        description = it.description,
                                        category = it.category,
                                        iconKey = it.iconKey,
                                        type = it.type,
                                        targetValue = it.targetValue,
                                        unit = it.unit,
                                        scheduleType = it.scheduleType,
                                        scheduleDaysMask = it.scheduleDaysMask,
                                        startTimeMinutes = it.startTimeMinutes,
                                        durationMinutes = it.durationMinutes,
                                        reminderMode = it.reminderMode,
                                        reminderTimeMinutes = it.reminderTimeMinutes,
                                        isTopThree = it.isTopThree
                                    )
                                }
                            )
                            onSaveCustomTemplate(
                                CustomTemplateEntity(
                                    name = tpl.name,
                                    description = tpl.description,
                                    category = tpl.category,
                                    payloadJson = templateJson.encodeToString(tpl)
                                )
                            )
                            showCreateCustom = false
                        }
                    },
                    enabled = name.isNotBlank() && activeHabits.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text(stringResource(R.string.ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCustomTemplateSheet(
    entity: CustomTemplateEntity,
    template: StarterTemplate,
    onDismiss: () -> Unit,
    onSave: (CustomTemplateEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var name by remember(entity.id) { mutableStateOf(template.name) }
    var description by remember(entity.id) { mutableStateOf(template.description) }
    val items = remember(entity.id) {
        mutableStateListOf<TemplateHabitItem>().apply { addAll(template.habits) }
    }
    var newTaskTitle by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.ui_edit_template), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.ui_template_name)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.ui_description_optional)) },
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            ExecutingHairlineDivider()
            Text("TASKS (${items.size})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)

            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = item.name,
                        onValueChange = { items[idx] = item.copy(name = it) },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (idx > 0) {
                                val moved = items.removeAt(idx)
                                items.add(idx - 1, moved)
                            }
                        },
                        enabled = idx > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = stringResource(R.string.a11y_move_up), tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            if (idx < items.lastIndex) {
                                val moved = items.removeAt(idx)
                                items.add(idx + 1, moved)
                            }
                        },
                        enabled = idx < items.lastIndex,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = stringResource(R.string.a11y_move_down), tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { items.removeAt(idx) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_remove_task), tint = colors.danger, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = { Text(stringResource(R.string.ui_add_task_to_template)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val t = newTaskTitle.trim()
                        if (t.isNotEmpty()) {
                            items.add(
                                TemplateHabitItem(
                                    name = t,
                                    category = template.category.ifBlank { "General" },
                                    scheduleType = ScheduleType.ONCE
                                )
                            )
                            newTaskTitle = ""
                        }
                    },
                    enabled = newTaskTitle.isNotBlank(),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(stringResource(R.string.a11y_add))
                }
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanItems = items.mapNotNull { h ->
                        val n = h.name.trim()
                        if (n.isEmpty()) null else h.copy(name = n)
                    }
                    if (cleanName.isNotEmpty() && cleanItems.isNotEmpty()) {
                        val updatedTpl = template.copy(
                            name = cleanName,
                            description = description.trim().ifBlank { "Custom user template" },
                            habits = cleanItems
                        )
                        onSave(
                            entity.copy(
                                name = updatedTpl.name,
                                description = updatedTpl.description,
                                payloadJson = templateJson.encodeToString(updatedTpl)
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && items.any { it.name.isNotBlank() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(stringResource(R.string.ui_save_changes))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatePreviewSheet(
    template: StarterTemplate,
    activeHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onImport: (StarterTemplate, Set<String>, Set<String>, Boolean, Map<String, Long>) -> Unit
) {
    val colors = ExecutingTheme.colors
    val existingHabitNames = remember(activeHabits) {
        activeHabits.map { it.name.trim().lowercase() }.toSet()
    }
    val editableHabits = remember(template) {
        mutableStateListOf<TemplateHabitItem>().apply { addAll(template.habits) }
    }
    val selectedIndices = remember(template) {
        mutableStateListOf<Int>().apply { addAll(template.habits.indices) }
    }
    val linkedHabitsByIdx = remember(template) { mutableStateMapOf<Int, Long>() }
    var expandedAppearanceIdx by remember(template) { mutableStateOf<Int?>(null) }
    var expandedLinkIdx by remember(template) { mutableStateOf<Int?>(null) }
    val selectedBlocks = remember(template) {
        mutableStateListOf<String>().apply { addAll(template.timeBlocks.map { it.title }) }
    }
    var importRoutine by remember(template) { mutableStateOf(template.createRoutineName != null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(template.name, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Text(template.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

            ExecutingHairlineDivider()
            Text(stringResource(R.string.ui_tasks_edit_name_icon_color_target_schedule_or_link_existi), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            editableHabits.forEachIndexed { idx, item ->
                val checked = idx in selectedIndices
                val linkedHabit = linkedHabitsByIdx[idx]?.let { lid -> activeHabits.firstOrNull { it.id == lid } }
                val alreadyExists = item.name.trim().lowercase() in existingHabitNames
                val resolvedColor = remember(item.colorKey, colors.accent, colors.isDark) {
                    HabitCustomizationCatalog.resolveHabitColor(
                        colorKey = item.colorKey,
                        customColorHex = null,
                        iconKey = item.iconKey,
                        category = item.category,
                        isDark = colors.isDark,
                        themeAccent = colors.accent,
                        habitName = item.name
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx) }
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(resolvedColor.copy(alpha = 0.16f))
                                .border(1.dp, resolvedColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .clickable {
                                    expandedAppearanceIdx = if (expandedAppearanceIdx == idx) null else idx
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = fluentHabitIconRes(item.iconKey)),
                                contentDescription = stringResource(R.string.a11y_customize_icon_and_color),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = item.name,
                                onValueChange = { editableHabits[idx] = item.copy(name = it) },
                                singleLine = true,
                                shape = RoundedCornerShape(ExecutingRadii.sm),
                                colors = executingTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = when {
                                    linkedHabit != null -> "Linked to existing: ${linkedHabit.name}"
                                    alreadyExists -> "Already in your workspace (will link, not duplicate)"
                                    else -> item.description
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (linkedHabit != null || alreadyExists) colors.warning else colors.textSecondary
                            )
                        }
                    }

                    if (expandedAppearanceIdx == idx) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitCustomizationCatalog.ICON_OPTIONS.take(10).forEach { opt ->
                                val selectedIcon = item.iconKey.equals(opt.key, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selectedIcon) resolvedColor.copy(alpha = 0.2f) else colors.surface)
                                        .border(
                                            1.dp,
                                            if (selectedIcon) resolvedColor else colors.borderSubtle,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { editableHabits[idx] = item.copy(iconKey = opt.key) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = fluentHabitIconRes(opt.key)),
                                        contentDescription = opt.label,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExecutingPillChip(
                                label = "Default",
                                selected = item.colorKey.equals("ACCENT", ignoreCase = true),
                                onClick = { editableHabits[idx] = item.copy(colorKey = "ACCENT") }
                            )
                            HabitCustomizationCatalog.COLOR_SWATCHES.forEach { sw ->
                                val selectedColor = item.colorKey.equals(sw.key, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(sw.argb))
                                        .border(
                                            width = if (selectedColor) 2.5.dp else 1.dp,
                                            color = if (selectedColor) colors.textPrimary else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { editableHabits[idx] = item.copy(colorKey = sw.key) }
                                )
                            }
                        }
                    }

                    if (activeHabits.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { expandedLinkIdx = if (expandedLinkIdx == idx) null else idx },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (linkedHabit != null) "Linked: ${linkedHabit.name} (change)" else "Link existing task",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                            if (linkedHabit != null) {
                                TextButton(
                                    onClick = { linkedHabitsByIdx.remove(idx) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(stringResource(R.string.ui_create_new_instead), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                            }
                        }
                        if (expandedLinkIdx == idx) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeHabits.forEach { existing ->
                                    ExecutingPillChip(
                                        label = existing.name,
                                        selected = linkedHabitsByIdx[idx] == existing.id,
                                        onClick = {
                                            linkedHabitsByIdx[idx] = existing.id
                                            expandedLinkIdx = null
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (item.type == HabitType.DURATION || item.type == HabitType.NUMERICAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.ui_target), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val step = if (item.type == HabitType.DURATION) 5.0 else 1.0
                                OutlinedButton(
                                    onClick = {
                                        val nextVal = (item.targetValue - step).coerceAtLeast(1.0)
                                        editableHabits[idx] = item.copy(
                                            targetValue = nextVal,
                                            durationMinutes = if (item.type == HabitType.DURATION) nextVal.toInt() else item.durationMinutes
                                        )
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("-") }
                                val unitTxt = item.unit.ifBlank { if (item.type == HabitType.DURATION) "min" else "" }
                                Text(
                                    text = "${item.targetValue.toInt()} $unitTxt".trim(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                OutlinedButton(
                                    onClick = {
                                        val nextVal = (item.targetValue + step).coerceAtMost(999.0)
                                        editableHabits[idx] = item.copy(
                                            targetValue = nextVal,
                                            durationMinutes = if (item.type == HabitType.DURATION) nextVal.toInt() else item.durationMinutes
                                        )
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("+") }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isDaily = item.scheduleType == ScheduleType.DAILY
                        val isWeekdays = item.scheduleType == ScheduleType.SELECTED_WEEKDAYS && item.scheduleDaysMask == 0b0011111
                        val is5x = item.scheduleType == ScheduleType.WEEKLY_FREQUENCY && item.frequencyTarget == 5
                        val is3x = item.scheduleType == ScheduleType.WEEKLY_FREQUENCY && item.frequencyTarget == 3
                        val isOnce = item.scheduleType == ScheduleType.ONCE
                        ExecutingPillChip(
                            label = "Daily",
                            selected = isDaily,
                            onClick = {
                                editableHabits[idx] = item.copy(
                                    scheduleType = ScheduleType.DAILY,
                                    scheduleDaysMask = 0b1111111,
                                    frequencyTarget = 1
                                )
                            }
                        )
                        ExecutingPillChip(
                            label = "Weekdays",
                            selected = isWeekdays,
                            onClick = {
                                editableHabits[idx] = item.copy(
                                    scheduleType = ScheduleType.SELECTED_WEEKDAYS,
                                    scheduleDaysMask = 0b0011111,
                                    frequencyTarget = 1
                                )
                            }
                        )
                        ExecutingPillChip(
                            label = "5x/wk",
                            selected = is5x,
                            onClick = {
                                editableHabits[idx] = item.copy(
                                    scheduleType = ScheduleType.WEEKLY_FREQUENCY,
                                    scheduleDaysMask = 0b1111111,
                                    frequencyTarget = 5
                                )
                            }
                        )
                        ExecutingPillChip(
                            label = "3x/wk",
                            selected = is3x,
                            onClick = {
                                editableHabits[idx] = item.copy(
                                    scheduleType = ScheduleType.WEEKLY_FREQUENCY,
                                    scheduleDaysMask = 0b1111111,
                                    frequencyTarget = 3
                                )
                            }
                        )
                        ExecutingPillChip(
                            label = "Once",
                            selected = isOnce,
                            onClick = {
                                editableHabits[idx] = item.copy(
                                    scheduleType = ScheduleType.ONCE,
                                    scheduleDaysMask = 0b1111111,
                                    frequencyTarget = 1
                                )
                            }
                        )
                    }
                }
            }

            if (template.timeBlocks.isNotEmpty()) {
                ExecutingHairlineDivider()
                Text(stringResource(R.string.ui_timed_tasks), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                template.timeBlocks.forEach { b ->
                    val checked = b.title in selectedBlocks
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (checked) selectedBlocks.remove(b.title) else selectedBlocks.add(b.title)
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { if (checked) selectedBlocks.remove(b.title) else selectedBlocks.add(b.title) })
                        Text("${b.title} (${formatTimeRange12Hour(b.startMinutes, b.endMinutes)})", color = colors.textPrimary)
                    }
                }
            }

            if (template.createRoutineName != null) {
                ExecutingHairlineDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Create \"${template.createRoutineName}\" Routine", color = colors.textPrimary)
                    Switch(checked = importRoutine, onCheckedChange = { importRoutine = it })
                }
            }

            Button(
                onClick = {
                    val cleanHabits = editableHabits.mapNotNull { h ->
                        val trimmed = h.name.trim()
                        if (trimmed.isEmpty()) null else h.copy(name = trimmed)
                    }
                    val chosenNames = selectedIndices
                        .mapNotNull { editableHabits.getOrNull(it)?.name?.trim()?.takeIf { n -> n.isNotEmpty() } }
                        .toSet()
                    val linkedMap = selectedIndices
                        .mapNotNull { idx ->
                            val name = editableHabits.getOrNull(idx)?.name?.trim()?.takeIf { it.isNotEmpty() }
                            val lid = linkedHabitsByIdx[idx]
                            if (name != null && lid != null) name to lid else null
                        }
                        .toMap()
                    onImport(
                        template.copy(habits = cleanHabits),
                        chosenNames,
                        selectedBlocks.toSet(),
                        importRoutine,
                        linkedMap
                    )
                },
                enabled = selectedIndices.isNotEmpty() || selectedBlocks.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text(stringResource(R.string.ui_import_selected))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
