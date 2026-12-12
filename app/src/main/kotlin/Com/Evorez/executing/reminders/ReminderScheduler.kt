package Com.Evorez.executing.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import Com.Evorez.executing.data.Settings
import java.util.Calendar

class ReminderScheduler(private val context: Context) {
    companion object {
        const val ACTION_REMINDER = "Com.Evorez.executing.REMINDER"
        const val EXTRA_KIND = "kind"
        const val KIND_MORNING = "morning"
        const val KIND_NIGHT = "night"
        private const val REQUEST_MORNING = 7101
        private const val REQUEST_NIGHT = 7102
    }

    fun schedule(settings: Settings) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleOne(
            manager,
            enabled = settings.morningReminderEnabled,
            hour = settings.morningHour,
            minute = settings.morningMinute,
            kind = KIND_MORNING,
            requestCode = REQUEST_MORNING,
        )
        scheduleOne(
            manager,
            enabled = settings.nightReminderEnabled,
            hour = settings.nightHour,
            minute = settings.nightMinute,
            kind = KIND_NIGHT,
            requestCode = REQUEST_NIGHT,
        )
    }

    private fun scheduleOne(
        manager: AlarmManager,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        kind: String,
        requestCode: Int,
    ) {
        val pendingIntent = pendingIntent(kind, requestCode)
        if (!enabled) {
            manager.cancel(pendingIntent)
            return
        }
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        manager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
    }

    private fun pendingIntent(kind: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_REMINDER)
            .putExtra(EXTRA_KIND, kind)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
