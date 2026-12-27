package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.CommercialTier
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.engine.PricingScheduleMode
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.ui.components.RankHeaderDisplayModel
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class P1b1002UiRefinementAndBrandTest {

    @Test
    fun `launch pricing copy avoids duplicate labels and clarifies savings vs monthly`() {
        val quarterly = PremiumPlanCatalog.byId(PremiumPlanId.QUARTERLY, PricingScheduleMode.LAUNCH)
        val yearly = PremiumPlanCatalog.byId(PremiumPlanId.YEARLY, PricingScheduleMode.LAUNCH)
        val lifetime = PremiumPlanCatalog.byId(PremiumPlanId.LIFETIME, PricingScheduleMode.LAUNCH)

        assertThat(quarterly.badge).isEmpty()
        assertThat(quarterly.savingsLabel).isEqualTo("Save 16% vs monthly")
        assertThat(yearly.badge).isEqualTo("BEST VALUE")
        assertThat(yearly.savingsLabel).isEqualTo("Save 33% vs monthly")
        assertThat(lifetime.badge).isEqualTo("LIFETIME")
        assertThat(lifetime.billingUnit).isEqualTo("One-time")
        assertThat(lifetime.billingDetail).isEqualTo("No renewals · Yours to keep.")
        assertThat(lifetime.billingDetail).doesNotContain("One-time payment")
    }

    @Test
    fun `settings membership status reports genuine Free commercial tier when billing unavailable`() {
        val summary = PremiumPlanCatalog.resolveMembershipSummary(
            entitlementState = EntitlementState(),
            billingAvailable = false
        )
        assertThat(summary.commercialTier).isEqualTo(CommercialTier.EXECUTING_FREE)
        assertThat(summary.commercialTier.displayName).isEqualTo("Free")
        assertThat(summary.statusHeadline).isEqualTo("Current plan: Free")
    }

    @Test
    fun `rank header model preserves unranked and earned states cleanly without plate dependency`() {
        val unranked = RankHeaderDisplayModel.from(
            rankingState = DisciplineRankingState(),
            rewardsSnapshot = RewardsEngineSnapshot()
        )
        assertThat(unranked.isUnranked).isTrue()
        assertThat(unranked.displayRank).isEqualTo(DisciplineRank.UNRANKED)

        val executorState = DisciplineRankingState(
            highestEarnedRank = DisciplineRank.THE_EXECUTOR
        )
        val executor = RankHeaderDisplayModel.from(
            rankingState = executorState,
            rewardsSnapshot = RewardsEngineSnapshot(hasMaxAuraHolderCosmetic = true),
            maxAuraEnabled = true
        )
        assertThat(executor.isUnranked).isFalse()
        assertThat(executor.displayRank).isEqualTo(DisciplineRank.THE_EXECUTOR)
        assertThat(executor.hasMaxAuraHolder).isTrue()
    }

    @Test
    fun `source invariants enforce preview aura removal, greeting cleanup, and original executing logo`() {
        val root = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "app/src/main/java").exists() }
            ?: return

        val ranksScreen = File(root, "app/src/main/java/in/evorez/executing/ui/screens/rewards/RanksAndRewardsScreen.kt").readText()
        assertThat(ranksScreen).doesNotContain("Preview Aura")
        assertThat(ranksScreen).doesNotContain("previewLockedAura")
        assertThat(ranksScreen).doesNotContain("rankLoreDescription")

        val auraScreens = File(root, "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraScreens.kt").readText()
        assertThat(auraScreens).doesNotContain("aura_quick_actions")
        assertThat(auraScreens).doesNotContain("Less intention. More execution.")

        val premiumDesign = File(root, "app/src/main/java/in/evorez/executing/ui/components/premium/PremiumDesignSystem.kt").readText()
        assertThat(premiumDesign).contains("R.drawable.executing_logo")

        val premiumComponents = File(root, "app/src/main/java/in/evorez/executing/ui/components/premium/PremiumComponents.kt").readText()
        assertThat(premiumComponents).contains("R.drawable.executing_logo")
    }
}
