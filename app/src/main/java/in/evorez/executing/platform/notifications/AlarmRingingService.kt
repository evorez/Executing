package `in`.evorez.executing.platform.notifications

import `in`.evorez.executing.core.BackgroundWork

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ActiveAlarmPayload(
    val habitId: Long,
    val title: String,
    val timeLabel: String,
    val dateIso: String
)

class AlarmRingingService : Service() {

    companion object {
        const val ACTION_START_ALARM = "in.evorez.executing.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "in.evorez.executing.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "in.evorez.executing.ACTION_SNOOZE_ALARM"
        const val ACTION_COMPLETE_ALARM = "in.evorez.executing.ACTION_COMPLETE_ALARM"

        const val EXTRA_HABIT_ID = "extra_alarm_habit_id"
        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_TIME_LABEL = "extra_alarm_time_label"
        const val EXTRA_DATE_ISO = "extra_alarm_date_iso"
        internal const val EXTRA_AUTH_GRANT = "extra_alarm_auth_grant"

        private const val ALARM_NOTIF_ID = 98_201
        private const val MAX_RING_MS = 3 * 60 * 1000L

        private val _activeAlarm = MutableStateFlow<ActiveAlarmPayload?>(null)
        val activeAlarm: StateFlow<ActiveAlarmPayload?> = _activeAlarm.asStateFlow()

        fun startAlarmIntent(
            context: Context,
            habitId: Long,
            title: String,
            timeLabel: String,
            dateIso: String
        ): Intent = Intent(context, AlarmRingingService::class.java).apply {
            action = ACTION_START_ALARM
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TIME_LABEL, timeLabel)
            putExtra(EXTRA_DATE_ISO, dateIso)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + BackgroundWork.exceptionHandler)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var autoStopJob: Job? = null
    private var currentPayload: ActiveAlarmPayload? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A ringing alarm that outlived a sign-out must stop instead of touching locked data.
        if (!SessionWorkspaceBinder.isBound(applicationContext)) {
            stopRingingAndFinish(reschedule = false)
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopRingingAndFinish(reschedule = true)
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_ALARM -> {
                val payload = currentPayload ?: extractPayload(intent)
                scope.launch(Dispatchers.IO) {
                    if (payload != null) {
                        ReminderScheduler.scheduleAlarmSnooze(
                            context = applicationContext,
                            habitId = payload.habitId,
                            title = payload.title,
                            timeLabel = payload.timeLabel,
                            dateIso = payload.dateIso,
                            delayMinutes = 10
                        )
                    }
                    stopRingingAndFinish(reschedule = false)
                }
                return START_NOT_STICKY
            }
            ACTION_COMPLETE_ALARM -> {
                val payload = currentPayload ?: extractPayload(intent)
                val authGrant = intent.getStringExtra(EXTRA_AUTH_GRANT)
                scope.launch(Dispatchers.IO) {
                    var blockedByAppLock = false
                    if (payload != null && payload.habitId > 0L) {
                        runCatching {
                            val db = ExecutingDatabase.getInstance(applicationContext)
                            val prefs = PreferencesRepository(applicationContext)
                            val snapshot = prefs.getSnapshot()
                            val targetDateIso = payload.dateIso.ifBlank { LocalDate.now().toString() }
                            val isAuthorized = !snapshot.appLockEnabled ||
                                AppLockManager.consumeOneTimeAlarmGrant(authGrant, payload.habitId, targetDateIso) ||
                                AppLockManager.isUnlocked.value
                            if (!isAuthorized) {
                                blockedByAppLock = true
                                return@runCatching
                            }
                            val highest = snapshot.streakHighestObservedDateIso
                                .takeIf { it.isNotBlank() }
                                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            val habit = db.habitDao().getHabit(payload.habitId)
                            if (habit != null) {
                                val outcome = ExecutingRepository(db).setHabitExplicitStateGuarded(
                                    habitId = habit.id,
                                    dateIso = targetDateIso,
                                    state = HabitDayState.COMPLETED,
                                    value = habit.targetValue.coerceAtLeast(1.0),
                                    highestObservedDate = highest,
                                    waterCupSizeMl = snapshot.waterCupSizeMl
                                )
                                if (outcome.applied) {
                                    prefs.recordObservedDateIfHigher(LocalDate.now().toString())
                                }
                            }
                            WidgetRefresher.refreshAll(applicationContext)
                        }
                    }
                    if (blockedByAppLock && payload != null) {
                        val unlockIntent = Intent(applicationContext, AlarmActivity::class.java).apply {
                            setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            putExtra(EXTRA_HABIT_ID, payload.habitId)
                            putExtra(EXTRA_TITLE, payload.title)
                            putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
                            putExtra(EXTRA_DATE_ISO, payload.dateIso)
                        }
                        runCatching { applicationContext.startActivity(unlockIntent) }
                    } else {
                        stopRingingAndFinish(reschedule = true)
                    }
                }
                return START_NOT_STICKY
            }
            else -> {
                val payload = extractPayload(intent) ?: ActiveAlarmPayload(
                    habitId = -1L,
                    title = "Task Alarm",
                    timeLabel = "",
                    dateIso = LocalDate.now().toString()
                )
                currentPayload = payload
                _activeAlarm.value = payload
                scope.launch {
                    val snapshot = runCatching {
                        PreferencesRepository(applicationContext).getSnapshot()
                    }.getOrNull()
                    val habitConfig = if (payload.habitId > 0L) {
                        runCatching {
                            ExecutingDatabase.getInstance(applicationContext).habitDao().getHabit(payload.habitId)
                        }.getOrNull()
                    } else null
                    val hideContent = (snapshot?.hideNotificationContent == true) ||
                        (snapshot?.appLockEnabled == true)
                    val allowQuickComplete = snapshot?.appLockEnabled != true
                    NotificationChannels.ensureCreated(applicationContext)
                    val notif = buildAlarmNotification(
                        payload = payload,
                        hideContent = hideContent,
                        allowQuickComplete = allowQuickComplete
                    )
                    startForeground(ALARM_NOTIF_ID, notif)
                    startAudioAndVibration(
                        soundToken = habitConfig?.reminderSoundUri.orEmpty(),
                        vibrationEnabled = habitConfig?.reminderVibrationEnabled ?: true
                    )
                    autoStopJob?.cancel()
                    autoStopJob = launch {
                        delay(MAX_RING_MS)
                        stopRingingAndFinish(reschedule = true)
                    }
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun extractPayload(intent: Intent?): ActiveAlarmPayload? {
        intent ?: return null
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return null
        val timeLabel = intent.getStringExtra(EXTRA_TIME_LABEL).orEmpty()
        val dateIso = intent.getStringExtra(EXTRA_DATE_ISO) ?: LocalDate.now().toString()
        return ActiveAlarmPayload(habitId, title, timeLabel, dateIso)
    }

    private fun buildAlarmNotification(
        payload: ActiveAlarmPayload,
        hideContent: Boolean,
        allowQuickComplete: Boolean
    ): android.app.Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_HABIT_ID, payload.habitId)
            putExtra(EXTRA_TITLE, payload.title)
            putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
            putExtra(EXTRA_DATE_ISO, payload.dateIso)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            9101,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = PendingIntent.getService(
            this,
            9102,
            Intent(this, AlarmRingingService::class.java).apply {
                action = ACTION_COMPLETE_ALARM
                putExtra(EXTRA_HABIT_ID, payload.habitId)
                putExtra(EXTRA_TITLE, payload.title)
                putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
                putExtra(EXTRA_DATE_ISO, payload.dateIso)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePi = PendingIntent.getService(
            this,
            9103,
            Intent(this, AlarmRingingService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(EXTRA_HABIT_ID, payload.habitId)
                putExtra(EXTRA_TITLE, payload.title)
                putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
                putExtra(EXTRA_DATE_ISO, payload.dateIso)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPi = PendingIntent.getService(
            this,
            9104,
            Intent(this, AlarmRingingService::class.java).apply {
                action = ACTION_STOP_ALARM
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayBody = if (payload.timeLabel.isNotBlank()) {
            payload.timeLabel
        } else {
            "Scheduled task"
        }

        val builder = NotificationCompat.Builder(this, NotificationChannels.ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_executing)
            .setContentTitle(if (hideContent) "EXECUTING Alarm" else payload.title)
            .setContentText(if (hideContent) "Scheduled task alarm" else displayBody)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)

        if (allowQuickComplete) {
            builder.addAction(0, "Mark Done", donePi)
        } else {
            builder.addAction(0, "Unlock & Complete", fullScreenPi)
        }
        builder.addAction(0, "Snooze 10m", snoozePi)
            .addAction(0, "Stop", stopPi)

        if (hideContent) {
            val publicAlarm = NotificationCompat.Builder(this, NotificationChannels.ALARM_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_executing)
                .setContentTitle("EXECUTING Alarm")
                .setContentText("Scheduled task alarm")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .build()
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicAlarm)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }
        return builder.build()
    }

    private fun startAudioAndVibration(
        soundToken: String = "",
        vibrationEnabled: Boolean = true
    ) {
        stopAudioAndVibration()
        if (soundToken != HabitSoundCatalog.TOKEN_SILENT) {
            runCatching {
                val customUri = if (soundToken.isNotBlank() && !soundToken.startsWith("bundled:")) {
                    HabitSoundCatalog.resolvePlayableUriOrFallback(applicationContext, soundToken)
                } else null
                val alarmUri = customUri
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (alarmUri != null) {
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(applicationContext, alarmUri)
                        isLooping = true
                        prepare()
                        start()
                    }
                }
            }
        }
        if (vibrationEnabled) {
            runCatching {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 450L, 350L), 0))
            }
        }
    }

    private fun stopAudioAndVibration() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopRingingAndFinish(reschedule: Boolean) {
        autoStopJob?.cancel()
        stopAudioAndVibration()
        _activeAlarm.value = null
        if (reschedule) {
            BackgroundWork.launch {
                runCatching { ReminderScheduler.rescheduleAll(applicationContext) }
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        autoStopJob?.cancel()
        stopAudioAndVibration()
        _activeAlarm.value = null
        scope.cancel()
        super.onDestroy()
    }
}
