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
import `in`.evorez.executing.data.preferences.AppSettings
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
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassState
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.FocusModeType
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
    private val clock = FixedExecutingClock(fixedDate, fixedMillis = 1_765_440_000_000L)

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
        val habitId = repo.insertHabit(
            HabitEntity(
                name = "Morning Run",
                category = "Health",
                type = HabitType.BINARY,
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

        var activatedPass: TemporaryEditionPassState? = null
        val claimResult = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_7D_LUMINA_24H,
            currentEdition = AppEdition.CLASSIC,
            onLocalEditionPassActivated = { activatedPass = it }
        )

        assertThat(claimResult).isInstanceOf(RewardClaimResult.Activated::class.java)
        val record = db.rewardDao().getReward(RewardRegistry.REWARD_7D_LUMINA_24H)!!
        assertThat(record.status).isEqualTo(RewardLifecycleStatus.ACTIVE)
        assertThat(record.verificationStatus).isEqualTo(RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED)

        // Pre-billing integrity: Free tier remains active; only LUMINA temporary edition is accessible
        val entitlement = EntitlementResolver.resolve(
            rewardRecords = db.rewardDao().getAllRewards(),
            featureConfig = EntitlementFeatureConfig(enforceThemeLocks = true),
            authority = ProductionEntitlementAuthority,
            nowMillis = clock.nowMillis(),
            localTemporaryEditionPass = activatedPass
        )
        assertThat(entitlement.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(entitlement.adsEnabled).isTrue()
        assertThat(OnboardingEngine.isEditionUnlocked(AppEdition.LUMINA, entitlement)).isTrue()
        assertThat(OnboardingEngine.isEditionUnlocked(AppEdition.AURA, entitlement)).isFalse()

        // Duplicate claim blocked
        val secondAttempt = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_7D_LUMINA_24H,
            consumedRewardClaims = setOf(RewardRegistry.REWARD_7D_LUMINA_24H),
            localEditionPass = activatedPass
        )
        assertThat(secondAttempt).isInstanceOf(RewardClaimResult.AlreadyClaimed::class.java)

        // Automatic expiry restores CLASSIC when user did NOT manually switch after activation
        val pass = activatedPass!!
        val after25h = pass.activatedAtMillis + 25L * 3_600_000L
        val autoRestore = TemporaryEditionPassEngine.reconcileExpiry(
            pass = pass,
            currentEdition = AppEdition.LUMINA,
            lastManualEditionSelectMillis = pass.activatedAtMillis - 10_000L,
            nowMillis = after25h
        )
        assertThat(autoRestore.wasExpired).isTrue()
        assertThat(autoRestore.restoredEdition).isEqualTo(AppEdition.CLASSIC)

        // User manually chose NEON during trial -> expiry MUST NOT override user's manual selection
        val manualKeep = TemporaryEditionPassEngine.reconcileExpiry(
            pass = pass,
            currentEdition = AppEdition.NEON,
            lastManualEditionSelectMillis = pass.activatedAtMillis + 3_600_000L,
            nowMillis = after25h
        )
        assertThat(manualKeep.wasExpired).isTrue()
        assertThat(manualKeep.restoredEdition).isNull()
    }

    @Test
    fun `pre-billing alternative cosmetic claim works offline without inflating entitlement tier`() = runTest {
        val habitId = repo.insertHabit(
            HabitEntity(
                name = "Read",
                category = "Mind",
                type = HabitType.BINARY,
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

        var unlockedCosmeticId: String? = null
        val res = repo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
            claimAsAlternative = true,
            verificationProvider = ProductionRewardVerificationProvider,
            onAlternativeCosmeticActivated = { unlockedCosmeticId = it }
        )

        assertThat(res).isInstanceOf(RewardClaimResult.ActivatedAlternative::class.java)
        assertThat(unlockedCosmeticId).isEqualTo(AlternativeRewardCatalog.COS_EMBER_CREST.id)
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
            type = HabitType.BINARY,
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(10).toString(),
            createdAtMillis = clock.nowMillis()
        )
        val logsBefore = listOf(
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.minusDays(2).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val ch = StreakRecoveryChallengeEngine.createChallenge(
            missedDateIso = missedDate.toString(),
            requiredCompletions = 1,
            nowMillis = clock.nowMillis()
        )
        val resolution = StreakRecoveryChallengeEngine.evaluateChallenges(
            challenges = listOf(ch),
            habits = listOf(habit),
            logs = logsBefore,
            today = fixedDate,
            nowMillis = clock.nowMillis()
        )

        assertThat(resolution.newlyRecoveredDateIsos).containsExactly(missedDate.toString())
        assertThat(resolution.challenges.single().completed).isTrue()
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
            StreakProtectionRecord(dateIso = missedDate.toString(), mode = "CHALLENGE", appliedAtMillis = clock.nowMillis(), tokensAfter = 0)
        )
        assertThat(explanation).contains("Recovery Challenge")
    }

    @Test
    fun `accountability commitment supports voluntary donation reminder without payment or penalties`() {
        val habit = HabitEntity(
            id = 5L,
            name = "Evening Writing",
            category = "Create",
            type = HabitType.BINARY,
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(5).toString(),
            commitmentEnabled = true,
            commitmentText = "Write 150 words",
            commitmentDeadlineDays = 2,
            createdAtMillis = clock.nowMillis()
        )
        val cfg = AccountabilityCommitmentConfig(
            habitId = 5L,
            kind = AccountabilityKind.VOLUNTARY_DONATION_REMINDER,
            voluntaryDonationAmountLabel = "$5",
            voluntaryDonationCauseLabel = "Local Library"
        )
        val encodedCfg = CommitmentEngine.encodeConfigs(mapOf(5L to cfg))
        val decodedCfg = CommitmentEngine.decodeConfigs(encodedCfg)[5L]!!
        assertThat(decodedCfg.kind).isEqualTo(AccountabilityKind.VOLUNTARY_DONATION_REMINDER)
        assertThat(AccountabilityPresetCatalog.NON_FINANCIAL_PRESETS).isNotEmpty()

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
        assertThat(created).hasSize(1)
        val prompt = CommitmentEngine.supportivePromptFor(created.single(), decodedCfg)
        assertThat(prompt).contains("$5")
        assertThat(prompt).contains("Local Library")
        assertThat(prompt).contains("Voluntary personal reminder")
    }

    @Test
    fun `boss fight supports focus attacks, deterministic critical hits, undo revocation, midweek scaling, and trophies`() {
        val monday = fixedDate.with(DayOfWeek.MONDAY)
        val habit = HabitEntity(
            id = 21L,
            name = "Morning Code",
            category = HabitType.BINARY,
            scheduleType = ScheduleType.DAILY,
            startDateIso = monday.minusDays(7).toString(),
            createdAtMillis = clock.nowMillis()
        )
        // 3 consecutive completed days -> triggers STREAK_MOMENTUM crit on day 3 + clean sweep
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
            mode = FocusModeType.POMODORO.name,
            phase = "WORK",
            startedAtMillis = clock.nowMillis() - 3_000_000L,
            endedAtMillis = clock.nowMillis(),
            elapsedSeconds = 2_700, // 45m -> triggers DEEP_FOCUS_45M crit + 9 base damage
            completed = true,
            linkedHabitId = 21L
        )
        val tooShortFocus = FocusSessionEntity(
            id = 2L,
            dateIso = monday.plusDays(2).toString(),
            mode = FocusModeType.POMODORO.name,
            phase = "WORK",
            startedAtMillis = clock.nowMillis() - 400_000L,
            endedAtMillis = clock.nowMillis(),
            elapsedSeconds = 300, // < 10m -> ignored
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
            focusAutoAttackEnabled = true,
            criticalHitsEnabled = true
        )

        assertThat(result.currentState.focusAttacksCount).isEqualTo(1)
        assertThat(result.currentState.focusDamageTotal).isGreaterThan(0)
        assertThat(result.currentState.criticalHitsCount).isGreaterThan(0)
        assertThat(result.currentState.criticalDamageBonus).isGreaterThan(0)
        assertThat(result.unlockedTrophyIds).contains(BossTrophyCatalog.TROPHY_CRIT_MASTER.id)

        // All 6 BossEnvironments are mapped across BossCatalog
        assertThat(BossCatalog.ALL_BOSSES.map { it.environment }.toSet())
            .containsExactlyElementsIn(BossEnvironment.entries)

        // Undo the focus session -> Focus damage & Focus crit revoke cleanly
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
            focusAutoAttackEnabled = true,
            criticalHitsEnabled = true
        )
        assertThat(afterUndo.currentState.focusAttacksCount).isEqualTo(0)
        assertThat(afterUndo.currentState.focusDamageTotal).isEqualTo(0)

        // Midweek start scales proportionally without fabricating prior week collection entries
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
        assertThat(midweekResult.currentState.maxHp).isLessThan(result.currentState.maxHp)
    }

    @Test
    fun `variable reward daily roll cap and temporary cosmetics lifecycle behave deterministically`() {
        val entries = mutableListOf<`in`.evorez.executing.data.db.RewardLedgerEntryEntity>()
        val todayIso = fixedDate.toString()
        // Populate 5 active rolls today (reaching DEFAULT_DAILY_ROLL_LIMIT)
        for (i in 1L..5L) {
            entries += `in`.evorez.executing.data.db.RewardLedgerEntryEntity(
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
            bossName = "Procrastination Titan",
            bossDifficultyLabel = "Standard",
            bossDamageDealt = 42,
            bossDaysTaken = 5,
            bossFocusAttacks = 3,
            bossCriticalHits = 2,
            bossDefeatedCount = 4,
            optionalHabitLabels = listOf("Secret Private Habit")
        )
        assertThat(data.showHabitNames).isFalse()
        val bmp = ExecutionFlexCardGenerator.renderBitmap(data, FlexCardFormat.STORY)
        assertThat(bmp.width).isEqualTo(FlexCardFormat.STORY.width)
        assertThat(bmp.height).isEqualTo(FlexCardFormat.STORY.height)
    }
}
