package com.evorez.executing

import com.evorez.executing.domain.engine.PremiumPlanCatalog
import com.evorez.executing.domain.engine.PremiumPlanId
import com.evorez.executing.ui.navigation.Routes
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PremiumPlanCatalogTest {

    @Test
    fun `catalog defines exact monthly annual and lifetime pricing in INR`() {
        assertThat(PremiumPlanCatalog.plans).hasSize(3)

        val monthly = PremiumPlanCatalog.byId(PremiumPlanId.MONTHLY)
        assertThat(monthly.heroPrice).isEqualTo("₹49")
        assertThat(monthly.badge).isEqualTo("50.5% OFF")
        assertThat(monthly.headlineSummary).isEqualTo("₹49 for the first month (50.5% OFF), then ₹99/month.")

        val annual = PremiumPlanCatalog.byId(PremiumPlanId.ANNUAL)
        assertThat(annual.heroPrice).isEqualTo("₹299")
        assertThat(annual.badge).isEqualTo("74.8% SAVINGS")
        assertThat(annual.headlineSummary).isEqualTo("₹299/year (equivalent to ₹24.92/month, 74.8% savings).")
        assertThat(annual.isRecommended).isTrue()

        val lifetime = PremiumPlanCatalog.byId(PremiumPlanId.LIFETIME)
        assertThat(lifetime.heroPrice).isEqualTo("₹499")
        assertThat(lifetime.headlineSummary).isEqualTo("₹499 one-time payment.")
    }

    @Test
    fun `premium plans route opens dedicated screen tab`() {
        assertThat(Routes.PREMIUM_PLANS).isEqualTo("premium_plans")
    }
}
