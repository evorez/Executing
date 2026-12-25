package `in`.evorez.executing

import android.app.Application
import android.content.ComponentCallbacks2
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.workspace.AccountScope
import `in`.evorez.executing.data.workspace.TestRuntime
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import `in`.evorez.executing.data.workspace.AccountWorkspace
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.domain.entitlement.EntitlementManager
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

        // Sprint 1 (Option B): while signed out, point the app at the empty locked workspace before
        // anything can open a database. Return launches skip this because the pointer is still bound.
        // Skipped entirely inside a JVM/Robolectric test harness: a workspace transition ends with a
        // controlled process restart, which must never happen in the JUnit JVM (see TestRuntime).
        if (!TestRuntime.isJvmTestRun && !SessionWorkspaceBinder.isBound(this)) {
            SessionWorkspaceBinder.lockDown(this)
            // Locked workspace = signed out = Free. Premium never survives a sign-out.
            EntitlementManager.resetForSession()
            // Reboot / launch without a session: repaint widgets into their locked state.
            runCatching { WidgetRefreshScheduler.requestImmediateRefresh(this) }
        }
        // Every row written from here on is stamped with the bound workspace's account id.
        if (!TestRuntime.isJvmTestRun) AccountScope.refresh(this)
        appScope.launch {
            // Reconcile the persisted session with the bound workspace (upgrade path and any crash
            // that left the two out of sync). A mismatch binds the right file and relaunches.
            // Only the reconcile/relaunch is test-harness sensitive; everything below keeps
            // running exactly as before in unit tests.
            if (!TestRuntime.isJvmTestRun) runCatching {
                val snap = preferences.getSnapshot()
                val sessionKey = snap.cloudAccountV1.signedInAccountKey.trim()
                if (sessionKey.isBlank()) {
                    if (SessionWorkspaceBinder.isBound(this@ExecutingApplication)) {
                        SessionWorkspaceBinder.lockDown(this@ExecutingApplication)
                        SessionWorkspaceBinder.restartProcess(this@ExecutingApplication)
                    }
                } else if (AccountWorkspace.boundAccountKey(this@ExecutingApplication) != sessionKey) {
                    if (SessionWorkspaceBinder.bindAccount(this@ExecutingApplication, sessionKey)) {
                        SessionWorkspaceBinder.restartProcess(this@ExecutingApplication)
                    }
                }
            }
            // P3: adopt the new Light + Sapphire Blue design once, for existing installs too.
            // Idempotent (persisted marker); never overrides a later user choice.
            runCatching { preferences.applyP3AppearanceMigrationOnce() }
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
