package `in`.evorez.executing.data.workspace

import android.content.Context
import android.util.Log
import `in`.evorez.executing.auth.AccountSession
import `in`.evorez.executing.auth.LegacyAdoptionChoice
import `in`.evorez.executing.auth.SessionStorage
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.repository.ExecutingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Owns which account workspace is currently open.
 *
 * Invariants
 *  - At most one account workspace is open at a time (single active account rule).
 *  - When no session is active the manager serves a locked, in-memory sandbox database so no
 *    file-backed private data is reachable from any code path.
 *  - Opening a workspace for a different account always closes the previous one first.
 */
class AccountWorkspaceManager(
    context: Context,
    private val sessionStorage: SessionStorage
) {

    private val appContext = context.applicationContext
    private val adopter = LegacyWorkspaceAdopter(appContext)

    private val _isReady = MutableStateFlow(false)

    /** True once the authenticated account's database is open and safe to read. */
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    @Volatile
    private var activeAccountId: String? = null

    @Volatile
    private var activeDatabaseName: String? = null

    @Volatile
    private var activeDatabase: ExecutingDatabase? = null

    @Volatile
    private var activeRepository: ExecutingRepository? = null

    @Volatile
    private var lockedRepository: ExecutingRepository? = null

    val currentAccountId: String? get() = activeAccountId

    /**
     * Database for the active account, or the locked sandbox while signed out.
     * Never returns another account's workspace.
     */
    val database: ExecutingDatabase
        get() = activeDatabase ?: ExecutingDatabase.lockedSandbox(appContext)

    /** Repository bound to [database]. */
    val repository: ExecutingRepository
        get() {
            activeRepository?.let { return it }
            val locked = lockedRepository
            if (locked != null) return locked
            val created = ExecutingRepository(database)
            lockedRepository = created
            return created
        }

    /** Directory holding the SQLite files, exposed for diagnostics and tests. */
    val databaseDirectory: File
        get() = appContext.getDatabasePath(AccountWorkspaceNaming.LEGACY_DATABASE_NAME).parentFile
            ?: appContext.filesDir

    suspend fun openFor(session: AccountSession) = withContext(Dispatchers.IO) {
        if (activeAccountId == session.accountId && activeDatabase != null) {
            _isReady.value = true
            return@withContext
        }
        closeActiveWorkspace()
        val databaseName = AccountWorkspaceNaming.workspaceDatabaseName(session.accountId)
        val opened = runCatching { ExecutingDatabase.getInstance(appContext, databaseName) }
            .onFailure { Log.e(TAG, "Unable to open workspace for account", it) }
            .getOrNull()
        if (opened == null) {
            _isReady.value = false
            return@withContext
        }
        activeAccountId = session.accountId
        activeDatabaseName = databaseName
        activeDatabase = opened
        activeRepository = ExecutingRepository(opened)
        _isReady.value = true
    }

    /**
     * Closes the active account workspace and releases its file handle. Called during sign-out
     * and before a destructive workspace operation such as legacy adoption.
     */
    suspend fun closeActiveWorkspace() = withContext(Dispatchers.IO) {
        val name = activeDatabaseName
        _isReady.value = false
        activeRepository = null
        activeDatabase = null
        activeAccountId = null
        activeDatabaseName = null
        if (name != null) {
            ExecutingDatabase.closeInstance(name)
        }
    }

    suspend fun legacyPlanFor(accountId: String): LegacyAdoptionPlan = withContext(Dispatchers.IO) {
        val recorded = runCatching { sessionStorage.readLegacyAdoptionChoice(accountId) }.getOrNull()
        adopter.plan(accountId, recorded)
    }

    suspend fun recordLegacyChoice(accountId: String, choice: LegacyAdoptionChoice) =
        withContext(Dispatchers.IO) {
            runCatching { sessionStorage.writeLegacyAdoptionChoice(accountId, choice) }
        }

    /**
     * Adopts the legacy workspace into [accountId]. All databases are closed first so the copy
     * is consistent; the account workspace is reopened by the caller afterwards.
     */
    suspend fun adoptLegacyWorkspace(accountId: String): LegacyAdoptionResult =
        withContext(Dispatchers.IO) {
            closeActiveWorkspace()
            ExecutingDatabase.closeAllInstances()
            val result = adopter.adoptInto(accountId)
            if (result is LegacyAdoptionResult.Adopted) {
                recordLegacyChoice(accountId, LegacyAdoptionChoice.ADOPT)
            }
            result
        }

    /** True when the given account is the one that currently owns the open workspace. */
    fun isActiveAccount(accountId: String): Boolean = activeAccountId == accountId

    fun preservedLegacySnapshots(): List<File> = adopter.preservedLegacySnapshots()

    private companion object {
        const val TAG = "ExecutingWorkspace"
    }
}
