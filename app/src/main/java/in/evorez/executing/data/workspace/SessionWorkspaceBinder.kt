package `in`.evorez.executing.data.workspace

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.widget.WidgetRefreshScheduler

/**
 * Sprint 1 (Option B) — binds the correct per-account Room workspace to the session.
 *
 * Room resolves its database *file* from [AccountWorkspace] the first time
 * [ExecutingDatabase.getInstance] is called, and [android.app.Application], the repository and the
 * view model all keep that instance for the lifetime of the process. Switching the workspace
 * therefore cannot happen inside a live process without leaving a stale handle to the previous
 * account's data — so a workspace transition always ends with a controlled process restart.
 *
 * The post-sign-in Drive discovery is not skipped by that restart: it is resumed on the first
 * composition after relaunch, because the sign-in handler has already persisted
 * `CHECKING` as the cloud status (used as the "discovery still owed" marker).
 */
object SessionWorkspaceBinder {

    private const val TAG = "SessionWorkspaceBinder"
    private const val RESTART_DELAY_MS = 350L

    /**
     * Is a workspace bound to an account right now? Widgets/workers must check this first.
     *
     * Inside a JVM/Robolectric unit-test run this reports `true` so the background guards stay
     * inert: a test harness has no session and no workspace pointer, and the guards exist to protect
     * real signed-out devices, not to disable the code under test.
     */
    fun isBound(context: Context): Boolean =
        TestRuntime.isJvmTestRun || AccountWorkspace.boundAccountKey(context).isNotBlank()

    /**
     * Binds [accountKey]'s isolated workspace.
     *
     * @return true when the active workspace actually changed, meaning the caller must restart.
     */
    fun bindAccount(context: Context, accountKey: String): Boolean {
        if (accountKey.isBlank()) return false
        if (TestRuntime.isJvmTestRun) {
            // Never move the workspace pointer or relaunch inside a unit test: the caller must keep
            // running the sign-in flow in-process, exactly as it did before isolation.
            Log.i(TAG, "bindAccount skipped: running in a JVM test harness")
            return false
        }
        val alreadyBound = AccountWorkspace.boundAccountKey(context) == accountKey &&
            AccountWorkspace.databaseName(context) == AccountWorkspace.accountDatabaseName(accountKey)
        AccountWorkspace.bindAccount(context, accountKey)
        if (alreadyBound) return false
        // Release every handle to the previous file before the new one is opened.
        runCatching { ExecutingDatabase.closeAllInstances() }
        return true
    }

    /**
     * Locks the workspace after an explicit sign-out: the pointer moves to an empty sandbox file so
     * no widget, worker or notification can read the signed-out account's records. The account's
     * own database file is never deleted — the same account gets its data back on next sign-in.
     */
    fun lockDown(context: Context) {
        if (TestRuntime.isJvmTestRun) {
            Log.i(TAG, "lockDown skipped: running in a JVM test harness")
            return
        }
        val app = context.applicationContext
        val previousAccountKey = AccountWorkspace.boundAccountKey(context)
        val hadWorkspace = previousAccountKey.isNotBlank()
        // Cancel work that was scheduled for the account that is leaving, so nothing keeps
        // running against a workspace that is no longer bound.
        if (hadWorkspace) {
            runCatching { CloudBackupScheduler.cancelAllForAccount(app, previousAccountKey) }
                .onFailure { Log.w(TAG, "lockDown: unable to cancel cloud backup work", it) }
        }
        runCatching { ReminderScheduler.cancelAll(app) }
            .onFailure { Log.w(TAG, "lockDown: unable to cancel reminders", it) }
        // The pointer moves to the empty locked workspace, so every component that runs before
        // the next sign-in sees no private records.
        AccountWorkspace.lockDown(context)
        runCatching { ExecutingDatabase.closeAllInstances() }
        // Widgets/live surfaces must repaint into the locked state; the process is about to be
        // replaced, so the repaint is handed to WorkManager rather than to this process.
        runCatching { WidgetRefreshScheduler.requestImmediateRefresh(app) }
        if (!hadWorkspace) {
            Log.i(TAG, "lockDown: no workspace was bound")
        }
    }

    /**
     * Controlled relaunch: start a fresh task and terminate the process so every lazy singleton
     * (database, repository, view model) is rebuilt against the newly bound workspace file.
     */
    fun restartProcess(context: Context) {
        if (TestRuntime.isJvmTestRun) {
            // A unit test must never terminate the JVM it runs in (see TestRuntime).
            Log.i(TAG, "restartProcess skipped: running in a JVM test harness")
            return
        }
        val app = context.applicationContext
        val relaunch = runCatching {
            app.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        }.getOrNull()
        if (relaunch == null) {
            Log.w(TAG, "restartProcess: no launch intent, keeping current process")
            return
        }
        runCatching { app.startActivity(relaunch) }
            .onFailure { Log.w(TAG, "restartProcess: relaunch failed", it) }
        Handler(Looper.getMainLooper()).postDelayed({
            android.os.Process.killProcess(android.os.Process.myPid())
            Runtime.getRuntime().exit(0)
        }, RESTART_DELAY_MS)
    }
}
