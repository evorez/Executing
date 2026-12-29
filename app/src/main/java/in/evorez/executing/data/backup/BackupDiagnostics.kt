package `in`.evorez.executing.data.backup

import android.util.Log

/**
 * Records the failures that backup/restore used to swallow.
 *
 * Built 2026-12-24 after the audit listed 23 silent-catch sites across `data/backup`,
 * `data/cloud` and `data/workspace`. Most of those are legitimately benign (a URL that will
 * not parse, an optional field that will not decode). The dangerous ones are
 * where something real is dropped — above all a voice clip that cannot be base64-decoded during
 * a restore: the user's own audio vanished and nothing anywhere said so.
 *
 * Design notes:
 * - every entry is logged immediately, so logcat always carries the truth;
 * - the last [MAX_ENTRIES] are also kept in memory so the UI can tell the user afterwards;
 * - [drain] is destructive on purpose: a warning is shown once, not forever;
 * - no I/O, no prefs, no coroutines — safe to call from any thread inside a restore transaction.
 */
object BackupDiagnostics {

    private const val TAG = "ExecutingBackup"
    private const val MAX_ENTRIES = 100

    /** Codes are stable strings so tests and the UI can key off them. */
    const val CODE_VOICE_ASSET_DROPPED = "VOICE_ASSET_DROPPED"
    const val CODE_VOICE_ASSET_TOO_LARGE = "VOICE_ASSET_TOO_LARGE"
    const val CODE_SETTINGS_SNAPSHOT_UNAVAILABLE = "SETTINGS_SNAPSHOT_UNAVAILABLE"
    const val CODE_STREAM_OPEN_FALLBACK = "STREAM_OPEN_FALLBACK"
    const val CODE_LEGACY_HANDLE_UNAVAILABLE = "LEGACY_HANDLE_UNAVAILABLE"

    data class Entry(
        val code: String,
        val detail: String,
        val atMillis: Long = System.currentTimeMillis()
    )

    private val entries = ArrayDeque<Entry>(MAX_ENTRIES)

    @Synchronized
    fun record(code: String, detail: String) {
        Log.w(TAG, "$code · $detail")
        if (entries.size >= MAX_ENTRIES) entries.removeFirst()
        entries.addLast(Entry(code = code, detail = detail))
    }

    @Synchronized
    fun snapshot(): List<Entry> = entries.toList()

    @Synchronized
    fun drain(): List<Entry> {
        val copy = entries.toList()
        entries.clear()
        return copy
    }

    @Synchronized
    fun countOf(code: String): Int = entries.count { it.code == code }

    @Synchronized
    fun clear() = entries.clear()
}
