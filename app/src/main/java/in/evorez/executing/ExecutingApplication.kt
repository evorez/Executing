package `in`.evorez.executing

import `in`.evorez.executing.core.BackgroundWork

import android.app.Application
import android.content.ComponentCallbacks2
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.billing.FakeBillingGateway
import `in`.evorez.executing.data.billing.RealPlayBillingGateway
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
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.BillingGateway
import `in`.evorez.executing.domain.billing.BillingPurchaseLedger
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

    /**
     * Currently resumed activity. [in.evorez.executing.data.workspace.SessionWorkspaceBinder]
     * finishes the visible task before a controlled process restart, so the user never sees a
     * "stopped" dialog over a half-initialised activity.
     */
    @Volatile
    private var resumedActivity: java.lang.ref.WeakReference<android.app.Activity>? = null

    val currentActivity: android.app.Activity?
        get() = resumedActivity?.get()

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + BackgroundWork.exceptionHandler)

    // Workspace-backed singletons are resettable on purpose. An account switch moves the Room
    // pointer to another file, so the previously created database/repository must be dropped or
    // every later query would run against a closed connection pool.
    @Volatile
    private var databaseRef: ExecutingDatabase? = null

    @Volatile
    private var repositoryRef: ExecutingRepository? = null

    @Volatile
    private var pendingRestoreRecoveryRef: Deferred<Boolean>? = null

    val database: ExecutingDatabase
        get() = databaseRef ?: synchronized(this) {
            databaseRef ?: ExecutingDatabase.getInstance(this).also { databaseRef = it }
        }

    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }

    val repository: ExecutingRepository
        get() = repositoryRef ?: synchronized(this) {
            repositoryRef ?: ExecutingRepository(database).also { repositoryRef = it }
        }

    val libraryCatalog: LibraryCatalogRepository by lazy { LibraryCatalogRepository(this) }

    /**
     * P13 — Google Play Billing, behind [BillingGateway] (manual DI, like every other singleton here).
     *
     * A JVM/Robolectric test run gets [FakeBillingGateway] so `BillingClient` is **never** constructed
     * in the unit suite (it loads native code and would fail on `android.util.Log`/JNI).
     *
     * Never throws. `by lazy` caches the *exception* of a failed initialisation and rethrows it on
     * every later access — that alone can crash the paywall. This accessor falls back to an honest
     * "billing unavailable" fake and records the reason.
     */
    @Volatile
    private var billingGatewayRef: BillingGateway? = null
    val billingGateway: BillingGateway
        get() = billingGatewayRef ?: synchronized(this) {
            billingGatewayRef ?: runCatching {
                if (TestRuntime.isJvmTestRun) {
                    FakeBillingGateway(initiallyConnected = false)
                } else {
                    RealPlayBillingGateway(this)
                }
            }.getOrElse { error ->
                android.util.Log.w("ExecutingApplication", "billing gateway init failed", error)
                FakeBillingGateway(initiallyConnected = false)
            }.also { billingGatewayRef = it }
        }

    val pendingRestoreRecovery: Deferred<Boolean>
        get() = pendingRestoreRecoveryRef ?: synchronized(this) {
            pendingRestoreRecoveryRef ?: appScope.async {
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
            }.also { pendingRestoreRecoveryRef = it }
        }

    /**
     * Drops every database-bound singleton after [SessionWorkspaceBinder] has moved the workspace
     * pointer, so the next access builds (and opens) the *new* account's file.
     *
     * This is what makes an in-process workspace switch safe: without it the fresh activity would
     * keep talking to the closed connection pool of the previous workspace — the original
     * "crash right after Google sign-in".
     */
    @Synchronized
    fun rebuildWorkspaceSingletons() {
        repositoryRef = null
        pendingRestoreRecoveryRef = null
        databaseRef = null
        // A workspace switch must never carry the previous account's purchase proof over.
        runCatching {
            BillingEntitlementBridge.onSessionReset()
            BillingPurchaseLedger.prepareForAccount(AccountWorkspace.boundAccountKey(this))
        }
        runCatching { AccountScope.refresh(this) }
        runCatching { CloudBackupChangeObserver.install(applicationContext, database, preferences) }
            .onFailure { android.util.Log.w("ExecutingApplication", "observer reinstall failed", it) }
    }

    override fun onCreate() {
        super.onCreate()
        installActivityTracking()
        installCrashLogger()
        NotificationChannels.ensureCreated(this)

        // Sprint 1 (Option B): while signed out, point the app at the empty locked workspace before
        // anything can open a database. Return launches skip this because the pointer is still bound.
        // Skipped entirely inside a JVM/Robolectric test harness: a workspace transition ends with a
        // controlled process restart, which must never happen in the JUnit JVM (see TestRuntime).
        if (!TestRuntime.isJvmTestRun && !SessionWorkspaceBinder.isBound(this)) {
            SessionWorkspaceBinder.lockDown(this)
            // Locked workspace = signed out = Free. Premium never survives a sign-out, and the
            // purchase proof is forgotten so the next account cannot inherit it.
            BillingEntitlementBridge.onSessionReset()
            // Reboot / launch without a session: repaint widgets into their locked state.
            runCatching { WidgetRefreshScheduler.requestImmediateRefresh(this) }
        }
        // Every row written from here on is stamped with the bound workspace's account id.
        if (!TestRuntime.isJvmTestRun) AccountScope.refresh(this)
        startBillingEntitlements()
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
                        // Cold start: the UI has not been built against a workspace yet, so
                        // dropping the singletons is enough — no relaunch (a startActivity from
                        // Application.onCreate is a blocked background activity start anyway).
                        rebuildWorkspaceSingletons()
                    }
                } else if (AccountWorkspace.boundAccountKey(this@ExecutingApplication) != sessionKey) {
                    if (SessionWorkspaceBinder.bindAccount(this@ExecutingApplication, sessionKey)) {
                        rebuildWorkspaceSingletons()
                    }
                }
            }
            // P3: adopt the new Light + Sapphire Blue design once, for existing installs too.
            // Idempotent (persisted marker); never overrides a later user choice.
            runCatching { preferences.applyP3AppearanceMigrationOnce() }
            // P14: internal build — ensure the widget customization toggle is on (Pro baseline is
            // already published by EntitlementManager.baselineState).
            runCatching { preferences.applyInternalFullAccessMigrationOnce() }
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

    /**
     * P13 — connects the injected billing gateway once and keeps `EntitlementManager` in sync.
     *
     * Chain: `gateway.purchases` → [BillingEntitlementBridge] → [BillingPurchaseLedger] (proof +
     * 7-day offline grace) → `PlayBillingEntitlementAuthority` → `EntitlementManager.recompute`.
     * Nothing here sets the tier directly.
     */
    private fun startBillingEntitlements() {
        if (TestRuntime.isJvmTestRun) return
        runCatching {
            BillingPurchaseLedger.attach(this)
            val boundKey = AccountWorkspace.boundAccountKey(this)
            BillingPurchaseLedger.prepareForAccount(boundKey)
            // Offline grace: a purchase verified earlier can keep Pro for up to 7 days without Play.
            if (boundKey.isNotBlank()) runCatching { BillingEntitlementBridge.recomputeNow() }
            billingGateway.startConnection()
            appScope.launch {
                billingGateway.purchases.collect { purchases ->
                    runCatching {
                        val accountKey = AccountWorkspace.boundAccountKey(this@ExecutingApplication)
                        // The StateFlow's first emission is "nothing known yet" (empty list while the
                        // service is still connecting). Recording that would wipe the offline grace
                        // cache, so only a real Play answer — or an actual purchase — updates the ledger.
                        val isRealAnswer = billingGateway.connectionState.value ==
                            BillingConnectionState.CONNECTED
                        if (isRealAnswer || purchases.isNotEmpty()) {
                            BillingEntitlementBridge.onPurchases(accountKey, purchases)
                        }
                    }
                }
            }
        }.onFailure {
            android.util.Log.w("ExecutingApplication", "billing start failed", it)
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

    private fun installActivityTracking() {
        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: android.app.Activity) {
                resumedActivity = java.lang.ref.WeakReference(activity)
            }

            override fun onActivityPaused(activity: android.app.Activity) {
                if (resumedActivity?.get() === activity) resumedActivity = null
            }

            override fun onActivityCreated(activity: android.app.Activity, savedInstanceState: android.os.Bundle?) = Unit
            override fun onActivityStarted(activity: android.app.Activity) = Unit
            override fun onActivityStopped(activity: android.app.Activity) = Unit
            override fun onActivitySaveInstanceState(activity: android.app.Activity, outState: android.os.Bundle) = Unit
            override fun onActivityDestroyed(activity: android.app.Activity) = Unit
        })
    }

    /**
     * Writes the last uncaught exception to `filesDir/last_crash.txt` before the default handler
     * runs, so a device crash can be diagnosed without logcat. Never throws.
     */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                    .format(java.util.Date())
                val text = buildString {
                    appendLine("time=$stamp")
                    appendLine("version=${runCatching { BuildConfig.VERSION_NAME }.getOrDefault("?")} (${runCatching { BuildConfig.VERSION_CODE }.getOrDefault(0)})")
                    appendLine("thread=${thread.name}")
                    appendLine("message=${throwable.message}")
                    appendLine()
                    val stackWriter = java.io.StringWriter()
                    throwable.printStackTrace(java.io.PrintWriter(stackWriter))
                    append(stackWriter.toString())
                }
                java.io.File(filesDir, "last_crash.txt").writeText(text)
            }
            // A controlled workspace restart is already killing this process; an exception from a
            // coroutine that raced the switch must not show a "stopped" dialog (it stays in the log).
            val restarting = runCatching {
                `in`.evorez.executing.data.workspace.SessionWorkspaceBinder.isRestarting
            }.getOrDefault(false)
            if (!restarting) {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}
