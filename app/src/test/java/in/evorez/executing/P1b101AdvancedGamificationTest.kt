package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.ExecutionFlexCardGenerator
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.AccountabilityKind
import `in`.evorez.executing.domain.engine.AccountabilityPresetCatalog
import `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
import `in`.evorez.executing.domain.engine.BossCatalog
import `in`.evorez.executing.domain.engine.BossEnvironment
import `in`.evorez.executing.domain.engine.BossFightEngine
import `in`.evorez.executing.domain.engine.BossTrophyCatalog
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakProtectionRecord
import `in`.evorez.executing.domain.engine.StreakRecoveryChallenge
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b101AdvancedGamificationTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val clock = FixedExecutingClock(fixedDate)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db, clock = clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `7-day Initiate reward unlocks 24h Lumina locally and restores prior edition on expiry unless user switched manually`() = runTest {
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Morning Run",
                category = "Health",
                type = HabitType.BOOLEAN,
                scheduleType = ScheduleType.DAILY,
                startDateIso = fixedDate.minusDays(20).toString(),
                createdAtMillis = clock.nowMillis()
            )
        )
        for (i in 0 until 7) {
            db.habitLogDao().upsert(
                HabitLogEntity(
                    habitId = habitId,
                    dateIso = fixedDate.minusDays(i.toLong()).toString(),
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0,
                    updatedAtMillis = clock.nowMillis()
                )
            )
        }

        val eval = DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = fixedDate,
            nowMillis = clock.nowMillis()
        )
        assertThat(eval.state.highestEarnedRank).isEqualTo(DisciplineRank.INITIATE)

        repo.syncRewardsWithRanking(eval.state)

        val claimResult = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_7D_LUMINA_24H
        )
        assertThat(claimResult).isInstanceOf(RewardClaimResult.Activated::class.java)

        val record = db.rewardDao().getReward(RewardRegistry.REWARD_7D_LUMINA_24H)!!
        assertThat(record.status).isEqualTo(RewardLifecycleStatus.ACTIVE)
        assertThat(record.verificationStatus).isEqualTo(RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED)

        val def = RewardRegistry.findById(RewardRegistry.REWARD_7D_LUMINA_24H)!!
        val activatedPass = TemporaryEditionPassEngine.activatePass(
            definition = def,
            currentEdition = AppEdition.CLASSIC,
            nowMillis = clock.nowMillis()
        )!!
        assertThat(activatedPass.grantedEdition).isEqualTo(AppEdition.LUMINA)
        assertThat(activatedPass.priorEdition).isEqualTo(AppEdition.CLASSIC)

        // Pre-billing integrity: Free tier remains active; local pass tracks LUMINA without unlocking Full Premium
        val entitlement = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            featureConfig = EntitlementFeatureConfig(enforceThemeLocks = false),
            authority = ProductionEntitlementAuthority,
            nowMillis = clock.nowMillis(),
            localEditionPass = activatedPass
        )
        assertThat(entitlement.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(entitlement.adsEnabled).isTrue()
        assertThat(entitlement.temporaryUnlockedEditions).contains(AppEdition.LUMINA)
        assertThat(OnboardingEngine.isEditionUnlocked(AppEdition.LUMINA, entitlement)).isTrue()

        // Duplicate claim blocked
        val secondAttempt = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_7D_LUMINA_24H,
            consumedRewardClaims = setOf(RewardRegistry.REWARD_7D_LUMINA_24H),
            localEditionPass = activatedPass
        )
        assertThat(secondAttempt).isInstanceOf(RewardClaimResult.AlreadyClaimed::class.java)

        // Automatic expiry restores CLASSIC when user did NOT manually switch after activation
        val after25h = activatedPass.activatedAtMillis + 25L * 3_600_000L
        val autoRestore = TemporaryEditionPassEngine.reconcileExpiry(
            pass = activatedPass,
            currentEdition = AppEdition.LUMINA,
            lastManualEditionSelectMillis = activatedPass.activatedAtMillis - 10_000L,
            nowMillis = after25h
        )
        assertThat(autoRestore.expiredRewardId).isEqualTo(RewardRegistry.REWARD_7D_LUMINA_24H)
        assertThat(autoRestore.restoredEdition).isEqualTo(AppEdition.CLASSIC)

        // User manually chose NEON during trial -> expiry MUST NOT override user's manual selection
        val manualKeep = TemporaryEditionPassEngine.reconcileExpiry(
            pass = activatedPass,
            currentEdition = AppEdition.NEON,
            lastManualEditionSelectMillis = activatedPass.activatedAtMillis + 3_600_000L,
            nowMillis = after25h
        )
        assertThat(manualKeep.expiredRewardId).isEqualTo(RewardRegistry.REWARD_7D_LUMINA_24H)
        assertThat(manualKeep.restoredEdition).isNull()
    }

    @Test
    fun `pre-billing alternative cosmetic claim works offline without inflating entitlement tier`() = runTest {
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Read",
                category = "Mind",
                type = HabitType.BOOLEAN,
                scheduleType = ScheduleType.DAILY,
                startDateIso = fixedDate.minusDays(40).toString(),
                createdAtMillis = clock.nowMillis()
            )
        )
        for (i in 0 until 30) {
            db.habitLogDao().upsert(
                HabitLogEntity(
                    habitId = habitId,
                    dateIso = fixedDate.minusDays(i.toLong()).toString(),
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0,
                    updatedAtMillis = clock.nowMillis()
                )
            )
        }
        val eval = DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = fixedDate,
            nowMillis = clock.nowMillis()
        )
        repo.syncRewardsWithRanking(eval.state)

        val res = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            claimAsAlternative = true,
            verificationProvider = ProductionRewardVerificationProvider
        )

        assertThat(res).isInstanceOf(RewardClaimResult.ActivatedAlternative::class.java)
        val alt = res as RewardClaimResult.ActivatedAlternative
        assertThat(alt.cosmetic.cosmeticId).isEqualTo(AlternativeRewardCatalog.COS_EFFECT_AMBER_SPARK)
        val ent = EntitlementResolver.resolve(db.rewardDao().getAllRewards(), nowMillis = clock.nowMillis())
        assertThat(ent.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `streak recovery challenge recovers continuity without fabricating habit logs or rank days`() {
        val missedDate = fixedDate.minusDays(1)
        val habit = HabitEntity(
            id = 10L,
            name = "Deep Reading",
            category = "Mind",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(10).toString(),
            createdAtMillis = clock.nowMillis()
        )
        val logsBefore = listOf(
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.minusDays(2).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val createdList = StreakRecoveryChallengeEngine.createOptInChallenge(
            existing = emptyList(),
            habitId = 10L,
            habitName = "Deep Reading",
            missedDateIso = missedDate.toString(),
            customTitle = "Complete 1 genuine follow-up",
            targetSteps = 1,
            nowMillis = clock.nowMillis()
        )!!
        val resolution = StreakRecoveryChallengeEngine.reconcileActiveChallenges(
            challenges = createdList,
            habits = listOf(habit),
            logs = logsBefore,
            existingProtectedIsos = emptySet(),
            existingHistory = emptyList(),
            today = fixedDate,
            nowMillis = clock.nowMillis()
        )

        assertThat(resolution.recoveredProtectedIsos).containsExactly(missedDate.toString())
        assertThat(resolution.challenges.single().status).isEqualTo(StreakRecoveryChallenge.STATUS_COMPLETED)

        // Zero fake HabitLogEntity created for missedDate; genuine rank days stay strictly 2
        val rankState = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logsBefore,
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = fixedDate,
            nowMillis = clock.nowMillis()
        ).state
        assertThat(rankState.totalGenuineQualifyingDays).isEqualTo(2)

        val explanation = StreakFreezeEngine.explainProtectionRecord(
            StreakProtectionRecord(dateIso = missedDate.toString(), mode = "CHALLENGE", appliedAtMillis = clock.nowMillis())
        )
        assertThat(explanation).contains("Recovery Challenge")
    }

    @Test
    fun `accountability commitment supports voluntary donation reminder without payment or penalties`() {
        val habit = HabitEntity(
            id = 5L,
            name = "Evening Writing",
            category = "Create",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(5).toString(),
            commitmentEnabled = true,
            commitmentText = "Remind myself to donate",
            commitmentDeadlineDays = 2,
            createdAtMillis = clock.nowMillis()
        )
        val cfg = AccountabilityCommitmentConfig(
            habitId = 5L,
            kind = AccountabilityKind.VOLUNTARY_DONATION_REMINDER,
            optionalAmountLabel = "$5",
            optionalCauseLabel = "Local Library",
            isNonFinancial = false
        )
        val encodedCfg = CommitmentEngine.encodeConfigs(mapOf(5L to cfg))
        val decodedCfg = CommitmentEngine.decodeConfigs(encodedCfg)[5L]!!
        assertThat(decodedCfg.kind).isEqualTo(AccountabilityKind.VOLUNTARY_DONATION_REMINDER)
        assertThat(AccountabilityPresetCatalog.PRESETS.filter { it.isNonFinancial }).isNotEmpty()

        val created = CommitmentEngine.evaluateNewCommitments(
            habits = listOf(habit),
            logs = emptyList(),
            existingChallenges = emptyList(),
            protectedDateIsos = emptySet(),
            commitmentsGlobalEnabled = true,
            today = fixedDate,
            nowMillis = clock.nowMillis(),
            accountabilityConfigs = mapOf(5L to decodedCfg)
        )
        assertThat(created).hasSize(2)
        assertThat(created.first().commitmentText).contains("$5")
        assertThat(created.first().commitmentText).contains("Local Library")
        assertThat(created.first().commitmentText).contains("reminder only")
    }

    @Test
    fun `boss fight supports focus attacks, deterministic critical hits, undo revocation, midweek scaling, and trophies`() {
        val monday = fixedDate.with(DayOfWeek.MONDAY)
        val habit = HabitEntity(
            id = 21L,
            name = "Morning Code",
            category = "Build",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = monday.minusDays(7).toString(),
            createdAtMillis = clock.nowMillis()
        )
        val logs = (0..2).map { offset ->
            HabitLogEntity(
                habitId = 21L,
                dateIso = monday.plusDays(offset.toLong()).toString(),
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0,
                updatedAtMillis = clock.nowMillis()
            )
        }
        val genuineFocus = FocusSessionEntity(
            id = 1L,
            dateIso = monday.plusDays(2).toString(),
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 2_700,
            elapsedSeconds = 2_700, // 45m -> triggers DEEP_FOCUS_SURGE crit + focus damage
            startedAtMillis = clock.nowMillis() - 3_000_000L,
            endedAtMillis = clock.nowMillis(),
            completed = true,
            linkedHabitId = 21L
        )
        val tooShortFocus = FocusSessionEntity(
            id = 2L,
            dateIso = monday.plusDays(2).toString(),
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 600,
            elapsedSeconds = 300, // < 10m -> ignored
            startedAtMillis = clock.nowMillis() - 400_000L,
            endedAtMillis = clock.nowMillis(),
            completed = true
        )

        val result = BossFightEngine.reconcileWeek(
            habits = listOf(habit),
            logs = logs,
            existingState = null,
            existingCollection = emptyList(),
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = monday.plusDays(2),
            nowMillis = clock.nowMillis(),
            focusSessions = listOf(genuineFocus, tooShortFocus),
            currentGenuineStreakDays = 7,
            criticalHitsEnabled = true
        )

        assertThat(result.currentState.focusAttacksCount).isEqualTo(1)
        assertThat(result.currentState.focusDamageTotal).isGreaterThan(0)
        assertThat(result.currentState.criticalHitsCount).isGreaterThan(0)
        assertThat(result.currentState.critDamageTotal).isGreaterThan(0)

        // All 6 BossEnvironments are mapped across BossCatalog
        assertThat(BossCatalog.ALL_BOSSES.map { BossCatalog.environmentForBoss(it) }.toSet())
            .containsExactlyElementsIn(BossEnvironment.entries)

        // Undo the focus session -> Focus damage revokes cleanly
        val afterUndo = BossFightEngine.reconcileWeek(
            habits = listOf(habit),
            logs = logs,
            existingState = result.currentState,
            existingCollection = result.collection,
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = monday.plusDays(2),
            nowMillis = clock.nowMillis(),
            focusSessions = emptyList(),
            currentGenuineStreakDays = 7,
            criticalHitsEnabled = true
        )
        assertThat(afterUndo.currentState.focusAttacksCount).isEqualTo(0)
        assertThat(afterUndo.currentState.focusDamageTotal).isEqualTo(0)

        // Midweek start marks activatedMidweek without fabricating prior week collection entries
        val midweekResult = BossFightEngine.reconcileWeek(
            habits = listOf(habit),
            logs = emptyList(),
            existingState = null,
            existingCollection = emptyList(),
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = monday.plusDays(3),
            nowMillis = clock.nowMillis()
        )
        assertThat(midweekResult.currentState.activatedMidweek).isTrue()
        assertThat(midweekResult.collection).isEmpty()
        assertThat(BossTrophyCatalog.ALL_TROPHIES.size).isAtLeast(15)
    }

    @Test
    fun `variable reward daily roll cap blocks extra rolls once limit reached`() {
        val entries = mutableListOf<RewardLedgerEntryEntity>()
        val todayIso = fixedDate.toString()
        for (i in 1L..5L) {
            entries += RewardLedgerEntryEntity(
                ledgerKey = VariableRewardEngine.ledgerKeyForHabitDate(i, todayIso),
                dateIso = todayIso,
                sourceType = VariableRewardEngine.SOURCE_VARIABLE_BONUS,
                xpDelta = 5,
                rarityTier = "COMMON",
                bonusQuoteId = null,
                achievementId = null,
                cosmeticId = null,
                isRevoked = false,
                createdAtMillis = clock.nowMillis(),
                updatedAtMillis = clock.nowMillis()
            )
        }
        val cappedOutcome = VariableRewardEngine.evaluateForHabitCompletion(
            habitId = 99L,
            dateIso = todayIso,
            existingEntries = entries,
            unlockedAchievements = emptySet(),
            unlockedCosmetics = emptySet(),
            dailyXpCap = 100,
            nowMillis = clock.nowMillis(),
            dailyRollLimit = 5
        )
        assertThat(cappedOutcome).isNull()
    }

    @Test
    fun `boss victory flex card renders across editions and hides habit names by default`() {
        val data = ExecutionFlexCardData(
            category = FlexCardCategory.BOSS_VICTORY,
            edition = AppEdition.LUMINA,
            bossName = "The Procrastinator",
            bossDifficultyLabel = "Standard",
            bossDamageDealt = 120,
            bossDaysTaken = 5,
            bossFocusAttacks = 3,
            bossCriticalHits = 2,
            bossDefeatedCount = 4,
            optionalHabitLabels = listOf("Secret Private Habit")
        )
        assertThat(data.showHabitNames).isFalse()
        val bmp = ExecutionFlexCardGenerator.renderBitmap(data, FlexCardFormat.STORY, scaleDivisor = 2)
        assertThat(bmp.width).isEqualTo(FlexCardFormat.STORY.widthPx / 2)
        assertThat(bmp.height).isEqualTo(FlexCardFormat.STORY.heightPx / 2)
    }
}
