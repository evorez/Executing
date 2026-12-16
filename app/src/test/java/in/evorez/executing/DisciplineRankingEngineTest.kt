package `in`.evorez.executing

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.DisabledCompetitiveScoreVerifier
import `in`.evorez.executing.domain.engine.DisabledGlobalLeaderboardGateway
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.GlobalLeaderboardStatus
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DisciplineRankingEngineTest {

    private fun buildConsecutiveLogs(
        habitId: Long,
        startDate: LocalDate,
        days: Int
    ): List<HabitLogEntity> {
        return (0 until days).map { offset ->
            HabitLogEntity(
                habitId = habitId,
                dateIso = startDate.plusDays(offset.toLong()).toString(),
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0
            )
        }
    }

    @Test
    fun `every official milestone boundary resolves exact rank and next milestone data`() {
        val cases = listOf(
            0 to DisciplineRank.UNRANKED,
            6 to DisciplineRank.UNRANKED,
            7 to DisciplineRank.INITIATE,
            29 to DisciplineRank.INITIATE,
            30 to DisciplineRank.DISCIPLINED,
            59 to DisciplineRank.DISCIPLINED,
            60 to DisciplineRank.VANGUARD,
            89 to DisciplineRank.VANGUARD,
            90 to DisciplineRank.ELITE,
            119 to DisciplineRank.ELITE,
            120 to DisciplineRank.ASCENDANT,
            179 to DisciplineRank.ASCENDANT,
            180 to DisciplineRank.SOVEREIGN,
            239 to DisciplineRank.SOVEREIGN,
            240 to DisciplineRank.IMMORTAL,
            364 to DisciplineRank.IMMORTAL,
            365 to DisciplineRank.THE_EXECUTOR,
            420 to DisciplineRank.THE_EXECUTOR
        )

        val today = LocalDate.of(2026, 12, 11)
        cases.forEach { (streakDays, expectedRank) ->
            val start = if (streakDays == 0) today else today.minusDays((streakDays - 1).toLong())
            val habit = HabitEntity(id = 1L, name = "Core", startDateIso = start.toString())
            val logs = if (streakDays == 0) emptyList() else buildConsecutiveLogs(1L, start, streakDays)

            val eval = DisciplineRankingEngine.evaluate(
                habits = listOf(habit),
                logs = logs,
                today = today,
                nowMillis = 1_000_000L
            )
            val state = eval.state

            assertThat(state.highestEarnedRank).isEqualTo(expectedRank)
            assertThat(state.currentQualifyingStreak).isEqualTo(streakDays)
            assertThat(DisciplineRankRegistry.rankForStreakDays(streakDays)).isEqualTo(expectedRank)

            if (expectedRank == DisciplineRank.THE_EXECUTOR) {
                assertThat(state.nextRank).isNull()
                assertThat(state.daysRemainingToNextRank).isEqualTo(0)
                assertThat(state.progressToNextRank).isEqualTo(1f)
                assertThat(state.unlockedBadges).hasSize(8)
                assertThat(expectedRank.hasExclusiveAura).isTrue()
            } else {
                val expectedNext = DisciplineRankRegistry.nextRankAfter(expectedRank)!!
                assertThat(state.nextRank).isEqualTo(expectedNext)
                assertThat(state.daysRemainingToNextRank).isEqualTo(expectedNext.requiredDays - streakDays)
                assertThat(state.unlockedBadges).hasSize(expectedRank.tier)
            }
        }
    }

    @Test
    fun `repeated evaluation is idempotent and never awards same milestone twice`() {
        val today = LocalDate.of(2026, 12, 11)
        val start = today.minusDays(6)
        val habit = HabitEntity(id = 1L, name = "Daily", startDateIso = start.toString())
        val logs = buildConsecutiveLogs(1L, start, 7)

        val firstEval = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            persistedRawRecords = emptyMap(),
            today = today,
            nowMillis = 111_111L
        )
        assertThat(firstEval.state.newlyUnlockedRanks).containsExactly(DisciplineRank.INITIATE)
        assertThat(firstEval.state.rankUnlockDateIso).isEqualTo(today.toString())
        assertThat(firstEval.state.unlockedBadges.single().unlockedAtEpochMs).isEqualTo(111_111L)

        // Repeated evaluation later in the same day or next day must not re-award INITIATE
        val secondEval = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            persistedRawRecords = firstEval.reconciledRecords,
            today = today,
            nowMillis = 999_999L
        )
        assertThat(secondEval.state.newlyUnlockedRanks).isEmpty()
        assertThat(secondEval.state.unlockedBadges).hasSize(1)
        assertThat(secondEval.state.unlockedBadges.single().unlockedAtEpochMs).isEqualTo(111_111L)
        assertThat(secondEval.reconciledRecords).isEqualTo(firstEval.reconciledRecords)
    }

    @Test
    fun `highest legitimately earned rank stays permanently unlocked after normal streak break`() {
        val start = LocalDate.of(2026, 10, 1)
        val habit = HabitEntity(id = 1L, name = "Train", startDateIso = start.toString())
        // 35 consecutive days Oct 1 .. Nov 4 (unlocks Rank I on Oct 7, Rank II on Oct 30)
        val logsOctToNov = buildConsecutiveLogs(1L, start, 35)
        val evalDuringStreak = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logsOctToNov,
            today = LocalDate.of(2026, 11, 4),
            nowMillis = 500_000L
        )
        assertThat(evalDuringStreak.state.highestEarnedRank).isEqualTo(DisciplineRank.DISCIPLINED)

        // User misses Nov 5..Nov 10 (normal streak break), then restarts for 3 days Dec 9..Dec 11
        val restartedLogs = logsOctToNov + buildConsecutiveLogs(1L, LocalDate.of(2026, 12, 9), 3)
        val evalAfterBreak = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = restartedLogs,
            persistedRawRecords = evalDuringStreak.reconciledRecords,
            today = LocalDate.of(2026, 12, 11),
            nowMillis = 800_000L
        )

        assertThat(evalAfterBreak.state.highestEarnedRank).isEqualTo(DisciplineRank.DISCIPLINED)
        assertThat(evalAfterBreak.state.currentQualifyingStreak).isEqualTo(3)
        assertThat(evalAfterBreak.state.rankUnlockDateIso).isEqualTo("2026-10-30")
        assertThat(evalAfterBreak.state.unlockedBadges.map { it.rank })
            .containsExactly(DisciplineRank.INITIATE, DisciplineRank.DISCIPLINED)
            .inOrder()
        assertThat(evalAfterBreak.state.nextRank).isEqualTo(DisciplineRank.VANGUARD)
        assertThat(evalAfterBreak.state.daysRemainingToNextRank).isEqualTo(57)
        assertThat(evalAfterBreak.state.newlyUnlockedRanks).isEmpty()
    }

    @Test
    fun `correcting invalid or undone completion data revokes unearned rank`() {
        val today = LocalDate.of(2026, 12, 11)
        val start = today.minusDays(6)
        val habit = HabitEntity(id = 1L, name = "Focus", startDateIso = start.toString())
        val logs7Days = buildConsecutiveLogs(1L, start, 7)

        val unlocked = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs7Days,
            today = today,
            nowMillis = 250_000L
        )
        assertThat(unlocked.state.highestEarnedRank).isEqualTo(DisciplineRank.INITIATE)

        // Day 7 completion is undone / invalid log removed -> streak drops to 6
        val correctedLogs = logs7Days.filterNot { it.dateIso == today.toString() }
        val afterCorrection = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = correctedLogs,
            persistedRawRecords = unlocked.reconciledRecords,
            today = today,
            nowMillis = 260_000L
        )

        assertThat(afterCorrection.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(afterCorrection.state.unlockedBadges).isEmpty()
        assertThat(afterCorrection.state.rankUnlockDateIso).isNull()
        assertThat(afterCorrection.reconciledRecords).isEmpty()
        assertThat(afterCorrection.state.nextRank).isEqualTo(DisciplineRank.INITIATE)
        assertThat(afterCorrection.state.daysRemainingToNextRank).isEqualTo(1)
    }

    @Test
    fun `rescued days never count toward rank eligibility or milestone history`() {
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11))
        val habit = HabitEntity(id = 1L, name = "Write", startDateIso = "2026-12-04")
        // Dec 4..9 (6 days), Dec 10 missed & marked rescued, Dec 11 completed
        val logs = buildConsecutiveLogs(1L, LocalDate.of(2026, 12, 4), 6) + HabitLogEntity(
            habitId = 1L,
            dateIso = "2026-12-11",
            state = HabitDayState.COMPLETED,
            recordedValue = 1.0
        )

        // Phase 01 streak engine bridges currentExecutionStreak=7 via rescue, while genuine uninterrupted=1
        val streakSummary = StreakCalculator.calculateExecutionStreak(
            habits = listOf(habit),
            logs = logs,
            rescuedDateIsos = setOf("2026-12-10"),
            clock = clock
        )
        assertThat(streakSummary.currentExecutionStreak).isEqualTo(7)
        assertThat(streakSummary.currentUninterruptedStreak).isEqualTo(1)

        // Phase 02 ranking engine must keep user UNRANKED because Dec 10 was rescued, not genuinely completed
        val ranking = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            clock = clock
        )
        assertThat(ranking.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(ranking.state.currentQualifyingStreak).isEqualTo(1)
        assertThat(ranking.state.unlockedBadges).isEmpty()
    }

    @Test
    fun `existing user migration evaluates historical streaks accurately without fabrication`() {
        val today = LocalDate.of(2026, 12, 11)
        val start = today.minusDays(94) // 95 genuine days total (mix of habits + standalone tasks)
        val sundayRest = HabitScheduleEngine.dayBit(DayOfWeek.SUNDAY)
        val habit = HabitEntity(
            id = 1L,
            name = "Legacy Habit",
            startDateIso = start.toString(),
            restDaysMask = sundayRest
        )
        // First 90 days via habit logs, last 5 days via completed standalone tasks
        val logs = buildConsecutiveLogs(1L, start, 90)
        val tasks = (90 until 95).map { offset ->
            TaskEntity(
                id = offset.toLong(),
                title = "Priority $offset",
                dateIso = start.plusDays(offset.toLong()).toString(),
                isCompleted = true
            )
        }

        val migrated = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = logs,
            tasks = tasks,
            persistedRawRecords = emptyMap(), // Empty persisted records prior to Phase 02
            today = today,
            nowMillis = 777_000L
        )

        assertThat(migrated.state.highestEarnedRank).isEqualTo(DisciplineRank.ELITE)
        assertThat(migrated.state.unlockedBadges.map { it.rank }).containsExactly(
            DisciplineRank.INITIATE,
            DisciplineRank.DISCIPLINED,
            DisciplineRank.VANGUARD,
            DisciplineRank.ELITE
        ).inOrder()
        assertThat(migrated.state.unlockedBadges[0].unlockDateIso).isEqualTo(start.plusDays(6).toString())
        assertThat(migrated.state.unlockedBadges[1].unlockDateIso).isEqualTo(start.plusDays(29).toString())
        assertThat(migrated.state.unlockedBadges[2].unlockDateIso).isEqualTo(start.plusDays(59).toString())
        assertThat(migrated.state.unlockedBadges[3].unlockDateIso).isEqualTo(start.plusDays(89).toString())
        assertThat(migrated.state.milestoneHistory).hasSize(8)
        assertThat(migrated.state.milestoneHistory.count { it.isUnlocked }).isEqualTo(4)

        // Empty history user stays Unranked with zero fabricated data
        val emptyMigration = DisciplineRankingEngine.evaluate(
            habits = emptyList(),
            logs = emptyList(),
            tasks = emptyList(),
            persistedRawRecords = emptyMap(),
            today = today
        )
        assertThat(emptyMigration.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)
        assertThat(emptyMigration.state.totalGenuineQualifyingDays).isEqualTo(0)
        assertThat(emptyMigration.reconciledRecords).isEmpty()
    }

    @Test
    fun `persistence codec roundtrips and ignores corrupted entries safely`() {
        val raw = mapOf(
            DisciplineRank.INITIATE.id to "2026-12-01|123456",
            DisciplineRank.DISCIPLINED.id to "2026-12-24|654321",
            "unknown_rank" to "2026-12-01|100",
            DisciplineRank.VANGUARD.id to "not-a-date|999"
        )
        val decoded = DisciplineRankingEngine.decodeUnlockRecords(raw)
        assertThat(decoded.keys).containsExactly(
            DisciplineRank.INITIATE.id,
            DisciplineRank.DISCIPLINED.id
        )
        val reencoded = DisciplineRankingEngine.encodeUnlockRecords(decoded)
        assertThat(reencoded).containsEntry(DisciplineRank.INITIATE.id, "2026-12-01|123456")
        assertThat(reencoded).containsEntry(DisciplineRank.DISCIPLINED.id, "2026-12-24|654321")
    }

    @Test
    fun `badge palette assets are distinct and global leaderboard contract remains disabled`() = runTest {
        val palettePrimaries = DisciplineRankRegistry.MILESTONE_RANKS.map {
            DisciplineBadgePalette.colorsFor(it).primary
        }
        assertThat(palettePrimaries).hasSize(8)
        assertThat(DisciplineBadgePalette.drawableResFor(DisciplineRank.UNRANKED)).isNull()
        DisciplineRankRegistry.MILESTONE_RANKS.forEach { rank ->
            assertThat(DisciplineBadgePalette.drawableResFor(rank)).isNotNull()
        }

        assertThat(DisabledCompetitiveScoreVerifier.isEnabled).isFalse()
        assertThat(DisabledGlobalLeaderboardGateway.isAvailable).isFalse()
        assertThat(DisabledGlobalLeaderboardGateway.fetchLeaderboardStatus())
            .isEqualTo(GlobalLeaderboardStatus.Disabled)

        val submission = DisabledCompetitiveScoreVerifier.prepareSubmission(
            streakSummary = ExecutionStreakSummary(
                currentExecutionStreak = 12,
                totalQualifyingDays = 10,
                currentUninterruptedStreak = 4,
                rescuedDaysCount = 2
            ),
            rankingState = DisciplineRankingEngine.evaluate(emptyList(), emptyList()).state,
            periodScore = null
        )
        assertThat(submission.includesRescuedDays).isFalse()
        assertThat(submission.uninterruptedGenuineStreak).isEqualTo(4)
        assertThat(submission.genuineQualifyingDays).isEqualTo(10)
    }
}
