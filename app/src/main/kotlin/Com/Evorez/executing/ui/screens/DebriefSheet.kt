package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.ui.components.EvoButton
import Com.Evorez.executing.ui.components.EvoSheetDialog
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import java.time.LocalDate

/**
 * DEBRIEF-01: a two-minute close to the day. It writes only to records that already exist -
 * the day's note text, the day's mood and tomorrow's intention - so there is no new schema
 * and nothing to migrate.
 */
@Composable
fun DebriefSheet(
    date: LocalDate,
    existingNoteText: String,
    existingMood: Int?,
    moodScale: String,
    onSave: (worked: String, tomorrow: String, mood: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var worked by rememberSaveable { mutableStateOf("") }
    var tomorrow by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf(existingMood) }

    EvoSheetDialog(
        onDismissRequest = onDismiss,
        title = { Text("Close the day") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    DateLedger.formatDate(date),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textMuted,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Mood right now",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(6.dp))
                MoodEmojiRow(
                    scale = moodScale,
                    labelsJson = "",
                    selectedScore = mood,
                    onSelect = { score -> mood = score },
                    onClear = { mood = null },
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = worked,
                    onValueChange = { worked = it.take(240) },
                    label = { Text("One thing that worked") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tomorrow,
                    onValueChange = { tomorrow = it.take(160) },
                    label = { Text("Tomorrow's focus") },
                    minLines = 1,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (existingNoteText.isBlank()) {
                        "Saved as part of this day's journal entry."
                    } else {
                        "Appended below today's existing journal entry; nothing is overwritten."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(worked.trim(), tomorrow.trim(), mood)
                    onDismiss()
                },
                enabled = worked.isNotBlank() || tomorrow.isNotBlank(),
            ) { Text("Save debrief") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
