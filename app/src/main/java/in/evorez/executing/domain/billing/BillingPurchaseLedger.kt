package `in`.evorez.executing.domain.billing

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class BillingPurchaseEvidence(
    val purchaseToken: String,
    val productId: String,
    val isLifetime: Boolean,
    val purchaseTimeMillis: Long = 0L,
    val expiryMillis: Long? = null,
    /** When Play last confirmed this purchase for the bound account. */
    val verifiedAtMillis: Long = 0L,
    val acknowledged: Boolean = false
)

/**
 * P13 — memory + per-workspace disk cache of *verified* Play purchases.
 *
 * Why it exists:
 *  - [PlayBillingEntitlementAuthority] needs a stable proof, not a caller-supplied flag, before it
 *    elevates the tier. The ledger holds exactly the purchases Play reported.
 *  - Offline grace: a Pro user on the subway keeps Premium for up to [OFFLINE_GRACE_MILLIS] after the
 *    last successful verification, then falls back to Free until Play confirms again.
 *  - The cache file is named after the bound workspace, so Account A's purchase can never unlock
 *    Account B, and a sign-out forgets it in memory immediately.
 *
 * The whole class is Context-free when [attach] is never called (JVM tests), which keeps the unit
 * suite free of Android storage.
 */
object BillingPurchaseLedger {

    /** 7 days — long enough for a trip or a flight, short enough to be honest about expiry. */
    const val OFFLINE_GRACE_MILLIS: Long = 7L * 24L * 60L * 60L * 1000L

    private const val PREFS_FILE_PREFIX = "billing_entitlement_"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val lock = Any()
    private val evidence = LinkedHashMap<String, BillingPurchaseEvidence>()
    private var loadedForAccount: String? = null
    private var appContext: Context? = null

    /** Wires the disk cache. Safe to call on every app start; tests never call it. */
    fun attach(context: Context?) {
        appContext = context?.applicationContext
    }

    /** Replaces the evidence set for [accountKey] with the purchases Play just reported. */
    fun recordPurchases(
        accountKey: String?,
        purchases: List<BillingPurchase>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        synchronized(lock) {
            ensureLoadedLocked(accountKey)
            evidence.clear()
            purchases.forEach { purchase ->
                if (purchase.productId.isBlank() || purchase.purchaseToken.isBlank()) return@forEach
                if (purchase.isPending) return@forEach
                evidence[purchase.purchaseToken] = BillingPurchaseEvidence(
                    purchaseToken = purchase.purchaseToken,
                    productId = purchase.productId,
                    isLifetime = purchase.isLifetime(),
                    purchaseTimeMillis = purchase.purchaseTimeMillis,
                    expiryMillis = purchase.expiryTimeMillis,
                    verifiedAtMillis = nowMillis,
                    acknowledged = purchase.isAcknowledged
                )
            }
            loadedForAccount = accountKey
            persistLocked(accountKey)
        }
    }

    /**
     * Returns the still-valid evidence for [purchaseToken], honouring expiry and the offline grace
     * window. `null` means "not provable right now" — entitlement must stay Free.
     */
    fun evidenceFor(
        purchaseToken: String,
        nowMillis: Long = System.currentTimeMillis()
    ): BillingPurchaseEvidence? = synchronized(lock) {
        ensureLoadedLocked(loadedForAccount)
        val entry = evidence[purchaseToken] ?: return null
        val withinGrace = entry.verifiedAtMillis > 0L &&
            nowMillis - entry.verifiedAtMillis <= OFFLINE_GRACE_MILLIS
        if (!withinGrace) return null
        if (entry.isLifetime) return entry
        val expiry = entry.expiryMillis ?: return null
        return entry.takeIf { expiry > nowMillis }
    }

    fun hasVerifiedEvidence(nowMillis: Long = System.currentTimeMillis()): Boolean =
        synchronized(lock) {
            ensureLoadedLocked(loadedForAccount)
            evidence.values.any { candidate ->
                val withinGrace = candidate.verifiedAtMillis > 0L &&
                    nowMillis - candidate.verifiedAtMillis <= OFFLINE_GRACE_MILLIS
                withinGrace && (candidate.isLifetime || (candidate.expiryMillis ?: 0L) > nowMillis)
            }
        }

    fun activeEvidence(nowMillis: Long = System.currentTimeMillis()): List<BillingPurchaseEvidence> =
        synchronized(lock) {
            ensureLoadedLocked(loadedForAccount)
            evidence.values.filter { candidate ->
                val withinGrace = candidate.verifiedAtMillis > 0L &&
                    nowMillis - candidate.verifiedAtMillis <= OFFLINE_GRACE_MILLIS
                withinGrace && (candidate.isLifetime || (candidate.expiryMillis ?: 0L) > nowMillis)
            }
        }

    /** Forgets everything in memory (sign-out / account switch) without touching another account's file. */
    fun clearMemory() {
        synchronized(lock) {
            evidence.clear()
            loadedForAccount = null
        }
    }

    /** Called when the workspace binds so another account's cache is never reused. */
    fun prepareForAccount(accountKey: String?) {
        synchronized(lock) {
            if (loadedForAccount != null && loadedForAccount != accountKey) {
                evidence.clear()
            }
            ensureLoadedLocked(accountKey)
        }
    }

    private fun ensureLoadedLocked(accountKey: String?) {
        val key = accountKey.orEmpty()
        if (loadedForAccount == key && (evidence.isNotEmpty() || key.isBlank())) return
        loadedForAccount = key
        evidence.clear()
        val file = cacheFile(key) ?: return
        val text = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull() ?: return
        val decoded = runCatching {
            json.decodeFromString(ListSerializer(BillingPurchaseEvidence.serializer()), text)
        }.getOrNull() ?: return
        decoded.forEach { evidence[it.purchaseToken] = it }
    }

    private fun persistLocked(accountKey: String?) {
        val file = cacheFile(accountKey) ?: return
        runCatching {
            file.parentFile?.mkdirs()
            // Explicit serializer: no reified inference, so the overload can never be ambiguous.
            val encoded = evidence.values.toList()
            file.writeText(
                json.encodeToString(ListSerializer(BillingPurchaseEvidence.serializer()), encoded)
            )
        }
    }

    private fun cacheFile(accountKey: String?): File? {
        val context = appContext ?: return null
        if (accountKey.isNullOrBlank()) return null
        val safe = accountKey.lowercase().replace(Regex("[^a-z0-9]"), "").take(32)
        return File(context.filesDir, "$PREFS_FILE_PREFIX$safe.json")
    }
}
