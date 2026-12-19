package `in`.evorez.executing.domain.engine

/**
 * Clean preparation boundary for future server-verified competitive scores and leaderboards.
 *
 * Personal discipline ranks ([DisciplineRank] / [DisciplineRankingState]) remain strictly local
 * and independent from any online leaderboard. No authentication, cloud storage, or network
 * calls are implemented in Phase 02.
 */
data class CompetitiveScoreSubmission(
    val periodStartIso: String,
    val periodEndIso: String,
    val genuineQualifyingDays: Int,
    val uninterruptedGenuineStreak: Int,
    val genuineExecutionScore: Int,
    val personalDisciplineRankId: String,
    val includesRescuedDays: Boolean = false
)

sealed interface CompetitiveScoreVerificationResult {
    data object FeatureDisabled : CompetitiveScoreVerificationResult
    data class Rejected(val reason: String) : CompetitiveScoreVerificationResult
    data class Verified(val snapshot: ServerVerifiedScoreSnapshot) : CompetitiveScoreVerificationResult
}

data class ServerVerifiedScoreSnapshot(
    val verifiedExecutionScore: Int,
    val verifiedGenuineStreak: Int,
    val verifiedAtEpochMs: Long,
    val verificationSource: String
)

interface CompetitiveScoreVerificationContract {
    val isEnabled: Boolean

    fun prepareSubmission(
        streakSummary: ExecutionStreakSummary,
        rankingState: DisciplineRankingState,
        periodScore: PeriodExecutionScore?
    ): CompetitiveScoreSubmission

    suspend fun submitForVerification(
        submission: CompetitiveScoreSubmission
    ): CompetitiveScoreVerificationResult
}

interface GlobalLeaderboardGateway {
    val isAvailable: Boolean

    suspend fun fetchLeaderboardStatus(): GlobalLeaderboardStatus
}

sealed interface GlobalLeaderboardStatus {
    data object Disabled : GlobalLeaderboardStatus
    data class Ready(val totalParticipants: Int) : GlobalLeaderboardStatus
}

object DisabledCompetitiveScoreVerifier : CompetitiveScoreVerificationContract {
    override val isEnabled: Boolean = false

    override fun prepareSubmission(
        streakSummary: ExecutionStreakSummary,
        rankingState: DisciplineRankingState,
        periodScore: PeriodExecutionScore?
    ): CompetitiveScoreSubmission {
        // Competitive payloads strictly exclude rescued days and rely only on genuine execution.
        return CompetitiveScoreSubmission(
            periodStartIso = periodScore?.startDateIso.orEmpty(),
            periodEndIso = periodScore?.endDateIso.orEmpty(),
            genuineQualifyingDays = streakSummary.totalQualifyingDays,
            uninterruptedGenuineStreak = streakSummary.currentUninterruptedStreak,
            genuineExecutionScore = (periodScore?.totalScore ?: 0).coerceAtLeast(0),
            personalDisciplineRankId = rankingState.highestEarnedRank.id,
            includesRescuedDays = false
        )
    }

    override suspend fun submitForVerification(
        submission: CompetitiveScoreSubmission
    ): CompetitiveScoreVerificationResult = CompetitiveScoreVerificationResult.FeatureDisabled
}

object DisabledGlobalLeaderboardGateway : GlobalLeaderboardGateway {
    override val isAvailable: Boolean = false

    override suspend fun fetchLeaderboardStatus(): GlobalLeaderboardStatus =
        GlobalLeaderboardStatus.Disabled
}
