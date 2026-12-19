package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class StreakDayStatus(val label: String, val shortHint: String) {
    COMPLETED("Completed", "At least one habit or priority completed"),
    PARTIAL("Partial", "Progress logged without reaching full completion"),
    MISSED("Missed", "Scheduled activity without completion"),
    REST_DAY("Rest day", "Scheduled off-day preserving your active streak"),
    INTENTIONALLY_SKIPPED("Intentionally skipped", "Deliberate skip preserving streak continuity"),
    RESCUED("Rescued", "Streak preserved without adding a genuine qualifying day"),
    TODAY("Today", "Today's execution is still open"),
    FUTURE("Future", "Upcoming date — cannot be completed early")
}

data class StreakDateRange(
    val startDateIso: String,
    val endDateIso: String,
    val lengthDays: Int
)

data class StreakCalendarDay(
    val date: LocalDate,
    val dateIso: String,
    val status: StreakDayStatus,
    val isToday: Boolean,
    val isInCurrentMonth: Boolean = true,
    val isBeforeUserHistory: Boolean = false,
    val completedCount: Int = 0,
    val partialCount: Int = 0,
    val scheduledCount: Int = 0
)

data class MonthlyStreakCalendarData(
    val yearMonth: YearMonth,
    val days: List<StreakCalendarDay>,
    val qualifyingDaysInMonth: Int,
    val scheduledDaysInMonth: Int,
    val consistencyPercent: Int,
    val habitConsistencyPercent: Int? = null
)

data class StreakIntelligenceSummary(
    val todayIso: String = LocalDate.now().toString(),
    val currentExecutionStreak: Int = 0,
    val currentGenuineStreak: Int = 0,
    val personalBestStreak: Int = 0,
    val totalQualifyingDays: Int = 0,
    val rescuedDaysCount: Int = 0,
    val nextRank: DisciplineRank? = DisciplineRank.INITIATE,
    val daysRemainingToNextRank: Int = DisciplineRank.INITIATE.requiredDays,
    val longestStreakRange: StreakDateRange? = null,
    val lastSevenDays: List<StreakCalendarDay> = emptyList(),
    val currentMonthCalendar: MonthlyStreakCalendarData = MonthlyStreakCalendarData(
        yearMonth = YearMonth.now(),
        days = emptyList(),
        qualifyingDaysInMonth = 0,
        scheduledDaysInMonth = 0,
        consistencyPercent = 0
    ),
    val monthsByKey: Map<YearMonth, MonthlyStreakCalendarData> = emptyMap(),
    val rulesSummary: List<String> = DEFAULT_RULES_SUMMARY,
    val isClockRollbackDetected: Boolean = false
) {
    companion object {
        val DEFAULT_RULES_SUMMARY: List<String> = listOf(
            "A genuine qualifying day is earned by completing at least one scheduled habit or task on that calendar day.",
            "Scheduled rest days and intentional skips preserve your active execution streak without inflating genuine rank days.",
            "Rescued days preserve streak continuity only and never count toward Discipline Rank milestones.",
            "Future dates cannot be pre-logged, and clock rollbacks are detected to protect milestone integrity."
        )
    }
}

object StreakIntelligenceEngine {

    fun analyze(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        rescuedDateIsos: Set<String> = emptySet(),
        rankingState: DisciplineRankingState? = null,
        selectedMonth: YearMonth? = null,
        today: LocalDate = SystemExecutingClock.today(),
        highestObservedDate: LocalDate? = null,
        rescuePolicy: StreakRescuePolicy = DisabledStreakRescuePolicy
    ): StreakIntelligenceSummary {
        val streakSummary = StreakCalculator.calculateExecutionStreak(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = rescuedDateIsos,
            today = today,
            highestObservedDate = highestObservedDate,
            rescuePolicy = rescuePolicy
        )

        val resolvedRanking = rankingState ?: DisciplineRankingEngine.evaluate(
            habits = habits,
            logs = logs,
            tasks = tasks,
            today = today
        ).state

        val context = buildDayLookupContext(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = streakSummary.rescuedDateIsos,
            today = today
        )

        val lastSevenDays = (6L downTo 0L).map { offset ->
            evaluateDay(
                date = today.minusDays(offset),
                today = today,
                ctx = context,
                isInCurrentMonth = true
            )
        }

        val targetMonth = selectedMonth ?: YearMonth.from(today)
        val monthData = buildMonthCalendar(
            yearMonth = targetMonth,
            today = today,
            ctx = context
        )

        val currentYm = YearMonth.from(today)
        val earliestYm = context.earliestContextDate?.let { YearMonth.from(it) } ?: currentYm
        val minBoundYm = maxOf(earliestYm, currentYm.minusMonths(11))
        val monthsByKey = linkedMapOf<YearMonth, MonthlyStreakCalendarData>()
        var cursorYm = minBoundYm
        while (!cursorYm.isAfter(currentYm)) {
            monthsByKey[cursorYm] = if (cursorYm == targetMonth) {
                monthData
            } else {
                buildMonthCalendar(yearMonth = cursorYm, today = today, ctx = context)
            }
            cursorYm = cursorYm.plusMonths(1)
        }

        val longestRange = computeLongestStreakRange(
            today = today,
            ctx = context
        )

        return StreakIntelligenceSummary(
            todayIso = today.toString(),
            currentExecutionStreak = streakSummary.currentExecutionStreak,
            currentGenuineStreak = streakSummary.currentUninterruptedStreak,
            personalBestStreak = streakSummary.longestExecutionStreak,
            totalQualifyingDays = streakSummary.totalQualifyingDays,
            rescuedDaysCount = streakSummary.rescuedDaysCount,
            nextRank = resolvedRanking.nextRank,
            daysRemainingToNextRank = resolvedRanking.daysRemainingToNextRank,
            longestStreakRange = longestRange,
            lastSevenDays = lastSevenDays,
            currentMonthCalendar = monthData,
            monthsByKey = monthsByKey,
            isClockRollbackDetected = streakSummary.isClockRollbackDetected
        )
    }

    fun buildMonthCalendar(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        rescuedDateIsos: Set<String> = emptySet(),
        yearMonth: YearMonth,
        today: LocalDate = SystemExecutingClock.today()
    ): MonthlyStreakCalendarData {
        val streakSummary = StreakCalculator.calculateExecutionStreak(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = rescuedDateIsos,
            today = today
        )
        val ctx = buildDayLookupContext(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = streakSummary.rescuedDateIsos,
            today = today
        )
        return buildMonthCalendar(yearMonth = yearMonth, today = today, ctx = ctx)
    }

    fun buildMonthGrid(
        monthData: MonthlyStreakCalendarData,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
    ): List<StreakCalendarDay?> {
        val firstOfMonth = monthData.yearMonth.atDay(1)
        val offset = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val cells = ArrayList<StreakCalendarDay?>(offset + monthData.days.size)
        repeat(offset) { cells.add(null) }
        cells.addAll(monthData.days)
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    private data class DayLookupContext(
        val genuineDates: Set<LocalDate>,
        val rescuedDates: Set<LocalDate>,
        val logsByHabitAndDate: Map<Pair<Long, String>, HabitLogEntity>,
        val logsByDate: Map<String, List<HabitLogEntity>>,
        val tasksByDate: Map<String, List<TaskEntity>>,
        val allHabits: List<HabitEntity>,
        val allLogs: List<HabitLogEntity>,
        val activeHabits: List<HabitEntity>,
        val habitStartDates: Map<Long, LocalDate>,
        val habitEndDates: Map<Long, LocalDate?>,
        val earliestContextDate: LocalDate?
    )

    private fun buildDayLookupContext(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        rescuedDateIsos: Set<String>,
        today: LocalDate
    ): DayLookupContext {
        val genuineDates = linkedSetOf<LocalDate>()
        logs.forEach { log ->
            if (log.state == HabitDayState.COMPLETED) {
                parseValidPastOrToday(log.dateIso, today)?.let { genuineDates.add(it) }
            }
        }
        tasks.forEach { task ->
            if (task.isCompleted) {
                parseValidPastOrToday(task.dateIso, today)?.let { genuineDates.add(it) }
            }
        }
        val rescuedDates = rescuedDateIsos
            .asSequence()
            .mapNotNull { parseValidPastOrToday(it, today) }
            .filter { it !in genuineDates }
            .toCollection(linkedSetOf())

        val activeHabits = habits.filter { !it.isArchived }
        val habitStartDates = activeHabits.associate { h ->
            h.id to (parseDateOrNull(h.startDateIso) ?: today)
        }
        val habitEndDates = activeHabits.associate { h ->
            h.id to h.endDateIso?.let(::parseDateOrNull)
        }

        val candidateDates = buildList {
            addAll(genuineDates)
            addAll(rescuedDates)
            habitStartDates.values.forEach { if (!it.isAfter(today)) add(it) }
            tasks.mapNotNull { parseValidPastOrToday(it.dateIso, today) }.forEach { add(it) }
            logs.mapNotNull { parseValidPastOrToday(it.dateIso, today) }.forEach { add(it) }
        }

        return DayLookupContext(
            genuineDates = genuineDates,
            rescuedDates = rescuedDates,
            logsByHabitAndDate = logs.associateBy { it.habitId to it.dateIso },
            logsByDate = logs.groupBy { it.dateIso },
            tasksByDate = tasks.groupBy { it.dateIso },
            allHabits = habits,
            allLogs = logs,
            activeHabits = activeHabits,
            habitStartDates = habitStartDates,
            habitEndDates = habitEndDates,
            earliestContextDate = candidateDates.minOrNull()
        )
    }

    private fun buildMonthCalendar(
        yearMonth: YearMonth,
        today: LocalDate,
        ctx: DayLookupContext
    ): MonthlyStreakCalendarData {
        val daysInMonth = yearMonth.lengthOfMonth()
        val days = (1..daysInMonth).map { day ->
            evaluateDay(
                date = yearMonth.atDay(day),
                today = today,
                ctx = ctx,
                isInCurrentMonth = true
            )
        }
        val eligiblePastOrToday = days.filter { !it.date.isAfter(today) && !it.isBeforeUserHistory }
        val qualifyingInMonth = eligiblePastOrToday.count { it.status == StreakDayStatus.COMPLETED }
        // Exclude still-open TODAY from missed/scheduled denominator until completed or partial,
        // matching Home/Insights/Calendar (includePendingAsScheduled = false).
        val scheduledDaysInMonth = eligiblePastOrToday.count {
            it.status == StreakDayStatus.COMPLETED ||
                it.status == StreakDayStatus.PARTIAL ||
                it.status == StreakDayStatus.MISSED
        }
        val consistencyPercent = if (scheduledDaysInMonth <= 0) {
            if (qualifyingInMonth > 0) 100 else 0
        } else {
            ((qualifyingInMonth.toFloat() / scheduledDaysInMonth.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)
        }
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()
        val effectiveEnd = if (monthEnd.isAfter(today)) today else monthEnd
        val habitConsistencyPercent = if (monthStart.isAfter(today)) {
            null
        } else {
            ExecutionStatsCalculator.summarizeRange(
                habits = ctx.allHabits,
                logs = ctx.allLogs,
                startDate = monthStart,
                endDate = effectiveEnd,
                today = today,
                includePendingAsScheduled = false
            ).ratePercent
        }
        return MonthlyStreakCalendarData(
            yearMonth = yearMonth,
            days = days,
            qualifyingDaysInMonth = qualifyingInMonth,
            scheduledDaysInMonth = scheduledDaysInMonth,
            consistencyPercent = consistencyPercent,
            habitConsistencyPercent = habitConsistencyPercent
        )
    }

    private fun evaluateDay(
        date: LocalDate,
        today: LocalDate,
        ctx: DayLookupContext,
        isInCurrentMonth: Boolean
    ): StreakCalendarDay {
        val iso = date.toString()
        val isToday = date == today

        if (date.isAfter(today)) {
            return StreakCalendarDay(
                date = date,
                dateIso = iso,
                status = StreakDayStatus.FUTURE,
                isToday = false,
                isInCurrentMonth = isInCurrentMonth
            )
        }

        val dayLogs = ctx.logsByDate[iso].orEmpty()
        val dayTasks = ctx.tasksByDate[iso].orEmpty()

        val completedHabitLogs = dayLogs.count { it.state == HabitDayState.COMPLETED }
        val completedTasks = dayTasks.count { it.isCompleted }
        val completedCount = completedHabitLogs + completedTasks

        val partialLogs = dayLogs.count {
            it.state == HabitDayState.PARTIALLY_COMPLETED ||
                (it.state == HabitDayState.PENDING && it.recordedValue > 0.0)
        }
        val intentionallySkippedLogs = dayLogs.count { it.state == HabitDayState.INTENTIONALLY_SKIPPED }

        var scheduledHabitCount = 0
        var intentionallySkippedCount = intentionallySkippedLogs
        var restDayHabitCount = 0

        for (habit in ctx.activeHabits) {
            val start = ctx.habitStartDates[habit.id] ?: continue
            if (date.isBefore(start)) continue
            val end = ctx.habitEndDates[habit.id]
            if (end != null && date.isAfter(end)) continue
            if (habit.scheduleType == ScheduleType.ONCE && start != date) continue

            val log = ctx.logsByHabitAndDate[habit.id to iso]
            val resolvedState = HabitScheduleEngine.resolveDayState(
                habit = habit,
                date = date,
                log = log,
                today = today
            )
            when (resolvedState) {
                HabitDayState.NOT_SCHEDULED -> restDayHabitCount++
                HabitDayState.INTENTIONALLY_SKIPPED -> intentionallySkippedCount++
                else -> scheduledHabitCount++
            }
        }

        val totalScheduledCount = scheduledHabitCount + dayTasks.size
        val isBeforeHistory = (ctx.earliestContextDate == null || date.isBefore(ctx.earliestContextDate)) &&
            completedCount == 0 && partialLogs == 0 && dayTasks.isEmpty() && date !in ctx.rescuedDates

        val status = when {
            date in ctx.genuineDates -> StreakDayStatus.COMPLETED
            date in ctx.rescuedDates -> StreakDayStatus.RESCUED
            partialLogs > 0 -> StreakDayStatus.PARTIAL
            totalScheduledCount == 0 && intentionallySkippedCount > 0 -> StreakDayStatus.INTENTIONALLY_SKIPPED
            totalScheduledCount == 0 && restDayHabitCount > 0 -> StreakDayStatus.REST_DAY
            isToday -> StreakDayStatus.TODAY
            isBeforeHistory -> StreakDayStatus.REST_DAY
            totalScheduledCount == 0 -> StreakDayStatus.REST_DAY
            else -> StreakDayStatus.MISSED
        }

        return StreakCalendarDay(
            date = date,
            dateIso = iso,
            status = status,
            isToday = isToday,
            isInCurrentMonth = isInCurrentMonth,
            isBeforeUserHistory = isBeforeHistory,
            completedCount = completedCount,
            partialCount = partialLogs,
            scheduledCount = totalScheduledCount
        )
    }

    private fun computeLongestStreakRange(
        today: LocalDate,
        ctx: DayLookupContext
    ): StreakDateRange? {
        if (ctx.genuineDates.isEmpty()) return null
        val earliest = minOf(
            ctx.genuineDates.min(),
            ctx.rescuedDates.minOrNull() ?: today
        )

        var bestLength = 0
        var bestStart: LocalDate? = null
        var bestEnd: LocalDate? = null

        var runningLength = 0
        var runningStart: LocalDate? = null
        var runningLastActive: LocalDate? = null

        var cursor = earliest
        while (!cursor.isAfter(today)) {
            val day = evaluateDay(cursor, today, ctx, isInCurrentMonth = true)
            when (day.status) {
                StreakDayStatus.COMPLETED -> {
                    if (runningLength == 0) {
                        runningStart = cursor
                    }
                    runningLength++
                    runningLastActive = cursor
                    if (runningLength >= bestLength) {
                        bestLength = runningLength
                        bestStart = runningStart
                        bestEnd = runningLastActive
                    }
                }
                StreakDayStatus.RESCUED,
                StreakDayStatus.REST_DAY,
                StreakDayStatus.INTENTIONALLY_SKIPPED -> {
                    if (runningLength > 0 && runningLastActive == null) {
                        runningLastActive = cursor
                    }
                }
                StreakDayStatus.TODAY -> {
                    // Pending today preserves yesterday's open run
                }
                StreakDayStatus.PARTIAL,
                StreakDayStatus.MISSED,
                StreakDayStatus.FUTURE -> {
                    runningLength = 0
                    runningStart = null
                    runningLastActive = null
                }
            }
            cursor = cursor.plusDays(1)
        }

        val start = bestStart ?: return null
        val end = bestEnd ?: start
        if (bestLength <= 0) return null
        return StreakDateRange(
            startDateIso = start.toString(),
            endDateIso = end.toString(),
            lengthDays = bestLength
        )
    }

    private fun parseDateOrNull(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw) }.getOrNull()

    private fun parseValidPastOrToday(raw: String, today: LocalDate): LocalDate? {
        val parsed = parseDateOrNull(raw) ?: return null
        return if (parsed.isAfter(today)) null else parsed
    }
}
