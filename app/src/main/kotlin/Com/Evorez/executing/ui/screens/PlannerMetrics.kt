package Com.Evorez.executing.ui.screens

import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.data.DailyNoteEntity
import java.time.LocalDate

internal data class MoodChartPoint(
    /** Monday = 0, Sunday = 6. */
    val dayIndex: Int,
    val score: Int,
)

/** Monday-first dates for the week containing [date]. */
internal fun plannerWeekDays(date: LocalDate): List<LocalDate> {
    val start = DateLedger.weekStart(date)
    return List(7) { offset -> start.plusDays(offset.toLong()) }
}

/**
 * Only real in-range mood entries become plot points. Missing days stay missing;
 * no zero/default score is invented for the chart.
 */
internal fun moodChartPoints(
    weekStart: LocalDate,
    notes: List<DailyNoteEntity>,
    maxScore: Int,
): List<MoodChartPoint> {
    val days = plannerWeekDays(weekStart)
    val indexByDay = days.withIndex().associate { (index, day) -> day.toEpochDay() to index }
    return notes.mapNotNull { note ->
        val index = indexByDay[note.epochDay] ?: return@mapNotNull null
        val score = note.moodScore ?: return@mapNotNull null
        if (score !in 1..maxScore) return@mapNotNull null
        MoodChartPoint(dayIndex = index, score = score)
    }.sortedBy { it.dayIndex }
}

/** Real duration between two valid HH:mm values; overnight blocks are supported. */
internal fun plannerBlockDuration(start: String, end: String): String? {
    val startMinutes = Com.Evorez.executing.core.TimeLedger.parseMinutes(start) ?: return null
    val endMinutes = Com.Evorez.executing.core.TimeLedger.parseMinutes(end) ?: return null
    val minutes = (endMinutes - startMinutes + 24 * 60) % (24 * 60)
    if (minutes == 0) return null
    val hours = minutes / 60
    val remainder = minutes % 60
    return when {
        hours == 0 -> "${remainder}m"
        remainder == 0 -> "${hours}h"
        else -> "${hours}h ${remainder}m"
    }
}