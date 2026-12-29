package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.CompetitiveScoreVerificationResult
import `in`.evorez.executing.domain.engine.DisabledCompetitiveScoreVerifier
import `in`.evorez.executing.domain.engine.DisabledGlobalLeaderboardGateway
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.GlobalLeaderboardStatus
import `in`.evorez.executing.domain.engine.PeriodExecutionScore
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Leaderboards are an **eliminated** feature. The contract in the tree exists so a future server-verified
 * board has a seam to plug into, and it must stay inert until someone deliberately implements it:
 * nothing may be submitted, nothing may be fetched, and the payload must never include rescued days
 * (a "rescued" day is a streak repair, and counting it would be a false competitive claim).
 *
 * This is the last engine in `domain/engine` that had no test pointing at it.
 */
class LeaderboardEliminationTest {

    private val streak = ExecutionStreakSummary(
        totalQualifyingDays = 12,
        currentUninterruptedStreak = 4
    )

    private val ranking = DisciplineRankingState()

    private val period = PeriodExecutionScore(
        startDateIso = "2026-12-01",
        endDateIso = "2026-12-24",
        totalScore = 87,
        habitScore = 50,
        priorityScore = 30,
        reflectionScore = 7,
        habitPointsContributed = 50,
        priorityPointsContributed = 30,
        reflectionPointsContributed = 7,
        scheduledHabitsCount = 10,
        completedHabitsCount = 10,
        prioritiesCount = 3,
        completedPrioritiesCount = 3,
        loggedDaysCount = 20,
        elapsedDaysCount = 24,
        baseWeights = ExecutionScoreWeights(),
        effectiveHabitWeight = 50,
        effectivePriorityWeight = 30,
        effectiveReflectionWeight = 20,
        explanation = "test fixture"
    )

    @Test
    fun `the production verifier is disabled`() {
        assertThat(DisabledCompetitiveScoreVerifier.isEnabled).isFalse()
        assertThat(DisabledGlobalLeaderboardGateway.isAvailable).isFalse()
    }

    @Test
    fun `submitting a score returns FeatureDisabled and never Verified`() = runTest {
        val submission = DisabledCompetitiveScoreVerifier.prepareSubmission(streak, ranking, period)

        val result = DisabledCompetitiveScoreVerifier.submitForVerification(submission)

        assertThat(result).isInstanceOf(CompetitiveScoreVerificationResult.FeatureDisabled::class.java)
        assertThat(result).isNotInstanceOf(CompetitiveScoreVerificationResult.Verified::class.java)
    }

    @Test
    fun `the leaderboard status is always Disabled, with no participant count invented`() = runTest {
        val status = DisabledGlobalLeaderboardGateway.fetchLeaderboardStatus()

        assertThat(status).isEqualTo(GlobalLeaderboardStatus.Disabled)
        assertThat(status).isNotInstanceOf(GlobalLeaderboardStatus.Ready::class.java)
    }

    @Test
    fun `a prepared payload reports genuine days only, never rescued ones`() {
        val submission = DisabledCompetitiveScoreVerifier.prepareSubmission(streak, ranking, period)

        assertThat(submission.includesRescuedDays).isFalse()
        assertThat(submission.genuineQualifyingDays).isEqualTo(streak.totalQualifyingDays)
        assertThat(submission.uninterruptedGenuineStreak).isEqualTo(streak.currentUninterruptedStreak)
        assertThat(submission.genuineExecutionScore).isEqualTo(87)
        assertThat(submission.periodStartIso).isEqualTo("2026-12-01")
        assertThat(submission.periodEndIso).isEqualTo("2026-12-24")
    }

    @Test
    fun `a missing period yields an empty payload rather than a fabricated score`() {
        val submission = DisabledCompetitiveScoreVerifier.prepareSubmission(streak, ranking, null)

        assertThat(submission.periodStartIso).isEmpty()
        assertThat(submission.periodEndIso).isEmpty()
        assertThat(submission.genuineExecutionScore).isEqualTo(0)
        assertThat(submission.includesRescuedDays).isFalse()
    }
}
