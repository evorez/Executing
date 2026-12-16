package `in`.evorez.executing.ui.screens.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateHabitItem
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun TemplatesScreen(
    activeHabits: List<HabitEntity>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onImportTemplate: (StarterTemplate, Set<String>, Set<String>, Boolean) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit = {},
    onRestoreDefaultTemplates: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    var previewTemplate by remember { mutableStateOf<StarterTemplate?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching {
                entity to Json.decodeFromString<StarterTemplate>(entity.payloadJson)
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
                IconButton(onClick = { showCreateCustom = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Save current tasks as template", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            IconButton(onClick = { onDeleteCustomTemplate(entity.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template", tint = colors.danger)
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
                            Text(
                                text = "All starter blueprints hidden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            TextButton(onClick = onRestoreDefaultTemplates) {
                                Text("Restore defaults", color = colors.accent)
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
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete starter template", tint = colors.textTertiary)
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
            existingHabitNames = activeHabits.map { it.name.trim().lowercase() }.toSet(),
            onDismiss = { previewTemplate = null },
            onImport = { selHabits, selBlocks, includeRoutine ->
                onImportTemplate(tpl, selHabits, selBlocks, includeRoutine)
                previewTemplate = null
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
            title = { Text("Save Workspace as Template", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saves your ${activeHabits.size} active tasks as a reusable offline blueprint.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template Name") }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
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
                                        scheduleDaysMask = it.scheduleDaysMask
                                    )
                                }
                            )
                            onSaveCustomTemplate(
                                CustomTemplateEntity(
                                    name = tpl.name,
                                    description = tpl.description,
                                    category = tpl.category,
                                    payloadJson = Json.encodeToString(tpl)
                                )
                            )
                            showCreateCustom = false
                        }
                    },
                    enabled = name.isNotBlank() && activeHabits.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatePreviewSheet(
    template: StarterTemplate,
    existingHabitNames: Set<String>,
    onDismiss: () -> Unit,
    onImport: (Set<String>, Set<String>, Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    val selectedHabits = remember(template) {
        mutableStateListOf<String>().apply { addAll(template.habits.map { it.name }) }
    }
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
            Text("TASKS (DUPLICATES SKIPPED)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            template.habits.forEach { item ->
                val checked = item.name in selectedHabits
                val alreadyExists = item.name.trim().lowercase() in existingHabitNames
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { if (checked) selectedHabits.remove(item.name) else selectedHabits.add(item.name) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { if (checked) selectedHabits.remove(item.name) else selectedHabits.add(item.name) })
                    Column {
                        Text(item.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(
                            text = if (alreadyExists) "Already in your workspace (will link, not duplicate)" else item.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyExists) colors.warning else colors.textSecondary
                        )
                    }
                }
            }

            if (template.timeBlocks.isNotEmpty()) {
                ExecutingHairlineDivider()
                Text("TIMED TASKS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                onClick = { onImport(selectedHabits.toSet(), selectedBlocks.toSet(), importRoutine) },
                enabled = selectedHabits.isNotEmpty() || selectedBlocks.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text("Import Selected")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
