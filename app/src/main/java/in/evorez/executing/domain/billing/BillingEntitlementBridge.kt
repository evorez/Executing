package `in`.evorez.executing.domain.billing

import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.model.AccessTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * P13 — the only bridge between Google Play purchases and [EntitlementManager].
 *
 * Flow: `BillingGateway.purchases` → [onPurchases] → [BillingPurchaseLedger] (proof) →
 * [PlayBillingEntitlementAuthority] (verify) → `EntitlementManager.recompute` (single source of truth).
 *
 * Nothing here sets the tier directly, so a stale purchase list can never silently unlock Premium —
 * the resolver still has to authorise every grant.
 */
object BillingEntitlementBridge {

    private val _snapshot = MutableStateFlow(PlayBillingEntitlementSnapshot())
    val snapshot: StateFlow<PlayBillingEntitlementSnapshot> = _snapshot.asStateFlow()

    private val _lastRun = MutableStateFlow<BillingEntitlementRun?>(null)
    val lastRun: StateFlow<BillingEntitlementRun?> = _lastRun.asStateFlow()

    /**
     * Records [purchases] as verified evidence for [accountKey] and asks the [EntitlementManager] to
     * re-resolve. Returns the resolved state so callers (tests / UI) can assert on it.
     */
    fun onPurchases(
        accountKey: String?,
        purchases: List<BillingPurchase>,
        nowMillis: Long = System.currentTimeMillis()
    ): EntitlementState {
        BillingPurchaseLedger.recordPurchases(accountKey, purchases, nowMillis)
        return recomputeNow(nowMillis)
    }

    /** Re-resolves from the ledger without new Play data (offline reopen, grace expiry, sign-in). */
    fun recomputeNow(nowMillis: Long = System.currentTimeMillis()): EntitlementState {
        val active = BillingPurchaseLedger.activeEvidence(nowMillis)
        val grants = active.map { evidence ->
            EntitlementGrant(
                grantId = "play_${evidence.productId}",
                sourceType = if (evidence.isLifetime) {
                    EntitlementSourceType.LIFETIME_PURCHASE
                } else {
                    EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION
                },
                tier = AccessTier.FULL_PREMIUM,
                isLifetime = evidence.isLifetime,
                startsAtMillis = evidence.purchaseTimeMillis.coerceAtLeast(0L),
                expiresAtMillis = if (evidence.isLifetime) null else evidence.expiryMillis,
                verificationProofId = evidence.purchaseToken
            )
        }
        _snapshot.value = PlayBillingEntitlementSnapshot(
            activeBillingGrants = grants,
            isBillingAuthoritative = grants.isNotEmpty()
        )
        val state = EntitlementManager.recompute(
            rewardRecords = EntitlementManager.lastKnownRewardRecords,
            billingSnapshot = _snapshot.value,
            authority = PlayBillingEntitlementAuthority,
            nowMillis = nowMillis,
            localEditionPass = EntitlementManager.lastKnownLocalEditionPass
        )
        _lastRun.value = BillingEntitlementRun(
            verifiedPurchaseCount = active.size,
            tierAfterRecompute = state.effectiveTier,
            atMillis = nowMillis
        )
        return state
    }

    /** Sign-out / account switch: drop the proof and return to the honest Free baseline. */
    fun onSessionReset() {
        BillingPurchaseLedger.clearMemory()
        _snapshot.value = PlayBillingEntitlementSnapshot()
        EntitlementManager.resetForSession()
        _lastRun.value = null
    }

    /** Human-readable restore result for the paywall, based on verified evidence only. */
    fun describeRestore(activePurchaseCount: Int, billingAvailable: Boolean): Pair<Boolean, String> {
        if (!billingAvailable) {
            return false to "Google Play Billing is unavailable right now. Your plan stays Free; check your connection and try again."
        }
        if (activePurchaseCount == 0) {
            return false to "No active Executing Pro purchase was found for this account."
        }
        return true to "Purchases restored — Executing Pro is active."
    }
}

data class BillingEntitlementRun(
    val verifiedPurchaseCount: Int,
    val tierAfterRecompute: AccessTier,
    val atMillis: Long
)
