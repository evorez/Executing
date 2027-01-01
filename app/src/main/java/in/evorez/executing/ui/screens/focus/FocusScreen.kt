package `in`.evorez.executing.ui.screens.focus

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.FocusPremiumPolicy
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCompletionSummary
import `in`.evorez.executing.domain.model.FocusHeatmapCell
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTipCard
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTourSheet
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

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
    val onSetDefaultProfile: (String) -> Unit = {},
    val onSaveProfile: (FocusProfile) -> Unit,
    val onDeleteProfile: (String) -> Unit,
    val onSaveSchedule: (FocusScheduleRule) -> Unit,
    val onDeleteSchedule: (String) -> Unit,
    val onSkipScheduleToday: (String) -> Unit = {},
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
    val effSetDefaultProfile = focusCallbacks?.onSetDefaultProfile ?: { id ->
        onUpdateSettings { it.copy(focusDefaultProfileId = id) }
    }
    val effSaveProfile = focusCallbacks?.onSaveProfile ?: onSaveProfile
    val effDeleteProfile = focusCallbacks?.onDeleteProfile ?: onDeleteProfile
    val effSaveSchedule = focusCallbacks?.onSaveSchedule ?: onSaveSchedule
    val effDeleteSchedule = focusCallbacks?.onDeleteSchedule ?: onDeleteSchedule
    val effSkipScheduleToday = focusCallbacks?.onSkipScheduleToday ?: { ruleId ->
        val key = FocusScheduleEngine.skipKey(ruleId, LocalDate.now())
        onUpdateSettings { s ->
            s.copy(focusSkippedScheduleKeys = (s.focusSkippedScheduleKeys + key).toList().takeLast(200).toSet())
        }
    }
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
    var showProtectionSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<FocusProfile?>(null) }
    var showCreateProfile by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<FocusScheduleRule?>(null) }
    var showCreateSchedule by remember { mutableStateOf(false) }
    // P5 entitlement gates (EntitlementManager stays the only Free/Premium authority).
    val entitlementState by EntitlementManager.state.collectAsStateWithLifecycle()
    val focusPro = entitlementState.effectiveTier == AccessTier.FULL_PREMIUM
    var proUpsellMessage by remember { mutableStateOf<String?>(null) }
    val openProtectionSheet: () -> Unit = {
        if (focusPro) {
            showProtectionSheet = true
        } else {
            haptics.buttonPress()
            proUpsellMessage = FocusPremiumPolicy.UPSELL_SHIELD
        }
    }
    val openProfileEditor: (FocusProfile?) -> Unit = { target ->
        if (!focusPro) {
            // Free keeps the built-in Deep Work profile; the editor (icon, accent, blocked apps)
            // is a Pro surface. Fall back to the upsell — never a dead tap.
            haptics.buttonPress()
            proUpsellMessage = FocusPremiumPolicy.UPSELL_PROFILES
        } else {
            if (target == null) showCreateProfile = true else editingProfile = target
        }
    }
    var showRecentSessions by rememberSaveable { mutableStateOf(false) }
    var completionSummary by remember { mutableStateOf<FocusCompletionSummary?>(null) }
    var discoveryTourFeature by remember { mutableStateOf<FeatureDiscoveryId?>(null) }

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
        settings.activeFocusLinkedBlockId,
        settings.defaultPomodoroWorkMin
    ) {
        val hasSessionOrLink = settings.activeFocusRunning ||
            settings.activeFocusAccumulatedMs > 0L ||
            settings.activeFocusLinkedHabitId > 0L ||
            settings.activeFocusLinkedTaskId > 0L ||
            settings.activeFocusLinkedGoalId > 0L ||
            settings.activeFocusLinkedBlockId > 0L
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
        habits.firstOrNull { it.id == linkedHabitId }?.let { h ->
            if (h.emoji.isNotBlank()) "${h.emoji} ${h.name}" else h.name
        }
            ?: tasks.firstOrNull { it.id == linkedTaskId }?.title
            ?: goals.firstOrNull { it.goal.id == linkedGoalId }?.goal?.title
            ?: settings.activeFocusLabel.trim().takeIf { it.isNotEmpty() }
            ?: activeProfile.name
    }

    val finishAndSummarize: (Boolean, Long) -> Unit = { naturallyCompleted, elapsedMillis ->
        val elapsedSec = FocusTimerEngine.computeCappedElapsedSeconds(selectedMode, settings.activeFocusPlannedSeconds, elapsedMillis)
        val saved = elapsedSec >= `in`.evorez.executing.platform.focus.FocusSessionCoordinator.MIN_PERSIST_ELAPSED_SECONDS || naturallyCompleted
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
    var capabilityRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                capabilityRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val capabilities = remember(
        capabilityRefreshTick,
        settings.focusShortFormGuardEnabled,
        settings.focusProtectionEnabled,
        settings.focusShieldOverlayEnabled,
        settings.focusProfilesJson,
        settings.focusAppLimitsJson
    ) {
        FocusCapabilities.snapshot(context, settings.focusShortFormGuardEnabled, settings)
    }

    LaunchedEffect(capabilityRefreshTick, activeSection, capabilities.hasUsageStatsPermission, settings.focusAppLimitsJson, settings.focusProtectionEnabled) {
        val limits = FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
        val hasLimits = settings.focusProtectionEnabled && limits.any { it.enabled && !it.paused }
        FocusUsageSyncWorker.syncSchedule(context, hasLimits && capabilities.hasUsageStatsPermission)
        if (capabilities.hasUsageStatsPermission && (activeSection == FocusSectionTab.ANALYTICS || hasLimits)) {
            val prefs = `in`.evorez.executing.data.preferences.PreferencesRepository(context)
            FocusCapabilities.syncTodayUsageToPreferences(context, prefs)
        }
    }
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
    val appLimits = remember(settings.focusAppLimitsJson) {
        FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
    }
    val usageHistory = remember(settings.focusDailyUsageHistoryJson) {
        FocusStoreCodec.decodeUsageHistory(settings.focusDailyUsageHistoryJson)
    }
    val screenTimeInsights = remember(
        capabilities.hasUsageStatsPermission,
        usageHistory,
        appLimits,
        sessions,
        interruptions,
        today
    ) {
        FocusUsageEngine.buildScreenTimeInsights(
            hasUsageAccess = capabilities.hasUsageStatsPermission,
            usageHistory = usageHistory,
            limits = appLimits,
            sessions = sessions,
            interruptions = interruptions,
            today = today
        )
    }
    val activeScheduleNow = remember(schedules, settings.focusSkippedScheduleKeys, nowEpochMs) {
        FocusScheduleEngine.activeRuleNow(schedules, LocalDateTime.now(), settings.focusSkippedScheduleKeys)
    }
    val nextScheduledOccurrence = remember(schedules, settings.focusSkippedScheduleKeys, nowEpochMs) {
        FocusScheduleEngine.nextScheduledOccurrence(schedules, settings.focusSkippedScheduleKeys, ZonedDateTime.now())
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
                            Icon(Icons.Outlined.TouchApp, contentDescription = stringResource(R.string.a11y_add_quick_settings_tile), tint = colors.textSecondary)
                        }
                        IconButton(onClick = openProtectionSheet) {
                            Icon(Icons.Outlined.Shield, contentDescription = stringResource(R.string.a11y_distraction_protection), tint = colors.accent)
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
                            Icon(Icons.Outlined.TouchApp, contentDescription = stringResource(R.string.a11y_add_quick_settings_tile), tint = colors.textSecondary)
                        }
                        IconButton(onClick = openProtectionSheet) {
                            Icon(Icons.Outlined.Shield, contentDescription = stringResource(R.string.a11y_distraction_protection), tint = colors.accent)
                        }
                    }
                }
            }

            // Focus section switcher. Eligible editions get one edition-specific segmented control
            // (Classic sliding indicator, Vertex accent rail, Neon expanding capsules, Aura Liquid
            // Glass bubble); the frozen editions keep the original loose pill chips untouched.
            if (focusUsesEditionSegmented()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ExecutingSpacing.md, vertical = 4.dp)
                ) {
                    FocusEditionSegmented(
                        items = remember { FocusSectionTab.entries.map { it.label } },
                        selectedIndex = FocusSectionTab.entries.indexOf(activeSection),
                        onSelect = { idx ->
                            FocusSectionTab.entries.getOrNull(idx)?.let { tab ->
                                if (tab != activeSection) {
                                    haptics.segmentSwitch()
                                    activeSection = tab
                                }
                            }
                        }
                    )
                }
            } else {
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
                        if (FeatureDiscoveryId.FOCUS_MODE.storageKey !in settings.dismissedFeatureDiscoveryIds) {
                            item(key = "focus_feature_discovery_tip") {
                                FeatureDiscoveryTipCard(
                                    feature = FeatureDiscoveryId.FOCUS_MODE,
                                    dismissedIds = settings.dismissedFeatureDiscoveryIds,
                                    onTryPreview = { discoveryTourFeature = it },
                                    onDismiss = { feat ->
                                        onUpdateSettings { s ->
                                            s.copy(dismissedFeatureDiscoveryIds = s.dismissedFeatureDiscoveryIds + feat.storageKey)
                                        }
                                    }
                                )
                            }
                        }
                        if (!settings.focusOnboardingCompleted) {
                            item(key = "focus_onboarding_banner") {
                                ExecutingCard(onClick = { showOnboardingSheet = true }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(stringResource(R.string.ui_set_up_focus_shield_quick_tile), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        }
                                        Text(stringResource(R.string.ui_configure), style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                    }
                                }
                            }
                        }

                        if (settings.focusOnboardingCompleted &&
                            (capabilities.protectionReadiness in setOf(
                                FocusProtectionReadiness.INTERRUPTED,
                                FocusProtectionReadiness.UNSUPPORTED,
                                FocusProtectionReadiness.REMINDER_ONLY
                            ) ||
                                (capabilities.protectionReadiness == FocusProtectionReadiness.PERMISSION_REQUIRED &&
                                    (activeProfile.blockedPackages.isNotEmpty() || appLimits.any { it.enabled && !it.paused })) ||
                                !capabilities.hasNotificationPermission)
                        ) {
                            item(key = "focus_permission_warning") {
                                val (titleText, bodyText, actionText) = when {
                                    capabilities.protectionReadiness == FocusProtectionReadiness.INTERRUPTED ->
                                        Triple("Protection Interrupted", capabilities.protectionReadinessReason, "Fix")
                                    capabilities.protectionReadiness == FocusProtectionReadiness.UNSUPPORTED ->
                                        Triple("Unsupported Protection", capabilities.protectionReadinessReason, "Details")
                                    capabilities.protectionReadiness == FocusProtectionReadiness.REMINDER_ONLY ->
                                        Triple("Reminder-Only Mode", capabilities.protectionReadinessReason, "Upgrade")
                                    capabilities.protectionReadiness == FocusProtectionReadiness.PERMISSION_REQUIRED &&
                                        (activeProfile.blockedPackages.isNotEmpty() || appLimits.any { it.enabled && !it.paused }) ->
                                        Triple("Permission Required", capabilities.protectionReadinessReason, "Fix")
                                    else -> Triple(
                                        "Notifications Disabled",
                                        "Focus timer completion alerts won't appear in background until notifications are allowed.",
                                        "Fix"
                                    )
                                }
                                ExecutingCard(onClick = { showOnboardingSheet = true }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(titleText, style = MaterialTheme.typography.titleSmall, color = if (capabilities.protectionReadiness == FocusProtectionReadiness.REMINDER_ONLY) colors.accent else colors.warning)
                                            Text(bodyText, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        Text(actionText, style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                    }
                                }
                            }
                        }

                        if (activeScheduleNow != null && !hasActiveSession) {
                            item(key = "active_schedule_prompt") {
                                val schedProf = profiles.firstOrNull { it.id == activeScheduleNow.profileId } ?: activeProfile
                                ExecutingCard {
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
                                            Text(stringResource(R.string.ui_start))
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
                                        onClick = { openProfileEditor(null) }
                                    )
                                }
                            }
                        }

                        // Mode Switcher
                        item(key = "mode_switcher") {
                            if (focusUsesEditionSegmented()) {
                                FocusEditionSegmented(
                                    items = remember {
                                        FocusModeType.entries.map { mode ->
                                            when (mode) {
                                                FocusModeType.POMODORO -> "Pomodoro"
                                                FocusModeType.COUNTDOWN -> "Countdown"
                                                FocusModeType.STOPWATCH -> "Stopwatch"
                                            }
                                        }
                                    },
                                    selectedIndex = FocusModeType.entries.indexOf(selectedMode),
                                    enabled = !hasActiveSession,
                                    onSelect = { idx ->
                                        FocusModeType.entries.getOrNull(idx)?.let { mode ->
                                            if (mode != selectedMode && !hasActiveSession) {
                                                haptics.segmentSwitch()
                                                selectedMode = mode
                                                selectedPhase = FocusSessionPhase.WORK
                                                onUpdateSettings {
                                                    it.copy(
                                                        activeFocusMode = mode.name,
                                                        activeFocusPhase = FocusSessionPhase.WORK.name
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            } else {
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
                                                    onUpdateSettings {
                                                        it.copy(
                                                            activeFocusMode = mode.name,
                                                            activeFocusPhase = FocusSessionPhase.WORK.name
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedMode == FocusModeType.POMODORO) {
                            item(key = "pomodoro_phases") {
                                if (focusUsesEditionSegmented()) {
                                    FocusEditionSegmented(
                                        items = remember {
                                            FocusSessionPhase.entries.map { phase ->
                                                when (phase) {
                                                    FocusSessionPhase.WORK -> "Work"
                                                    FocusSessionPhase.SHORT_BREAK -> "Short Break"
                                                    FocusSessionPhase.LONG_BREAK -> "Long Break"
                                                }
                                            }
                                        },
                                        selectedIndex = FocusSessionPhase.entries.indexOf(selectedPhase),
                                        enabled = !hasActiveSession,
                                        onSelect = { idx ->
                                            FocusSessionPhase.entries.getOrNull(idx)?.let { phase ->
                                                if (phase != selectedPhase && !hasActiveSession) {
                                                    haptics.segmentSwitch()
                                                    selectedPhase = phase
                                                    onUpdateSettings { it.copy(activeFocusPhase = phase.name) }
                                                }
                                            }
                                        }
                                    )
                                } else {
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
                        }

                        // Isolated Timer Hero Card
                        item(key = "timer_hero") {
                            ExecutingCard(elevated = true) {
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
                                                    haptics.buttonPress()
                                                    effPause()
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(ExecutingRadii.pill)
                                            ) {
                                                Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.a11y_pause))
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
                                                Text(stringResource(R.string.ui_finish))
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
                                                    Icon(Icons.Outlined.Stop, contentDescription = stringResource(R.string.a11y_reset), modifier = Modifier.size(18.dp))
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
                                                    Text(stringResource(R.string.ui_5_min_2), color = colors.accent)
                                                }
                                            }
                                            if (selectedPhase != FocusSessionPhase.WORK) {
                                                TextButton(onClick = {
                                                    selectedPhase = FocusSessionPhase.WORK
                                                    effSkipBreak()
                                                }) {
                                                    Text(stringResource(R.string.ui_skip_break), color = colors.textSecondary)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    ExecutingHairlineDivider()
                                    Spacer(Modifier.height(10.dp))

                                    // Quick Protection Bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = openProtectionSheet,
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.surfaceMuted,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Shield,
                                                    contentDescription = null,
                                                    tint = when (capabilities.protectionReadiness) {
                                                        FocusProtectionReadiness.ACTIVE_PROTECTION -> colors.success
                                                        FocusProtectionReadiness.REMINDER_ONLY -> colors.accent
                                                        FocusProtectionReadiness.INTERRUPTED,
                                                        FocusProtectionReadiness.UNSUPPORTED -> colors.danger
                                                        FocusProtectionReadiness.PERMISSION_REQUIRED -> colors.warning
                                                        FocusProtectionReadiness.DISABLED -> colors.textTertiary
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = when (capabilities.protectionReadiness) {
                                                        FocusProtectionReadiness.ACTIVE_PROTECTION ->
                                                            "${blockerMode.label} (${activeProfile.blockedPackages.size})"
                                                        FocusProtectionReadiness.REMINDER_ONLY -> "Reminder-Only"
                                                        FocusProtectionReadiness.DISABLED -> "Protection Off"
                                                        FocusProtectionReadiness.INTERRUPTED -> "Interrupted"
                                                        FocusProtectionReadiness.UNSUPPORTED -> "Unsupported"
                                                        FocusProtectionReadiness.PERMISSION_REQUIRED -> "Setup Needed"
                                                    },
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
                            SectionHeader(title = "LINK EXECUTION TARGET")
                            ExecutingCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.ui_recurring_tasks), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                                                label = if (h.emoji.isNotBlank()) "${h.emoji} ${h.name}" else h.name,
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
                                        Text(stringResource(R.string.ui_priorities), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                                        Text(stringResource(R.string.ui_goals), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                                            Text(stringResource(R.string.ui_auto_credit_linked_task), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Switch(checked = updateLinkedHabitOnComplete, onCheckedChange = { updateLinkedHabitOnComplete = it })
                                        }
                                    }
                                    if (linkedTaskId != null) {
                                        ExecutingHairlineDivider()
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.ui_mark_priority_done_on_completion), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Switch(checked = completeLinkedTaskOnComplete, onCheckedChange = { completeLinkedTaskOnComplete = it })
                                        }
                                    }
                                    if (settings.activeFocusLinkedBlockId > 0L) {
                                        ExecutingHairlineDivider()
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.ui_mark_scheduled_block_done_on_completion), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Switch(
                                                checked = settings.focusAutoCompletePlannerBlock,
                                                onCheckedChange = { checked ->
                                                    onUpdateSettings { it.copy(focusAutoCompletePlannerBlock = checked) }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Today's Quick Summary Footer
                        item(key = "today_quick_stat") {
                            ExecutingCard(
                                onClick = { activeSection = FocusSectionTab.ANALYTICS }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(stringResource(R.string.ui_today_s_deep_work), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                        Text(
                                            "${analytics.todayMinutes}m / ${settings.focusDailyGoalMinutes}m goal · ${analytics.focusStreakDays}d streak",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                    }
                                    Text(stringResource(R.string.ui_insights_2), style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                }
                            }
                        }
                    }

                    FocusSectionTab.ANALYTICS -> {
                        item(key = "analytics_summary") {
                            val goalProgress = (analytics.todayMinutes.toFloat() / settings.focusDailyGoalMinutes.coerceAtLeast(10)).coerceIn(0f, 1f)
                            ExecutingCard(elevated = true) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(stringResource(R.string.ui_daily_focus_target), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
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

                        item(key = "analytics_screen_time") {
                            FocusScreenTimeSection(
                                insights = screenTimeInsights,
                                onGrantUsageAccess = { FocusCapabilities.openUsageAccessSettings(context) },
                                onClearLocalStats = {
                                    onUpdateSettings {
                                        it.copy(
                                            focusDailyUsageHistoryJson = "",
                                            focusInterruptionsJson = ""
                                        )
                                    }
                                    effToast("Local distraction statistics cleared")
                                }
                            )
                        }

                        item(key = "analytics_calendar_heatmap") {
                            FocusCalendarHeatmapCard(
                                sessions = sessions,
                                today = today,
                                firstDayOfWeek = settings.resolvedFirstDayOfWeek(),
                                dailyGoalMinutes = settings.focusDailyGoalMinutes
                            )
                        }

                        item(key = "analytics_7day_bars") {
                            ExecutingCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.ui_last_7_days), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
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
                                ExecutingCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.ui_top_focus_targets), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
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
                                ExecutingCard {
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
                                SectionHeader(title = "FOCUS PROFILES", modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { openProfileEditor(null) }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.ui_new))
                                }
                            }
                        }
                        items(profiles, key = { it.id }) { prof ->
                            val isSelected = prof.id == activeProfile.id
                            ExecutingCard(
                                accentBorder = isSelected,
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
                                            if (prof.id == settings.focusDefaultProfileId) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = colors.surfaceMuted) {
                                                    Text(stringResource(R.string.ui_default), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                            if (prof.provisionalProTag) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = colors.accentSoft) {
                                                    Text(stringResource(R.string.ui_plus), style = MaterialTheme.typography.labelSmall, color = colors.accent, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            "${prof.mode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${prof.durationMinutes}m · ${prof.blockerMode.label} · ${prof.blockedPackages.size} blocked",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { openProfileEditor(prof) }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        if (!prof.isBuiltIn) {
                                            IconButton(onClick = { effDeleteProfile(prof.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete), tint = colors.danger, modifier = Modifier.size(18.dp))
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
                                SectionHeader(title = "SMART FOCUS SCHEDULING", modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { showCreateSchedule = true }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.a11y_add))
                                }
                            }
                        }

                        if (nextScheduledOccurrence != null) {
                            item(key = "next_scheduled_focus") {
                                val (nextRule, triggerAt, deltaMins) = nextScheduledOccurrence
                                val nextProf = profiles.firstOrNull { it.id == nextRule.profileId } ?: activeProfile
                                val deltaLabel = when {
                                    deltaMins < 60 -> "in ${deltaMins.coerceAtLeast(1)}m"
                                    deltaMins < 1440 -> "in ${deltaMins / 60}h ${deltaMins % 60}m"
                                    else -> triggerAt.toLocalDate().toString()
                                }
                                ExecutingCard(accentBorder = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Next Scheduled · $deltaLabel", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                            Text("${nextRule.label} · ${nextProf.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                            Text(
                                                "${formatTime12Hour(nextRule.startMinutes)} – ${formatTime12Hour(nextRule.endMinutes % 1440)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { effSkipScheduleToday(nextRule.id) },
                                            shape = RoundedCornerShape(ExecutingRadii.pill)
                                        ) {
                                            Text(stringResource(R.string.ui_skip_today))
                                        }
                                    }
                                }
                            }
                        }

                        if (schedules.isEmpty()) {
                            item(key = "schedules_empty") {
                                ExecutingCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.ui_no_recurring_focus_windows_yet), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Button(
                                            onClick = { showCreateSchedule = true },
                                            shape = RoundedCornerShape(ExecutingRadii.pill)
                                        ) {
                                            Text(stringResource(R.string.ui_create_first_schedule))
                                        }
                                    }
                                }
                            }
                        } else {
                            items(schedules, key = { it.id }) { rule ->
                                val linkedProf = profiles.firstOrNull { it.id == rule.profileId }?.name ?: "Deep Work"
                                val skippedToday = FocusScheduleEngine.isRuleSkippedOn(rule, today, settings.focusSkippedScheduleKeys)
                                val overnightSuffix = if (rule.endMinutes <= rule.startMinutes) " (overnight)" else ""
                                val skippedSuffix = if (skippedToday) " · Skipped today" else ""
                                ExecutingCard {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(rule.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                            Text(
                                                "${formatTime12Hour(rule.startMinutes)} – ${formatTime12Hour(rule.endMinutes % 1440)}$overnightSuffix · $linkedProf$skippedSuffix",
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
                                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { effDeleteSchedule(rule.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete), tint = colors.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val suggestions = FocusScheduleEngine.suggestFocusBlocksFromPlanner(effPlannerBlocks, habits, today)
                        if (suggestions.isNotEmpty()) {
                            item(key = "planner_suggestions") {
                                ExecutingCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                            Text(stringResource(R.string.ui_today_s_timed_planner_habit_windows), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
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

    discoveryTourFeature?.let { feat ->
        FeatureDiscoveryTourSheet(
            initialFeature = feat,
            onDismiss = { discoveryTourFeature = null }
        )
    }

    proUpsellMessage?.let { message ->
        FocusProUpsellDialog(
            title = FocusPremiumPolicy.UPSELL_TITLE,
            message = message,
            dismissLabel = FocusPremiumPolicy.UPSELL_DISMISS,
            onDismiss = { proUpsellMessage = null }
        )
    }

    if (showProtectionSheet) {
        FocusProtectionSettingsSheet(
            settings = settings,
            activeProfile = activeProfile,
            capabilities = capabilities,
            onUpdateSettings = onUpdateSettings,
            onSaveProfile = effSaveProfile,
            onOpenBlockedApps = { openProfileEditor(activeProfile) },
            onOpenSchedules = { activeSection = FocusSectionTab.SCHEDULES },
            onOpenPermissions = { showOnboardingSheet = true },
            onTriggerEmergencyExit = { effCancel() },
            onDismiss = { showProtectionSheet = false }
        )
    }

    val profToEdit = editingProfile
    if (showCreateProfile || profToEdit != null) {
        FocusProfileEditorSheet(
            initial = profToEdit,
            isDefaultProfile = profToEdit?.id == settings.focusDefaultProfileId,
            onSetDefaultProfile = effSetDefaultProfile,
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
private fun FocusCalendarHeatmapCard(
    sessions: List<FocusSessionEntity>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    dailyGoalMinutes: Int
) {
    val colors = ExecutingTheme.colors
    var selectedRange by rememberSaveable { mutableStateOf(FocusHeatmapRange.WEEKS_12) }
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    val cells = remember(sessions, today, selectedRange, firstDayOfWeek, dailyGoalMinutes) {
        FocusAnalyticsEngine.buildHeatmapCells(
            sessions = sessions,
            today = today,
            range = selectedRange,
            firstDayOfWeek = firstDayOfWeek,
            dailyGoalMinutes = dailyGoalMinutes
        )
    }
    val weeksCount = selectedRange.weeks.coerceAtLeast(1)
    val density = LocalDensity.current
    val cellSize = 14.dp
    val cellGap = 4.dp
    val cellSizePx = with(density) { cellSize.toPx() }
    val cellGapPx = with(density) { cellGap.toPx() }
    val stepPx = cellSizePx + cellGapPx
    val canvasWidthDp = ((cellSize + cellGap) * weeksCount)
    val canvasHeightDp = ((cellSize + cellGap) * 7)
    val scrollState = rememberScrollState()

    val selectedCell = cells.firstOrNull { it.dateIso == selectedDateIso }
    val selectedDaySessions = remember(sessions, selectedDateIso) {
        val iso = selectedDateIso ?: return@remember emptyList()
        sessions.filter { it.dateIso == iso && it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }
    }

    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_focus_calendar_heatmap),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusHeatmapRange.entries.forEach { r ->
                        ExecutingPillChip(
                            label = r.label,
                            selected = selectedRange == r,
                            onClick = { selectedRange = r }
                        )
                    }
                }
            }

            if (sessions.none { it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }) {
                Text(stringResource(R.string.ui_no_focus_sessions_logged_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
                    (0..6).forEach { row ->
                        val day = firstDayOfWeek.plus(row.toLong())
                        Box(
                            modifier = Modifier.height(cellSize),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = day.name.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(canvasWidthDp)
                            .height(canvasHeightDp)
                            .pointerInput(cells, weeksCount) {
                                detectTapGestures { offset ->
                                    val col = (offset.x / stepPx).toInt().coerceIn(0, weeksCount - 1)
                                    val row = (offset.y / stepPx).toInt().coerceIn(0, 6)
                                    val idx = col * 7 + row
                                    val tapped = cells.getOrNull(idx)
                                    if (tapped != null && !tapped.isFuture) {
                                        selectedDateIso = if (selectedDateIso == tapped.dateIso) null else tapped.dateIso
                                    }
                                }
                            }
                    ) {
                        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        cells.forEachIndexed { idx, cell ->
                            val col = idx / 7
                            val row = idx % 7
                            val x = col * stepPx
                            val y = row * stepPx
                            val fill = when {
                                cell.isFuture -> colors.surfaceMuted.copy(alpha = 0.25f)
                                cell.intensity <= 0f -> colors.surfaceMuted
                                cell.intensity < 0.35f -> colors.accent.copy(alpha = 0.30f)
                                cell.intensity < 0.65f -> colors.accent.copy(alpha = 0.58f)
                                cell.intensity < 0.90f -> colors.accent.copy(alpha = 0.82f)
                                else -> colors.accent
                            }
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(x, y),
                                size = Size(cellSizePx, cellSizePx),
                                cornerRadius = corner
                            )
                            if (cell.dateIso == selectedDateIso) {
                                drawRoundRect(
                                    color = colors.textPrimary,
                                    topLeft = Offset(x, y),
                                    size = Size(cellSizePx, cellSizePx),
                                    cornerRadius = corner,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_less), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(Modifier.width(6.dp))
                listOf(0f, 0.30f, 0.58f, 0.82f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (alpha == 0f) colors.surfaceMuted else colors.accent.copy(alpha = alpha))
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.a11y_more), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            }

            if (selectedCell != null) {
                ExecutingHairlineDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${selectedCell.dateIso} · ${selectedCell.minutes}m focused (${selectedCell.completedCount}/${selectedCell.sessionCount} completed)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent
                    )
                    if (selectedDaySessions.isEmpty()) {
                        Text(stringResource(R.string.ui_no_logged_sessions_on_this_date), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        selectedDaySessions.take(5).forEach { s ->
                            val status = if (s.completed) "Completed" else "Saved early"
                            Text(
                                text = "• ${s.label.ifBlank { "Deep Focus" }} — ${(s.elapsedSeconds / 60).coerceAtLeast(1)}m ($status)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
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
