package `in`.evorez.executing.ui.screens.focus

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusAnalyticsEngine
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.TimeFormatter
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCompletionSummary
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@androidx.compose.runtime.Immutable
data class FocusControllerCallbacks(
    val plannerBlocks: List<PlannerBlockEntity> = emptyList(),
    val onStartOrResume: (FocusModeType, FocusSessionPhase, Int, Long?, Long?, Long?, String) -> Unit,
    val onPause: () -> Unit,
    val onFinish: (completed: Boolean, updateLinkedHabit: Boolean, completeLinkedTask: Boolean) -> Unit,
    val onCancel: () -> Unit,
    val onExtendFocus: (Int) -> Unit,
    val onSkipBreak: () -> Unit,
    val onSelectProfile: (FocusProfile) -> Unit,
    val onSaveProfile: (FocusProfile) -> Unit,
    val onDeleteProfile: (String) -> Unit,
    val onSaveSchedule: (FocusScheduleRule) -> Unit,
    val onDeleteSchedule: (String) -> Unit,
    val onSetAmbientSound: (FocusAmbientSound, Float) -> Unit,
    val onShowToast: (String) -> Unit = {}
)

private enum class FocusSectionTab(val label: String) {
    TIMER("Focus"),
    ANALYTICS("Insights"),
    PROFILES("Profiles"),
    SCHEDULES("Schedule")
}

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
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    showBackButton: Boolean = true,
    plannerBlocks: List<PlannerBlockEntity> = emptyList(),
    onExtendFocus: (Int) -> Unit = { mins ->
        onUpdateSettings { s ->
            val m = runCatching { FocusModeType.valueOf(s.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
            if (m == FocusModeType.STOPWATCH) s
            else s.copy(activeFocusPlannedSeconds = FocusTimerEngine.extendPlannedSeconds(s.activeFocusPlannedSeconds, mins))
        }
    },
    onSkipBreak: () -> Unit = {
        onUpdateSettings { s ->
            s.copy(
                activeFocusRunning = false,
                activeFocusStartEpochMs = 0L,
                activeFocusElapsedRealtimeMs = 0L,
                activeFocusAccumulatedMs = 0L,
                activeFocusSessionAnchorMs = 0L,
                activeFocusPhase = FocusSessionPhase.WORK.name
            )
        }
    },
    onSelectProfile: (FocusProfile) -> Unit = { profile ->
        onUpdateSettings { s ->
            val plannedSec = if (profile.mode == FocusModeType.STOPWATCH) 0 else profile.durationMinutes * 60
            s.copy(
                activeFocusProfileId = profile.id,
                activeFocusMode = profile.mode.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = if (s.activeFocusRunning || s.activeFocusAccumulatedMs > 0L) s.activeFocusPlannedSeconds else plannedSec,
                activeFocusBlockerMode = profile.blockerMode.name,
                activeFocusAmbientSound = profile.ambientSound.name,
                activeFocusAmbientVolume = profile.ambientVolume,
                activeFocusCyclesTotal = profile.cyclesBeforeLongBreak,
                activeFocusAutoStartBreak = profile.autoStartBreaks,
                activeFocusAutoStartNext = profile.autoStartNextSession
            )
        }
    },
    onSaveProfile: (FocusProfile) -> Unit = { profile ->
        onUpdateSettings { s ->
            val updated = FocusStoreCodec.decodeProfiles(s.focusProfilesJson).filterNot { it.id == profile.id } + profile
            s.copy(focusProfilesJson = FocusStoreCodec.encodeProfiles(updated))
        }
    },
    onDeleteProfile: (String) -> Unit = { profileId ->
        onUpdateSettings { s ->
            val remaining = FocusStoreCodec.decodeProfiles(s.focusProfilesJson).filterNot { it.id == profileId && !it.isBuiltIn }
            s.copy(
                focusProfilesJson = FocusStoreCodec.encodeProfiles(remaining),
                activeFocusProfileId = if (s.activeFocusProfileId == profileId) "deep_work" else s.activeFocusProfileId
            )
        }
    },
    onSaveSchedule: (FocusScheduleRule) -> Unit = { rule ->
        onUpdateSettings { s ->
            val updated = FocusStoreCodec.decodeSchedules(s.focusSchedulesJson).filterNot { it.id == rule.id } + rule
            s.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
        }
    },
    onDeleteSchedule: (String) -> Unit = { ruleId ->
        onUpdateSettings { s ->
            val updated = FocusStoreCodec.decodeSchedules(s.focusSchedulesJson).filterNot { it.id == ruleId }
            s.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
        }
    },
    onSetAmbientSound: (FocusAmbientSound, Float) -> Unit = { sound, vol ->
        onUpdateSettings { s ->
            s.copy(activeFocusAmbientSound = sound.name, activeFocusAmbientVolume = vol.coerceIn(0f, 1f))
        }
    },
    onFinishWithTaskOption: ((completed: Boolean, updateLinkedHabit: Boolean, completeLinkedTask: Boolean) -> Unit)? = null,
    onShowToast: (String) -> Unit = {},
    focusCallbacks: FocusControllerCallbacks? = null
) {
    val effStartOrResume = focusCallbacks?.onStartOrResume ?: onStartOrResume
    val effPause = focusCallbacks?.onPause ?: onPause
    val effCancel = focusCallbacks?.onCancel ?: onCancel
    val effExtend = focusCallbacks?.onExtendFocus ?: onExtendFocus
    val effSkipBreak = focusCallbacks?.onSkipBreak ?: onSkipBreak
    val effSelectProfile = focusCallbacks?.onSelectProfile ?: onSelectProfile
    val effSaveProfile = focusCallbacks?.onSaveProfile ?: onSaveProfile
    val effDeleteProfile = focusCallbacks?.onDeleteProfile ?: onDeleteProfile
    val effSaveSchedule = focusCallbacks?.onSaveSchedule ?: onSaveSchedule
    val effDeleteSchedule = focusCallbacks?.onDeleteSchedule ?: onDeleteSchedule
    val effSetAmbient = focusCallbacks?.onSetAmbientSound ?: onSetAmbientSound
    val effPlannerBlocks = focusCallbacks?.plannerBlocks ?: plannerBlocks
    val effToast = focusCallbacks?.onShowToast ?: onShowToast
    val effFinishWithTask = focusCallbacks?.onFinish ?: onFinishWithTaskOption
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val editionSpec = rememberEditionFocusVisualSpec(settings.appEdition, colors)
    val bottomClearance = if (showBackButton) 36.dp else LocalExecutingBottomClearance.current

    var activeSection by rememberSaveable { mutableStateOf(FocusSectionTab.TIMER) }
    var showOnboardingSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showProtectionSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<FocusProfile?>(null) }
    var showCreateProfile by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<FocusScheduleRule?>(null) }
    var showCreateSchedule by remember { mutableStateOf(false) }
    var showRecentSessions by rememberSaveable { mutableStateOf(false) }
    var completionSummary by remember { mutableStateOf<FocusCompletionSummary?>(null) }

    val profiles = remember(settings.focusProfilesJson) {
        FocusStoreCodec.decodeProfiles(settings.focusProfilesJson)
    }
    val activeProfile = remember(profiles, settings.activeFocusProfileId) {
        profiles.firstOrNull { it.id == settings.activeFocusProfileId } ?: profiles.first()
    }
    val schedules = remember(settings.focusSchedulesJson) {
        FocusStoreCodec.decodeSchedules(settings.focusSchedulesJson)
    }
    val interruptions = remember(settings.focusInterruptionsJson) {
        FocusStoreCodec.decodeInterruptions(settings.focusInterruptionsJson)
    }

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
    var completeLinkedTaskOnComplete by remember { mutableStateOf(false) }

    val plannedSeconds = remember(selectedMode, selectedPhase, customMinutes, settings, activeProfile) {
        when (selectedMode) {
            FocusModeType.STOPWATCH -> 0
            FocusModeType.COUNTDOWN -> customMinutes * 60
            FocusModeType.POMODORO -> when (selectedPhase) {
                FocusSessionPhase.WORK -> customMinutes * 60
                FocusSessionPhase.SHORT_BREAK -> activeProfile.shortBreakMinutes * 60
                FocusSessionPhase.LONG_BREAK -> activeProfile.longBreakMinutes * 60
            }
        }
    }

    val activeTargetLabel = remember(linkedHabitId, linkedTaskId, linkedGoalId, habits, tasks, goals, settings.activeFocusLabel, activeProfile) {
        habits.firstOrNull { it.id == linkedHabitId }?.name
            ?: tasks.firstOrNull { it.id == linkedTaskId }?.title
            ?: goals.firstOrNull { it.goal.id == linkedGoalId }?.goal?.title
            ?: settings.activeFocusLabel.trim().takeIf { it.isNotEmpty() }
            ?: activeProfile.name
    }

    val finishAndSummarize: (Boolean, Long) -> Unit = { naturallyCompleted, elapsedMillis ->
        val elapsedSec = (elapsedMillis / 1000L).toInt()
        val saved = elapsedSec >= 10 || naturallyCompleted
        val habitUpdated = saved && updateLinkedHabitOnComplete && linkedHabitId != null && selectedPhase == FocusSessionPhase.WORK
        val taskUpdated = saved && completeLinkedTaskOnComplete && linkedTaskId != null && selectedPhase == FocusSessionPhase.WORK
        val (nextPhase, _) = if (selectedMode == FocusModeType.POMODORO) {
            FocusTimerEngine.nextPomodoroPhase(selectedPhase, settings.activeFocusCycleIndex, settings.activeFocusCyclesTotal)
        } else {
            FocusSessionPhase.WORK to 1
        }
        completionSummary = FocusCompletionSummary(
            actualDurationSec = elapsedSec,
            plannedDurationSec = settings.activeFocusPlannedSeconds,
            mode = selectedMode,
            phase = selectedPhase,
            linkedLabel = activeTargetLabel,
            hasLinkedHabit = linkedHabitId != null || linkedTaskId != null || linkedGoalId != null,
            hasLinkedTask = linkedTaskId != null,
            completedNaturally = naturallyCompleted,
            linkedHabitUpdated = habitUpdated,
            linkedTaskCompleted = taskUpdated,
            savedToHistory = saved,
            cycleIndex = settings.activeFocusCycleIndex,
            cyclesTotal = settings.activeFocusCyclesTotal,
            nextPhaseSuggestion = if (selectedMode == FocusModeType.POMODORO) nextPhase else null
        )
        if (effFinishWithTask != null) {
            effFinishWithTask(naturallyCompleted, updateLinkedHabitOnComplete, completeLinkedTaskOnComplete)
        } else {
            onFinish(naturallyCompleted, updateLinkedHabitOnComplete)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var nowMonoMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var autoFinishDispatchedForEpoch by remember(settings.activeFocusSessionAnchorMs, settings.activeFocusStartEpochMs) {
        mutableStateOf(false)
    }
    LaunchedEffect(lifecycleOwner, settings.activeFocusRunning, settings.activeFocusStartEpochMs, settings.activeFocusElapsedRealtimeMs) {
        if (!settings.activeFocusRunning) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (settings.activeFocusRunning) {
                nowEpochMs = System.currentTimeMillis()
                nowMonoMs = SystemClock.elapsedRealtime()
                val elapsed = FocusTimerEngine.computeResilientElapsedMillis(
                    isRunning = true,
                    startEpochMs = settings.activeFocusStartEpochMs,
                    startElapsedRealtimeMs = settings.activeFocusElapsedRealtimeMs,
                    accumulatedMs = settings.activeFocusAccumulatedMs,
                    nowEpochMs = nowEpochMs,
                    nowElapsedRealtimeMs = nowMonoMs
                )
                if (FocusTimerEngine.isCountdownFinished(selectedMode, settings.activeFocusPlannedSeconds, elapsed)) {
                    if (!autoFinishDispatchedForEpoch) {
                        autoFinishDispatchedForEpoch = true
                        haptics.saveSuccess()
                        finishAndSummarize(true, elapsed)
                    }
                    break
                }
                delay(333L)
            }
        }
    }

    val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
        isRunning = settings.activeFocusRunning,
        startEpochMs = settings.activeFocusStartEpochMs,
        startElapsedRealtimeMs = settings.activeFocusElapsedRealtimeMs,
        accumulatedMs = settings.activeFocusAccumulatedMs,
        nowEpochMs = nowEpochMs,
        nowElapsedRealtimeMs = nowMonoMs
    )
    val hasActiveSession = settings.activeFocusRunning || settings.activeFocusAccumulatedMs > 0L
    val effectivePlanned = if (hasActiveSession) settings.activeFocusPlannedSeconds else plannedSeconds
    val displaySeconds = FocusTimerEngine.computeRemainingSeconds(selectedMode, effectivePlanned, elapsedMs)
    val ringProgress = if (selectedMode == FocusModeType.STOPWATCH || effectivePlanned <= 0) {
        ((elapsedMs / 1000L) % 60L) / 60f
    } else {
        ((elapsedMs / 1000f) / effectivePlanned).coerceIn(0f, 1f)
    }

    val today = rememberCurrentLocalDate()
    val analytics = remember(sessions, interruptions, today) {
        FocusAnalyticsEngine.buildSnapshot(sessions, interruptions, today)
    }
    val activeScheduleNow = remember(schedules, nowEpochMs) {
        FocusScheduleEngine.activeRuleNow(schedules, LocalDateTime.now())
    }
    val ambientSound = remember(settings.activeFocusAmbientSound) {
        runCatching { FocusAmbientSound.valueOf(settings.activeFocusAmbientSound) }.getOrDefault(FocusAmbientSound.NONE)
    }
    val blockerMode = remember(settings.activeFocusBlockerMode) {
        runCatching { FocusBlockerMode.valueOf(settings.activeFocusBlockerMode) }.getOrDefault(FocusBlockerMode.BALANCED)
    }
    val presets = remember(settings.focusCustomPresetsCsv) {
        settings.focusCustomPresetsCsv.split(",").mapNotNull { it.trim().toIntOrNull()?.takeIf { m -> m in 1..240 } }
            .ifEmpty { listOf(15, 25, 45, 60, 90) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        EditionFocusBackdrop(spec = editionSpec)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showBackButton) Modifier else Modifier.executingTopSafePadding())
        ) {
            if (showBackButton) {
                ExecutingTopBar(
                    title = editionSpec.title,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = {
                            FocusCapabilities.requestAddQuickSettingsTile(context, effToast)
                        }) {
                            Icon(Icons.Outlined.TouchApp, contentDescription = "Add Quick Settings Tile", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { showProtectionSheet = true }) {
                            Icon(Icons.Outlined.Shield, contentDescription = "Distraction Protection", tint = colors.accent)
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ExecutingSpacing.md, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = editionSpec.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = editionSpec.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            FocusCapabilities.requestAddQuickSettingsTile(context, effToast)
                        }) {
                            Icon(Icons.Outlined.TouchApp, contentDescription = "Add Quick Settings Tile", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { showProtectionSheet = true }) {
                            Icon(Icons.Outlined.Shield, contentDescription = "Distraction Protection", tint = colors.accent)
                        }
                    }
                }
            }

            // Clean 4-pill section switcher
            LazyRow(
                contentPadding = PaddingValues(horizontal = ExecutingSpacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FocusSectionTab.entries, key = { it.name }) { tab ->
                    ExecutingPillChip(
                        label = tab.label,
                        selected = activeSection == tab,
                        onClick = {
                            haptics.segmentSwitch()
                            activeSection = tab
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ExecutingSpacing.md,
                    end = ExecutingSpacing.md,
                    top = 10.dp,
                    bottom = bottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeSection) {
                    FocusSectionTab.TIMER -> {
                        if (!settings.focusOnboardingCompleted) {
                            item(key = "focus_onboarding_banner") {
                                ExecutingCard(cornerRadius = ExecutingRadii.lg, onClick = { showOnboardingSheet = true }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Set up Focus Shield & Quick Tile", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text("Optional app blocking, live chronometer & one-tap Quick Settings tile.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        Text("Configure", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                    }
                                }
                            }
                        }

                        if (activeScheduleNow != null && !hasActiveSession) {
                            item(key = "active_schedule_prompt") {
                                val schedProf = profiles.firstOrNull { it.id == activeScheduleNow.profileId } ?: activeProfile
                                ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Scheduled Now · ${activeScheduleNow.label}", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                                            Text("${schedProf.name} · ${schedProf.durationMinutes}m", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        Button(
                                            onClick = {
                                                effSelectProfile(schedProf)
                                                effStartOrResume(schedProf.mode, FocusSessionPhase.WORK, schedProf.durationMinutes * 60, linkedHabitId, linkedTaskId, linkedGoalId, schedProf.name)
                                            },
                                            shape = RoundedCornerShape(ExecutingRadii.pill)
                                        ) {
                                            Text("Start")
                                        }
                                    }
                                }
                            }
                        }

                        // Profile Selector Strip
                        item(key = "profile_strip") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(profiles, key = { it.id }) { prof ->
                                    ExecutingPillChip(
                                        label = prof.name,
                                        selected = prof.id == activeProfile.id,
                                        onClick = {
                                            if (!hasActiveSession) {
                                                haptics.segmentSwitch()
                                                selectedMode = prof.mode
                                                selectedPhase = FocusSessionPhase.WORK
                                                customMinutes = prof.durationMinutes
                                                effSelectProfile(prof)
                                            }
                                        }
                                    )
                                }
                                item(key = "add_custom_profile") {
                                    ExecutingPillChip(
                                        label = "+ Custom",
                                        selected = false,
                                        onClick = { showCreateProfile = true }
                                    )
                                }
                            }
                        }

                        // Mode Switcher
                        item(key = "mode_switcher") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FocusModeType.entries.forEach { mode ->
                                    ExecutingPillChip(
                                        label = when (mode) {
                                            FocusModeType.POMODORO -> "Pomodoro"
                                            FocusModeType.COUNTDOWN -> "Countdown"
                                            FocusModeType.STOPWATCH -> "Stopwatch"
                                        },
                                        selected = selectedMode == mode,
                                        onClick = {
                                            if (!hasActiveSession) {
                                                haptics.segmentSwitch()
                                                selectedMode = mode
                                                selectedPhase = FocusSessionPhase.WORK
                                                onUpdateSettings { it.copy(activeFocusMode = mode.name, activeFocusPhase = FocusSessionPhase.WORK.name) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (selectedMode == FocusModeType.POMODORO) {
                            item(key = "pomodoro_phases") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FocusSessionPhase.entries.forEach { phase ->
                                        ExecutingPillChip(
                                            label = when (phase) {
                                                FocusSessionPhase.WORK -> "Work"
                                                FocusSessionPhase.SHORT_BREAK -> "Short Break"
                                                FocusSessionPhase.LONG_BREAK -> "Long Break"
                                            },
                                            selected = selectedPhase == phase,
                                            onClick = {
                                                if (!hasActiveSession) {
                                                    selectedPhase = phase
                                                    onUpdateSettings { it.copy(activeFocusPhase = phase.name) }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Isolated Timer Hero Card
                        item(key = "timer_hero") {
                            ExecutingCard(cornerRadius = ExecutingRadii.xl) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FocusTimerRingDisplay(
                                        displaySeconds = displaySeconds,
                                        ringProgress = ringProgress,
                                        mode = selectedMode,
                                        phase = selectedPhase,
                                        isRunning = settings.activeFocusRunning,
                                        isPaused = !settings.activeFocusRunning && settings.activeFocusAccumulatedMs > 0L,
                                        cycleIndex = settings.activeFocusCycleIndex,
                                        cyclesTotal = settings.activeFocusCyclesTotal,
                                        targetLabel = activeTargetLabel,
                                        blockerMode = blockerMode,
                                        blockedCount = activeProfile.blockedPackages.size,
                                        spec = editionSpec
                                    )

                                    Spacer(Modifier.height(16.dp))

                                    if (selectedMode != FocusModeType.STOPWATCH && selectedPhase == FocusSessionPhase.WORK && !hasActiveSession) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            presets.forEach { mins ->
                                                ExecutingPillChip(
                                                    label = "${mins}m",
                                                    selected = customMinutes == mins,
                                                    onClick = {
                                                        haptics.segmentSwitch()
                                                        customMinutes = mins
                                                        onUpdateSettings {
                                                            it.copy(defaultPomodoroWorkMin = mins, activeFocusPlannedSeconds = mins * 60)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                    }

                                    // Primary Transport Controls
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (settings.activeFocusRunning) {
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.toggleTick()
                                                    effPause()
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(ExecutingRadii.pill)
                                            ) {
                                                Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Pause")
                                            }
                                            Button(
                                                onClick = {
                                                    haptics.saveSuccess()
                                                    finishAndSummarize(selectedMode == FocusModeType.STOPWATCH, elapsedMs)
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                            ) {
                                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Finish")
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    haptics.saveSuccess()
                                                    effStartOrResume(
                                                        selectedMode,
                                                        selectedPhase,
                                                        effectivePlanned,
                                                        linkedHabitId,
                                                        linkedTaskId,
                                                        linkedGoalId,
                                                        activeTargetLabel
                                                    )
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                            ) {
                                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (hasActiveSession) "Resume Focus" else "Start Focus", fontWeight = FontWeight.SemiBold)
                                            }
                                            if (hasActiveSession) {
                                                OutlinedButton(
                                                    onClick = {
                                                        haptics.destructiveAction()
                                                        effCancel()
                                                    },
                                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                                ) {
                                                    Icon(Icons.Outlined.Stop, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    // Active Session Secondary Controls (+5m / Skip Break)
                                    if (hasActiveSession) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selectedMode != FocusModeType.STOPWATCH) {
                                                TextButton(onClick = { effExtend(5) }) {
                                                    Text("+5 min", color = colors.accent)
                                                }
                                            }
                                            if (selectedPhase != FocusSessionPhase.WORK) {
                                                TextButton(onClick = {
                                                    selectedPhase = FocusSessionPhase.WORK
                                                    effSkipBreak()
                                                }) {
                                                    Text("Skip Break", color = colors.textSecondary)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    ExecutingHairlineDivider()
                                    Spacer(Modifier.height(10.dp))

                                    // Quick Sound & Protection Bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = { showSoundSheet = true },
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.surfaceMuted,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (ambientSound == FocusAmbientSound.NONE) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                                    contentDescription = null,
                                                    tint = if (ambientSound == FocusAmbientSound.NONE) colors.textSecondary else colors.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = ambientSound.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { showProtectionSheet = true },
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.surfaceMuted,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Shield,
                                                    contentDescription = null,
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${blockerMode.label} (${activeProfile.blockedPackages.size})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Link Execution Target
                        item(key = "link_target") {
                            SectionHeader(title = "LINK EXECUTION TARGET", subtitle = "Auto-credit progress upon completion")
                            Spacer(Modifier.height(8.dp))
                            ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Recurring Tasks", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ExecutingPillChip(
                                            label = "None",
                                            selected = linkedHabitId == null && linkedTaskId == null && linkedGoalId == null,
                                            onClick = {
                                                if (!hasActiveSession) {
                                                    linkedHabitId = null; linkedTaskId = null; linkedGoalId = null
                                                }
                                            }
                                        )
                                        habits.take(6).forEach { h ->
                                            ExecutingPillChip(
                                                label = h.name,
                                                selected = linkedHabitId == h.id,
                                                onClick = {
                                                    if (!hasActiveSession) {
                                                        linkedHabitId = h.id; linkedTaskId = null; linkedGoalId = h.linkedGoalId
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    val pendingTasks = remember(tasks) { tasks.filter { !it.isCompleted }.take(5) }
                                    if (pendingTasks.isNotEmpty()) {
                                        Text("Priorities", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pendingTasks.forEach { t ->
                                                ExecutingPillChip(
                                                    label = t.title,
                                                    selected = linkedTaskId == t.id,
                                                    onClick = {
                                                        if (!hasActiveSession) {
                                                            linkedTaskId = t.id; linkedHabitId = t.linkedHabitId; linkedGoalId = t.linkedGoalId
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (goals.isNotEmpty()) {
                                        Text("Goals", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            goals.take(5).forEach { gm ->
                                                ExecutingPillChip(
                                                    label = gm.goal.title,
                                                    selected = linkedGoalId == gm.goal.id && linkedHabitId == null && linkedTaskId == null,
                                                    onClick = {
                                                        if (!hasActiveSession) {
                                                            linkedGoalId = gm.goal.id; linkedHabitId = null; linkedTaskId = null
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (linkedHabitId != null) {
                                        ExecutingHairlineDivider()
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Auto-credit linked task", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Switch(checked = updateLinkedHabitOnComplete, onCheckedChange = { updateLinkedHabitOnComplete = it })
                                        }
                                    }
                                    if (linkedTaskId != null) {
                                        ExecutingHairlineDivider()
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Mark priority done on completion", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Switch(checked = completeLinkedTaskOnComplete, onCheckedChange = { completeLinkedTaskOnComplete = it })
                                        }
                                    }
                                }
                            }
                        }

                        // Today's Quick Summary Footer
                        item(key = "today_quick_stat") {
                            ExecutingCard(
                                cornerRadius = ExecutingRadii.lg,
                                onClick = { activeSection = FocusSectionTab.ANALYTICS }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Today's Deep Work", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        Text(
                                            "${analytics.todayMinutes}m / ${settings.focusDailyGoalMinutes}m goal · ${analytics.focusStreakDays}d streak",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                    }
                                    Text("Insights ->", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                }
                            }
                        }
                    }

                    FocusSectionTab.ANALYTICS -> {
                        item(key = "analytics_summary") {
                            val goalProgress = (analytics.todayMinutes.toFloat() / settings.focusDailyGoalMinutes.coerceAtLeast(10)).coerceIn(0f, 1f)
                            ExecutingCard(cornerRadius = ExecutingRadii.xl) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Daily Focus Target", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                        Text("${analytics.todayMinutes}m / ${settings.focusDailyGoalMinutes}m", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                    }
                                    LinearProgressIndicator(
                                        progress = { goalProgress },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                        color = colors.accent,
                                        trackColor = colors.surfaceMuted
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MetricTile("Week", "${analytics.weekMinutes}m", Modifier.weight(1f))
                                        MetricTile("Month", "${analytics.monthMinutes}m", Modifier.weight(1f))
                                        MetricTile("Streak", "${analytics.focusStreakDays}d", Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MetricTile("Completion", "${analytics.completionRatePercent}%", Modifier.weight(1f))
                                        MetricTile("Avg Block", "${analytics.averageSessionMinutes}m", Modifier.weight(1f))
                                        MetricTile("Longest", "${analytics.longestSessionMinutes}m", Modifier.weight(1f))
                                    }
                                    if (analytics.bestFocusWindowLabel != null) {
                                        Text(
                                            "Peak Focus Window: ${analytics.bestFocusWindowLabel} · Shield events (7d): ${analytics.interruptionCountWeek}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "analytics_7day_bars") {
                            ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Last 7 Days", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    val maxMin = (analytics.dailyMinutesLast7Days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(110.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        analytics.dailyMinutesLast7Days.forEach { (dayLabel, mins) ->
                                            val frac = (mins.toFloat() / maxMin.toFloat()).coerceIn(0.06f, 1f)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom
                                            ) {
                                                Text("${mins}m", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                                Spacer(Modifier.height(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.55f)
                                                        .height((64f * frac).dp)
                                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                        .background(if (mins > 0) colors.accent else colors.surfaceMuted)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(dayLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (analytics.topLinkedTargets.isNotEmpty()) {
                            item(key = "analytics_top_targets") {
                                ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Top Focus Targets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                        analytics.topLinkedTargets.forEach { (label, mins) ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                Text("${mins}m", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "recent_sessions_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showRecentSessions = !showRecentSessions }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.History, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    Text("Session History (${sessions.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                }
                                Text(if (showRecentSessions) "Hide" else "Show", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                        }
                        if (showRecentSessions) {
                            items(sessions.take(20), key = { it.id }) { s ->
                                ExecutingCard(cornerRadius = ExecutingRadii.md) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.label.ifBlank { "Deep Focus" }, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text("${s.dateIso} · ${s.mode.name.lowercase()} · ${s.phase.name.lowercase()}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                        Text("${(s.elapsedSeconds / 60).coerceAtLeast(1)}m", style = MaterialTheme.typography.titleSmall, color = if (s.completed) colors.success else colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    FocusSectionTab.PROFILES -> {
                        item(key = "profiles_header_btn") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader(title = "FOCUS PROFILES", subtitle = "Preset timers, soundscapes & app blockers")
                                OutlinedButton(onClick = { showCreateProfile = true }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("New")
                                }
                            }
                        }
                        items(profiles, key = { it.id }) { prof ->
                            val isSelected = prof.id == activeProfile.id
                            ExecutingCard(
                                cornerRadius = ExecutingRadii.lg,
                                onClick = {
                                    if (!hasActiveSession) {
                                        selectedMode = prof.mode
                                        customMinutes = prof.durationMinutes
                                        effSelectProfile(prof)
                                        activeSection = FocusSectionTab.TIMER
                                    }
                                }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(prof.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (isSelected) colors.accent else colors.textPrimary)
                                            if (prof.provisionalProTag) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = colors.accentSoft) {
                                                    Text("PLUS", style = MaterialTheme.typography.labelSmall, color = colors.accent, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            "${prof.mode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${prof.durationMinutes}m · ${prof.blockerMode.label} · ${prof.blockedPackages.size} blocked · ${prof.ambientSound.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingProfile = prof }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        if (!prof.isBuiltIn) {
                                            IconButton(onClick = { effDeleteProfile(prof.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colors.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FocusSectionTab.SCHEDULES -> {
                        item(key = "schedules_header") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader(title = "SMART FOCUS SCHEDULING", subtitle = "Quiet hours & daily execution windows")
                                OutlinedButton(onClick = { showCreateSchedule = true }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }

                        if (schedules.isEmpty()) {
                            item(key = "schedules_empty") {
                                ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("No recurring Focus windows yet", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text("Create a daily morning or evening Focus window to automatically stage your profile and distraction guard.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        Button(
                                            onClick = { showCreateSchedule = true },
                                            shape = RoundedCornerShape(ExecutingRadii.pill)
                                        ) {
                                            Text("Create First Schedule")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(schedules, key = { it.id }) { rule ->
                                val linkedProf = profiles.firstOrNull { it.id == rule.profileId }?.name ?: "Deep Work"
                                ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(rule.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                            Text(
                                                "${TimeFormatter.formatMinutes(rule.startMinutes)} – ${TimeFormatter.formatMinutes(rule.endMinutes)} · $linkedProf",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = rule.enabled,
                                                onCheckedChange = { on -> effSaveSchedule(rule.copy(enabled = on)) }
                                            )
                                            IconButton(onClick = { editingSchedule = rule }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { effDeleteSchedule(rule.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colors.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val suggestions = remember(effPlannerBlocks, habits, today) {
                            FocusScheduleEngine.suggestFocusBlocksFromPlanner(effPlannerBlocks, habits, today)
                        }
                        if (suggestions.isNotEmpty()) {
                            item(key = "planner_suggestions") {
                                ExecutingCard(cornerRadius = ExecutingRadii.lg) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                            Text("Today's Timed Planner & Habit Windows", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        }
                                        suggestions.forEach { s ->
                                            Text("• $s", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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

    if (showOnboardingSheet) {
        FocusOnboardingSheet(
            settings = settings,
            onDismiss = { showOnboardingSheet = false },
            onCompleteOnboarding = { onUpdateSettings { it.copy(focusOnboardingCompleted = true) } },
            onRequestTile = { FocusCapabilities.requestAddQuickSettingsTile(context, effToast) }
        )
    }

    if (showSoundSheet) {
        FocusAmbientSoundSheet(
            currentSound = ambientSound,
            currentVolume = settings.activeFocusAmbientVolume,
            isSessionRunning = settings.activeFocusRunning,
            onSelectSound = effSetAmbient,
            onDismiss = { showSoundSheet = false }
        )
    }

    if (showProtectionSheet) {
        FocusProtectionConsoleSheet(
            settings = settings,
            activeProfile = activeProfile,
            onToggleShortFormOptIn = { on -> onUpdateSettings { it.copy(focusShortFormGuardEnabled = on) } },
            onOpenOnboarding = { showOnboardingSheet = true },
            onEditActiveProfile = { editingProfile = activeProfile },
            onDismiss = { showProtectionSheet = false }
        )
    }

    val profToEdit = editingProfile
    if (showCreateProfile || profToEdit != null) {
        FocusProfileEditorSheet(
            initial = profToEdit,
            onSave = effSaveProfile,
            onDismiss = {
                showCreateProfile = false
                editingProfile = null
            }
        )
    }

    val schedToEdit = editingSchedule
    if (showCreateSchedule || schedToEdit != null) {
        FocusScheduleEditorSheet(
            profiles = profiles,
            initial = schedToEdit,
            onSave = effSaveSchedule,
            onDismiss = {
                showCreateSchedule = false
                editingSchedule = null
            }
        )
    }

    completionSummary?.let { summary ->
        FocusCompletionSummaryDialog(
            summary = summary,
            onStartNextSuggested = { nextPhase ->
                selectedPhase = nextPhase
                val nextPlanned = when (nextPhase) {
                    FocusSessionPhase.WORK -> activeProfile.durationMinutes * 60
                    FocusSessionPhase.SHORT_BREAK -> activeProfile.shortBreakMinutes * 60
                    FocusSessionPhase.LONG_BREAK -> activeProfile.longBreakMinutes * 60
                }
                effStartOrResume(
                    FocusModeType.POMODORO,
                    nextPhase,
                    nextPlanned,
                    linkedHabitId,
                    linkedTaskId,
                    linkedGoalId,
                    activeTargetLabel
                )
            },
            onDismiss = { completionSummary = null }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
        }
    }
}
