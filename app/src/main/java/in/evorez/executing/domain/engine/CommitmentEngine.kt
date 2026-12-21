package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate

/**
 * Supportive voluntary Commitment Challenge engine:
 * - Triggers ONLY on genuine missed scheduled days (never on rest days, intentional skips, or Streak-Freeze-protected dates).
 * - Deduplicated strictly by (habitId, missedDateIso).
 * - Uses supportive, non-punitive phrasing and disables cleanly anytime.
 */
object CommitmentEngine {

    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_COMPLETED = "COMPLETED"
    const val STATUS_RESCHEDULED = "RESCHEDULED"
    const val STATUS_DISMISSED = "DISMISSED"

    fun evaluateNewCommitments(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        existingChallenges: List<CommitmentChallengeEntity>,
        protectedDateIsos: Set<String>,
        commitmentsGlobalEnabled: Boolean,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        protectedDatesByHabit: Map<Long, Set<String>> = emptyMap()
    ): List<CommitmentChallengeEntity> {
        if (!commitmentsGlobalEnabled) return emptyList()

        val logsByHabitDate = logs.associateBy { it.habitId to it.dateIso }
        val existingKeys = existingChallenges.map { it.habitId to it.missedDateIso }.toSet()
        val created = mutableListOf<CommitmentChallengeEntity>()

        // Check yesterday & day before yesterday for genuine eligible misses
        val checkDates = listOf(today.minusDays(1), today.minusDays(2))

        habits
            .filter { !it.isArchived && it.commitmentEnabled && it.commitmentText.isNotBlank() }
            .forEach { habit ->
                val habitProtected = protectedDatesByHabit[habit.id] ?: protectedDateIsos
                for (missedDate in checkDates) {
                    val missedIso = missedDate.toString()
                    if (missedIso in habitProtected) continue
                    if ((habit.id to missedIso) in existingKeys) continue

                    val state = HabitScheduleEngine.resolveDayState(
                        habit = habit,
                        date = missedDate,
                        log = logsByHabitDate[habit.id to missedIso],
                        today = today
                    )
                    if (state == HabitDayState.MISSED) {
                        val deadlineDays = habit.commitmentDeadlineDays.coerceIn(1, 14)
                        val deadlineIso = today.plusDays((deadlineDays - 1).toLong()).toString()
                        created += CommitmentChallengeEntity(
                            habitId = habit.id,
                            habitNameSnapshot = habit.name,
                            missedDateIso = missedIso,
                            commitmentText = habit.commitmentText.trim(),
                            deadlineDateIso = deadlineIso,
                            status = STATUS_ACTIVE,
                            reminderSent = false,
                            triggeredAtMillis = nowMillis,
                            resolvedAtMillis = null,
                            updatedAtMillis = nowMillis
                        )
                        break // At most one new commitment per habit per evaluation cycle
                    }
                }
            }
        return created
    }

    fun supportivePromptFor(challenge: CommitmentChallengeEntity): String =
        "Reset option for ${challenge.habitNameSnapshot}: ${challenge.commitmentText}"

    fun completeChallenge(
        challenge: CommitmentChallengeEntity,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity = challenge.copy(
        status = STATUS_COMPLETED,
        resolvedAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )

    fun rescheduleChallenge(
        challenge: CommitmentChallengeEntity,
        extraDays: Int = 1,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity {
        val currentDeadline = challenge.deadlineDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
        val base = if (currentDeadline.isBefore(today)) today else currentDeadline
        val nextDeadline = base.plusDays(extraDays.coerceIn(1, 7).toLong()).toString()
        return challenge.copy(
            status = STATUS_RESCHEDULED,
            deadlineDateIso = nextDeadline,
            updatedAtMillis = nowMillis
        )
    }

    fun dismissChallenge(
        challenge: CommitmentChallengeEntity,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity = challenge.copy(
        status = STATUS_DISMISSED,
        resolvedAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )
}
