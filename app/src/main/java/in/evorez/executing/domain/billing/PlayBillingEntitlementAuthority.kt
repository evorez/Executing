package `in`.evorez.executing.domain.billing

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementGrant

/**
 * P13 — the authority that makes a *verified Google Play purchase* a trusted Premium source.
 *
 * Before this existed, [in`.evorez.executing.domain.engine.ProductionEntitlementAuthority]
 * authorised nothing at all, so no local row, preference or restore could ever unlock Premium.
 *
 * Rules:
 *  - A grant is only authorised when its `verificationProofId` (the Play purchase token) is present
 *    in [BillingPurchaseLedger] **and** the matching purchase is still valid at [BillingPurchaseLedger].
 *  - Temporary reward grants keep working exactly as before (earned passes are not billing).
 *  - `isTrustedAuthorityAvailable` is true only while at least one verified purchase (or an
 *    unexpired 7-day offline grace record) is known, so `Restore Purchases` can tell the truth.
 */
object PlayBillingEntitlementAuthority : EntitlementAuthority {

    override val isTrustedAuthorityAvailable: Boolean
        get() = BillingPurchaseLedger.hasVerifiedEvidence()

    override fun authorizeBillingGrant(
        grant: EntitlementGrant,
        nowMillis: Long
    ): EntitlementGrant? {
        val token = grant.verificationProofId?.takeIf { it.isNotBlank() } ?: return null
        val evidence = BillingPurchaseLedger.evidenceFor(token, nowMillis) ?: return null
        // The ledger is the truth: re-derive lifetime/expiry from the verified purchase rather than
        // trusting whatever the caller put in the grant.
        return grant.copy(
            isLifetime = evidence.isLifetime,
            startsAtMillis = evidence.purchaseTimeMillis.coerceAtLeast(0L),
            expiresAtMillis = if (evidence.isLifetime) null else evidence.expiryMillis
        )
    }

    override fun authorizeTemporaryRewardGrant(
        record: RewardRecordEntity,
        nowMillis: Long
    ): EntitlementGrant? {
        // Earned temporary passes are not purchases and never become billing grants. The resolver
        // still tracks their lifecycle through RewardsEngine; this authority only vouches for Play
        // purchases, so it declines rather than inventing a grant from a DB row.
        if (record.status != `in`.evorez.executing.domain.model.RewardLifecycleStatus.ACTIVE) return null
        return null
    }
}
