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
import `in`.evorez.executing.domain.billing.BillingGateway
import `in`.evorez.executing.domain.billing.BillingLaunchResult
import `in`.evorez.executing.domain.billing.BillingProduct
import `in`.evorez.executing.domain.billing.BillingProductType
import `in`.evorez.executing.domain.billing.BillingProducts
import `in`.evorez.executing.domain.billing.BillingPurchase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * P13 — the real Google Play Billing 6.2.1 client, hidden behind [BillingGateway].
 *
 * Modern API only: `queryProductDetailsAsync` (never `querySkuDetailsAsync`), subscriptions and the
 * lifetime in-app product, automatic acknowledgement so Google's 3-day auto-refund never fires, and
 * exponential-backoff reconnects after `onBillingServiceDisconnected`.
 *
 * ## Crash-proofing (P13.1)
 *
 * Tapping "Pay" **must never kill the process**, whatever Play Console/Play Services/the device does.
 * This class therefore follows four hard rules:
 *  1. every method that can touch `BillingClient` is wrapped in `runCatching` and converts any
 *     `Throwable` into a [BillingLaunchResult.failure] / a `lastError` string — never a crash;
 *  2. the purchase sheet is only opened when the client is actually **ready**
 *     (`BillingClient.isReady`) *and* connected, so Play's `IllegalStateException` cannot escape;
 *  3. a product that Play has not returned yet (`products[productId] == null`, e.g. a sideloaded
 *     test APK with no Play Console products) is never force-unwrapped — the flow returns a friendly
 *     failure and quietly re-queries the catalogue;
 *  4. the `PurchasesUpdatedListener` and `BillingClientStateListener` callbacks (which run on Play's
 *     own threads, where an exception would crash the app) are wrapped too.
 *
 * Failures are appended to `filesDir/billing_diagnostics.txt` so a device-only problem can be
 * diagnosed without logcat.
 *
 * This class must never be constructed in a JVM test: it touches `BillingClient`, which loads a
 * native library. `ExecutingApplication.billingGateway` picks [FakeBillingGateway] instead.
 */
class RealPlayBillingGateway(context: Context) : BillingGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connecting = AtomicBoolean(false)
    private val playProductDetails = ConcurrentHashMap<String, ProductDetails>()

    private val _connectionState = MutableStateFlow(BillingConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _products = MutableStateFlow<Map<String, BillingProduct>>(emptyMap())
    override val products: StateFlow<Map<String, BillingProduct>> = _products.asStateFlow()

    private val _purchases = MutableStateFlow<List<BillingPurchase>>(emptyList())
    override val purchases: StateFlow<List<BillingPurchase>> = _purchases.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var reconnectAttempt = 0

    @Volatile
    private var client: BillingClient? = null

    @Volatile
    private var restoreCallback: ((Boolean, String) -> Unit)? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        // Play calls this on its own thread: an exception here would crash the process.
        runCatching {
            val code = billingResult.responseCode
            if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
                handlePurchases(purchases)
            } else {
                if (code != BillingClient.BillingResponseCode.USER_CANCELED) {
                    noteError(
                        "Purchase did not complete (code $code): " +
                            billingResult.debugMessage.orEmpty().ifBlank { "no message from Play" }
                    )
                }
                if (code == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                    queryPurchasesAsync()
                }
            }
        }.onFailure { error -> noteError("Purchase listener failed", error) }
    }

    // ---------------------------------------------------------------------------------------
    // Connection
    // ---------------------------------------------------------------------------------------

    override fun startConnection() {
        runCatching { connectInternal() }
            .onFailure { error ->
                connecting.set(false)
                _connectionState.value = BillingConnectionState.UNAVAILABLE
                noteError("Billing connection failed", error)
            }
    }

    private fun connectInternal() {
        if (_connectionState.value == BillingConnectionState.CONNECTED) return
        if (!connecting.compareAndSet(false, true)) return
        _connectionState.value = BillingConnectionState.CONNECTING

        val billingClient = client ?: runCatching {
            BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases()
                .build()
        }.getOrElse { error ->
            connecting.set(false)
            _connectionState.value = BillingConnectionState.UNAVAILABLE
            noteError("Google Play Billing is unavailable on this device", error)
            _lastError.value = "Google Play Billing is unavailable on this device."
            return
        }
        client = billingClient

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                runCatching {
                    connecting.set(false)
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK &&
                        billingClient.isReady
                    ) {
                        reconnectAttempt = 0
                        _connectionState.value = BillingConnectionState.CONNECTED
                        _lastError.value = null
                        queryProductDetails()
                        queryPurchasesAsync()
                    } else {
                        _connectionState.value = BillingConnectionState.UNAVAILABLE
                        _lastError.value = billingResult.debugMessage.orEmpty().ifBlank {
                            "Google Play Billing is not available for this account."
                        }
                        noteError(
                            "Billing setup failed (code ${billingResult.responseCode}): " +
                                _lastError.value.orEmpty()
                        )
                    }
                }.onFailure { error -> noteError("Billing setup callback failed", error) }
            }

            override fun onBillingServiceDisconnected() {
                runCatching {
                    connecting.set(false)
                    _connectionState.value = BillingConnectionState.DISCONNECTED
                    scheduleReconnect()
                }.onFailure { error -> noteError("Billing disconnect callback failed", error) }
            }
        })
    }

    /** Exponential backoff: 1s, 2s, 4s … capped at 60s. Never spins, never throws. */
    private fun scheduleReconnect() {
        val attempt = reconnectAttempt++
        val delayMs = (1_000L shl attempt.coerceAtMost(6)).coerceAtMost(60_000L)
        runCatching {
            mainHandler.postDelayed({
                runCatching {
                    if (_connectionState.value != BillingConnectionState.CONNECTED) startConnection()
                }
            }, delayMs)
        }
    }

    /** `true` only while Play is connected *and* the client reports itself ready. */
    private val isReady: Boolean
        get() = client?.isReady == true &&
            _connectionState.value == BillingConnectionState.CONNECTED

    // ---------------------------------------------------------------------------------------
    // Catalogue
    // ---------------------------------------------------------------------------------------

    /** Re-queries the catalogue. Safe to call at any time; never throws. */
    private fun queryProductDetails() {
        runCatching { queryProductDetailsInternal() }
            .onFailure { error -> noteError("Product query failed", error) }
    }

    private fun queryProductDetailsInternal() {
        val billingClient = client ?: return
        if (!billingClient.isReady) return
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
            runCatching {
                if (billingResult.responseCode != BillingClient.BillingResponseCode.OK ||
                    details == null
                ) {
                    // Not published yet / offline: the paywall keeps its catalogue fallback prices.
                    noteError(
                        "Product details unavailable (code ${billingResult.responseCode}): " +
                            billingResult.debugMessage.orEmpty().ifBlank { "no message from Play" }
                    )
                    return@queryProductDetailsAsync
                }
                playProductDetails.clear()
                details.forEach { detail -> playProductDetails[detail.productId] = detail }
                _products.value = details.associate { detail ->
                    detail.productId to detail.toBillingProduct()
                }
                if (_products.value.isNotEmpty()) _lastError.value = null
            }.onFailure { error -> noteError("Product details callback failed", error) }
        }
    }

    private fun ProductDetails.toBillingProduct(): BillingProduct {
        val offer = runCatching { subscriptionOfferDetails?.firstOrNull() }.getOrNull()
        val phase = runCatching { offer?.pricingPhases?.pricingPhaseList?.firstOrNull() }.getOrNull()
        val oneTime = runCatching { oneTimePurchaseOfferDetails }.getOrNull()
        val isLifetime = BillingProducts.isLifetime(productId)
        return BillingProduct(
            productId = productId,
            type = if (isLifetime) BillingProductType.INAPP else BillingProductType.SUBS,
            title = runCatching { name }.getOrDefault(productId),
            formattedPrice = runCatching { phase?.formattedPrice ?: oneTime?.formattedPrice }
                .getOrNull().orEmpty(),
            priceAmountMicros = runCatching { phase?.priceAmountMicros ?: oneTime?.priceAmountMicros }
                .getOrNull() ?: 0L,
            currencyCode = runCatching { phase?.priceCurrencyCode ?: oneTime?.priceCurrencyCode }
                .getOrNull().orEmpty(),
            basePlanId = runCatching { offer?.basePlanId }.getOrNull(),
            offerToken = runCatching { offer?.offerToken }.getOrNull()
        )
    }

    // ---------------------------------------------------------------------------------------
    // Purchase flow — the path the "Pay" button hits. Must never throw.
    // ---------------------------------------------------------------------------------------

    override fun launchBillingFlow(
        activity: Activity,
        productId: String,
        offerToken: String?
    ): BillingLaunchResult = try {
        launchBillingFlowInternal(activity, productId, offerToken)
    } catch (error: Throwable) {
        // Includes NullPointerException, IllegalArgumentException, IllegalStateException,
        // LinkageError from a stripped/absent Play Billing class, and anything Play throws.
        noteError("Purchase sheet failed for $productId", error)
        BillingLaunchResult.failure(
            RESPONSE_CODE_LOCAL_GUARD,
            "Google Play could not open the purchase sheet. Please try again."
        )
    }

    private fun launchBillingFlowInternal(
        activity: Activity,
        productId: String,
        offerToken: String?
    ): BillingLaunchResult {
        if (productId.isBlank()) {
            return BillingLaunchResult.failure(RESPONSE_CODE_LOCAL_GUARD, "Unknown product.")
        }
        // A finishing/destroyed activity cannot host Play's sheet — bail out before Play does.
        if (activity.isFinishing || activity.isDestroyed) {
            return BillingLaunchResult.failure(
                RESPONSE_CODE_LOCAL_GUARD,
                "Please reopen the app and try again."
            )
        }

        val billingClient = client
        // Rule 3: never touch Play while it is not ready (that is where IllegalStateException lives).
        if (billingClient == null || !billingClient.isReady) {
            startConnection()
            return BillingLaunchResult.failure(
                RESPONSE_CODE_LOCAL_GUARD,
                "Google Play is still connecting. Tap Pay again in a moment."
            )
        }
        if (_connectionState.value != BillingConnectionState.CONNECTED) {
            startConnection()
            return BillingLaunchResult.failure(
                RESPONSE_CODE_LOCAL_GUARD,
                "Google Play is not connected right now. Check your connection and try again."
            )
        }

        // Rule 2: a product Play has not returned yet (no Play Console products / offline) is a
        // normal state, never a crash. Re-query and answer honestly.
        val details = playProductDetails[productId]
            ?: return BillingLaunchResult.failure(
                RESPONSE_CODE_PRODUCT_MISSING,
                "This plan is not available in Google Play yet. Prices shown are a preview — " +
                    "the purchase sheet opens as soon as the product is published."
            )

        val paramsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!BillingProducts.isLifetime(productId)) {
            val token = (offerToken ?: runCatching {
                details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            }.getOrNull())?.takeIf { it.isNotBlank() }
                ?: return BillingLaunchResult.failure(
                    RESPONSE_CODE_PRODUCT_MISSING,
                    "This subscription has no active offer in Google Play yet."
                )
            paramsBuilder.setOfferToken(token)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(paramsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            BillingLaunchResult.ok()
        } else {
            noteError(
                "Play rejected the purchase flow (code ${result.responseCode}): " +
                    result.debugMessage.orEmpty().ifBlank { "no message from Play" }
            )
            BillingLaunchResult.failure(
                result.responseCode,
                result.debugMessage.orEmpty().ifBlank {
                    "Google Play did not open the purchase sheet. Please try again."
                }
            )
        }
    }

    // ---------------------------------------------------------------------------------------
    // Owned purchases
    // ---------------------------------------------------------------------------------------

    override fun queryPurchasesAsync() {
        runCatching { queryPurchasesInternal() }
            .onFailure { error -> noteError("Purchase query failed", error) }
    }

    private fun queryPurchasesInternal() {
        val billingClient = client
        if (billingClient == null || !billingClient.isReady) {
            startConnection()
            return
        }
        val collected = java.util.Collections.synchronizedList(mutableListOf<Purchase>())
        val pending = java.util.concurrent.atomic.AtomicInteger(2)
        fun finish() {
            if (pending.decrementAndGet() == 0) {
                handlePurchases(collected.toList())
            }
        }
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, subs ->
            runCatching {
                if (result.responseCode == BillingClient.BillingResponseCode.OK && subs != null) {
                    collected.addAll(subs)
                }
            }.onFailure { error -> noteError("Subscription query callback failed", error) }
            runCatching { finish() }
        }
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        ) { result, inApp ->
            runCatching {
                if (result.responseCode == BillingClient.BillingResponseCode.OK && inApp != null) {
                    collected.addAll(inApp)
                }
            }.onFailure { error -> noteError("In-app query callback failed", error) }
            runCatching { finish() }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        runCatching {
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
                runCatching {
                    callback(
                        mapped.isNotEmpty(),
                        if (mapped.isEmpty()) "No active subscription found." else "Purchases restored."
                    )
                }
            }
        }.onFailure { error -> noteError("Purchase handling failed", error) }
    }

    private fun acknowledgeUnowned(purchases: List<BillingPurchase>) {
        val billingClient = client ?: return
        if (!billingClient.isReady) return
        purchases.filter { it.needsAcknowledgment() }.forEach { purchase ->
            runCatching {
                val params = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(params) { result ->
                    runCatching {
                        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                            noteError(
                                "Acknowledge failed for ${purchase.productId} " +
                                    "(code ${result.responseCode})"
                            )
                        }
                    }
                }
            }.onFailure { error -> noteError("Acknowledge call failed", error) }
        }
    }

    override fun restorePurchases(onResult: (Boolean, String) -> Unit) {
        runCatching {
            restoreCallback = onResult
            if (_connectionState.value != BillingConnectionState.CONNECTED) startConnection()
            queryPurchasesAsync()
            // Never leave the UI hanging: answer honestly after a short wait.
            mainHandler.postDelayed({
                val pending = restoreCallback
                if (pending != null) {
                    restoreCallback = null
                    runCatching {
                        pending(
                            false,
                            "Could not reach Google Play. Check your connection and try again."
                        )
                    }
                }
            }, 12_000L)
        }.onFailure { error ->
            noteError("Restore failed", error)
            runCatching { onResult(false, "Restore is unavailable right now. Please try again.") }
        }
    }

    override fun endConnection() {
        restoreCallback = null
        runCatching { client?.endConnection() }
        client = null
        _connectionState.value = BillingConnectionState.DISCONNECTED
    }

    // ---------------------------------------------------------------------------------------
    // Diagnostics
    // ---------------------------------------------------------------------------------------

    /**
     * Records a billing problem for the UI ([lastError]) and appends it to
     * `filesDir/billing_diagnostics.txt` (capped) so a device-only failure is diagnosable.
     * Never throws.
     */
    private fun noteError(message: String, error: Throwable? = null) {
        runCatching {
            if (error == null) _lastError.value = message
            Log.w(TAG, message, error)
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val entry = buildString {
                appendLine("[$stamp] $message")
                if (error != null) {
                    appendLine("${error.javaClass.name}: ${error.message}")
                    error.stackTrace.take(12).forEach { frame -> appendLine("    at $frame") }
                }
            }
            val file = File(appContext.filesDir, DIAGNOSTICS_FILE)
            if (file.exists() && file.length() > 128 * 1024L) file.delete()
            file.appendText(entry)
        }
    }

    private companion object {
        const val TAG = "RealPlayBillingGateway"
        const val DIAGNOSTICS_FILE = "billing_diagnostics.txt"

        /** Local guard codes; Play's own codes are positive `BillingResponseCode` values. */
        const val RESPONSE_CODE_LOCAL_GUARD = -1
        const val RESPONSE_CODE_PRODUCT_MISSING = -2
    }
}
