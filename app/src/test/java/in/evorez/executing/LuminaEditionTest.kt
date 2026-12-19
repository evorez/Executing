package `in`.evorez.executing

import `in`.evorez.executing.ui.screens.lumina.LuminaTab
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LuminaEditionTest {

    @Test
    fun luminaTabs_renameCalendarToTasksWhilePreservingOrder() {
        assertEquals(
            listOf("Today", "Tasks", "Insights", "Focus", "Profile"),
            LuminaTab.entries.map { it.label }
        )
        assertEquals("Tasks", LuminaTab.CALENDAR.label)
    }

    @Test
    fun luminaPalette_resolvesLightAndDarkContrast() {
        val light = buildLuminaPalette(darkMode = false)
        val dark = buildLuminaPalette(darkMode = true)
        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertNotEquals(light.bgTop, light.inkPrimary)
        assertNotEquals(dark.bgTop, dark.inkPrimary)
    }
}
