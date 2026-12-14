package com.evorez.executing

import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withResetAppearance
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.migrateAppEdition
import com.evorez.executing.ui.screens.mochi.MochiTab
import com.evorez.executing.ui.screens.mochi.MochiWidgetInstance
import com.evorez.executing.ui.screens.mochi.MochiWidgetKind
import com.evorez.executing.ui.screens.mochi.MochiWidgetLayoutStore
import com.evorez.executing.ui.screens.mochi.MochiWidgetMode
import com.evorez.executing.ui.screens.mochi.MochiWidgetSize
import com.evorez.executing.ui.screens.mochi.buildMochiPalette
import com.evorez.executing.ui.theme.buildMochiExecutingColors
import com.evorez.executing.ui.theme.resolveAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MochiEditionTest {

    @Test
    fun mochiEdition_migratesAndResolvesLightDarkSystemAndLiteModes() {
        assertEquals(AppEdition.MOCHI, migrateAppEdition("MOCHI"))
        assertEquals(AppEdition.MOCHI, migrateAppEdition("mochi"))

        val lightPal = buildMochiPalette(isDark = false, accentPalette = AccentPalette.CRIMSON, accentIntensity = 1f)
        val darkPal = buildMochiPalette(isDark = true, accentPalette = AccentPalette.CRIMSON, accentIntensity = 1f)
        assertFalse(lightPal.isDark)
        assertTrue(darkPal.isDark)
        assertNotEquals(lightPal.bgTop, lightPal.inkPrimary)
        assertNotEquals(darkPal.bgTop, darkPal.inkPrimary)
        assertNotEquals(lightPal.claySurface, darkPal.claySurface)

        val lightColors = buildMochiExecutingColors(isDark = false)
        val darkColors = buildMochiExecutingColors(isDark = true)
        assertFalse(lightColors.isDark)
        assertTrue(darkColors.isDark)
        assertEquals(1f, lightColors.surface.alpha, 0.001f)
        assertEquals(1f, darkColors.surface.alpha, 0.001f)

        val liteResolved = resolveAppearance(
            settings = AppSettings(
                appEdition = AppEdition.MOCHI,
                baseAppearance = BaseAppearance.WHITE,
                liteMode = true
            ),
            systemIsDark = false,
            sdkInt = 34
        )
        assertTrue(liteResolved.liteMode)
        assertFalse(liteResolved.shadowsEnabled)
        assertFalse(liteResolved.blurEnabled)
        assertFalse(liteResolved.illustrationsEnabled)
    }

    @Test
    fun mochiSettings_unifiedDarkModeAndResetBehaveCorrectly() {
        val settings = AppSettings(
            appEdition = AppEdition.MOCHI,
            mochiDarkMode = false,
            mochiWidgetLayoutJson = """[{"id":"w1","kind":"STREAK_FLAME","size":"SMALL","mode":"COMPACT"}]"""
        )
        val switchedDark = settings.withUnifiedDarkMode(true)
        assertTrue(switchedDark.mochiDarkMode)
        assertEquals(BaseAppearance.AMOLED, switchedDark.baseAppearance)

        val reset = switchedDark.withResetAppearance()
        assertEquals(AppEdition.CLASSIC, reset.appEdition)
        assertFalse(reset.mochiDarkMode)
        assertEquals("", reset.mochiWidgetLayoutJson)
    }

    @Test
    fun mochiTabs_preserveFiveRouteNavigationStructure() {
        assertEquals(
            listOf("Habits", "Plan", "Status", "Focus", "Profile"),
            MochiTab.entries.map { it.label }
        )
    }

    @Test
    fun mochiWidgetLayoutStore_roundtripsReordersResizesAndTogglesModes() {
        val defaults = MochiWidgetLayoutStore.defaultWidgets()
        assertTrue(defaults.size >= 4)

        val serialized = MochiWidgetLayoutStore.encode(defaults)
        val decoded = MochiWidgetLayoutStore.decode(serialized)
        assertEquals(defaults, decoded)

        // Blank or invalid JSON safely falls back to defaults
        assertEquals(defaults, MochiWidgetLayoutStore.decode(""))
        assertEquals(defaults, MochiWidgetLayoutStore.decode("{bad json"))

        // Drag-reorder swaps cleanly
        val reordered = MochiWidgetLayoutStore.move(defaults, fromIndex = 0, toIndex = 2)
        assertEquals(defaults[0].id, reordered[2].id)
        assertEquals(defaults[1].id, reordered[0].id)

        // Edge-handle resize cycles SMALL -> MEDIUM -> WIDE -> LARGE -> SMALL
        val firstId = defaults.first().id
        val resized = MochiWidgetLayoutStore.cycleSize(
            listOf(MochiWidgetInstance(id = firstId, kind = MochiWidgetKind.CONSISTENCY_RING, size = MochiWidgetSize.SMALL)),
            id = firstId
        )
        assertEquals(MochiWidgetSize.MEDIUM, resized.first().size)
        val resizedWide = MochiWidgetLayoutStore.cycleSize(resized, id = firstId)
        assertEquals(MochiWidgetSize.WIDE, resizedWide.first().size)
        val resizedLarge = MochiWidgetLayoutStore.cycleSize(resizedWide, id = firstId)
        assertEquals(MochiWidgetSize.LARGE, resizedLarge.first().size)
        val wrappedSmall = MochiWidgetLayoutStore.cycleSize(resizedLarge, id = firstId)
        assertEquals(MochiWidgetSize.SMALL, wrappedSmall.first().size)

        // Compact <-> Expanded toggle
        val toggledExpanded = MochiWidgetLayoutStore.toggleMode(wrappedSmall, id = firstId)
        assertEquals(MochiWidgetMode.EXPANDED, toggledExpanded.first().mode)
        val toggledCompact = MochiWidgetLayoutStore.toggleMode(toggledExpanded, id = firstId)
        assertEquals(MochiWidgetMode.COMPACT, toggledCompact.first().mode)

        // Add prevents duplicate kind and Remove deletes cleanly
        val added = MochiWidgetLayoutStore.addWidget(defaults, MochiWidgetKind.HYDRATION_PULSE)
        assertTrue(added.any { it.kind == MochiWidgetKind.HYDRATION_PULSE })
        val countAfterAdd = added.size
        val deduped = MochiWidgetLayoutStore.addWidget(added, MochiWidgetKind.HYDRATION_PULSE)
        assertEquals(countAfterAdd, deduped.size)
        val removed = MochiWidgetLayoutStore.removeWidget(added, added.last().id)
        assertEquals(countAfterAdd - 1, removed.size)
    }
}
