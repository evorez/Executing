package Com.Evorez.executing

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import Com.Evorez.executing.ui.icons.LucideIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LucideIconsTest {
    @Test
    fun everyMultiPartIconKeepsItsOwnPathData() {
        // Regression: PathParser.toNodes() exposes mutable internal storage. Passing
        // it directly made every child of a multi-part icon render the last path.
        val plus = LucideIcons.Plus
        val horizontal = (plus.root[0] as VectorPath).pathData
        val vertical = (plus.root[1] as VectorPath).pathData
        assertNotEquals(horizontal, vertical)

        val calendar = LucideIcons.CalendarDays
        assertEquals(10, calendar.root.size)
        assertEquals(10, (calendar.root[2] as VectorPath).pathData.size)
        assertNotEquals(
            (calendar.root[0] as VectorPath).pathData,
            (calendar.root[1] as VectorPath).pathData,
        )

        val stats = LucideIcons.ChartNoAxesColumnIncreasing
        assertNotEquals(
            (stats.root[0] as VectorPath).pathData,
            (stats.root[2] as VectorPath).pathData,
        )
    }

    @Test
    fun diagnosticsCatalogueContainsEveryBundledIcon() {
        assertTrue(LucideIcons.All.isNotEmpty())
        val declaredVectors = LucideIcons::class.java.declaredFields.count {
            it.type == ImageVector::class.java
        }
        assertEquals(declaredVectors, LucideIcons.All.size)
        assertEquals(LucideIcons.All.size, LucideIcons.All.map { it.first }.distinct().size)
        assertTrue(LucideIcons.All.any { it.second === LucideIcons.CalendarDays })
    }
}
