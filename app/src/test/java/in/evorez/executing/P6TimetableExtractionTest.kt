package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.ParsedTimeRange
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.domain.engine.TimetableSlotConfidence
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * P6 · subject, classroom (room) and time-slot extraction.
 *
 * The parser already had the three extractors; what was missing was evidence that they pull the
 * right three fields apart, that they never invent AM/PM, and that a break row is excluded instead
 * of being imported as a class. These tests pin exactly that.
 */
class P6TimetableExtractionTest {

    @Test
    fun `subject, room and instructor are split out of a pipe-separated cell`() {
        val (subject, room, instructor) =
            TimetableParsingEngine.extractSubjectRoomInstructor("Physics | Room 204 | Dr. Mehta")

        assertThat(subject).isEqualTo("Physics")
        assertThat(room).isEqualTo("Room 204")
        assertThat(instructor).isEqualTo("Dr. Mehta")
    }

    @Test
    fun `room detection also works for lab and short-code room names`() {
        assertThat(TimetableParsingEngine.extractSubjectRoomInstructor("Chemistry\nLab 3\nMs. Iyer").second)
            .isEqualTo("Lab 3")
        assertThat(TimetableParsingEngine.extractSubjectRoomInstructor("History\nLH-12").second)
            .isEqualTo("LH-12")
        assertThat(TimetableParsingEngine.extractSubjectRoomInstructor("Algebra\nB-204").second)
            .isEqualTo("B-204")
    }

    @Test
    fun `a cell with no room or teacher keeps the subject and reports the fields as empty`() {
        val (subject, room, instructor) =
            TimetableParsingEngine.extractSubjectRoomInstructor("Self Study")

        assertThat(subject).isEqualTo("Self Study")
        assertThat(room).isEmpty()
        assertThat(instructor).isEmpty()
    }

    @Test
    fun `a time slot with explicit meridiem is exact and not flagged`() {
        val range = TimetableParsingEngine.parseTimeRange("1:30 PM - 2:30 PM")!!

        assertThat(range.startMinutes).isEqualTo(13 * 60 + 30)
        assertThat(range.endMinutes).isEqualTo(14 * 60 + 30)
        assertThat(range.isAmbiguous).isFalse()
    }

    @Test
    fun `a bare time slot never invents AM or PM, it asks instead`() {
        val range = TimetableParsingEngine.parseTimeRange("9:00 - 10:30")!!

        assertThat(range.startMinutes).isEqualTo(540)
        assertThat(range.endMinutes).isEqualTo(630)
        assertThat(range.isAmbiguous).isTrue()

        val withContext = TimetableParsingEngine.parseTimeRange("9:00 - 10:30", tableHas24HourContext = true)!!
        assertThat(withContext.startMinutes).isEqualTo(540)
        assertThat(withContext.isAmbiguous).isFalse()
    }

    @Test
    fun `an inverted or impossible range is rejected rather than repaired`() {
        assertThat(TimetableParsingEngine.parseTimeRange("10:00 AM - 9:00 AM")).isNull()
        assertThat(TimetableParsingEngine.parseTimeRange("no times here")).isNull()
    }

    @Test
    fun `weekdays parse in English, Hindi and transliteration`() {
        assertThat(TimetableParsingEngine.parseDayOfWeek("Monday")).isEqualTo(1)
        assertThat(TimetableParsingEngine.parseDayOfWeek("Wed")).isEqualTo(3)
        assertThat(TimetableParsingEngine.parseDayOfWeek("सोमवार")).isEqualTo(1)
        assertThat(TimetableParsingEngine.parseDayOfWeek("गुरुवार:")).isEqualTo(4)
        assertThat(TimetableParsingEngine.parseDayOfWeek("funday")).isNull()
    }

    @Test
    fun `a full paste resolves day, subject, room, teacher and slot, and drops the lunch break`() {
        val text = """
            Monday
            Maths | Room 101 | Mr. Rao | 9:00 AM - 10:00 AM
            Lunch Break | 12:00 PM - 12:45 PM
        """.trimIndent()

        val output = TimetableParsingEngine.parseTimetableText(text)

        assertThat(output.slots).hasSize(1)
        val slot = output.slots.single()
        assertThat(slot.dayOfWeek).isEqualTo(1)
        assertThat(slot.subject).isEqualTo("Maths")
        assertThat(slot.room).isEqualTo("Room 101")
        assertThat(slot.instructor).isEqualTo("Mr. Rao")
        assertThat(slot.startMinutes).isEqualTo(540)
        assertThat(slot.endMinutes).isEqualTo(600)
        assertThat(slot.confidence).isEqualTo(TimetableSlotConfidence.HIGH)
        assertThat(slot.needsAttention).isFalse()

        val breakRow = output.excludedSlots.single()
        assertThat(breakRow.exclusionReason).contains("Lunch")
        assertThat(breakRow.subject).isEqualTo("Lunch Break")
    }

    @Test
    fun `missing weekday or time is surfaced as needing attention, not filled in`() {
        val output = TimetableParsingEngine.parseTimetableText("Physics | Room 4 | 9:00 AM - 10:00 AM")

        val slot = output.slots.single()
        assertThat(slot.dayOfWeek).isNull()
        assertThat(slot.needsAttention).isTrue()
        assertThat(slot.confidence).isEqualTo(TimetableSlotConfidence.LOW)
        assertThat(output.warnings.any { it.contains("missing a weekday") }).isTrue()
        // Nothing is invented to fill the gap.
        assertThat(slot.toEntryOrNull(1L, "2026-01-01", null)).isNull()
    }

    @Test
    fun `empty input produces a warning instead of a fabricated timetable`() {
        val output = TimetableParsingEngine.parseTimetableText("   ")

        assertThat(output.slots).isEmpty()
        assertThat(output.warnings).isNotEmpty()
        assertThat(output.detectedOrientation).isEqualTo("Empty")
    }

    @Test
    fun `parsed slot conversions keep the range inside a single day`() {
        val output = TimetableParsingEngine.parseTimetableText(
            "Tuesday\nYoga | 11:30 PM - 12:00 AM"
        )
        // 12:00 AM is 00:00, which is before 23:30 — that cross-midnight range must be rejected,
        // never silently clamped into a negative or zero-length class.
        assertThat(output.slots.none { it.toEntryOrNull(1L, "2026-01-01", null) != null }).isTrue()
    }
}
