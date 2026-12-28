package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.PremiumGateMatrix
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * P2 · "audit every Free/Premium gate — no matrix frozen, so no gate can be called correct".
 *
 * This freezes the matrix against the *enforced* production policy, so a change to
 * `EntitlementFeatureConfig.PRODUCTION_ENFORCED`, to `isEditionAccessible` or to the widget lock has
 * to come here and argue for itself. Anything listed as NOT_ENFORCED is a recorded owner decision,
 * not an oversight.
 */
class P2PremiumGateMatrixTest {

    private val production = EntitlementFeatureConfig.PRODUCTION_ENFORCED

    private val freeState = EntitlementManager.FREE_BASELINE

    private val premiumState = EntitlementState(
        effectiveTier = AccessTier.FULL_PREMIUM,
        isLifetime = true,
        adsEnabled = false,
        unlockedSpecialEditionsLimit = Int.MAX_VALUE,
        enforceTaskLimits = production.enforceTaskLimits,
        enforceThemeLocks = production.enforceThemeLocks,
        enforceWidgetCustomizationLock = production.enforceWidgetCustomizationLock,
        canCustomizeWidgets = true
    )

    @Test
    fun `classic is always available to everyone`() {
        AppEdition.entries.forEach { edition ->
            if (edition == AppEdition.CLASSIC) {
                assertThat(PremiumGateMatrix.editionVerdict(freeState, edition).allowed).isTrue()
                assertThat(PremiumGateMatrix.editionVerdict(premiumState, edition).allowed).isTrue()
            }
        }
    }

    @Test
    fun `free account is denied every special edition, and the denial is enforced`() {
        val special = AppEdition.entries.filter { it != AppEdition.CLASSIC }
        assertThat(special).hasSize(5)
        special.forEach { edition ->
            val verdict = PremiumGateMatrix.editionVerdict(freeState, edition)
            assertThat(verdict.allowed).isFalse()
            assertThat(verdict.enforced).isTrue()
            assertThat(verdict.deniesAccess).isTrue()
        }
    }

    @Test
    fun `premium account reaches every edition`() {
        AppEdition.entries.forEach { edition ->
            assertThat(PremiumGateMatrix.editionVerdict(premiumState, edition).allowed).isTrue()
        }
    }

    @Test
    fun `an active temporary pass unlocks exactly the edition it granted`() {
        val passState = freeState.copy(temporaryUnlockedEditions = setOf(AppEdition.NEON))
        assertThat(PremiumGateMatrix.editionVerdict(passState, AppEdition.NEON).allowed).isTrue()
        assertThat(PremiumGateMatrix.editionVerdict(passState, AppEdition.NEON).reason)
            .contains("temporary edition pass")
        // and nothing else
        listOf(AppEdition.VERTEX, AppEdition.LUMINA, AppEdition.MOCHI, AppEdition.AURA).forEach {
            assertThat(PremiumGateMatrix.editionVerdict(passState, it).allowed).isFalse()
        }
    }

    @Test
    fun `widget customization is premium, and the lock is on in production`() {
        val free = PremiumGateMatrix.widgetCustomizationVerdict(freeState)
        assertThat(free.allowed).isFalse()
        assertThat(free.enforced).isTrue()
        assertThat(free.deniesAccess).isTrue()

        val premium = PremiumGateMatrix.widgetCustomizationVerdict(premiumState)
        assertThat(premium.allowed).isTrue()
        assertThat(premium.deniesAccess).isFalse()
    }

    @Test
    fun `the free task cap is recorded as not enforced, never as a wall`() {
        val verdict = PremiumGateMatrix.taskLimitVerdict(freeState)
        assertThat(production.enforceTaskLimits).isFalse()
        assertThat(verdict.enforced).isFalse()
        assertThat(verdict.deniesAccess).isFalse()
        assertThat(verdict.reason).contains("not enforced")
    }

    @Test
    fun `ad-free cannot withhold anything while no ad surface ships`() {
        val verdict = PremiumGateMatrix.adFreeVerdict(freeState)
        assertThat(verdict.enforced).isFalse()
        assertThat(verdict.deniesAccess).isFalse()
    }

    @Test
    fun `the snapshot covers every gate and lists only real denials`() {
        val snapshot = PremiumGateMatrix.snapshot(freeState)
        assertThat(snapshot.map { it.gate }.toSet())
            .containsExactlyElementsIn(PremiumGateMatrix.Gate.entries.toSet())

        val denials = PremiumGateMatrix.denials(freeState)
        // Five special editions + widget customization; no task-limit or ad denial.
        assertThat(denials).hasSize(6)
        assertThat(denials.none { it.gate == PremiumGateMatrix.Gate.TASK_LIMIT }).isTrue()
        assertThat(PremiumGateMatrix.denials(premiumState)).isEmpty()
    }
}
