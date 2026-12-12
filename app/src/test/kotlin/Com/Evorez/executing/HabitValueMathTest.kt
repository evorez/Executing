package Com.Evorez.executing

import Com.Evorez.executing.core.HabitValueMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitValueMathTest {
    @Test
    fun readsTheNumberInsideAValueCell() {
        assertEquals(5.0, HabitValueMath.currentValue("5")!!, 0.0)
        assertEquals(7.5, HabitValueMath.currentValue("7.5h")!!, 0.0)
        assertEquals(2.0, HabitValueMath.currentValue("2-3L")!!, 0.0)
        assertEquals(1.5, HabitValueMath.currentValue("1,5L")!!, 0.0)
        assertNull(HabitValueMath.currentValue(""))
        assertNull(HabitValueMath.currentValue(null))
        assertNull(HabitValueMath.currentValue("none"))
    }

    @Test
    fun readsTheTargetFromAHint() {
        assertEquals(8.0, HabitValueMath.target("8 glasses")!!, 0.0)
        assertEquals(30.0, HabitValueMath.target("30 pages")!!, 0.0)
        assertEquals(3.0, HabitValueMath.target("2-3L")!!, 0.0)
        assertNull(HabitValueMath.target(""))
        assertNull(HabitValueMath.target(null))
    }

    @Test
    fun incrementsAndKeepsTheUnit() {
        assertEquals("6", HabitValueMath.increment("5"))
        assertEquals("8.5h", HabitValueMath.increment("7.5h"))
        assertEquals("3-4L", HabitValueMath.increment("2-3L"))
        assertEquals("1", HabitValueMath.increment(null))
        assertEquals("1 water", HabitValueMath.increment("water"))
    }

    @Test
    fun formatsProgressAgainstTheTarget() {
        assertEquals("5/8", HabitValueMath.progressText("5", "8 glasses"))
        assertEquals("5", HabitValueMath.progressText("5", ""))
        assertNull(HabitValueMath.progressText(null, "8 glasses"))
        assertEquals("0.625", HabitValueMath.progressFraction("5", "8 glasses").toString())
        assertEquals(1f, HabitValueMath.progressFraction("12", "8 glasses"), 0f)
    }
}
