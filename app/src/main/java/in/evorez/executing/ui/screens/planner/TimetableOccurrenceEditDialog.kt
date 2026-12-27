package `in`.evorez.executing.ui.screens.planner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.ResolvedTimetableOccurrence
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
internal fun TimetableOccurrenceEditDialog(
    occurrence: ResolvedTimetableOccurrence,
    onDismiss: () -> Unit,
    onSkipDate: () -> Unit,
    onSaveSingle: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit,
    onSaveFuture: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit
) {
    val colors = ExecutingTheme.colors
    var subject by remember(occurrence) { mutableStateOf(occurrence.subject) }
    var room by remember(occurrence) { mutableStateOf(occurrence.room) }
    var instructor by remember(occurrence) { mutableStateOf(occurrence.instructor) }
    var startMin by remember(occurrence) { mutableStateOf(occurrence.startMinutes) }
    var endMin by remember(occurrence) { mutableStateOf(occurrence.endMinutes) }
    var applyFuture by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Edit Class (${occurrence.dateIso})", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(stringResource(R.string.ui_subject)) },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it.take(40) },
                        label = { Text(stringResource(R.string.ui_room)) },
                        singleLine = true,
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = instructor,
                        onValueChange = { instructor = it.take(60) },
                        label = { Text(stringResource(R.string.ui_instructor)) },
                        singleLine = true,
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { startMin = (startMin - 15).coerceAtLeast(0) }) {
                        Text("-15m (${formatTime12Hour(startMin)})", color = colors.accent)
                    }
                    TextButton(onClick = { endMin = (endMin + 15).coerceAtMost(1440) }) {
                        Text("+15m (${formatTime12Hour(endMin)})", color = colors.accent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (!applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (!applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = false }
                    ) {
                        Text(stringResource(R.string.ui_this_date_only),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = true }
                    ) {
                        Text(stringResource(R.string.ui_this_future),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSubj = subject.trim().ifBlank { occurrence.subject }
                    if (applyFuture) onSaveFuture(cleanSubj, room, instructor, startMin, endMin)
                    else onSaveSingle(cleanSubj, room, instructor, startMin, endMin)
                },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text(stringResource(R.string.ui_save)) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onSkipDate) {
                    Text(stringResource(R.string.ui_skip_date), color = colors.danger)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        }
    )
}

@Composable
internal fun OverviewPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textTertiary)
    }
}

@Composable
internal fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textSecondary)
    }
}
