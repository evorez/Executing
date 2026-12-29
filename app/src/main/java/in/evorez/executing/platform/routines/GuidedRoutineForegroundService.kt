package `in`.evorez.executing.platform.routines

import `in`.evorez.executing.core.BackgroundWork

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.GuidedRoutineSessionState
import `in`.evorez.executing.domain.engine.formatDurationClock
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Lightweight foreground service for Guided Routine Mode providing lockscreen & shade controls
 * (Pause/Resume, Skip, Stop) and accurate step progression while backgrounded, without polling
 * when paused or duplicating timers/notifications.
 */
class GuidedRoutineForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + BackgroundWork.exceptionHandler)
    private var monitorJob: Job? = null
    private var lastSignature: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureCreated(this)
        if (!SessionWorkspaceBinder.isBound(applicationContext)) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Always satisfy Android 12+ foreground-service start contract before branching/stopping.
        val initial = buildNotification(
            title = "Guided Routine",
            content = "Routine in progress",
            isPaused = false,
            hideContent = true
        )
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, initial, fgsType)

        when (intent?.action) {
            ACTION_STOP -> {
                handleStop()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_RESUME -> {
                handlePauseResume()
                return START_STICKY
            }
            ACTION_SKIP -> {
                handleSkip()
            }
        }

        startMonitor()
        return START_STICKY
    }

    private fun startMonitor() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            val prefsRepo = PreferencesRepository(applicationContext)
            while (isActive) {
                val settings = prefsRepo.getSnapshot()
                val state = GuidedRoutineEngine.decodeState(settings.guidedRoutineStateJson)
                if (state == null || state.phase == GuidedRoutinePhase.IDLE || state.phase == GuidedRoutinePhase.COMPLETED) {
                    stopServiceCleanly()
                    break
                }

                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                val effective = GuidedRoutineEngine.sessionMutex.withLock {
                    val latestSettings = prefsRepo.getSnapshot()
                    val latestState = GuidedRoutineEngine.decodeState(latestSettings.guidedRoutineStateJson)
                        ?: return@withLock null
                    if (latestState.phase == GuidedRoutinePhase.IDLE || latestState.phase == GuidedRoutinePhase.COMPLETED) {
                        return@withLock latestState
                    }
                    val todayIso = LocalDate.now().toString()
                    val routineExists = ExecutingDatabase.getInstance(applicationContext)
                        .routineDao()
                        .getRoutine(latestState.routineId) != null
                    if (!routineExists || latestState.dateIso != todayIso) {
                        prefsRepo.update { cur -> cur.copy(guidedRoutineStateJson = "") }
                        return@withLock null
                    }
                    val ticked = GuidedRoutineEngine.tick(latestState, nowRt, nowWall)
                    if (ticked.state != latestState) {
                        if (ticked.partialDurationCreditHabitId != null && ticked.partialDurationDeltaSeconds > 0) {
                            creditPartialDurationIfDurationHabit(
                                routineId = latestState.routineId,
                                habitId = ticked.partialDurationCreditHabitId,
                                deltaSeconds = ticked.partialDurationDeltaSeconds,
                                dateIso = latestState.dateIso
                            )
                        }
                        prefsRepo.update { cur ->
                            cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(ticked.state))
                        }
                    }
                    ticked.state
                }

                if (effective == null || effective.phase == GuidedRoutinePhase.COMPLETED || effective.phase == GuidedRoutinePhase.IDLE) {
                    stopServiceCleanly()
                    break
                }

                val step = effective.currentStep
                val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                val isPaused = effective.phase == GuidedRoutinePhase.PAUSED_STEP
                val title = if (hideDetails) {
                    "Guided Routine"
                } else {
                    "${effective.routineName} · ${effective.currentStepIndex + 1}/${effective.steps.size}"
                }
                val content = if (hideDetails) {
                    if (isPaused) "Routine paused" else "Step ${effective.currentStepIndex + 1} of ${effective.steps.size}"
                } else {
                    when (effective.phase) {
                        GuidedRoutinePhase.TRANSITION_COUNTDOWN -> {
                            val sec = GuidedRoutineEngine.transitionRemainingSeconds(effective, nowRt, nowWall)
                            "Next: ${effective.nextStep?.title.orEmpty()} in ${sec}s"
                        }
                        GuidedRoutinePhase.PAUSED_STEP -> "Paused · ${step?.title.orEmpty()}"
                        else -> {
                            if (step?.isTimed == true) {
                                val rem = GuidedRoutineEngine.currentStepRemainingSeconds(effective, nowRt, nowWall)
                                "${step.title} · ${formatDurationClock(rem)} left"
                            } else {
                                "${step?.title.orEmpty()} · Manual step"
                            }
                        }
                    }
                }

                val sig = "$title|$content|$isPaused"
                if (sig != lastSignature) {
                    lastSignature = sig
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(title, content, isPaused, hideDetails))
                }

                delay(if (isPaused) 30_000L else 1_000L)
            }
        }
    }

    private suspend fun creditPartialDurationIfDurationHabit(
        routineId: Long,
        habitId: Long,
        deltaSeconds: Int,
        dateIso: String
    ) {
        val db = ExecutingDatabase.getInstance(applicationContext)
        if (db.routineDao().getRoutine(routineId) == null) return
        val repo = ExecutingRepository(db)
        val habit = db.habitDao().getHabit(habitId) ?: return
        if (habit.isArchived || habit.type != HabitType.DURATION) return
        val deltaMin = deltaSeconds / 60.0
        if (deltaMin <= 0.0) return
        val safeDate = dateIso.ifBlank { LocalDate.now().toString() }
        repo.incrementHabitValueGuarded(
            habitId = habit.id,
            dateIso = safeDate,
            delta = deltaMin
        )
    }

    private fun handlePauseResume() {
        scope.launch {
            val prefsRepo = PreferencesRepository(applicationContext)
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            GuidedRoutineEngine.sessionMutex.withLock {
                prefsRepo.update { cur ->
                    val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                    val updated = if (state.phase == GuidedRoutinePhase.PAUSED_STEP) {
                        GuidedRoutineEngine.resume(state, nowRt, nowWall)
                    } else {
                        GuidedRoutineEngine.pause(state, nowRt, nowWall)
                    }
                    cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
                }
            }
            lastSignature = null
            // Restart monitor immediately so lockscreen notification updates without waiting on paused delay.
            startMonitor()
        }
    }

    private fun handleSkip() {
        scope.launch {
            val prefsRepo = PreferencesRepository(applicationContext)
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
                val outcome = GuidedRoutineEngine.sessionMutex.withLock {
                val curSettings = prefsRepo.getSnapshot()
                val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock null
                val todayIso = LocalDate.now().toString()
                val routineExists = ExecutingDatabase.getInstance(applicationContext)
                    .routineDao()
                    .getRoutine(state.routineId) != null
                if (!routineExists || state.dateIso != todayIso) {
                    prefsRepo.update { it.copy(guidedRoutineStateJson = "") }
                    return@withLock null
                }
                val out = GuidedRoutineEngine.skipCurrentStep(state, nowRt, nowWall)
                if (out.partialDurationCreditHabitId != null && out.partialDurationDeltaSeconds > 0) {
                    creditPartialDurationIfDurationHabit(
                        routineId = state.routineId,
                        habitId = out.partialDurationCreditHabitId,
                        deltaSeconds = out.partialDurationDeltaSeconds,
                        dateIso = state.dateIso
                    )
                }
                prefsRepo.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(out.state)) }
                out
            } ?: run {
                stopServiceCleanly()
                return@launch
            }
            lastSignature = null
            if (outcome.routineCompleted) stopServiceCleanly() else startMonitor()
        }
    }

    private fun handleStop() {
        scope.launch {
            val prefsRepo = PreferencesRepository(applicationContext)
            GuidedRoutineEngine.sessionMutex.withLock {
                prefsRepo.update { it.copy(guidedRoutineStateJson = "") }
            }
            stopServiceCleanly()
        }
    }

    private fun stopServiceCleanly() {
        monitorJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(
        title: String,
        content: String,
        isPaused: Boolean,
        hideContent: Boolean
    ): android.app.Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "routines")
        }
        val openPi = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumePi = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            Intent(this, GuidedRoutineForegroundService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val skipPi = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 2,
            Intent(this, GuidedRoutineForegroundService::class.java).apply { action = ACTION_SKIP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 3,
            Intent(this, GuidedRoutineForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NotificationChannels.FOCUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_executing)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openPi)
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .setVisibility(if (hideContent) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, if (isPaused) "Resume" else "Pause", pauseResumePi)
            .addAction(0, "Skip", skipPi)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 850_001
        const val ACTION_START_OR_SYNC = "in.evorez.executing.action.GUIDED_ROUTINE_SYNC"
        const val ACTION_PAUSE_RESUME = "in.evorez.executing.action.GUIDED_ROUTINE_PAUSE_RESUME"
        const val ACTION_SKIP = "in.evorez.executing.action.GUIDED_ROUTINE_SKIP"
        const val ACTION_STOP = "in.evorez.executing.action.GUIDED_ROUTINE_STOP"

        fun sync(context: Context, state: GuidedRoutineSessionState?, settings: AppSettings) {
            if (!NotificationChannels.hasNotificationPermission(context) || !settings.notificationsEnabled) {
                if (state == null || state.phase == GuidedRoutinePhase.IDLE || state.phase == GuidedRoutinePhase.COMPLETED) {
                    stop(context)
                }
                return
            }
            if (state == null || state.phase == GuidedRoutinePhase.IDLE || state.phase == GuidedRoutinePhase.COMPLETED) {
                stop(context)
            } else {
                val intent = Intent(context, GuidedRoutineForegroundService::class.java).apply {
                    action = ACTION_START_OR_SYNC
                }
                runCatching { ContextCompat.startForegroundService(context, intent) }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, GuidedRoutineForegroundService::class.java))
            }
        }
    }
}
