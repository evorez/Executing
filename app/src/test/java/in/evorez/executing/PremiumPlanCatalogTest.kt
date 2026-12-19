package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.CommercialTier
import `in`.evorez.executing.domain.engine.ComparisonGroup
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.MembershipAccountState
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.engine.PricingScheduleMode
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.PurchaseFlowPreviewState
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.navigation.Routes
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PremiumPlanCatalogTest {

    @Test
    fun `active launch catalog defines exact 4 plans with accurate dynamic savings and clean consumer wording`() {
        assertThat(PremiumPlanCatalog.initialScheduleMode).isEqualTo(PricingScheduleMode.LAUNCH)
        assertThat(PremiumPlanCatalog.initialSuggestedPlanId).isEqualTo(PremiumPlanId.YEARLY)

        val launch = PremiumPlanCatalog.plans
        assertThat(launch).hasSize(4)

        val monthly = PremiumPlanCatalog.byId(PremiumPlanId.MONTHLY, PricingScheduleMode.LAUNCH)
        assertThat(monthly.priceInr).isEqualTo(99)
        assertThat(monthly.heroPrice).isEqualTo("₹99")
        assertThat(monthly.billingUnit).isEqualTo("Per month")
        assertThat(monthly.formattedMonthlyEquivalent).isEqualTo("₹99/month")
        assertThat(monthly.savingsVsMonthlyPercent).isEqualTo(0)
        assertThat(monthly.launchComparison).isNull()
        assertThat(monthly.strikethroughPrice).isNull()

        val quarterly = PremiumPlanCatalog.byId(PremiumPlanId.QUARTERLY, PricingScheduleMode.LAUNCH)
        assertThat(quarterly.priceInr).isEqualTo(249)
        assertThat(quarterly.heroPrice).isEqualTo("₹249")
        assertThat(quarterly.formattedMonthlyEquivalent).isEqualTo("₹83/month")
        assertThat(quarterly.savingsVsMonthlyPercent).isEqualTo(16)
        assertThat(quarterly.savingsLabel).isEqualTo("Save 16% vs monthly")
        assertThat(quarterly.badge).isEmpty()
        assertThat(quarterly.launchComparison).isNull()

        val yearly = PremiumPlanCatalog.byId(PremiumPlanId.YEARLY, PricingScheduleMode.LAUNCH)
        assertThat(yearly.priceInr).isEqualTo(799)
        assertThat(yearly.heroPrice).isEqualTo("₹799")
        assertThat(yearly.formattedMonthlyEquivalent).isEqualTo("₹66.58/month")
        assertThat(yearly.savingsVsMonthlyPercent).isEqualTo(33)
        assertThat(yearly.savingsLabel).isEqualTo("Save 33% vs monthly")
        assertThat(yearly.badge).isEqualTo("BEST VALUE")
        assertThat(yearly.isRecommended).isTrue()
        assertThat(yearly.launchComparison).isNull()

        val lifetime = PremiumPlanCatalog.byId(PremiumPlanId.LIFETIME, PricingScheduleMode.LAUNCH)
        assertThat(lifetime.priceInr).isEqualTo(1499)
        assertThat(lifetime.heroPrice).isEqualTo("₹1,499")
        assertThat(lifetime.isLifetime).isTrue()
        assertThat(lifetime.tagline).isEqualTo("Yours to keep.")
        assertThat(lifetime.billingUnit).isEqualTo("One-time")
        assertThat(lifetime.savingsLabel).isEqualTo("No renewals")
        assertThat(lifetime.badge).isEqualTo("LIFETIME")
        assertThat(lifetime.badge).doesNotContain("FOUNDERS")
        assertThat(lifetime.id.isRecurring).isFalse()
        assertThat(lifetime.id.monthsCovered).isNull()
        assertThat(lifetime.monthlyEquivalentInr).isNull()
        assertThat(lifetime.formattedMonthlyEquivalent).isNull()
        assertThat(lifetime.launchComparison).isNull()
    }

    @Test
    fun `internal regular pricing and configurable 199 alternative remain isolated for internal tests`() {
        val regular = PremiumPlanCatalog.proposedRegularPlans
        assertThat(regular).hasSize(4)

        val monthly = PremiumPlanCatalog.byId(PremiumPlanId.MONTHLY, PricingScheduleMode.PROPOSED_REGULAR)
        assertThat(monthly.priceInr).isEqualTo(149)

        val quarterly = PremiumPlanCatalog.byId(PremiumPlanId.QUARTERLY, PricingScheduleMode.PROPOSED_REGULAR)
        assertThat(quarterly.priceInr).isEqualTo(299)
        assertThat(quarterly.savingsVsMonthlyPercent).isEqualTo(33)

        val yearly = PremiumPlanCatalog.byId(PremiumPlanId.YEARLY, PricingScheduleMode.PROPOSED_REGULAR)
        assertThat(yearly.priceInr).isEqualTo(899)
        assertThat(yearly.savingsVsMonthlyPercent).isEqualTo(50)

        val lifetime = PremiumPlanCatalog.byId(PremiumPlanId.LIFETIME, PricingScheduleMode.PROPOSED_REGULAR)
        assertThat(lifetime.priceInr).isEqualTo(1599)

        val alt = PremiumPlanCatalog.configurableMonthlyAlternative
        assertThat(alt.monthlyPriceInr).isEqualTo(199)
        assertThat(alt.formattedPrice).isEqualTo("₹199")

        // Consumer banner must not expose internal regular pricing or awkward phrases
        assertThat(PremiumPlanCatalog.launchOfferBanner.monthlyAlternativeNote).isEmpty()
        assertThat(PremiumPlanCatalog.launchOfferBanner.body).doesNotContain("199")
        assertThat(PremiumPlanCatalog.launchOfferBanner.body).doesNotContain("149")
        assertThat(PremiumPlanCatalog.launchOfferBanner.body).doesNotContain("countdown")
    }

    @Test
    fun `hero copy showcases grouped comparison and faq maintain clean consumer framing`() {
        assertThat(PremiumPlanCatalog.BRAND_TITLE).isEqualTo("EXECUTING PREMIUM")
        assertThat(PremiumPlanCatalog.HERO_HEADLINE).isEqualTo("Discipline deserves more.")
        assertThat(PremiumPlanCatalog.HERO_SUBTITLE).isEqualTo("Make Executing truly yours.")
        assertThat(PremiumPlanCatalog.BRAND_ATTRIBUTION).isEqualTo("by Evorez Labs")

        assertThat(PremiumPlanCatalog.capabilityShowcases.map { it.title }).containsExactly(
            "Six unique editions",
            "Make every detail yours",
            "Discover deeper insights",
            "Personalize your widgets",
            "Build without limits"
        ).inOrder()

        assertThat(PremiumPlanCatalog.comparisonRows.map { it.group }.toSet()).containsExactlyElementsIn(
            ComparisonGroup.entries
        )

        val securityRow = PremiumPlanCatalog.comparisonRows.first { it.id == "cmp_security" }
        assertThat(securityRow.alwaysFreeGuarantee).isTrue()
        assertThat(securityRow.freeValue).contains("Always Free")

        val ranksRow = PremiumPlanCatalog.comparisonRows.first { it.id == "cmp_ranks" }
        assertThat(ranksRow.alwaysFreeGuarantee).isTrue()
        assertThat(ranksRow.freeValue).contains("Earned")

        val coreRow = PremiumPlanCatalog.comparisonRows.first { it.id == "cmp_core" }
        assertThat(coreRow.alwaysFreeGuarantee).isTrue()
        assertThat(coreRow.freeValue).isEqualTo("Included")

        assertThat(PremiumPlanCatalog.faqItems).hasSize(4)
    }

    @Test
    fun `entitlements stay locked off and membership status reports current plan free`() {
        assertThat(CommercialTier.entries).containsExactly(
            CommercialTier.EXECUTING_FREE,
            CommercialTier.EXECUTING_PREMIUM
        )
        assertThat(PremiumPlanCatalog.editionShowcases.map { it.edition }).containsExactlyElementsIn(
            AppEdition.entries
        )
        assertThat(MembershipAccountState.entries).hasSize(10)
        assertThat(PurchaseFlowPreviewState.entries).hasSize(11)

        assertThat(ProductionEntitlementAuthority.isTrustedAuthorityAvailable).isFalse()
        val defaultConfig = EntitlementFeatureConfig()
        assertThat(defaultConfig.enforceTaskLimits).isFalse()
        assertThat(defaultConfig.enforceThemeLocks).isFalse()
        assertThat(defaultConfig.enforceWidgetCustomizationLock).isFalse()

        val liveSummary = PremiumPlanCatalog.resolveMembershipSummary(
            entitlementState = EntitlementState(),
            billingAvailable = false
        )
        assertThat(liveSummary.commercialTier).isEqualTo(CommercialTier.EXECUTING_FREE)
        assertThat(liveSummary.accountState).isEqualTo(MembershipAccountState.BILLING_UNAVAILABLE)
        assertThat(liveSummary.statusHeadline).isEqualTo("Current plan: Free")
        assertThat(liveSummary.honestBillingNote).isEqualTo("Premium: Coming soon")
        assertThat(liveSummary.billingAvailable).isFalse()

        assertThat(PremiumPlanId.fromKey("ANNUAL")).isEqualTo(PremiumPlanId.YEARLY)
        assertThat(Routes.PREMIUM_PLANS).isEqualTo("premium_plans")
    }
}
