package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import java.time.LocalDate

enum class SmartNextKind {
    FOCUS_SESSION,
    HABIT,
    TASK,
    PLANNER_BLOCK,
    DAY_CLOSING
}

data class SmartNextRecommendation(
    val key: String,
    val kind: SmartNextKind,
    val title: String,
    val reasonTag: String,
    val primaryActionLabel: String,
    val score: Int,
    val habit: HabitEntity? = null,
    val task: TaskEntity? = null,
    val block: PlannerBlockEntity? = null,
    val linkedTracker: PersonalTrackerEntity? = null,
    val currentValue: Double = 0.0,
    val targetValue: Double = 1.0
)

/**
 * Pure offline priority-ranking engine for Next Up / Smart Next Action (Phase 4B).
 * No external network calls, no fabricated insights, no guilt-based phrasing.
 */
object SmartNextActionEngine {

    fun rankRecommendations(
        today: LocalDate,
        nowMinutes: Int,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        blocks: List<PlannerBlockEntity>,
        trackers: List<PersonalTrackerEntity>,
        settings: AppSettings
    ): List<SmartNextRecommendation> {
        val todayIso = today.toString()
        val todayLogs = habitLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        val trackersById = trackers.associateBy { it.id }

        val topResolution = TopPriorityEngine.resolveForDate(
            targetDate = today,
            allHabits = habits,
            logsForTargetDate = todayLogs,
            allTasks = tasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
        val topPriorityHabitIds = topResolution.topPriorityHabits.map { it.id }.toSet()
        val topPriorityTaskIds = topResolution.topPriorityTasks.map { it.id }.toSet()

        val scheduledHabits = HabitScheduleEngine.habitsForDate(habits, todayLogs, today)
        val candidates = mutableListOf<SmartNextRecommendation>()
        val unbadgedKeys = mutableSetOf<String>()

        // 0. Active or paused Focus session (habit-, task-, goal-linked, or unlinked)
        if (settings.activeFocusRunning || settings.activeFocusAccumulatedMs > 0L) {
            val linkedHabit = settings.activeFocusLinkedHabitId.takeIf { it > 0L }
                ?.let { hid -> habits.firstOrNull { it.id == hid } }
            val linkedTask = settings.activeFocusLinkedTaskId.takeIf { it > 0L }
                ?.let { tid -> tasks.firstOrNull { it.id == tid } }
            val sessionTitle = settings.activeFocusLabel.trim().takeIf { it.isNotEmpty() }
                ?: linkedHabit?.name
                ?: linkedTask?.title
                ?: if (settings.activeFocusLinkedGoalId > 0L) "Goal Focus Session" else "Focus Session"
            val contextTag = when {
                linkedHabit != null -> "Habit"
                linkedTask != null -> "Task"
                settings.activeFocusLinkedGoalId > 0L -> "Goal"
                else -> "Deep Work"
            }
            val statePrefix = if (settings.activeFocusRunning) "Continue your focus session" else "Paused focus session"
            candidates += SmartNextRecommendation(
                key = "active_focus_session",
                kind = SmartNextKind.FOCUS_SESSION,
                title = sessionTitle,
                reasonTag = "$statePrefix · $contextTag",
                primaryActionLabel = "Resume Focus",
                score = 10_000,
                habit = linkedHabit,
                task = linkedTask
            )
        }

        // 1. Scheduled habits & unified tasks
        scheduledHabits.forEach { habit ->
            val log = todayLogs[habit.id]
            val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
            if (state == HabitDayState.COMPLETED || state == HabitDayState.INTENTIONALLY_SKIPPED) {
                return@forEach
            }

            val linkedTracker = habit.linkedTrackerId?.let { trackersById[it] }
            val start = habit.startTimeMinutes
            val end = start?.plus(habit.durationMinutes.coerceAtLeast(15))
            val curVal = log?.recordedValue ?: 0.0
            val targetVal = HabitScheduleEngine.effectiveTargetValue(habit)
            val hasPartial = (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) &&
                curVal > 0.0 && curVal < targetVal

            var score = 100
            val reasons = mutableListOf<String>()

            if (habit.isTopThree || habit.id in topPriorityHabitIds) {
                score += 180
                reasons += "Top 3"
            }

            if (start != null && end != null) {
                when {
                    nowMinutes in start..end -> {
                        score += 260
                        reasons += "Now · ${formatTime12Hour(start)}"
                    }
                    start > nowMinutes && (start - nowMinutes) <= 60 -> {
                        score += 210 - (start - nowMinutes)
                        reasons += "At ${formatTime12Hour(start)}"
                    }
                    end < nowMinutes -> {
                        score += 190
                        reasons += "Due ${formatTime12Hour(start)}"
                    }
                    else -> {
                        score += 60
                        reasons += formatTime12Hour(start)
                    }
                }
            }

            if (hasPartial) {
                score += 75
                val remaining = (targetVal - curVal).coerceAtLeast(0.0)
                val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                reasons += "${LinkedTrackerEngine.formatQuantity(remaining, unitLabel)} left"
            } else if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                reasons += "Target ${LinkedTrackerEngine.formatQuantity(targetVal, unitLabel)}"
            }

            if (reasons.isEmpty()) {
                unbadgedKeys += "habit:${habit.id}"
                reasons += habit.category.ifBlank { "Scheduled today" }
            }

            // Tie-breaker favoring earlier sortOrder
            score -= habit.sortOrder.coerceAtMost(40)

            val actionLabel = when {
                habit.type == HabitType.DURATION -> {
                    val remainingMin = (targetVal - curVal).toInt().coerceAtLeast(1)
                    "Focus ${remainingMin}m"
                }
                habit.type == HabitType.NUMERICAL -> {
                    val step = LinkedTrackerEngine.quickStepForHabit(habit, linkedTracker, settings.waterCupSizeMl)
                    val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                    "+${LinkedTrackerEngine.formatQuantity(step, unitLabel)}"
                }
                else -> "Complete"
            }

            candidates += SmartNextRecommendation(
                key = "habit:${habit.id}",
                kind = SmartNextKind.HABIT,
                title = habit.name,
                reasonTag = reasons.take(2).joinToString(" · "),
                primaryActionLabel = actionLabel,
                score = score,
                habit = habit,
                linkedTracker = linkedTracker,
                currentValue = curVal,
                targetValue = targetVal
            )
        }

        // 2. Standalone TaskEntity items (today or overdue), excluding intentionally skipped tasks
        tasks.filter {
            !it.isCompleted &&
                it.dateIso <= todayIso &&
                "${it.id}|${it.dateIso}" !in settings.skippedTaskKeys
        }.forEach { task ->
            val isOverdue = task.dateIso < todayIso
            var score = 110
            val reasons = mutableListOf<String>()
            if (task.isTopThree || task.id in topPriorityTaskIds) {
                score += 170
                reasons += "Top 3"
            }
            if (isOverdue) {
                score += 150
                reasons += "Carry-over"
            } else if (reasons.isEmpty()) {
                unbadgedKeys += "task:${task.id}"
                reasons += "Priority today"
            }
            candidates += SmartNextRecommendation(
                key = "task:${task.id}",
                kind = SmartNextKind.TASK,
                title = task.title,
                reasonTag = reasons.take(2).joinToString(" · "),
                primaryActionLabel = "Complete",
                score = score,
                task = task
            )
        }

        // 3. Standalone PlannerBlocks for today
        blocks.filter { it.dateIso == todayIso && !it.isCompleted && it.linkedHabitId == null && it.linkedTaskId == null }
            .forEach { block ->
                var score = 105
                val reason = when {
                    nowMinutes in block.startMinutes..block.endMinutes -> {
                        score += 250
                        "Active block · ${formatTime12Hour(block.startMinutes)}"
                    }
                    block.startMinutes > nowMinutes && (block.startMinutes - nowMinutes) <= 60 -> {
                        score += 200 - (block.startMinutes - nowMinutes)
                        "Starts ${formatTime12Hour(block.startMinutes)}"
                    }
                    block.endMinutes < nowMinutes -> {
                        score += 140
                        "Scheduled ${formatTime12Hour(block.startMinutes)}"
                    }
                    else -> formatTime12Hour(block.startMinutes)
                }
                candidates += SmartNextRecommendation(
                    key = "block:${block.id}",
                    kind = SmartNextKind.PLANNER_BLOCK,
                    title = block.title,
                    reasonTag = reason,
                    primaryActionLabel = "Mark Done",
                    score = score,
                    block = block
                )
            }

        // 4. Optional calm Day Closing suggestion in evening (configurable) or when remaining actions are empty
        val alreadyClosedToday = settings.dayClosingCompletedDateIso == todayIso
        val dayClosingThreshold = settings.dayClosingReminderMinutes.coerceIn(0, 1439)
        if (settings.showDayClosingPrompt && !alreadyClosedToday && (nowMinutes >= dayClosingThreshold || candidates.isEmpty())) {
            val allDone = candidates.isEmpty() && scheduledHabits.isNotEmpty()
            candidates += SmartNextRecommendation(
                key = "day_closing",
                kind = SmartNextKind.DAY_CLOSING,
                title = if (allDone) "Close your day" else "Evening review & wrap-up",
                reasonTag = if (allDone) "All scheduled items finished" else "Optional day closing",
                primaryActionLabel = "Review Day",
                score = if (allDone) 120 else 70
            )
        }

        val sorted = candidates.sortedWith(compareByDescending<SmartNextRecommendation> { it.score }.thenBy { it.key })
        val actionableCount = sorted.count { it.kind != SmartNextKind.DAY_CLOSING }
        return if (actionableCount == 1) {
            sorted.map { rec ->
                if (rec.kind != SmartNextKind.DAY_CLOSING && rec.key in unbadgedKeys) {
                    rec.copy(reasonTag = "One priority remains")
                } else {
                    rec
                }
            }
        } else {
            sorted
        }
    }

    fun recommendNext(
        today: LocalDate,
        nowMinutes: Int,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        blocks: List<PlannerBlockEntity>,
        trackers: List<PersonalTrackerEntity>,
        settings: AppSettings
    ): SmartNextRecommendation? {
        if (!settings.showSmartNextAction) return null
        val todayIso = today.toString()
        val dismissedToday = if (settings.dismissedNextActionDateIso == todayIso) {
            settings.dismissedNextActionKeys
        } else {
            emptySet()
        }
        return rankRecommendations(
            today = today,
            nowMinutes = nowMinutes,
            habits = habits,
            habitLogs = habitLogs,
            tasks = tasks,
            blocks = blocks,
            trackers = trackers,
            settings = settings
        ).firstOrNull { it.key !in dismissedToday }
    }
}
