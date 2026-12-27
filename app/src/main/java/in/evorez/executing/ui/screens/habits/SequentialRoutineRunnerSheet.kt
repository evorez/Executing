package `in`.evorez.executing.ui.screens.habits

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SequentialRoutineRunnerSheet(
    routine: RoutineWithHabits,
    logsToday: Map<Long, HabitLogEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onFocusStep: (HabitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var stepIndex by remember { mutableIntStateOf(0) }
    val habits = routine.habits
    val current = habits.getOrNull(stepIndex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(routine.routine.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.accent)
            if (current == null) {
                Text(stringResource(R.string.ui_routine_complete_2), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text(stringResource(R.string.a11y_done)) }
            } else {
                val isDone = logsToday[current.id]?.state == HabitDayState.COMPLETED
                Text("Step ${stepIndex + 1} of ${habits.size}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(current.name, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                if (current.description.isNotBlank()) {
                    Text(current.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (!isDone) onToggleHabit(current)
                            if (stepIndex < habits.lastIndex) stepIndex++ else onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(if (isDone) "Next" else "Complete & Next")
                    }
                    OutlinedButton(
                        onClick = { onFocusStep(current) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = stringResource(R.string.a11y_focus_step), tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { if (stepIndex < habits.lastIndex) stepIndex++ else onDismiss() },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(stringResource(R.string.ui_skip_step), color = colors.textSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
