package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Configurable feature capability policy for the three access tiers.
 *
 * Sprint 1: enforcement is ON in production via [PRODUCTION_ENFORCED]. There is no owner,
 * e-mail, debug-flag or locally editable bypass anywhere in the app.
 */
data class EntitlementFeatureConfig(
    val enforceTaskLimits: Boolean = false,
    val enforceThemeLocks: Boolean = false,
    val enforceWidgetCustomizationLock: Boolean = false,
    val freeMaxActiveTasks: Int = 6,
    val premiumLiteSpecialEditionsCount: Int = 2
) {
    companion object {
        /**
         * Production policy used by every entitlement resolution in the app.
         *
         * - `enforceThemeLocks = true`: the five special editions (Vertex, Neon, Lumina, Mochi,
         *   Aura) require a verified premium entitlement; a Free user keeps Classic plus any
         *   temporary reward pass that is still active.
         * - `enforceTaskLimits = false`: deliberately NOT enforced yet. The 6-active-task cap is
         *   an internal Phase-03 default and enforcing it would introduce a brand-new paywall on
         *   core task tracking, which Sprint 1 forbids ("Free essentials: tasks + calendar",
         *   "no arbitrary new paywalls"). Flagged for owner decision instead of being invented.
         * - `enforceWidgetCustomizationLock = true`: advanced widget customization is a Premium
         *   feature. Every widget still renders for a Free account, in its default layout, read
         *   only — only entering edit mode / changing slots requires entitlement. The seam is
         *   `WidgetCustomizationPolicy`, which reads the live state from `EntitlementManager`.
         */
        val PRODUCTION_ENFORCED = EntitlementFeatureConfig(
            enforceTaskLimits = false,
            enforceThemeLocks = true,
            enforceWidgetCustomizationLock = true
        )
    }
}

enum class EntitlementSourceType {
    GOOGLE_PLAY_SUBSCRIPTION,
    GOOGLE_PLAY_ONE_TIME_PURCHASE,
    LIFETIME_PURCHASE,
    EARNED_MILESTONE_REWARD
}

data class EntitlementGrant(
    val grantId: String,
    val sourceType: EntitlementSourceType,
    val tier: AccessTier,
    val isLifetime: Boolean = false,
    val startsAtMillis: Long = 0L,
    val expiresAtMillis: Long? = null,
    val verificationProofId: String? = null,
    val grantedEdition: AppEdition? = null
)

@Serializable
data class TemporaryEditionPassState(
    val rewardId: String,
    val grantedEdition: AppEdition,
    val priorEdition: AppEdition,
    val activatedAtMillis: Long,
    val expiresAtMillis: Long,
    val priorEditionIsRestorable: Boolean = true
) {
    fun isActive(nowMillis: Long): Boolean =
        expiresAtMillis > activatedAtMillis &&
            nowMillis >= activatedAtMillis &&
            nowMillis < expiresAtMillis

    fun isExpired(nowMillis: Long): Boolean =
        expiresAtMillis <= activatedAtMillis || nowMillis >= expiresAtMillis

    fun remainingMillis(nowMillis: Long): Long =
        if (!isActive(nowMillis)) 0L else (expiresAtMillis - nowMillis).coerceAtLeast(0L)
}

/**
 * Read-only billing entitlement input for future Google Play Billing integration.
 * Earned rewards never mutate or extend Play billing dates.
 */
data class PlayBillingEntitlementSnapshot(
    val activeBillingGrants: List<EntitlementGrant> = emptyList(),
    val isBillingAuthoritative: Boolean = false
)

data class EntitlementState(
    val effectiveTier: AccessTier = AccessTier.FREE,
    val isLifetime: Boolean = false,
    val adsEnabled: Boolean = true,
    val maxActiveTasks: Int? = null, // null when unlimited or restrictions not enforced
    val configuredFreeTaskLimit: Int = 6,
    val unlockedSpecialEditionsLimit: Int = Int.MAX_VALUE, // unrestricted while enforceThemeLocks == false
    val enforceTaskLimits: Boolean = false,
    val enforceThemeLocks: Boolean = false,
    val enforceWidgetCustomizationLock: Boolean = false,
    val canCustomizeWidgets: Boolean = true,
    val activeGrants: List<EntitlementGrant> = emptyList(),
    val activeTemporaryRewardId: String? = null,
    val activeTemporaryRewardExpiresAtMillis: Long? = null,
    val hasTrustedEntitlementAuthority: Boolean = false,
    val temporaryUnlockedEditions: Set<AppEdition> = emptySet(),
    val activeTemporaryEditionPass: TemporaryEditionPassState? = null
) {
    fun isEditionAccessible(edition: AppEdition): Boolean {
        if (!enforceThemeLocks || edition == AppEdition.CLASSIC) return true
        if (effectiveTier == AccessTier.FULL_PREMIUM) return true
        if (edition in temporaryUnlockedEditions) return true
        val requiredSlot = when (edition) {
            AppEdition.CLASSIC -> 0
            AppEdition.VERTEX -> 1
            AppEdition.NEON -> 2
            AppEdition.LUMINA -> 3
            AppEdition.MOCHI -> 4
            AppEdition.AURA -> 5
        }
        return unlockedSpecialEditionsLimit >= requiredSlot
    }

    fun hasEquivalentEditionAccess(edition: AppEdition): Boolean {
        if (edition == AppEdition.CLASSIC) return true
        if (effectiveTier == AccessTier.FULL_PREMIUM) return true
        if (edition in temporaryUnlockedEditions) return true
        return false
    }
}

/**
 * Security boundary separating persisted local reward records from trusted runtime
 * Premium authorization. Production code must never authorize Premium from editable
 * local preferences or unverified database rows.
 */
interface EntitlementAuthority {
    val isTrustedAuthorityAvailable: Boolean

    fun authorizeBillingGrant(
        grant: EntitlementGrant,
        nowMillis: Long
    ): EntitlementGrant?

    fun authorizeTemporaryRewardGrant(
        record: RewardRecordEntity,
        nowMillis: Long
    ): EntitlementGrant?
}

/**
 * Production authority: until Google Play Billing and/or a backend verification authority
 * are integrated, local unverified preferences/DB rows cannot unlock production Premium.
 */
object ProductionEntitlementAuthority : EntitlementAuthority {
    override val isTrustedAuthorityAvailable: Boolean = false

    override fun authorizeBillingGrant(
        grant: EntitlementGrant,
        nowMillis: Long
    ): EntitlementGrant? = null

    override fun authorizeTemporaryRewardGrant(
        record: RewardRecordEntity,
        nowMillis: Long
    ): EntitlementGrant? = null
}

object EntitlementResolver {

    const val MILLIS_PER_HOUR: Long = 3_600_000L
    const val MILLIS_PER_DAY: Long = 86_400_000L
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeEditionPass(pass: TemporaryEditionPassState?): String =
        if (pass == null) "" else json.encodeToString(pass)

    fun decodeEditionPass(raw: String): TemporaryEditionPassState? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<TemporaryEditionPassState>(raw) }.getOrNull()
    }

    fun isTemporaryRewardRecordActive(
        record: RewardRecordEntity,
        nowMillis: Long
    ): Boolean {
        if (record.rewardType != RewardType.TEMPORARY_PREMIUM &&
            record.rewardType != RewardType.TEMPORARY_EDITION
        ) return false
        if (record.status != RewardLifecycleStatus.ACTIVE) return false
        if (record.verificationStatus != RewardVerificationStatus.TRUSTED_VERIFIED) return false
        if (record.verificationProofId.isNullOrBlank()) return false
        val activated = record.activatedAtMillis ?: return false
        val expires = record.expiresAtMillis ?: return false
        if (expires <= activated) return false
        // Device date manipulation safeguard: rolling clock before activation never grants free validity
        if (nowMillis < activated) return false
        return nowMillis < expires
    }

    fun isTemporaryRewardRecordExpired(
        record: RewardRecordEntity,
        nowMillis: Long
    ): Boolean {
        if (record.rewardType != RewardType.TEMPORARY_PREMIUM &&
            record.rewardType != RewardType.TEMPORARY_EDITION
        ) return false
        if (record.status == RewardLifecycleStatus.EXPIRED) return true
        if (record.status != RewardLifecycleStatus.ACTIVE) return false
        val activated = record.activatedAtMillis ?: return true
        val expires = record.expiresAtMillis ?: return true
        if (expires <= activated) return true
        return nowMillis >= expires
    }

    fun resolve(
        rewardRecords: List<RewardRecordEntity>,
        billingSnapshot: PlayBillingEntitlementSnapshot = PlayBillingEntitlementSnapshot(),
        featureConfig: EntitlementFeatureConfig = EntitlementFeatureConfig(),
        authority: EntitlementAuthority = ProductionEntitlementAuthority,
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        localEditionPass: TemporaryEditionPassState? = null
    ): EntitlementState {
        val authorizedGrants = mutableListOf<EntitlementGrant>()

        if (billingSnapshot.isBillingAuthoritative) {
            billingSnapshot.activeBillingGrants.forEach { billingGrant ->
                val valid = authority.authorizeBillingGrant(billingGrant, nowMillis) ?: return@forEach
                val notExpired = valid.isLifetime || valid.expiresAtMillis == null || nowMillis < valid.expiresAtMillis
                if (notExpired && nowMillis >= valid.startsAtMillis) {
                    authorizedGrants += valid
                }
            }
        }

        var activeTempRewardId: String? = null
        var activeTempExpiry: Long? = null
        val temporaryUnlockedEditions = linkedSetOf<AppEdition>()
        rewardRecords.forEach { record ->
            if (isTemporaryRewardRecordActive(record, nowMillis)) {
                val authorized = authority.authorizeTemporaryRewardGrant(record, nowMillis)
                if (authorized != null) {
                    if (record.rewardType == RewardType.TEMPORARY_EDITION) {
                        val edition = authorized.grantedEdition ?: RewardRegistry.findById(record.rewardId)?.grantedEdition
                        if (edition != null) {
                            temporaryUnlockedEditions += edition
                        }
                    } else {
                        authorizedGrants += authorized
                    }
                    if (activeTempExpiry == null || (authorized.expiresAtMillis ?: 0L) > activeTempExpiry!!) {
                        activeTempRewardId = record.rewardId
                        activeTempExpiry = authorized.expiresAtMillis
                    }
                }
            }
        }

        val activeLocalPass = localEditionPass?.takeIf { it.isActive(nowMillis) }
        if (activeLocalPass != null && !featureConfig.enforceThemeLocks) {
            // In pre-billing local mode (enforceThemeLocks == false), the local Edition Discovery Pass
            // tracks the active 24h edition trial cleanly without elevating AccessTier or disabling ads.
            temporaryUnlockedEditions += activeLocalPass.grantedEdition
            if (activeTempRewardId == null) {
                activeTempRewardId = activeLocalPass.rewardId
                activeTempExpiry = activeLocalPass.expiresAtMillis
            }
        }

        val isLifetime = authorizedGrants.any { it.isLifetime && it.tier == AccessTier.FULL_PREMIUM } ||
            authorizedGrants.any { it.isLifetime && it.tier == AccessTier.PREMIUM_LITE }

        val effectiveTier = when {
            authorizedGrants.any { it.tier == AccessTier.FULL_PREMIUM } -> AccessTier.FULL_PREMIUM
            authorizedGrants.any { it.tier == AccessTier.PREMIUM_LITE } -> AccessTier.PREMIUM_LITE
            else -> AccessTier.FREE
        }

        val adsEnabled = when (effectiveTier) {
            AccessTier.FREE -> true
            AccessTier.PREMIUM_LITE -> true
            AccessTier.FULL_PREMIUM -> false
        }

        val maxActiveTasks = when {
            !featureConfig.enforceTaskLimits -> null
            effectiveTier == AccessTier.FREE -> featureConfig.freeMaxActiveTasks
            else -> null
        }

        val specialEditionsLimit = when {
            !featureConfig.enforceThemeLocks -> Int.MAX_VALUE
            effectiveTier == AccessTier.FREE -> 0
            effectiveTier == AccessTier.PREMIUM_LITE -> featureConfig.premiumLiteSpecialEditionsCount
            effectiveTier == AccessTier.FULL_PREMIUM -> Int.MAX_VALUE
            else -> 0
        }

        val canCustomizeWidgets = !featureConfig.enforceWidgetCustomizationLock ||
            effectiveTier != AccessTier.FREE

        return EntitlementState(
            effectiveTier = effectiveTier,
            isLifetime = isLifetime,
            adsEnabled = adsEnabled,
            maxActiveTasks = maxActiveTasks,
            configuredFreeTaskLimit = featureConfig.freeMaxActiveTasks,
            unlockedSpecialEditionsLimit = specialEditionsLimit,
            enforceTaskLimits = featureConfig.enforceTaskLimits,
            enforceThemeLocks = featureConfig.enforceThemeLocks,
            enforceWidgetCustomizationLock = featureConfig.enforceWidgetCustomizationLock,
            canCustomizeWidgets = canCustomizeWidgets,
            activeGrants = authorizedGrants,
            activeTemporaryRewardId = activeTempRewardId,
            activeTemporaryRewardExpiresAtMillis = activeTempExpiry,
            hasTrustedEntitlementAuthority = authority.isTrustedAuthorityAvailable,
            temporaryUnlockedEditions = temporaryUnlockedEditions,
            activeTemporaryEditionPass = activeLocalPass
        )
    }

    /**
     * Checks whether activating a temporary Premium reward would overlap with an already-active
     * equivalent or higher entitlement, preventing silent duration waste.
     */
    fun shouldPreserveUnactivatedReward(
        rewardTier: AccessTier?,
        activeEntitlementState: EntitlementState,
        grantedEdition: AppEdition? = null
    ): Boolean {
        if (grantedEdition != null) {
            if (activeEntitlementState.activeTemporaryEditionPass != null) return true
            if (grantedEdition in activeEntitlementState.temporaryUnlockedEditions) return true
            if (activeEntitlementState.enforceThemeLocks &&
                activeEntitlementState.hasEquivalentEditionAccess(grantedEdition)
            ) return true
            return false
        }
        if (rewardTier == null) return false
        if (activeEntitlementState.isLifetime) return true
        return activeEntitlementState.effectiveTier.isAtLeast(rewardTier)
    }
}
