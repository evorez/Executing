package Com.Evorez.executing.core

import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** Stable Home widget identifiers. Stored as comma-separated keys in versioned UiSettings. */
object HomeWidgets {
    const val GREETING = "greeting"
    const val SCORE = "score"
    const val WEEK_FOCUS = "weekFocus"
    const val TOP3 = "top3"
    const val NOW_NEXT = "nowNext"
    const val QUICK_LOGS = "quickLogs"
    const val STREAK = "streak"
    const val HEATMAP = "heatmap"
    const val WEEK_RINGS = "weekRings"
    const val INSIGHTS = "insights"
    const val INTENTION = "intention"

    val DEFAULT_ORDER = listOf(
        GREETING,
        SCORE,
        WEEK_FOCUS,
        TOP3,
        NOW_NEXT,
        QUICK_LOGS,
        STREAK,
        HEATMAP,
        WEEK_RINGS,
        INSIGHTS,
        INTENTION,
    )

    fun label(id: String): String = when (id) {
        GREETING -> "Greeting"
        SCORE -> "Execution Score"
        WEEK_FOCUS -> "Weekly focus"
        TOP3 -> "Top 3"
        NOW_NEXT -> "Now / Next"
        QUICK_LOGS -> "Quick logs"
        STREAK -> "Streak"
        HEATMAP -> "12-week heatmap"
        WEEK_RINGS -> "Seven day rings"
        INSIGHTS -> "Local observations"
        INTENTION -> "Daily intention"
        else -> id
    }

    fun decodeOrder(raw: String): List<String> = normalize(raw.split(',').map { it.trim() })

    fun encodeOrder(order: List<String>): String = normalize(order).joinToString(",")

    fun decodeHidden(raw: String): Set<String> = raw.split(',')
        .map { it.trim() }
        .filter { it in DEFAULT_ORDER }
        .toSet()

    fun encodeHidden(hidden: Set<String>): String =
        DEFAULT_ORDER.filter { it in hidden }.joinToString(",")

    /** Missing widgets are appended; unknown/duplicate keys are removed without data loss. */
    fun normalize(order: List<String>): List<String> {
        val known = order.filter { it in DEFAULT_ORDER }.distinct()
        return known + DEFAULT_ORDER.filterNot { it in known }
    }

    /** Move one widget, clamped to the list. Order is the only thing Home & Layout changes. */
    fun moved(order: List<String>, from: Int, to: Int): List<String> {
        val normalized = normalize(order)
        if (from !in normalized.indices) return normalized
        val target = to.coerceIn(0, normalized.lastIndex)
        if (from == target) return normalized
        val result = normalized.toMutableList()
        val item = result.removeAt(from)
        result.add(target, item)
        return result
    }
}

/** The three components of the Execution Score, before weighting. */
data class WeekBreakdown(
    val habitPercent: Int,
    val topThreePercent: Int,
    val logsPercent: Int,
) {
    val habitContribution: Int get() = (habitPercent * 0.50f).roundToInt()
    val topThreeContribution: Int get() = (topThreePercent * 0.30f).roundToInt()
    val logsContribution: Int get() = (logsPercent * 0.20f).roundToInt()
    val total: Int get() = (habitPercent * 0.50f + topThreePercent * 0.30f + logsPercent * 0.20f).roundToInt()
}

data class DailyExecution(
    val score: Int,
    val habitPercent: Int,
    val topThreePercent: Int,
    val logsPercent: Int,
    val activeHabits: Int,
    val doneHabits: Int,
    val topThreeDone: Int,
    val logsDone: Int,
) {
    companion object {
        val EMPTY = DailyExecution(0, 0, 0, 0, 0, 0, 0, 0)
    }
}

/** Observation-only local calculations shared by Home and Review. No advice or network calls. */
object HomeMetrics {
    fun completionForDay(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        epochDay: Long,
    ): Float {
        val active = HabitStats.activeHabitsOn(habits, epochDay)
        if (active.isEmpty()) return 0f
        val done = logs.asSequence()
            .filter { it.epochDay == epochDay && it.status == HabitStatus.DONE }
            .map { it.habitId }
            .toSet()
        return active.count { it.id in done }.toFloat() / active.size
    }

    fun dailyExecution(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<DailyTaskEntity>,
        note: DailyNoteEntity?,
        waterGoal: Int,
        epochDay: Long,
    ): DailyExecution {
        val active = HabitStats.activeHabitsOn(habits, epochDay)
        val doneIds = logs.asSequence()
            .filter { it.epochDay == epochDay && it.status == HabitStatus.DONE }
            .map { it.habitId }
            .toSet()
        val doneHabits = active.count { it.id in doneIds }
        val topTasks = tasks.filter { it.slotType in TaskSlot.TOP3 && it.title.isNotBlank() }
        val topDone = topTasks.count { it.isCompleted }.coerceAtMost(3)
        val logChecks = listOf(
            note?.moodScore != null,
            note?.sleepHours != null,
            (note?.waterGlasses ?: 0) > 0,
        )
        val logsDone = logChecks.count { it }
        val habitRatio = if (active.isEmpty()) 0f else doneHabits.toFloat() / active.size
        val topRatio = topDone / 3f
        val logsRatio = logsDone / 3f
        return DailyExecution(
            score = (habitRatio * 50f + topRatio * 30f + logsRatio * 20f).roundToInt(),
            habitPercent = (habitRatio * 100f).roundToInt(),
            topThreePercent = (topRatio * 100f).roundToInt(),
            logsPercent = (logsRatio * 100f).roundToInt(),
            activeHabits = active.size,
            doneHabits = doneHabits,
            topThreeDone = topDone,
            logsDone = logsDone,
        )
    }

    fun weekStart(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

    fun weekDays(start: LocalDate): List<LocalDate> = List(7) { start.plusDays(it.toLong()) }

    /**
     * STATS-01: the exact 50/30/20 split, averaged over the week's seven days. Returned as
     * three percentages so the audit card can show where a score came from.
     */
    fun weekBreakdown(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<DailyTaskEntity>,
        notes: List<DailyNoteEntity>,
        waterGoal: Int,
        weekStart: LocalDate,
    ): WeekBreakdown {
        val noteByDay = notes.associateBy { it.epochDay }
        val days = weekDays(weekStart).map { day ->
            val epoch = day.toEpochDay()
            dailyExecution(
                habits = habits,
                logs = logs,
                tasks = tasks.filter { it.epochDay == epoch },
                note = noteByDay[epoch],
                waterGoal = waterGoal,
                epochDay = epoch,
            )
        }
        return WeekBreakdown(
            habitPercent = days.map { it.habitPercent }.average().roundToInt(),
            topThreePercent = days.map { it.topThreePercent }.average().roundToInt(),
            logsPercent = days.map { it.logsPercent }.average().roundToInt(),
        )
    }

    fun weekScore(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<DailyTaskEntity>,
        notes: List<DailyNoteEntity>,
        waterGoal: Int,
        weekStart: LocalDate,
    ): Int {
        val noteByDay = notes.associateBy { it.epochDay }
        val scores = weekDays(weekStart).map { day ->
            val epoch = day.toEpochDay()
            dailyExecution(
                habits = habits,
                logs = logs,
                tasks = tasks.filter { it.epochDay == epoch },
                note = noteByDay[epoch],
                waterGoal = waterGoal,
                epochDay = epoch,
            ).score
        }
        return scores.average().roundToInt()
    }

    fun gradeFor(score: Int): String = when {
        score >= 90 -> "A+"
        score >= 80 -> "A"
        score >= 70 -> "B"
        score >= 60 -> "C"
        score >= 45 -> "D"
        else -> "E"
    }

    fun dataDayCount(
        logs: List<HabitLogEntity>,
        notes: List<DailyNoteEntity>,
    ): Int {
        val days = logs.map { it.epochDay }.toMutableSet()
        notes.filter { note ->
            note.notesText.isNotBlank() || note.moodScore != null || note.sleepHours != null || note.waterGlasses > 0
        }.forEach { days += it.epochDay }
        return days.size
    }

    /**
     * Observations unlock at 14 recorded days. They describe what happened; they do not
     * prescribe behaviour or make claims about causation.
     */
    fun observations(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        notes: List<DailyNoteEntity>,
        today: LocalDate,
        waterGoal: Int,
    ): List<String> {
        if (dataDayCount(logs, notes) < 14) return emptyList()
        val start = today.minusDays(27)
        val days = (0L..27L).map { start.plusDays(it) }
        val completions = days.map { it to completionForDay(habits, logs, it.toEpochDay()) }
        val best = completions.groupBy { it.first.dayOfWeek }
            .mapValues { (_, values) -> values.map { it.second }.average() }
            .maxByOrNull { it.value }
        val perfectDays = completions.count { (it.second >= 0.999f) }
        val sleepValues = notes.mapNotNull { it.sleepHours }
        val moodValues = notes.mapNotNull { it.moodScore?.toDouble() }
        return buildList {
            add("Perfect-habit days in the last 28 days: $perfectDays.")
            best?.let { (day, value) ->
                add("${day.name.lowercase().replaceFirstChar { it.uppercase() }} is your highest-completion weekday (${(value * 100).roundToInt()}%).")
            }
            if (sleepValues.isNotEmpty()) {
                add("Average logged sleep: %.1f h across ${sleepValues.size} entries.".format(sleepValues.average()))
            }
            if (moodValues.isNotEmpty()) {
                add("Average logged mood: %.1f across ${moodValues.size} entries.".format(moodValues.average()))
            }
            add("Current all-habit streak: ${HabitStats.currentDailyStreak(habits, logs, today.toEpochDay())} days.")
            if (waterGoal > 0) {
                val goalDays = notes.count { it.waterGlasses >= waterGoal }
                add("Water goal reached on $goalDays logged days.")
            }
        }
    }
}