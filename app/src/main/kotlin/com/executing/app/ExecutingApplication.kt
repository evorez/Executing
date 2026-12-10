package com.executing.app

import android.app.Application
import com.executing.app.core.LocalDiagnostics
import com.executing.app.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ExecutingApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        LocalDiagnostics.install(this)
        container = AppContainer(this)
        CoroutineScope(Dispatchers.Default).launch {
            container.reminderScheduler.schedule(container.settings.current())
        }
    }
}
