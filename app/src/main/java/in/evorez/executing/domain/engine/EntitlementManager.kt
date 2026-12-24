package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.model.AccessTier

/**
 * Sprint 1 — centralized membership / entitlement manager.
 *
 * Owner decision: Executing is a genuine Free application until a legitimate purchase is
 * verified. That applies to the owner as well. There is no e-mail allow-list, no hardcoded
 * owner unlock, no rank based pass and no locally editable "isPremium" flag anywhere in this
 * path: the only inputs are (a) a billing snapshot produced by a trusted provider and (b)
 * earned reward records that the trusted [EntitlementAuthority] has already signed off.
 */
enum class MembershipState {
    FREE,
    PURCHASE_PENDING,
    PREMIUM_ACTIVE,
    PREMIUM_EXPIRED,
    PREMIUM_REVOKED,
    VERIFICATION_UNAVAILABLE
}

/** Signal reported by the (future) Google Play Billing integration. */
enum class BillingSignal {
    /** No purchase flow has ever completed on this account. */
    NONE,

    /** A purchase is in flight / awaiting server confirmation. Never grants access. */
    PENDING,

    /** At least one purchase is present and still valid. */
    ACTIVE,

    /** A purchase existed and its period ended without renewal. */
    EXPIRED,

    /** A purchase was refunded or revoked by the store. */
    REVOKED
}

/** Immutable input from the billing boundary. Contains no credentials or receipts. */
data class BillingEntitlementInput(
    val signal: BillingSignal = BillingSignal.NONE,
    val grants: List<EntitlementGrant> = emptyList(),
    val authoritative: Boolean = false
)

/** Resolved membership plus the diagnostic data needed by Settings and reports. */
data class MembershipSnapshot(
    val state: MembershipState,
    val tier: AccessTier = AccessTier.FREE,
    val isActive: Boolean = false,
    val isLifetime: Boolean = false,
    val expiresAtMillis: Long? = null,
    val source: EntitlementSourceType? = null,
    val diagnostic: String? = null
) {
    val isPremium: Boolean get() = isActive && tier != AccessTier.FREE
}

object EntitlementManager {

    /**
     * Resolves the effective membership. Fails closed: anything unverified resolves to Free.
     */
    fun resolve(
        billing: BillingEntitlementInput = BillingEntitlementInput(),
        rewardRecords: List<RewardRecordEntity> = emptyList(),
        featureConfig: EntitlementFeatureConfig = EntitlementFeatureConfig(),
        authority: EntitlementAuthority = ProductionEntitlementAuthority,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): MembershipSnapshot {
        if (billing.signal == BillingSignal.PENDING) {
            return MembershipSnapshot(
                state = MembershipState.PURCHASE_PENDING,
                diagnostic = "A purchase is awaiting confirmation."
            )
        }
        if (billing.signal == BillingSignal.REVOKED) {
            return MembershipSnapshot(
                state = MembershipState.PREMIUM_REVOKED,
                diagnostic = "The store reported this purchase as refunded or revoked."
            )
        }
        if (billing.grants.isNotEmpty() && !authority.isTrustedAuthorityAvailable) {
            return MembershipSnapshot(
                state = MembershipState.VERIFICATION_UNAVAILABLE,
                diagnostic = "Purchases exist but no trusted verification authority is available yet."
            )
        }

        val entitlement = EntitlementResolver.resolve(
            rewardRecords = rewardRecords,
            billingSnapshot = PlayBillingEntitlementSnapshot(
                activeBillingGrants = billing.grants,
                isBillingAuthoritative = billing.authoritative
            ),
            featureConfig = featureConfig,
            authority = authority,
            nowMillis = nowMillis
        )

        if (entitlement.effectiveTier == AccessTier.FREE) {
            val state = if (billing.signal == BillingSignal.EXPIRED) {
                MembershipState.PREMIUM_EXPIRED
            } else {
                MembershipState.FREE
            }
            return MembershipSnapshot(
                state = state,
                diagnostic = if (state == MembershipState.PREMIUM_EXPIRED) {
                    "The previous purchase period has ended."
                } else {
                    null
                }
            )
        }

        val activeGrant = entitlement.activeGrants.firstOrNull()
        return MembershipSnapshot(
            state = MembershipState.PREMIUM_ACTIVE,
            tier = entitlement.effectiveTier,
            isActive = true,
            isLifetime = entitlement.isLifetime,
            expiresAtMillis = activeGrant?.expiresAtMillis,
            source = activeGrant?.sourceType
        )
    }

    /** Convenience for UI copy. Never used for authorisation decisions. */
    fun label(snapshot: MembershipSnapshot): String = when (snapshot.state) {
        MembershipState.FREE -> "Free"
        MembershipState.PURCHASE_PENDING -> "Purchase pending"
        MembershipState.PREMIUM_ACTIVE -> snapshot.tier.displayName
        MembershipState.PREMIUM_EXPIRED -> "Premium expired"
        MembershipState.PREMIUM_REVOKED -> "Premium revoked"
        MembershipState.VERIFICATION_UNAVAILABLE -> "Verification unavailable"
    }
}
