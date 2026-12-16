package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.ui.navigation.Routes
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PremiumPlanCatalogTest {

    @Test
    fun `catalog defines exact monthly annual and lifetime pricing in INR`() {
        assertThat(PremiumPlanCatalog.plans).hasSize(3)

        val monthly = PremiumPlanCatalog.byId(PremiumPlanId.MONTHLY)
        assertThat(monthly.heroPrice).isEqualTo("₹49")
        assertThat(monthly.badge).isEqualTo("50% OFF")
        assertThat(monthly.headlineSummary).isEqualTo("₹49 for the first month (50% OFF), then ₹99/month.")

        val annual = PremiumPlanCatalog.byId(PremiumPlanId.ANNUAL)
        assertThat(annual.heroPrice).isEqualTo("₹499")
        assertThat(annual.badge).isEqualTo("58% SAVINGS")
        assertThat(annual.headlineSummary).isEqualTo("₹499/year (₹41.58/month equivalent, 58% savings).")
        assertThat(annual.isRecommended).isTrue()

        val lifetime = PremiumPlanCatalog.byId(PremiumPlanId.LIFETIME)
        assertThat(lifetime.heroPrice).isEqualTo("₹799")
        assertThat(lifetime.headlineSummary).isEqualTo("₹799 one-time payment.")

        assertThat(PremiumPlanCatalog.includedFeatures.any { it.first == "25+ Widgets" }).isTrue()
    }

    @Test
    fun `premium plans route opens dedicated screen tab`() {
        assertThat(Routes.PREMIUM_PLANS).isEqualTo("premium_plans")
    }
}
