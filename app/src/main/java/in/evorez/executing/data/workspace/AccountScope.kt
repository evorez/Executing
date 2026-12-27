package `in`.evorez.executing.data.workspace

import android.content.Context
import `in`.evorez.executing.data.db.UNCLAIMED_ACCOUNT_ID

/**
 * Sprint 1 (Option B) — the account identity every newly written row is stamped with.
 *
 * Option B isolates data by *database file*, so query filtering is not required. The `accountId`
 * column is still written on every insert because it keeps the legacy sentinel contract intact and
 * lets the backup layer decide what it may carry. Rather than threading a context or account key
 * through 361 call sites, the value is a single process-wide value that
 * [ExecutingApplication] refreshes from the bound workspace pointer before anything can open the
 * database.
 *
 * Defaults to [UNCLAIMED_ACCOUNT_ID]: while signed out, or in a JVM unit test that never runs
 * [ExecutingApplication.onCreate], rows are stamped exactly as they were before this change.
 */
object AccountScope {

    /** Stable id of the account that owns the currently bound workspace, or the legacy sentinel. */
    @Volatile
    var currentAccountId: String = UNCLAIMED_ACCOUNT_ID
        private set

    /** Re-reads the bound workspace pointer. Called from `Application.onCreate`. */
    fun refresh(context: Context) {
        currentAccountId = AccountWorkspace.boundAccountKey(context).ifBlank { UNCLAIMED_ACCOUNT_ID }
    }

    /** Test / import hook: forces the value without touching SharedPreferences. */
    fun overrideForCurrentProcess(accountId: String) {
        currentAccountId = accountId.ifBlank { UNCLAIMED_ACCOUNT_ID }
    }
}
