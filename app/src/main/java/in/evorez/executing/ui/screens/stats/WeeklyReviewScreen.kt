package `in`.evorez.executing.ui.screens.stats

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.time.DateLabels
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.theme.ExecutingBorders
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
    val today = rememberCurrentLocalDate()

    var isMonthlyMode by remember { mutableStateOf(false) }
    val startDate = if (isMonthlyMode) today.withDayOfMonth(1) else today.minusDays(6)
    val periodLabel = if (isMonthlyMode) DateLabels.monthYear(today) else "Last 7 Days ($startDate – $today)"

    val logsByHabit = remember(logs) { logs.groupBy { it.habitId } }

    val unifiedStats = remember(habits, logs, tasks, startDate, today) {
        ExecutionStatsCalculator.computeStats(
            habits = habits,
            logs = logs,
            startDate = startDate,
            endDate = today,
            tasks = tasks,
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = ExecutionScoreWeights(),
            today = today
        )
    }
    val periodScore = unifiedStats.periodScore
    val scheduledTotal = unifiedStats.completionSummary.scheduledCount
    val completedTotal = unifiedStats.completionSummary.completedCount
    val missedTotal = remember(habits, logsByHabit, startDate, today) {
        var missed = 0
        habits.forEach { h ->
            var cursor = startDate
            while (!cursor.isAfter(today)) {
                val log = logsByHabit[h.id]?.firstOrNull { it.dateIso == cursor.toString() }
                if ((!h.isArchived || log != null) &&
                    HabitScheduleEngine.resolveDayState(h, cursor, log, today) == HabitDayState.MISSED
                ) {
                    missed++
                }
                cursor = cursor.plusDays(1)
            }
        }
        missed
    }
    val ratePct: Int? = unifiedStats.completionSummary.ratePercent

    val focusMins = remember(focusSessions, startDate, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, startDate, today).totalMinutes
    }

    val rangeTasks = remember(tasks, startDate, today) {
        tasks.filter {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
            d != null && !d.isBefore(startDate) && !d.isAfter(today) && it.isTopThree
        }
    }
    val priDone = rangeTasks.count { it.isCompleted }

    val habitRates = remember(habits, logsByHabit, startDate, today) {
        habits.mapNotNull { h ->
            val hLogs = logsByHabit[h.id].orEmpty()
            val summary = ExecutionStatsCalculator.summarizeRange(
                habits = listOf(h),
                logs = hLogs,
                startDate = startDate,
                endDate = today,
                today = today,
                includePendingAsScheduled = true
            )
            summary.ratePercent?.let { rate -> h.name to rate }
        }.sortedByDescending { it.second }
    }
    val strongest = habitRates.firstOrNull()?.let { "${it.first} (${it.second}%)" } ?: "No data yet"
    val needsAttention = habitRates.filter { it.second < 100 }.lastOrNull()?.let { "${it.first} (${it.second}%)" }

    val weekKey = "${today.year}-W${today.get(WeekFields.ISO.weekOfWeekBasedYear())}"
    val monthKey = "${today.year}-${"%02d".format(today.monthValue)}"
    val activePeriodKey = if (isMonthlyMode) monthKey else weekKey
    val existing = existingReviews.firstOrNull { it.periodKey == activePeriodKey }

    var reflectionText by remember(existing) { mutableStateOf(existing?.reflectionText.orEmpty()) }
    var nextPrioritiesText by remember(existing) { mutableStateOf(existing?.nextPrioritiesText.orEmpty()) }

    var includeHabits by remember { mutableStateOf(true) }
    var includeFocus by remember { mutableStateOf(true) }
    var includePriorities by remember { mutableStateOf(true) }
    var includeReflection by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = if (isMonthlyMode) "Monthly Report" else "Weekly Review",
            subtitle = periodLabel,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip("Weekly Review", !isMonthlyMode, { isMonthlyMode = false })
                    ExecutingPillChip("Monthly Report", isMonthlyMode, { isMonthlyMode = true })
                }
            }

            item {
                ExecutingCard(elevated = true) {
                    Text(stringResource(R.string.ui_execution_summary), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = (ratePct ?: 0) / 100f,
                            centerLabel = ratePct?.let { "$it%" } ?: "—",
                            centerSubLabel = if (ratePct == null) "No data" else "Rate",
                            size = 96.dp
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReviewStat("DONE", "$completedTotal/$scheduledTotal")
                            Box(modifier = Modifier.width(ExecutingBorders.hairline).height(26.dp).background(colors.borderSubtle))
                            ReviewStat("FOCUS", "${focusMins}m")
                            Box(modifier = Modifier.width(ExecutingBorders.hairline).height(26.dp).background(colors.borderSubtle))
                            ReviewStat("TOP 3", "$priDone/${rangeTasks.size}")
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(
                        text = "Task + Priority Score: ${periodScore.totalScore?.let { "$it/100" } ?: "—"} · Strongest: $strongest",
                        color = colors.success,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val attentionSummary = when {
                        habitRates.isEmpty() -> "No tasks logged"
                        needsAttention != null -> "Needs attention: $needsAttention"
                        else -> "All tasks on track (100%)"
                    }
                    Text("$attentionSummary · Missed: $missedTotal · Goals: ${goals.size}", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_reflection_next_priorities), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reflectionText,
                        onValueChange = { reflectionText = it },
                        label = { Text(stringResource(R.string.ui_period_reflection)) },
                        minLines = 3,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nextPrioritiesText,
                        onValueChange = { nextPrioritiesText = it },
                        label = { Text(stringResource(R.string.ui_next_period_priorities)) },
                        minLines = 2,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSaveReview(
                                ReviewRecordEntity(
                                    id = existing?.id ?: 0,
                                    periodKey = activePeriodKey,
                                    reviewType = if (isMonthlyMode) "MONTHLY" else "WEEKLY",
                                    summaryJson = "{\"rate\":${ratePct ?: 0},\"focusMin\":$focusMins}",
                                    reflectionText = reflectionText.trim(),
                                    nextPrioritiesText = nextPrioritiesText.trim(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                    ) {
                        Text(stringResource(R.string.ui_save_review))
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_export_share_report), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(R.string.ui_generated_locally_private_reflection_notes_stay_excluded),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Live Report Card Preview
                    ExecutingCard(recessed = true, customPadding = PaddingValues(12.dp)) {
                        Text(
                            text = executingWordmark("EVOREZ LABS · EXECUTING REPORT", baseColor = colors.accent),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(periodLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        val previewItems = buildList {
                            if (includeHabits) add("Tasks ${ratePct?.let { "$it%" } ?: "No data"}")
                            if (includeFocus) add("Focus ${focusMins}m")
                            if (includePriorities) add("Priorities $priDone/${rangeTasks.size}")
                            if (includeReflection && reflectionText.isNotBlank()) add("Reflection included")
                        }
                        Text(
                            text = if (previewItems.isEmpty()) "Select at least one section below." else previewItems.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    ToggleRow("Include Task Stats", includeHabits) { includeHabits = it }
                    ToggleRow("Include Focus Time", includeFocus) { includeFocus = it }
                    ToggleRow("Include Top Priorities", includePriorities) { includePriorities = it }
                    ToggleRow("Include Reflection Notes", includeReflection) { includeReflection = it }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (exportError != null) {
                        Text(
                            text = exportError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    exportError = null
                                    runCatching {
                                        val reportData = ExecutionReportData(
                                            periodLabel = periodLabel,
                                            habitCompletionPercent = ratePct ?: 0,
                                            completedHabits = completedTotal,
                                            scheduledHabits = scheduledTotal,
                                            focusMinutes = focusMins,
                                            prioritiesCompleted = priDone,
                                            prioritiesTotal = rangeTasks.size,
                                            strongestArea = strongest,
                                            growthArea = needsAttention ?: "All tasks on track",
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
                                            clipData = ClipData.newRawUri("Executing PNG Report", uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val chooser = Intent.createChooser(share, "Share EXECUTING PNG Report").apply {
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        context.startActivity(chooser)
                                    }.onFailure { err ->
                                        AppLockManager.clearSuppressRelock()
                                        exportError = "PNG export failed: ${err.localizedMessage ?: "Unable to share"}"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text(stringResource(R.string.ui_share_png), color = colors.textPrimary)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    exportError = null
                                    runCatching {
                                        val reportData = ExecutionReportData(
                                            periodLabel = periodLabel,
                                            habitCompletionPercent = ratePct ?: 0,
                                            completedHabits = completedTotal,
                                            scheduledHabits = scheduledTotal,
                                            focusMinutes = focusMins,
                                            prioritiesCompleted = priDone,
                                            prioritiesTotal = rangeTasks.size,
                                            strongestArea = strongest,
                                            growthArea = needsAttention ?: "All tasks on track",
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
                                            clipData = ClipData.newRawUri("Executing PDF Report", uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val chooser = Intent.createChooser(share, "Share EXECUTING PDF Report").apply {
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        context.startActivity(chooser)
                                    }.onFailure { err ->
                                        AppLockManager.clearSuppressRelock()
                                        exportError = "PDF export failed: ${err.localizedMessage ?: "Unable to share"}"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                        ) {
                            Text(stringResource(R.string.ui_share_pdf))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewStat(label: String, value: String) {
    val colors = ExecutingTheme.colors
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
