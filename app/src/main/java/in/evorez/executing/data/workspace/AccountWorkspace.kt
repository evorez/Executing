package `in`.evorez.executing.data.workspace

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/**
 * Sprint 1 — per-account local workspace boundary.
 *
 * Executing allows exactly **one** active Google account at a time, but a device can be used by
 * more than one person over its lifetime (sign out, sign in with another account). Each account
 * therefore needs its own Room database file so that Account B can never read Account A's records.
 *
 * The binding is keyed on the *stable* `accountKey` derived from the Google ID token `sub` claim
 * (`sha256("google_sub:<sub>")`), never on a display name or an e-mail string.
 *
 * Three workspace targets exist:
 *  - `executing.db`          — the pre-1.0.0.4 workspace and the "unassigned legacy data" store.
 *  - `executing_acct_<token>.db` — one isolated workspace per authenticated account.
 *  - `executing_locked.db`   — an intentionally empty workspace used while signed out, so that
 *                              widgets, workers or notifications that fire after logout can never
 *                              read a signed-in account's private records.
 *
 * This class is pure decision + pointer logic; it never deletes a database file, never moves one
 * and never copies records without an explicit user decision ([recordLegacyDecision] with
 * [DECISION_ADOPT]).
 */
object AccountWorkspace {

    /** Pre-account workspace; also the unassigned legacy data store. Never deleted. */
    const val LEGACY_DB_NAME = "executing.db"

    /** Empty workspace used while signed out. Background components must never see private data. */
    const val LOCKED_DB_NAME = "executing_locked.db"

    /** The user explicitly chose "assign my earlier local data to this account". */
    const val DECISION_ADOPT = "ADOPT"

    /** The user explicitly chose "keep my earlier local data separate from this account". */
    const val DECISION_SEPARATE = "SEPARATE"

    private const val PREFS_NAME = "executing_workspace_v1"
    private const val KEY_DB_NAME = "db_name"
    private const val KEY_BOUND_ACCOUNT = "bound_account_key"
    private const val DECISION_PREFIX = "legacy_decision_"
    private const val TOKEN_LENGTH = 24

    /** The database file the application must open right now. Defaults to the legacy workspace. */
    fun databaseName(context: Context): String =
        prefs(context).getString(KEY_DB_NAME, null)?.takeIf { it.isNotBlank() } ?: LEGACY_DB_NAME

    /** The account that owns the currently bound workspace, or empty while signed out. */
    fun boundAccountKey(context: Context): String =
        prefs(context).getString(KEY_BOUND_ACCOUNT, "").orEmpty()

    /** Isolated database file name for [accountKey]. Stable across re-installs of the same account. */
    fun accountDatabaseName(accountKey: String): String = "executing_acct_${token(accountKey)}.db"

    /** File-system safe, collision-resistant token derived from the stable account key. */
    fun token(accountKey: String): String {
        require(accountKey.isNotBlank()) { "accountKey must not be blank" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("workspace:$accountKey".toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(digest.size * 2)
        digest.forEach { byte -> hex.append("%02x".format(byte)) }
        return hex.substring(0, TOKEN_LENGTH)
    }

    /** Recorded legacy-assignment decision for [accountKey], or `null` when undecided. */
    fun legacyDecision(context: Context, accountKey: String): String? =
        prefs(context).getString(DECISION_PREFIX + token(accountKey), null)

    /**
     * `true` while the user has not answered "assign earlier local data to this account?".
     * Legacy data must never be assigned while this returns `true`.
     */
    fun isAwaitingLegacyDecision(context: Context, accountKey: String): Boolean =
        legacyDecision(context, accountKey) == null

    /** Records the user's explicit decision. Only [DECISION_ADOPT] permits a later copy. */
    fun recordLegacyDecision(context: Context, accountKey: String, decision: String) {
        require(decision == DECISION_ADOPT || decision == DECISION_SEPARATE) {
            "Unsupported legacy decision: $decision"
        }
        prefs(context).edit().putString(DECISION_PREFIX + token(accountKey), decision).apply()
    }

    /**
     * Binds the isolated workspace for [accountKey].
     *
     * Copying legacy records is intentionally **not** part of binding: the caller must first obtain
     * the user's explicit confirmation and call [recordLegacyDecision] with [DECISION_ADOPT].
     */
    fun bindAccount(context: Context, accountKey: String) {
        prefs(context).edit()
            .putString(KEY_DB_NAME, accountDatabaseName(accountKey))
            .putString(KEY_BOUND_ACCOUNT, accountKey)
            .apply()
    }

    /** Binds the legacy (unassigned) workspace, used by installs that have not signed in yet. */
    fun bindLegacy(context: Context) {
        prefs(context).edit()
            .putString(KEY_DB_NAME, LEGACY_DB_NAME)
            .remove(KEY_BOUND_ACCOUNT)
            .apply()
    }

    /**
     * Points the application at the empty locked workspace after an explicit sign-out, so that any
     * background component that runs before the next sign-in sees no private records.
     */
    fun lockDown(context: Context) {
        prefs(context).edit()
            .putString(KEY_DB_NAME, LOCKED_DB_NAME)
            .remove(KEY_BOUND_ACCOUNT)
            .apply()
    }

    /** Absolute path of a workspace database file (callers use this for copy / inspect operations). */
    fun databaseFile(context: Context, name: String) = context.getDatabasePath(name)

    /** Whether the pre-account workspace file exists and holds any content. */
    fun hasLegacyDatabaseFile(context: Context): Boolean =
        context.getDatabasePath(LEGACY_DB_NAME).let { it.exists() && it.length() > 0L }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
