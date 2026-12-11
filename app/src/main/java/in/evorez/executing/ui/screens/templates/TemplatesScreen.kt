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
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun TemplatesScreen(
    activeHabits: List<HabitEntity>,
    customTemplates: List<CustomTemplateEntity>,
    onBack: () -> Unit,
    onImportTemplate: (StarterTemplate, Set<String>, Set<String>, Boolean) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit
) {
    val colors = ExecutingTheme.colors
    var previewTemplate by remember { mutableStateOf<StarterTemplate?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching {
                entity to Json.decodeFromString<StarterTemplate>(entity.payloadJson)
            }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Templates",
            subtitle = "Offline discipline blueprints",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreateCustom = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Save current habits as template", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (parsedCustom.isNotEmpty()) {
                item {
                    Text("Your Custom Templates", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                }
                items(parsedCustom, key = { it.first.id }) { (entity, tpl) ->
                    ExecutingCard(onClick = { previewTemplate = tpl }, elevated = true) {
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
                Text("Starter Templates", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
            }
            items(BuiltInTemplates.ALL, key = { it.id }) { tpl ->
                ExecutingCard(onClick = { previewTemplate = tpl }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(tpl.category, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${tpl.habits.size} habits" +
                            if (tpl.timeBlocks.isNotEmpty()) " · ${tpl.timeBlocks.size} planner blocks" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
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
            containerColor = colors.surfaceElevated,
            title = { Text("Save Workspace as Template", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saves your ${activeHabits.size} active habits as a reusable offline template.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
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
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text("Cancel") }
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

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(template.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(template.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

            Text("Habits (duplicates skipped automatically)", style = MaterialTheme.typography.labelLarge, color = colors.accent)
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
                Text("Planner Time Blocks", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                template.timeBlocks.forEach { b ->
                    val checked = b.title in selectedBlocks
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (checked) selectedBlocks.remove(b.title) else selectedBlocks.add(b.title)
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { if (checked) selectedBlocks.remove(b.title) else selectedBlocks.add(b.title) })
                        Text("${b.title} (%02d:%02d–%02d:%02d)".format(b.startMinutes / 60, b.startMinutes % 60, b.endMinutes / 60, b.endMinutes % 60), color = colors.textPrimary)
                    }
                }
            }

            if (template.createRoutineName != null) {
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
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("Import Selected")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
