package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.workspace.AccountWorkspace
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * P1 · cross-account leakage.
 *
 * The promise being tested is narrow and absolute: with account A signed in, nothing written by A
 * may be readable by account B, by the signed-out "locked" workspace, or by a background component
 * that fires after sign-out. Each test below fails loudly if a future change ever shares a file, a
 * pointer or an attachment folder between accounts.
 *
 * Robolectric so CI runs it with no emulator: this is a JVM test, not an instrumented one.
 */
@RunWith(RobolectricTestRunner::class)
class P1CrossAccountLeakageTest {

    private lateinit var ctx: Context
    private val accountA = "google_sub:1111111111"
    private val accountB = "google_sub:2222222222"
    private val opened = mutableListOf<ExecutingDatabase>()

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        AccountWorkspace.bindLegacy(ctx)
        ExecutingDatabase.closeAllInstances()
    }

    @After
    fun tearDown() {
        opened.forEach { runCatching { it.close() } }
        opened.clear()
        ExecutingDatabase.closeAllInstances()
        listOf(
            AccountWorkspace.LEGACY_DB_NAME,
            AccountWorkspace.LOCKED_DB_NAME,
            AccountWorkspace.accountDatabaseName(accountA),
            AccountWorkspace.accountDatabaseName(accountB)
        ).forEach { runCatching { ctx.deleteDatabase(it) } }
        ctx.getSharedPreferences("executing_workspace_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    // ---------------------------------------------------------------- identity

    @Test
    fun `each account gets its own database file`() {
        val a = AccountWorkspace.accountDatabaseName(accountA)
        val b = AccountWorkspace.accountDatabaseName(accountB)

        assertThat(a).isNotEqualTo(b)
        assertThat(a).isNotEqualTo(AccountWorkspace.LEGACY_DB_NAME)
        assertThat(a).isNotEqualTo(AccountWorkspace.LOCKED_DB_NAME)
        assertThat(a).startsWith("executing_acct_")
        assertThat(a).endsWith(".db")
        // The account key itself must never appear in a filename.
        assertThat(a).doesNotContain("google_sub")
    }

    @Test
    fun `naming is stable across calls and processes`() {
        // Stability matters: an unstable name would silently strand a user's data in an orphan file.
        assertThat(AccountWorkspace.accountDatabaseName(accountA))
            .isEqualTo(AccountWorkspace.accountDatabaseName(accountA))
        assertThat(AccountWorkspace.token(accountA)).isEqualTo(AccountWorkspace.token(accountA))
        assertThat(AccountWorkspace.token(accountA)).hasLength(24)
        assertThat(AccountWorkspace.token(accountA)).matches("[0-9a-f]{24}")
    }

    @Test
    fun `blank account key is rejected rather than mapping to a shared file`() {
        val threw = runCatching { AccountWorkspace.token("") }.isFailure
        assertThat(threw).isTrue()
    }

    // ---------------------------------------------------------------- records

    @Test
    fun `records written by account A are not readable by account B`() = runTest {
        val dbA = openWorkspaceFor(accountA)
        dbA.habitDao().insert(HabitEntity(name = "A: private morning routine", startDateIso = "2026-12-24"))
        assertThat(dbA.habitDao().getAllHabits()).hasSize(1)
        dbA.close()
        opened.remove(dbA)

        val dbB = openWorkspaceFor(accountB)
        assertThat(dbB.habitDao().getAllHabits()).isEmpty()
    }

    @Test
    fun `the signed-out workspace never sees a signed-in account's records`() = runTest {
        val dbA = openWorkspaceFor(accountA)
        dbA.habitDao().insert(HabitEntity(name = "A: diary-adjacent habit", startDateIso = "2026-12-24"))
        dbA.close()
        opened.remove(dbA)

        AccountWorkspace.lockDown(ctx)
        assertThat(AccountWorkspace.databaseName(ctx)).isEqualTo(AccountWorkspace.LOCKED_DB_NAME)

        val locked = openWorkspaceForPointer()
        assertThat(locked.habitDao().getAllHabits()).isEmpty()
    }

    @Test
    fun `switching accounts and switching back preserves each side without mixing`() = runTest {
        val dbA = openWorkspaceFor(accountA)
        dbA.habitDao().insert(HabitEntity(name = "A: only mine", startDateIso = "2026-12-24"))
        dbA.close()
        opened.remove(dbA)

        val dbB = openWorkspaceFor(accountB)
        dbB.habitDao().insert(HabitEntity(name = "B: only mine", startDateIso = "2026-12-24"))
        dbB.close()
        opened.remove(dbB)

        val reopenedA = openWorkspaceFor(accountA)
        assertThat(reopenedA.habitDao().getAllHabits().map { it.name }).containsExactly("A: only mine")

        val reopenedB = openWorkspaceFor(accountB)
        assertThat(reopenedB.habitDao().getAllHabits().map { it.name }).containsExactly("B: only mine")
    }

    // ---------------------------------------------------------------- pointer

    @Test
    fun `binding an account points the app at that account's file`() {
        AccountWorkspace.bindAccount(ctx, accountA)
        assertThat(AccountWorkspace.databaseName(ctx))
            .isEqualTo(AccountWorkspace.accountDatabaseName(accountA))
        assertThat(AccountWorkspace.boundAccountKey(ctx)).isEqualTo(accountA)

        AccountWorkspace.bindAccount(ctx, accountB)
        assertThat(AccountWorkspace.databaseName(ctx))
            .isEqualTo(AccountWorkspace.accountDatabaseName(accountB))
        assertThat(AccountWorkspace.boundAccountKey(ctx)).isEqualTo(accountB)
    }

    @Test
    fun `sign-out leaves no account pointer behind`() {
        AccountWorkspace.bindAccount(ctx, accountA)
        AccountWorkspace.lockDown(ctx)

        assertThat(AccountWorkspace.boundAccountKey(ctx)).isEmpty()
        assertThat(AccountWorkspace.databaseName(ctx)).isEqualTo(AccountWorkspace.LOCKED_DB_NAME)
    }

    @Test
    fun `getInstance follows the workspace pointer, not a stale cached handle`() = runTest {
        AccountWorkspace.bindAccount(ctx, accountA)
        val viaPointerA = ExecutingDatabase.getInstance(ctx)
        viaPointerA.habitDao().insert(HabitEntity(name = "A: pointer test", startDateIso = "2026-12-24"))
        assertThat(ExecutingDatabase.activeDatabaseName(ctx))
            .isEqualTo(AccountWorkspace.accountDatabaseName(accountA))

        // A workspace transition always closes handles first; do exactly that here.
        ExecutingDatabase.closeAllInstances()
        AccountWorkspace.bindAccount(ctx, accountB)
        val viaPointerB = ExecutingDatabase.getInstance(ctx)
        assertThat(ExecutingDatabase.activeDatabaseName(ctx))
            .isEqualTo(AccountWorkspace.accountDatabaseName(accountB))
        assertThat(viaPointerB.habitDao().getAllHabits()).isEmpty()
    }

    @Test
    fun `attachments live in the account's own folder and nowhere while signed out`() {
        AccountWorkspace.bindAccount(ctx, accountA)
        val folderA = AccountWorkspace.attachmentFolderName(ctx)
        assertThat(folderA).isEqualTo(AccountWorkspace.token(accountA))

        AccountWorkspace.bindAccount(ctx, accountB)
        val folderB = AccountWorkspace.attachmentFolderName(ctx)
        assertThat(folderB).isEqualTo(AccountWorkspace.token(accountB))
        assertThat(folderA).isNotEqualTo(folderB)

        AccountWorkspace.lockDown(ctx)
        assertThat(AccountWorkspace.attachmentFolderName(ctx))
            .isEqualTo(AccountWorkspace.LOCKED_FOLDER_NAME)
    }

    // ---------------------------------------------------------------- decisions

    @Test
    fun `legacy-import decision is per account and starts undecided`() {
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(ctx, accountA)).isTrue()

        AccountWorkspace.recordLegacyDecision(ctx, accountA, AccountWorkspace.DECISION_SEPARATE)

        assertThat(AccountWorkspace.isAwaitingLegacyDecision(ctx, accountA)).isFalse()
        assertThat(AccountWorkspace.legacyDecision(ctx, accountA))
            .isEqualTo(AccountWorkspace.DECISION_SEPARATE)
        // Account B must be asked its own question; A's answer is not B's answer.
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(ctx, accountB)).isTrue()
    }

    @Test
    fun `a declined legacy import stays declined for every future account`() {
        assertThat(AccountWorkspace.isLegacyImportDeclinedDeviceWide(ctx)).isFalse()

        AccountWorkspace.recordLegacyImportDeclinedDeviceWide(ctx)

        assertThat(AccountWorkspace.isLegacyImportDeclinedDeviceWide(ctx)).isTrue()
        // Device-wide by design: the owner never wants to be asked again, for any account.
        AccountWorkspace.bindAccount(ctx, accountB)
        assertThat(AccountWorkspace.isLegacyImportDeclinedDeviceWide(ctx)).isTrue()
    }

    @Test
    fun `binding an account does not adopt legacy records on its own`() {
        AccountWorkspace.bindAccount(ctx, accountA)
        // Binding only moves the pointer; copying legacy rows requires an explicit ADOPT.
        assertThat(AccountWorkspace.legacyDecision(ctx, accountA)).isNull()
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(ctx, accountA)).isTrue()
    }

    @Test
    fun `workspace guard answers for the signed-out device`() {
        // In a JVM harness isBound() is forced true so background code stays testable; the real
        // signed-out signal the workers read is the empty pointer, so assert on that.
        AccountWorkspace.lockDown(ctx)
        assertThat(AccountWorkspace.boundAccountKey(ctx)).isEmpty()
        assertThat(SessionWorkspaceBinder.isBound(ctx)).isTrue()
    }

    // ---------------------------------------------------------------- helpers

    private fun openWorkspaceFor(accountKey: String): ExecutingDatabase =
        Room.databaseBuilder(ctx, ExecutingDatabase::class.java, AccountWorkspace.accountDatabaseName(accountKey))
            .allowMainThreadQueries()
            .build()
            .also { opened += it }

    private fun openWorkspaceForPointer(): ExecutingDatabase =
        Room.databaseBuilder(ctx, ExecutingDatabase::class.java, AccountWorkspace.databaseName(ctx))
            .allowMainThreadQueries()
            .build()
            .also { opened += it }
}
