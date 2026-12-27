package `in`.evorez.executing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.workspace.AccountWorkspace
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Sprint 1 §05/§06 — account workspace boundary.
 *
 * These tests cover the decision logic that protects one account's records from another account and
 * from signed-out background components. They intentionally do not touch real Room files.
 */
@RunWith(RobolectricTestRunner::class)
class Sprint1AccountWorkspaceTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("executing_workspace_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun `1 a fresh install opens the legacy workspace and is bound to no account`() {
        assertThat(AccountWorkspace.databaseName(context)).isEqualTo(AccountWorkspace.LEGACY_DB_NAME)
        assertThat(AccountWorkspace.boundAccountKey(context)).isEmpty()
    }

    @Test
    fun `2 account workspace names are stable per account and distinct across accounts`() {
        val first = AccountWorkspace.accountDatabaseName("account-a")
        val again = AccountWorkspace.accountDatabaseName("account-a")
        val other = AccountWorkspace.accountDatabaseName("account-b")

        assertThat(first).isEqualTo(again)
        assertThat(first).isNotEqualTo(other)
        assertThat(first).startsWith("executing_acct_")
        assertThat(first).endsWith(".db")
        // The raw account key is never used in a file name; only a derived token is.
        assertThat(first).doesNotContain("account-a")
    }

    @Test
    fun `3 binding an account isolates the workspace and locking down never points at it`() {
        AccountWorkspace.bindAccount(context, "account-a")
        assertThat(AccountWorkspace.databaseName(context))
            .isEqualTo(AccountWorkspace.accountDatabaseName("account-a"))
        assertThat(AccountWorkspace.boundAccountKey(context)).isEqualTo("account-a")

        AccountWorkspace.lockDown(context)
        assertThat(AccountWorkspace.databaseName(context)).isEqualTo(AccountWorkspace.LOCKED_DB_NAME)
        assertThat(AccountWorkspace.databaseName(context))
            .isNotEqualTo(AccountWorkspace.accountDatabaseName("account-a"))
        assertThat(AccountWorkspace.boundAccountKey(context)).isEmpty()
    }

    @Test
    fun `4 legacy assignment starts undecided and the decision does not leak between accounts`() {
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(context, "account-a")).isTrue()

        AccountWorkspace.recordLegacyDecision(context, "account-a", AccountWorkspace.DECISION_SEPARATE)

        assertThat(AccountWorkspace.isAwaitingLegacyDecision(context, "account-a")).isFalse()
        assertThat(AccountWorkspace.legacyDecision(context, "account-a"))
            .isEqualTo(AccountWorkspace.DECISION_SEPARATE)
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(context, "account-b")).isTrue()
    }

    @Test
    fun `5 unsupported legacy decisions are rejected and never stored`() {
        val threw = runCatching {
            AccountWorkspace.recordLegacyDecision(context, "account-a", "AUTO_ASSIGN_EVERYTHING")
        }.isFailure

        assertThat(threw).isTrue()
        assertThat(AccountWorkspace.isAwaitingLegacyDecision(context, "account-a")).isTrue()
    }

    @Test
    fun `6 binding the legacy workspace again clears the account binding`() {
        AccountWorkspace.bindAccount(context, "account-a")
        AccountWorkspace.bindLegacy(context)

        assertThat(AccountWorkspace.databaseName(context)).isEqualTo(AccountWorkspace.LEGACY_DB_NAME)
        assertThat(AccountWorkspace.boundAccountKey(context)).isEmpty()
    }
}
