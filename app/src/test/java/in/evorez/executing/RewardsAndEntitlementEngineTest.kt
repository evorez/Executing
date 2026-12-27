package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardClaimVerificationOutcome
import `in`.evorez.executing.domain.engine.RewardClaimVerificationRequest
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class RewardsAndEntitlementEngineTest {

    private class MutableTestClock(
        var currentDate: LocalDate = LocalDate.of(2026, 12, 11),
        var currentMillis: Long = currentDate.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    ) : ExecutingClock {
        override fun today(): LocalDate = currentDate
        override fun nowMillis(): Long = currentMillis
        override fun zoneId(): ZoneId = ZoneOffset.UTC
        fun advanceDays(days: Long) {
            currentDate = currentDate.plusDays(days)
            currentMillis += days * EntitlementResolver.MILLIS_PER_DAY
        }
        fun rewindDays(days: Long) {
            currentDate = currentDate.minusDays(days)
            currentMillis -= days * EntitlementResolver.MILLIS_PER_DAY
        }
    }

    /**
     * Isolated test-only verification fixture. Production uses ProductionRewardVerificationProvider.
     */
    private class TestTrustedRewardVerificationProvider(
        private val clock: MutableTestClock,
        private val shouldReject: Boolean = false
    ) : RewardVerificationProvider {
        override val isTrustedAuthorityAvailable: Boolean = true
        var verificationCalls: Int = 0
            private set

        override suspend fun verifyRewardClaim(
            request: RewardClaimVerificationRequest
        ): RewardClaimVerificationOutcome {
            verificationCalls++
            return if (shouldReject) {
                RewardClaimVerificationOutcome.Rejected("Test rejected")
            } else {
                RewardClaimVerificationOutcome.Verified(
                    verificationProofId = "test-proof-${request.rewardId}-${verificationCalls}",
                    verifiedAtMillis = clock.nowMillis()
                )
            }
        }
    }

    /**
     * Isolated test-only entitlement authority fixture. Production uses ProductionEntitlementAuthority.
     */
    private object TestTrustedEntitlementAuthority : EntitlementAuthority {
        override val isTrustedAuthorityAvailable: Boolean = true

        override fun authorizeBillingGrant(grant: EntitlementGrant, nowMillis: Long): EntitlementGrant? {
            return if (!grant.verificationProofId.isNullOrBlank()) grant else null
        }

        override fun authorizeTemporaryRewardGrant(
            record: RewardRecordEntity,
            nowMillis: Long
        ): EntitlementGrant? {
            if (!EntitlementResolver.isTemporaryRewardRecordActive(record, nowMillis)) return null
            val tier = record.entitlementTier ?: return null
            return EntitlementGrant(
                grantId = record.rewardId,
                sourceType = EntitlementSourceType.EARNED_MILESTONE_REWARD,
                tier = tier,
                isLifetime = false,
                startsAtMillis = record.activatedAtMillis ?: return null,
                expiresAtMillis = record.expiresAtMillis,
                verificationProofId = record.verificationProofId
            )
        }
    }

    private lateinit var ctx: android.content.Context
    private lateinit var db: ExecutingDatabase
    private lateinit var clock: MutableTestClock
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        clock = MutableTestClock()
        repo = ExecutingRepository(db, clock)
        prefs = PreferencesRepository(ctx)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seedStreakDays(days: Int, endDate: LocalDate = clock.currentDate): DisciplineRankingState {
        val startDate = endDate.minusDays((days - 1).toLong())
        val hid = repo.saveHabit(
            HabitEntity(
                name = "Daily Execution",
                startDateIso = startDate.toString()
            )
        )
        val logs = (0 until days).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            HabitLogEntity(
                habitId = hid,
                dateIso = date.toString(),
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0,
                updatedAtMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            )
        }
        db.habitLogDao().insertAll(logs)
        return DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = endDate,
            nowMillis = clock.nowMillis()
        ).state
    }

    @Test
    fun `official reward registry matches every milestone reward and duration`() = runTest {
        assertThat(RewardRegistry.ALL_REWARDS).hasSize(18)

        val ranking365 = seedStreakDays(365)
        val synced = repo.syncRewardsWithRanking(ranking365)
        val snapshot = RewardsEngine.buildSnapshot(synced, clock.nowMillis())

        // All 8 badges unlocked permanently + Max Aura Holder cosmetic unlocked
        assertThat(snapshot.unlockedBadgeRanks).containsExactly(
            DisciplineRank.INITIATE,
            DisciplineRank.DISCIPLINED,
            DisciplineRank.VANGUARD,
            DisciplineRank.ELITE,
            DisciplineRank.ASCENDANT,
            DisciplineRank.SOVEREIGN,
            DisciplineRank.IMMORTAL,
            DisciplineRank.THE_EXECUTOR
        ).inOrder()
        assertThat(snapshot.hasMaxAuraHolderCosmetic).isTrue()

        // Temporary Premium rewards match exact tiers and durations
        val byId = snapshot.items.associateBy { it.definition.rewardId }
        assertThat(byId[RewardRegistry.REWARD_30D_FULL_PREMIUM]!!.definition.durationDays).isEqualTo(7)
        assertThat(byId[RewardRegistry.REWARD_30D_FULL_PREMIUM]!!.definition.entitlementTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(byId[RewardRegistry.REWARD_120D_PREMIUM_LITE]!!.definition.durationDays).isEqualTo(14)
        assertThat(byId[RewardRegistry.REWARD_120D_PREMIUM_LITE]!!.definition.entitlementTier).isEqualTo(AccessTier.PREMIUM_LITE)
        assertThat(byId[RewardRegistry.REWARD_180D_FULL_PREMIUM]!!.definition.durationDays).isEqualTo(14)
        assertThat(byId[RewardRegistry.REWARD_180D_FULL_PREMIUM]!!.definition.entitlementTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(byId[RewardRegistry.REWARD_365D_FULL_PREMIUM]!!.definition.durationDays).isEqualTo(30)
        assertThat(byId[RewardRegistry.REWARD_365D_FULL_PREMIUM]!!.definition.entitlementTier).isEqualTo(AccessTier.FULL_PREMIUM)

        assertThat(snapshot.claimableRewardsCount).isEqualTo(8)
    }

    @Test
    fun `production verification leaves temporary premium pending and never grants unverified premium`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)

        val result = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            verificationProvider = ProductionRewardVerificationProvider,
            entitlementAuthority = ProductionEntitlementAuthority,
            onClaimConsumed = { prefs.recordConsumedRewardClaim(it) }
        )

        assertThat(result).isInstanceOf(RewardClaimResult.PendingVerification::class.java)
        val record = db.rewardDao().getReward(RewardRegistry.REWARD_30D_FULL_PREMIUM)!!
        assertThat(record.status).isEqualTo(RewardLifecycleStatus.PENDING_VERIFICATION)
        assertThat(record.verificationStatus).isEqualTo(RewardVerificationStatus.PENDING_SERVER_VERIFICATION)
        assertThat(record.activatedAtMillis).isNull()
        assertThat(record.expiresAtMillis).isNull()

        val entitlement = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            authority = ProductionEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(entitlement.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(entitlement.adsEnabled).isTrue()
        // Phase 03 keeps restrictions non-enforced
        assertThat(entitlement.enforceTaskLimits).isFalse()
        assertThat(entitlement.enforceThemeLocks).isFalse()
        assertThat(entitlement.maxActiveTasks).isNull()
    }

    @Test
    fun `concurrent and duplicate claims execute atomically once and block subsequent taps`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)
        val trustedVerifier = TestTrustedRewardVerificationProvider(clock)

        val results = (1..8).map {
            async(Dispatchers.Default) {
                repo.claimTemporaryPremiumReward(
                    rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
                    entitlementAuthority = TestTrustedEntitlementAuthority,
                    verificationProvider = trustedVerifier,
                    onClaimConsumed = { prefs.recordConsumedRewardClaim(it) }
                )
            }
        }.awaitAll()

        assertThat(results.count { it is RewardClaimResult.Activated }).isEqualTo(1)
        assertThat(results.count { it is RewardClaimResult.AlreadyClaimed }).isEqualTo(7)
        assertThat(trustedVerifier.verificationCalls).isEqualTo(1)

        // Subsequent sequential tap also rejected
        val secondTap = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            consumedRewardClaims = prefs.getSnapshot().consumedRewardClaims,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = trustedVerifier
        )
        assertThat(secondTap).isInstanceOf(RewardClaimResult.AlreadyClaimed::class.java)
    }

    @Test
    fun `temporary premium activation expires after duration without deleting user data`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)
        val trustedVerifier = TestTrustedRewardVerificationProvider(clock)

        val claim = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = trustedVerifier
        )
        assertThat(claim).isInstanceOf(RewardClaimResult.Activated::class.java)

        val activeEntitlement = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(activeEntitlement.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(activeEntitlement.adsEnabled).isFalse()

        // Day 6: still active
        clock.advanceDays(6)
        val day6Entitlement = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(day6Entitlement.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)

        // Day 7: expires cleanly without deleting habits or logs
        clock.advanceDays(1)
        val syncedAfterExpiry = repo.syncRewardsWithRanking(
            rankingState = ranking30,
            entitlementAuthority = TestTrustedEntitlementAuthority
        )
        val expiredRecord = syncedAfterExpiry.first { it.rewardId == RewardRegistry.REWARD_30D_FULL_PREMIUM }
        assertThat(expiredRecord.status).isEqualTo(RewardLifecycleStatus.EXPIRED)

        val postExpiryEntitlement = EntitlementResolver.resolve(
            rewardRecords = syncedAfterExpiry,
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(postExpiryEntitlement.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.habitLogDao().getAllLogs()).hasSize(30)
    }

    @Test
    fun `earned unclaimed rewards never expire and survive normal streak breaks`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)

        // Simulate 400 days passing with a normal streak break (streak drops to 0)
        clock.advanceDays(400)
        val persistedRankRecords = ranking30.unlockedBadges.associate {
            it.rank.id to "${it.unlockDateIso}|${it.unlockedAtEpochMs}"
        }
        val postBreakRanking = DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = emptyList(),
            persistedRawRecords = persistedRankRecords,
            today = clock.currentDate,
            nowMillis = clock.nowMillis()
        ).state

        val synced = repo.syncRewardsWithRanking(postBreakRanking)
        val byId = synced.associateBy { it.rewardId }
        assertThat(byId[RewardRegistry.REWARD_30D_DISCIPLINED_BADGE]!!.status).isEqualTo(RewardLifecycleStatus.COMPLETED)
        assertThat(byId[RewardRegistry.REWARD_30D_FULL_PREMIUM]!!.status).isEqualTo(RewardLifecycleStatus.CLAIMABLE)
        assertThat(byId[RewardRegistry.REWARD_30D_FULL_PREMIUM]!!.expiresAtMillis).isNull()
    }

    @Test
    fun `lifetime and higher billing entitlements preserve unactivated rewards and respect priority`() = runTest {
        val ranking180 = seedStreakDays(180)
        val billingExpiry = clock.nowMillis() + 30L * EntitlementResolver.MILLIS_PER_DAY

        // Case A: Lifetime Full Premium active -> temporary Full Premium reward is preserved as EARNED
        val lifetimeBilling = PlayBillingEntitlementSnapshot(
            isBillingAuthoritative = true,
            activeBillingGrants = listOf(
                EntitlementGrant(
                    grantId = "play_lifetime",
                    sourceType = EntitlementSourceType.LIFETIME_PURCHASE,
                    tier = AccessTier.FULL_PREMIUM,
                    isLifetime = true,
                    startsAtMillis = clock.nowMillis() - 1000L,
                    expiresAtMillis = null,
                    verificationProofId = "play-token-lifetime"
                )
            )
        )
        repo.syncRewardsWithRanking(
            rankingState = ranking180,
            billingSnapshot = lifetimeBilling,
            entitlementAuthority = TestTrustedEntitlementAuthority
        )
        val preservedAttempt = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            billingSnapshot = lifetimeBilling,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = TestTrustedRewardVerificationProvider(clock)
        )
        assertThat(preservedAttempt).isInstanceOf(RewardClaimResult.PreservedDueToActiveEntitlement::class.java)
        assertThat(db.rewardDao().getReward(RewardRegistry.REWARD_30D_FULL_PREMIUM)!!.status)
            .isEqualTo(RewardLifecycleStatus.EARNED)

        // Case B: Premium Lite subscription active -> Lite reward preserved, Full Premium reward activates & upgrades tier without altering billing date
        val liteBilling = PlayBillingEntitlementSnapshot(
            isBillingAuthoritative = true,
            activeBillingGrants = listOf(
                EntitlementGrant(
                    grantId = "play_lite_sub",
                    sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
                    tier = AccessTier.PREMIUM_LITE,
                    isLifetime = false,
                    startsAtMillis = clock.nowMillis() - 1000L,
                    expiresAtMillis = billingExpiry,
                    verificationProofId = "play-token-lite"
                )
            )
        )
        val litePreserved = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_120D_PREMIUM_LITE,
            billingSnapshot = liteBilling,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = TestTrustedRewardVerificationProvider(clock)
        )
        assertThat(litePreserved).isInstanceOf(RewardClaimResult.PreservedDueToActiveEntitlement::class.java)

        val fullActivated = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            billingSnapshot = liteBilling,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = TestTrustedRewardVerificationProvider(clock)
        )
        assertThat(fullActivated).isInstanceOf(RewardClaimResult.Activated::class.java)

        val elevated = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            billingSnapshot = liteBilling,
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(elevated.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(liteBilling.activeBillingGrants.first().expiresAtMillis).isEqualTo(billingExpiry)

        // After 7 days Full Premium reward expires, tier cleanly returns to Premium Lite
        clock.advanceDays(7)
        val postTempFull = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            billingSnapshot = liteBilling,
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(postTempFull.effectiveTier).isEqualTo(AccessTier.PREMIUM_LITE)
    }

    @Test
    fun `backup restore prevents duplicate reward claims and rejects tampered records`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)

        // Export backup while reward is still CLAIMABLE
        val preClaimBackupJson = BackupManager.createBackupJson(db, prefs)

        // Claim the reward (enters PENDING_VERIFICATION and consumedRewardClaims)
        val claimRes = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            verificationProvider = ProductionRewardVerificationProvider,
            onClaimConsumed = { prefs.recordConsumedRewardClaim(it) }
        )
        assertThat(claimRes).isInstanceOf(RewardClaimResult.PendingVerification::class.java)

        // Restore older pre-claim backup -> anti-replay must block duplicate claim!
        val restoreResult = BackupManager.restoreFromJson(preClaimBackupJson, db, prefs)
        assertThat(restoreResult.isSuccess).isTrue()

        val reClaimAttempt = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            consumedRewardClaims = prefs.getSnapshot().consumedRewardClaims,
            verificationProvider = TestTrustedRewardVerificationProvider(clock),
            entitlementAuthority = TestTrustedEntitlementAuthority
        )
        assertThat(reClaimAttempt).isInstanceOf(RewardClaimResult.AlreadyClaimed::class.java)

        // Tampered local DB record claiming ACTIVE without trusted authority -> denied in production
        db.rewardDao().upsert(
            RewardRecordEntity(
                rewardId = RewardRegistry.REWARD_180D_FULL_PREMIUM,
                milestoneId = DisciplineRank.SOVEREIGN.id,
                rewardType = RewardType.TEMPORARY_PREMIUM,
                entitlementTier = AccessTier.FULL_PREMIUM,
                durationDays = 14,
                status = RewardLifecycleStatus.ACTIVE,
                activatedAtMillis = clock.nowMillis(),
                expiresAtMillis = clock.nowMillis() + 14L * EntitlementResolver.MILLIS_PER_DAY,
                verificationStatus = RewardVerificationStatus.UNVERIFIED,
                verificationProofId = null
            )
        )
        val prodResolved = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            authority = ProductionEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(prodResolved.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `device clock rollback cannot extend or revive expired temporary premium`() = runTest {
        val ranking30 = seedStreakDays(30)
        repo.syncRewardsWithRanking(ranking30)
        val trustedVerifier = TestTrustedRewardVerificationProvider(clock)

        val claim = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            entitlementAuthority = TestTrustedEntitlementAuthority,
            verificationProvider = trustedVerifier
        ) as RewardClaimResult.Activated

        // Roll clock backward BEFORE activation timestamp -> denied active access
        clock.rewindDays(5)
        val rolledBackEntitlement = EntitlementResolver.resolve(
            rewardRecords = listOf(claim.record),
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(rolledBackEntitlement.effectiveTier).isEqualTo(AccessTier.FREE)

        // Advance past expiry -> expires permanently, rolling clock back never revives it
        clock.advanceDays(13)
        val syncedExpired = repo.syncRewardsWithRanking(ranking30, entitlementAuthority = TestTrustedEntitlementAuthority)
        assertThat(syncedExpired.first { it.rewardId == RewardRegistry.REWARD_30D_FULL_PREMIUM }.status)
            .isEqualTo(RewardLifecycleStatus.EXPIRED)

        clock.rewindDays(10)
        val postExpiryRollback = EntitlementResolver.resolve(
            rewardRecords = syncedExpired,
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(postExpiryRollback.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `persisted badges, aura cosmetic, and reward statuses survive database reopen`() = runTest {
        val dbFile = File(ctx.cacheDir, "rewards_restart_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val diskDb1 = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        try {
            val diskRepo1 = ExecutingRepository(diskDb1, clock)
            val startDate = clock.currentDate.minusDays(364)
            val hid = diskRepo1.saveHabit(HabitEntity(name = "Persist Test", startDateIso = startDate.toString()))
            val logs = (0 until 365).map { offset ->
                val d = startDate.plusDays(offset.toLong())
                HabitLogEntity(habitId = hid, dateIso = d.toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
            }
            diskDb1.habitLogDao().insertAll(logs)
            val rankState = DisciplineRankingEngine.evaluate(
                habits = diskDb1.habitDao().getAllHabits(),
                logs = diskDb1.habitLogDao().getAllLogs(),
                tasks = emptyList(),
                persistedRawRecords = emptyMap(),
                today = clock.currentDate,
                nowMillis = clock.nowMillis()
            ).state
            diskRepo1.syncRewardsWithRanking(rankState)
            diskRepo1.claimTemporaryPremiumReward(
                rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
                verificationProvider = ProductionRewardVerificationProvider
            )
        } finally {
            diskDb1.close()
        }

        val diskDb2 = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        try {
            val loaded = diskDb2.rewardDao().getAllRewards()
            val snapshot = RewardsEngine.buildSnapshot(loaded, clock.nowMillis())
            assertThat(snapshot.unlockedBadgeRanks).hasSize(8)
            assertThat(snapshot.hasMaxAuraHolderCosmetic).isTrue()
            assertThat(
                loaded.first { it.rewardId == RewardRegistry.REWARD_30D_FULL_PREMIUM }.status
            ).isEqualTo(RewardLifecycleStatus.PENDING_VERIFICATION)
        } finally {
            diskDb2.close()
            dbFile.delete()
        }
    }

    @Test
    fun `invalid completion deletion revokes unearned rank and unclaimed reward`() = runTest {
        val ranking7 = seedStreakDays(7)
        repo.syncRewardsWithRanking(ranking7)
        assertThat(db.rewardDao().getReward(RewardRegistry.REWARD_7D_INITIATE_BADGE)!!.status)
            .isEqualTo(RewardLifecycleStatus.COMPLETED)

        // Delete logs (simulating invalid/undone data correction)
        db.habitLogDao().getAllLogs().forEach { log ->
            db.habitLogDao().deleteForHabitOnDate(log.habitId, log.dateIso)
        }
        val correctedRanking = DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = emptyList(),
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = clock.currentDate,
            nowMillis = clock.nowMillis()
        ).state
        val synced = repo.syncRewardsWithRanking(correctedRanking)
        assertThat(synced.first { it.rewardId == RewardRegistry.REWARD_7D_INITIATE_BADGE }.status)
            .isEqualTo(RewardLifecycleStatus.LOCKED)
    }

    @Test
    fun `configurable feature flags remain non-enforced in phase 03 and toggle cleanly in isolated tests`() {
        val freeConfigOff = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig(enforceTaskLimits = false, enforceThemeLocks = false)
        )
        assertThat(freeConfigOff.maxActiveTasks).isNull()
        assertThat(freeConfigOff.unlockedSpecialEditionsLimit).isEqualTo(Int.MAX_VALUE)

        val freeConfigOn = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig(enforceTaskLimits = true, enforceThemeLocks = true)
        )
        assertThat(freeConfigOn.maxActiveTasks).isEqualTo(6)
        assertThat(freeConfigOn.unlockedSpecialEditionsLimit).isEqualTo(0)

        val liteRecord = RewardRecordEntity(
            rewardId = RewardRegistry.REWARD_120D_PREMIUM_LITE,
            milestoneId = DisciplineRank.ASCENDANT.id,
            rewardType = RewardType.TEMPORARY_PREMIUM,
            entitlementTier = AccessTier.PREMIUM_LITE,
            durationDays = 14,
            status = RewardLifecycleStatus.ACTIVE,
            activatedAtMillis = clock.nowMillis(),
            expiresAtMillis = clock.nowMillis() + 14L * EntitlementResolver.MILLIS_PER_DAY,
            verificationStatus = RewardVerificationStatus.TRUSTED_VERIFIED,
            verificationProofId = "test-proof"
        )
        val liteConfigOn = EntitlementResolver.resolve(
            rewardRecords = listOf(liteRecord),
            featureConfig = EntitlementFeatureConfig(enforceTaskLimits = true, enforceThemeLocks = true),
            authority = TestTrustedEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
        assertThat(liteConfigOn.effectiveTier).isEqualTo(AccessTier.PREMIUM_LITE)
        assertThat(liteConfigOn.maxActiveTasks).isNull()
        assertThat(liteConfigOn.unlockedSpecialEditionsLimit).isEqualTo(2)
        assertThat(liteConfigOn.adsEnabled).isTrue()
    }
}
