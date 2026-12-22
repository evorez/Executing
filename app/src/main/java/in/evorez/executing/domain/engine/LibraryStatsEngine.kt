package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import java.time.LocalDate

data class LibraryStatsSummary(
    val booksStarted: Int,
    val booksCompleted: Int,
    val totalReadingMinutes: Int,
    val todayReadingMinutes: Int,
    val activeReadingDays: Int,
    val savedHighlightsCount: Int,
    val personalNotesCount: Int,
    val lessonsAppliedCount: Int,
    val dailyGoalMinutes: Int,
    val dailyGoalProgressFraction: Float
)

/**
 * Pure active-reading session timer & insight calculator.
 * Accumulates reading time ONLY when foregrounded, unlocked, screen-on, and non-idle.
 * Never credits Focus minutes or XP.
 */
class ActiveReadingSessionTracker(
    val bookId: String,
    private val idleTimeoutMs: Long = 90_000L
) {
    private var sessionStartedAtMillis: Long? = null
    private var lastInteractionMillis: Long = 0L
    private var accumulatedSeconds: Long = 0L
    private var isResumed: Boolean = false
    private var isAppLocked: Boolean = false
    private var isScreenInteractive: Boolean = true

    fun onInteraction(nowMillis: Long) {
        lastInteractionMillis = nowMillis
    }

    fun updateEnvironment(
        resumed: Boolean,
        appLocked: Boolean,
        screenInteractive: Boolean,
        nowMillis: Long
    ) {
        isResumed = resumed
        isAppLocked = appLocked
        isScreenInteractive = screenInteractive
        if (isEligibleToTick(nowMillis) && sessionStartedAtMillis == null) {
            sessionStartedAtMillis = nowMillis
            if (lastInteractionMillis == 0L) lastInteractionMillis = nowMillis
        }
    }

    fun isEligibleToTick(nowMillis: Long): Boolean {
        if (!isResumed || isAppLocked || !isScreenInteractive) return false
        if (lastInteractionMillis > 0L && (nowMillis - lastInteractionMillis) > idleTimeoutMs) return false
        return true
    }

    /**
     * Advances active reading timer by 1 second when eligible.
     */
    fun tickOneSecond(nowMillis: Long): Boolean {
        if (!isEligibleToTick(nowMillis)) return false
        if (sessionStartedAtMillis == null) {
            sessionStartedAtMillis = nowMillis
        }
        accumulatedSeconds += 1L
        return true
    }

    fun flushPendingSession(nowMillis: Long): Pair<Long, Long>? {
        val secs = accumulatedSeconds
        val started = sessionStartedAtMillis ?: nowMillis
        accumulatedSeconds = 0L
        sessionStartedAtMillis = null
        return if (secs > 0L) started to secs else null
    }
}

object LibraryStatsEngine {

    fun summarize(
        states: List<BookReadingStateEntity>,
        sessions: List<BookReadingSessionEntity>,
        highlights: List<BookHighlightEntity>,
        appliedActions: List<BookAppliedActionEntity>,
        dailyGoalMinutes: Int,
        today: LocalDate = SystemExecutingClock.today()
    ): LibraryStatsSummary {
        val startedCount = states.count {
            (it.lastOpenedAtMillis ?: 0L) > 0L || it.progressPercent > 0f || it.totalReadingSeconds > 0L || it.isCompleted
        }
        val completedCount = states.count { it.isCompleted }
        val totalSeconds = sessions.sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val todayIso = today.toString()
        val todaySeconds = sessions
            .filter { it.dateIso == todayIso }
            .sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val activeDays = sessions
            .filter { it.durationSeconds > 0L }
            .map { it.dateIso }
            .distinct()
            .size
        val notesCount = highlights.count { it.note.isNotBlank() }
        val goalMin = dailyGoalMinutes.coerceIn(5, 180)
        val todayMin = (todaySeconds / 60L).toInt()
        val goalProgress = (todaySeconds.toFloat() / (goalMin * 60f)).coerceIn(0f, 1f)

        return LibraryStatsSummary(
            booksStarted = startedCount,
            booksCompleted = completedCount,
            totalReadingMinutes = (totalSeconds / 60L).toInt(),
            todayReadingMinutes = todayMin,
            activeReadingDays = activeDays,
            savedHighlightsCount = highlights.size,
            personalNotesCount = notesCount,
            lessonsAppliedCount = appliedActions.size,
            dailyGoalMinutes = goalMin,
            dailyGoalProgressFraction = goalProgress
        )
    }
}
