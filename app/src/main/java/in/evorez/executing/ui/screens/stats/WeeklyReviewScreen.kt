package `in`.evorez.executing.ui.screens.stats

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.WeekFields

@Composable
fun WeeklyReviewScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    existingReviews: List<ReviewRecordEntity>,
    onBack: () -> Unit,
    onSaveReview: (ReviewRecordEntity) -> Unit,
    onExportPng: suspend (ExecutionReportData) -> Uri,
    onExportPdf: suspend (ExecutionReportData) -> Uri
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    var isMonthlyMode by remember { mutableStateOf(false) }
    val startDate = if (isMonthlyMode) today.withDayOfMonth(1) else today.minusDays(6)
    val periodLabel = if (isMonthlyMode) "${today.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${today.year}" else "Last 7 Days ($startDate – $today)"

    val logsInRange = remember(logs, startDate, today) {
        logs.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(startDate) && !d.isAfter(today)
        }
    }
    val logsByHabit = remember(logs) { logs.groupBy { it.habitId } }

    var scheduledTotal = 0
    var completedTotal = 0
    var missedTotal = 0
    habits.forEach { h ->
        var cursor = startDate
        while (!cursor.isAfter(today)) {
            val log = logsByHabit[h.id]?.firstOrNull { it.dateIso == cursor.toString() }
            when (HabitScheduleEngine.resolveDayState(h, cursor, log, today)) {
                HabitDayState.COMPLETED -> {
                    scheduledTotal++
                    completedTotal++
                }
                HabitDayState.MISSED -> {
                    scheduledTotal++
                    missedTotal++
                }
                HabitDayState.PARTIALLY_COMPLETED, HabitDayState.PENDING -> scheduledTotal++
                else -> Unit
            }
            cursor = cursor.plusDays(1)
        }
    }
    val ratePct = if (scheduledTotal == 0) 0 else (completedTotal * 100) / scheduledTotal

    val focusMins = remember(focusSessions, startDate, today) {
        focusSessions.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(startDate) && !d.isAfter(today)
        }.sumOf { it.elapsedSeconds } / 60
    }

    val rangeTasks = remember(tasks, startDate, today) {
        tasks.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(startDate) && !d.isAfter(today) && it.isTopThree
        }
    }
    val priDone = rangeTasks.count { it.isCompleted }

    val habitRates = remember(habits, logs, today) {
        habits.map { h -> h.name to StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).completionRatePercent }
            .sortedByDescending { it.second }
    }
    val strongest = habitRates.firstOrNull()?.let { "${it.first} (${it.second}%)" } ?: "No data yet"
    val growth = habitRates.lastOrNull()?.let { "${it.first} (${it.second}%)" } ?: "No data yet"

    val weekKey = "${today.year}-W${today.get(WeekFields.ISO.weekOfWeekBasedYear())}"
    val monthKey = "${today.year}-${"%02d".format(today.monthValue)}"
    val activePeriodKey = if (isMonthlyMode) monthKey else weekKey
    val existing = existingReviews.firstOrNull { it.periodKey == activePeriodKey }

    var reflectionText by remember(existing) { mutableStateOf(existing?.reflectionText.orEmpty()) }
    var nextPrioritiesText by remember(existing) { mutableStateOf(existing?.nextPrioritiesText.orEmpty()) }

    // Privacy-first report toggles: private reflection excluded by default
    var includeHabits by remember { mutableStateOf(true) }
    var includeFocus by remember { mutableStateOf(true) }
    var includePriorities by remember { mutableStateOf(true) }
    var includeReflection by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = if (isMonthlyMode) "Monthly Report" else "Weekly Review",
            subtitle = periodLabel,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip("Weekly Review", !isMonthlyMode, { isMonthlyMode = false })
                    ExecutingPillChip("Monthly Report", isMonthlyMode, { isMonthlyMode = true })
                }
            }

            item {
                ExecutingCard(elevated = true) {
                    Text("Execution Summary", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Completion Rate: $ratePct% ($completedTotal / $scheduledTotal scheduled)", color = colors.textPrimary)
                    Text("Missed Habits: $missedTotal", color = colors.textSecondary)
                    Text("Deep Focus Time: $focusMins min", color = colors.textSecondary)
                    Text("Top Priorities Done: $priDone / ${rangeTasks.size}", color = colors.textSecondary)
                    Text("Active Goals: ${goals.size}", color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Strongest Area: $strongest", color = colors.success, style = MaterialTheme.typography.bodySmall)
                    Text("Needs Attention: $growth", color = colors.warning, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                ExecutingCard {
                    Text("Reflection & Next Priorities", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reflectionText,
                        onValueChange = { reflectionText = it },
                        label = { Text("Period Reflection") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nextPrioritiesText,
                        onValueChange = { nextPrioritiesText = it },
                        label = { Text("Next Period Priorities") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveReview(
                                ReviewRecordEntity(
                                    id = existing?.id ?: 0,
                                    periodKey = activePeriodKey,
                                    reviewType = if (isMonthlyMode) "MONTHLY" else "WEEKLY",
                                    summaryJson = "{\"rate\":$ratePct,\"focusMin\":$focusMins}",
                                    reflectionText = reflectionText.trim(),
                                    nextPrioritiesText = nextPrioritiesText.trim(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text("Save Review")
                    }
                }
            }

            item {
                ExecutingCard {
                    Text("Export & Share Report Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = "Generated 100% locally. Private reflection notes are excluded by default.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ToggleRow("Include Habit Stats", includeHabits) { includeHabits = it }
                    ToggleRow("Include Focus Time", includeFocus) { includeFocus = it }
                    ToggleRow("Include Top Priorities", includePriorities) { includePriorities = it }
                    ToggleRow("Include Reflection Notes", includeReflection) { includeReflection = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val reportData = ExecutionReportData(
                                        periodLabel = periodLabel,
                                        habitCompletionPercent = ratePct,
                                        completedHabits = completedTotal,
                                        scheduledHabits = scheduledTotal,
                                        focusMinutes = focusMins,
                                        prioritiesCompleted = priDone,
                                        prioritiesTotal = rangeTasks.size,
                                        strongestArea = strongest,
                                        growthArea = growth,
                                        reflectionSummary = reflectionText,
                                        includeHabits = includeHabits,
                                        includeFocus = includeFocus,
                                        includePriorities = includePriorities,
                                        includeReflection = includeReflection
                                    )
                                    val uri = onExportPng(reportData)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share EXECUTING PNG Report"))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text("Share PNG", color = colors.textPrimary)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val reportData = ExecutionReportData(
                                        periodLabel = periodLabel,
                                        habitCompletionPercent = ratePct,
                                        completedHabits = completedTotal,
                                        scheduledHabits = scheduledTotal,
                                        focusMinutes = focusMins,
                                        prioritiesCompleted = priDone,
                                        prioritiesTotal = rangeTasks.size,
                                        strongestArea = strongest,
                                        growthArea = growth,
                                        reflectionSummary = reflectionText,
                                        includeHabits = includeHabits,
                                        includeFocus = includeFocus,
                                        includePriorities = includePriorities,
                                        includeReflection = includeReflection
                                    )
                                    val uri = onExportPdf(reportData)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share EXECUTING PDF Report"))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                        ) {
                            Text("Share PDF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ExecutingTheme.colors.textPrimary)
        Switch(checked = checked, onCheckedChange = onChanged)
    }
}
