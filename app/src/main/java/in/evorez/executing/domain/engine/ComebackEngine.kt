package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.ComebackSuggestion
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class WelcomeBackAction {
    CONTINUE,
    FRESH_START,
    MAYBE_LATER
}

data class WelcomeBackSimplifyCandidate(
    val habitId: Long,
    val name: String
)

data class WelcomeBackSuggestion(
    val daysInactive: Int,
    val inactivityKey: String,
    val headline: String,
    val message: String,
    val priorityHabitNames: List<String>,
    val simplifyCandidateHabitIds: List<Long>,
    val simplifyCandidates: List<WelcomeBackSimplifyCandidate> = emptyList()
)

object ComebackEngine {

    const val WELCOME_BACK_MIN_INACTIVE_DAYS = 7

    /**
     * Evaluates recent history locally without mutating or faking streaks.
     * Suggests Comeback Mode when at least 2 active habits have missed 2+ consecutive scheduled days.
     */
    fun evaluate(
        activeHabits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): ComebackSuggestion? {
        if (activeHabits.isEmpty()) return null
        val logsByHabit = allLogs.groupBy { it.habitId }

        var consecutiveLowDays = 0
        for (offset in 1..5) {
            val day = today.minusDays(offset.toLong())
            val dayIso = day.toString()
            var scheduled = 0
            var completed = 0
            activeHabits.forEach { h ->
                val log = logsByHabit[h.id]?.firstOrNull { it.dateIso == dayIso }
                val state = HabitScheduleEngine.resolveDayState(h, day, log, today)
                if (state != HabitDayState.NOT_SCHEDULED && state != HabitDayState.INTENTIONALLY_SKIPPED) {
                    scheduled++
                    if (state == HabitDayState.COMPLETED) completed++
                }
            }
            if (scheduled > 0 && completed == 0) {
                consecutiveLowDays++
            } else {
                break
            }
        }

        if (consecutiveLowDays < 2) return null

        val stalled = activeHabits.filter { habit ->
            val hLogs = logsByHabit[habit.id].orEmpty().associateBy { it.dateIso }
            val d1 = today.minusDays(1)
            val d2 = today.minusDays(2)
            HabitScheduleEngine.resolveDayState(habit, d1, hLogs[d1.toString()], today) == HabitDayState.MISSED &&
                HabitScheduleEngine.resolveDayState(habit, d2, hLogs[d2.toString()], today) == HabitDayState.MISSED
        }

        val focusHabits = activeHabits.take(2).map { it.name }
        return ComebackSuggestion(
            missedDaysCount = consecutiveLowDays,
            stalledHabitIds = stalled.map { it.id },
            suggestedFocusHabitNames = focusHabits,
            suggestedTargetReductionPercent = 50,
            headline = "Ease back in with a clean slate",
            rationale = "You had $consecutiveLowDays quiet days recently. All past history stays intact. " +
                "Try focusing on ${focusHabits.joinToString(" & ")} at half target today to rebuild momentum."
        )
    }

    /**
     * Evaluates whether a Friendly Welcome Back prompt should appear after >= 7 genuine foreground days inactive.
     * - Timezone and clock safe (negative or future date jumps do not spuriously trigger).
     * - Triggers at most once per inactivity gap via [promptedInactivityKey].
     * - Preserves all history, ranks, goals, backups, and habits; never fabricates streaks.
     */
    fun evaluateWelcomeBack(
        lastForegroundVisitEpochMs: Long,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        activeHabits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        welcomeBackEnabled: Boolean = true,
        promptedInactivityKey: String = ""
    ): WelcomeBackSuggestion? {
        if (!welcomeBackEnabled || lastForegroundVisitEpochMs <= 0L || nowEpochMs <= lastForegroundVisitEpochMs) {
            return null
        }
        val lastVisitDate = Instant.ofEpochMilli(lastForegroundVisitEpochMs).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val daysInactive = ChronoUnit.DAYS.between(lastVisitDate, today).toInt()
        if (daysInactive < WELCOME_BACK_MIN_INACTIVE_DAYS) return null

        val inactivityKey = "${lastVisitDate}_$daysInactive"
        if (promptedInactivityKey.startsWith("${lastVisitDate}_")) return null

        val todayIso = today.toString()
        val todayLogs = allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        val openToday = activeHabits.filter { habit ->
            if (habit.isArchived) return@filter false
            val state = HabitScheduleEngine.resolveDayState(habit, today, todayLogs[habit.id], today)
            state == HabitDayState.PENDING || state == HabitDayState.PARTIALLY_COMPLETED
        }
        val prioritized = openToday
            .sortedWith(compareByDescending<HabitEntity> { it.isTopThree }.thenBy { it.sortOrder })
        val keepFocus = prioritized.take(2)
        val candidateHabits = prioritized.drop(2)
        val simplifyIds = candidateHabits.map { it.id }

        return WelcomeBackSuggestion(
            daysInactive = daysInactive,
            inactivityKey = inactivityKey,
            headline = "Welcome back after $daysInactive days",
            message = "All your history, goals, and discipline ranks are intact. Pick up where you left off, or choose which habits to simplify just for today.",
            priorityHabitNames = keepFocus.map { it.name },
            simplifyCandidateHabitIds = simplifyIds,
            simplifyCandidates = candidateHabits.map { WelcomeBackSimplifyCandidate(it.id, it.name) }
        )
    }
}
