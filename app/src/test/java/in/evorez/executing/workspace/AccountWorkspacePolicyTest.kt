package `in`.evorez.executing.workspace

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.auth.LegacyAdoptionChoice
import `in`.evorez.executing.data.workspace.AccountWorkspaceNaming
import `in`.evorez.executing.data.workspace.LegacyAdoptionPlan
import `in`.evorez.executing.data.workspace.LegacyWorkspacePolicy
import org.junit.Test

/**
 * Sprint 1 — account data isolation and legacy migration policy (requirements 09–11, 21–22).
 *
 * These are pure JVM tests: naming, collision behaviour and the complete legacy decision
 * matrix. File-system adoption itself is covered by the instrumented suite
 * (PortableBackupInstrumentedTest) because it needs a real app sandbox.
 */
class AccountWorkspacePolicyTest {

    @Test
    fun `workspace name is deterministic for the same account`() {
        val first = AccountWorkspaceNaming.workspaceDatabaseName("google-sub-A")
        val second = AccountWorkspaceNaming.workspaceDatabaseName("google-sub-A")
        assertThat(first).isEqualTo(second)
        assertThat(first).startsWith("executing_ws_")
        assertThat(first).endsWith(".db")
    }

    @Test
    fun `different accounts never share a workspace file`() {
        val names = (1..200).map { AccountWorkspaceNaming.workspaceDatabaseName("google-sub-$it") }
        assertThat(names.toSet().size).isEqualTo(names.size)
        assertThat(names).doesNotContain(AccountWorkspaceNaming.LEGACY_DATABASE_NAME)
    }

    @Test
    fun `workspace names are filesystem safe and bounded`() {
        val name = AccountWorkspaceNaming.workspaceDatabaseName("105292453563874058472")
        assertThat(name.length).isLessThan(64)
        assertThat(name).matches("[a-z0-9_.]+")
    }

    @Test
    fun `invalid account identifiers are rejected`() {
        val invalid = listOf("", "   ", "has space", "slash/inside", "back\\slash")
        invalid.forEach { candidate ->
            assertThat(AccountWorkspaceNaming.isValidAccountId(candidate)).isFalse()
            val threw = runCatching { AccountWorkspaceNaming.workspaceDatabaseName(candidate) }.isFailure
            assertThat(threw).isTrue()
        }
        assertThat(AccountWorkspaceNaming.isValidAccountId("google-sub-A")).isTrue()
    }

    @Test
    fun `sidecar files travel with the database`() {
        assertThat(AccountWorkspaceNaming.sideCarFileNames("executing_ws_x.db"))
            .containsExactly("executing_ws_x.db", "executing_ws_x.db-wal", "executing_ws_x.db-shm", "executing_ws_x.db-journal")
    }

    @Test
    fun `legacy data is never auto assigned to the first account`() {
        // Legacy data present, no decision recorded => always ask the user.
        assertThat(
            LegacyWorkspacePolicy.plan(
                hasLegacyData = true,
                accountWorkspaceExists = false,
                recordedChoice = null
            )
        ).isEqualTo(LegacyAdoptionPlan.PromptUser)
    }

    @Test
    fun `an existing account workspace is never replaced by legacy data`() {
        assertThat(
            LegacyWorkspacePolicy.plan(
                hasLegacyData = true,
                accountWorkspaceExists = true,
                recordedChoice = LegacyAdoptionChoice.ADOPT
            )
        ).isEqualTo(LegacyAdoptionPlan.UseExistingAccountWorkspace)
    }

    @Test
    fun `recorded adoption decision is honoured`() {
        assertThat(
            LegacyWorkspacePolicy.plan(true, false, LegacyAdoptionChoice.ADOPT)
        ).isEqualTo(LegacyAdoptionPlan.AdoptLegacyIntoAccount)
        assertThat(
            LegacyWorkspacePolicy.plan(true, false, LegacyAdoptionChoice.KEEP_SEPARATE)
        ).isEqualTo(LegacyAdoptionPlan.PreserveLegacyAndStartEmpty)
    }

    @Test
    fun `devices without legacy data skip migration`() {
        assertThat(
            LegacyWorkspacePolicy.plan(
                hasLegacyData = false,
                accountWorkspaceExists = false,
                recordedChoice = null
            )
        ).isEqualTo(LegacyAdoptionPlan.NoLegacyData)
    }

    @Test
    fun `stable identifiers survive a display identity change`() {
        // Ownership is keyed on the Google subject id, so renaming an account or changing its
        // e-mail still resolves to the very same workspace file.
        val before = AccountWorkspaceNaming.workspaceDatabaseName("google-sub-A")
        val after = AccountWorkspaceNaming.workspaceDatabaseName("google-sub-A")
        assertThat(before).isEqualTo(after)
        assertThat(AccountWorkspaceNaming.workspaceDatabaseName("renamed@example.com"))
            .isNotEqualTo(before)
    }
}
