package com.evorez.executing.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutingTimePickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    title: String = "Select Time",
    is24Hour: Boolean = false
) {
    val colors = ExecutingTheme.colors
    val safeMinutes = initialMinutes.coerceIn(0, 23 * 60 + 59)
    val pickerState = rememberTimePickerState(
        initialHour = (safeMinutes / 60).coerceIn(0, 23),
        initialMinute = (safeMinutes % 60).coerceIn(0, 59),
        is24Hour = is24Hour
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(title, color = colors.textPrimary) },
        text = {
            TimePicker(
                state = pickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = colors.surface,
                    clockDialSelectedContentColor = colors.onAccent,
                    clockDialUnselectedContentColor = colors.textPrimary,
                    selectorColor = colors.accent,
                    containerColor = colors.surfaceElevated,
                    periodSelectorBorderColor = colors.border,
                    periodSelectorSelectedContainerColor = colors.accentSoft,
                    periodSelectorUnselectedContainerColor = colors.surface,
                    periodSelectorSelectedContentColor = colors.accent,
                    periodSelectorUnselectedContentColor = colors.textSecondary,
                    timeSelectorSelectedContainerColor = colors.accentSoft,
                    timeSelectorUnselectedContainerColor = colors.surface,
                    timeSelectorSelectedContentColor = colors.accent,
                    timeSelectorUnselectedContentColor = colors.textPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Set")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
