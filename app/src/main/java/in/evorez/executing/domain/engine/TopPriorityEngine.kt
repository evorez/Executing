package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.LocalDate

sealed class TopPriorityItem {
    abstract val isPinned: Boolean
    abstract val sortTimeMinutes: Int
    abstract val sortCreatedAtMillis: Long
    abstract val sortId: Long
    abstract val title: String

    data class HabitPriority(
        val habit: HabitEntity,
        override val isPinned: Boolean,
        override val sortTimeMinutes: Int,
        override val sortCreatedAtMillis: Long,
        override val sortId: Long
    ) : TopPriorityItem() {
        override val title: String get() = habit.name
    }

    data class TaskPriority(
        val task: TaskEntity,
        override val isPinned: Boolean,
        override val sortTimeMinutes: Int,
        override val sortCreatedAtMillis: Long,
        override val sortId: Long
    ) : TopPriorityItem() {
        override val title: String get() = task.title
    }
}

data class TopPriorityResolution(
    val targetDate: LocalDate,
    val topPriorities: List<TopPriorityItem>,
    val topPriorityHabits: List<HabitEntity>,
    val topPriorityTasks: List<TaskEntity>,
    val overflowPendingHabits: List<HabitEntity>,
    val overflowPendingTasks: List<TaskEntity>,
    val completedPriorityHabits: List<HabitEntity>,
    val completedPriorityTasks: List<TaskEntity>,
    val skippedHabitIds: Set<Long>,
    val skippedTaskIds: Set<Long>
) {
    val activeCount: Int get() = topPriorities.size
    val completedPriorityCount: Int get() = completedPriorityHabits.size + completedPriorityTasks.size
    val hasAnyPriorityActivityToday: Boolean get() = activeCount > 0 || completedPriorityCount > 0
    val allPrioritiesCompleted: Boolean get() = activeCount == 0 && completedPriorityCount > 0
}

/**
 * Deterministic, date-scoped Top 3 Priorities resolver shared across all 6 editions,
 * SmartNextActionEngine, in-app widgets, and Glance home-screen widgets.
 *
 * Rules:
 * 1. One-time items (`ScheduleType.ONCE` habits or `TaskEntity`) qualify ONLY on their assigned
 *    `targetDate` (never today if scheduled for another day).
 * 2. Recurring habits (`scheduleType != ONCE`) NEVER auto-consume priority slots; only manual
 *    pins (`isTopThree == true`) reserve priority slots.
 * 3. Manual pins (`isTopThree == true`) on pending, non-skipped items scheduled for `targetDate`
 *    take priority first, ordered by scheduled time then deterministic creation order.
 * 4. Remaining slots up to `maxSlots` (3) are automatically filled from pending non-skipped
 *    one-time items assigned to `targetDate`, ordered by scheduled time then creation order.
 * 5. Excess eligible pending items (> 3) overflow cleanly to Due Today / pending lists.
 * 6. Completed and intentionally skipped items leave pending priority recommendations so open
 *    slots stay accurate and undo/restore immediately recomputes cleanly.
 */
object TopPriorityEngine {
    const val DEFAULT_MAX_SLOTS = 3

    private val deterministicComparator = compareBy<TopPriorityItem>(
        { it.sortTimeMinutes },
        { it.sortCreatedAtMillis },
        { it.sortId }
    )

    fun resolveForDate(
        targetDate: LocalDate,
        allHabits: List<HabitEntity>,
        logsForTargetDate: Map<Long, HabitLogEntity>,
        allTasks: List<TaskEntity> = emptyList(),
        skippedTaskKeys: Set<String> = emptySet(),
        today: LocalDate = targetDate,
        maxSlots: Int = DEFAULT_MAX_SLOTS
    ): TopPriorityResolution {
        val targetIso = targetDate.toString()
        val safeMaxSlots = maxSlots.coerceAtLeast(1)

        val scheduledHabits = allHabits.asSequence()
            .filter { !it.isArchived }
            .filter { HabitScheduleEngine.isScheduledOn(it, targetDate) }
            .toList()

        val habitDayStates = scheduledHabits.associate { habit ->
            habit.id to HabitScheduleEngine.resolveDayState(
                habit = habit,
                date = targetDate,
                log = logsForTargetDate[habit.id],
                today = today
            )
        }

        val skippedHabitIds = habitDayStates
            .filterValues { it == HabitDayState.INTENTIONALLY_SKIPPED }
            .keys

        val completedPriorityHabits = scheduledHabits
            .filter { habit ->
                val state = habitDayStates[habit.id]
                state == HabitDayState.COMPLETED && (habit.isTopThree || habit.scheduleType == ScheduleType.ONCE)
            }
            .sortedWith(compareBy<HabitEntity> { it.startTimeMinutes ?: Int.MAX_VALUE }.thenBy { it.createdAtMillis }.thenBy { it.id })

        val pendingHabits = scheduledHabits.filter { habit ->
            val state = habitDayStates[habit.id]
            state != HabitDayState.COMPLETED && state != HabitDayState.INTENTIONALLY_SKIPPED
        }

        val tasksOnDate = allTasks.filter { it.dateIso == targetIso }
        val skippedTaskIds = tasksOnDate
            .filter { "${it.id}|$targetIso" in skippedTaskKeys }
            .map { it.id }
            .toSet()

        val completedPriorityTasks = tasksOnDate
            .filter { it.isCompleted }
            .sortedWith(compareBy<TaskEntity> { it.createdAtMillis }.thenBy { it.id })

        val pendingTasks = tasksOnDate.filter { !it.isCompleted && it.id !in skippedTaskIds }

        val pinnedPending = mutableListOf<TopPriorityItem>()
        val autoFillOneTimePending = mutableListOf<TopPriorityItem>()
        val recurringOverflowPending = mutableListOf<HabitEntity>()

        for (habit in pendingHabits) {
            val item = TopPriorityItem.HabitPriority(
                habit = habit,
                isPinned = habit.isTopThree,
                sortTimeMinutes = habit.startTimeMinutes ?: habit.reminderTimeMinutes ?: Int.MAX_VALUE,
                sortCreatedAtMillis = habit.createdAtMillis,
                sortId = habit.id
            )
            when {
                habit.isTopThree -> pinnedPending.add(item)
                habit.scheduleType == ScheduleType.ONCE -> autoFillOneTimePending.add(item)
                else -> recurringOverflowPending.add(habit)
            }
        }

        for (task in pendingTasks) {
            val item = TopPriorityItem.TaskPriority(
                task = task,
                isPinned = task.isTopThree,
                sortTimeMinutes = Int.MAX_VALUE,
                sortCreatedAtMillis = task.createdAtMillis,
                sortId = task.id
            )
            if (task.isTopThree) {
                pinnedPending.add(item)
            } else {
                autoFillOneTimePending.add(item)
            }
        }

        pinnedPending.sortWith(deterministicComparator)
        autoFillOneTimePending.sortWith(deterministicComparator)

        val combinedCandidates = pinnedPending + autoFillOneTimePending
        val selectedTop = combinedCandidates.take(safeMaxSlots)
        val overflowCandidates = combinedCandidates.drop(safeMaxSlots)

        val topHabitIds = selectedTop.mapNotNull { (it as? TopPriorityItem.HabitPriority)?.habit?.id }.toSet()
        val topTaskIds = selectedTop.mapNotNull { (it as? TopPriorityItem.TaskPriority)?.task?.id }.toSet()

        val overflowHabits = (
            overflowCandidates.mapNotNull { (it as? TopPriorityItem.HabitPriority)?.habit } +
                recurringOverflowPending
            ).distinctBy { it.id }
            .sortedWith(compareBy<HabitEntity> { it.startTimeMinutes ?: Int.MAX_VALUE }.thenBy { it.sortOrder }.thenBy { it.id })

        val overflowTasks = overflowCandidates
            .mapNotNull { (it as? TopPriorityItem.TaskPriority)?.task }
            .distinctBy { it.id }
            .sortedWith(compareBy<TaskEntity> { it.createdAtMillis }.thenBy { it.id })

        return TopPriorityResolution(
            targetDate = targetDate,
            topPriorities = selectedTop,
            topPriorityHabits = selectedTop.mapNotNull { (it as? TopPriorityItem.HabitPriority)?.habit },
            topPriorityTasks = selectedTop.mapNotNull { (it as? TopPriorityItem.TaskPriority)?.task },
            overflowPendingHabits = overflowHabits.filter { it.id !in topHabitIds },
            overflowPendingTasks = overflowTasks.filter { it.id !in topTaskIds },
            completedPriorityHabits = completedPriorityHabits,
            completedPriorityTasks = completedPriorityTasks,
            skippedHabitIds = skippedHabitIds,
            skippedTaskIds = skippedTaskIds
        )
    }

    /**
     * Habit-only convenience helper for surfaces that render `HabitEntity` priority lists.
     */
    fun resolveHabitsForDate(
        targetDate: LocalDate,
        allHabits: List<HabitEntity>,
        logsForTargetDate: Map<Long, HabitLogEntity>,
        today: LocalDate = targetDate,
        maxSlots: Int = DEFAULT_MAX_SLOTS
    ): TopPriorityResolution = resolveForDate(
        targetDate = targetDate,
        allHabits = allHabits,
        logsForTargetDate = logsForTargetDate,
        allTasks = emptyList(),
        skippedTaskKeys = emptySet(),
        today = today,
        maxSlots = maxSlots
    )
}
