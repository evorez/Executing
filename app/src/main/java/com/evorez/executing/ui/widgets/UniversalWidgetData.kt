package com.evorez.executing.ui.widgets

import android.graphics.Bitmap
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.JournalEntryEntity
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.ReviewRecordEntity
import com.evorez.executing.data.db.RoutineWithHabits
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.db.TrackerLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.FocusModeType
import com.evorez.executing.domain.model.FocusSessionPhase
import com.evorez.executing.domain.model.GoalHorizon
import com.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate

data class UniversalWidgetData(
    val settings: AppSettings,
    val activeHabits: List<HabitEntity>,
    val allLogs: List<HabitLogEntity>,
    val goals: List<GoalWithMilestones> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList(),
    val allBlocks: List<PlannerBlockEntity> = emptyList(),
    val routines: List<RoutineWithHabits> = emptyList(),
    val trackers: List<PersonalTrackerEntity> = emptyList(),
    val trackerLogs: List<TrackerLogEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val reviews: List<ReviewRecordEntity> = emptyList(),
    val avatarBitmap: Bitmap? = null,
    val selectedDate: LocalDate = LocalDate.now()
)

data class UniversalWidgetActions(
    val onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit = { _, _ -> },
    val onOpenHabitNumericLog: (HabitEntity) -> Unit = {},
    val onOpenHabitDetail: (Long) -> Unit = {},
    val onToggleTaskComplete: (TaskEntity) -> Unit = {},
    val onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    val onOpenFocus: () -> Unit = {},
    val onOpenJournal: () -> Unit = {},
    val onOpenWeeklyReview: () -> Unit = {},
    val onOpenDailyDebrief: () -> Unit = {},
    val onOpenTasks: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenGoals: () -> Unit = {},
    val onOpenRoutines: () -> Unit = {},
    val onOpenCalendar: () -> Unit = {},
    val onOpenTrackers: () -> Unit = {},
    val onOpenHabitCreator: () -> Unit = {},
    val onSelectCalendarDate: (LocalDate) -> Unit = {}
)

/**
 * Sample data used exclusively inside the Widget Gallery live preview card.
 * Clearly labeled "Sample Preview" in the Gallery UI so live dashboards never display fake stats.
 */
object UniversalWidgetSampleFactory {
    fun sampleData(settings: AppSettings): UniversalWidgetData {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val h1 = HabitEntity(id = 1, name = "Deep Work Block", category = "Focus", iconKey = "bolt", isTopThree = true, startDateIso = today.minusDays(14).toString())
        val h2 = HabitEntity(id = 2, name = "Hydration 3L", category = "Health", iconKey = "water", startDateIso = today.minusDays(14).toString())
        val h3 = HabitEntity(id = 3, name = "Evening Review", category = "Mindset", iconKey = "book", startDateIso = today.minusDays(14).toString())
        val logs = (0..13).flatMap { offset ->
            val d = today.minusDays(offset.toLong()).toString()
            buildList {
                if (offset != 4) add(HabitLogEntity(id = offset * 10L + 1, habitId = 1, dateIso = d, state = HabitDayState.COMPLETED, recordedValue = 1.0))
                if (offset % 3 != 0 || offset == 0) add(HabitLogEntity(id = offset * 10L + 2, habitId = 2, dateIso = d, state = HabitDayState.COMPLETED, recordedValue = 1.0))
                if (offset % 2 == 0) add(HabitLogEntity(id = offset * 10L + 3, habitId = 3, dateIso = d, state = HabitDayState.COMPLETED, recordedValue = 1.0))
            }
        }
        val tasks = listOf(
            TaskEntity(id = 1, title = "Ship sprint milestone", dateIso = todayIso, isTopThree = true, isCompleted = true),
            TaskEntity(id = 2, title = "Review architecture notes", dateIso = todayIso, isTopThree = false, isCompleted = false)
        )
        val goals = listOf(
            GoalWithMilestones(
                goal = com.evorez.executing.data.db.GoalEntity(id = 1, title = "Q4 Execution Target", horizon = GoalHorizon.MONTHLY, currentValue = 7.0, targetValue = 10.0, unit = "milestones"),
                milestones = emptyList()
            )
        )
        val trackers = listOf(
            PersonalTrackerEntity(id = 1, key = "mood", name = "Mood", unit = "/5", dailyTarget = 4.0, minScale = 1.0, maxScale = 5.0),
            PersonalTrackerEntity(id = 2, key = "water", name = "Water", unit = "cups", dailyTarget = 8.0, minScale = 0.0, maxScale = 12.0),
            PersonalTrackerEntity(id = 3, key = "sleep", name = "Sleep", unit = "hrs", dailyTarget = 8.0, minScale = 0.0, maxScale = 12.0),
            PersonalTrackerEntity(id = 4, key = "energy", name = "Energy", unit = "/5", dailyTarget = 4.0, minScale = 1.0, maxScale = 5.0),
            PersonalTrackerEntity(id = 5, key = "screen_time", name = "Screen Time", unit = "hrs", dailyTarget = 3.0, minScale = 0.0, maxScale = 12.0)
        )
        val tLogs = listOf(
            TrackerLogEntity(id = 1, trackerId = 1, dateIso = todayIso, value = 4.0),
            TrackerLogEntity(id = 2, trackerId = 2, dateIso = todayIso, value = 6.0),
            TrackerLogEntity(id = 3, trackerId = 3, dateIso = todayIso, value = 7.5),
            TrackerLogEntity(id = 4, trackerId = 4, dateIso = todayIso, value = 4.0),
            TrackerLogEntity(id = 5, trackerId = 5, dateIso = todayIso, value = 2.4)
        )
        val focus = listOf(
            FocusSessionEntity(
                id = 1, dateIso = todayIso, mode = FocusModeType.POMODORO, phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500, elapsedSeconds = 1500, startedAtMillis = 0L, endedAtMillis = 1500000L, completed = true, label = "Deep Work"
            )
        )
        return UniversalWidgetData(
            settings = settings.copy(userName = settings.userName.ifBlank { "Builder" }),
            activeHabits = listOf(h1, h2, h3),
            allLogs = logs,
            goals = goals,
            allTasks = tasks,
            trackers = trackers,
            trackerLogs = tLogs,
            focusSessions = focus,
            selectedDate = today
        )
    }
}
