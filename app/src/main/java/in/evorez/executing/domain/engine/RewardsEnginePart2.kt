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
