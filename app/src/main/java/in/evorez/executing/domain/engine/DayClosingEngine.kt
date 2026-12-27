package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.LocalDate
import kotlin.math.roundToInt

data class DayClosingSummary(
    val dateIso: String,
    val tomorrowIso: String,
    val completedHabits: List<HabitEntity>,
    val remainingHabits: List<HabitEntity>,
    val completedTasks: List<TaskEntity>,
    val remainingTasks: List<TaskEntity>,
    val totalFocusWorkMinutes: Int,
    val focusSessionCount: Int,
    val moodLevel: Int?,
    val moodEmoji: String?,
    val eligibleRolloverOnceHabits: List<HabitEntity>,
    val eligibleRolloverTasks: List<TaskEntity>,
    val tomorrowTopThree: List<TaskEntity>,
    val existingDebrief: JournalEntryEntity?
) {
    val totalAchievementsCount: Int get() = completedHabits.size + completedTasks.size
    val totalRemainingCount: Int get() = remainingHabits.size + remainingTasks.size
}

/**
 * Computes factual Day Closing summary & explicit-only rollover candidates (Phase 4F).
 */
object DayClosingEngine {

    fun buildSummary(
        today: LocalDate,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        focusSessions: List<FocusSessionEntity>,
        trackers: List<PersonalTrackerEntity>,
        trackerLogs: List<TrackerLogEntity>,
        journalEntries: List<JournalEntryEntity>,
        skippedTaskKeys: Set<String> = emptySet()
    ): DayClosingSummary {
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        val todayLogs = habitLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        val scheduledToday = HabitScheduleEngine.habitsForDate(habits, todayLogs, today)

        val completedHabits = scheduledToday.filter {
            HabitScheduleEngine.resolveDayState(it, today, todayLogs[it.id], today) == HabitDayState.COMPLETED
        }
        val remainingHabits = scheduledToday.filter {
            val st = HabitScheduleEngine.resolveDayState(it, today, todayLogs[it.id], today)
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }

        val todayTasks = tasks.filter { it.dateIso == todayIso }
        val completedTasks = todayTasks.filter { it.isCompleted }
        val remainingTasks = todayTasks.filter {
            !it.isCompleted && "${it.id}|${it.dateIso}" !in skippedTaskKeys
        }

        // Exclude break phases from focus work duration
        val workSessionsToday = focusSessions.filter {
            it.dateIso == todayIso && it.phase == FocusSessionPhase.WORK
        }
        val totalFocusWorkMinutes = (workSessionsToday.sumOf { it.elapsedSeconds } / 60).coerceAtLeast(0)

        val moodTracker = trackers.firstOrNull { it.key == "mood" }
        val moodFromTracker = moodTracker?.let { mt ->
            trackerLogs.firstOrNull { it.trackerId == mt.id && it.dateIso == todayIso }?.value?.roundToInt()?.coerceIn(1, 5)
        }
        val existingDebrief = journalEntries.firstOrNull { it.dateIso == todayIso && it.isDailyDebrief }
        val resolvedMood = moodFromTracker ?: existingDebrief?.moodLevel?.coerceIn(1, 5)
        val moodEmoji = resolvedMood?.let { m -> MoodEmojis.entries.firstOrNull { it.first == m }?.second }

        // Only unfinished ScheduleType.ONCE habits on or before today (never future habits!)
        val logsByHabitAndDate = habitLogs.associateBy { it.habitId to it.dateIso }
        val eligibleRolloverOnceHabits = habits.filter { h ->
            !h.isArchived &&
                h.scheduleType == ScheduleType.ONCE &&
                h.startDateIso <= todayIso &&
                runCatching { LocalDate.parse(h.startDateIso) }.getOrNull()?.let { d ->
                    HabitScheduleEngine.resolveDayState(h, d, logsByHabitAndDate[h.id to h.startDateIso], today) != HabitDayState.COMPLETED
                } == true
        }

        // Only unfinished TaskEntity items on or before today (never future or skipped tasks!)
        val eligibleRolloverTasks = tasks.filter { t ->
            !t.isCompleted && t.dateIso <= todayIso && "${t.id}|${t.dateIso}" !in skippedTaskKeys
        }

        val tomorrowTopThree = tasks.filter { it.dateIso == tomorrowIso && it.isTopThree }
            .sortedWith(compareBy<TaskEntity> { it.priorityOrder }.thenBy { it.id })
            .take(3)

        return DayClosingSummary(
            dateIso = todayIso,
            tomorrowIso = tomorrowIso,
            completedHabits = completedHabits,
            remainingHabits = remainingHabits,
            completedTasks = completedTasks,
            remainingTasks = remainingTasks,
            totalFocusWorkMinutes = totalFocusWorkMinutes,
            focusSessionCount = workSessionsToday.size,
            moodLevel = resolvedMood,
            moodEmoji = moodEmoji,
            eligibleRolloverOnceHabits = eligibleRolloverOnceHabits,
            eligibleRolloverTasks = eligibleRolloverTasks,
            tomorrowTopThree = tomorrowTopThree,
            existingDebrief = existingDebrief
        )
    }
}
