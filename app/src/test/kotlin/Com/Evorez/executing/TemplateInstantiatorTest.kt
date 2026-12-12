package Com.Evorez.executing

import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.TemplateInstantiator
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TemplateInstantiatorTest {
    private val day = LocalDate.of(2026, 4, 21).toEpochDay()
    private val templates = listOf(
        TimeBlockTemplateEntity(2, false, "05:30", "06:00", "Meditation", BlockColorTag.CREATIVE.name, 1),
        TimeBlockTemplateEntity(1, false, "05:00", "05:30", "Wake up", BlockColorTag.ROUTINE.name, 0),
    )

    @Test
    fun emptyDayReceivesTemplatesInSortOrderWithFreshIdsAndUncheckedBoxes() {
        val rows = TemplateInstantiator.instantiate(templates, day, emptyList())
        assertEquals(2, rows.size)
        assertEquals("05:00", rows[0].startTime)
        assertEquals("Meditation", rows[1].title)
        assertEquals(day, rows[0].epochDay)
        assertEquals(0L, rows[0].id)
        assertEquals(0, rows[0].sortOrder)
        assertFalse(rows[0].isCompleted)
    }

    @Test
    fun editedDayIsNeverOverwritten() {
        val edited = listOf(
            DailyTimeBlockEntity(
                id = 42,
                epochDay = day,
                startTime = "08:00",
                endTime = "09:00",
                title = "My custom morning",
                colorTag = BlockColorTag.DEEP_WORK.name,
                isCompleted = true,
                sortOrder = 0,
            ),
        )
        assertTrue(TemplateInstantiator.instantiate(templates, day, edited).isEmpty())
        assertEquals("My custom morning", edited.single().title)
    }
}
