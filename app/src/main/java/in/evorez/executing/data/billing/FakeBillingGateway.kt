package `in`.evorez.executing.data.billing

import android.app.Activity
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingGateway
import `in`.evorez.executing.domain.billing.BillingLaunchResult
import `in`.evorez.executing.domain.billing.BillingProduct
import `in`.evorez.executing.domain.billing.BillingProducts
import `in`.evorez.executing.domain.billing.BillingPurchase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * P13 — deterministic, Android-free [BillingGateway] for JVM unit tests, previews and the
 * "Play Console not configured yet" development build.
 *
 * It never touches `BillingClient`, so a Robolectric/JVM run cannot crash on `android.util.Log` or a
 * missing native library. Tests drive it directly:
 * `gateway.emitPurchases(listOf(BillingPurchase(...)))`.
 */
class FakeBillingGateway(
    private val initiallyConnected: Boolean = true,
    products: List<BillingProduct> = defaultProducts()
) : BillingGateway {

    private val _connectionState = MutableStateFlow(
        if (initiallyConnected) BillingConnectionState.CONNECTED else BillingConnectionState.UNAVAILABLE
    )
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _products = MutableStateFlow(products.associateBy { it.productId })
    override val products: StateFlow<Map<String, BillingProduct>> = _products.asStateFlow()

    private val _purchases = MutableStateFlow<List<BillingPurchase>>(emptyList())
    override val purchases: StateFlow<List<BillingPurchase>> = _purchases.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    /** Product ids this fake was asked to purchase, in order (assertable from tests). */
    val launchedProductIds: MutableList<String> = mutableListOf()

    override fun startConnection() {
        if (_connectionState.value != BillingConnectionState.CONNECTED && initiallyConnected) {
            _connectionState.value = BillingConnectionState.CONNECTED
        }
    }

    override fun launchBillingFlow(
        activity: Activity,
        productId: String,
        offerToken: String?
    ): BillingLaunchResult {
        launchedProductIds += productId
        return if (_connectionState.value == BillingConnectionState.CONNECTED) {
            BillingLaunchResult.ok()
        } else {
            BillingLaunchResult.failure(-1, "Fake billing is disconnected.")
        }
    }

    override fun queryPurchasesAsync() = Unit

    override fun restorePurchases(onResult: (Boolean, String) -> Unit) {
        val active = _purchases.value.filter { it.isActiveAt(System.currentTimeMillis()) }
        onResult(
            active.isNotEmpty(),
            if (active.isEmpty()) "No active subscription found." else "Purchases restored."
        )
    }

    override fun endConnection() {
        _connectionState.value = BillingConnectionState.DISCONNECTED
    }

    /** Test helper: pushes a purchase list as if Play had reported it. */
    fun emitPurchases(purchases: List<BillingPurchase>) {
        _purchases.value = purchases
    }

    fun emitProducts(products: List<BillingProduct>) {
        _products.value = products.associateBy { it.productId }
    }

    fun simulateUnavailable(message: String = "Play Billing unavailable") {
        _connectionState.value = BillingConnectionState.UNAVAILABLE
        _lastError.value = message
    }

    companion object {
        /** Same ids the real gateway queries, with the catalogue fallback prices. */
        fun defaultProducts(): List<BillingProduct> = BillingProducts.allIds.map { id ->
            BillingProduct(
                productId = id,
                type = BillingProducts.typeOf(id),
                title = id,
                formattedPrice = BillingProducts.fallbackPriceForProduct(id)
            )
        }
    }
}
