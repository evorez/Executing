package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import Com.Evorez.executing.ui.components.EvoSheetDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.TimeLedger
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import Com.Evorez.executing.ui.components.SmallAction
import Com.Evorez.executing.ui.components.PillTone
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalLedgerPalette

@Composable
internal fun TimeBlockEditorDialog(
    initial: DailyTimeBlockEntity?,
    epochDay: Long,
    sortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (DailyTimeBlockEntity) -> Unit,
    onDelete: (DailyTimeBlockEntity) -> Unit,
) {
    var start by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.startTime ?: "08:00") }
    var end by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.endTime ?: "09:00") }
    var title by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.title ?: "") }
    var tag by rememberSaveable(initial?.id ?: -1L) {
        mutableStateOf(initial?.colorTag ?: BlockColorTag.ROUTINE.name)
    }
    var error by remember { mutableStateOf("") }
    val palette = LocalLedgerPalette.current
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        title = { Text(if (initial == null) "Add time block" else "Edit time block") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("Start HH:mm") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("End HH:mm") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(9.dp))
                Text("Color block", style = MaterialTheme.typography.labelMedium)
                BlockColorTag.entries.chunked(3).forEach { chunk ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        chunk.forEach { color ->
                            FilterChip(
                                selected = tag == color.name,
                                onClick = { tag = color.name },
                                label = { Text(color.label.substringBefore(" /"), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                if (error.isNotBlank()) {
                    Text(error, color = palette.missed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.isBlank() -> error = "Give this block an activity."
                    !TimeLedger.isValidTime(start) || !TimeLedger.isValidTime(end) ->
                        error = "Use 24-hour HH:mm times, for example 23:15."
                    else -> onSave(
                        initial?.copy(
                            startTime = start,
                            endTime = end,
                            title = title.trim(),
                            colorTag = tag,
                        ) ?: DailyTimeBlockEntity(
                            epochDay = epochDay,
                            startTime = start,
                            endTime = end,
                            title = title.trim(),
                            colorTag = tag,
                            sortOrder = sortOrder,
                        ),
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onDelete(initial) }) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
internal fun TemplateEditorDialog(
    isWeekend: Boolean,
    templates: List<TimeBlockTemplateEntity>,
    onDismiss: () -> Unit,
    onSave: (List<TimeBlockTemplateEntity>) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var rows by remember { mutableStateOf(templates) }
    fun update(index: Int, row: TimeBlockTemplateEntity) {
        rows = rows.toMutableList().also { it[index] = row }.toList()
    }
    fun nextTag(current: String): String {
        val tags = BlockColorTag.entries
        val index = tags.indexOfFirst { it.name == current }
        return tags[(index + 1).coerceAtLeast(0) % tags.size].name
    }
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
        title = { Text("${if (isWeekend) "Weekend" else "Weekday"} template") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                val sortedPreview = rows.sortedBy { it.startTime }.filter { it.title.isNotBlank() }
                Text(
                    if (sortedPreview.isEmpty()) {
                        "No blocks yet. Add the first block of the routine below."
                    } else {
                        "${sortedPreview.size} blocks · ${sortedPreview.first().startTime}–" +
                            sortedPreview.last().endTime + " · " + sortedPreview.joinToString(" · ") {
                                "${it.startTime} ${it.title}"
                            }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                SmallAction(
                    "+ Add template block",
                    {
                        rows = rows + TimeBlockTemplateEntity(
                            id = 0,
                            isWeekend = isWeekend,
                            startTime = "08:00",
                            endTime = "09:00",
                            title = "",
                            colorTag = BlockColorTag.ROUTINE.name,
                            sortOrder = rows.size,
                        )
                    },
                    tone = PillTone.MINT,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                rows.forEachIndexed { index, row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
                            .padding(7.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = row.startTime,
                                onValueChange = { update(index, row.copy(startTime = it)) },
                                label = { Text("Start") },
                                modifier = Modifier.width(76.dp),
                                singleLine = true,
                            )
                            Spacer(Modifier.width(5.dp))
                            OutlinedTextField(
                                value = row.endTime,
                                onValueChange = { update(index, row.copy(endTime = it)) },
                                label = { Text("End") },
                                modifier = Modifier.width(76.dp),
                                singleLine = true,
                            )
                            Spacer(Modifier.width(5.dp))
                            SmallAction(
                                "Color: ${BlockColorTag.from(row.colorTag).label.substringBefore(" /")}",
                                { update(index, row.copy(colorTag = nextTag(row.colorTag))) },
                                tone = PillTone.SKY,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = {
                                rows = rows.toMutableList().also { it.removeAt(index) }.toList()
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove template row")
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        OutlinedTextField(
                            value = row.title,
                            onValueChange = { update(index, row.copy(title = it)) },
                            label = { Text("Activity") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    "Times use 24-hour HH:mm. Overnight blocks such as 23:15 → 05:00 are supported.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    rows.filter { it.title.isNotBlank() }
                        .mapIndexed { index, row -> row.copy(id = 0, sortOrder = index) },
                )
            }) { Text("Save template") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}