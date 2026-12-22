package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.CosmeticCategory
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import java.time.LocalDate
import java.time.ZoneOffset

data class MilestoneRewardDefinition(
    val rewardId: String,
    val milestoneId: String,
    val requiredDays: Int,
    val title: String,
    val description: String,
    val rewardType: RewardType,
    val entitlementTier: AccessTier? = null,
    val grantedEdition: AppEdition? = null,
    val durationDays: Int = 0,
    val durationHours: Int = durationDays * 24,
    val autoUnlock: Boolean = true,
    val relatedRank: DisciplineRank? = null,
    val cosmeticId: String? = null,
    val alternativeCosmeticId: String? = null
) {
    fun effectiveDurationMillis(): Long = when {
        durationHours > 0 -> durationHours.toLong() * EntitlementResolver.MILLIS_PER_HOUR
        durationDays > 0 -> durationDays.toLong() * EntitlementResolver.MILLIS_PER_DAY
        else -> 0L
    }
}

data class AlternativeCosmeticDefinition(
    val cosmeticId: String,
    val title: String,
    val description: String,
    val category: CosmeticCategory,
    val previewColorHex: Long,
    val secondaryColorHex: Long = previewColorHex,
    val bossEnvironmentId: String? = null
)

/**
 * Strictly cosmetic rewards offered as meaningful alternatives when a user already
 * has equivalent edition/premium access or chooses a cosmetic instead.
 * Zero cash value, zero XP multipliers, zero streak/rank advantage.
 */
object AlternativeRewardCatalog {
    const val COS_FRAME_INITIATE_TITANIUM = "cos_frame_initiate_titanium"
    const val COS_EFFECT_AMBER_SPARK = "cos_effect_amber_spark"
    const val COS_FRAME_VANGUARD_SAPPHIRE = "cos_frame_vanguard_sapphire"
    const val COS_EFFECT_IMPERIAL_BURST = "cos_effect_imperial_burst"
    const val COS_ENV_COSMIC_ABYSS = "cos_env_cosmic_abyss"
    const val COS_FRAME_SOVEREIGN_ROYAL = "cos_frame_sovereign_royal"
    const val COS_ACCENT_IMMORTAL_EMERALD = "cos_accent_immortal_emerald"
    const val COS_ENV_GOLDEN_SANCTUARY = "cos_env_golden_sanctuary"

    val ALL_COSMETICS: List<AlternativeCosmeticDefinition> = listOf(
        AlternativeCosmeticDefinition(
            cosmeticId = COS_FRAME_INITIATE_TITANIUM,
            title = "Initiate Titanium Frame",
            description = "Brushed steel-and-ice border for your equipped Rank badge.",
            category = CosmeticCategory.PROFILE_FRAME,
            previewColorHex = 0xFFCBD5E1,
            secondaryColorHex = 0xFF38BDF8
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_EFFECT_AMBER_SPARK,
            title = "Disciplined Amber Spark",
            description = "Warm copper & amber completion shimmer when finishing daily tasks.",
            category = CosmeticCategory.COMPLETION_EFFECT,
            previewColorHex = 0xFFF59E0B,
            secondaryColorHex = 0xFFFDE68A
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_FRAME_VANGUARD_SAPPHIRE,
            title = "Vanguard Sapphire Border",
            description = "Electric sapphire double-bevel frame for your Rank crest.",
            category = CosmeticCategory.PROFILE_FRAME,
            previewColorHex = 0xFF38BDF8,
            secondaryColorHex = 0xFF1E3A8A
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_EFFECT_IMPERIAL_BURST,
            title = "Imperial Gold Surge",
            description = "Crisp golden starburst completion treatment.",
            category = CosmeticCategory.COMPLETION_EFFECT,
            previewColorHex = 0xFFFBBF24,
            secondaryColorHex = 0xFFFEF08A
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_ENV_COSMIC_ABYSS,
            title = "Cosmic Abyss Arena",
            description = "Unlockable deep-space nebula backdrop for Weekly Boss Battles.",
            category = CosmeticCategory.BOSS_ENVIRONMENT,
            previewColorHex = 0xFF8B5CF6,
            secondaryColorHex = 0xFF312E81,
            bossEnvironmentId = "cosmic_abyss"
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_FRAME_SOVEREIGN_ROYAL,
            title = "Sovereign Royal Crest Frame",
            description = "Platinum & royal sapphire ceremonial frame for your profile badge.",
            category = CosmeticCategory.PROFILE_FRAME,
            previewColorHex = 0xFF3B82F6,
            secondaryColorHex = 0xFFFBBF24
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_ACCENT_IMMORTAL_EMERALD,
            title = "Immortal Emerald Halo",
            description = "Luminous emerald edge highlight on rank badges and Flex cards.",
            category = CosmeticCategory.ACCENT_PALETTE,
            previewColorHex = 0xFF10B981,
            secondaryColorHex = 0xFFA7F3D0
        ),
        AlternativeCosmeticDefinition(
            cosmeticId = COS_ENV_GOLDEN_SANCTUARY,
            title = "Golden Sanctuary Arena",
            description = "Radiant temple skyline backdrop for Weekly Boss Battles.",
            category = CosmeticCategory.BOSS_ENVIRONMENT,
            previewColorHex = 0xFFF59E0B,
            secondaryColorHex = 0xFF450A0A,
            bossEnvironmentId = "golden_sanctuary"
        )
    )

    private val byId = ALL_COSMETICS.associateBy { it.cosmeticId }
    fun findById(cosmeticId: String?): AlternativeCosmeticDefinition? = cosmeticId?.let { byId[it] }
}

/**
 * Centralized, configurable Rank 1-8 milestone reward catalog.
 * Preserves all Phase 03 badges & temporary Premium passes while completing
 * Rank 1 (24h Lumina) through Rank 8 edition passes, cosmetics, and alternatives.
 */
object RewardRegistry {

    const val REWARD_7D_INITIATE_BADGE = "reward_7d_initiate_badge"
    const val REWARD_7D_LUMINA_24H = "reward_7d_lumina_24h"
    const val REWARD_30D_DISCIPLINED_BADGE = "reward_30d_disciplined_badge"
    const val REWARD_30D_FULL_PREMIUM = "reward_30d_full_premium"
    const val REWARD_60D_VANGUARD_BADGE = "reward_60d_vanguard_badge"
    const val REWARD_60D_EDITION_PASS = "reward_60d_edition_pass"
    const val REWARD_90D_ELITE_BADGE = "reward_90d_elite_badge"
    const val REWARD_90D_EDITION_PASS = "reward_90d_edition_pass"
    const val REWARD_120D_ASCENDANT_BADGE = "reward_120d_ascendant_badge"
    const val REWARD_120D_PREMIUM_LITE = "reward_120d_premium_lite"
    const val REWARD_180D_SOVEREIGN_BADGE = "reward_180d_sovereign_badge"
    const val REWARD_180D_FULL_PREMIUM = "reward_180d_full_premium"
    const val REWARD_180D_SOVEREIGN_FRAME = "reward_180d_sovereign_frame"
    const val REWARD_240D_IMMORTAL_BADGE = "reward_240d_immortal_badge"
    const val REWARD_240D_EDITION_PASS = "reward_240d_edition_pass"
    const val REWARD_365D_EXECUTOR_BADGE = "reward_365d_executor_badge"
    const val REWARD_365D_FULL_PREMIUM = "reward_365d_full_premium"
    const val REWARD_365D_MAX_AURA_COSMETIC = "reward_365d_max_aura_cosmetic"

    val ALL_REWARDS: List<MilestoneRewardDefinition> = listOf(
        // 7D — Rank I Initiate
        MilestoneRewardDefinition(
            rewardId = REWARD_7D_INITIATE_BADGE,
            milestoneId = DisciplineRank.INITIATE.id,
            requiredDays = 7,
            title = "Initiate Badge",
            description = "Minimal Steel Shield badge unlocked for 7 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.INITIATE
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_7D_LUMINA_24H,
            milestoneId = DisciplineRank.INITIATE.id,
            requiredDays = 7,
            title = "24 hours of Lumina",
            description = "Try Lumina Edition for 24 hours without losing your saved theme preferences.",
            rewardType = RewardType.TEMPORARY_EDITION,
            entitlementTier = AccessTier.PREMIUM_LITE,
            grantedEdition = AppEdition.LUMINA,
            durationDays = 1,
            durationHours = 24,
            autoUnlock = false,
            relatedRank = DisciplineRank.INITIATE,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_FRAME_INITIATE_TITANIUM
        ),
        // 30D — Rank II Disciplined
        MilestoneRewardDefinition(
            rewardId = REWARD_30D_DISCIPLINED_BADGE,
            milestoneId = DisciplineRank.DISCIPLINED.id,
            requiredDays = 30,
            title = "Disciplined Badge",
            description = "Bronze Insignia badge unlocked for 30 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.DISCIPLINED
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_30D_FULL_PREMIUM,
            milestoneId = DisciplineRank.DISCIPLINED.id,
            requiredDays = 30,
            title = "7 Days Full Premium",
            description = "Manually activatable 7-day Full Premium pass.",
            rewardType = RewardType.TEMPORARY_PREMIUM,
            entitlementTier = AccessTier.FULL_PREMIUM,
            durationDays = 7,
            autoUnlock = false,
            relatedRank = DisciplineRank.DISCIPLINED,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_EFFECT_AMBER_SPARK
        ),
        // 60D — Rank III Vanguard
        MilestoneRewardDefinition(
            rewardId = REWARD_60D_VANGUARD_BADGE,
            milestoneId = DisciplineRank.VANGUARD.id,
            requiredDays = 60,
            title = "Vanguard Badge",
            description = "Silver Crossed Blades badge unlocked for 60 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.VANGUARD
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_60D_EDITION_PASS,
            milestoneId = DisciplineRank.VANGUARD.id,
            requiredDays = 60,
            title = "72 hours of Neon",
            description = "Temporary 3-day Neon Edition pass or Vanguard Sapphire Border cosmetic.",
            rewardType = RewardType.TEMPORARY_EDITION,
            entitlementTier = AccessTier.PREMIUM_LITE,
            grantedEdition = AppEdition.NEON,
            durationDays = 3,
            durationHours = 72,
            autoUnlock = false,
            relatedRank = DisciplineRank.VANGUARD,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_FRAME_VANGUARD_SAPPHIRE
        ),
        // 90D — Rank IV Elite
        MilestoneRewardDefinition(
            rewardId = REWARD_90D_ELITE_BADGE,
            milestoneId = DisciplineRank.ELITE.id,
            requiredDays = 90,
            title = "Elite Badge",
            description = "Precision-crafted Golden Emblem badge unlocked for 90 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.ELITE
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_90D_EDITION_PASS,
            milestoneId = DisciplineRank.ELITE.id,
            requiredDays = 90,
            title = "5 Days of Mochi",
            description = "Temporary 5-day Mochi Edition pass or Imperial Gold Surge completion effect.",
            rewardType = RewardType.TEMPORARY_EDITION,
            entitlementTier = AccessTier.PREMIUM_LITE,
            grantedEdition = AppEdition.MOCHI,
            durationDays = 5,
            durationHours = 120,
            autoUnlock = false,
            relatedRank = DisciplineRank.ELITE,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_EFFECT_IMPERIAL_BURST
        ),
        // 120D — Rank V Ascendant
        MilestoneRewardDefinition(
            rewardId = REWARD_120D_ASCENDANT_BADGE,
            milestoneId = DisciplineRank.ASCENDANT.id,
            requiredDays = 120,
            title = "Ascendant Badge",
            description = "Amethyst Crystal & Ascending Wings badge unlocked for 120 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.ASCENDANT
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_120D_PREMIUM_LITE,
            milestoneId = DisciplineRank.ASCENDANT.id,
            requiredDays = 120,
            title = "14 Days Premium Lite",
            description = "Manually activatable 14-day Premium Lite pass.",
            rewardType = RewardType.TEMPORARY_PREMIUM,
            entitlementTier = AccessTier.PREMIUM_LITE,
            durationDays = 14,
            autoUnlock = false,
            relatedRank = DisciplineRank.ASCENDANT,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_ENV_COSMIC_ABYSS
        ),
        // 180D — Rank VI Sovereign
        MilestoneRewardDefinition(
            rewardId = REWARD_180D_SOVEREIGN_BADGE,
            milestoneId = DisciplineRank.SOVEREIGN.id,
            requiredDays = 180,
            title = "Sovereign Badge",
            description = "Royal Sapphire & Platinum Crown badge unlocked for 180 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.SOVEREIGN
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_180D_FULL_PREMIUM,
            milestoneId = DisciplineRank.SOVEREIGN.id,
            requiredDays = 180,
            title = "14 Days Full Premium",
            description = "Manually activatable 14-day Full Premium pass.",
            rewardType = RewardType.TEMPORARY_PREMIUM,
            entitlementTier = AccessTier.FULL_PREMIUM,
            durationDays = 14,
            autoUnlock = false,
            relatedRank = DisciplineRank.SOVEREIGN,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_FRAME_SOVEREIGN_ROYAL
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_180D_SOVEREIGN_FRAME,
            milestoneId = DisciplineRank.SOVEREIGN.id,
            requiredDays = 180,
            title = "Sovereign Royal Frame",
            description = "Permanent Platinum & Sapphire profile crest frame unlocked at 180 genuine days.",
            rewardType = RewardType.PERMANENT_COSMETIC,
            autoUnlock = true,
            relatedRank = DisciplineRank.SOVEREIGN,
            cosmeticId = AlternativeRewardCatalog.COS_FRAME_SOVEREIGN_ROYAL
        ),
        // 240D — Rank VII Immortal
        MilestoneRewardDefinition(
            rewardId = REWARD_240D_IMMORTAL_BADGE,
            milestoneId = DisciplineRank.IMMORTAL.id,
            requiredDays = 240,
            title = "Immortal Badge",
            description = "Dark Titanium & Luminous Emerald Crest unlocked for 240 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.IMMORTAL
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_240D_EDITION_PASS,
            milestoneId = DisciplineRank.IMMORTAL.id,
            requiredDays = 240,
            title = "7 Days of Aura",
            description = "Temporary 7-day Aura Edition pass or Immortal Emerald Halo cosmetic.",
            rewardType = RewardType.TEMPORARY_EDITION,
            entitlementTier = AccessTier.FULL_PREMIUM,
            grantedEdition = AppEdition.AURA,
            durationDays = 7,
            durationHours = 168,
            autoUnlock = false,
            relatedRank = DisciplineRank.IMMORTAL,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_ACCENT_IMMORTAL_EMERALD
        ),
        // 365D — Rank VIII The Executor
        MilestoneRewardDefinition(
            rewardId = REWARD_365D_EXECUTOR_BADGE,
            milestoneId = DisciplineRank.THE_EXECUTOR.id,
            requiredDays = 365,
            title = "The Executor Badge",
            description = "Obsidian, Platinum & Golden Legendary Crest unlocked for 365 days of genuine execution.",
            rewardType = RewardType.BADGE,
            autoUnlock = true,
            relatedRank = DisciplineRank.THE_EXECUTOR
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_365D_FULL_PREMIUM,
            milestoneId = DisciplineRank.THE_EXECUTOR.id,
            requiredDays = 365,
            title = "30 Days Full Premium",
            description = "Manually activatable 30-day Full Premium pass.",
            rewardType = RewardType.TEMPORARY_PREMIUM,
            entitlementTier = AccessTier.FULL_PREMIUM,
            durationDays = 30,
            autoUnlock = false,
            relatedRank = DisciplineRank.THE_EXECUTOR,
            alternativeCosmeticId = AlternativeRewardCatalog.COS_ENV_GOLDEN_SANCTUARY
        ),
        MilestoneRewardDefinition(
            rewardId = REWARD_365D_MAX_AURA_COSMETIC,
            milestoneId = DisciplineRank.THE_EXECUTOR.id,
            requiredDays = 365,
            title = "Max Aura Holder",
            description = "Permanent exclusive obsidian-and-gold aura cosmetic for 365-day Executors.",
            rewardType = RewardType.PERMANENT_COSMETIC,
            autoUnlock = true,
            relatedRank = DisciplineRank.THE_EXECUTOR
        )
    )

    private val byRewardId: Map<String, MilestoneRewardDefinition> = ALL_REWARDS.associateBy { it.rewardId }

    fun findById(rewardId: String): MilestoneRewardDefinition? = byRewardId[rewardId]
    fun rewardsForMilestone(milestoneId: String): List<MilestoneRewardDefinition> =
        ALL_REWARDS.filter { it.milestoneId == milestoneId }

    fun durationMillisFor(
        definition: MilestoneRewardDefinition,
        durationHourOverrides: Map<String, Int> = emptyMap()
    ): Long {
        val overrideHours = durationHourOverrides[definition.rewardId]
        return if (overrideHours != null && overrideHours > 0) {
            overrideHours.toLong() * EntitlementResolver.MILLIS_PER_HOUR
        } else {
            definition.effectiveDurationMillis()
        }
    }
}

data class RewardClaimVerificationRequest(
    val rewardId: String,
    val milestoneId: String,
    val requestedTier: AccessTier,
    val durationDays: Int,
    val earnedAtMillis: Long,
    val requestedAtMillis: Long
)

sealed interface RewardClaimVerificationOutcome {
    data object PendingServerVerification : RewardClaimVerificationOutcome
    data class Verified(
        val verificationProofId: String,
        val verifiedAtMillis: Long
    ) : RewardClaimVerificationOutcome
    data class Rejected(val reason: String) : RewardClaimVerificationOutcome
}

/**
 * Server-authoritative reward verification boundary.
 * Local milestone evaluation may mark rewards EARNED/CLAIMABLE, but production
 * temporary Premium activation requires a trusted verification provider.
 */
interface RewardVerificationProvider {
    val isTrustedAuthorityAvailable: Boolean
    suspend fun verifyRewardClaim(request: RewardClaimVerificationRequest): RewardClaimVerificationOutcome
}

/**
 * Production verifier while backend verification is not yet connected:
 * keeps temporary Premium claims safely in PENDING_VERIFICATION without
 * granting unverified production Premium.
 */
object ProductionRewardVerificationProvider : RewardVerificationProvider {
    override val isTrustedAuthorityAvailable: Boolean = false

    override suspend fun verifyRewardClaim(
        request: RewardClaimVerificationRequest
    ): RewardClaimVerificationOutcome = RewardClaimVerificationOutcome.PendingServerVerification
}

sealed interface RewardClaimResult {
    data class Activated(val record: RewardRecordEntity) : RewardClaimResult
    data class ActivatedAlternative(
        val record: RewardRecordEntity,
        val cosmetic: AlternativeCosmeticDefinition
    ) : RewardClaimResult
    data class PendingVerification(val record: RewardRecordEntity) : RewardClaimResult
    data class AlreadyClaimed(val rewardId: String, val currentStatus: RewardLifecycleStatus) : RewardClaimResult
    data class NotEarned(val rewardId: String) : RewardClaimResult
    data class AutoUnlockedNotManuallyClaimable(val rewardId: String) : RewardClaimResult
    data class PreservedDueToActiveEntitlement(
        val rewardId: String,
        val activeTier: AccessTier
    ) : RewardClaimResult
    data class Rejected(val rewardId: String, val reason: String) : RewardClaimResult
}

data class ResolvedRewardItem(
    val definition: MilestoneRewardDefinition,
    val record: RewardRecordEntity
)

data class RewardsEngineSnapshot(
    val items: List<ResolvedRewardItem> = emptyList(),
    val unlockedBadgeRanks: List<DisciplineRank> = emptyList(),
    val hasMaxAuraHolderCosmetic: Boolean = false,
    val hasSovereignFrameCosmetic: Boolean = false,
    val claimableRewardsCount: Int = 0,
    val preservedEarnedCount: Int = 0,
    val pendingVerificationCount: Int = 0,
    val claimedRewardsCount: Int = 0,
    val activeTemporaryReward: ResolvedRewardItem? = null,
    val activeTemporaryEditionReward: ResolvedRewardItem? = null
)

data class EditionPassExpiryResolution(
    val updatedPass: TemporaryEditionPassState?,
    val restoredEdition: AppEdition?,
    val expiredRewardId: String?
)

object TemporaryEditionPassEngine {
    fun activatePass(
        definition: MilestoneRewardDefinition,
        currentEdition: AppEdition,
        isPriorEditionEligible: Boolean = true,
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        durationHourOverrides: Map<String, Int> = emptyMap()
    ): TemporaryEditionPassState? {
        val targetEdition = definition.grantedEdition ?: return null
        val durationMs = RewardRegistry.durationMillisFor(definition, durationHourOverrides)
        if (durationMs <= 0L) return null
        val safePrior = if (isPriorEditionEligible && currentEdition != targetEdition) {
            currentEdition
        } else {
            AppEdition.CLASSIC
        }
        return TemporaryEditionPassState(
            rewardId = definition.rewardId,
            grantedEdition = targetEdition,
            priorEdition = safePrior,
            activatedAtMillis = nowMillis,
            expiresAtMillis = nowMillis + durationMs,
            priorEditionIsRestorable = true
        )
    }

    fun reconcileExpiry(
        pass: TemporaryEditionPassState?,
        currentEdition: AppEdition,
        lastManualEditionSelectMillis: Long,
        isPriorEditionEligible: (AppEdition) -> Boolean = { true },
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): EditionPassExpiryResolution {
        if (pass == null) return EditionPassExpiryResolution(null, null, null)
        if (!pass.isExpired(nowMillis)) return EditionPassExpiryResolution(pass, null, null)

        val userManuallySelectedLater = lastManualEditionSelectMillis > pass.activatedAtMillis
        val shouldRestore = pass.priorEditionIsRestorable &&
            !userManuallySelectedLater &&
            currentEdition == pass.grantedEdition &&
            isPriorEditionEligible(pass.priorEdition)

        val fallbackEdition = if (!userManuallySelectedLater &&
            currentEdition == pass.grantedEdition &&
            !isPriorEditionEligible(pass.priorEdition)
        ) {
            AppEdition.CLASSIC
        } else {
            null
        }

        return EditionPassExpiryResolution(
            updatedPass = null,
            restoredEdition = if (shouldRestore) pass.priorEdition else fallbackEdition,
            expiredRewardId = pass.rewardId
        )
    }
}

object RewardsEngine {

    /**
     * Reconciles persisted [RewardRecordEntity] rows against current genuine ranking unlocks,
     * active entitlement state, consumed-claim anti-replay set, and current timestamp.
     *
     * Rules enforced:
     * - Badges and permanent cosmetics auto-unlock to COMPLETED on milestone earn.
     * - Temporary Premium & Temporary Edition passes become CLAIMABLE (or EARNED/preserved if overlapping).
     * - Earned but unclaimed rewards never expire.
     * - Normal streak breaks never revoke legitimately earned rewards (via Phase 02 permanent rank retention).
     * - Invalid data corrections that revoke a rank also revoke unverified/unclaimed rewards for that rank.
     * - ACTIVE passes expire to EXPIRED at expiresAtMillis without deleting user data.
     */
    fun reconcileRecords(
        existingRecords: List<RewardRecordEntity>,
        rankingState: DisciplineRankingState,
        entitlementState: EntitlementState,
        consumedRewardClaims: Set<String> = emptySet(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): List<RewardRecordEntity> {
        val existingById = existingRecords.associateBy { it.rewardId }
        val unlockedByRankId = rankingState.unlockedBadges.associateBy { it.rank.id }

        return RewardRegistry.ALL_REWARDS.map { def ->
            val prev = existingById[def.rewardId]
            val unlockedBadge = unlockedByRankId[def.milestoneId]
            val isMilestoneUnlocked = unlockedBadge != null
            val derivedEarnedAt = unlockedBadge?.let {
                if (it.unlockedAtEpochMs > 0L) it.unlockedAtEpochMs
                else runCatching {
                    LocalDate.parse(it.unlockDateIso).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
                }.getOrDefault(nowMillis)
            }

            if (def.autoUnlock) {
                if (isMilestoneUnlocked) {
                    val earnedTime = prev?.earnedAtMillis ?: derivedEarnedAt ?: nowMillis
                    val claimedTime = prev?.claimedAtMillis ?: earnedTime
                    val activatedTime = prev?.activatedAtMillis ?: earnedTime
                    RewardRecordEntity(
                        rewardId = def.rewardId,
                        milestoneId = def.milestoneId,
                        rewardType = def.rewardType,
                        entitlementTier = null,
                        durationDays = 0,
                        status = RewardLifecycleStatus.COMPLETED,
                        earnedAtMillis = earnedTime,
                        claimedAtMillis = claimedTime,
                        activatedAtMillis = activatedTime,
                        expiresAtMillis = null,
                        verificationStatus = RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED,
                        verificationProofId = prev?.verificationProofId,
                        updatedAtMillis = if (prev?.status == RewardLifecycleStatus.COMPLETED) prev.updatedAtMillis else nowMillis
                    )
                } else {
                    RewardRecordEntity(
                        rewardId = def.rewardId,
                        milestoneId = def.milestoneId,
                        rewardType = def.rewardType,
                        entitlementTier = null,
                        durationDays = 0,
                        status = RewardLifecycleStatus.LOCKED,
                        earnedAtMillis = null,
                        claimedAtMillis = null,
                        activatedAtMillis = null,
                        expiresAtMillis = null,
                        verificationStatus = RewardVerificationStatus.UNVERIFIED,
                        verificationProofId = null,
                        updatedAtMillis = if (prev?.status == RewardLifecycleStatus.LOCKED) prev.updatedAtMillis else nowMillis
                    )
                }
            } else {
                // TEMPORARY_PREMIUM / TEMPORARY_EDITION reward lifecycle
                val isEditionPass = def.rewardType == RewardType.TEMPORARY_EDITION
                val isAlreadyConsumed = def.rewardId in consumedRewardClaims ||
                    prev?.claimedAtMillis != null ||
                    prev?.status in setOf(
                        RewardLifecycleStatus.PENDING_VERIFICATION,
                        RewardLifecycleStatus.ACTIVE,
                        RewardLifecycleStatus.EXPIRED,
                        RewardLifecycleStatus.COMPLETED
                    )

                when (prev?.status) {
                    RewardLifecycleStatus.ACTIVE -> {
                        val hasValidVerification = if (isEditionPass) {
                            prev.verificationStatus in setOf(
                                RewardVerificationStatus.TRUSTED_VERIFIED,
                                RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED
                            )
                        } else {
                            prev.verificationStatus == RewardVerificationStatus.TRUSTED_VERIFIED &&
                                !prev.verificationProofId.isNullOrBlank()
                        }
                        val activated = prev.activatedAtMillis
                        val expires = prev.expiresAtMillis
                        when {
                            !hasValidVerification || activated == null || expires == null || expires <= activated -> {
                                prev.copy(
                                    status = RewardLifecycleStatus.PENDING_VERIFICATION,
                                    activatedAtMillis = null,
                                    expiresAtMillis = null,
                                    verificationStatus = RewardVerificationStatus.REJECTED,
                                    verificationProofId = null,
                                    updatedAtMillis = nowMillis
                                )
                            }
                            nowMillis >= expires -> {
                                prev.copy(
                                    status = RewardLifecycleStatus.EXPIRED,
                                    updatedAtMillis = nowMillis
                                )
                            }
                            else -> prev
                        }
                    }

                    RewardLifecycleStatus.EXPIRED,
                    RewardLifecycleStatus.COMPLETED -> prev

                    RewardLifecycleStatus.PENDING_VERIFICATION -> {
                        if (!isMilestoneUnlocked && prev.verificationStatus != RewardVerificationStatus.TRUSTED_VERIFIED) {
                            prev.copy(
                                status = RewardLifecycleStatus.LOCKED,
                                earnedAtMillis = null,
                                verificationStatus = RewardVerificationStatus.REJECTED,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            prev
                        }
                    }

                    else -> {
                        when {
                            isAlreadyConsumed -> {
                                RewardRecordEntity(
                                    rewardId = def.rewardId,
                                    milestoneId = def.milestoneId,
                                    rewardType = def.rewardType,
                                    entitlementTier = def.entitlementTier,
                                    durationDays = def.durationDays,
                                    status = RewardLifecycleStatus.EXPIRED,
                                    earnedAtMillis = prev?.earnedAtMillis ?: derivedEarnedAt,
                                    claimedAtMillis = prev?.claimedAtMillis ?: nowMillis,
                                    activatedAtMillis = prev?.activatedAtMillis,
                                    expiresAtMillis = prev?.expiresAtMillis,
                                    verificationStatus = prev?.verificationStatus ?: RewardVerificationStatus.REJECTED,
                                    verificationProofId = prev?.verificationProofId,
                                    updatedAtMillis = nowMillis
                                )
                            }
                            isMilestoneUnlocked -> {
                                val earnedTime = prev?.earnedAtMillis ?: derivedEarnedAt ?: nowMillis
                                val shouldPreserve = EntitlementResolver.shouldPreserveUnactivatedReward(
                                    rewardTier = def.entitlementTier,
                                    activeEntitlementState = entitlementState,
                                    grantedEdition = def.grantedEdition
                                )
                                val nextStatus = if (shouldPreserve) {
                                    RewardLifecycleStatus.EARNED
                                } else {
                                    RewardLifecycleStatus.CLAIMABLE
                                }
                                RewardRecordEntity(
                                    rewardId = def.rewardId,
                                    milestoneId = def.milestoneId,
                                    rewardType = def.rewardType,
                                    entitlementTier = def.entitlementTier,
                                    durationDays = def.durationDays,
                                    status = nextStatus,
                                    earnedAtMillis = earnedTime,
                                    claimedAtMillis = null,
                                    activatedAtMillis = null,
                                    expiresAtMillis = null, // Earned but unclaimed rewards never expire
                                    verificationStatus = RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED,
                                    verificationProofId = null,
                                    updatedAtMillis = if (prev?.status == nextStatus && prev.earnedAtMillis == earnedTime) {
                                        prev.updatedAtMillis
                                    } else {
                                        nowMillis
                                    }
                                )
                            }
                            else -> {
                                RewardRecordEntity(
                                    rewardId = def.rewardId,
                                    milestoneId = def.milestoneId,
                                    rewardType = def.rewardType,
                                    entitlementTier = def.entitlementTier,
                                    durationDays = def.durationDays,
                                    status = RewardLifecycleStatus.LOCKED,
                                    earnedAtMillis = null,
                                    claimedAtMillis = null,
                                    activatedAtMillis = null,
                                    expiresAtMillis = null,
                                    verificationStatus = RewardVerificationStatus.UNVERIFIED,
                                    verificationProofId = null,
                                    updatedAtMillis = if (prev?.status == RewardLifecycleStatus.LOCKED) prev.updatedAtMillis else nowMillis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun buildSnapshot(
        records: List<RewardRecordEntity>,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): RewardsEngineSnapshot {
        val byId = records.associateBy { it.rewardId }
        val items = RewardRegistry.ALL_REWARDS.map { def ->
            val rec = byId[def.rewardId] ?: RewardRecordEntity(
                rewardId = def.rewardId,
                milestoneId = def.milestoneId,
                rewardType = def.rewardType,
                entitlementTier = def.entitlementTier,
                durationDays = def.durationDays,
                status = RewardLifecycleStatus.LOCKED,
                updatedAtMillis = 0L
            )
            ResolvedRewardItem(def, rec)
        }

        val unlockedBadges = items.mapNotNull { item ->
            if (item.definition.rewardType == RewardType.BADGE &&
                item.record.status == RewardLifecycleStatus.COMPLETED
            ) {
                item.definition.relatedRank
            } else {
                null
            }
        }

        val hasMaxAura = items.any {
            it.definition.rewardId == RewardRegistry.REWARD_365D_MAX_AURA_COSMETIC &&
                it.record.status == RewardLifecycleStatus.COMPLETED
        }
        val hasSovereignFrame = items.any {
            it.definition.rewardId == RewardRegistry.REWARD_180D_SOVEREIGN_FRAME &&
                it.record.status == RewardLifecycleStatus.COMPLETED
        }

        val claimableCount = items.count { it.record.status == RewardLifecycleStatus.CLAIMABLE }
        val preservedCount = items.count { it.record.status == RewardLifecycleStatus.EARNED }
        val pendingCount = items.count { it.record.status == RewardLifecycleStatus.PENDING_VERIFICATION }
        val claimedCount = items.count {
            it.record.status in setOf(
                RewardLifecycleStatus.COMPLETED,
                RewardLifecycleStatus.EXPIRED,
                RewardLifecycleStatus.ACTIVE
            )
        }
        val activeTemp = items.firstOrNull {
            it.definition.rewardType == RewardType.TEMPORARY_PREMIUM &&
                it.record.status == RewardLifecycleStatus.ACTIVE
        }
        val activeEdition = items.firstOrNull {
            it.definition.rewardType == RewardType.TEMPORARY_EDITION &&
                it.record.status == RewardLifecycleStatus.ACTIVE
        }

        return RewardsEngineSnapshot(
            items = items,
            unlockedBadgeRanks = unlockedBadges,
            hasMaxAuraHolderCosmetic = hasMaxAura,
            hasSovereignFrameCosmetic = hasSovereignFrame,
            claimableRewardsCount = claimableCount,
            preservedEarnedCount = preservedCount,
            pendingVerificationCount = pendingCount,
            claimedRewardsCount = claimedCount,
            activeTemporaryReward = activeTemp,
            activeTemporaryEditionReward = activeEdition
        )
    }
}
