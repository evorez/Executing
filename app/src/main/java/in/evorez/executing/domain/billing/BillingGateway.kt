package `in`.evorez.executing.domain.billing

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/**
 * P13 — the only surface the rest of the app is allowed to use for billing.
 *
 * Two implementations exist:
 *  - [in`.evorez.executing.data.billing.RealPlayBillingGateway] — Play Billing 7.x on a device,
 *  - [in`.evorez.executing.data.billing.FakeBillingGateway] — no Android/JNI at all, used by JVM
 *    tests and previews so `BillingClient` is never constructed there.
 *
 * Everything crossing this boundary is a plain Kotlin model (see [BillingProduct] /
 * [BillingPurchase]); no `ProductDetails`, `Purchase` or `BillingResult` leaks out.
 */
interface BillingGateway {

    val connectionState: StateFlow<BillingConnectionState>

    /** Products Play returned, keyed by product id. Empty until the first successful query. */
    val products: StateFlow<Map<String, BillingProduct>>

    /** Purchases currently reported for the signed-in Play account. */
    val purchases: StateFlow<List<BillingPurchase>>

    /** Last human-readable problem, if any (shown in the paywall as a quiet note). */
    val lastError: StateFlow<String?>

    /** Starts (or retries) the Play Billing connection. Safe to call repeatedly. */
    fun startConnection()

    /** Opens the Play purchase sheet for [productId]; [offerToken] is required for subscriptions. */
    fun launchBillingFlow(activity: Activity, productId: String, offerToken: String?): BillingLaunchResult

    /** Re-queries owned purchases for both product types. */
    fun queryPurchasesAsync()

    /**
     * "Restore Purchases": refreshes purchases and reports whether an active entitlement was found.
     * The callback is always invoked (success, nothing found, or billing unavailable) — never hangs.
     */
    fun restorePurchases(onResult: (Boolean, String) -> Unit)

    /** Releases the Play client. */
    fun endConnection()
}
