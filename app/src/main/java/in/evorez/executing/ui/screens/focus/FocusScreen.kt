package `in`.evorez.executing.ui.screens.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private data class FocusCompletionSummary(
    val actualDurationSec: Int,
    val mode: FocusModeType,
    val phase: FocusSessionPhase,
    val linkedLabel: String,
    val hasLinkedHabit: Boolean,
    val completedNaturally: Boolean,
    val linkedHabitUpdated: Boolean,
    val savedToHistory: Boolean
)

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
    var customMinutes by remember(
        settings.activeFocusPlannedSeconds,
        settings.activeFocusRunning,
        settings.activeFocusAccumulatedMs,
        settings.activeFocusLinkedHabitId,
        settings.activeFocusLinkedTaskId,
        settings.activeFocusLinkedGoalId,
        settings.defaultPomodoroWorkMin
    ) {
        val hasSessionOrLink = settings.activeFocusRunning ||
            settings.activeFocusAccumulatedMs > 0L ||
            settings.activeFocusLinkedHabitId > 0L ||
            settings.activeFocusLinkedTaskId > 0L ||
            settings.activeFocusLinkedGoalId > 0L
        val prefilledMin = (settings.activeFocusPlannedSeconds / 60).coerceIn(1, 180)
        val initialMin = if (hasSessionOrLink && settings.activeFocusPlannedSeconds > 0) {
            prefilledMin
        } else {
            settings.defaultPomodoroWorkMin
        }
        mutableIntStateOf(initialMin)
    }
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
    var showRecentSessions by rememberSaveable { mutableStateOf(false) }
    var completionSummary by remember { mutableStateOf<FocusCompletionSummary?>(null) }

    val plannedSeconds = remember(selectedMode, selectedPhase, customMinutes, settings) {
        when (selectedMode) {
            FocusModeType.STOPWATCH -> 0
            FocusModeType.COUNTDOWN -> customMinutes * 60
            FocusModeType.POMODORO -> when (selectedPhase) {
                FocusSessionPhase.WORK -> customMinutes * 60
                FocusSessionPhase.SHORT_BREAK -> settings.defaultShortBreakMin * 60
                FocusSessionPhase.LONG_BREAK -> settings.defaultLongBreakMin * 60
            }
        }
    }

    val activeTargetLabel = remember(linkedHabitId, linkedTaskId, linkedGoalId, habits, tasks, goals, settings.activeFocusLabel) {
        habits.firstOrNull { it.id == linkedHabitId }?.name
            ?: tasks.firstOrNull { it.id == linkedTaskId }?.title
            ?: goals.firstOrNull { it.goal.id == linkedGoalId }?.goal?.title
            ?: settings.activeFocusLabel.trim().takeIf { it.isNotEmpty() }
            ?: "Deep Execution"
    }

    val finishAndSummarize: (Boolean, Long) -> Unit = { naturallyCompleted, elapsedMillis ->
        val elapsedSec = (elapsedMillis / 1000L).toInt()
        val saved = elapsedSec >= 10 || naturallyCompleted
        val habitUpdated = saved && updateLinkedHabitOnComplete && linkedHabitId != null && selectedPhase == FocusSessionPhase.WORK
        completionSummary = FocusCompletionSummary(
            actualDurationSec = elapsedSec,
            mode = selectedMode,
            phase = selectedPhase,
            linkedLabel = activeTargetLabel,
            hasLinkedHabit = linkedHabitId != null || linkedTaskId != null || linkedGoalId != null,
            completedNaturally = naturallyCompleted,
            linkedHabitUpdated = habitUpdated,
            savedToHistory = saved
        )
        onFinish(naturallyCompleted, updateLinkedHabitOnComplete)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var autoFinishDispatchedForEpoch by remember(settings.activeFocusSessionAnchorMs, settings.activeFocusStartEpochMs) {
        mutableStateOf(false)
    }
    LaunchedEffect(lifecycleOwner, settings.activeFocusRunning, settings.activeFocusStartEpochMs) {
        if (!settings.activeFocusRunning) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (settings.activeFocusRunning) {
                nowMs = System.currentTimeMillis()
                val elapsed = FocusTimerEngine.computeElapsedMillis(
                    isRunning = true,
                    startEpochMs = settings.activeFocusStartEpochMs,
                    accumulatedMs = settings.activeFocusAccumulatedMs,
                    nowEpochMs = nowMs
                )
                if (FocusTimerEngine.isCountdownFinished(selectedMode, settings.activeFocusPlannedSeconds, elapsed)) {
                    if (!autoFinishDispatchedForEpoch) {
                        autoFinishDispatchedForEpoch = true
                        finishAndSummarize(true, elapsed)
                    }
                    break
                }
                delay(333L)
            }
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

    val resolved = ExecutingTheme.resolved
    val isNeonOverdrive = settings.appEdition == AppEdition.NEON
    val neonGlowBrush = remember(colors.isDark, colors.accent, resolved.liteMode, resolved.illustrationsEnabled, isNeonOverdrive) {
        if (!isNeonOverdrive || resolved.liteMode || !resolved.illustrationsEnabled) null
        else Brush.verticalGradient(
            listOf(
                colors.accent.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                Color.Transparent,
                Color(0xFFFF00B8).copy(alpha = if (colors.isDark) 0.08f else 0.04f)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(if (neonGlowBrush != null) Modifier.background(neonGlowBrush) else Modifier)
    ) {
        ExecutingTopBar(
            title = "Focus Studio",
            subtitle = when {
                settings.activeFocusRunning -> "Active session · ${selectedPhase.name.lowercase().replace('_', ' ')}"
                hasActiveSession -> "Session paused"
                completionSummary != null -> "Session complete"
                else -> "Distraction-free environment"
            },
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasActiveSession && completionSummary != null) {
                val summary = completionSummary!!
                item(key = "completion_summary") {
                    ExecutingCard(elevated = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (summary.completedNaturally) "Session Completed" else "Session Ended",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${summary.mode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${summary.phase.name.lowercase().replace('_', ' ')}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = FocusTimerEngine.formatMmSs(summary.actualDurationSec),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Actual focus time (${(summary.actualDurationSec / 60).coerceAtLeast(1)} min)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )

                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 14.dp))

                            SummaryRow("Linked activity", summary.linkedLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryRow(
                                "Status",
                                when {
                                    summary.completedNaturally -> "Completed"
                                    summary.savedToHistory -> "Saved early"
                                    else -> "Under 10s (not logged)"
                                }
                            )
                            if (summary.hasLinkedHabit) {
                                Spacer(modifier = Modifier.height(6.dp))
                                SummaryRow(
                                    "Linked progress",
                                    if (summary.linkedHabitUpdated) "Updated automatically" else "Not modified"
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            if (summary.mode == FocusModeType.POMODORO && summary.phase == FocusSessionPhase.WORK) {
                                OutlinedButton(
                                    onClick = {
                                        completionSummary = null
                                        selectedPhase = FocusSessionPhase.SHORT_BREAK
                                        onStartOrResume(
                                            FocusModeType.POMODORO,
                                            FocusSessionPhase.SHORT_BREAK,
                                            settings.defaultShortBreakMin * 60,
                                            linkedHabitId,
                                            linkedTaskId,
                                            linkedGoalId,
                                            "Short Break"
                                        )
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Coffee, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Short Break (${settings.defaultShortBreakMin}m)", color = colors.accent)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Button(
                                onClick = { completionSummary = null },
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.textPrimary,
                                    contentColor = colors.background
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Return to Focus Studio")
                            }
                        }
                    }
                }
            } else {
                if (!hasActiveSession) {
                    item(key = "mode_selector") {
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
                        item(key = "pomodoro_phases") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExecutingPillChip("Work (${customMinutes}m)", selectedPhase == FocusSessionPhase.WORK, { selectedPhase = FocusSessionPhase.WORK })
                                    ExecutingPillChip("Short Break (${settings.defaultShortBreakMin}m)", selectedPhase == FocusSessionPhase.SHORT_BREAK, { selectedPhase = FocusSessionPhase.SHORT_BREAK })
                                    ExecutingPillChip("Long Break (${settings.defaultLongBreakMin}m)", selectedPhase == FocusSessionPhase.LONG_BREAK, { selectedPhase = FocusSessionPhase.LONG_BREAK })
                                }
                                if (selectedPhase == FocusSessionPhase.WORK) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(15, 25, 45, 60).forEach { mins ->
                                            ExecutingPillChip("${mins}m", customMinutes == mins, { customMinutes = mins })
                                        }
                                    }
                                }
                            }
                        }
                    } else if (selectedMode == FocusModeType.COUNTDOWN) {
                        item(key = "countdown_durations") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45, 60).forEach { mins ->
                                    ExecutingPillChip("${mins}m", customMinutes == mins, { customMinutes = mins })
                                }
                            }
                        }
                    }
                }

                item(key = "precision_dial") {
                    ExecutingCard(elevated = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = if (hasActiveSession) 24.dp else 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (hasActiveSession) {
                                Text(
                                    text = "${selectedMode.name} · ${selectedPhase.name.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = activeTargetLabel,
                                style = if (hasActiveSession) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
                                color = if (hasActiveSession) colors.textPrimary else colors.textTertiary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            val dialSize = if (hasActiveSession) 264.dp else 246.dp
                            Box(modifier = Modifier.size(dialSize), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(dialSize)) {
                                    val stroke = 8.dp.toPx()
                                    val inset = stroke / 2f + 10.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                    val topLeft = Offset(inset, inset)

                                    // 60 precision radial dial ticks
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    val outerR = size.minDimension / 2f
                                    for (i in 0 until 60) {
                                        val isMajor = i % 5 == 0
                                        val innerR = outerR - if (isMajor) 5.dp.toPx() else 2.5.dp.toPx()
                                        val rad = Math.toRadians((i * 6.0) - 90.0)
                                        val cosA = cos(rad).toFloat()
                                        val sinA = sin(rad).toFloat()
                                        drawLine(
                                            color = colors.textTertiary.copy(alpha = if (isMajor) 0.45f else 0.16f),
                                            start = Offset(c.x + innerR * cosA, c.y + innerR * sinA),
                                            end = Offset(c.x + outerR * cosA, c.y + outerR * sinA),
                                            strokeWidth = if (isMajor) 1.3.dp.toPx() else 0.75.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }

                                    drawArc(
                                        color = colors.surfaceMuted,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                    if (ringProgress > 0.002f) {
                                        if (!resolved.liteMode) {
                                            drawArc(
                                                color = colors.accent.copy(alpha = 0.16f),
                                                startAngle = -90f,
                                                sweepAngle = 360f * ringProgress,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(stroke * 2f, cap = StrokeCap.Round)
                                            )
                                        }
                                        drawArc(
                                            brush = if (isNeonOverdrive) {
                                                Brush.sweepGradient(
                                                    0f to colors.accent,
                                                    0.5f to Color(0xFF8B35FF),
                                                    0.85f to Color(0xFFFF00B8),
                                                    1f to colors.accent
                                                )
                                            } else {
                                                Brush.sweepGradient(
                                                    0f to colors.accent.copy(alpha = 0.85f),
                                                    1f to colors.accent
                                                )
                                            },
                                            startAngle = -90f,
                                            sweepAngle = 360f * ringProgress,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = FocusTimerEngine.formatMmSs(displaySeconds),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = when {
                                            settings.activeFocusRunning -> "ACTIVE"
                                            hasActiveSession -> "PAUSED"
                                            else -> selectedPhase.name.replace('_', ' ')
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (settings.activeFocusRunning) colors.accent else colors.textTertiary
                                    )
                                }
                            }

                            if (hasActiveSession && selectedMode != FocusModeType.STOPWATCH && effectivePlanned > 0) {
                                Spacer(modifier = Modifier.height(14.dp))
                                LinearProgressIndicator(
                                    progress = { ringProgress },
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(ExecutingRadii.pill)),
                                    color = colors.accent,
                                    trackColor = colors.surfaceMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${(ringProgress * 100).toInt()}% complete",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textTertiary
                                )
                            }

                            val focusPolicy = ExecutingTheme.motionPolicy
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AnimatedContent(
                                    targetState = settings.activeFocusRunning to hasActiveSession,
                                    transitionSpec = {
                                        if (focusPolicy.isOff) {
                                            fadeIn(androidx.compose.animation.core.tween(0)) togetherWith
                                                fadeOut(androidx.compose.animation.core.tween(0))
                                        } else {
                                            val fadeSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec<Float>(focusPolicy)
                                            (fadeIn(fadeSpec) + scaleIn(initialScale = 0.94f, animationSpec = fadeSpec)) togetherWith
                                                fadeOut(fadeSpec)
                                        }
                                    },
                                    label = "focusControlToggle"
                                ) { (running, active) ->
                                    if (running) {
                                        Button(
                                            onClick = onPause,
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.textPrimary,
                                                contentColor = colors.background
                                            ),
                                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                        ) {
                                            Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pause")
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                completionSummary = null
                                                onStartOrResume(
                                                    selectedMode,
                                                    selectedPhase,
                                                    effectivePlanned,
                                                    linkedHabitId,
                                                    linkedTaskId,
                                                    linkedGoalId,
                                                    activeTargetLabel
                                                )
                                            },
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.textPrimary,
                                                contentColor = colors.background
                                            ),
                                            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp)
                                        ) {
                                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (active) "Resume" else "Start Focus")
                                        }
                                    }
                                }

                                if (hasActiveSession) {
                                    OutlinedButton(
                                        onClick = { finishAndSummarize(false, elapsedMs) },
                                        shape = RoundedCornerShape(ExecutingRadii.pill)
                                    ) {
                                        Icon(Icons.Outlined.Stop, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("End Session", color = colors.textPrimary)
                                    }
                                }
                            }

                            if (hasActiveSession) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedMode == FocusModeType.POMODORO && selectedPhase != FocusSessionPhase.WORK) {
                                        TextButton(onClick = {
                                            onCancel()
                                            selectedPhase = FocusSessionPhase.WORK
                                        }) {
                                            Text("Skip Break", color = colors.accent)
                                        }
                                    }
                                    TextButton(onClick = onCancel) {
                                        Text("Discard Session", color = colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!hasActiveSession) {
                    item(key = "session_linking") {
                        ExecutingCard {
                            Text("SESSION BINDING", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Spacer(modifier = Modifier.height(10.dp))
                            if (habits.isNotEmpty()) {
                                Text("Link Task", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ExecutingPillChip("None", linkedHabitId == null, { linkedHabitId = null })
                                    habits.take(6).forEach { h ->
                                        ExecutingPillChip(h.name, linkedHabitId == h.id, { linkedHabitId = h.id })
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            if (goals.isNotEmpty()) {
                                Text("Link Goal", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ExecutingPillChip("None", linkedGoalId == null, { linkedGoalId = null })
                                    goals.take(4).forEach { g ->
                                        ExecutingPillChip(g.goal.title, linkedGoalId == g.goal.id, { linkedGoalId = g.goal.id })
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Update linked task on finish", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                Switch(checked = updateLinkedHabitOnComplete, onCheckedChange = { updateLinkedHabitOnComplete = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Completion tone", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                Switch(
                                    checked = settings.focusSoundEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(focusSoundEnabled = v) } }
                                )
                            }
                        }
                    }

                    if (sessions.isNotEmpty()) {
                        item(key = "history_toggle") {
                            ExecutingCard(
                                customPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                onClick = { showRecentSessions = !showRecentSessions }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recent Sessions (${sessions.size.coerceAtMost(10)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (showRecentSessions) "Hide" else "Show",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                        if (showRecentSessions) {
                            item(key = "history_list") {
                                ExecutingCard {
                                    Column {
                                        val recent = sessions.take(10)
                                        recent.forEachIndexed { idx, s ->
                                            if (idx > 0) {
                                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = s.label.ifBlank { s.mode.name },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.textPrimary
                                                    )
                                                    Text(
                                                        text = "${s.dateIso} · ${s.phase.name.lowercase().replace('_', ' ')}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textTertiary
                                                    )
                                                }
                                                Text(
                                                    text = "${(s.elapsedSeconds / 60).coerceAtLeast(1)} min",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
    }
}
