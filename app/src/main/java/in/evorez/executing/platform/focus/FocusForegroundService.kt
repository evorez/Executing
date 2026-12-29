package `in`.evorez.executing.platform.focus

import `in`.evorez.executing.core.BackgroundWork

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusInterventionKind
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusSessionPhase
import java.time.LocalDateTime
import `in`.evorez.executing.platform.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps the Focus Mode chronometer notification, Quick Settings tile sync and the UsageStats
 * distraction guard updated accurately using persisted monotonic + wall-clock timestamps.
 * (Ambient audio playback was removed with the feature itself.)
 */
class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + BackgroundWork.exceptionHandler)
    private var settingsJob: Job? = null
    private var monitorJob: Job? = null

    @Volatile
    private var latestSettings: AppSettings? = null

    @Volatile
    private var lastNotificationSignature: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureCreated(this)

        when (intent?.action) {
            ACTION_STOP -> {
                stopTickerAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                handlePauseAction()
                return START_NOT_STICKY
            }
            ACTION_ADD_5M -> {
                handleAddFiveMinutes()
            }
            ACTION_END -> {
                handleEndAction()
                return START_NOT_STICKY
            }
        }

        val initialNotification = buildNotification(
            title = "Focus session active",
            content = "Stay locked in.",
            chronometerTargetMs = null,
            isCountdown = false,
            hideContent = true
        )
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, initialNotification, fgsType)
        startMonitor()
        FocusTileService.requestRefresh(this)
        return START_STICKY
    }

    /** Lockscreen buttons re-enter the service through exactly the same actions as the notification. */
    private fun dispatchSessionAction(action: String) {
        startService(buildActionIntent(this, action))
    }

    private fun handlePauseAction() {
        serviceScope.launch {
            FocusSessionCoordinator.pause(applicationContext)
            stopTickerAndSelf()
        }
    }

    private fun handleAddFiveMinutes() {
        serviceScope.launch {
            FocusSessionCoordinator.extendMinutes(applicationContext, 5)
            lastNotificationSignature = null
        }
    }

    private fun handleEndAction() {
        serviceScope.launch {
            FocusSessionCoordinator.finalizeSession(
                context = applicationContext,
                completed = false,
                updateLinkedHabit = true,
                completeLinkedTask = false,
                emitCompletionAlert = false,
                cancelScheduledAutoContinue = true
            )
            stopTickerAndSelf()
        }
    }

    private fun startMonitor() {
        settingsJob?.cancel()
        monitorJob?.cancel()
        val prefsRepo = PreferencesRepository(applicationContext)

        settingsJob = serviceScope.launch {
            prefsRepo.settingsFlow.collect { s ->
                latestSettings = s
                if (!s.activeFocusRunning) {
                    stopTickerAndSelf()
                    return@collect
                }
                updateNotificationIfNeeded(s)
            }
        }

        monitorJob = serviceScope.launch {
            if (latestSettings == null) {
                latestSettings = prefsRepo.getSnapshot()
            }
            while (isActive) {
                val s = latestSettings ?: prefsRepo.getSnapshot().also { latestSettings = it }
                if (!s.activeFocusRunning) {
                    stopTickerAndSelf()
                    break
                }

                val mode = runCatching { FocusModeType.valueOf(s.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
                val elapsedNowMs = FocusTimerEngine.computeResilientElapsedMillis(
                    isRunning = true,
                    startEpochMs = s.activeFocusStartEpochMs,
                    startElapsedRealtimeMs = s.activeFocusElapsedRealtimeMs,
                    accumulatedMs = s.activeFocusAccumulatedMs,
                    nowEpochMs = System.currentTimeMillis(),
                    nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
                )
                if (FocusTimerEngine.isCountdownFinished(mode, s.activeFocusPlannedSeconds, elapsedNowMs)) {
                    val result = FocusSessionCoordinator.finalizeSession(
                        context = applicationContext,
                        completed = true,
                        updateLinkedHabit = true,
                        completeLinkedTask = false,
                        emitCompletionAlert = true,
                        expectedSessionId = s.activeFocusSessionId
                    )
                    if (!result.autoStartedNext) {
                        stopTickerAndSelf()
                        break
                    }
                    lastNotificationSignature = null
                    delay(1_000L)
                    continue
                }

                updateNotificationIfNeeded(s)
                // Lockscreen / headset controls. Attached here, inside the running-session loop, so a
                // media session can never outlive the Focus session it belongs to.
                FocusMediaSession.attach(
                    context = applicationContext,
                    label = s.activeFocusLabel.ifBlank { "Focus session" },
                    remainingMillis = runCatching<Long?> {
                        if (mode == FocusModeType.STOPWATCH) null
                        else {
                            FocusTimerEngine.computeRemainingSeconds(
                                mode = mode,
                                plannedSeconds = s.activeFocusPlannedSeconds,
                                elapsedMillis = elapsedNowMs
                            ) * 1_000L
                        }
                    }.getOrNull(),
                    isPaused = false,
                    onPause = { dispatchSessionAction(ACTION_PAUSE) },
                    onEnd = { dispatchSessionAction(ACTION_END) }
                )

                // Primary distraction guard (owner decision 2026-12-24: the Accessibility service is
                // gone). Usage Access tells us the foreground app; "Display over other apps" lets the
                // Shield overlay cover it. Never poll while the screen is off.
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val interactive = pm?.isInteractive ?: true
                if (interactive &&
                    s.focusProtectionEnabled &&
                    FocusCapabilities.hasUsageStatsPermission(applicationContext)
                ) {
                    val profile = FocusProtectionRuntime.activeProfileFor(s)
                    val limits = FocusStoreCodec.decodeAppLimits(s.focusAppLimitsJson)
                    if (profile.blockedPackages.isNotEmpty() || limits.any { it.enabled && !it.paused }) {
                        val todayLog = FocusCapabilities.syncTodayUsageToPreferences(applicationContext, prefsRepo)
                        val fgPkg = FocusCapabilities.queryCurrentForegroundPackage(applicationContext)
                        if (fgPkg != null) {
                            val decision = FocusProtectionRuntime.evaluateInterventionForSession(
                                settings = s,
                                packageName = fgPkg,
                                nowMs = System.currentTimeMillis(),
                                nowDateTime = LocalDateTime.now(),
                                todayUsageLog = todayLog
                            )
                            if (decision.kind != FocusInterventionKind.ALLOW) {
                                val label = FocusCapabilities.resolveAppLabel(applicationContext, fgPkg)
                                val ev = FocusProtectionRuntime.buildInterruptionEvent(fgPkg, label, "reminder_sent", decision.reasonCode)
                                prefsRepo.update { cur ->
                                    cur.copy(focusInterruptionsJson = FocusStoreCodec.appendInterruption(cur.focusInterruptionsJson, ev))
                                }
                                // Overlay granted: the Shield may take the screen. Otherwise stay with the
                                // compliant notification and never attempt a background activity start.
                                FocusProtectionRuntime.dispatchIntervention(
                                    context = applicationContext,
                                    settings = s,
                                    decision = decision,
                                    allowShieldActivityLaunch =
                                        FocusCapabilities.isShieldOverlayGranted(applicationContext)
                                )
                            }
                        }
                    }
                }
                delay(3_000L)
            }
        }
    }

    private fun updateNotificationIfNeeded(s: AppSettings) {
        if (!NotificationChannels.hasNotificationPermission(applicationContext)) return
        val mode = runCatching { FocusModeType.valueOf(s.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
        val phase = runCatching { FocusSessionPhase.valueOf(s.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
        val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
            isRunning = true,
            startEpochMs = s.activeFocusStartEpochMs,
            startElapsedRealtimeMs = s.activeFocusElapsedRealtimeMs,
            accumulatedMs = s.activeFocusAccumulatedMs,
            nowEpochMs = System.currentTimeMillis(),
            nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
        )
        val nowWall = System.currentTimeMillis()
        val isCountdown = mode != FocusModeType.STOPWATCH && s.activeFocusPlannedSeconds > 0
        val chronometerBaseWall = if (isCountdown) {
            val remainingMs = (s.activeFocusPlannedSeconds * 1000L - elapsedMs).coerceAtLeast(0L)
            nowWall + remainingMs
        } else {
            nowWall - elapsedMs
        }
        val hideContent = s.hideNotificationContent || s.appLockEnabled
        val phaseTitle = when (phase) {
            FocusSessionPhase.WORK -> "Focus"
            FocusSessionPhase.SHORT_BREAK -> "Short Break"
            FocusSessionPhase.LONG_BREAK -> "Long Break"
        }
        val genericTitle = "$phaseTitle · ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}"
        val title = if (hideContent) genericTitle else s.activeFocusLabel.ifBlank { genericTitle }
        val profile = FocusProtectionRuntime.activeProfileFor(s)
        val caps = FocusCapabilities.snapshot(applicationContext, s.focusShortFormGuardEnabled, s)
        val content = if (hideContent) {
            "Timer running"
        } else {
            buildString {
                append(profile.name)
                if (mode == FocusModeType.POMODORO) {
                    append(" · Cycle ${s.activeFocusCycleIndex}/${s.activeFocusCyclesTotal}")
                }
                if (profile.blockedPackages.isNotEmpty() || FocusStoreCodec.decodeAppLimits(s.focusAppLimitsJson).any { it.enabled && !it.paused }) {
                    when (caps.protectionReadiness) {
                        FocusProtectionReadiness.ACTIVE_PROTECTION -> append(" · Guard active")
                        FocusProtectionReadiness.REMINDER_ONLY -> append(" · Reminder mode")
                        FocusProtectionReadiness.INTERRUPTED -> append(" · Guard interrupted")
                        FocusProtectionReadiness.PERMISSION_REQUIRED -> append(" · Setup needed")
                        FocusProtectionReadiness.UNSUPPORTED,
                        FocusProtectionReadiness.DISABLED -> Unit
                    }
                }
            }
        }
        val signature = "$hideContent|$title|$content|${s.activeFocusPlannedSeconds}|${s.activeFocusStartEpochMs}|${s.activeFocusAccumulatedMs}"
        if (signature == lastNotificationSignature) return
        lastNotificationSignature = signature

        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(
                NOTIFICATION_ID,
                buildNotification(
                    title = title,
                    content = content,
                    chronometerTargetMs = chronometerBaseWall,
                    isCountdown = isCountdown,
                    hideContent = hideContent
                )
            )
        }
    }

    private fun buildNotification(
        title: String,
        content: String,
        chronometerTargetMs: Long?,
        isCountdown: Boolean,
        hideContent: Boolean = false
    ): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("navigate_to", "focus")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pausePi = PendingIntent.getService(
            this,
            902,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val add5Pi = PendingIntent.getService(
            this,
            903,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_ADD_5M },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val endPi = PendingIntent.getService(
            this,
            904,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_END },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, NotificationChannels.FOCUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_executing)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, "Pause", pausePi)
            .addAction(0, "+5m", add5Pi)
            .addAction(0, "End", endPi)

        if (chronometerTargetMs != null) {
            builder.setWhen(chronometerTargetMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(isCountdown)
        }

        if (hideContent) {
            val publicNotif = NotificationCompat.Builder(this, NotificationChannels.FOCUS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_executing)
                .setContentTitle("EXECUTING Focus")
                .setContentText("Focus timer active")
                .setOngoing(true)
                .build()
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicNotif)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }
        return builder.build()
    }

    private fun stopTickerAndSelf() {
        settingsJob?.cancel()
        monitorJob?.cancel()
        FocusMediaSession.release()
        FocusTileService.requestRefresh(applicationContext)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {

        /**
         * The one place a Focus action intent is built. The notification, the lockscreen session and
         * the Quick Settings tile all re-enter the service through it, so a button cannot drift.
         */
        fun buildActionIntent(context: Context, action: String): Intent {
            val intent: Intent = Intent(context, FocusForegroundService::class.java)
            intent.action = action
            return intent
        }
        const val NOTIFICATION_ID = 9001
        const val ACTION_START = "in.evorez.executing.FOCUS_START"
        const val ACTION_STOP = "in.evorez.executing.FOCUS_STOP"
        const val ACTION_PAUSE = "in.evorez.executing.FOCUS_PAUSE"
        const val ACTION_ADD_5M = "in.evorez.executing.FOCUS_ADD_5M"
        const val ACTION_END = "in.evorez.executing.FOCUS_END"

        fun start(context: Context): Boolean {
            val intent = Intent(context, FocusForegroundService::class.java).apply { action = ACTION_START }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(intent) }
        }
    }
}
