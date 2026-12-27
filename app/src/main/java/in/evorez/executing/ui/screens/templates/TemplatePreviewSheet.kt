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

internal fun TemplatePreviewSheet(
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
