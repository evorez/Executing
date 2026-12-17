package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.AchievementShareCardData
import `in`.evorez.executing.data.backup.AchievementShareCardGenerator
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.ShareCardFormat
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardClaimVerificationOutcome
import `in`.evorez.executing.domain.engine.RewardClaimVerificationRequest
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.StreakDayStatus
import `in`.evorez.executing.domain.engine.StreakIntelligenceEngine
import `in`.evorez.executing.domain.engine.StreakRescuePolicy
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.RankCelebrationDisplayModel
import `in`.evorez.executing.ui.components.RankHeaderDisplayModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class Phase5DisciplineExperienceTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun dailyHabit(id: Long = 1L, startDate: LocalDate = LocalDate.of(2025, 1, 1)): HabitEntity {
        return HabitEntity(
            id = id,
            name = "Private Deep Work",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = startDate.toString(),
            createdAtMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
    }

    private fun completedLogs(habitId: Long, endDate: LocalDate, days: Int): List<HabitLogEntity> {
        return (0 until days).map { offset ->
            val d = endDate.minusDays(offset.toLong())
            HabitLogEntity(
                habitId = habitId,
                dateIso = d.toString(),
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0,
                updatedAtMillis = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
        }
    }

    @Test
    fun `all eight discipline thresholds unlock accurately and 365 unlocks Max Aura`() {
        val today = LocalDate.of(2026, 6, 1)
        val habit = dailyHabit(startDate = today.minusDays(400))

        val eval0 = DisciplineRankingEngine.evaluate(listOf(habit), emptyList(), today = today)
        assertThat(eval0.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(eval0.state.nextRank).isEqualTo(DisciplineRank.INITIATE)
        assertThat(eval0.state.daysRemainingToNextRank).isEqualTo(7)

        val eval6 = DisciplineRankingEngine.evaluate(
            listOf(habit),
            completedLogs(1L, today, 6),
            today = today
        )
        assertThat(eval6.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(eval6.state.daysRemainingToNextRank).isEqualTo(1)

        val expectedThresholds = listOf(
            7 to DisciplineRank.INITIATE,
            30 to DisciplineRank.DISCIPLINED,
            60 to DisciplineRank.VANGUARD,
            90 to DisciplineRank.ELITE,
            120 to DisciplineRank.ASCENDANT,
            180 to DisciplineRank.SOVEREIGN,
            240 to DisciplineRank.IMMORTAL,
            365 to DisciplineRank.THE_EXECUTOR
        )

        expectedThresholds.forEach { (days, expectedRank) ->
            val eval = DisciplineRankingEngine.evaluate(
                habits = listOf(habit),
                logs = completedLogs(1L, today, days),
                today = today
            )
            assertThat(eval.state.highestEarnedRank).isEqualTo(expectedRank)
            assertThat(eval.state.totalGenuineQualifyingDays).isEqualTo(days)
        }

        val executorEval = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = completedLogs(1L, today, 365),
            today = today
        )
        assertThat(executorEval.state.nextRank).isNull()
        assertThat(executorEval.state.daysRemainingToNextRank).isEqualTo(0)

        val records = RewardsEngine.reconcileRecords(
            existingRecords = emptyList(),
            rankingState = executorEval.state,
            entitlementState = EntitlementResolver.resolve(emptyList()),
            nowMillis = 10_000L
        )
        val snapshot = RewardsEngine.buildSnapshot(records, nowMillis = 10_000L)
        assertThat(snapshot.hasMaxAuraHolderCosmetic).isTrue()
        assertThat(snapshot.unlockedBadgeRanks).containsExactlyElementsIn(DisciplineRankRegistry.MILESTONE_RANKS)
    }

    @Test
    fun `streak break retains legitimate rank while deleting logs revokes unearned rank`() {
        val today = LocalDate.of(2026, 5, 1)
        val habit = dailyHabit(startDate = today.minusDays(60))

        // 30 genuine days ending 5 days ago (broken streak right now, but earned 30d rank)
        val logs = completedLogs(1L, today.minusDays(5), 30)
        val earned = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            today = today
        )
        assertThat(earned.state.highestEarnedRank).isEqualTo(DisciplineRank.DISCIPLINED)
        assertThat(earned.state.currentQualifyingStreak).isEqualTo(0)

        val afterBreak = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            persistedRawRecords = earned.reconciledRecords,
            today = today
        )
        assertThat(afterBreak.state.highestEarnedRank).isEqualTo(DisciplineRank.DISCIPLINED)

        // Undoing completion logs down to 5 days revokes unearned rank
        val reducedLogs = logs.take(5)
        val afterUndo = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = reducedLogs,
            persistedRawRecords = earned.reconciledRecords,
            today = today
        )
        assertThat(afterUndo.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(afterUndo.state.unlockedBadges).isEmpty()
    }

    @Test
    fun `streak intelligence differentiates all 8 day states and blocks future or rescued inflation`() {
        val today = LocalDate.of(2026, 4, 15)
        // Habit scheduled Monday–Saturday (Sunday bit 64 omitted -> REST_DAY)
        val weekdayMask = 0b0111111
        val start = LocalDate.of(2026, 4, 1)
        val habit = HabitEntity(
            id = 7L,
            name = "Morning Run",
            type = HabitType.NUMERICAL,
            targetValue = 5.0,
            unit = "km",
            scheduleType = ScheduleType.SELECTED_WEEKDAYS,
            scheduleDaysMask = weekdayMask,
            startDateIso = start.toString(),
            createdAtMillis = start.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )

        val logs = listOf(
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-06", state = HabitDayState.COMPLETED, recordedValue = 5.0),
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-07", state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 2.0),
            // 2026-04-08 (Wed): MISSED (no log)
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-09", state = HabitDayState.INTENTIONALLY_SKIPPED),
            // 2026-04-10 (Fri): RESCUED via policy below
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-11", state = HabitDayState.COMPLETED, recordedValue = 5.0),
            // 2026-04-12 (Sun): REST_DAY
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-13", state = HabitDayState.COMPLETED, recordedValue = 5.0),
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-14", state = HabitDayState.COMPLETED, recordedValue = 5.0),
            // 2026-04-15 (Wed = today): PENDING -> TODAY
            // 2026-04-20 (Future): future log must be ignored!
            HabitLogEntity(habitId = 7L, dateIso = "2026-04-20", state = HabitDayState.COMPLETED, recordedValue = 5.0)
        )

        val enabledRescue = object : StreakRescuePolicy {
            override val isEnabled: Boolean = true
            override fun canRescueDate(
                date: LocalDate,
                today: LocalDate,
                rescuedDates: Set<LocalDate>,
                genuineQualifyingDates: Set<LocalDate>
            ): Boolean = true
        }

        val summary = StreakIntelligenceEngine.analyze(
            habits = listOf(habit),
            logs = logs,
            rescuedDateIsos = setOf("2026-04-10"),
            selectedMonth = YearMonth.of(2026, 4),
            today = today,
            rescuePolicy = enabledRescue
        )

        val byIso = summary.currentMonthCalendar.days.associateBy { it.dateIso }
        assertThat(byIso["2026-04-06"]?.status).isEqualTo(StreakDayStatus.COMPLETED)
        assertThat(byIso["2026-04-07"]?.status).isEqualTo(StreakDayStatus.PARTIAL)
        assertThat(byIso["2026-04-08"]?.status).isEqualTo(StreakDayStatus.MISSED)
        assertThat(byIso["2026-04-09"]?.status).isEqualTo(StreakDayStatus.INTENTIONALLY_SKIPPED)
        assertThat(byIso["2026-04-10"]?.status).isEqualTo(StreakDayStatus.RESCUED)
        assertThat(byIso["2026-04-12"]?.status).isEqualTo(StreakDayStatus.REST_DAY)
        assertThat(byIso["2026-04-15"]?.status).isEqualTo(StreakDayStatus.TODAY)
        assertThat(byIso["2026-04-20"]?.status).isEqualTo(StreakDayStatus.FUTURE)

        assertThat(summary.totalQualifyingDays).isEqualTo(4)
        assertThat(summary.lastSevenDays).hasSize(7)
        assertThat(summary.longestStreakRange).isNotNull()
        assertThat(summary.longestStreakRange?.startDateIso).isEqualTo("2026-04-11")
        assertThat(summary.longestStreakRange?.endDateIso).isEqualTo("2026-04-14")

        val grid = StreakIntelligenceEngine.buildMonthGrid(summary.currentMonthCalendar, DayOfWeek.MONDAY)
        assertThat(grid.size % 7).isEqualTo(0)
        assertThat(grid[0]).isNull()
        assertThat(grid[1]).isNull()
        assertThat(grid[2]?.dateIso).isEqualTo("2026-04-01")
    }

    @Test
    fun `clock rollback is detected and future date logs never grant milestones`() {
        val today = LocalDate.of(2026, 4, 10)
        val futureObserved = LocalDate.of(2026, 4, 25)
        val habit = dailyHabit(startDate = LocalDate.of(2026, 1, 1))
        val futureLogs = (1..10).map { offset ->
            HabitLogEntity(habitId = 1L, dateIso = today.plusDays(offset.toLong()).toString(), state = HabitDayState.COMPLETED)
        }

        val summary = StreakIntelligenceEngine.analyze(
            habits = listOf(habit),
            logs = futureLogs,
            today = today,
            highestObservedDate = futureObserved
        )
        assertThat(summary.isClockRollbackDetected).isTrue()
        assertThat(summary.totalQualifyingDays).isEqualTo(0)
        assertThat(summary.currentExecutionStreak).isEqualTo(0)
    }

    @Test
    fun `temporary pass activation prevents replay, expires accurately, and honors verification boundary`() = runBlocking {
        val now = 1_700_000_000_000L
        val today = LocalDate.of(2026, 6, 1)
        val habit = dailyHabit(startDate = today.minusDays(200))
        val logs = completedLogs(1L, today, 120)

        val ranking = DisciplineRankingEngine.evaluate(listOf(habit), logs, today = today).state
        assertThat(ranking.highestEarnedRank).isEqualTo(DisciplineRank.ASCENDANT)

        db.habitDao().insertAll(listOf(habit))
        db.habitLogDao().insertAll(logs)
        val initialRecords = RewardsEngine.reconcileRecords(
            existingRecords = emptyList(),
            rankingState = ranking,
            entitlementState = EntitlementResolver.resolve(emptyList(), nowMillis = now),
            nowMillis = now
        )
        db.rewardDao().upsertAll(initialRecords)

        val prodRepo = ExecutingRepository(db, FixedExecutingClock(Instant.ofEpochMilli(now)))
        val prodClaim = prodRepo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_120D_PREMIUM_LITE,
            entitlementAuthority = ProductionEntitlementAuthority,
            verificationProvider = ProductionRewardVerificationProvider
        )
        assertThat(prodClaim).isInstanceOf(RewardClaimResult.PendingVerification::class.java)
        val prodEnt = EntitlementResolver.resolve(db.rewardDao().getAllRewards(), nowMillis = now)
        assertThat(prodEnt.effectiveTier).isEqualTo(AccessTier.FREE)

        val trustedVerifier = object : RewardVerificationProvider {
            override val isTrustedAuthorityAvailable: Boolean = true
            override suspend fun verifyRewardClaim(request: RewardClaimVerificationRequest) =
                RewardClaimVerificationOutcome.Verified("proof-120d", request.requestedAtMillis)
        }
        val trustedAuthority = object : EntitlementAuthority {
            override val isTrustedAuthorityAvailable: Boolean = true
            override fun authorizeBillingGrant(grant: EntitlementGrant, nowMillis: Long) = grant
            override fun authorizeTemporaryRewardGrant(
                record: RewardRecordEntity,
                nowMillis: Long
            ): EntitlementGrant? {
                val tier = record.entitlementTier ?: return null
                return EntitlementGrant(
                    grantId = record.rewardId,
                    sourceType = EntitlementSourceType.EARNED_MILESTONE_REWARD,
                    tier = tier,
                    startsAtMillis = record.activatedAtMillis ?: 0L,
                    expiresAtMillis = record.expiresAtMillis,
                    verificationProofId = record.verificationProofId
                )
            }
        }

        db.rewardDao().upsertAll(initialRecords)
        val consumed = linkedSetOf<String>()
        val trustedRepo = ExecutingRepository(db, FixedExecutingClock(Instant.ofEpochMilli(now)))
        val firstClaim = trustedRepo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_120D_PREMIUM_LITE,
            consumedRewardClaims = consumed,
            entitlementAuthority = trustedAuthority,
            verificationProvider = trustedVerifier,
            onClaimConsumed = { consumed.add(it) }
        )
        assertThat(firstClaim).isInstanceOf(RewardClaimResult.Activated::class.java)

        val duplicateClaim = trustedRepo.claimTemporaryPremiumReward(
            rewardId = RewardRegistry.REWARD_120D_PREMIUM_LITE,
            consumedRewardClaims = consumed,
            entitlementAuthority = trustedAuthority,
            verificationProvider = trustedVerifier
        )
        assertThat(duplicateClaim).isInstanceOf(RewardClaimResult.AlreadyClaimed::class.java)

        val activeEnt = EntitlementResolver.resolve(
            db.rewardDao().getAllRewards(),
            authority = trustedAuthority,
            nowMillis = now + 5 * EntitlementResolver.MILLIS_PER_DAY
        )
        assertThat(activeEnt.effectiveTier).isEqualTo(AccessTier.PREMIUM_LITE)

        val expiredRecords = RewardsEngine.reconcileRecords(
            existingRecords = db.rewardDao().getAllRewards(),
            rankingState = ranking,
            entitlementState = EntitlementResolver.resolve(emptyList()),
            consumedRewardClaims = consumed,
            nowMillis = now + 15 * EntitlementResolver.MILLIS_PER_DAY
        )
        assertThat(expiredRecords.first { it.rewardId == RewardRegistry.REWARD_120D_PREMIUM_LITE }.status)
            .isEqualTo(RewardLifecycleStatus.EXPIRED)
    }

    @Test
    fun `featured badge showcase keeps actual rank visible and blocks locked equips across backup restore`() = runBlocking {
        val today = LocalDate.of(2026, 5, 1)
        val habit = dailyHabit(startDate = today.minusDays(90))
        val logs = completedLogs(1L, today, 30)
        val ranking = DisciplineRankingEngine.evaluate(listOf(habit), logs, today = today).state
        val snapshot = RewardsEngine.buildSnapshot(emptyList(), nowMillis = 1_000L)

        val equippedModel = RankHeaderDisplayModel.from(
            rankingState = ranking,
            rewardsSnapshot = snapshot,
            featuredRank = DisciplineRank.INITIATE
        )
        assertThat(equippedModel.rank).isEqualTo(DisciplineRank.DISCIPLINED)
        assertThat(equippedModel.displayRank).isEqualTo(DisciplineRank.INITIATE)

        val lockedAttemptModel = RankHeaderDisplayModel.from(
            rankingState = ranking,
            rewardsSnapshot = snapshot,
            featuredRank = DisciplineRank.THE_EXECUTOR
        )
        assertThat(lockedAttemptModel.displayRank).isEqualTo(DisciplineRank.DISCIPLINED)

        prefs.update {
            it.copy(
                rankUnlockRecords = mapOf(
                    DisciplineRank.INITIATE.id to "2026-04-08|1000",
                    DisciplineRank.DISCIPLINED.id to "2026-05-01|2000"
                ),
                featuredBadgeRankId = DisciplineRank.THE_EXECUTOR.id
            )
        }
        val exportedJson = BackupManager.createBackupJson(db, prefs)
        val restoreResult = BackupManager.restoreFromJson(exportedJson, db, prefs)
        assertThat(restoreResult.isSuccess).isTrue()
        val restoredSettings = prefs.getSnapshot()
        assertThat(restoredSettings.featuredBadgeRankId).isEmpty()
    }

    @Test
    fun `celebration display model and deduplication preserve simultaneous milestone order`() {
        val today = LocalDate.of(2026, 6, 1)
        val habit = dailyHabit(startDate = today.minusDays(60))
        val eval = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = completedLogs(1L, today, 35),
            today = today
        )
        assertThat(eval.state.newlyUnlockedRanks)
            .containsExactly(DisciplineRank.INITIATE, DisciplineRank.DISCIPLINED)
            .inOrder()

        val celebrated = setOf(DisciplineRank.INITIATE.id)
        val pendingQueue = eval.state.newlyUnlockedRanks
            .filter { it.id !in celebrated }
            .sortedBy { it.tier }
        assertThat(pendingQueue).containsExactly(DisciplineRank.DISCIPLINED)

        val displayModel = RankCelebrationDisplayModel.from(DisciplineRank.DISCIPLINED)
        assertThat(displayModel.headerLabel).isEqualTo("RANK II · DISCIPLINED")
        assertThat(displayModel.earnedRewards).isNotEmpty()
    }

    @Test
    fun `local PNG achievement share card exports exact Story and Square dimensions without leaking private data`() {
        val data = AchievementShareCardData(
            rank = DisciplineRank.SOVEREIGN,
            currentStreakDays = 184,
            genuineQualifyingDays = 180,
            bestGenuineStreakDays = 184,
            showMaxAura = false,
            includeStreakNumbers = true
        )

        val storyBitmap = AchievementShareCardGenerator.renderBitmap(data, ShareCardFormat.STORY, scaleDivisor = 1)
        assertThat(storyBitmap.width).isEqualTo(1080)
        assertThat(storyBitmap.height).isEqualTo(1920)
        storyBitmap.recycle()

        val squareBitmap = AchievementShareCardGenerator.renderBitmap(data, ShareCardFormat.SQUARE, scaleDivisor = 1)
        assertThat(squareBitmap.width).isEqualTo(1080)
        assertThat(squareBitmap.height).isEqualTo(1080)
        squareBitmap.recycle()

        val uri = AchievementShareCardGenerator.generatePngShareUri(
            context = context,
            data = data,
            format = ShareCardFormat.SQUARE
        )
        assertThat(uri.toString()).contains("fileprovider")
        val reportDir = File(context.cacheDir, "reports")
        val generated = reportDir.listFiles()?.firstOrNull { it.name.startsWith("executing_rank_rank_6_sovereign_square_") }
        assertThat(generated).isNotNull()
        assertThat(generated!!.length()).isGreaterThan(0L)
    }

    @Test
    fun `phase 5k calendar respects weekStartDay, preserves today completion, separates pre-start days, and aligns consistency`() {
        assertThat(AppSettings(weekStartDay = 1).resolvedFirstDayOfWeek(Locale.US)).isEqualTo(DayOfWeek.MONDAY)
        assertThat(AppSettings(weekStartDay = 7).resolvedFirstDayOfWeek(Locale.UK)).isEqualTo(DayOfWeek.SUNDAY)
        assertThat(AppSettings(weekStartDay = 0).resolvedFirstDayOfWeek(Locale.US)).isEqualTo(DayOfWeek.SUNDAY)
        assertThat(AppSettings(weekStartDay = 0).resolvedFirstDayOfWeek(Locale.UK)).isEqualTo(DayOfWeek.MONDAY)

        // Registration starts April 10; today April 14 is completed.
        val today = LocalDate.of(2026, 4, 14)
        val start = LocalDate.of(2026, 4, 10)
        val habit = dailyHabit(startDate = start)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-04-10", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1L, dateIso = "2026-04-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // 2026-04-12 missed, 2026-04-13 missed
            HabitLogEntity(habitId = 1L, dateIso = "2026-04-14", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val summary = StreakIntelligenceEngine.analyze(
            habits = listOf(habit),
            logs = logs,
            selectedMonth = YearMonth.of(2026, 4),
            today = today
        )
        val byIso = summary.currentMonthCalendar.days.associateBy { it.dateIso }

        // Pre-registration date (April 5) must never be flagged as MISSED
        assertThat(byIso["2026-04-05"]?.isBeforeUserHistory).isTrue()
        assertThat(byIso["2026-04-05"]?.status).isNotEqualTo(StreakDayStatus.MISSED)

        // Today completed keeps COMPLETED status while isToday flag stays true
        assertThat(byIso["2026-04-14"]?.isToday).isTrue()
        assertThat(byIso["2026-04-14"]?.status).isEqualTo(StreakDayStatus.COMPLETED)

        // Sunday-first grid for April 2026 (April 1 = Wed -> 3 leading blanks vs 2 for Monday-first)
        val sundayGrid = StreakIntelligenceEngine.buildMonthGrid(summary.currentMonthCalendar, DayOfWeek.SUNDAY)
        assertThat(sundayGrid[0]).isNull()
        assertThat(sundayGrid[1]).isNull()
        assertThat(sundayGrid[2]).isNull()
        assertThat(sundayGrid[3]?.dateIso).isEqualTo("2026-04-01")

        // Consistency alignment with ExecutionStatsCalculator(includePendingAsScheduled = false)
        val expectedHabitRate = ExecutionStatsCalculator.summarizeRange(
            habits = listOf(habit),
            logs = logs,
            startDate = LocalDate.of(2026, 4, 1),
            endDate = today,
            today = today,
            includePendingAsScheduled = false
        ).ratePercent
        assertThat(summary.currentMonthCalendar.habitConsistencyPercent).isEqualTo(expectedHabitRate)
        assertThat(summary.currentMonthCalendar.consistencyPercent).isEqualTo(60)
    }

    @Test
    fun `phase 5k max aura toggle, reward durations, share guard, and cache cleanup work as expected`() = runBlocking {
        // Exact temporary Premium pass durations
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_30D_FULL_PREMIUM)?.durationDays).isEqualTo(7)
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_120D_PREMIUM_LITE)?.durationDays).isEqualTo(14)
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_120D_PREMIUM_LITE)?.entitlementTier).isEqualTo(AccessTier.PREMIUM_LITE)
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_180D_FULL_PREMIUM)?.durationDays).isEqualTo(14)
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_180D_FULL_PREMIUM)?.entitlementTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(RewardRegistry.findById(RewardRegistry.REWARD_365D_FULL_PREMIUM)?.durationDays).isEqualTo(30)

        // Max Aura toggle respects eligibility + user preference
        val today = LocalDate.of(2026, 6, 1)
        val habit = dailyHabit(startDate = today.minusDays(400))
        val eval365 = DisciplineRankingEngine.evaluate(listOf(habit), completedLogs(1L, today, 365), today = today).state
        val records365 = RewardsEngine.reconcileRecords(emptyList(), eval365, EntitlementResolver.resolve(emptyList()), nowMillis = 10_000L)
        val snap365 = RewardsEngine.buildSnapshot(records365, 10_000L)

        val enabledHeader = RankHeaderDisplayModel.from(eval365, snap365, maxAuraEnabled = true)
        val disabledHeader = RankHeaderDisplayModel.from(eval365, snap365, maxAuraEnabled = false)
        assertThat(enabledHeader.hasMaxAuraHolder).isTrue()
        assertThat(disabledHeader.hasMaxAuraHolder).isFalse()

        // Locked/unranked badges cannot be shared as earned
        assertThat(
            AchievementShareCardGenerator.canShareAsEarned(
                DisciplineRank.UNRANKED,
                setOf(DisciplineRank.INITIATE)
            )
        ).isFalse()
        assertThat(
            AchievementShareCardGenerator.canShareAsEarned(
                DisciplineRank.THE_EXECUTOR,
                setOf(DisciplineRank.INITIATE)
            )
        ).isFalse()

        var rejectedUnranked = false
        try {
            AchievementShareCardGenerator.generatePngShareUri(
                context = context,
                data = AchievementShareCardData(
                    rank = DisciplineRank.UNRANKED,
                    currentStreakDays = 0,
                    genuineQualifyingDays = 0,
                    bestGenuineStreakDays = 0,
                    showMaxAura = false
                ),
                format = ShareCardFormat.SQUARE
            )
        } catch (_: IllegalArgumentException) {
            rejectedUnranked = true
        }
        assertThat(rejectedUnranked).isTrue()

        // Edition cards + earned date render across all 6 editions & stale temporary share PNGs clean up
        AppEdition.entries.forEach { edition ->
            val bmp = AchievementShareCardGenerator.renderBitmap(
                data = AchievementShareCardData(
                    rank = DisciplineRank.ELITE,
                    currentStreakDays = 92,
                    genuineQualifyingDays = 90,
                    bestGenuineStreakDays = 92,
                    showMaxAura = false,
                    unlockedDateIso = "2026-05-20",
                    edition = edition
                ),
                format = ShareCardFormat.STORY,
                scaleDivisor = 2
            )
            assertThat(bmp.width).isEqualTo(540)
            assertThat(bmp.height).isEqualTo(960)
            bmp.recycle()
        }

        val tempDir = File(context.cacheDir, "reports_cleanup_test").apply { mkdirs() }
        val stale = File(tempDir, "executing_rank_rank_1_initiate_square_1.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(1_000L)
        }
        val active = File(tempDir, "executing_rank_rank_4_elite_story_999.png").apply {
            writeBytes(byteArrayOf(4, 5, 6))
            setLastModified(100_000_000L)
        }
        val cleaned = AchievementShareCardGenerator.cleanupOldShareCards(
            dir = tempDir,
            keepFile = active,
            nowMillis = 100_000_000L + 48L * 60L * 60L * 1000L
        )
        assertThat(cleaned).isEqualTo(1)
        assertThat(stale.exists()).isFalse()
        assertThat(active.exists()).isTrue()
        tempDir.deleteRecursively()

        // Snapshot equality across different clock ticks when records are unchanged
        assertThat(RewardsEngine.buildSnapshot(emptyList(), 1_000L))
            .isEqualTo(RewardsEngine.buildSnapshot(emptyList(), 999_999L))
    }
}
