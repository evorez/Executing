package `in`.evorez.executing

import android.app.Application
import android.content.ComponentCallbacks2
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.export.MarkdownExportWorker
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.WidgetRefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class ExecutingApplication : Application() {
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: ExecutingDatabase by lazy { ExecutingDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: ExecutingRepository by lazy { ExecutingRepository(database) }
    val libraryCatalog: LibraryCatalogRepository by lazy { LibraryCatalogRepository(this) }

    val pendingRestoreRecovery: Deferred<Boolean> by lazy {
        appScope.async {
            val journalFile = BackupManager.defaultRestoreJournalFile(this@ExecutingApplication)
            val deletionFile = BackupManager.pendingDeletionFileFor(journalFile)
            if (!journalFile.exists() && !deletionFile.exists()) {
                false
            } else {
                BackupManager.recoverPendingRestoreIfNeeded(
                    db = database,
                    prefs = preferences,
                    journalFile = journalFile,
                    context = this@ExecutingApplication
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        appScope.launch {
            pendingRestoreRecovery.await()
            if (SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION) {
                val migrationJournal = SelectiveEncryptionMigrationCoordinator.defaultJournalFile(this@ExecutingApplication)
                if (migrationJournal.exists()) {
                    SelectiveEncryptionMigrationCoordinator().migratePlaintextRecordsIfEnabled(
                        db = database,
                        journalFile = migrationJournal
                    )
                }
            }
            WidgetRefreshScheduler.scheduleNextMidnightRefresh(applicationContext)
            CloudBackupChangeObserver.install(applicationContext, database, preferences)
            runCatching {
                val snap = preferences.getSnapshot()
                LauncherIconManager.reconcileOnStartup(applicationContext, snap.launcherIconKey, snap.appEdition)
                MarkdownExportWorker.syncSchedule(applicationContext, snap)
                CloudBackupScheduler.reconcileSchedule(applicationContext, snap)
                val referencedVoice = database.voiceJournalDao().getAllAttachments().map { it.relativePath }.toSet()
                VoiceJournalStorage.cleanupTempAndOrphans(applicationContext, referencedVoice)
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            LauncherWidgetVisualRenderer.clearBitmapCache()
            libraryCatalog.clearBookCache()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        LauncherWidgetVisualRenderer.clearBitmapCache()
        libraryCatalog.clearBookCache()
    }
}
