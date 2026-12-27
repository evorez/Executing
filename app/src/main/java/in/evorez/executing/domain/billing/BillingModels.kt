package `in`.evorez.executing.domain.billing

import `in`.evorez.executing.domain.engine.PremiumPlanId

/**
 * P13 — Google Play Billing, expressed in plain Kotlin types.
 *
 * The Play Billing classes (`BillingClient`, `ProductDetails`, `Purchase`) are **never** exposed
 * outside [RealPlayBillingGateway]: unit tests and JVM previews only ever see these models, so no
 * `android.util.Log`, `Bundle` or native billing library is touched in a test run.
 */
enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

enum class BillingProductType {
    SUBS,
    INAPP
}

/** One purchasable product, with the localized price Play reported (or a fallback). */
data class BillingProduct(
    val productId: String,
    val type: BillingProductType,
    val title: String = "",
    val formattedPrice: String = "",
    val priceAmountMicros: Long = 0L,
    val currencyCode: String = "",
    val basePlanId: String? = null,
    val offerToken: String? = null,
    val planId: PremiumPlanId? = BillingProducts.planIdFor(productId)
)

/** One purchase Play reported, flattened so it survives across a JVM boundary. */
data class BillingPurchase(
    val productId: String,
    val purchaseToken: String,
    val isAcknowledged: Boolean,
    val isAutoRenewing: Boolean = false,
    val purchaseTimeMillis: Long = 0L,
    /** Subscription expiry, or null for a non-consumable (lifetime) purchase. */
    val expiryTimeMillis: Long? = null,
    val isPending: Boolean = false,
    val orderId: String = ""
) {
    /**
     * Play only reports purchases that are still on the account, but a stale cached subscription can
     * outlive its expiry — callers must check this instead of assuming presence means active.
     */
    fun isActiveAt(nowMillis: Long): Boolean {
        if (isPending) return false
        val expiry = expiryTimeMillis ?: return true
        return expiry > nowMillis
    }

    fun isLifetime(): Boolean = BillingProducts.isLifetime(productId)

    /**
     * Play refunds any purchase that is not acknowledged within 3 days, so every settled purchase
     * must be acknowledged exactly once. Pending purchases cannot be acknowledged yet.
     */
    fun needsAcknowledgment(): Boolean = !isAcknowledged && !isPending
}

data class BillingLaunchResult(
    val launched: Boolean,
    val responseCode: Int,
    val message: String = ""
) {
    companion object {
        fun ok() = BillingLaunchResult(launched = true, responseCode = 0)
        fun failure(code: Int, message: String) =
            BillingLaunchResult(launched = false, responseCode = code, message = message)
    }
}

/**
 * The product catalogue. These four ids are exactly what must be created in Google Play Console
 * (Monetize → Products → Subscriptions / In-app products).
 */
object BillingProducts {

    const val SUB_MONTHLY = "executing_pro_monthly"
    const val SUB_QUARTERLY = "executing_pro_quarterly"
    const val SUB_YEARLY = "executing_pro_yearly"
    const val INAPP_LIFETIME = "executing_pro_lifetime"

    val subscriptionIds: List<String> = listOf(SUB_MONTHLY, SUB_QUARTERLY, SUB_YEARLY)
    val inAppIds: List<String> = listOf(INAPP_LIFETIME)
    val allIds: List<String> = subscriptionIds + inAppIds

    fun isLifetime(productId: String): Boolean = productId == INAPP_LIFETIME

    fun typeOf(productId: String): BillingProductType =
        if (isLifetime(productId)) BillingProductType.INAPP else BillingProductType.SUBS

    fun planIdFor(productId: String): PremiumPlanId? = when (productId.trim()) {
        SUB_MONTHLY -> PremiumPlanId.MONTHLY
        SUB_QUARTERLY -> PremiumPlanId.QUARTERLY
        SUB_YEARLY -> PremiumPlanId.YEARLY
        INAPP_LIFETIME -> PremiumPlanId.LIFETIME
        else -> null
    }

    fun productIdFor(planId: PremiumPlanId): String = when (planId) {
        PremiumPlanId.MONTHLY -> SUB_MONTHLY
        PremiumPlanId.QUARTERLY -> SUB_QUARTERLY
        PremiumPlanId.YEARLY -> SUB_YEARLY
        PremiumPlanId.LIFETIME -> INAPP_LIFETIME
    }

    /**
     * Price strings used until Play answers (product not published yet, offline, or a review device).
     * They intentionally mirror the real catalog in [in.evorez.executing.domain.engine.PremiumPlanCatalog].
     */
    fun fallbackPriceFor(planId: PremiumPlanId): String = when (planId) {
        PremiumPlanId.MONTHLY -> "₹99/mo"
        PremiumPlanId.QUARTERLY -> "₹249/quarter"
        PremiumPlanId.YEARLY -> "₹799/yr"
        PremiumPlanId.LIFETIME -> "₹1,499 Lifetime"
    }

    fun fallbackPriceForProduct(productId: String): String =
        planIdFor(productId)?.let(::fallbackPriceFor) ?: ""
}
