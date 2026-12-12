package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import Com.Evorez.executing.ui.components.EvoSheetDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.ui.components.PillTone
import Com.Evorez.executing.ui.components.SmallAction
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import java.time.LocalDate

internal data class CellEditorState(
    val habit: HabitEntity,
    val epochDay: Long,
    val current: HabitLogEntity?,
)

@Composable
internal fun ValueCellEditorDialog(
    state: CellEditorState,
    onDismiss: () -> Unit,
    onSave: (String?, String) -> Unit,
) {
    var value by rememberSaveable(state.habit.id, state.epochDay) {
        mutableStateOf(state.current?.shortValue ?: "")
    }
    var status by rememberSaveable(state.habit.id, state.epochDay) {
        mutableStateOf(state.current?.status ?: HabitStatus.DONE)
    }
    val quickValues = listOf("5:00", "5:30", "6:00", "7.5h", "8h", "2-3L")
    val keypad = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(":", ".", "h", "⌫"),
    )
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        title = { Text("${state.habit.icon} ${state.habit.title}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Day ${DateLedger.fromEpochDay(state.epochDay).dayOfMonth} · enter a value",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value / time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    quickValues.take(3).forEach { quick ->
                        SmallAction(quick, { value = quick }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    quickValues.drop(3).forEach { quick ->
                        SmallAction(quick, { value = quick }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                keypad.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { key ->
                            Button(
                                onClick = {
                                    value = if (key == "⌫") value.dropLast(1) else value + key
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text(key, fontFamily = LocalNumericFontFamily.current) }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == HabitStatus.DONE,
                        onClick = { status = HabitStatus.DONE },
                        label = { Text("✓ Done") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = status == HabitStatus.MISSED,
                        onClick = { status = HabitStatus.MISSED },
                        label = { Text("✗ Missed") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(status, value) }) { Text("Save cell") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null, "") }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
internal fun HabitEditorDialog(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
) {
    var title by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.title ?: "") }
    var icon by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.icon ?: "✅") }
    var targetHint by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.targetHint ?: "") }
    var mode by rememberSaveable(initial?.id ?: -1L) {
        mutableStateOf(initial?.cellMode ?: HabitCellMode.CHECK_CROSS)
    }
    var valueFirst by rememberSaveable(initial?.id ?: -1L) {
        mutableStateOf(initial?.valueFirst ?: false)
    }
    val emojiChoices = listOf("✅", "⏰", "😴", "🧘", "🏃", "☀️", "🥗", "💧", "📚", "🎬", "🧠", "📖", "✍️", "🌙")
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        title = { Text(if (initial == null) "Add habit" else "Edit habit") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = icon,
                    onValueChange = { icon = it },
                    label = { Text("Icon / emoji") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                emojiChoices.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { emoji ->
                            SmallAction(
                                emoji,
                                { icon = emoji },
                                tone = PillTone.SKY,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = targetHint,
                    onValueChange = { targetHint = it },
                    label = { Text("Target note (5:00 AM, 2–3L…)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == HabitCellMode.CHECK_CROSS,
                        onClick = { mode = HabitCellMode.CHECK_CROSS },
                        label = { Text("✓ / ✗") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = mode == HabitCellMode.TIME_OR_VALUE,
                        onClick = { mode = HabitCellMode.TIME_OR_VALUE },
                        label = { Text("Time / value") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = valueFirst && mode == HabitCellMode.TIME_OR_VALUE,
                        onCheckedChange = { valueFirst = it },
                        enabled = mode == HabitCellMode.TIME_OR_VALUE,
                    )
                    Text("Tap opens value keypad first", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val cleanMode = mode
                    val base = initial?.copy(
                        title = title.trim(),
                        icon = icon.ifBlank { "•" },
                        targetHint = targetHint.trim(),
                        cellMode = cleanMode,
                        valueFirst = valueFirst && cleanMode == HabitCellMode.TIME_OR_VALUE,
                    ) ?: HabitEntity(
                        title = title.trim(),
                        icon = icon.ifBlank { "•" },
                        targetHint = targetHint.trim(),
                        cellMode = cleanMode,
                        createdAtEpochDay = LocalDate.now().toEpochDay(),
                        valueFirst = valueFirst && cleanMode == HabitCellMode.TIME_OR_VALUE,
                    )
                    onSave(base)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}