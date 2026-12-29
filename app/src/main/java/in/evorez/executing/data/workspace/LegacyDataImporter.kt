package `in`.evorez.executing.data.workspace

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.UNCLAIMED_ACCOUNT_ID
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import java.io.File

/**
 * Sprint 1 (Option B) — one-time import of the pre-isolation workspace.
 *
 * The pre-1.0.0.4 database (`executing.db`) is the *legacy* store: its rows still carry
 * [UNCLAIMED_ACCOUNT_ID]. It is never opened as a normal workspace. When the user signs in for the
 * first time and the legacy file actually holds rows, the app asks exactly once:
 *
 *  - **Import** — legacy rows are copied into the account workspace and re-stamped with the
 *    account's id; legacy attachments are copied into the account's attachment folder. The legacy
 *    file is left untouched (a copy, never a move).
 *  - **Decline** — a *device-level, permanent* flag is recorded. The prompt is never shown again,
 *    for this or any other account, on this device.
 *
 * Legacy data is therefore never silently assigned to whichever account happens to sign in first.
 */
object LegacyDataImporter {

    private const val TAG = "LegacyDataImporter"

    /** The legacy database file is attached under this alias. */
    private const val LEGACY_ALIAS = "legacy"

    /**
     * Should the "Import existing local data into this account?" dialog be shown right now?
     *
     * True only when a workspace is bound, the user has never answered (neither for this account
     * nor device-wide), the legacy file exists and it really contains unclaimed rows.
     */
    fun shouldOfferImport(context: Context): Boolean {
        if (AccountWorkspace.isLegacyImportDeclinedDeviceWide(context)) return false
        val accountKey = AccountWorkspace.boundAccountKey(context)
        if (accountKey.isBlank()) return false
        if (AccountWorkspace.legacyDecision(context, accountKey) != null) return false
        if (!AccountWorkspace.hasLegacyDatabaseFile(context)) return false
        return runCatching { countLegacyRows(context) > 0 }.getOrElse {
            Log.w(TAG, "shouldOfferImport: unable to read legacy database", it)
            false
        }
    }

    /** Number of still-unclaimed rows across the account-scoped tables of the legacy file. */
    fun countLegacyRows(context: Context): Int {
        val db = ExecutingDatabase.getInstance(context).openHelper.writableDatabase
        attachLegacy(db, context)
        return try {
            var total = 0
            DatabaseMigrations.ACCOUNT_SCOPED_TABLES.forEach { table ->
                val columns = columnsOf(db, LEGACY_ALIAS, table)
                if (columns.isEmpty()) return@forEach
                val where = if ("accountId" in columns) {
                    " WHERE `accountId` = '$UNCLAIMED_ACCOUNT_ID'"
                } else {
                    ""
                }
                total += runCatching {
                    db.query("SELECT COUNT(*) FROM `$LEGACY_ALIAS`.`$table`$where").use { c ->
                        if (c.moveToFirst()) c.getInt(0) else 0
                    }
                }.getOrDefault(0)
            }
            total
        } finally {
            detachLegacy(db)
        }
    }

    /** Records a permanent device-wide decline and remembers it for the current account too. */
    fun declineImportForever(context: Context) {
        AccountWorkspace.recordLegacyImportDeclinedDeviceWide(context)
        AccountWorkspace.boundAccountKey(context)
            .takeIf { it.isNotBlank() }
            ?.let { AccountWorkspace.recordLegacyDecision(context, it, AccountWorkspace.DECISION_SEPARATE) }
        Log.i(TAG, "legacy import declined permanently for this device")
    }

    /**
     * Copies the legacy rows into the currently bound workspace, re-stamped with the bound account
     * id, and copies the legacy attachments into that account's folder.
     *
     * @return true when the copy committed. Nothing is recorded as "imported" on failure, so the
     * user can be offered the import again.
     */
    fun importIntoCurrentWorkspace(context: Context): Boolean {
        val accountKey = AccountWorkspace.boundAccountKey(context)
        if (accountKey.isBlank()) {
            Log.w(TAG, "import requested without a bound workspace; ignoring")
            return false
        }
        if (!AccountWorkspace.hasLegacyDatabaseFile(context)) return false

        val db = ExecutingDatabase.getInstance(context).openHelper.writableDatabase
        val copied = runCatching { copyRows(db, context, accountKey) }.getOrElse {
            Log.w(TAG, "row copy failed", it)
            false
        }
        if (!copied) return false

        runCatching { copyAttachments(context) }.onFailure {
            Log.w(TAG, "attachment copy failed; records are imported, media may be missing", it)
        }
        AccountWorkspace.recordLegacyDecision(context, accountKey, AccountWorkspace.DECISION_ADOPT)
        Log.i(TAG, "legacy workspace imported into the bound account")
        return true
    }

    // ---------------------------------------------------------------- rows

    private fun copyRows(db: SupportSQLiteDatabase, context: Context, accountKey: String): Boolean {
        val escapedKey = accountKey.replace("'", "''")
        // Foreign keys are switched off around the copy because parent/child insert order across
        // 36 tables is not guaranteed; the transaction still commits atomically.
        val foreignKeysWereOn = queryForeignKeyFlag(db)
        if (foreignKeysWereOn) runCatching { db.setForeignKeyConstraintsEnabled(false) }
        var openedTransaction = false
        attachLegacy(db, context)
        return try {
            db.beginTransaction()
            openedTransaction = true
            var any = false
            DatabaseMigrations.ACCOUNT_SCOPED_TABLES.forEach { table ->
                val columns = columnsOf(db, LEGACY_ALIAS, table)
                if (columns.isEmpty()) return@forEach
                val hasAccount = "accountId" in columns
                val columnList = columns.joinToString(", ") { "`$it`" }
                val selectList = columns.joinToString(", ") { column ->
                    if (column == "accountId") "'$escapedKey' AS `accountId`" else "`$column`"
                }
                val where = if (hasAccount) " WHERE `accountId` = '$UNCLAIMED_ACCOUNT_ID'" else ""
                val sql = "INSERT OR IGNORE INTO `$table` ($columnList) " +
                    "SELECT $selectList FROM `$LEGACY_ALIAS`.`$table`$where"
                val ok = runCatching { db.execSQL(sql) }.onFailure {
                    Log.w(TAG, "row copy skipped for table $table", it)
                }.isSuccess
                any = any || ok
            }
            db.setTransactionSuccessful()
            any
        } finally {
            if (openedTransaction) runCatching { db.endTransaction() }
            detachLegacy(db)
            // Any exception thrown before this point rolls the copy back, which is why the
            // caller only records the decision after this returns true.
            if (foreignKeysWereOn) runCatching { db.setForeignKeyConstraintsEnabled(true) }
        }
    }

    private fun queryForeignKeyFlag(db: SupportSQLiteDatabase): Boolean = runCatching {
        db.query("PRAGMA foreign_keys").use { c -> c.moveToFirst() && c.getInt(0) == 1 }
    }.getOrDefault(false)

    // ----------------------------------------------------------- attachments

    /**
     * Copies pre-isolation attachments from the shared root of each media store into the folder of
     * the account that is importing them. Sub-folders (other accounts' hashed folders, the signed
     * out folder) are skipped so nothing is ever copied across account boundaries.
     */
    private fun copyAttachments(context: Context) {
        copyLegacyTree(
            legacyRoot = File(context.filesDir, VoiceJournalStorage.ROOT_DIR_NAME),
            targetRoot = VoiceJournalStorage.rootDir(context)
        )
        copyLegacyTree(
            legacyRoot = File(context.filesDir, DiaryMediaStorage.ROOT_DIR_NAME),
            targetRoot = DiaryMediaStorage.rootDir(context)
        )
    }

    private fun copyLegacyTree(legacyRoot: File, targetRoot: File) {
        if (!legacyRoot.isDirectory) return
        if (legacyRoot.canonicalPath == targetRoot.canonicalPath) return
        val children = legacyRoot.listFiles() ?: return
        if (!targetRoot.exists()) targetRoot.mkdirs()
        children.forEach { child ->
            if (child.isDirectory) return@forEach // per-account / locked folders are never imported
            val target = File(targetRoot, child.name)
            if (target.exists()) return@forEach
            runCatching { child.copyTo(target, overwrite = false) }.onFailure {
                Log.w(TAG, "attachment copy failed for ${child.name}", it)
            }
        }
    }

    // ------------------------------------------------------------ sql helpers

    private fun attachLegacy(db: SupportSQLiteDatabase, context: Context) {
        val path = AccountWorkspace.databaseFile(context, AccountWorkspace.LEGACY_DB_NAME).absolutePath
            .replace("'", "''")
        runCatching { db.execSQL("DETACH DATABASE `$LEGACY_ALIAS`") }
        db.execSQL("ATTACH DATABASE '$path' AS `$LEGACY_ALIAS`")
    }

    private fun detachLegacy(db: SupportSQLiteDatabase) {
        runCatching { db.execSQL("DETACH DATABASE `$LEGACY_ALIAS`") }
    }

    private fun columnsOf(db: SupportSQLiteDatabase, schema: String, table: String): List<String> {
        val columns = mutableListOf<String>()
        runCatching {
            db.query("PRAGMA `$schema`.table_info(`$table`)").use { c ->
                val nameIndex = c.getColumnIndex("name")
                if (nameIndex >= 0) {
                    while (c.moveToNext()) columns += c.getString(nameIndex)
                }
            }
        }
        return columns
    }

    /** Kept for callers that want a plain SQLite handle (diagnostics only). */
    internal fun rawHandle(context: Context, name: String): SQLiteDatabase? =
        try {
            SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (err: Exception) {
            `in`.evorez.executing.data.backup.BackupDiagnostics.record(
                `in`.evorez.executing.data.backup.BackupDiagnostics.CODE_LEGACY_HANDLE_UNAVAILABLE,
                "read-only handle for $name unavailable (${err.message ?: err::class.java.simpleName})"
            )
            null
        }
}
