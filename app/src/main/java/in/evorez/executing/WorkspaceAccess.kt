package `in`.evorez.executing

import android.content.Context
import `in`.evorez.executing.data.db.ExecutingDatabase

/**
 * Sprint 1 — single entry point for background components that have no ViewModel.
 *
 * Widgets, receivers, notification services and boot handlers must never open a database by
 * name. They ask for "the workspace of the signed-in account" instead:
 *
 *  - signed in  => that account's private SQLite file,
 *  - signed out => a locked in-memory sandbox (reads return nothing, no file is opened).
 *
 * This is what keeps Account A's data unreachable from Account B's widget refresh, and what
 * makes widgets and notifications harmless after a sign-out.
 */
fun Context.executingWorkspaceDatabase(): ExecutingDatabase {
    val app = applicationContext as? ExecutingApplication
        ?: return ExecutingDatabase.lockedSandbox(applicationContext)
    return app.workspace.database
}

/** True only while an account session is active. Background work must gate on this. */
fun Context.isExecutingSessionActive(): Boolean =
    (applicationContext as? ExecutingApplication)?.auth?.isAuthenticated == true
