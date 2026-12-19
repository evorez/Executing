package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.SavedWidgetLayoutPreset
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetMode
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSize
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetStyleConfig
import `in`.evorez.executing.ui.components.widgets.WidgetCategory
import `in`.evorez.executing.ui.components.widgets.WidgetGraphStyle
import `in`.evorez.executing.ui.components.widgets.WidgetLayoutPreset
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalWidgetModelsTest {

    @Test
    fun allSixThemesAndAllTenCategoriesExistInWidgetCatalog() {
        val origins = UniversalWidgetKind.entries.map { it.origin }.toSet()
        assertEquals(WidgetOriginTheme.entries.toSet(), origins)
        assertEquals(29, UniversalWidgetKind.entries.size)

        val categories = UniversalWidgetKind.entries.map { it.category }.toSet()
        assertEquals(WidgetCategory.entries.toSet(), categories)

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
    fun legacyMochiAndPrePhase3JsonDeserializeWithoutLoss() {
        val legacyMochi = AppSettings(
            mochiWidgetLayoutJson = """[{"id":"legacy_1","kind":"STREAK_FLAME","size":"SMALL","mode":"COMPACT"}]"""
        )
        val decoded = UniversalWidgetLayoutStore.decodeForEdition(legacyMochi, AppEdition.MOCHI)
        assertEquals(1, decoded.size)
        assertEquals("legacy_1", decoded.first().id)
        assertEquals(UniversalWidgetKind.MOCHI_STREAK_FLAME, decoded.first().kind)
        assertEquals(UniversalWidgetSize.SMALL, decoded.first().size)
        assertEquals(UniversalWidgetMode.COMPACT, decoded.first().mode)

        // Pre-Phase-3 universal layout JSON (without `style` field) decodes with default style
        val prePhase3Json = """{"CLASSIC":[{"id":"old_1","kind":"CLASSIC_QUICK_ACTIONS","size":"WIDE","mode":"EXPANDED","useOriginStyle":false,"placement":"HOME_BOTTOM"}]}"""
        val classicDecoded = UniversalWidgetLayoutStore.decodeForEdition(
            AppSettings(universalWidgetLayoutsJson = prePhase3Json),
            AppEdition.CLASSIC
        )
        assertEquals(1, classicDecoded.size)
        assertEquals(UniversalWidgetStyleConfig(), classicDecoded.first().style)
    }

    @Test
    fun reorderResizeModeStyleDuplicateAndResetBehavePredictably() {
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

        val styled = UniversalWidgetLayoutStore.updateStyle(toggledStyle, firstId) {
            it.copy(backgroundOpacity = 0.65f, cornerRadiusDp = 14, showBorder = false, graphStyle = WidgetGraphStyle.LINE)
        }
        assertEquals(0.65f, styled.first().style.backgroundOpacity, 0.001f)
        assertEquals(14, styled.first().style.cornerRadiusDp)
        assertFalse(styled.first().style.showBorder)

        val duplicated = UniversalWidgetLayoutStore.duplicateWidget(styled, firstId)
        assertEquals(styled.size + 1, duplicated.size)
        assertNotEquals(duplicated[0].id, duplicated[1].id)
        assertEquals(duplicated[0].kind, duplicated[1].kind)

        val reset = UniversalWidgetLayoutStore.resetStyle(duplicated, firstId)
        assertEquals(UniversalWidgetStyleConfig(), reset.first().style)

        val removed = UniversalWidgetLayoutStore.removeWidget(reset, firstId)
        assertFalse(removed.any { it.id == firstId })
    }

    @Test
    fun gridPackingPreventsColumnOverflowAndAdaptsNarrowScreens() {
        val base = listOf(
            UniversalWidgetLayoutStore.addWidget(emptyList(), UniversalWidgetKind.MOCHI_STREAK_FLAME, size = UniversalWidgetSize.SMALL).first(),
            UniversalWidgetLayoutStore.addWidget(emptyList(), UniversalWidgetKind.AURA_EXECUTION_SCORE, size = UniversalWidgetSize.WIDE).first(),
            UniversalWidgetLayoutStore.addWidget(emptyList(), UniversalWidgetKind.MOCHI_QUICK_FOCUS, size = UniversalWidgetSize.MEDIUM).first(),
            UniversalWidgetLayoutStore.addWidget(emptyList(), UniversalWidgetKind.MOCHI_HYDRATION_PULSE, size = UniversalWidgetSize.MEDIUM).first()
        )
        val packed2Col = UniversalWidgetLayoutStore.packWidgetGridRows(base, maxColumns = 2)
        // Row 0: SMALL (span 1) alone because WIDE (span 2) cannot fit beside it without collision
        // Row 1: WIDE (span 2)
        // Row 2: MEDIUM + MEDIUM (span 1 + 1 = 2)
        assertEquals(3, packed2Col.size)
        assertEquals(1, packed2Col[0].widgets.size)
        assertEquals(1, packed2Col[1].widgets.size)
        assertEquals(2, packed2Col[2].widgets.size)
        packed2Col.forEach { row ->
            assertTrue(row.widgets.sumOf { it.size.columnSpan } <= 2)
        }

        // Single-column narrow screen adapts WIDE -> compatible 1-col size
        val adapted1Col = UniversalWidgetLayoutStore.adaptResponsiveLayout(base, availableColumns = 1)
        assertTrue(adapted1Col.all { it.size.columnSpan == 1 })
    }

    @Test
    fun presetsAndSavedCustomPresetsRoundTripCleanly() {
        WidgetLayoutPreset.entries.forEach { preset ->
            val items = UniversalWidgetLayoutStore.buildPreset(preset, AppEdition.NEON)
            assertTrue("Preset $preset must not be empty", items.isNotEmpty())
            assertEquals(items.size, items.map { it.id }.toSet().size)
        }

        val custom = SavedWidgetLayoutPreset(
            id = "p_1",
            name = "Morning Sprint",
            items = UniversalWidgetLayoutStore.buildPreset(WidgetLayoutPreset.PRODUCTIVITY, AppEdition.AURA),
            createdAtMs = 123456L
        )
        val encoded = UniversalWidgetLayoutStore.encodeSavedPresets(listOf(custom))
        val decoded = UniversalWidgetLayoutStore.decodeSavedPresets(encoded)
        assertEquals(1, decoded.size)
        assertEquals("Morning Sprint", decoded.first().name)
        assertEquals(custom.items, decoded.first().items)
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
