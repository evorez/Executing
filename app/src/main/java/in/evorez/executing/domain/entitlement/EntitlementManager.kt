package `in`.evorez.executing.domain.entitlement

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.PlayBillingEntitlementAuthority
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.TemporaryEditionPassState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The single source of truth for "is this account Premium?" in the production app.
 *
 * Rules encoded here:
 *  - The published state is [baselineState] until [recompute] runs: the Free baseline
 *    ([FREE_BASELINE]) in a normal build, or the full Pro baseline ([PRO_BASELINE]) while
 *    [InternalAccessPolicy.FULL_PRO_UNLOCK] is on for an owner/internal build.
 *  - Google Play purchases only ever arrive through [recompute] with a grant that
 *    [EntitlementAuthority] actually authorises (see `PlayBillingEntitlementBridge`). Local reward
 *    rows, preferences and restored backups cannot move the tier on their own.
 *  - No screen or ViewModel resolves entitlement on its own. They read [state] / [currentState]
 *    or ask the small query helpers below, so the answer can never disagree between two screens.
 *  - Nothing here is bypassed by the internal switch: the same resolver still runs, its result is
 *    simply elevated by [applyInternalUnlock] so every Pro surface resolves as unlocked.
 */
object EntitlementManager {

    /** Enforced policy used by every entitlement resolution in the app. */
    val FEATURE_CONFIG: EntitlementFeatureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED

    /**
     * The locked-down Free state used before the first resolution and after every sign-out.
     *
     * A bare [EntitlementState] is deliberately permissive (`enforceThemeLocks = false`,
     * `canCustomizeWidgets = true`), which would briefly expose Premium surfaces on a cold start.
     * This baseline is the enforced policy with a Free tier, so nothing Premium is reachable even
     * for the first frame.
     */
    val FREE_BASELINE: EntitlementState = EntitlementState(
        effectiveTier = AccessTier.FREE,
        isLifetime = false,
        adsEnabled = true,
        configuredFreeTaskLimit = FEATURE_CONFIG.freeMaxActiveTasks,
        unlockedSpecialEditionsLimit = 0,
        enforceTaskLimits = FEATURE_CONFIG.enforceTaskLimits,
        enforceThemeLocks = FEATURE_CONFIG.enforceThemeLocks,
        enforceWidgetCustomizationLock = FEATURE_CONFIG.enforceWidgetCustomizationLock,
        canCustomizeWidgets = false
    )

    /**
     * P14 — the fully unlocked baseline used by an owner/internal build
     * ([InternalAccessPolicy.FULL_PRO_UNLOCK]).
     *
     * It is the enforced policy with a **Pro** tier: all six editions reachable, widget
     * customization allowed, no ads, no task cap, and a trusted authority so the paywall can show
     * "Pro active" instead of an upsell. It is a normal [EntitlementState] — every consumer keeps
     * reading [EntitlementManager], nothing is special-cased in the UI.
     */
    val PRO_BASELINE: EntitlementState = EntitlementState(
        effectiveTier = AccessTier.FULL_PREMIUM,
        isLifetime = true,
        adsEnabled = false,
        maxActiveTasks = null,
        configuredFreeTaskLimit = FEATURE_CONFIG.freeMaxActiveTasks,
        unlockedSpecialEditionsLimit = Int.MAX_VALUE,
        enforceTaskLimits = FEATURE_CONFIG.enforceTaskLimits,
        enforceThemeLocks = FEATURE_CONFIG.enforceThemeLocks,
        enforceWidgetCustomizationLock = FEATURE_CONFIG.enforceWidgetCustomizationLock,
        canCustomizeWidgets = true,
        hasTrustedEntitlementAuthority = true
    )

    /** The state published before the first resolution and after every sign-out. */
    val baselineState: EntitlementState
        get() = if (InternalAccessPolicy.FULL_PRO_UNLOCK) PRO_BASELINE else FREE_BASELINE

    /**
     * Applies the internal full-access switch to a resolved state.
     *
     * With the switch off this is the identity function, so normal builds are untouched. With it on,
     * the resolver's own result is kept (grants, temporary passes, expiry **and** `isLifetime` are
     * still the truth it computed) and only the *access* fields are raised to Pro. This is the single
     * place the internal build is allowed to grant access — never a screen, never a preference.
     */
    fun applyInternalUnlock(state: EntitlementState): EntitlementState {
        if (!InternalAccessPolicy.FULL_PRO_UNLOCK) return state
        return state.copy(
            effectiveTier = AccessTier.FULL_PREMIUM,
            // `isLifetime` deliberately keeps the resolver's value: a monthly subscriber must never
            // be relabelled "Lifetime" just because this build unlocks everything.
            adsEnabled = false,
            maxActiveTasks = null,
            unlockedSpecialEditionsLimit = Int.MAX_VALUE,
            enforceTaskLimits = FEATURE_CONFIG.enforceTaskLimits,
            enforceThemeLocks = FEATURE_CONFIG.enforceThemeLocks,
            enforceWidgetCustomizationLock = FEATURE_CONFIG.enforceWidgetCustomizationLock,
            canCustomizeWidgets = true,
            hasTrustedEntitlementAuthority = true
        )
    }

    /**
     * Last authoritative inputs seen by [recompute]. Google Play purchase changes arrive outside the
     * database flow, so the billing bridge re-resolves from these instead of opening Room.
     */
    @Volatile
    var lastKnownRewardRecords: List<RewardRecordEntity> = emptyList()
        private set

    @Volatile
    var lastKnownLocalEditionPass: TemporaryEditionPassState? = null
        private set

    private val _state = MutableStateFlow(baselineState)
    val state: StateFlow<EntitlementState> = _state.asStateFlow()

    /** Latest resolved entitlement. Never null: defaults to [baselineState] before the first emission. */
    val currentState: EntitlementState get() = _state.value

    val isPremium: Boolean get() = currentState.effectiveTier == AccessTier.FULL_PREMIUM

    val canCustomizeWidgets: Boolean get() = currentState.canCustomizeWidgets

    fun isEditionAccessible(edition: AppEdition): Boolean = currentState.isEditionAccessible(edition)

    /**
     * Safe fallback target when [edition] is not entitled. Free users land on Classic; a still
     * valid temporary reward pass may keep a special edition reachable for its remaining time.
     */
    fun fallbackEditionFor(edition: AppEdition): AppEdition {
        if (isEditionAccessible(edition)) return edition
        val temporarilyUnlocked = AppEdition.entries.firstOrNull { candidate ->
            candidate != AppEdition.CLASSIC && isEditionAccessible(candidate)
        }
        return temporarilyUnlocked ?: AppEdition.CLASSIC
    }

    /**
     * Recomputes and publishes entitlement from authoritative inputs only.
     * This is the one production call site of [EntitlementResolver.resolve].
     */
    fun recompute(
        rewardRecords: List<RewardRecordEntity>,
        billingSnapshot: PlayBillingEntitlementSnapshot = BillingEntitlementBridge.snapshot.value,
        authority: EntitlementAuthority = PlayBillingEntitlementAuthority,
        nowMillis: Long,
        localEditionPass: TemporaryEditionPassState? = null
    ): EntitlementState {
        lastKnownRewardRecords = rewardRecords
        lastKnownLocalEditionPass = localEditionPass
        val resolved = EntitlementResolver.resolve(
            rewardRecords = rewardRecords,
            billingSnapshot = billingSnapshot,
            featureConfig = FEATURE_CONFIG,
            authority = authority,
            nowMillis = nowMillis,
            localEditionPass = localEditionPass
        )
        // P14: in an internal build the resolved access is elevated to full Pro. The resolver still
        // ran, so grants/expiry/temporary passes remain real; only access is unlocked.
        val published = applyInternalUnlock(resolved)
        _state.value = published
        return published
    }

    /**
     * Restores [baselineState]; called when the workspace is unbound or the account changes.
     * Free baseline in a normal build, full Pro baseline in an internal build.
     */
    fun resetForSession() {
        lastKnownRewardRecords = emptyList()
        lastKnownLocalEditionPass = null
        _state.value = baselineState
    }

    /**
     * "Restore Purchases" — verifies real purchase state and reports it.
     * It never grants Premium: only an authorised grant inside [recompute] can do that.
     */
    fun restorePurchases(): RestorePurchasesOutcome {
        val snapshot = currentState
        return when {
            !snapshot.hasTrustedEntitlementAuthority ->
                RestorePurchasesOutcome.NoVerifiedBilling(
                    message = "Google Play Billing is not active in this release, so there is no " +
                        "purchase to restore yet. Your plan stays Free."
                )
            snapshot.effectiveTier == AccessTier.FULL_PREMIUM ->
                RestorePurchasesOutcome.AlreadyPremium(
                    message = "Executing Premium is already active on this account."
                )
            else -> RestorePurchasesOutcome.NoPurchaseFound(
                message = "No previous Executing Premium purchase was found for this account. " +
                    "Your plan stays Free."
            )
        }
    }
}

/** Result of a "Restore Purchases" attempt. Informational only — never upgrades the tier. */
sealed class RestorePurchasesOutcome {
    abstract val message: String

    data class NoVerifiedBilling(override val message: String) : RestorePurchasesOutcome()
    data class NoPurchaseFound(override val message: String) : RestorePurchasesOutcome()
    data class AlreadyPremium(override val message: String) : RestorePurchasesOutcome()
}
