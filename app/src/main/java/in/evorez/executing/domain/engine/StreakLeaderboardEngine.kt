package `in`.evorez.executing.domain.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Real streak-based leaderboard, replacing the idea of "rank tier = position".
 *
 * Rules, in the order they are applied (the first difference decides the position):
 *  1. current genuine streak — [ExecutionStreakSummary.currentUninterruptedStreak], so a rescued day
 *     never lifts anybody;
 *  2. longest genuine streak — rewards consistency over one lucky run;
 *  3. qualifying days — lifetime depth;
 *  4. period score — the same window the caller passes in;
 *  5. most recent qualifying day — fresher streaks win a dead heat;
 *  6. participant id — the final, stable tie-break, so the board never reshuffles between two equally
 *     good players when the list is re-read.
 *
 * A streak stays on the board for [ACTIVE_WINDOW_DAYS] days after its last qualifying day (owner rule,
 * 2026-12-24): the day it breaks and the next one still count as a grace period, so one missed evening
 * does not throw somebody off the board. Miss the second day as well and the streak is parked in
 * [StreakLeaderboard.inactive] — a 60-day streak that ended in March must not sit above somebody who
 * is on day 3 today.
 */
enum class LeaderboardTieBreak { STREAK, LONGEST_STREAK, QUALIFYING_DAYS, PERIOD_SCORE, LAST_QUALIFYING_DATE, STABLE_ID }

data class LeaderboardEntrant(
    val participantId: String,
    val displayName: String,
    val streak: ExecutionStreakSummary,
    val periodScore: Int = 0,
    val isSelf: Boolean = false
)

data class LeaderboardRow(
    val rank: Int,
    val participantId: String,
    val displayName: String,
    val streakDays: Int,
    val longestStreakDays: Int,
    val qualifyingDays: Int,
    val periodScore: Int,
    val lastQualifyingDateIso: String?,
    val isSelf: Boolean,
    /** Which rule put this row where it is, compared with the row above it. */
    val decidedBy: LeaderboardTieBreak
)

data class StreakLeaderboard(
    val rows: List<LeaderboardRow>,
    val inactiveRows: List<LeaderboardRow>,
    val selfRank: Int?,
    val activeWindowDays: Int
) {
    val isEmpty: Boolean get() = rows.isEmpty() && inactiveRows.isEmpty()
    val participantCount: Int get() = rows.size + inactiveRows.size
}

object StreakLeaderboardEngine {

    /**
     * Owner rule, 2026-12-24: a streak stays active for two days after its last qualifying day.
     * Day 0 = today, day 1 = yesterday, day 2 = the grace day. Day 3 is off the board.
     */
    const val ACTIVE_WINDOW_DAYS = 2

    fun rank(
        entrants: List<LeaderboardEntrant>,
        today: LocalDate,
        activeWindowDays: Int = ACTIVE_WINDOW_DAYS
    ): StreakLeaderboard {
        val parsed = entrants.map { it to it.streak.lastQualifyingDateIso?.let(::parseDateOrNull) }
        val (live, parked) = parsed.partition { (_, last) ->
            isLive(last, today, activeWindowDays)
        }

        val ordered = live.map { it.first }.sortedWith(comparator())
        val rows = ordered.mapIndexed { index, entrant ->
            row(index + 1, entrant, decidedBy = decisionAgainst(ordered.getOrNull(index - 1), entrant))
        }
        val inactive = parked
            .map { it.first }
            .sortedWith(comparator())
            .mapIndexed { index, entrant ->
                row(rows.size + index + 1, entrant, decidedBy = LeaderboardTieBreak.STREAK)
            }

        return StreakLeaderboard(
            rows = rows,
            inactiveRows = inactive,
            selfRank = rows.firstOrNull { it.isSelf }?.rank,
            activeWindowDays = activeWindowDays
        )
    }

    /** Builds the single entry the app can prove locally: the signed-in user. */
    fun selfEntry(
        participantId: String,
        displayName: String,
        streak: ExecutionStreakSummary,
        periodScore: Int = 0
    ): LeaderboardEntrant = LeaderboardEntrant(
        participantId = participantId,
        displayName = displayName,
        streak = streak,
        periodScore = periodScore,
        isSelf = true
    )

    private fun row(rank: Int, entrant: LeaderboardEntrant, decidedBy: LeaderboardTieBreak): LeaderboardRow =
        LeaderboardRow(
            rank = rank,
            participantId = entrant.participantId,
            displayName = entrant.displayName,
            // rescued days are subtracted, not trusted
            streakDays = (entrant.streak.currentUninterruptedStreak - entrant.streak.rescuedDaysCount)
                .coerceAtLeast(0)
                .coerceAtMost(entrant.streak.currentExecutionStreak),
            longestStreakDays = entrant.streak.longestExecutionStreak,
            qualifyingDays = entrant.streak.totalQualifyingDays,
            periodScore = entrant.periodScore.coerceAtLeast(0),
            lastQualifyingDateIso = entrant.streak.lastQualifyingDateIso,
            isSelf = entrant.isSelf,
            decidedBy = decidedBy
        )

    private fun comparator(): Comparator<LeaderboardEntrant> = Comparator { a, b ->
        compareEntrants(a, b)
    }

    private fun compareEntrants(a: LeaderboardEntrant, b: LeaderboardEntrant): Int {
        streakOf(a).compareTo(streakOf(b)).let { if (it != 0) return -it }
        a.streak.longestExecutionStreak.compareTo(b.streak.longestExecutionStreak).let { if (it != 0) return -it }
        a.streak.totalQualifyingDays.compareTo(b.streak.totalQualifyingDays).let { if (it != 0) return -it }
        a.periodScore.compareTo(b.periodScore).let { if (it != 0) return -it }
        // compareDates already means "more recent first" (negative when a is newer), so it must
        // not be negated again — that inversion put yesterday above today on a tie.
        compareDates(a.streak.lastQualifyingDateIso, b.streak.lastQualifyingDateIso).let { if (it != 0) return it }
        // the last rule: a stable id, so two identical players keep a fixed order
        return a.participantId.compareTo(b.participantId)
    }

    private fun streakOf(e: LeaderboardEntrant): Int =
        (e.streak.currentUninterruptedStreak - e.streak.rescuedDaysCount)
            .coerceAtLeast(0)
            .coerceAtMost(e.streak.currentExecutionStreak)

    private fun compareDates(a: String?, b: String?): Int {
        val da = a?.let(::parseDateOrNull)
        val db = b?.let(::parseDateOrNull)
        return when {
            da == null && db == null -> 0
            da == null -> 1      // a missing date sorts last
            db == null -> -1
            else -> -da.compareTo(db)   // the more recent date sorts first
        }
    }

    private fun decisionAgainst(previous: LeaderboardEntrant?, current: LeaderboardEntrant): LeaderboardTieBreak {
        if (previous == null) return LeaderboardTieBreak.STREAK
        return when {
            streakOf(previous) != streakOf(current) -> LeaderboardTieBreak.STREAK
            previous.streak.longestExecutionStreak != current.streak.longestExecutionStreak ->
                LeaderboardTieBreak.LONGEST_STREAK
            previous.streak.totalQualifyingDays != current.streak.totalQualifyingDays ->
                LeaderboardTieBreak.QUALIFYING_DAYS
            previous.periodScore != current.periodScore -> LeaderboardTieBreak.PERIOD_SCORE
            previous.streak.lastQualifyingDateIso != current.streak.lastQualifyingDateIso ->
                LeaderboardTieBreak.LAST_QUALIFYING_DATE
            else -> LeaderboardTieBreak.STABLE_ID
        }
    }

    private fun isLive(last: LocalDate?, today: LocalDate, window: Int): Boolean {
        if (last == null) return false
        val age = ChronoUnit.DAYS.between(last, today)
        return age in 0..window.toLong()
    }

    private fun parseDateOrNull(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.trim()) }.getOrNull()
}
