package `in`.evorez.executing

import android.app.Application
import android.content.ComponentCallbacks2
import android.util.Log
import `in`.evorez.executing.auth.AuthState
import `in`.evorez.executing.auth.AuthStateManager
import `in`.evorez.executing.auth.DataStoreSessionStorage
import `in`.evorez.executing.auth.GoogleAuthProvider
import `in`.evorez.executing.auth.SessionStorage
import `in`.evorez.executing.auth.sessionOrNull
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator
import `in`.evorez.executing.data.workspace.AccountWorkspaceManager
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.WidgetRefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application graph.
 *
 * Sprint 1 changed one important thing here: the database and repository are no longer global
 * singletons. They are resolved through [workspace], which knows which Google account is
 * active. While signed out, [database] serves a locked in-memory sandbox so legacy code paths
 * can never reach a file-backed private workspace.
 */
class ExecutingApplication : Application() {
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sessionStorage: SessionStorage by lazy { DataStoreSessionStorage(this) }

    /** Central authentication state machine (see AuthStateManager). */
    val auth: AuthStateManager by lazy {
        AuthStateManager(
            gateway = GoogleAuthProvider.createGateway(BuildConfig.GOOGLE_WEB_CLIENT_ID),
            storage = sessionStorage
        )
    }

    /** Resolves and owns the per-account workspace. */
    val workspace: AccountWorkspaceManager by lazy {
        AccountWorkspaceManager(this, sessionStorage)
    }

    val database: ExecutingDatabase get() = workspace.database
    val repository: ExecutingRepository get() = workspace.repository
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }

    /**
     * Recovery of an interrupted restore. Deferred until an authenticated workspace is open,
     * because restore recovery must never run against another account's (or no) workspace.
     */
    val pendingRestoreRecovery: Deferred<Boolean> by lazy {
        appScope.async {
            awaitAuthenticatedWorkspace()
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

    @Volatile
    private var startupTasksEpoch: Long = Long.MIN_VALUE

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        appScope.launch { bindSessionLifecycle() }
    }

    /**
     * Binds workspace lifetime to authentication lifetime:
     * authenticated => open that account's workspace; signed out => close it.
     */
    private suspend fun bindSessionLifecycle() {
        auth.initialize()
        auth.state.collect { state ->
            when (state) {
                is AuthState.Authenticated -> {
                    workspace.openFor(state.session)
                    runPostAuthenticationStartup(state.epoch)
                }
                is AuthState.SignedOut, is AuthState.SigningOut -> {
                    workspace.closeActiveWorkspace()
                }
                else -> Unit
            }
        }
    }

    private suspend fun runPostAuthenticationStartup(epoch: Long) {
        if (startupTasksEpoch == epoch) return
        startupTasksEpoch = epoch
        runCatching { pendingRestoreRecovery.await() }
            .onFailure { Log.w(TAG, "Restore recovery skipped after failure", it) }
        if (SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION) {
            runCatching {
                val migrationJournal = SelectiveEncryptionMigrationCoordinator.defaultJournalFile(this)
                if (migrationJournal.exists()) {
                    SelectiveEncryptionMigrationCoordinator().migratePlaintextRecordsIfEnabled(
                        db = database,
                        journalFile = migrationJournal
                    )
                }
            }.onFailure { Log.w(TAG, "Selective encryption migration failed", it) }
        }
        runCatching { WidgetRefreshScheduler.scheduleNextMidnightRefresh(applicationContext) }
    }

    /** Suspends until an authenticated session owns an open workspace. */
    private suspend fun awaitAuthenticatedWorkspace() {
        auth.state.filterIsInstance<AuthState.Authenticated>().first()
        workspace.isReady.first { it }
    }

    /** The account id that currently owns app data, or null while signed out. */
    fun activeAccountId(): String? = auth.state.value.sessionOrNull?.accountId

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            LauncherWidgetVisualRenderer.clearBitmapCache()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        LauncherWidgetVisualRenderer.clearBitmapCache()
    }

    private companion object {
        const val TAG = "ExecutingApplication"
    }
}
