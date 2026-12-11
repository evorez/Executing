package `in`.evorez.executing.ui.screens.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@Composable
fun DailyDebriefScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    entries: List<JournalEntryEntity>,
    onBack: () -> Unit,
    onSaveDebrief: (String, String, String, String, String, Int?, () -> Unit) -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }

    val scheduled = remember(habits, today) { habits.filter { HabitScheduleEngine.isScheduledOn(it, today) } }
    val logsToday = remember(logs, todayIso) { logs.filter { it.dateIso == todayIso }.associateBy { it.habitId } }
    val completed = scheduled.count { logsToday[it.id]?.state == HabitDayState.COMPLETED }

    var wentWell by remember { mutableStateOf("") }
    var struggled by remember { mutableStateOf("") }
    var learned by remember { mutableStateOf("") }
    var improveTomorrow by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Int?>(null) }

    val pastDebriefs = remember(entries) { entries.filter { it.isDailyDebrief } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Daily Debrief",
            subtitle = "2-minute evening reflection · $todayIso",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text("Today's Actual Progress", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$completed of ${scheduled.size} scheduled habits completed today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }

            item {
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = wentWell,
                            onValueChange = { wentWell = it },
                            label = { Text("What went well today?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = struggled,
                            onValueChange = { struggled = it },
                            label = { Text("What did I struggle with?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = learned,
                            onValueChange = { learned = it },
                            label = { Text("What did I learn?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = improveTomorrow,
                            onValueChange = { improveTomorrow = it },
                            label = { Text("What will I improve tomorrow?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Evening Mood (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..5).forEach { m ->
                                ExecutingPillChip("$m / 5", mood == m, { mood = if (mood == m) null else m })
                            }
                        }
                        Button(
                            onClick = {
                                onSaveDebrief(todayIso, wentWell, struggled, learned, improveTomorrow, mood, onBack)
                            },
                            enabled = wentWell.isNotBlank() || struggled.isNotBlank() || learned.isNotBlank() || improveTomorrow.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                        ) {
                            Text("Save Debrief to Journal")
                        }
                    }
                }
            }

            if (pastDebriefs.isNotEmpty()) {
                item {
                    Text("Past Debriefs", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                }
                items(pastDebriefs.take(10), key = { it.id }) { d ->
                    ExecutingCard {
                        Text(d.dateIso, style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(d.content, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}
