package Com.Evorez.executing.core

import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.math.roundToInt

object ThemeMode {
    const val PAPER = "PAPER"
    const val MIDNIGHT = "MIDNIGHT"
    const val SYSTEM = "SYSTEM"
}

object HabitViewMode {
    const val SPLIT = "SPLIT"
    const val CONTINUOUS = "CONTINUOUS"
}

object HabitCellMode {
    const val CHECK_CROSS = "CHECK_CROSS"
    const val TIME_OR_VALUE = "TIME_OR_VALUE"
}

object HabitStatus {
    const val DONE = "DONE"
    const val MISSED = "MISSED"
    /** An intentional rest day: neither done nor missed, and not counted against completion. */
    const val SKIPPED = "SKIPPED"
}

object TaskSlot {
    const val TOP3_1 = "TOP3_1"
    const val TOP3_2 = "TOP3_2"
    const val TOP3_3 = "TOP3_3"
    const val OTHER = "OTHER"
    val TOP3 = listOf(TOP3_1, TOP3_2, TOP3_3)
}

object GoalScope {
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
    const val LIFE = "LIFE"
}

object WeeklyReviewField {
    const val WORKED_WELL = "workedWell"
    const val CHALLENGES = "challenges"
    const val NEXT_WEEK_FOCUS = "nextWeekFocus"
}

/** Fixed mood semantics shared by every mood surface. Labels stay editable; emoji and bands do not. */
object MoodScale {
    const val CLEAN_5 = "CLEAN_5"
    const val RAW_6 = "RAW_6"

    enum class Band { MINT, CYAN, SKY, PEACH, PINK, LAVENDER }

    data class Level(
        val score: Int,
        val emoji: String,
        val label: String,
        val band: Band,
    )

    fun max(scale: String): Int = if (scale == RAW_6) 6 else 5

    fun emoji(scale: String, score: Int): String = if (scale == RAW_6) {
        when (score) {
            6 -> "😄"
            5 -> "🙂"
            4 -> "😟"
            3 -> "😢"
            2 -> "😔"
            1 -> "😵"
            else -> ""
        }
    } else {
        when (score) {
            5 -> "😄"
            4 -> "🙂"
            3 -> "😐"
            2 -> "😕"
            1 -> "😞"
            else -> ""
        }
    }

    fun band(scale: String, score: Int): Band {
        val index = (max(scale) - score).coerceIn(0, Band.entries.lastIndex)
        return Band.entries[index]
    }

    /** Levels are ordered highest/happiest to lowest/saddest, matching the chart rows. */
    fun levels(scale: String, labels: MoodLabelSet): List<Level> {
        val count = max(scale)
        val text = MoodLabels.levels(scale, labels)
        return (count downTo 1).map { score ->
            Level(
                score = score,
                emoji = emoji(scale, score),
                label = text[count - score],
                band = band(scale, score),
            )
        }
    }

    fun faces(scale: String): List<String> = levels(scale, MoodLabelSet()).map { it.emoji }

    fun levelForScore(scale: String, score: Int, labels: MoodLabelSet): Level? =
        levels(scale, labels).firstOrNull { it.score == score }

    fun levelForAverage(scale: String, average: Double, labels: MoodLabelSet): Level {
        val nearest = average.roundToInt().coerceIn(1, max(scale))
        return levels(scale, labels).first { it.score == nearest }
    }
}

enum class BlockColorTag(val label: String) {
    ROUTINE("Routine / Green"),
    PERSONAL("Personal / Yellow"),
    DEEP_WORK("Deep Work / Blue"),
    BREAK("Break / Peach"),
    CREATIVE("Creative / Mint"),
    NIGHT("Night / Lavender");

    companion object {
        fun from(value: String): BlockColorTag = entries.firstOrNull { it.name == value } ?: ROUTINE
    }
}

object PresetQuotes {
    const val WAKE_UP = "Wake up. Do the work. Be better than yesterday. Build the life you want. Repeat."
    const val FUTURE_YOU = "Your future you is watching you."
    val ALL = listOf(WAKE_UP, FUTURE_YOU)
}

object MoodDefaults {
    val CLEAN = listOf("Amazing", "Good", "Okay", "Low", "Bad")
    val RAW = listOf("Happy", "Moderate/ok-ok", "Stressed", "Upset/Sad", "Regret", "Rock Bottom")
}

@Serializable
data class MoodLabelSet(
    val clean: List<String> = MoodDefaults.CLEAN,
    val raw: List<String> = MoodDefaults.RAW,
)

object MoodLabels {
    val DEFAULT_JSON: String = LedgerJson.encodeToString(MoodLabelSet())

    fun decode(json: String): MoodLabelSet = runCatching {
        LedgerJson.decodeFromString<MoodLabelSet>(json)
    }.getOrDefault(MoodLabelSet())

    fun encode(labels: MoodLabelSet): String = LedgerJson.encodeToString(labels)

    fun levels(scale: String, labels: MoodLabelSet): List<String> = when (scale) {
        MoodScale.RAW_6 -> labels.raw.take(6).let { if (it.size == 6) it else MoodDefaults.RAW }
        else -> labels.clean.take(5).let { if (it.size == 5) it else MoodDefaults.CLEAN }
    }

    fun faces(scale: String): List<String> = MoodScale.faces(scale)

    fun max(scale: String): Int = MoodScale.max(scale)
}

@Serializable
data class WeeklyCounter(
    val id: String,
    val label: String = "",
    val value: String = "",
)

object WeeklyMetrics {
    val DEFAULT_COUNTERS = listOf(
        WeeklyCounter("videos", "No. of videos created", ""),
        WeeklyCounter("suppliers", "No. of suppliers checked", ""),
        WeeklyCounter("orders", "Any enquiries / orders", ""),
    )
    val DEFAULT_JSON: String = LedgerJson.encodeToString(DEFAULT_COUNTERS)
    val EMPTY_JSON: String = LedgerJson.encodeToString(emptyList<WeeklyCounter>())

    fun decode(json: String): List<WeeklyCounter> = runCatching {
        LedgerJson.decodeFromString<List<WeeklyCounter>>(json)
    }.getOrDefault(emptyList())

    fun encode(counters: List<WeeklyCounter>): String = LedgerJson.encodeToString(counters)
}

object DateLedger {
    private val fullDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortDayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()
    fun fromEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
    fun formatDate(date: LocalDate): String = date.format(fullDate)
    fun formatMonth(month: YearMonth): String = month.format(monthYear)
    fun formatShort(date: LocalDate): String = date.format(shortDayMonth)

    fun monthBounds(month: YearMonth): LongRange =
        month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()

    /** Two paper-style buckets: days 1..15 and 16..28/29/30/31. */
    fun splitMonth(year: Int, month: Int): List<IntRange> {
        val last = YearMonth.of(year, month).lengthOfMonth()
        return listOf(1..15, 16..last)
    }

    fun isWeekend(epochDay: Long): Boolean {
        val day = fromEpochDay(epochDay).dayOfWeek
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
    }

    fun weekStart(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

    fun isoWeek(date: LocalDate): Pair<Int, Int> =
        date.get(IsoFields.WEEK_BASED_YEAR) to date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    fun startOfIsoWeek(isoYear: Int, isoWeek: Int): LocalDate {
        val weekOneMonday = LocalDate.of(isoYear, 1, 4).with(DayOfWeek.MONDAY)
        return weekOneMonday.plusWeeks((isoWeek - 1).toLong())
    }

    fun maxIsoWeeks(isoYear: Int): Int =
        LocalDate.of(isoYear, 12, 28).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    fun weekLabel(isoYear: Int, isoWeek: Int): String {
        val start = startOfIsoWeek(isoYear, isoWeek)
        val end = start.plusDays(6)
        return "Week $isoWeek: ${formatShort(start)} – ${formatShort(end)}"
    }

    fun shiftIsoWeek(isoYear: Int, isoWeek: Int, delta: Int): Pair<Int, Int> {
        val date = startOfIsoWeek(isoYear, isoWeek).plusWeeks(delta.toLong())
        return isoWeek(date)
    }
}

object TimeLedger {
    fun parseMinutes(value: String): Int? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun formatTime(value: String): String {
        val parsed = parseMinutes(value) ?: return value
        return "${parsed / 60}:${(parsed % 60).toString().padStart(2, '0')}"
    }

    fun formatRange(start: String, end: String): String = "${formatTime(start)} - ${formatTime(end)}"

    fun isValidTime(value: String): Boolean = parseMinutes(value) != null

    /** Handles overnight blocks such as 23:15 - 05:00. */
    fun isNowInBlock(now: LocalTime, start: String, end: String): Boolean {
        val startMinute = parseMinutes(start) ?: return false
        val endMinute = parseMinutes(end) ?: return false
        val nowMinute = now.hour * 60 + now.minute
        return if (startMinute <= endMinute) {
            nowMinute >= startMinute && nowMinute < endMinute
        } else {
            nowMinute >= startMinute || nowMinute < endMinute
        }
    }
}

object HabitStats {
    fun HabitEntity.activeOn(epochDay: Long): Boolean {
        if (createdAtEpochDay > epochDay) return false
        return when {
            archivedAtEpochDay != null -> epochDay <= archivedAtEpochDay!!
            isArchived -> false
            else -> true
        }
    }

    fun activeHabitsOn(habits: List<HabitEntity>, epochDay: Long): List<HabitEntity> =
        habits.filter { it.activeOn(epochDay) }

    fun habitsForMonth(habits: List<HabitEntity>, month: YearMonth): List<HabitEntity> {
        val bounds = DateLedger.monthBounds(month)
        return habits.filter { habit ->
            val archiveDay = habit.archivedAtEpochDay
            habit.createdAtEpochDay <= bounds.last &&
                (archiveDay == null && !habit.isArchived || archiveDay != null && archiveDay >= bounds.first)
        }.sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }

    fun doneIdsByDay(logs: List<HabitLogEntity>): Map<Long, Set<Long>> =
        logs.filter { it.status == HabitStatus.DONE }
            .groupBy { it.epochDay }
            .mapValues { (_, dayLogs) -> dayLogs.map { it.habitId }.toSet() }

    /** Skipped habit-days are neutral: they are removed from the denominator, never the numerator. */
    fun skippedIdsByDay(logs: List<HabitLogEntity>): Map<Long, Set<Long>> =
        logs.filter { it.status == HabitStatus.SKIPPED }
            .groupBy { it.epochDay }
            .mapValues { (_, dayLogs) -> dayLogs.map { it.habitId }.toSet() }

    /**
     * Completion is DONE habit-days divided by every active habit-day through [throughDay].
     * Both CHECK_CROSS and TIME_OR_VALUE DONE entries count; MISSED and blank cells do not.
     * Archived habits stay in past history but disappear after archivedAtEpochDay.
     */
    fun monthlyCompletion(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDay: Long,
        endDay: Long,
        throughDay: Long = endDay,
    ): Int {
        val lastDay = minOf(endDay, throughDay)
        if (lastDay < startDay) return 0
        val doneByDay = doneIdsByDay(logs)
        val skippedByDay = skippedIdsByDay(logs)
        var possible = 0
        var done = 0
        for (day in startDay..lastDay) {
            val active = activeHabitsOn(habits, day)
            val skipped = skippedByDay[day] ?: emptySet()
            val counted = active.filter { it.id !in skipped }
            possible += counted.size
            done += counted.count { it.id in (doneByDay[day] ?: emptySet()) }
        }
        return if (possible == 0) 0 else (done * 100f / possible).roundToInt()
    }

    /** Consecutive days ending at [endDay] on which every active habit is DONE. */
    fun currentDailyStreak(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        endDay: Long,
    ): Int {
        val doneByDay = doneIdsByDay(logs)
        val skippedByDay = skippedIdsByDay(logs)
        var streak = 0
        var day = endDay
        repeat(3660) {
            val active = activeHabitsOn(habits, day)
            if (active.isEmpty()) return streak
            val skipped = skippedByDay[day] ?: emptySet()
            val counted = active.filter { it.id !in skipped }
            if (counted.isEmpty()) {
                // Every active habit was skipped: a neutral day, not a broken streak.
                day--
                return@repeat
            }
            val done = doneByDay[day] ?: emptySet()
            if (!counted.all { it.id in done }) return streak
            streak++
            day--
        }
        return streak
    }

    fun longestStreakInRange(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDay: Long,
        endDay: Long,
    ): Int {
        val doneByDay = doneIdsByDay(logs)
        val skippedByDay = skippedIdsByDay(logs)
        var longest = 0
        var current = 0
        for (day in startDay..endDay) {
            val active = activeHabitsOn(habits, day)
            val skipped = skippedByDay[day] ?: emptySet()
            val counted = active.filter { it.id !in skipped }
            if (counted.isEmpty()) continue // every active habit skipped: neutral day
            val done = doneByDay[day] ?: emptySet()
            val allDone = counted.all { it.id in done }
            current = if (allDone) current + 1 else 0
            longest = maxOf(longest, current)
        }
        return longest
    }

    fun rowDoneCount(habit: HabitEntity, logs: List<HabitLogEntity>, days: LongRange): Int =
        logs.count { log ->
            log.habitId == habit.id && log.status == HabitStatus.DONE && log.epochDay in days
        }
}

data class WeeklyScorecard(
    val habitExecutionPercent: Int,
    val topStreak: Int,
    val avgSleep: Double,
    val avgMood: Double,
    val topThreeCompleted: Int,
    val topThreePossible: Int = 21,
)

/**
 * DISCIPLINE-01: a discipline day is a day with at least one active habit where at least
 * [DAY_THRESHOLD] of the non-skipped habits were done. The metric is descriptive: it counts
 * days, it does not judge them.
 */
object Discipline {
    const val DAY_THRESHOLD = 0.8f

    fun isDisciplineDay(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        epochDay: Long,
    ): Boolean {
        val active = HabitStats.activeHabitsOn(habits, epochDay)
        if (active.isEmpty()) return false
        val skipped = HabitStats.skippedIdsByDay(logs)[epochDay] ?: emptySet()
        val counted = active.filter { it.id !in skipped }
        if (counted.isEmpty()) return false
        val done = HabitStats.doneIdsByDay(logs)[epochDay] ?: emptySet()
        return counted.count { it.id in done }.toFloat() / counted.size >= DAY_THRESHOLD
    }

    fun qualifyingDays(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDay: Long,
        endDay: Long,
    ): Int {
        var days = 0
        for (day in startDay..endDay) {
            if (isDisciplineDay(habits, logs, day)) days++
        }
        return days
    }

    fun currentStreak(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        endDay: Long,
    ): Int {
        var streak = 0
        var day = endDay
        // Today only joins the streak once it actually qualifies; an open day is not a break.
        if (!isDisciplineDay(habits, logs, day)) day--
        repeat(3660) {
            if (isDisciplineDay(habits, logs, day)) {
                streak++
                day--
            } else {
                return streak
            }
        }
        return streak
    }
}

object WeeklyStats {
    fun compute(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<DailyTaskEntity>,
        notes: List<DailyNoteEntity>,
        startDay: Long,
        endDay: Long,
    ): WeeklyScorecard {
        val sleeps = notes.mapNotNull { it.sleepHours }
        val moods = notes.mapNotNull { it.moodScore?.toDouble() }
        return WeeklyScorecard(
            habitExecutionPercent = HabitStats.monthlyCompletion(habits, logs, startDay, endDay, endDay),
            topStreak = HabitStats.longestStreakInRange(habits, logs, startDay, endDay),
            avgSleep = if (sleeps.isEmpty()) 0.0 else sleeps.average(),
            avgMood = if (moods.isEmpty()) 0.0 else moods.average(),
            topThreeCompleted = tasks.count { it.slotType in TaskSlot.TOP3 && it.isCompleted && it.title.isNotBlank() },
        )
    }
}

object TemplateInstantiator {
    /** A new day receives template rows; an already-edited day is never overwritten. */
    fun instantiate(
        templates: List<TimeBlockTemplateEntity>,
        epochDay: Long,
        existingBlocks: List<DailyTimeBlockEntity>,
    ): List<DailyTimeBlockEntity> {
        if (existingBlocks.isNotEmpty()) return emptyList()
        return templates.sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .mapIndexed { index, template ->
                DailyTimeBlockEntity(
                    id = 0,
                    epochDay = epochDay,
                    startTime = template.startTime,
                    endTime = template.endTime,
                    title = template.title,
                    colorTag = template.colorTag,
                    isCompleted = false,
                    sortOrder = index,
                )
            }
    }
}
