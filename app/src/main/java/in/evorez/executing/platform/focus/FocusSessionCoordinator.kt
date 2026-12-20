package `in`.evorez.executing.platform.focus

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.FocusProfilesCatalog
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

/**
 * Single authoritative, mutex-guarded, idempotent coordinator for Focus session start, pause,
 * extend, background/foreground completion, emergency exit, recovery, and notification/haptic alerts.
 *
 * All UI, ViewModel, ForegroundService, Quick Settings Tile, Shield, Widget, and AlarmReceiver
 * entry points MUST route session lifecycle mutations through here so no session data is ever
 * dropped or double-credited.
 */
object FocusSessionCoordinator {

    private val coordinatorMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    const val COMPLETION_NOTIFICATION_ID = 9002
    const val TILE_FALLBACK_NOTIFICATION_ID = 9003

    /**
     * Minimum elapsed duration in seconds required to persist an interrupted/incomplete
     * Focus session (`completed == false`) to Room history and analytics.
     *
     * Behavior contract:
     * - Completed sessions (`completed == true`) ALWAYS persist regardless of duration.
     * - Early terminations (`completed == false` via Notification End, Emergency Exit,
     *   Stop/Reset, Widget Reset, or session replacement) persist iff
     *   `elapsedSeconds >= MIN_PERSIST_ELAPSED_SECONDS` (10 seconds).
     * - Sub-10-second accidental taps are discarded without polluting session logs,
     *   heatmaps, streaks, or `lastCreditedFocusStartEpochMs`.
     */
    const val MIN_PERSIST_ELAPSED_SECONDS = 10

    @Serializable
    data class PendingFocusSessionPayload(
        val sessionId: String = "",
        val dateIso: String,
        val mode: String,
        val phase: String,
        val plannedSeconds: Int,
        val elapsedSeconds: Int,
        val startedAtMillis: Long,
        val endedAtMillis: Long,
        val completed: Boolean,
        val linkedHabitId: Long? = null,
        val linkedTaskId: Long? = null,
        val linkedGoalId: Long? = null,
        val linkedBlockId: Long? = null,
        val label: String = "",
        val updateLinkedHabit: Boolean = true,
        val completeLinkedTask: Boolean = false,
        val completeLinkedBlock: Boolean = false
    )

    data class StartResult(
        val started: Boolean,
        val foregroundStarted: Boolean,
        val sessionId: String
    )

    data class FinalizeResult(
        val finalized: Boolean,
        val inserted: Boolean,
        val completed: Boolean,
        val elapsedSeconds: Int,
        val autoStartedNext: Boolean,
        val alreadyFinalized: Boolean,
        val updatedHabitId: Long? = null,
        val persistedToPendingFallback: Boolean = false
    )

    suspend fun startOrResume(
        context: Context,
        mode: FocusModeType,
        phase: FocusSessionPhase,
        plannedSeconds: Int,
        linkedHabitId: Long? = null,
        linkedTaskId: Long? = null,
        linkedGoalId: Long? = null,
        linkedBlockId: Long? = null,
        label: String = "",
        profile: FocusProfile? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        nowMonoMs: Long = SystemClock.elapsedRealtime()
    ): StartResult = coordinatorMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        var cur = prefs.getSnapshot()
        val effectiveBlockId = linkedBlockId ?: cur.activeFocusLinkedBlockId.takeIf { it > 0L } ?: -1L
        val targetHabitId = linkedHabitId ?: -1L
        val targetTaskId = linkedTaskId ?: -1L
        val targetGoalId = linkedGoalId ?: -1L

        val sameActiveTarget = cur.activeFocusMode == mode.name &&
            cur.activeFocusPhase == phase.name &&
            cur.activeFocusLinkedHabitId == targetHabitId &&
            cur.activeFocusLinkedTaskId == targetTaskId &&
            cur.activeFocusLinkedGoalId == targetGoalId &&
            cur.activeFocusLinkedBlockId == effectiveBlockId

        // Never reset or overwrite an already-running identical session; keep its monotonic anchor intact.
        if (cur.activeFocusRunning && sameActiveTarget && cur.activeFocusSessionId.isNotBlank()) {
            val fgsStarted = FocusForegroundService.start(appCtx)
            if (mode != FocusModeType.STOPWATCH && cur.activeFocusPlannedSeconds > 0) {
                val runningElapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
                    isRunning = true,
                    startEpochMs = cur.activeFocusStartEpochMs,
                    startElapsedRealtimeMs = cur.activeFocusElapsedRealtimeMs,
                    accumulatedMs = cur.activeFocusAccumulatedMs,
                    nowEpochMs = nowEpochMs,
                    nowElapsedRealtimeMs = nowMonoMs
                )
                val remainingMs = (cur.activeFocusPlannedSeconds * 1000L - runningElapsedMs).coerceAtLeast(1_000L)
                ReminderScheduler.scheduleFocusDeadlineAlarm(
                    context = appCtx,
                    triggerAtMillis = nowEpochMs + remainingMs,
                    sessionId = cur.activeFocusSessionId
                )
            }
            FocusTileService.requestRefresh(appCtx)
            WidgetRefresher.refreshForDomains(appCtx, setOf(WidgetRefreshDomain.FOCUS))
            return@withLock StartResult(
                started = true,
                foregroundStarted = fgsStarted,
                sessionId = cur.activeFocusSessionId
            )
        }

        // If a prior active or paused session holds >= MIN_PERSIST_ELAPSED_SECONDS of valid progress
        // for a different session/target, persist it before starting the replacement session so
        // FocusSessionCoordinator can never silently discard valid session progress.
        if ((cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) && !sameActiveTarget) {
            val priorElapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
                isRunning = cur.activeFocusRunning,
                startEpochMs = cur.activeFocusStartEpochMs,
                startElapsedRealtimeMs = cur.activeFocusElapsedRealtimeMs,
                accumulatedMs = cur.activeFocusAccumulatedMs,
                nowEpochMs = nowEpochMs,
                nowElapsedRealtimeMs = nowMonoMs
            )
            if (priorElapsedMs >= MIN_PERSIST_ELAPSED_SECONDS * 1000L) {
                finalizeLocked(
                    appCtx = appCtx,
                    prefs = prefs,
                    cur = cur,
                    completed = false,
                    updateLinkedHabit = true,
                    completeLinkedTask = false,
                    completeLinkedBlock = null,
                    emitCompletionAlert = false,
                    cancelScheduledAutoContinue = true,
                    appendInterruption = null,
                    expectedSessionId = null,
                    nowEpochMs = nowEpochMs,
                    nowMonoMs = nowMonoMs
                )
                cur = prefs.getSnapshot()
            }
        }

        val isFresh = cur.activeFocusAccumulatedMs <= 0L || cur.activeFocusSessionAnchorMs <= 0L
        val sessionId = if (!isFresh && cur.activeFocusSessionId.isNotBlank()) {
            cur.activeFocusSessionId
        } else {
            UUID.randomUUID().toString()
        }
        val anchor = if (isFresh) nowEpochMs else cur.activeFocusSessionAnchorMs
        val effectiveProfile = profile ?: FocusProtectionRuntime.activeProfileFor(cur)
        val safePlanned = if (mode == FocusModeType.STOPWATCH) 0 else plannedSeconds.coerceAtLeast(60)
        val refreshedBlockId = linkedBlockId ?: cur.activeFocusLinkedBlockId.takeIf { it > 0L } ?: -1L

        prefs.update {
            it.copy(
                activeFocusRunning = true,
                activeFocusSessionId = sessionId,
                activeFocusMode = mode.name,
                activeFocusPhase = phase.name,
                activeFocusStartEpochMs = nowEpochMs,
                activeFocusElapsedRealtimeMs = nowMonoMs,
                activeFocusSessionAnchorMs = anchor,
                activeFocusPlannedSeconds = safePlanned,
                activeFocusLinkedHabitId = targetHabitId,
                activeFocusLinkedTaskId = targetTaskId,
                activeFocusLinkedGoalId = targetGoalId,
                activeFocusLinkedBlockId = refreshedBlockId,
                activeFocusLabel = label,
                activeFocusProfileId = effectiveProfile.id,
                activeFocusBlockerMode = effectiveProfile.blockerMode.name,
                activeFocusAmbientSound = effectiveProfile.ambientSound.name,
                activeFocusAmbientVolume = effectiveProfile.ambientVolume,
                activeFocusCyclesTotal = effectiveProfile.cyclesBeforeLongBreak.coerceIn(1, 8),
                activeFocusAutoStartBreak = effectiveProfile.autoStartBreaks,
                activeFocusAutoStartNext = effectiveProfile.autoStartNextSession
            )
        }

        if (mode != FocusModeType.STOPWATCH && safePlanned > 0) {
            val remainingMs = (safePlanned * 1000L - if (isFresh) 0L else cur.activeFocusAccumulatedMs).coerceAtLeast(1_000L)
            ReminderScheduler.scheduleFocusDeadlineAlarm(
                context = appCtx,
                triggerAtMillis = nowEpochMs + remainingMs,
                sessionId = sessionId
            )
        } else {
            ReminderScheduler.cancelFocusDeadlineAlarm(appCtx)
        }

        val fgsStarted = FocusForegroundService.start(appCtx)
        FocusTileService.requestRefresh(appCtx)
        WidgetRefresher.refreshForDomains(appCtx, setOf(WidgetRefreshDomain.FOCUS))
        StartResult(started = true, foregroundStarted = fgsStarted, sessionId = sessionId)
    }

    /**
     * Starts or resumes the user's configured default profile from the Quick Settings Tile
     * without launching MainActivity when background foreground-service start succeeds.
     * If Android 12+ rejects FGS start from background, rolls back running state cleanly
     * and posts a compliant notification prompt so the tile never shows a false active state.
     */
    suspend fun toggleFromTile(context: Context): StartResult = coordinatorMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val cur = prefs.getSnapshot()
        if (cur.activeFocusRunning) {
            pauseLocked(appCtx, prefs, cur)
            return@withLock StartResult(started = false, foregroundStarted = false, sessionId = cur.activeFocusSessionId)
        }

        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        val profiles = FocusStoreCodec.decodeProfiles(cur.focusProfilesJson)
        val defaultProfile = FocusProfilesCatalog.resolveProfile(profiles, cur.focusDefaultProfileId)
        val resuming = cur.activeFocusAccumulatedMs > 0L
        val activeProfile = if (resuming) FocusProtectionRuntime.activeProfileFor(cur) else defaultProfile
        val mode = if (resuming) {
            runCatching { FocusModeType.valueOf(cur.activeFocusMode) }.getOrDefault(activeProfile.mode)
        } else {
            activeProfile.mode
        }
        val phase = if (resuming) {
            runCatching { FocusSessionPhase.valueOf(cur.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
        } else {
            FocusSessionPhase.WORK
        }
        val plannedSec = if (resuming && cur.activeFocusPlannedSeconds > 0) {
            cur.activeFocusPlannedSeconds
        } else if (mode == FocusModeType.STOPWATCH) {
            0
        } else {
            activeProfile.durationMinutes * 60
        }
        val sessionId = if (resuming && cur.activeFocusSessionId.isNotBlank()) {
            cur.activeFocusSessionId
        } else {
            UUID.randomUUID().toString()
        }
        val anchor = if (!resuming || cur.activeFocusSessionAnchorMs <= 0L) nowEpoch else cur.activeFocusSessionAnchorMs

        val fgsStarted = FocusForegroundService.start(appCtx)
        if (!fgsStarted) {
            postTileFallbackNotification(appCtx, activeProfile.name)
            FocusTileService.requestRefresh(appCtx)
            return@withLock StartResult(started = false, foregroundStarted = false, sessionId = "")
        }

        prefs.update {
            it.copy(
                activeFocusRunning = true,
                activeFocusSessionId = sessionId,
                activeFocusMode = mode.name,
                activeFocusPhase = phase.name,
                activeFocusStartEpochMs = nowEpoch,
                activeFocusElapsedRealtimeMs = nowMono,
                activeFocusSessionAnchorMs = anchor,
                activeFocusPlannedSeconds = plannedSec,
                activeFocusProfileId = activeProfile.id,
                activeFocusBlockerMode = activeProfile.blockerMode.name,
                activeFocusAmbientSound = activeProfile.ambientSound.name,
                activeFocusAmbientVolume = activeProfile.ambientVolume,
                activeFocusCyclesTotal = activeProfile.cyclesBeforeLongBreak.coerceIn(1, 8),
                activeFocusAutoStartBreak = activeProfile.autoStartBreaks,
                activeFocusAutoStartNext = activeProfile.autoStartNextSession,
                activeFocusLabel = if (resuming) it.activeFocusLabel.ifBlank { activeProfile.name } else activeProfile.name
            )
        }
        if (mode != FocusModeType.STOPWATCH && plannedSec > 0) {
            val remainingMs = (plannedSec * 1000L - if (resuming) cur.activeFocusAccumulatedMs else 0L).coerceAtLeast(1_000L)
            ReminderScheduler.scheduleFocusDeadlineAlarm(appCtx, nowEpoch + remainingMs, sessionId)
        }
        FocusTileService.requestRefresh(appCtx)
        WidgetRefresher.refreshForDomains(appCtx, setOf(WidgetRefreshDomain.FOCUS))
        StartResult(started = true, foregroundStarted = true, sessionId = sessionId)
    }

    suspend fun pause(context: Context) = coordinatorMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val cur = prefs.getSnapshot()
        if (!cur.activeFocusRunning) return@withLock
        pauseLocked(appCtx, prefs, cur)
    }

    private suspend fun pauseLocked(appCtx: Context, prefs: PreferencesRepository, cur: AppSettings) {
        val rawElapsed = FocusTimerEngine.computeResilientElapsedMillis(
            isRunning = true,
            startEpochMs = cur.activeFocusStartEpochMs,
            startElapsedRealtimeMs = cur.activeFocusElapsedRealtimeMs,
            accumulatedMs = cur.activeFocusAccumulatedMs,
            nowEpochMs = System.currentTimeMillis(),
            nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
        )
        val mode = runCatching { FocusModeType.valueOf(cur.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
        val cappedMs = if (mode != FocusModeType.STOPWATCH && cur.activeFocusPlannedSeconds > 0) {
            rawElapsed.coerceAtMost(cur.activeFocusPlannedSeconds * 1000L)
        } else {
            rawElapsed
        }
        prefs.update {
            it.copy(
                activeFocusRunning = false,
                activeFocusStartEpochMs = 0L,
                activeFocusElapsedRealtimeMs = 0L,
                activeFocusAccumulatedMs = cappedMs
            )
        }
        ReminderScheduler.cancelFocusDeadlineAlarm(appCtx)
        FocusAmbientAudioEngine.stop(appCtx)
        FocusForegroundService.stop(appCtx)
        FocusTileService.requestRefresh(appCtx)
        WidgetRefresher.refreshForDomains(appCtx, setOf(WidgetRefreshDomain.FOCUS))
    }

    suspend fun extendMinutes(context: Context, minutes: Int = 5) = coordinatorMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val cur = prefs.getSnapshot()
        val mode = runCatching { FocusModeType.valueOf(cur.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
        if (mode == FocusModeType.STOPWATCH) return@withLock
        val updatedPlanned = FocusTimerEngine.extendPlannedSeconds(cur.activeFocusPlannedSeconds, minutes)
        prefs.update { it.copy(activeFocusPlannedSeconds = updatedPlanned) }
        if (cur.activeFocusRunning) {
            val nowEpoch = System.currentTimeMillis()
            val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
                isRunning = true,
                startEpochMs = cur.activeFocusStartEpochMs,
                startElapsedRealtimeMs = cur.activeFocusElapsedRealtimeMs,
                accumulatedMs = cur.activeFocusAccumulatedMs,
                nowEpochMs = nowEpoch,
                nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
            )
            val remainingMs = (updatedPlanned * 1000L - elapsedMs).coerceAtLeast(1_000L)
            ReminderScheduler.scheduleFocusDeadlineAlarm(
                appCtx,
                nowEpoch + remainingMs,
                cur.activeFocusSessionId
            )
        }
    }

    /**
     * Authoritative, idempotent session finalizer.
     * Persists elapsed time BEFORE clearing active state (and buffers to DataStore if Room fails),
     * preventing duplicate entries and never blocking Emergency Exit.
     */
    suspend fun finalizeSession(
        context: Context,
        completed: Boolean,
        updateLinkedHabit: Boolean,
        completeLinkedTask: Boolean = false,
        completeLinkedBlock: Boolean? = null,
        emitCompletionAlert: Boolean = completed,
        cancelScheduledAutoContinue: Boolean = false,
        appendInterruption: FocusInterruptionEvent? = null,
        expectedSessionId: String? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        nowMonoMs: Long = SystemClock.elapsedRealtime()
    ): FinalizeResult = coordinatorMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        val cur = prefs.getSnapshot()
        finalizeLocked(
            appCtx = appCtx,
            prefs = prefs,
            cur = cur,
            completed = completed,
            updateLinkedHabit = updateLinkedHabit,
            completeLinkedTask = completeLinkedTask,
            completeLinkedBlock = completeLinkedBlock,
            emitCompletionAlert = emitCompletionAlert,
            cancelScheduledAutoContinue = cancelScheduledAutoContinue,
            appendInterruption = appendInterruption,
            expectedSessionId = expectedSessionId,
            nowEpochMs = nowEpochMs,
            nowMonoMs = nowMonoMs
        )
    }

    private suspend fun finalizeLocked(
        appCtx: Context,
        prefs: PreferencesRepository,
        cur: AppSettings,
        completed: Boolean,
        updateLinkedHabit: Boolean,
        completeLinkedTask: Boolean,
        completeLinkedBlock: Boolean?,
        emitCompletionAlert: Boolean,
        cancelScheduledAutoContinue: Boolean,
        appendInterruption: FocusInterruptionEvent?,
        expectedSessionId: String?,
        nowEpochMs: Long,
        nowMonoMs: Long
    ): FinalizeResult {
        if (!expectedSessionId.isNullOrBlank() &&
            cur.activeFocusSessionId.isNotBlank() &&
            cur.activeFocusSessionId != expectedSessionId
        ) {
            return FinalizeResult(
                finalized = false,
                inserted = false,
                completed = false,
                elapsedSeconds = 0,
                autoStartedNext = false,
                alreadyFinalized = true
            )
        }

        if (!cur.activeFocusRunning && cur.activeFocusAccumulatedMs <= 0L && cur.activeFocusStartEpochMs <= 0L) {
            if (appendInterruption != null) {
                prefs.update {
                    it.copy(focusInterruptionsJson = FocusStoreCodec.appendInterruption(it.focusInterruptionsJson, appendInterruption))
                }
            }
            return FinalizeResult(
                finalized = false,
                inserted = false,
                completed = false,
                elapsedSeconds = 0,
                autoStartedNext = false,
                alreadyFinalized = true
            )
        }

        // Flush any earlier pending session before writing a new one so buffered progress is never overwritten.
        var workingSettings = cur
        if (workingSettings.focusPendingSessionJson.isNotBlank()) {
            if (replayPendingPayloadLocked(appCtx, prefs, workingSettings)) {
                workingSettings = prefs.getSnapshot()
            }
        }

        val now = nowEpochMs
        val nowMono = nowMonoMs
        val rawElapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
            isRunning = workingSettings.activeFocusRunning,
            startEpochMs = workingSettings.activeFocusStartEpochMs,
            startElapsedRealtimeMs = workingSettings.activeFocusElapsedRealtimeMs,
            accumulatedMs = workingSettings.activeFocusAccumulatedMs,
            nowEpochMs = now,
            nowElapsedRealtimeMs = nowMono
        )
        val mode = runCatching { FocusModeType.valueOf(workingSettings.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
        val phase = runCatching { FocusSessionPhase.valueOf(workingSettings.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
        val elapsedSec = FocusTimerEngine.computeCappedElapsedSeconds(mode, workingSettings.activeFocusPlannedSeconds, rawElapsedMs)
        val sessionStartEpoch = workingSettings.activeFocusSessionAnchorMs.takeIf { it > 0L }
            ?: workingSettings.activeFocusStartEpochMs.takeIf { it > 0L }
            ?: (now - rawElapsedMs).coerceAtLeast(1L)
        val todayIso = LocalDate.now().toString()
        val alreadyCredited = sessionStartEpoch > 0L && workingSettings.lastCreditedFocusStartEpochMs == sessionStartEpoch
        val shouldCompleteLinkedBlock = completeLinkedBlock ?: workingSettings.focusAutoCompletePlannerBlock

        val db = ExecutingDatabase.getInstance(appCtx)
        val repo = ExecutingRepository(db)
        var inserted = false
        var bufferedPendingJson = ""
        var updatedHabitId: Long? = null
        var didAttemptPersist = false

        if ((elapsedSec >= MIN_PERSIST_ELAPSED_SECONDS || completed) && !alreadyCredited) {
            didAttemptPersist = true
            val highest = workingSettings.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val session = FocusSessionEntity(
                dateIso = todayIso,
                mode = mode,
                phase = phase,
                plannedSeconds = workingSettings.activeFocusPlannedSeconds,
                elapsedSeconds = elapsedSec,
                startedAtMillis = sessionStartEpoch,
                endedAtMillis = now,
                completed = completed,
                linkedHabitId = workingSettings.activeFocusLinkedHabitId.takeIf { it > 0L },
                linkedTaskId = workingSettings.activeFocusLinkedTaskId.takeIf { it > 0L },
                linkedGoalId = workingSettings.activeFocusLinkedGoalId.takeIf { it > 0L },
                linkedBlockId = workingSettings.activeFocusLinkedBlockId.takeIf { it > 0L },
                label = workingSettings.activeFocusLabel
            )
            val persistResult = runCatching {
                val didInsert = repo.recordFocusSessionAndCreditHabitOnce(
                    session = session,
                    updateLinkedHabit = updateLinkedHabit && phase == FocusSessionPhase.WORK,
                    highestObservedDate = highest,
                    waterCupSizeMl = workingSettings.waterCupSizeMl
                )
                if (didInsert && updateLinkedHabit && workingSettings.activeFocusLinkedHabitId > 0L && phase == FocusSessionPhase.WORK) {
                    prefs.recordObservedDateIfHigher(todayIso)
                    updatedHabitId = workingSettings.activeFocusLinkedHabitId
                }
                if (didInsert && completeLinkedTask && workingSettings.activeFocusLinkedTaskId > 0L && phase == FocusSessionPhase.WORK) {
                    val linkedTask = repo.getTask(workingSettings.activeFocusLinkedTaskId)
                    if (linkedTask != null && !linkedTask.isCompleted) {
                        repo.toggleTask(linkedTask)
                    }
                }
                if (didInsert && completed && shouldCompleteLinkedBlock && workingSettings.activeFocusLinkedBlockId > 0L && phase == FocusSessionPhase.WORK) {
                    val linkedBlock = repo.getPlannerBlock(workingSettings.activeFocusLinkedBlockId)
                    if (linkedBlock != null && !linkedBlock.isCompleted) {
                        repo.togglePlannerBlock(linkedBlock)
                    }
                }
                didInsert
            }
            if (persistResult.isSuccess) {
                inserted = persistResult.getOrDefault(false)
            } else {
                // Non-blocking fallback: buffer payload in DataStore so emergency exit never hangs/fails
                // and recovery replays the write cleanly on next start.
                val payload = PendingFocusSessionPayload(
                    sessionId = workingSettings.activeFocusSessionId,
                    dateIso = todayIso,
                    mode = mode.name,
                    phase = phase.name,
                    plannedSeconds = workingSettings.activeFocusPlannedSeconds,
                    elapsedSeconds = elapsedSec,
                    startedAtMillis = sessionStartEpoch,
                    endedAtMillis = now,
                    completed = completed,
                    linkedHabitId = workingSettings.activeFocusLinkedHabitId.takeIf { it > 0L },
                    linkedTaskId = workingSettings.activeFocusLinkedTaskId.takeIf { it > 0L },
                    linkedGoalId = workingSettings.activeFocusLinkedGoalId.takeIf { it > 0L },
                    linkedBlockId = workingSettings.activeFocusLinkedBlockId.takeIf { it > 0L },
                    label = workingSettings.activeFocusLabel,
                    updateLinkedHabit = updateLinkedHabit && phase == FocusSessionPhase.WORK,
                    completeLinkedTask = completeLinkedTask && phase == FocusSessionPhase.WORK,
                    completeLinkedBlock = shouldCompleteLinkedBlock && phase == FocusSessionPhase.WORK
                )
                bufferedPendingJson = runCatching { json.encodeToString(payload) }.getOrDefault("")
            }
        }

        val profile = FocusProtectionRuntime.activeProfileFor(workingSettings)
        val (nextPhase, nextCycle) = if (mode == FocusModeType.POMODORO) {
            FocusTimerEngine.nextPomodoroPhase(phase, workingSettings.activeFocusCycleIndex, workingSettings.activeFocusCyclesTotal)
        } else {
            FocusSessionPhase.WORK to 1
        }
        val shouldAutoStartNext = !cancelScheduledAutoContinue &&
            completed &&
            mode == FocusModeType.POMODORO &&
            ((phase == FocusSessionPhase.WORK && workingSettings.activeFocusAutoStartBreak) ||
                (phase != FocusSessionPhase.WORK && workingSettings.activeFocusAutoStartNext))

        var autoStartedNext = false
        val newCreditedAnchor = if (didAttemptPersist && sessionStartEpoch > 0L) {
            sessionStartEpoch
        } else {
            workingSettings.lastCreditedFocusStartEpochMs
        }
        if (shouldAutoStartNext) {
            val nextNow = System.currentTimeMillis()
            val nextMono = SystemClock.elapsedRealtime()
            val nextSessionId = UUID.randomUUID().toString()
            val nextPlanned = when (nextPhase) {
                FocusSessionPhase.WORK -> profile.durationMinutes * 60
                FocusSessionPhase.SHORT_BREAK -> profile.shortBreakMinutes * 60
                FocusSessionPhase.LONG_BREAK -> profile.longBreakMinutes * 60
            }.coerceAtLeast(60)
            prefs.update {
                it.copy(
                    activeFocusRunning = true,
                    activeFocusSessionId = nextSessionId,
                    activeFocusPhase = nextPhase.name,
                    activeFocusCycleIndex = nextCycle,
                    activeFocusPlannedSeconds = nextPlanned,
                    activeFocusStartEpochMs = nextNow,
                    activeFocusElapsedRealtimeMs = nextMono,
                    activeFocusAccumulatedMs = 0L,
                    activeFocusSessionAnchorMs = nextNow,
                    lastCreditedFocusStartEpochMs = newCreditedAnchor,
                    focusPendingSessionJson = bufferedPendingJson.ifBlank { it.focusPendingSessionJson },
                    focusInterruptionsJson = appendInterruption?.let { ev ->
                        FocusStoreCodec.appendInterruption(it.focusInterruptionsJson, ev)
                    } ?: it.focusInterruptionsJson
                )
            }
            ReminderScheduler.scheduleFocusDeadlineAlarm(appCtx, nextNow + nextPlanned * 1000L, nextSessionId)
            val fgsStarted = FocusForegroundService.start(appCtx)
            if (!fgsStarted) {
                // Background start restricted: preserve staged next phase as paused ready state
                prefs.update {
                    it.copy(
                        activeFocusRunning = false,
                        activeFocusStartEpochMs = 0L,
                        activeFocusElapsedRealtimeMs = 0L
                    )
                }
                ReminderScheduler.cancelFocusDeadlineAlarm(appCtx)
            } else {
                autoStartedNext = true
            }
        } else {
            prefs.update {
                it.copy(
                    activeFocusRunning = false,
                    activeFocusSessionId = "",
                    activeFocusStartEpochMs = 0L,
                    activeFocusElapsedRealtimeMs = 0L,
                    activeFocusAccumulatedMs = 0L,
                    activeFocusSessionAnchorMs = 0L,
                    activeFocusLinkedBlockId = -1L,
                    activeFocusPhase = if (completed && mode == FocusModeType.POMODORO) nextPhase.name else FocusSessionPhase.WORK.name,
                    activeFocusCycleIndex = if (completed && mode == FocusModeType.POMODORO) nextCycle else 1,
                    lastCreditedFocusStartEpochMs = newCreditedAnchor,
                    focusPendingSessionJson = bufferedPendingJson.ifBlank { it.focusPendingSessionJson },
                    focusInterruptionsJson = appendInterruption?.let { ev ->
                        FocusStoreCodec.appendInterruption(it.focusInterruptionsJson, ev)
                    } ?: it.focusInterruptionsJson
                )
            }
            ReminderScheduler.cancelFocusDeadlineAlarm(appCtx)
            FocusAmbientAudioEngine.stop(appCtx)
            FocusForegroundService.stop(appCtx)
            FocusProtectionRuntime.clearAllowances()
        }

        if (emitCompletionAlert && completed) {
            emitCompletionSignals(appCtx, workingSettings, phase, elapsedSec, nextPhase)
        }

        FocusTileService.requestRefresh(appCtx)
        val domains = if (updatedHabitId != null) {
            setOf(WidgetRefreshDomain.FOCUS, WidgetRefreshDomain.HABITS)
        } else {
            setOf(WidgetRefreshDomain.FOCUS)
        }
        WidgetRefresher.refreshForDomains(appCtx, domains)
        updatedHabitId?.let { hid ->
            ReminderScheduler.rescheduleHabitReminder(appCtx, hid)
        }

        return FinalizeResult(
            finalized = true,
            inserted = inserted,
            completed = completed,
            elapsedSeconds = elapsedSec,
            autoStartedNext = autoStartedNext,
            alreadyFinalized = false,
            updatedHabitId = updatedHabitId,
            persistedToPendingFallback = bufferedPendingJson.isNotBlank()
        )
    }

    private suspend fun replayPendingPayloadLocked(
        appCtx: Context,
        prefs: PreferencesRepository,
        cur: AppSettings
    ): Boolean {
        if (cur.focusPendingSessionJson.isBlank()) return true
        val payload = runCatching {
            json.decodeFromString<PendingFocusSessionPayload>(cur.focusPendingSessionJson)
        }.getOrNull()
        if (payload == null) {
            prefs.update { it.copy(focusPendingSessionJson = "") }
            return true
        }
        val repo = ExecutingRepository(ExecutingDatabase.getInstance(appCtx))
        val highest = cur.streakHighestObservedDateIso
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val mode = runCatching { FocusModeType.valueOf(payload.mode) }.getOrDefault(FocusModeType.POMODORO)
        val phase = runCatching { FocusSessionPhase.valueOf(payload.phase) }.getOrDefault(FocusSessionPhase.WORK)
        val success = runCatching {
            val inserted = repo.recordFocusSessionAndCreditHabitOnce(
                session = FocusSessionEntity(
                    dateIso = payload.dateIso,
                    mode = mode,
                    phase = phase,
                    plannedSeconds = payload.plannedSeconds,
                    elapsedSeconds = payload.elapsedSeconds,
                    startedAtMillis = payload.startedAtMillis,
                    endedAtMillis = payload.endedAtMillis,
                    completed = payload.completed,
                    linkedHabitId = payload.linkedHabitId,
                    linkedTaskId = payload.linkedTaskId,
                    linkedGoalId = payload.linkedGoalId,
                    linkedBlockId = payload.linkedBlockId,
                    label = payload.label
                ),
                updateLinkedHabit = payload.updateLinkedHabit,
                highestObservedDate = highest,
                waterCupSizeMl = cur.waterCupSizeMl
            )
            if (inserted && payload.updateLinkedHabit) {
                prefs.recordObservedDateIfHigher(payload.dateIso)
            }
            if (inserted && payload.completeLinkedTask && payload.linkedTaskId != null) {
                val task = repo.getTask(payload.linkedTaskId)
                if (task != null && !task.isCompleted) repo.toggleTask(task)
            }
            if (inserted && payload.completed && payload.completeLinkedBlock && payload.linkedBlockId != null) {
                val block = repo.getPlannerBlock(payload.linkedBlockId)
                if (block != null && !block.isCompleted) repo.togglePlannerBlock(block)
            }
            true
        }.getOrDefault(false)
        if (success) {
            prefs.update { it.copy(focusPendingSessionJson = "") }
        }
        return success
    }

    /**
     * Replays any buffered failed-write pending session and finalizes any backgrounded countdown
     * whose deadline already expired before process restart.
     */
    suspend fun recoverOnStart(context: Context) {
        val appCtx = context.applicationContext
        val prefs = PreferencesRepository(appCtx)
        coordinatorMutex.withLock {
            val cur = prefs.getSnapshot()
            replayPendingPayloadLocked(appCtx, prefs, cur)
        }

        val curAfter = prefs.getSnapshot()
        if (curAfter.activeFocusRunning) {
            val mode = runCatching { FocusModeType.valueOf(curAfter.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
            val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
                isRunning = true,
                startEpochMs = curAfter.activeFocusStartEpochMs,
                startElapsedRealtimeMs = curAfter.activeFocusElapsedRealtimeMs,
                accumulatedMs = curAfter.activeFocusAccumulatedMs,
                nowEpochMs = System.currentTimeMillis(),
                nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
            )
            if (FocusTimerEngine.isCountdownFinished(mode, curAfter.activeFocusPlannedSeconds, elapsedMs)) {
                finalizeSession(
                    context = appCtx,
                    completed = true,
                    updateLinkedHabit = true,
                    completeLinkedTask = false,
                    emitCompletionAlert = false
                )
            } else {
                // Re-arm deadline alarm & service cleanly after process recreation
                if (mode != FocusModeType.STOPWATCH && curAfter.activeFocusPlannedSeconds > 0) {
                    val remainingMs = (curAfter.activeFocusPlannedSeconds * 1000L - elapsedMs).coerceAtLeast(1_000L)
                    ReminderScheduler.scheduleFocusDeadlineAlarm(
                        appCtx,
                        System.currentTimeMillis() + remainingMs,
                        curAfter.activeFocusSessionId
                    )
                }
                FocusForegroundService.start(appCtx)
                FocusTileService.requestRefresh(appCtx)
            }
        }
    }

    private fun emitCompletionSignals(
        context: Context,
        settings: AppSettings,
        completedPhase: FocusSessionPhase,
        elapsedSec: Int,
        nextPhase: FocusSessionPhase
    ) {
        if (settings.focusSoundEnabled) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        }
        if (settings.focusHapticsEnabled) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if (settings.focusCompletionAlertEnabled && NotificationChannels.hasNotificationPermission(context)) {
            val hasPostPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (hasPostPerm) {
                runCatching {
                    NotificationChannels.ensureCreated(context)
                    val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                    val mins = (elapsedSec / 60).coerceAtLeast(1)
                    val title = if (hideDetails) {
                        "Focus interval complete"
                    } else when (completedPhase) {
                        FocusSessionPhase.WORK -> "${settings.activeFocusLabel.ifBlank { "Focus" }} complete"
                        FocusSessionPhase.SHORT_BREAK -> "Short break complete"
                        FocusSessionPhase.LONG_BREAK -> "Long break complete"
                    }
                    val body = if (hideDetails) {
                        "Tap to review your focus timer."
                    } else if (completedPhase == FocusSessionPhase.WORK) {
                        "$mins min logged · Next: ${nextPhase.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }}"
                    } else {
                        "Ready for your next focus interval."
                    }
                    val openPi = FocusTileService.openFocusActivityIntent(context)
                    val notif = NotificationCompat.Builder(context, NotificationChannels.FOCUS_ALERT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_stat_executing)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setContentIntent(openPi)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setVisibility(if (hideDetails) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                        .build()
                    NotificationManagerCompat.from(context).notify(COMPLETION_NOTIFICATION_ID, notif)
                }
            }
        }
    }

    private fun postTileFallbackNotification(context: Context, profileName: String) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        val hasPostPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!hasPostPerm) return
        runCatching {
            NotificationChannels.ensureCreated(context)
            val openPi = FocusTileService.openFocusActivityIntent(context)
            val notif = NotificationCompat.Builder(context, NotificationChannels.FOCUS_ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_executing)
                .setContentTitle("Open EXECUTING to start Focus")
                .setContentText("Android paused background timer start for $profileName. Tap to begin.")
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            NotificationManagerCompat.from(context).notify(TILE_FALLBACK_NOTIFICATION_ID, notif)
        }
    }
}
