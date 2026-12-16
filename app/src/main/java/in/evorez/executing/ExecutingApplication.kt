package `in`.evorez.executing

import android.app.Application
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.platform.notifications.NotificationChannels

class ExecutingApplication : Application() {
    val database: ExecutingDatabase by lazy { ExecutingDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: ExecutingRepository by lazy { ExecutingRepository(database) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
    }
}
