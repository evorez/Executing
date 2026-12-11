package `in`.evorez.executing.ui.screens.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    settings: AppSettings,
    habits: List<HabitEntity>,
    tasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    sessions: List<FocusSessionEntity>,
    onBack: () -> Unit,
    onStartOrResume: (FocusModeType, FocusSessionPhase, Int, Long?, Long?, Long?, String) -> Unit,
    onPause: () -> Unit,
    onFinish: (completed: Boolean, updateLinkedHabit: Boolean) -> Unit,
    onCancel: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors

    var selectedMode by remember(settings.activeFocusMode) {
        mutableStateOf(runCatching { FocusModeType.valueOf(settings.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO))
    }
    var selectedPhase by remember(settings.activeFocusPhase) {
        mutableStateOf(runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK))
    }
    var customMinutes by remember { mutableIntStateOf(settings.defaultPomodoroWorkMin) }
    var linkedHabitId by remember(settings.activeFocusLinkedHabitId) {
        mutableStateOf(settings.activeFocusLinkedHabitId.takeIf { it > 0 })
    }
    var linkedTaskId by remember(settings.activeFocusLinkedTaskId) {
        mutableStateOf(settings.activeFocusLinkedTaskId.takeIf { it > 0 })
    }
    var linkedGoalId by remember(settings.activeFocusLinkedGoalId) {
        mutableStateOf(settings.activeFocusLinkedGoalId.takeIf { it > 0 })
    }
    var updateLinkedHabitOnComplete by remember { mutableStateOf(true) }

    val plannedSeconds = remember(selectedMode, selectedPhase, customMinutes, settings) {
        when (selectedMode) {
            FocusModeType.STOPWATCH -> 0
            FocusModeType.COUNTDOWN -> customMinutes * 60
            FocusModeType.POMODORO -> when (selectedPhase) {
                FocusSessionPhase.WORK -> settings.defaultPomodoroWorkMin * 60
                FocusSessionPhase.SHORT_BREAK -> settings.defaultShortBreakMin * 60
                FocusSessionPhase.LONG_BREAK -> settings.defaultLongBreakMin * 60
            }
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.activeFocusRunning) {
        while (settings.activeFocusRunning) {
            nowMs = System.currentTimeMillis()
            val elapsed = FocusTimerEngine.computeElapsedMillis(
                isRunning = true,
                startEpochMs = settings.activeFocusStartEpochMs,
                accumulatedMs = settings.activeFocusAccumulatedMs,
                nowEpochMs = nowMs
            )
            if (FocusTimerEngine.isCountdownFinished(selectedMode, settings.activeFocusPlannedSeconds, elapsed)) {
                onFinish(true, updateLinkedHabitOnComplete)
                break
            }
            delay(250L)
        }
    }

    val elapsedMs = FocusTimerEngine.computeElapsedMillis(
        isRunning = settings.activeFocusRunning,
        startEpochMs = settings.activeFocusStartEpochMs,
        accumulatedMs = settings.activeFocusAccumulatedMs,
        nowEpochMs = nowMs
    )
    val hasActiveSession = settings.activeFocusRunning || settings.activeFocusAccumulatedMs > 0L
    val effectivePlanned = if (hasActiveSession) settings.activeFocusPlannedSeconds else plannedSeconds
    val displaySeconds = FocusTimerEngine.computeRemainingSeconds(selectedMode, effectivePlanned, elapsedMs)
    val ringProgress = if (selectedMode == FocusModeType.STOPWATCH || effectivePlanned <= 0) {
        ((elapsedMs / 1000L) % 60L) / 60f
    } else {
        ((elapsedMs / 1000f) / effectivePlanned).coerceIn(0f, 1f)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Focus Mode",
            subtitle = "Distraction-free deep execution",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasActiveSession) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocusModeType.entries.forEach { mode ->
                            ExecutingPillChip(
                                label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode }
                            )
                        }
                    }
                }

                if (selectedMode == FocusModeType.POMODORO) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExecutingPillChip("Work (${settings.defaultPomodoroWorkMin}m)", selectedPhase == FocusSessionPhase.WORK, { selectedPhase = FocusSessionPhase.WORK })
                            ExecutingPillChip("Short Break (${settings.defaultShortBreakMin}m)", selectedPhase == FocusSessionPhase.SHORT_BREAK, { selectedPhase = FocusSessionPhase.SHORT_BREAK })
                            ExecutingPillChip("Long Break (${settings.defaultLongBreakMin}m)", selectedPhase == FocusSessionPhase.LONG_BREAK, { selectedPhase = FocusSessionPhase.LONG_BREAK })
                        }
                    }
                } else if (selectedMode == FocusModeType.COUNTDOWN) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45, 60, 90).forEach { mins ->
                                ExecutingPillChip("${mins}m", customMinutes == mins, { customMinutes = mins })
                            }
                        }
                    }
                }
            }

            item {
                ExecutingCard(elevated = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(210.dp)) {
                                val stroke = 10.dp.toPx()
                                drawArc(
                                    color = colors.surfaceMuted,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = colors.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ringProgress,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = FocusTimerEngine.formatMmSs(displaySeconds),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (settings.activeFocusRunning) "Active" else if (hasActiveSession) "Paused" else selectedPhase.name.lowercase().replace('_', ' '),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (settings.activeFocusRunning) {
                                Button(
                                    onClick = onPause,
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pause")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val label = habits.firstOrNull { it.id == linkedHabitId }?.name
                                            ?: tasks.firstOrNull { it.id == linkedTaskId }?.title
                                            ?: "Deep Focus"
                                        onStartOrResume(
                                            selectedMode,
                                            selectedPhase,
                                            effectivePlanned,
                                            linkedHabitId,
                                            linkedTaskId,
                                            linkedGoalId,
                                            label
                                        )
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (hasActiveSession) "Resume" else "Start")
                                }
                            }

                            if (hasActiveSession) {
                                OutlinedButton(
                                    onClick = { onFinish(false, updateLinkedHabitOnComplete) },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Finish & Save", color = colors.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = onCancel,
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Cancel", color = colors.danger)
                                }
                            }
                        }
                    }
                }
            }

            if (!hasActiveSession) {
                item {
                    ExecutingCard {
                        Text("Link Session (optional)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (habits.isNotEmpty()) {
                            Text("Habit", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExecutingPillChip("None", linkedHabitId == null, { linkedHabitId = null })
                                habits.take(6).forEach { h ->
                                    ExecutingPillChip(h.name, linkedHabitId == h.id, { linkedHabitId = h.id })
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (goals.isNotEmpty()) {
                            Text("Goal", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExecutingPillChip("None", linkedGoalId == null, { linkedGoalId = null })
                                goals.take(4).forEach { g ->
                                    ExecutingPillChip(g.goal.title, linkedGoalId == g.goal.id, { linkedGoalId = g.goal.id })
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Update linked habit on finish", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Switch(checked = updateLinkedHabitOnComplete, onCheckedChange = { updateLinkedHabitOnComplete = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Completion sound", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Switch(
                                checked = settings.focusSoundEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(focusSoundEnabled = v) } }
                            )
                        }
                    }
                }
            }

            item {
                Text("Recent Focus History", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
            }
            if (sessions.isEmpty()) {
                item {
                    ExecutingCard {
                        Text("Completed focus sessions will appear here.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            } else {
                items(sessions.take(10), key = { it.id }) { s ->
                    ExecutingCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(s.label.ifBlank { s.mode.name }, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("${s.dateIso} · ${s.phase.name.lowercase().replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                            Text(
                                text = "${(s.elapsedSeconds / 60).coerceAtLeast(1)} min",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }
    }
}
