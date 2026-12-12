package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.ui.components.Chip
import Com.Evorez.executing.ui.components.EvoButton
import Com.Evorez.executing.ui.components.EvoSheetDialog
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.delay

/**
 * FOCUS-01: one local timer, no account and no network. The session length is a choice, the
 * countdown is a plain second tick, and completion is reported to the caller exactly once.
 * Today's total is shown so the day's focus is visible without a dashboard of its own.
 */
@Composable
fun FocusSheet(
    todayFocusMinutes: Int,
    todaySessions: Int,
    targetLabel: String,
    onDismiss: () -> Unit,
    onComplete: (minutes: Int) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val durations = listOf(15, 25, 45)
    var durationMinutes by rememberSaveable { mutableIntStateOf(25) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(durationMinutes * 60) }
    var running by rememberSaveable { mutableStateOf(false) }
    var completed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(running, remainingSeconds) {
        if (!running) return@LaunchedEffect
        if (remainingSeconds <= 0) {
            running = false
            completed = true
            onComplete(durationMinutes)
            return@LaunchedEffect
        }
        delay(1_000L)
        remainingSeconds -= 1
    }

    EvoSheetDialog(
        onDismissRequest = onDismiss,
        title = { Text("Focus") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    targetLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    durations.forEach { minutes ->
                        Chip(
                            text = "$minutes min",
                            selected = durationMinutes == minutes,
                            onClick = {
                                durationMinutes = minutes
                                remainingSeconds = minutes * 60
                                running = false
                                completed = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "${(remainingSeconds / 60).toString().padStart(2, '0')}:" +
                        "${(remainingSeconds % 60).toString().padStart(2, '0')}",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (completed) tokens.success else tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (completed) {
                        "Session complete."
                    } else {
                        "One thing at a time. The timer never leaves this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvoButton(
                        text = if (running) "Pause" else if (completed) "Done" else "Start",
                        onClick = {
                            if (completed) {
                                onDismiss()
                            } else {
                                running = !running
                            }
                        },
                        primary = true,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                    TextButton(
                        onClick = {
                            running = false
                            completed = false
                            remainingSeconds = durationMinutes * 60
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Reset") }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Today: $todayFocusMinutes focused min · $todaySessions session" +
                        if (todaySessions == 1) "" else "s",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Finishing a session marks the focused block complete.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

internal fun formatFocusClock(totalSeconds: Int): String =
    "${(totalSeconds / 60).toString().padStart(2, '0')}:" +
        "${(totalSeconds % 60).toString().padStart(2, '0')}"
