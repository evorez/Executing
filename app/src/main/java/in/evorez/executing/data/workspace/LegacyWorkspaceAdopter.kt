package `in`.evorez.executing.data.workspace

import android.content.Context
import android.util.Log
import java.io.File

/** Outcome of copying a legacy workspace into an account workspace. */
sealed interface LegacyAdoptionResult {
    /** Legacy data was copied into the account workspace and the original file was preserved. */
    data object Adopted : LegacyAdoptionResult

    /** There was nothing to adopt. */
    data object NothingToAdopt : LegacyAdoptionResult

    /** The account already owns a workspace; the adopt request was ignored on purpose. */
    data object AccountWorkspaceAlreadyExists : LegacyAdoptionResult

    data class Failed(val message: String) : LegacyAdoptionResult
}

/**
 * File-system side of the legacy ("guest era") migration described by
 * [LegacyWorkspacePolicy].
 *
 * Safety rules enforced here:
 *  - The legacy database is never deleted or modified in place; it is copied and then *moved*
 *    to a preserved, clearly named file so a rollback can always find it.
 *  - An existing account workspace is never overwritten.
 *  - Copying happens while the databases are closed (the caller closes them first).
 */
class LegacyWorkspaceAdopter(context: Context) {

    private val appContext = context.applicationContext

    private val databaseDirectory: File
        get() = appContext.getDatabasePath(AccountWorkspaceNaming.LEGACY_DATABASE_NAME).parentFile
            ?: appContext.filesDir

    fun hasLegacyWorkspace(): Boolean = AccountWorkspaceNaming
        .existingFilesFor(databaseDirectory, AccountWorkspaceNaming.LEGACY_DATABASE_NAME)
        .any { it.name == AccountWorkspaceNaming.LEGACY_DATABASE_NAME && it.length() > 0L }

    fun hasAccountWorkspace(accountId: String): Boolean {
        val name = AccountWorkspaceNaming.workspaceDatabaseName(accountId)
        return AccountWorkspaceNaming.existingFilesFor(databaseDirectory, name)
            .any { it.name == name && it.length() > 0L }
    }

    fun plan(accountId: String, recordedChoice: `in`.evorez.executing.auth.LegacyAdoptionChoice?): LegacyAdoptionPlan =
        LegacyWorkspacePolicy.plan(
            hasLegacyData = hasLegacyWorkspace(),
            accountWorkspaceExists = hasAccountWorkspace(accountId),
            recordedChoice = recordedChoice
        )

    /**
     * Copies the legacy workspace into [accountId]'s workspace and preserves the original.
     * Call only after every database instance has been closed.
     */
    fun adoptInto(accountId: String): LegacyAdoptionResult {
        if (!AccountWorkspaceNaming.isValidAccountId(accountId)) {
            return LegacyAdoptionResult.Failed("Invalid account identifier.")
        }
        val legacyFiles = AccountWorkspaceNaming.existingFilesFor(
            databaseDirectory,
            AccountWorkspaceNaming.LEGACY_DATABASE_NAME
        )
        val legacyDatabase = File(databaseDirectory, AccountWorkspaceNaming.LEGACY_DATABASE_NAME)
        if (!legacyDatabase.exists() || legacyDatabase.length() == 0L) {
            return LegacyAdoptionResult.NothingToAdopt
        }
        val targetName = AccountWorkspaceNaming.workspaceDatabaseName(accountId)
        val targetDatabase = File(databaseDirectory, targetName)
        if (targetDatabase.exists() && targetDatabase.length() > 0L) {
            return LegacyAdoptionResult.AccountWorkspaceAlreadyExists
        }
        return try {
            legacyFiles.forEach { source ->
                val suffix = source.name.removePrefix(AccountWorkspaceNaming.LEGACY_DATABASE_NAME)
                val destination = File(databaseDirectory, targetName + suffix)
                source.copyTo(destination, overwrite = true)
            }
            archiveLegacyFiles()
            LegacyAdoptionResult.Adopted
        } catch (error: Throwable) {
            Log.w(TAG, "Legacy workspace adoption failed", error)
            LegacyAdoptionResult.Failed(error.message ?: "Legacy workspace could not be copied.")
        }
    }

    /**
     * Moves the legacy files aside under a timestamped, human-readable name. Nothing is deleted,
     * so a rollback is a file rename away.
     */
    private fun archiveLegacyFiles() {
        val stamp = System.currentTimeMillis()
        AccountWorkspaceNaming.existingFilesFor(
            databaseDirectory,
            AccountWorkspaceNaming.LEGACY_DATABASE_NAME
        ).forEach { source ->
            val suffix = source.name.removePrefix(AccountWorkspaceNaming.LEGACY_DATABASE_NAME)
            val archiveName = "executing_legacy_preserved_$stamp$suffix"
            val destination = File(databaseDirectory, archiveName)
            val moved = source.renameTo(destination)
            if (!moved) {
                runCatching { source.copyTo(destination, overwrite = true) }
            }
        }
    }

    /** Name of the preserved legacy snapshot created most recently, for reporting/rollback. */
    fun preservedLegacySnapshots(): List<File> = databaseDirectory
        .listFiles()
        ?.filter { it.name.startsWith("executing_legacy_preserved_") }
        ?.sortedByDescending { it.name }
        .orEmpty()

    private companion object {
        const val TAG = "ExecutingWorkspace"
    }
}
