package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.TimetableEntryEntity
import java.time.LocalDate

/** Two periods of a timetable that claim the same clock time on the same weekday. */
data class TimetableConflict(
    val dayOfWeek: Int,
    val firstEntryId: Long,
    val secondEntryId: Long,
    val firstSubject: String,
    val secondSubject: String,
    val overlapMinutes: Int
)

/**
 * Timetable conflict detection (roadmap P6 "Conflict detection").
 *
 * The roadmap asked for this and the codebase already had [OverlapDetector] — but that one only
 * understands `PlannerBlockEntity` and timed `HabitEntity`, so nothing ever checked a timetable.
 * Rather than delete the dead detector, this is the missing half: same weekday, overlapping
 * minute range, and both periods actually in force on the same date.
 *
 * Rules that matter and are easy to get wrong:
 * - periods only clash on the *same* weekday (`dayOfWeek` is 1..7, Mon..Sun);
 * - two periods touch cleanly when one ends exactly when the next starts (`end == start`) —
 *   that is a back-to-back class, not a conflict;
 * - `effectiveUntilDateIso` may be null (open-ended) and is treated as "still running";
 * - an archived/paused period cannot conflict with anything;
 * - a period that fails its own validity check (blank subject, end <= start) is skipped instead of
 *   producing a phantom conflict for a row the importer would have rejected anyway.
 */
object TimetableConflictDetector {

    fun detect(
        entries: List<TimetableEntryEntity>,
        onDate: LocalDate? = null
    ): List<TimetableConflict> {
        val live = entries.filter { e ->
            !e.isArchived &&
                !e.isPaused &&
                e.subject.isNotBlank() &&
                e.endMinutes > e.startMinutes &&
                e.startMinutes in 0..1439 &&
                e.endMinutes in 1..1440 &&
                (onDate == null || isInForceOn(e, onDate))
        }
        if (live.size < 2) return emptyList()

        val conflicts = mutableListOf<TimetableConflict>()
        live.groupBy { it.dayOfWeek }.forEach { (day, dayEntries) ->
            val sorted = dayEntries.sortedWith(compareBy({ it.startMinutes }, { it.endMinutes }))
            for (i in sorted.indices) {
                val a = sorted[i]
                for (j in i + 1 until sorted.size) {
                    val b = sorted[j]
                    if (b.startMinutes >= a.endMinutes) break // sorted by start: no later row can clash
                    val overlap = minOf(a.endMinutes, b.endMinutes) - maxOf(a.startMinutes, b.startMinutes)
                    if (overlap > 0) {
                        conflicts += TimetableConflict(
                            dayOfWeek = day,
                            firstEntryId = a.id,
                            secondEntryId = b.id,
                            firstSubject = a.subject,
                            secondSubject = b.subject,
                            overlapMinutes = overlap
                        )
                    }
                }
            }
        }
        return conflicts
    }

    /** True when the period's [effectiveFromDateIso]..[effectiveUntilDateIso] window covers [date]. */
    fun isInForceOn(entry: TimetableEntryEntity, date: LocalDate): Boolean {
        val from = parseOrNull(entry.effectiveFromDateIso)
        if (from != null && date.isBefore(from)) return false
        val until = entry.effectiveUntilDateIso?.let(::parseOrNull)
        if (until != null && date.isAfter(until)) return false
        return true
    }

    private fun parseOrNull(raw: String?): LocalDate? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        return runCatching { LocalDate.parse(text) }.getOrNull()
    }
}
