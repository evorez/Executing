package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.DayClosingSummary
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayClosingSheet(
    summary: DayClosingSummary,
    onDismiss: () -> Unit,
    onSaveDebriefAndClose: (
        reflectionText: String,
        moodLevel: Int?,
        tomorrowTopThree: List<String>,
        replaceExistingTopThree: Boolean,
        rolloverOnceHabitIds: List<Long>,
        rolloverTaskIds: List<Long>
    ) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    var reflection by remember(summary.dateIso, summary.existingDebrief?.content) {
        mutableStateOf(summary.existingDebrief?.content.orEmpty())
    }
    var mood by remember(summary.dateIso, summary.moodLevel) {
        mutableStateOf(summary.moodLevel)
    }

    val tomorrowPriorities = remember(summary.tomorrowIso, summary.tomorrowTopThree) {
        mutableStateListOf<String>().apply {
            summary.tomorrowTopThree.forEach { add(it.title) }
        }
    }
    var prioritiesModified by remember(summary.tomorrowIso, summary.tomorrowTopThree) { mutableStateOf(false) }
    var newPriorityDraft by remember { mutableStateOf("") }

    // Explicit rollover only: user opts in by checking items (default empty / unchecked so nothing moves without explicit intent)
    val selectedOnceHabitIds = remember(summary.dateIso) { mutableStateListOf<Long>() }
    val selectedTaskIds = remember(summary.dateIso) { mutableStateListOf<Long>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.xl, topEnd = ExecutingRadii.xl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Column {
                        Text(stringResource(R.string.ui_day_closing), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text("Calm summary · ${summary.dateIso}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close), tint = colors.textSecondary)
                }
            }

            // 1. Actual Achievements & Focus Summary
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surfaceRecessed,
                border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.ui_today_s_actual_progress), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryStat(
                            label = "Completed",
                            value = "${summary.totalAchievementsCount}",
                            icon = Icons.Outlined.CheckCircle
                        )
                        SummaryStat(
                            label = "Remaining",
                            value = "${summary.totalRemainingCount}",
                            icon = null
                        )
                        SummaryStat(
                            label = "Focus Work",
                            value = "${summary.totalFocusWorkMinutes}m",
                            icon = Icons.Outlined.Timer
                        )
                        SummaryStat(
                            label = "Mood",
                            value = summary.moodEmoji ?: "—",
                            icon = null
                        )
                    }
                    if (summary.completedHabits.isNotEmpty()) {
                        Text(
                            text = "Done: ${summary.completedHabits.take(4).joinToString { it.name }}" +
                                if (summary.completedHabits.size > 4) " +${summary.completedHabits.size - 4} more" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Evening Mood & Optional Reflection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_evening_mood_optional), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodEmojis.entries.forEach { (level, emoji) ->
                        ExecutingPillChip(
                            label = emoji,
                            selected = mood == level,
                            onClick = {
                                haptics.buttonPress()
                                mood = if (mood == level) null else level
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    label = { Text(stringResource(R.string.ui_brief_reflection_optional)) },
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Tomorrow's Top 3 Priorities
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TOMORROW'S TOP 3 (${tomorrowPriorities.size}/3)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
                tomorrowPriorities.forEachIndexed { idx, title ->
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        color = colors.surface,
                        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${idx + 1}. $title",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = {
                                    tomorrowPriorities.removeAt(idx)
                                    prioritiesModified = true
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_remove_priority), tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (tomorrowPriorities.size < 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newPriorityDraft,
                            onValueChange = { newPriorityDraft = it },
                            label = { Text(stringResource(R.string.ui_add_priority_for_tomorrow)) },
                            singleLine = true,
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val trimmed = newPriorityDraft.trim()
                                if (trimmed.isNotEmpty() && tomorrowPriorities.size < 3) {
                                    tomorrowPriorities.add(trimmed)
                                    prioritiesModified = true
                                    newPriorityDraft = ""
                                }
                            },
                            enabled = newPriorityDraft.isNotBlank(),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_add), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 4. Explicit-only Rollover of eligible unfinished tasks
            if (summary.eligibleRolloverOnceHabits.isNotEmpty() || summary.eligibleRolloverTasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ui_move_unfinished_to_tomorrow_explicit_only),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Text(
                        text = "Only checked one-time items will move to ${summary.tomorrowIso}. Skipping leaves everything untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    summary.eligibleRolloverOnceHabits.forEach { habit ->
                        val checked = habit.id in selectedOnceHabitIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedOnceHabitIds.remove(habit.id)
                                    else selectedOnceHabitIds.add(habit.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedOnceHabitIds.add(habit.id)
                                    else selectedOnceHabitIds.remove(habit.id)
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    summary.eligibleRolloverTasks.forEach { task ->
                        val checked = task.id in selectedTaskIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedTaskIds.remove(task.id)
                                    else selectedTaskIds.add(task.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedTaskIds.add(task.id)
                                    else selectedTaskIds.remove(task.id)
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.ui_skip), color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        haptics.habitCheck(true)
                        val pendingDraft = newPriorityDraft.trim()
                        val hasNewDraft = pendingDraft.isNotEmpty() && tomorrowPriorities.size < 3
                        val finalTopThree = if (hasNewDraft) {
                            (tomorrowPriorities + pendingDraft).distinct().take(3)
                        } else {
                            tomorrowPriorities.toList()
                        }
                        onSaveDebriefAndClose(
                            reflection.trim(),
                            mood,
                            finalTopThree,
                            prioritiesModified || hasNewDraft,
                            selectedOnceHabitIds.toList(),
                            selectedTaskIds.toList()
                        )
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    val moveCount = selectedOnceHabitIds.size + selectedTaskIds.size
                    Text(
                        text = if (moveCount > 0) "Save & Move $moveCount Item${if (moveCount > 1) "s" else ""}" else "Complete Day Closing",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?
) {
    val colors = ExecutingTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}
