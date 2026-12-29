package `in`.evorez.executing

import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.domain.engine.TimetableConflictDetector
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableConflictDetectorTest {

    private fun entry(
        id: Long,
        subject: String,
        day: Int,
        start: Int,
        end: Int,
        from: String = "2026-01-01",
        until: String? = null,
        archived: Boolean = false,
        paused: Boolean = false
    ) = TimetableEntryEntity(
        id = id,
        batchId = 1L,
        subject = subject,
        dayOfWeek = day,
        startMinutes = start,
        endMinutes = end,
        effectiveFromDateIso = from,
        effectiveUntilDateIso = until,
        isArchived = archived,
        isPaused = paused
    )

    @Test
    fun backToBackPeriodsAreNotAConflict() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 540, end = 600),
            entry(2, "Physics", day = 1, start = 600, end = 660)
        )
        assertTrue(TimetableConflictDetector.detect(entries).isEmpty())
    }

    @Test
    fun overlappingPeriodsOnTheSameDayAreReportedWithMinutes() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 540, end = 620),
            entry(2, "Physics", day = 1, start = 600, end = 660)
        )
        val conflicts = TimetableConflictDetector.detect(entries)
        assertEquals(1, conflicts.size)
        val c = conflicts.single()
        assertEquals(1, c.dayOfWeek)
        assertEquals(20, c.overlapMinutes)
        assertEquals("Maths", c.firstSubject)
        assertEquals("Physics", c.secondSubject)
    }

    @Test
    fun identicalTimesOnDifferentDaysNeverClash() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 540, end = 600),
            entry(2, "Maths", day = 2, start = 540, end = 600)
        )
        assertTrue(TimetableConflictDetector.detect(entries).isEmpty())
    }

    @Test
    fun archivedOrPausedPeriodsAreIgnored() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 540, end = 620),
            entry(2, "Physics", day = 1, start = 600, end = 660, archived = true),
            entry(3, "Chemistry", day = 1, start = 600, end = 660, paused = true)
        )
        assertTrue(TimetableConflictDetector.detect(entries).isEmpty())
    }

    @Test
    fun effectiveWindowIsRespectedWhenADateIsGiven() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 540, end = 620, from = "2026-01-01", until = "2026-03-31"),
            entry(2, "Physics", day = 1, start = 600, end = 660, from = "2026-04-01")
        )
        // In February only Maths runs; in April only Physics runs.
        assertTrue(TimetableConflictDetector.detect(entries, LocalDate.parse("2026-02-10")).isEmpty())
        assertTrue(TimetableConflictDetector.detect(entries, LocalDate.parse("2026-04-10")).isEmpty())
    }

    @Test
    fun invalidRowsDoNotCreatePhantomConflicts() {
        val entries = listOf(
            entry(1, "Maths", day = 1, start = 600, end = 540), // end before start
            entry(2, "   ", day = 1, start = 540, end = 660)     // blank subject
        )
        assertTrue(TimetableConflictDetector.detect(entries).isEmpty())
    }

    @Test
    fun isInForceOnHandlesOpenEndedAndBrokenDates() {
        val open = entry(1, "Maths", day = 1, start = 540, end = 600, from = "2026-01-01")
        assertTrue(TimetableConflictDetector.isInForceOn(open, LocalDate.parse("2030-01-01")))

        // A corrupted start date fails open: the conflict list is advisory, so showing a class
        // that may not run is better than hiding one that does. Only a *valid* future date
        // withholds the entry.
        val broken = entry(2, "Maths", day = 1, start = 540, end = 600, from = "not-a-date")
        assertTrue(TimetableConflictDetector.isInForceOn(broken, LocalDate.parse("2026-05-05")))
        assertTrue(TimetableConflictDetector.isInForceOn(broken, LocalDate.parse("2025-12-31")))
        val future = entry(3, "Maths", day = 1, start = 540, end = 600, from = "2027-01-01")
        assertFalse(TimetableConflictDetector.isInForceOn(future, LocalDate.parse("2026-05-05")))
    }
}
