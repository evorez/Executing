package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.model.AccessTier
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
    val durationDays: Int = 0,
    val autoUnlock: Boolean = true,
    val relatedRank: DisciplineRank? = null
)

/**
 * Centralized official milestone reward registry.
 * Exact Phase 03 milestones and durations — immutable across the app.
 */
object RewardRegistry {

    const val REWARD_7D_INITIATE_BADGE = "reward_7d_initiate_badge"
    const val REWARD_30D_DISCIPLINED_BADGE = "reward_30d_disciplined_badge"
    const val REWARD_30D_FULL_PREMIUM = "reward_30d_full_premium"
    const val REWARD_60D_VANGUARD_BADGE = "reward_60d_vanguard_badge"
    const val REWARD_90D_ELITE_BADGE = "reward_90d_elite_badge"
    const val REWARD_120D_ASCENDANT_BADGE = "reward_120d_ascendant_badge"
    const val REWARD_120D_PREMIUM_LITE = "reward_120d_premium_lite"
    const val REWARD_180D_SOVEREIGN_BADGE = "reward_180d_sovereign_badge"
    const val REWARD_180D_FULL_PREMIUM = "reward_180d_full_premium"
    const val REWARD_240D_IMMORTAL_BADGE = "reward_240d_immortal_badge"
    const val REWARD_365D_EXECUTOR_BADGE = "reward_365d_executor_badge"
    const val REWARD_365D_FULL_PREMIUM = "reward_365d_full_premium"
    const val REWARD_365D_MAX_AURA_COSMETIC = "reward_365d_max_aura_cosmetic"

    val ALL_REWARDS: List<MilestoneRewardDefinition> = listOf(
        // 7D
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
        // 30D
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
            relatedRank = DisciplineRank.DISCIPLINED
        ),
        // 60D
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
        // 90D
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
        // 120D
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
            relatedRank = DisciplineRank.ASCENDANT
        ),
        // 180D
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
            relatedRank = DisciplineRank.SOVEREIGN
        ),
        // 240D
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
        // 365D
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
            relatedRank = DisciplineRank.THE_EXECUTOR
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
    val claimableRewardsCount: Int = 0,
    val preservedEarnedCount: Int = 0,
    val pendingVerificationCount: Int = 0,
    val activeTemporaryReward: ResolvedRewardItem? = null
)

object RewardsEngine {

    /**
     * Reconciles persisted [RewardRecordEntity] rows against current genuine ranking unlocks,
     * active entitlement state, consumed-claim anti-replay set, and current timestamp.
     *
     * Rules enforced:
     * - Badges and the Max Aura Holder cosmetic auto-unlock to COMPLETED on milestone earn.
     * - Temporary Premium rewards become CLAIMABLE (or EARNED/preserved if equivalent/higher tier active).
     * - Earned but unclaimed rewards never expire.
     * - Normal streak breaks never revoke legitimately earned rewards (via Phase 02 permanent rank retention).
     * - Invalid data corrections that revoke a rank also revoke unverified/unclaimed rewards for that rank.
     * - ACTIVE temporary Premium expires to EXPIRED at expiresAtMillis without deleting user data.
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
                // TEMPORARY_PREMIUM reward lifecycle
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
                        val hasTrustedProof = prev.verificationStatus == RewardVerificationStatus.TRUSTED_VERIFIED &&
                            !prev.verificationProofId.isNullOrBlank()
                        val activated = prev.activatedAtMillis
                        val expires = prev.expiresAtMillis
                        when {
                            !hasTrustedProof || activated == null || expires == null || expires <= activated -> {
                                // Reject invalid / tampered unverified local ACTIVE record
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
                            // Milestone was invalidated by completion correction while pending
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
                                // Anti-replay protection: backup restore cannot revert a consumed reward to CLAIMABLE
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
                                    activeEntitlementState = entitlementState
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
                updatedAtMillis = nowMillis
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

        val claimableCount = items.count { it.record.status == RewardLifecycleStatus.CLAIMABLE }
        val preservedCount = items.count { it.record.status == RewardLifecycleStatus.EARNED }
        val pendingCount = items.count { it.record.status == RewardLifecycleStatus.PENDING_VERIFICATION }
        val activeTemp = items.firstOrNull {
            it.definition.rewardType == RewardType.TEMPORARY_PREMIUM &&
                it.record.status == RewardLifecycleStatus.ACTIVE
        }

        return RewardsEngineSnapshot(
            items = items,
            unlockedBadgeRanks = unlockedBadges,
            hasMaxAuraHolderCosmetic = hasMaxAura,
            claimableRewardsCount = claimableCount,
            preservedEarnedCount = preservedCount,
            pendingVerificationCount = pendingCount,
            activeTemporaryReward = activeTemp
        )
    }
}
