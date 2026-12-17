package `in`.evorez.executing

import android.app.Application
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.platform.notifications.NotificationChannels
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class ExecutingApplication : Application() {
    val database: ExecutingDatabase by lazy { ExecutingDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: ExecutingRepository by lazy { ExecutingRepository(database) }

    val pendingRestoreRecovery: Deferred<Boolean> by lazy {
        val journalFile = BackupManager.defaultRestoreJournalFile(this)
        if (!journalFile.exists()) {
            CompletableDeferred(false)
        } else {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
                BackupManager.recoverPendingRestoreIfNeeded(database, preferences, journalFile)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        if (BackupManager.defaultRestoreJournalFile(this).exists()) {
            pendingRestoreRecovery
        }
    }
}
