package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.LeaderboardTieBreak
import `in`.evorez.executing.domain.engine.StreakLeaderboardEngine
import `in`.evorez.executing.domain.engine.LeaderboardEntrant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The leaderboard is only worth having if the order is defensible. These tests pin the exact
 * tie-break chain documented on [StreakLeaderboardEngine], and pin the two things that used to be
 * wrong in the app: a rescued day lifting somebody, and a dead streak outranking a live one.
 */
class StreakLeaderboardEngineTest {

    private val today = LocalDate.of(2026, 12, 24)

    private fun entrant(
        id: String,
        streak: Int,
        longest: Int = streak,
        days: Int = streak,
        lastIso: String? = today.toString(),
        score: Int = 0,
        rescued: Int = 0,
        self: Boolean = false
    ) = LeaderboardEntrant(
        participantId = id,
        displayName = id.uppercase(),
        streak = ExecutionStreakSummary(
            currentExecutionStreak = streak,
            longestExecutionStreak = longest,
            totalQualifyingDays = days,
            lastQualifyingDateIso = lastIso,
            currentUninterruptedStreak = streak,
            rescuedDaysCount = rescued
        ),
        periodScore = score,
        isSelf = self
    )

    @Test
    fun `longer current streak wins`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(entrant("short", 3), entrant("long", 9)),
            today
        )
        assertEquals(listOf("long", "short"), board.rows.map { it.participantId })
        assertEquals(LeaderboardTieBreak.STREAK, board.rows[1].decidedBy)
    }

    @Test
    fun `equal streak falls through to longest streak`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(entrant("flat", streak = 5, longest = 5), entrant("veteran", streak = 5, longest = 40)),
            today
        )
        assertEquals(listOf("veteran", "flat"), board.rows.map { it.participantId })
        assertEquals(LeaderboardTieBreak.LONGEST_STREAK, board.rows[1].decidedBy)
    }

    @Test
    fun `equal streaks and longest fall through to qualifying days`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(
                entrant("shallow", streak = 5, longest = 5, days = 5),
                entrant("deep", streak = 5, longest = 5, days = 120)
            ),
            today
        )
        assertEquals(listOf("deep", "shallow"), board.rows.map { it.participantId })
        assertEquals(LeaderboardTieBreak.QUALIFYING_DAYS, board.rows[1].decidedBy)
    }

    @Test
    fun `identical records are separated by a stable id, never by list order`() {
        val a = entrant("alpha", 5)
        val b = entrant("bravo", 5)
        val first = StreakLeaderboardEngine.rank(listOf(a, b), today)
        val second = StreakLeaderboardEngine.rank(listOf(b, a), today)
        assertEquals(first.rows.map { it.participantId }, second.rows.map { it.participantId })
        assertEquals("alpha", first.rows.first().participantId)
        assertEquals(LeaderboardTieBreak.STABLE_ID, first.rows[1].decidedBy)
    }

    @Test
    fun `a rescued day does not raise the streak`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(entrant("rescued", streak = 10, rescued = 4), entrant("earned", streak = 7, rescued = 0)),
            today
        )
        assertEquals("earned", board.rows.first().participantId)
        assertEquals(6, board.rows.last().streakDays)
    }

    @Test
    fun `a dead streak is parked instead of outranking a live one`() {
        val stale = entrant("stale", streak = 60, lastIso = "2026-03-01")
        val live = entrant("live", streak = 3)
        val board = StreakLeaderboardEngine.rank(listOf(stale, live), today)
        assertEquals(listOf("live"), board.rows.map { it.participantId })
        assertEquals(listOf("stale"), board.inactiveRows.map { it.participantId })
    }

    @Test
    fun `a broken streak keeps two days of grace, then drops off`() {
        // owner rule 2026-12-24: today, yesterday and one grace day stay on the board
        val board = StreakLeaderboardEngine.rank(
            listOf(
                entrant("today", 4, lastIso = today.toString()),
                entrant("yesterday", 4, lastIso = today.minusDays(1).toString()),
                entrant("grace_day", 9, lastIso = today.minusDays(2).toString()),
                entrant("dropped", 30, lastIso = today.minusDays(3).toString())
            ),
            today
        )
        assertEquals(listOf("grace_day", "today", "yesterday"), board.rows.map { it.participantId })
        assertEquals(listOf("dropped"), board.inactiveRows.map { it.participantId })
        // the grace day still outranks a shorter live streak, because its streak is genuinely longer
        assertEquals(9, board.rows.first().streakDays)
    }

    @Test
    fun `missing last qualifying date is parked, not ranked`() {
        val board = StreakLeaderboardEngine.rank(listOf(entrant("ghost", 2, lastIso = null)), today)
        assertTrue(board.rows.isEmpty())
        assertEquals(1, board.inactiveRows.size)
    }

    @Test
    fun `self rank is reported and survives a crowded board`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(
                entrant("a", 20),
                entrant("b", 12),
                entrant("me", 5, self = true),
                entrant("c", 1)
            ),
            today
        )
        assertEquals(3, board.selfRank)
        assertEquals(4, board.participantCount)
        assertNull(StreakLeaderboardEngine.rank(emptyList(), today).selfRank)
    }

    @Test
    fun `empty board is empty, not a crash`() {
        val board = StreakLeaderboardEngine.rank(emptyList(), today)
        assertTrue(board.isEmpty)
        assertEquals(0, board.participantCount)
    }

    @Test
    fun `future dated log is treated as live but never as negative age`() {
        val board = StreakLeaderboardEngine.rank(
            listOf(entrant("future", 3, lastIso = today.plusDays(1).toString())),
            today
        )
        assertTrue(board.rows.isEmpty())
        assertEquals(1, board.inactiveRows.size)
    }
}
