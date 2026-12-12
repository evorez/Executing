package Com.Evorez.executing.data

import android.content.Context
import Com.Evorez.executing.reminders.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: ExecutingDatabase = ExecutingDatabase.create(appContext)
    val settings = SettingsRepository(appContext)
    val uiSettings = UiSettingsRepository(appContext, settings)
    val repository = ExecutingRepository(database.dao(), settings)
    val backupManager = BackupManager(appContext, database.dao(), settings, uiSettings)
    val reminderScheduler = ReminderScheduler(appContext)
}
