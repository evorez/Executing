package `in`.evorez.executing.data.workspace

import `in`.evorez.executing.auth.LegacyAdoptionChoice
import java.io.File
import java.security.MessageDigest

/**
 * Account data isolation strategy (Sprint 1, ADR-001).
 *
 * Each Google account owns a private SQLite file. The file name is derived from a hash of the
 * stable Google subject identifier, so Account B physically cannot open (or even name) Account
 * A's workspace. A per-row `accountId` column was rejected because it leaves one shared file
 * where a single forgotten `WHERE` clause leaks another account's data.
 *
 * The mapping is deterministic: signing back in with Account A reopens exactly the same file,
 * which is how preserved local workspaces are restored without any server round trip.
 */
object AccountWorkspaceNaming {

    /** The pre-account database created by earlier versions of Executing. */
    const val LEGACY_DATABASE_NAME: String = "executing.db"

    /** In-memory workspace used while signed out so no file-backed data is reachable. */
    const val LOCKED_SANDBOX_NAME: String = ":memory:locked"

    private const val PREFIX = "executing_ws_"
    private const val HASH_LENGTH = 24
    private const val MAX_ACCOUNT_ID_LENGTH = 256

    /**
     * Returns the database file name for [accountId].
     *
     * Only [accountId] may be used: e-mail addresses and display names are mutable and are
     * therefore never accepted as an ownership key.
     */
    fun workspaceDatabaseName(accountId: String): String {
        require(isValidAccountId(accountId)) { "Invalid account identifier" }
        return PREFIX + sha256Hex(accountId).take(HASH_LENGTH) + ".db"
    }

    fun isValidAccountId(accountId: String): Boolean =
        accountId.isNotBlank() &&
            accountId.length <= MAX_ACCOUNT_ID_LENGTH &&
            accountId.none { it.isWhitespace() || it == '/' || it == '\\' }

    /** SQLite side-car files that must move with the database during adoption. */
    fun sideCarFileNames(databaseName: String): List<String> =
        listOf(databaseName, "$databaseName-wal", "$databaseName-shm", "$databaseName-journal")

    fun existingFilesFor(directory: File, databaseName: String): List<File> =
        sideCarFileNames(databaseName).map { File(directory, it) }.filter { it.exists() }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        val builder = StringBuilder(digest.size * 2)
        digest.forEach { byte ->
            val unsigned = byte.toInt() and 0xFF
            builder.append(HEX[unsigned ushr 4])
            builder.append(HEX[unsigned and 0x0F])
        }
        return builder.toString()
    }

    private const val HEX = "0123456789abcdef"
}

/** What should happen to pre-account ("guest era") local data for this account. */
sealed interface LegacyAdoptionPlan {

    /** Nothing to migrate: no legacy database on this device. */
    data object NoLegacyData : LegacyAdoptionPlan

    /** This account already has its own workspace. Never overwritten by legacy data. */
    data object UseExistingAccountWorkspace : LegacyAdoptionPlan

    /** Legacy data exists and no decision has been recorded: ask the user explicitly. */
    data object PromptUser : LegacyAdoptionPlan

    /** The user confirmed that legacy data belongs to this account. */
    data object AdoptLegacyIntoAccount : LegacyAdoptionPlan

    /** The user chose to keep legacy data aside and start this account empty. */
    data object PreserveLegacyAndStartEmpty : LegacyAdoptionPlan
}

/**
 * Pure policy for legacy adoption. No file system access, no Android dependencies, so the
 * complete decision matrix is unit-tested.
 */
object LegacyWorkspacePolicy {

    fun plan(
        hasLegacyData: Boolean,
        accountWorkspaceExists: Boolean,
        recordedChoice: LegacyAdoptionChoice?
    ): LegacyAdoptionPlan {
        if (accountWorkspaceExists) return LegacyAdoptionPlan.UseExistingAccountWorkspace
        if (!hasLegacyData) return LegacyAdoptionPlan.NoLegacyData
        return when (recordedChoice) {
            LegacyAdoptionChoice.ADOPT -> LegacyAdoptionPlan.AdoptLegacyIntoAccount
            LegacyAdoptionChoice.KEEP_SEPARATE -> LegacyAdoptionPlan.PreserveLegacyAndStartEmpty
            null -> LegacyAdoptionPlan.PromptUser
        }
    }
}
