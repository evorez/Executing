package com.evorez.executing

import android.app.Application
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.data.repository.ExecutingRepository
import com.evorez.executing.platform.notifications.NotificationChannels

class ExecutingApplication : Application() {
    val database: ExecutingDatabase by lazy { ExecutingDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: ExecutingRepository by lazy { ExecutingRepository(database) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
    }
}
