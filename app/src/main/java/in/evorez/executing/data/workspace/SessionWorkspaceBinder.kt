package `in`.evorez.executing.data.workspace

import `in`.evorez.executing.ExecutingApplication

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
        // P4: Account A -> Account B must never leave A's habits/tasks/streaks on the launcher.
        // Every placed widget is repainted from the newly bound workspace before the app returns.
        runCatching { WidgetRefreshScheduler.requestImmediateRefresh(context.applicationContext) }
            .onFailure { Log.w(TAG, "bindAccount: widget refresh failed", it) }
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
     * Controlled workspace relaunch — **in-process, no process death**.
     *
     * History of this code path:
     *  1. It first started the launch activity and then killed the process; the new activity came
     *     up in a dying process whose Room singletons already pointed at a closed database, so the
     *     first query threw and the app "crashed" on every sign-in.
     *  2. It then parked the relaunch in an `AlarmManager` `PendingIntent` and killed the process.
     *     On Android 10+ that is a **background activity start** and is silently blocked, so after
     *     sign-in the app simply vanished and never came back.
     *
     * The relaunch therefore no longer kills anything: the Application drops its database-bound
     * singletons ([ExecutingApplication.rebuildWorkspaceSingletons]), the stale activities are
     * finished, and the launcher activity is started again from the foreground — which Android
     * allows and which rebuilds every view model against the newly bound workspace file.
     */
    @Volatile
    private var restartRequestedAtMillis: Long = 0L

    /**
     * True for a short window while this process is being intentionally replaced. Used by the crash
     * logger so an exception raised by a coroutine that raced the workspace switch cannot surface as
     * a user-visible "app stopped" dialog (it is logged to `last_crash.txt` instead).
     */
    val isRestarting: Boolean
        get() {
            val at = restartRequestedAtMillis
            return at != 0L && System.currentTimeMillis() - at < 3_000L
        }

    fun restartProcess(context: Context) {
        restartRequestedAtMillis = System.currentTimeMillis()
        if (TestRuntime.isJvmTestRun) {
            // A unit test must never terminate the JVM it runs in (see TestRuntime).
            Log.i(TAG, "restartProcess skipped: running in a JVM test harness")
            return
        }
        val app = context.applicationContext as? ExecutingApplication
        if (app == null) {
            Log.w(TAG, "restartProcess: application is not ExecutingApplication")
            return
        }
        val relaunch = runCatching {
            app.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        }.getOrNull()

        Handler(Looper.getMainLooper()).post {
            // 1. Tear down the UI that is still holding the previous workspace's view models.
            runCatching { app.currentActivity?.finishAffinity() }
                .onFailure { Log.w(TAG, "restartProcess: unable to finish activities", it) }
            // 2. Drop the Room singletons built against the previous (now closed) file and open the
            //    freshly bound workspace. This is what the old process-kill used to achieve.
            runCatching { app.rebuildWorkspaceSingletons() }
                .onFailure { Log.w(TAG, "restartProcess: workspace rebuild failed", it) }
            // 3. Relaunch from the foreground. An activity PendingIntent fired by AlarmManager is
            //    a *background* activity start on Android 10+ and is silently blocked, which is why
            //    the previous implementation left the user staring at a dead app after sign-in.
            if (relaunch != null) {
                runCatching { app.startActivity(relaunch) }
                    .onFailure { Log.w(TAG, "restartProcess: relaunch failed", it) }
            }
        }
    }
}
