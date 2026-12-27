package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import java.time.DayOfWeek
import java.time.LocalDate

enum class TimetableSlotKind(val label: String) {
    CLASS("Class"),
    BREAK("Break"),
    LUNCH("Lunch");

    val isBreakOrLunch: Boolean get() = this == BREAK || this == LUNCH

    companion object {
        fun fromRaw(raw: String?): TimetableSlotKind {
            val head = raw?.substringBefore('|')?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(head, ignoreCase = true) || it.label.equals(head, ignoreCase = true) }
                ?: CLASS
        }
    }
}

data class TimetableSubjectColorOption(
    val key: String,
    val label: String,
    val argbHex: String,
    val argbLong: Long
)

object TimetableSubjectPalette {
    const val AUTO_KEY = "AUTO"

    val options: List<TimetableSubjectColorOption> = listOf(
        TimetableSubjectColorOption("COBALT", "Cobalt", "#3B82F6", 0xFF3B82F6),
        TimetableSubjectColorOption("EMERALD", "Emerald", "#10B981", 0xFF10B981),
        TimetableSubjectColorOption("AMBER", "Amber", "#F59E0B", 0xFFF59E0B),
        TimetableSubjectColorOption("CORAL", "Coral", "#F43F5E", 0xFFF43F5E),
        TimetableSubjectColorOption("VIOLET", "Violet", "#8B5CF6", 0xFF8B5CF6),
        TimetableSubjectColorOption("TEAL", "Teal", "#14B8A6", 0xFF14B8A6),
        TimetableSubjectColorOption("INDIGO", "Indigo", "#6366F1", 0xFF6366F1),
        TimetableSubjectColorOption("SLATE", "Slate", "#64748B", 0xFF64748B)
    )

    fun encodeCategory(kind: TimetableSlotKind, colorKey: String): String {
        val cleanColor = colorKey.trim().uppercase().takeIf { key ->
            key != AUTO_KEY && options.any { it.key == key }
        }
        return if (cleanColor == null) kind.label else "${kind.label}|$cleanColor"
    }

    fun parseCategory(rawCategory: String?): Pair<TimetableSlotKind, String> {
        val kind = TimetableSlotKind.fromRaw(rawCategory)
        val rawColor = rawCategory?.substringAfter('|', missingDelimiterValue = "")?.trim()?.uppercase().orEmpty()
        val matched = options.firstOrNull { it.key == rawColor || it.argbHex.equals(rawColor, ignoreCase = true) }
        return kind to (matched?.key ?: AUTO_KEY)
    }

    fun resolveArgb(colorKey: String): Long? {
        return options.firstOrNull { it.key == colorKey }?.argbLong
    }
}

data class ManualTimetableDraftSlot(
    val key: String,
    val slotKind: TimetableSlotKind = TimetableSlotKind.CLASS,
    val subject: String = "",
    val room: String = "",
    val instructor: String = "",
    val dayOfWeek: Int = DayOfWeek.MONDAY.value,
    val startMinutes: Int = 9 * 60,
    val endMinutes: Int = 10 * 60,
    val colorKey: String = TimetableSubjectPalette.AUTO_KEY,
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 10
) {
    fun toEntryOrNull(
        batchId: Long,
        effectiveFromDateIso: String,
        effectiveUntilDateIso: String?
    ): TimetableEntryEntity? {
        val cleanSubject = when {
            subject.isNotBlank() -> subject.trim()
            slotKind == TimetableSlotKind.BREAK -> "Break"
            slotKind == TimetableSlotKind.LUNCH -> "Lunch Break"
            else -> return null
        }
        val safeStart = startMinutes.coerceIn(0, 1435)
        val safeEnd = endMinutes.coerceIn(safeStart + 5, 1440)
        return TimetableEntryEntity(
            batchId = batchId,
            subject = cleanSubject,
            room = if (slotKind.isBreakOrLunch) "" else room.trim(),
            instructor = if (slotKind.isBreakOrLunch) "" else instructor.trim(),
            dayOfWeek = dayOfWeek.coerceIn(1, 7),
            startMinutes = safeStart,
            endMinutes = safeEnd,
            category = TimetableSubjectPalette.encodeCategory(slotKind, colorKey),
            effectiveFromDateIso = effectiveFromDateIso,
            effectiveUntilDateIso = effectiveUntilDateIso,
            reminderEnabled = if (slotKind.isBreakOrLunch) false else reminderEnabled,
            reminderOffsetMinutes = reminderOffsetMinutes.coerceIn(0, 120),
            confidenceScore = 1.0f
        )
    }
}

object TimetableManualEditorEngine {

    /**
     * Copies every period on [sourceDay] to [targetDay], preserving order, colors, break/lunch slots,
     * and skipping exact slot duplicates already present on [targetDay].
     */
    fun duplicateDaySchedule(
        slots: List<ManualTimetableDraftSlot>,
        sourceDay: Int,
        targetDay: Int,
        nextKey: () -> String
    ): List<ManualTimetableDraftSlot> {
        if (sourceDay == targetDay || sourceDay !in 1..7 || targetDay !in 1..7) return slots
        val sourceSlots = slots.filter { it.dayOfWeek == sourceDay }
        if (sourceSlots.isEmpty()) return slots

        val existingOnTarget = slots.filter { it.dayOfWeek == targetDay }
        val additions = sourceSlots.mapNotNull { src ->
            val duplicateExists = existingOnTarget.any { ex ->
                ex.startMinutes == src.startMinutes &&
                    ex.endMinutes == src.endMinutes &&
                    ex.subject.trim().equals(src.subject.trim(), ignoreCase = true) &&
                    ex.slotKind == src.slotKind
            }
            if (duplicateExists) {
                null
            } else {
                src.copy(key = nextKey(), dayOfWeek = targetDay)
            }
        }
        return (slots + additions).sortedWith(
            compareBy<ManualTimetableDraftSlot> { it.dayOfWeek }
                .thenBy { it.startMinutes }
                .thenBy { it.endMinutes }
        )
    }

    /**
     * Copies Monday's schedule to every selected day in [targetDays] (1..7, excluding Monday).
     */
    fun copyMondayToSelectedDays(
        slots: List<ManualTimetableDraftSlot>,
        targetDays: Set<Int>,
        nextKey: () -> String
    ): List<ManualTimetableDraftSlot> {
        var current = slots
        targetDays.filter { it in 2..7 }.sorted().forEach { day ->
            current = duplicateDaySchedule(current, DayOfWeek.MONDAY.value, day, nextKey)
        }
        return current
    }

    fun fromExistingEntry(entry: TimetableEntryEntity, key: String): ManualTimetableDraftSlot {
        val (kind, colorKey) = TimetableSubjectPalette.parseCategory(entry.category)
        return ManualTimetableDraftSlot(
            key = key,
            slotKind = kind,
            subject = entry.subject,
            room = entry.room,
            instructor = entry.instructor,
            dayOfWeek = entry.dayOfWeek,
            startMinutes = entry.startMinutes,
            endMinutes = entry.endMinutes,
            colorKey = colorKey,
            reminderEnabled = entry.reminderEnabled,
            reminderOffsetMinutes = entry.reminderOffsetMinutes
        )
    }
}

data class ResolvedTimetableOccurrence(
    val entryId: Long,
    val batchId: Long,
    val batchName: String,
    val dateIso: String,
    val subject: String,
    val room: String,
    val instructor: String,
    val notes: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val reminderEnabled: Boolean,
    val reminderOffsetMinutes: Int,
    val isBatchPaused: Boolean,
    val isEntryPaused: Boolean,
    val isOverriddenForDate: Boolean,
    val isSkippedForDate: Boolean,
    val slotKind: TimetableSlotKind = TimetableSlotKind.CLASS,
    val colorKey: String = TimetableSubjectPalette.AUTO_KEY
) {
    val isActiveForDate: Boolean get() = !isBatchPaused && !isEntryPaused && !isSkippedForDate
}

data class TimetableSlotConflict(
    val candidateSubject: String,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val conflictingTitle: String,
    val conflictSource: String,
    val overlapMinutes: Int,
    val isExactDuplicate: Boolean
)

/**
 * Pure, deterministic resolver for semester recurring timetable classes.
 * Timetable entries never mutate or pollute Habit logs, Execution Score, Streaks, or Top 3 Priorities.
 */
object TimetableScheduleResolver {

    fun occurrencesForDate(
        date: LocalDate,
        batches: List<TimetableBatchEntity>,
        entries: List<TimetableEntryEntity>,
        overrides: List<TimetableOccurrenceOverrideEntity>,
        includePaused: Boolean = false,
        includeSkipped: Boolean = false
    ): List<ResolvedTimetableOccurrence> {
        val dateIso = date.toString()
        val dayOfWeek = date.dayOfWeek.value // 1=Mon .. 7=Sun
        val batchById = batches.associateBy { it.id }
        val overrideByEntryDate = overrides.associateBy { it.entryId to it.dateIso }

        return entries.asSequence()
            .filter { entry ->
                if (entry.isArchived) return@filter false
                if (entry.dayOfWeek != dayOfWeek) return@filter false
                val batch = batchById[entry.batchId] ?: return@filter false
                if (batch.isArchived) return@filter false
                if (!includePaused && (batch.isPaused || entry.isPaused)) return@filter false

                val effectiveStart = maxDateIso(batch.startDateIso, entry.effectiveFromDateIso)
                if (effectiveStart != null && dateIso < effectiveStart) return@filter false

                val effectiveEnd = minDateIso(batch.endDateIso, entry.effectiveUntilDateIso)
                if (effectiveEnd != null && dateIso > effectiveEnd) return@filter false
                true
            }
            .mapNotNull { entry ->
                val batch = batchById[entry.batchId] ?: return@mapNotNull null
                val ov = overrideByEntryDate[entry.id to dateIso]
                val skipped = ov?.isSkipped == true
                if (!includeSkipped && skipped) return@mapNotNull null

                val startMin = (ov?.overrideStartMinutes ?: entry.startMinutes).coerceIn(0, 1438)
                val endMin = (ov?.overrideEndMinutes ?: entry.endMinutes).coerceIn(startMin + 5, 1440)
                val (slotKind, colorKey) = TimetableSubjectPalette.parseCategory(entry.category)
                ResolvedTimetableOccurrence(
                    entryId = entry.id,
                    batchId = batch.id,
                    batchName = batch.name,
                    dateIso = dateIso,
                    subject = ov?.overrideSubject?.takeIf { it.isNotBlank() } ?: entry.subject,
                    room = ov?.overrideRoom ?: entry.room,
                    instructor = ov?.overrideInstructor ?: entry.instructor,
                    notes = entry.notes,
                    startMinutes = startMin,
                    endMinutes = endMin,
                    reminderEnabled = entry.reminderEnabled,
                    reminderOffsetMinutes = entry.reminderOffsetMinutes,
                    isBatchPaused = batch.isPaused,
                    isEntryPaused = entry.isPaused,
                    isOverriddenForDate = ov != null && !ov.isSkipped,
                    isSkippedForDate = skipped,
                    slotKind = slotKind,
                    colorKey = colorKey
                )
            }
            .sortedWith(compareBy<ResolvedTimetableOccurrence> { it.startMinutes }.thenBy { it.endMinutes }.thenBy { it.entryId })
            .toList()
    }

    fun detectConflicts(
        candidates: List<TimetableEntryEntity>,
        existingEntries: List<TimetableEntryEntity>,
        existingBatches: List<TimetableBatchEntity>,
        existingBlocks: List<PlannerBlockEntity> = emptyList(),
        today: LocalDate = LocalDate.now(),
        ignoreBatchId: Long? = null
    ): List<TimetableSlotConflict> {
        val activeBatchIds = existingBatches
            .filter { !it.isArchived && !it.isPaused && (ignoreBatchId == null || it.id != ignoreBatchId) }
            .map { it.id }
            .toSet()
        val activeExisting = existingEntries.filter { !it.isArchived && !it.isPaused && it.batchId in activeBatchIds }
        val conflicts = mutableListOf<TimetableSlotConflict>()

        // 1. Internal conflicts among candidates themselves
        for (i in candidates.indices) {
            val a = candidates[i]
            for (j in i + 1 until candidates.size) {
                val b = candidates[j]
                if (a.dayOfWeek != b.dayOfWeek) continue
                val overlap = minOf(a.endMinutes, b.endMinutes) - maxOf(a.startMinutes, b.startMinutes)
                if (overlap > 0) {
                    val exactDup = a.startMinutes == b.startMinutes &&
                        a.endMinutes == b.endMinutes &&
                        a.subject.trim().equals(b.subject.trim(), ignoreCase = true)
                    conflicts += TimetableSlotConflict(
                        candidateSubject = a.subject,
                        dayOfWeek = a.dayOfWeek,
                        startMinutes = a.startMinutes,
                        endMinutes = a.endMinutes,
                        conflictingTitle = b.subject,
                        conflictSource = "Inside this timetable",
                        overlapMinutes = overlap,
                        isExactDuplicate = exactDup
                    )
                }
            }
        }

        // 2. Conflicts against already saved active timetable entries
        for (c in candidates) {
            for (ex in activeExisting) {
                if (c.dayOfWeek != ex.dayOfWeek) continue
                val overlap = minOf(c.endMinutes, ex.endMinutes) - maxOf(c.startMinutes, ex.startMinutes)
                if (overlap > 0) {
                    val exactDup = c.startMinutes == ex.startMinutes &&
                        c.endMinutes == ex.endMinutes &&
                        c.subject.trim().equals(ex.subject.trim(), ignoreCase = true)
                    conflicts += TimetableSlotConflict(
                        candidateSubject = c.subject,
                        dayOfWeek = c.dayOfWeek,
                        startMinutes = c.startMinutes,
                        endMinutes = c.endMinutes,
                        conflictingTitle = ex.subject,
                        conflictSource = "Existing timetable",
                        overlapMinutes = overlap,
                        isExactDuplicate = exactDup
                    )
                }
            }

            // 3. Conflicts against upcoming 7 days of personal planner blocks
            for (offset in 0L..6L) {
                val d = today.plusDays(offset)
                if (d.dayOfWeek.value != c.dayOfWeek) continue
                val dIso = d.toString()
                for (blk in existingBlocks) {
                    if (blk.dateIso != dIso && (blk.recurrenceMask and (1 shl (c.dayOfWeek - 1))) == 0) continue
                    val overlap = minOf(c.endMinutes, blk.endMinutes) - maxOf(c.startMinutes, blk.startMinutes)
                    if (overlap > 0) {
                        conflicts += TimetableSlotConflict(
                            candidateSubject = c.subject,
                            dayOfWeek = c.dayOfWeek,
                            startMinutes = c.startMinutes,
                            endMinutes = c.endMinutes,
                            conflictingTitle = blk.title,
                            conflictSource = "Personal planner ($dIso)",
                            overlapMinutes = overlap,
                            isExactDuplicate = false
                        )
                    }
                }
            }
        }
        return conflicts
    }

    private fun maxDateIso(a: String?, b: String?): String? {
        if (a.isNullOrBlank()) return b?.takeIf { it.isNotBlank() }
        if (b.isNullOrBlank()) return a
        return if (a >= b) a else b
    }

    private fun minDateIso(a: String?, b: String?): String? {
        if (a.isNullOrBlank()) return b?.takeIf { it.isNotBlank() }
        if (b.isNullOrBlank()) return a
        return if (a <= b) a else b
    }
}
