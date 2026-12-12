package Com.Evorez.executing

import android.app.Application
import Com.Evorez.executing.core.LocalDiagnostics
import Com.Evorez.executing.data.AppContainer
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
