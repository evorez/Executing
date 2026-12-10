@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.executing.app.core.BlockColorTag
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitCellMode
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.TimeLedger
import com.executing.app.data.AppContainer
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class QuickAddMode(val label: String) {
    TASK("Task"),
    BLOCK("Time block"),
    HABIT("Habit"),
    CHECK_IN("Check-in"),
}

@Composable
fun QuickAddSheet(
    container: AppContainer,
    date: LocalDate,
    onDismiss: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val epochDay = date.toEpochDay()
    var mode by rememberSaveable { mutableStateOf(QuickAddMode.TASK) }
    var taskTitle by rememberSaveable(epochDay) { mutableStateOf("") }
    var blockTitle by rememberSaveable(epochDay) { mutableStateOf("") }
    var blockStart by rememberSaveable(epochDay) { mutableStateOf("08:00") }
    var blockEnd by rememberSaveable(epochDay) { mutableStateOf("09:00") }
    var habitTitle by rememberSaveable { mutableStateOf("") }
    var habitMode by rememberSaveable { mutableStateOf(HabitCellMode.CHECK_CROSS) }
    val noteState = androidx.compose.runtime.collectAsState(
        container.database.dao().observeNote(epochDay),
        initial = null,
    )
    val settingsState = androidx.compose.runtime.collectAsState(
        container.settings.settings,
        initial = com.executing.app.data.Settings(),
    )
    val note = noteState.value
    val settings = settingsState.value
    val moodLevels = MoodScale.levels(settings.moodScale, MoodLabels.decode(settings.moodLabelsJson))
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .l3Glass(RoundedCornerShape(topStart = tokens.radii.large, topEnd = tokens.radii.large))
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Text("Quick add", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(
                DateLedger.formatDate(date),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuickAddMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { mode = option },
                        label = { Text(option.label, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            when (mode) {
                QuickAddMode.TASK -> {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("What needs doing?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        enabled = taskTitle.isNotBlank(),
                        onClick = {
                            scope.launch {
                                container.repository.addOtherTask(epochDay, taskTitle)
                                toast("Task added to ${DateLedger.formatShort(date)}.")
                                taskTitle = ""
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Add task") }
                }
                QuickAddMode.BLOCK -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = blockStart,
                            onValueChange = { blockStart = it },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = blockEnd,
                            onValueChange = { blockEnd = it },
                            label = { Text("End HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = blockTitle,
                        onValueChange = { blockTitle = it },
                        label = { Text("Activity") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            when {
                                blockTitle.isBlank() -> toast("Give the block an activity.")
                                !TimeLedger.isValidTime(blockStart) || !TimeLedger.isValidTime(blockEnd) ->
                                    toast("Use 24-hour HH:mm times.")
                                else -> scope.launch {
                                    val nextOrder = container.database.dao().timeBlocksOnce(epochDay)
                                        .maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
                                    container.repository.saveTimeBlock(
                                        com.executing.app.data.DailyTimeBlockEntity(
                                            epochDay = epochDay,
                                            startTime = blockStart,
                                            endTime = blockEnd,
                                            title = blockTitle.trim(),
                                            colorTag = BlockColorTag.DEEP_WORK.name,
                                            sortOrder = nextOrder,
                                        ),
                                    )
                                    toast("Time block added.")
                                    blockTitle = ""
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Add time block") }
                }
                QuickAddMode.HABIT -> {
                    OutlinedTextField(
                        value = habitTitle,
                        onValueChange = { habitTitle = it },
                        label = { Text("Habit name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = habitMode == HabitCellMode.CHECK_CROSS,
                            onClick = { habitMode = HabitCellMode.CHECK_CROSS },
                            label = { Text("Check / cross") },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = habitMode == HabitCellMode.TIME_OR_VALUE,
                            onClick = { habitMode = HabitCellMode.TIME_OR_VALUE },
                            label = { Text("Time / value") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        enabled = habitTitle.isNotBlank(),
                        onClick = {
                            scope.launch {
                                container.repository.addHabit(
                                    title = habitTitle,
                                    icon = "•",
                                    cellMode = habitMode,
                                    valueFirst = habitMode == HabitCellMode.TIME_OR_VALUE,
                                )
                                toast("Habit added.")
                                habitTitle = ""
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Add habit") }
                }
                QuickAddMode.CHECK_IN -> {
                    Text("Mood", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        moodLevels.forEach { level ->
                            val selected = note?.moodScore == level.score
                            Column(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(tokens.radii.small))
                                    .background(if (selected) tokens.accent.copy(alpha = 0.20f) else Color.Transparent)
                                    .clickable {
                                        scope.launch { container.repository.setMood(epochDay, if (selected) null else level.score) }
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            ) {
                                Text(level.emoji, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    level.score.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) tokens.accent else tokens.textMuted,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Sleep ${formatQuickHours(note?.sleepHours)}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                            Text("Target ${formatQuickHours(settings.sleepTarget)}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        SmallAction("-0.5h", {
                            scope.launch {
                                container.repository.setSleepHours(
                                    epochDay,
                                    ((note?.sleepHours ?: 0.0) - 0.5).coerceIn(0.0, 14.0),
                                )
                            }
                        }, tone = com.executing.app.ui.components.PillTone.MINT)
                        Spacer(Modifier.width(6.dp))
                        SmallAction("+0.5h", {
                            scope.launch {
                                container.repository.setSleepHours(
                                    epochDay,
                                    ((note?.sleepHours ?: 0.0) + 0.5).coerceIn(0.0, 14.0),
                                )
                            }
                        }, tone = com.executing.app.ui.components.PillTone.MINT)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Water ${note?.waterGlasses ?: 0} / ${settings.waterGoal}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                            Text("glasses on ${DateLedger.formatShort(date)}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        Button(onClick = {
                            scope.launch { container.repository.incrementWater(epochDay) }
                        }) { Text("+1 glass") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Close") }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatQuickHours(hours: Double?): String {
    if (hours == null) return "–"
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}

