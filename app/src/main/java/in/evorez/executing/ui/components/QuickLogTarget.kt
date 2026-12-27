package `in`.evorez.executing.ui.components

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity

sealed class QuickLogTarget {
    data class HabitTarget(
        val habit: HabitEntity,
        val logs: List<HabitLogEntity>,
        val linkedTracker: PersonalTrackerEntity? = null
    ) : QuickLogTarget()

    data class TrackerTarget(
        val tracker: PersonalTrackerEntity,
        val logs: List<TrackerLogEntity>,
        val linkedHabitsCount: Int = 0
    ) : QuickLogTarget()
}
