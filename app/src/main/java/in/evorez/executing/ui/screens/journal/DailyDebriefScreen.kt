package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.theme.ExecutingRadii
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
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }

    val todaySummary = remember(habits, logs, today) {
        AnalyticsCalculator.completionSummaryForRange(habits, logs, today, today, today)
    }
    val completed = todaySummary.completedCount
    val scheduledCount = todaySummary.scheduledCount

    var wentWell by remember { mutableStateOf("") }
    var struggled by remember { mutableStateOf("") }
    var learned by remember { mutableStateOf("") }
    var improveTomorrow by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Int?>(null) }

    val pastDebriefs = remember(entries) { entries.filter { it.isDailyDebrief } }

    val bottomClearance = LocalExecutingBottomClearance.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Daily Debrief",
            subtitle = "Evening close · ${formatFriendlyDateWithDay(today, today)}",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val phase4Actions = LocalPhase4Actions.current
                ExecutingCard(elevated = true) {
                    Text(stringResource(R.string.ui_today_s_actual_execution), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$completed of $scheduledCount scheduled tasks completed",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary
                    )
                    if (phase4Actions != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        androidx.compose.material3.OutlinedButton(
                            onClick = { phase4Actions.openDayClosing() },
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.ui_open_day_closing_tomorrow_top_3), color = colors.accent)
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = wentWell,
                            onValueChange = { wentWell = it },
                            label = { Text(stringResource(R.string.ui_what_went_well_today)) },
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = struggled,
                            onValueChange = { struggled = it },
                            label = { Text(stringResource(R.string.ui_what_created_friction)) },
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = learned,
                            onValueChange = { learned = it },
                            label = { Text(stringResource(R.string.ui_what_did_you_learn)) },
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = improveTomorrow,
                            onValueChange = { improveTomorrow = it },
                            label = { Text(stringResource(R.string.ui_one_adjustment_for_tomorrow)) },
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(stringResource(R.string.ui_evening_mood_optional), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MoodEmojis.entries.forEach { (m, emoji) ->
                                ExecutingPillChip(emoji, mood == m, { mood = if (mood == m) null else m })
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onSaveDebrief(todayIso, wentWell, struggled, learned, improveTomorrow, mood, onBack)
                            },
                            enabled = wentWell.isNotBlank() || struggled.isNotBlank() || learned.isNotBlank() || improveTomorrow.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                        ) {
                            Text(stringResource(R.string.ui_save_debrief_to_journal))
                        }
                    }
                }
            }

            if (pastDebriefs.isNotEmpty()) {
                item {
                    SectionHeader("Past Debriefs")
                }
                items(pastDebriefs.take(10), key = { it.id }) { d ->
                    ExecutingCard(recessed = true) {
                        Text(d.dateIso, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(d.content, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}
