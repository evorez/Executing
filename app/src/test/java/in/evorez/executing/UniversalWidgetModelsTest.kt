package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetMode
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSize
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalWidgetModelsTest {

    @Test
    fun allEightThemesExistInWidgetCatalogAndAuraHasAllCoreWidgetTypes() {
        val origins = UniversalWidgetKind.entries.map { it.origin }.toSet()
        assertEquals(WidgetOriginTheme.entries.toSet(), origins)
        assertEquals(32, UniversalWidgetKind.entries.size)

        val auraDefaults = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.AURA)
        assertTrue(auraDefaults.size >= 10)
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.AURA_EXECUTION_SCORE })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.AURA_STAT_TRIO })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.AURA_TOP_PRIORITIES })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.AURA_FOCUS_DISCIPLINE })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.MOCHI_HYDRATION_PULSE })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.LUMINA_ENERGY_CURVE })
        assertTrue(auraDefaults.any { it.kind == UniversalWidgetKind.VERTEX_WEEK_STRIP })
    }

    @Test
    fun perEditionRoundTripAndCrossThemeAdditionWorkCleanly() {
        var settings = AppSettings()
        val auraStart = UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.AURA)
        val withNeonRing = UniversalWidgetLayoutStore.addWidget(
            auraStart,
            UniversalWidgetKind.NEON_PROGRESS_BENTO,
            useOriginStyle = true
        )
        settings = UniversalWidgetLayoutStore.encodeForEdition(settings, AppEdition.AURA, withNeonRing)

        val decodedAura = UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.AURA)
        assertEquals(withNeonRing, decodedAura)
        assertTrue(decodedAura.last().useOriginStyle)
        assertEquals(UniversalWidgetKind.NEON_PROGRESS_BENTO, decodedAura.last().kind)

        // Vertex layout remains unaffected and independent
        val vertexDefaults = UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.VERTEX)
        assertEquals(UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.VERTEX), vertexDefaults)
    }

    @Test
    fun legacyMochiLayoutMigratesAutomaticallyIntoUniversalStore() {
        val legacySettings = AppSettings(
            mochiWidgetLayoutJson = """[{"id":"legacy_1","kind":"STREAK_FLAME","size":"SMALL","mode":"COMPACT"}]"""
        )
        val decoded = UniversalWidgetLayoutStore.decodeForEdition(legacySettings, AppEdition.MOCHI)
        assertEquals(1, decoded.size)
        assertEquals("legacy_1", decoded.first().id)
        assertEquals(UniversalWidgetKind.MOCHI_STREAK_FLAME, decoded.first().kind)
        assertEquals(UniversalWidgetSize.SMALL, decoded.first().size)
        assertEquals(UniversalWidgetMode.COMPACT, decoded.first().mode)
    }

    @Test
    fun reorderResizeModeAndStyleToggleBehavePredictably() {
        val base = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.CLASSIC)
        val reordered = UniversalWidgetLayoutStore.reorder(base, 0, base.lastIndex)
        assertEquals(base.first().id, reordered.last().id)

        val firstId = reordered.first().id
        val resized = UniversalWidgetLayoutStore.resize(reordered, firstId, UniversalWidgetSize.SMALL)
        assertEquals(UniversalWidgetSize.MEDIUM, UniversalWidgetLayoutStore.resize(resized, firstId).first().size)

        val toggledMode = UniversalWidgetLayoutStore.toggleMode(resized, firstId)
        assertEquals(reordered.first().mode.toggled(), toggledMode.first().mode)

        val initialOrigin = toggledMode.first().useOriginStyle
        val toggledStyle = UniversalWidgetLayoutStore.toggleOriginStyle(toggledMode, firstId)
        assertEquals(!initialOrigin, toggledStyle.first().useOriginStyle)

        val removed = UniversalWidgetLayoutStore.removeWidget(toggledStyle, firstId)
        assertFalse(removed.any { it.id == firstId })
    }

    @Test
    fun placementFilteringMovingReplacingAndSubReorderingWorkCleanly() {
        var layout = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.AURA)
        val firstId = layout.first().id

        // Move first widget to Habits Top and second to Planner Top
        layout = UniversalWidgetLayoutStore.setPlacement(layout, firstId, UniversalWidgetPlacement.HABITS_TOP)
        assertEquals(1, UniversalWidgetLayoutStore.forPlacement(layout, UniversalWidgetPlacement.HABITS_TOP).size)
        assertEquals(firstId, UniversalWidgetLayoutStore.forPlacement(layout, UniversalWidgetPlacement.HABITS_TOP).first().id)

        // Add another widget directly into Habits Top and reorder within that placement only
        layout = UniversalWidgetLayoutStore.addWidget(
            layout,
            UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
            useOriginStyle = false,
            placement = UniversalWidgetPlacement.HABITS_TOP
        )
        val habitsWidgetsBefore = UniversalWidgetLayoutStore.forPlacement(layout, UniversalWidgetPlacement.HABITS_TOP)
        assertEquals(2, habitsWidgetsBefore.size)

        layout = UniversalWidgetLayoutStore.reorderWithinPlacement(
            layout,
            UniversalWidgetPlacement.HABITS_TOP,
            fromSubIndex = 0,
            toSubIndex = 1
        )
        val habitsWidgetsAfter = UniversalWidgetLayoutStore.forPlacement(layout, UniversalWidgetPlacement.HABITS_TOP)
        assertEquals(habitsWidgetsBefore[1].id, habitsWidgetsAfter[0].id)
        assertEquals(habitsWidgetsBefore[0].id, habitsWidgetsAfter[1].id)

        // Replace in place preserves id and placement
        layout = UniversalWidgetLayoutStore.replaceWidget(
            layout,
            id = firstId,
            newKind = UniversalWidgetKind.NEON_WEEK_MATRIX,
            useOriginStyle = true
        )
        val replaced = layout.first { it.id == firstId }
        assertEquals(UniversalWidgetKind.NEON_WEEK_MATRIX, replaced.kind)
        assertEquals(UniversalWidgetPlacement.HABITS_TOP, replaced.placement)
        assertTrue(replaced.useOriginStyle)
    }
}
