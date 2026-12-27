package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.LinkConflictSummary
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun TrackerLinkConflictDialog(
    habitName: String,
    trackerName: String,
    conflict: LinkConflictSummary,
    onSelectStrategy: (LinkResolutionStrategy) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val habitDisplay = conflict.habitValue?.let {
        LinkedTrackerEngine.formatQuantity(it, conflict.habitUnit)
    } ?: "No record"
    val trackerDisplay = conflict.trackerValue?.let {
        LinkedTrackerEngine.formatQuantity(it, conflict.trackerUnit)
    } ?: "No record"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = {
            Text(stringResource(R.string.ui_sync_existing_records), color = colors.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Linking \"$habitName\" with \"$trackerName\" keeps one authoritative log for ${conflict.dateIso}. Choose which existing value to keep:",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    color = colors.surfaceRecessed,
                    border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Habit ($habitName)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(habitDisplay, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tracker ($trackerName)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(trackerDisplay, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                ConflictChoiceButton(
                    title = "Keep Tracker Value",
                    subtitle = trackerDisplay,
                    onClick = { onSelectStrategy(LinkResolutionStrategy.KEEP_TRACKER_VALUE) }
                )
                ConflictChoiceButton(
                    title = "Keep Habit Value",
                    subtitle = habitDisplay,
                    onClick = { onSelectStrategy(LinkResolutionStrategy.KEEP_HABIT_VALUE) }
                )
                ConflictChoiceButton(
                    title = "Keep Higher Value",
                    subtitle = "Preserves whichever recorded value is greater",
                    onClick = { onSelectStrategy(LinkResolutionStrategy.USE_HIGHER_VALUE) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun ConflictChoiceButton(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.sm),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}
