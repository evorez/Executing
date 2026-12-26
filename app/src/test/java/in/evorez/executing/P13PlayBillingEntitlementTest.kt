package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.billing.FakeBillingGateway
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.BillingProducts
import `in`.evorez.executing.domain.billing.BillingPurchase
import `in`.evorez.executing.domain.billing.BillingPurchaseLedger
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.InternalAccessPolicy
import `in`.evorez.executing.domain.model.AccessTier
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * P13 — Google Play Billing → entitlement wiring, exercised as pure logic.
 *
 * `BillingClient` is never constructed here: the gateway is an interface, the ledger is Context-free
 * until `attach` is called, and every purchase is a plain [BillingPurchase]. That is exactly the
 * contract that keeps the JVM suite free of native Play Billing/JNI failures.
 *
 * The four guarantees the owner asked for (Change 4):
 *  1. an active purchase elevates Free → Pro,
 *  2. a missing or expired purchase keeps the Free baseline,
 *  3. an unacknowledged purchase is acknowledged (never left for Google's 3-day auto-refund),
 *  4. an offline / unavailable billing service falls back honestly without crashing.
 */
class P13PlayBillingEntitlementTest {

    private val now: Long = System.currentTimeMillis()

    /**
     * P14: this build is an internal full-access build (`InternalAccessPolicy.FULL_PRO_UNLOCK`), so
     * [EntitlementManager] publishes a Pro baseline. The billing rules themselves are unchanged and
     * are additionally asserted on the *evidence* (ledger + billing snapshot), which stays empty when
     * nothing was bought.
     */
    private val expectedTierWithoutPurchase: AccessTier
        get() = if (InternalAccessPolicy.FULL_PRO_UNLOCK) AccessTier.FULL_PREMIUM else AccessTier.FREE

    private fun assertNoBillingEvidence() {
        assertThat(BillingPurchaseLedger.hasVerifiedEvidence(now)).isFalse()
        assertThat(BillingEntitlementBridge.snapshot.value.activeBillingGrants).isEmpty()
        assertThat(BillingEntitlementBridge.snapshot.value.isBillingAuthoritative).isFalse()
    }

    private fun subscription(
        productId: String = BillingProducts.SUB_MONTHLY,
        token: String = "play-token-monthly",
        acknowledged: Boolean = true,
        expiresInMillis: Long = 30L * DAY
    ) = BillingPurchase(
        productId = productId,
        purchaseToken = token,
        isAcknowledged = acknowledged,
        isAutoRenewing = true,
        purchaseTimeMillis = now - DAY,
        expiryTimeMillis = now + expiresInMillis,
        orderId = "GPA.0000-0000-0000-00001"
    )

    @Before
    fun resetBefore() {
        BillingEntitlementBridge.onSessionReset()
    }

    @After
    fun resetAfter() {
        BillingEntitlementBridge.onSessionReset()
    }

    // 1. Active purchase elevates Free → Pro ------------------------------------------------

    @Test
    fun activeSubscriptionElevatesFreeToPremium() {
        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()

        val state = BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(subscription()), now)

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(EntitlementManager.isPremium).isTrue()
        assertThat(EntitlementManager.canCustomizeWidgets).isTrue()
        assertThat(state.adsEnabled).isFalse()
        assertThat(state.isLifetime).isFalse()
        assertThat(state.hasTrustedEntitlementAuthority).isTrue()
        assertThat(BillingEntitlementBridge.lastRun.value?.tierAfterRecompute)
            .isEqualTo(AccessTier.FULL_PREMIUM)
    }

    @Test
    fun lifetimePurchaseMarksEntitlementAsLifetime() {
        val lifetime = BillingPurchase(
            productId = BillingProducts.INAPP_LIFETIME,
            purchaseToken = "play-token-lifetime",
            isAcknowledged = true,
            purchaseTimeMillis = now - DAY,
            expiryTimeMillis = null,
            orderId = "GPA.0000-0000-0000-00002"
        )

        val state = BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(lifetime), now)

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(state.isLifetime).isTrue()
        assertThat(lifetime.isActiveAt(now)).isTrue()
    }

    @Test
    fun signOutDropsPurchaseEvidenceAndReturnsToTheBuildBaseline() {
        BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(subscription()), now)
        assertThat(EntitlementManager.isPremium).isTrue()

        BillingEntitlementBridge.onSessionReset()

        // Back to the build's baseline (Free in a normal build, Pro in this internal build), with
        // every trace of the purchase gone.
        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()
    }

    // 2. Missing / expired purchase keeps the Free baseline ---------------------------------

    @Test
    fun expiredPurchaseKeepsFreeBaseline() {
        val expired = subscription(expiresInMillis = -DAY)

        val state = BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(expired), now)

        assertThat(expired.isActiveAt(now)).isFalse()
        // No valid purchase evidence: the tier falls back to this build's baseline.
        assertThat(state.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()
    }

    @Test
    fun missingOrPendingPurchaseKeepsFreeBaseline() {
        val pending = subscription(token = "play-token-pending").copy(isPending = true)
        assertThat(pending.isActiveAt(now)).isFalse()

        val afterPending = BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(pending), now)
        assertThat(afterPending.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()

        val afterEmpty = BillingEntitlementBridge.onPurchases("account-a@example.com", emptyList(), now)
        assertThat(afterEmpty.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()
    }

    // 3. Unacknowledged purchase is acknowledged -------------------------------------------

    @Test
    fun unacknowledgedPurchaseIsFlaggedForAcknowledgmentAndStillGrantsPro() {
        val unacknowledged = subscription(acknowledged = false)

        assertThat(unacknowledged.needsAcknowledgment()).isTrue()
        // Pending purchases cannot be acknowledged yet — Play will settle them later.
        assertThat(unacknowledged.copy(isPending = true).needsAcknowledgment()).isFalse()
        assertThat(unacknowledged.copy(isAcknowledged = true).needsAcknowledgment()).isFalse()

        val state = BillingEntitlementBridge.onPurchases(
            "account-a@example.com",
            listOf(unacknowledged),
            now
        )

        // The buyer must not lose access while the acknowledge call is in flight.
        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        // ...and the ledger remembers it is still unacknowledged, so the gateway retries safely.
        val evidence = BillingPurchaseLedger.evidenceFor(unacknowledged.purchaseToken, now)
        assertThat(evidence).isNotNull()
        assertThat(evidence!!.acknowledged).isFalse()
        assertThat(evidence.productId).isEqualTo(BillingProducts.SUB_MONTHLY)
    }

    // 4. Offline / unavailable fallback never crashes ---------------------------------------

    @Test
    fun offlineBillingFallsBackHonestlyWithoutCrashing() {
        val offlineGateway = FakeBillingGateway(initiallyConnected = false)
        offlineGateway.simulateUnavailable()

        assertThat(offlineGateway.connectionState.value).isEqualTo(BillingConnectionState.UNAVAILABLE)
        assertThat(offlineGateway.purchases.value).isEmpty()

        var restoreResult: Pair<Boolean, String>? = null
        offlineGateway.restorePurchases { restored, message -> restoreResult = restored to message }
        assertThat(restoreResult).isNotNull()
        assertThat(restoreResult!!.first).isFalse()
        assertThat(restoreResult.second).isEqualTo("No active subscription found.")

        // No verified evidence: the honest Free baseline, no exception.
        val offlineState = BillingEntitlementBridge.onPurchases("account-a@example.com", emptyList(), now)
        assertThat(offlineState.effectiveTier).isEqualTo(expectedTierWithoutPurchase)
        assertNoBillingEvidence()

        val unavailableMessage = BillingEntitlementBridge.describeRestore(0, billingAvailable = false).second
        assertThat(BillingEntitlementBridge.describeRestore(0, false).first).isFalse()
        assertThat(unavailableMessage).contains("unavailable")
    }

    @Test
    fun verifiedPurchaseSurvivesSevenDayOfflineGraceThenExpires() {
        BillingEntitlementBridge.onPurchases("account-a@example.com", listOf(subscription()), now)
        assertThat(EntitlementManager.isPremium).isTrue()

        // Six days offline: no new Play answer, the verified purchase still counts.
        val withinGrace = BillingEntitlementBridge.recomputeNow(now + 6L * DAY)
        assertThat(withinGrace.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)

        // Past the 7-day grace window the purchase evidence stops counting.
        val afterGrace = BillingEntitlementBridge.recomputeNow(now + 8L * DAY)
        assertThat(BillingEntitlementBridge.snapshot.value.activeBillingGrants).isEmpty()
        assertThat(afterGrace.effectiveTier)
            .isEqualTo(if (InternalAccessPolicy.FULL_PRO_UNLOCK) AccessTier.FULL_PREMIUM else AccessTier.FREE)
        assertThat(BillingPurchaseLedger.OFFLINE_GRACE_MILLIS).isEqualTo(7L * 24L * 60L * 60L * 1000L)
    }

    // Paywall price fallbacks ---------------------------------------------------------------

    @Test
    fun paywallHasLocalizedFallbackPriceForEveryProduct() {
        BillingProducts.allIds.forEach { productId ->
            assertThat(BillingProducts.fallbackPriceForProduct(productId)).isNotEmpty()
        }
        assertThat(BillingProducts.fallbackPriceForProduct(BillingProducts.SUB_MONTHLY))
            .isEqualTo("₹99/mo")
        assertThat(BillingProducts.fallbackPriceForProduct(BillingProducts.SUB_QUARTERLY))
            .isEqualTo("₹249/quarter")
        assertThat(BillingProducts.fallbackPriceForProduct(BillingProducts.SUB_YEARLY))
            .isEqualTo("₹799/yr")
        assertThat(BillingProducts.fallbackPriceForProduct(BillingProducts.INAPP_LIFETIME))
            .isEqualTo("₹1,499 Lifetime")

        // Fake gateway (JVM/preview) offers the same four products, so the paywall never blanks.
        val fakeProducts = FakeBillingGateway().products.value
        assertThat(fakeProducts).hasSize(4)
        fakeProducts.values.forEach { product ->
            assertThat(product.formattedPrice).isNotEmpty()
        }
    }

    @Test
    fun productIdsMapToPremiumPlansAndBack() {
        PremiumPlanId.entries.forEach { planId ->
            val productId = BillingProducts.productIdFor(planId)
            assertThat(BillingProducts.allIds).contains(productId)
            assertThat(BillingProducts.planIdFor(productId)).isEqualTo(planId)
        }
        assertThat(BillingProducts.isLifetime(BillingProducts.INAPP_LIFETIME)).isTrue()
        assertThat(BillingProducts.isLifetime(BillingProducts.SUB_YEARLY)).isFalse()
    }

    private companion object {
        const val DAY: Long = 24L * 60L * 60L * 1000L
    }
}
