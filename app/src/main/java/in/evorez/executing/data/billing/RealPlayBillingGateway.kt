package `in`.evorez.executing.data.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingLaunchResult
import `in`.evorez.executing.domain.billing.BillingProduct
import `in`.evorez.executing.domain.billing.BillingProductType
import `in`.evorez.executing.domain.billing.BillingProducts
import `in`.evorez.executing.domain.billing.BillingPurchase
import `in`.evorez.executing.domain.billing.BillingGateway
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/**
 * P13 — the real Google Play Billing 6.2.1 client, hidden behind [BillingGateway].
 *
 * Modern API only: `queryProductDetailsAsync` (never `querySkuDetailsAsync`), subscriptions and the
 * lifetime in-app product, automatic acknowledgement so Google's 3-day auto-refund never fires, and
 * exponential-backoff reconnects after `onBillingServiceDisconnected`.
 *
 * This class must never be constructed in a JVM test: it touches `BillingClient`, which loads a native
 * library. `ExecutingApplication.billingGateway` picks [FakeBillingGateway] when
 * `TestRuntime.isJvmTestRun` is true.
 */
class RealPlayBillingGateway(context: Context) : BillingGateway {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connecting = AtomicBoolean(false)

    private val _connectionState = MutableStateFlow(BillingConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _products = MutableStateFlow<Map<String, BillingProduct>>(emptyMap())
    override val products: StateFlow<Map<String, BillingProduct>> = _products.asStateFlow()

    private val _purchases = MutableStateFlow<List<BillingPurchase>>(emptyList())
    override val purchases: StateFlow<List<BillingPurchase>> = _purchases.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var reconnectAttempt = 0
    private var client: BillingClient? = null
    private val playProductDetails = java.util.concurrent.ConcurrentHashMap<String, ProductDetails>()
    private var restoreCallback: ((Boolean, String) -> Unit)? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            handlePurchases(purchases)
        } else {
            if (billingResult.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
                _lastError.value = billingResult.debugMessage.ifBlank { "Purchase did not complete." }
            }
            if (billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                queryPurchasesAsync()
            }
        }
    }

    override fun startConnection() {
        if (_connectionState.value == BillingConnectionState.CONNECTED) return
        if (!connecting.compareAndSet(false, true)) return
        _connectionState.value = BillingConnectionState.CONNECTING
        val billingClient = client ?: runCatching {
            BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases()
                .build()
                .also { client = it }
        }.getOrElse { error ->
            Log.w(TAG, "Unable to create BillingClient", error)
            connecting.set(false)
            _connectionState.value = BillingConnectionState.UNAVAILABLE
            _lastError.value = "Google Play Billing is unavailable on this device."
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                connecting.set(false)
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    reconnectAttempt = 0
                    _connectionState.value = BillingConnectionState.CONNECTED
                    _lastError.value = null
                    queryProductDetails()
                    queryPurchasesAsync()
                } else {
                    _connectionState.value = BillingConnectionState.UNAVAILABLE
                    _lastError.value = billingResult.debugMessage.ifBlank {
                        "Google Play Billing is not available for this account."
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                connecting.set(false)
                _connectionState.value = BillingConnectionState.DISCONNECTED
                scheduleReconnect()
            }
        })
    }

    /** Exponential backoff: 1s, 2s, 4s … capped at 60s. Never spins. */
    private fun scheduleReconnect() {
        val attempt = reconnectAttempt++
        val delayMs = (1_000L shl attempt.coerceAtMost(6)).coerceAtMost(60_000L)
        mainHandler.postDelayed({
            if (_connectionState.value != BillingConnectionState.CONNECTED) startConnection()
        }, delayMs)
    }

    private fun queryProductDetails() {
        val billingClient = client ?: return
        val productsToQuery = BillingProducts.allIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(
                    if (BillingProducts.isLifetime(id)) BillingClient.ProductType.INAPP
                    else BillingClient.ProductType.SUBS
                )
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productsToQuery)
            .build()
        billingClient.queryProductDetailsAsync(params) { billingResult, details ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK || details == null) {
                // Products not published yet / offline: the paywall keeps its catalogue fallback prices.
                _lastError.value = billingResult.debugMessage.ifBlank { null }
                return@queryProductDetailsAsync
            }
            playProductDetails.clear()
            details.forEach { detail -> playProductDetails[detail.productId] = detail }
            _products.value = details.associate { detail -> detail.productId to detail.toBillingProduct() }
        }
    }

    private fun ProductDetails.toBillingProduct(): BillingProduct {
        val offer = subscriptionOfferDetails?.firstOrNull()
        val phase = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()
        val isLifetime = BillingProducts.isLifetime(productId)
        return BillingProduct(
            productId = productId,
            type = if (isLifetime) BillingProductType.INAPP else BillingProductType.SUBS,
            title = name,
            formattedPrice = phase?.formattedPrice ?: oneTimePurchaseOfferDetails?.formattedPrice.orEmpty(),
            priceAmountMicros = phase?.priceAmountMicros ?: oneTimePurchaseOfferDetails?.priceAmountMicros ?: 0L,
            currencyCode = phase?.priceCurrencyCode ?: oneTimePurchaseOfferDetails?.priceCurrencyCode.orEmpty(),
            basePlanId = offer?.basePlanId,
            offerToken = offer?.offerToken
        )
    }

    override fun launchBillingFlow(
        activity: Activity,
        productId: String,
        offerToken: String?
    ): BillingLaunchResult {
        val billingClient = client
        if (billingClient == null || _connectionState.value != BillingConnectionState.CONNECTED) {
            startConnection()
            return BillingLaunchResult.failure(-1, "Google Play Billing is still connecting. Try again in a moment.")
        }
        val details = playProductDetails[productId]
        if (details == null) {
            queryProductDetails()
            return BillingLaunchResult.failure(-2, "This product is not available yet. Please try again shortly.")
        }
        val paramsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!BillingProducts.isLifetime(productId)) {
            val token = offerToken ?: details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (token.isNullOrBlank()) {
                queryProductDetails()
                return BillingLaunchResult.failure(-3, "This subscription has no active offer.")
            }
            paramsBuilder.setOfferToken(token)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(paramsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            BillingLaunchResult.ok()
        } else {
            BillingLaunchResult.failure(result.responseCode, result.debugMessage)
        }
    }

    override fun queryPurchasesAsync() {
        val billingClient = client ?: run {
            startConnection()
            return
        }
        if (_connectionState.value != BillingConnectionState.CONNECTED) {
            startConnection()
            return
        }
        val collected = mutableListOf<Purchase>()
        val expected = 2
        var completed = 0
        fun finish() {
            completed++
            if (completed >= expected) {
                handlePurchases(collected.toList())
            }
        }
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, subs ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && subs != null) {
                collected += subs
            }
            finish()
        }
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { result, inApp ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && inApp != null) {
                collected += inApp
            }
            finish()
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        val mapped = purchases.flatMap { purchase ->
            purchase.products.mapNotNull { productId ->
                if (productId !in BillingProducts.allIds) return@mapNotNull null
                val raw = runCatching { JSONObject(purchase.originalJson) }.getOrNull()
                val expiry = raw?.optString("expiryTimeMillis")?.toLongOrNull()
                BillingPurchase(
                    productId = productId,
                    purchaseToken = purchase.purchaseToken,
                    isAcknowledged = purchase.isAcknowledged,
                    isAutoRenewing = purchase.isAutoRenewing,
                    purchaseTimeMillis = purchase.purchaseTime,
                    expiryTimeMillis = if (BillingProducts.isLifetime(productId)) null else expiry,
                    isPending = purchase.purchaseState == Purchase.PurchaseState.PENDING,
                    orderId = purchase.orderId.orEmpty()
                )
            }
        }
        acknowledgeUnowned(mapped)
        // Recording is owned by BillingEntitlementBridge (single writer), so the ledger and the
        // recompute always see the same list.
        _purchases.value = mapped
        restoreCallback?.let { callback ->
            restoreCallback = null
            callback(mapped.isNotEmpty(), if (mapped.isEmpty()) "No active subscription found." else "Purchases restored.")
        }
    }

    private fun acknowledgeUnowned(purchases: List<BillingPurchase>) {
        val billingClient = client ?: return
        purchases.filter { it.needsAcknowledgment() }.forEach { purchase ->
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Log.w(TAG, "acknowledge failed for ${purchase.productId}: ${result.debugMessage}")
                }
            }
        }
    }

    override fun restorePurchases(onResult: (Boolean, String) -> Unit) {
        restoreCallback = onResult
        if (_connectionState.value != BillingConnectionState.CONNECTED) startConnection()
        queryPurchasesAsync()
        // Never leave the UI hanging: answer with an honest "unavailable" after a short wait.
        mainHandler.postDelayed({
            val pending = restoreCallback
            if (pending != null) {
                restoreCallback = null
                pending(false, "Could not reach Google Play. Check your connection and try again.")
            }
        }, 12_000L)
    }

    override fun endConnection() {
        restoreCallback = null
        runCatching { client?.endConnection() }
        client = null
        _connectionState.value = BillingConnectionState.DISCONNECTED
    }

    private companion object {
        const val TAG = "RealPlayBillingGateway"
    }
}
