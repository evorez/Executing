package `in`.evorez.executing.platform.focus

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusModeType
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
 * Keeps the Focus Mode notification updated accurately using persisted wall-clock
 * timestamps so the timer survives app minimization, screen lock, rotation, and process death.
 */
class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settingsJob: Job? = null
    private var tickerJob: Job? = null

    @Volatile
    private var latestSettings: AppSettings? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureCreated(this)

        if (intent?.action == ACTION_STOP) {
            stopTickerAndSelf()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification("Focus session active", "Stay locked in.", hideContent = true)
        startForeground(NOTIFICATION_ID, initialNotification)
        startTicker()
        return START_STICKY
    }

    private fun startTicker() {
        settingsJob?.cancel()
        tickerJob?.cancel()
        val prefsRepo = PreferencesRepository(applicationContext)

        settingsJob = serviceScope.launch {
            prefsRepo.settingsFlow.collect { s ->
                latestSettings = s
                if (!s.activeFocusRunning) {
                    stopTickerAndSelf()
                }
            }
        }

        tickerJob = serviceScope.launch {
            if (latestSettings == null) {
                latestSettings = prefsRepo.getSnapshot()
            }
            var lastNotificationKey: String? = null
            while (isActive) {
                val s = latestSettings ?: prefsRepo.getSnapshot().also { latestSettings = it }
                if (!s.activeFocusRunning) {
                    stopTickerAndSelf()
                    break
                }
                val mode = runCatching { FocusModeType.valueOf(s.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
                val elapsedMs = FocusTimerEngine.computeElapsedMillis(
                    isRunning = true,
                    startEpochMs = s.activeFocusStartEpochMs,
                    accumulatedMs = s.activeFocusAccumulatedMs
                )
                val displaySec = FocusTimerEngine.computeRemainingSeconds(mode, s.activeFocusPlannedSeconds, elapsedMs)
                val formatted = FocusTimerEngine.formatMmSs(displaySec)
                val hideContent = s.hideNotificationContent || s.appLockEnabled
                val genericTitle = "Focus · ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}"
                val title = if (hideContent) genericTitle else s.activeFocusLabel.ifBlank { genericTitle }
                val text = if (mode == FocusModeType.STOPWATCH) "Elapsed $formatted" else "$formatted remaining"
                val notificationKey = "$hideContent|$title|$text"

                if (notificationKey != lastNotificationKey && NotificationChannels.hasNotificationPermission(applicationContext)) {
                    lastNotificationKey = notificationKey
                    runCatching {
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        nm.notify(NOTIFICATION_ID, buildNotification(title, text, hideContent))
                    }
                }
                val nextSecondDelayMs = (1000L - (elapsedMs % 1000L)).coerceIn(100L, 1000L)
                delay(nextSecondDelayMs)
            }
        }
    }

    private fun buildNotification(
        title: String,
        content: String,
        hideContent: Boolean = false
    ): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, NotificationChannels.FOCUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_executing)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)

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
        tickerJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 9001
        const val ACTION_START = "in.evorez.executing.FOCUS_START"
        const val ACTION_STOP = "in.evorez.executing.FOCUS_STOP"

        fun start(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(intent) }
        }
    }
}
