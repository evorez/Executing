package `in`.evorez.executing.data.workspace

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import `in`.evorez.executing.data.db.ExecutingDatabase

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

    /** Is a workspace bound to an account right now? Widgets/workers must check this first. */
    fun isBound(context: Context): Boolean = AccountWorkspace.boundAccountKey(context).isNotBlank()

    /**
     * Binds [accountKey]'s isolated workspace.
     *
     * @return true when the active workspace actually changed, meaning the caller must restart.
     */
    fun bindAccount(context: Context, accountKey: String): Boolean {
        if (accountKey.isBlank()) return false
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
        val hadWorkspace = AccountWorkspace.boundAccountKey(context).isNotBlank()
        AccountWorkspace.lockDown(context)
        runCatching { ExecutingDatabase.closeAllInstances() }
        if (!hadWorkspace) {
            Log.i(TAG, "lockDown: no workspace was bound")
        }
    }

    /**
     * Controlled relaunch: start a fresh task and terminate the process so every lazy singleton
     * (database, repository, view model) is rebuilt against the newly bound workspace file.
     */
    fun restartProcess(context: Context) {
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
