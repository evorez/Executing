package Com.Evorez.executing.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import Com.Evorez.executing.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).settings.first()
                ReminderScheduler(context.applicationContext).schedule(settings)
            } finally {
                pending.finish()
            }
        }
    }
}
