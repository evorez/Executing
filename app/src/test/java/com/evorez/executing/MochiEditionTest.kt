package com.evorez.executing

import androidx.compose.ui.graphics.toArgb
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withResetAppearance
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.data.templates.BuiltInTemplates
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.migrateAppEdition
import com.evorez.executing.ui.components.inferHabitIconKey
import com.evorez.executing.ui.screens.lumina.buildLuminaPalette
import com.evorez.executing.ui.screens.mochi.MochiTab
import com.evorez.executing.ui.screens.mochi.MochiWidgetInstance
import com.evorez.executing.ui.screens.mochi.MochiWidgetKind
import com.evorez.executing.ui.screens.mochi.MochiWidgetLayoutStore
import com.evorez.executing.ui.screens.mochi.MochiWidgetMode
import com.evorez.executing.ui.screens.mochi.MochiWidgetSize
import com.evorez.executing.ui.screens.mochi.buildMochiPalette
import com.evorez.executing.ui.screens.neon.neonColorsFor
import com.evorez.executing.ui.screens.obsidian.obsidianColorsFor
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

        val lightPal = buildMochiPalette(darkMode = false)
        val darkPal = buildMochiPalette(darkMode = true)
        assertFalse(lightPal.isDark)
        assertTrue(darkPal.isDark)
        assertNotEquals(lightPal.bgTop, lightPal.inkPrimary)
        assertNotEquals(darkPal.bgTop, darkPal.inkPrimary)
        assertNotEquals(lightPal.claySurface, darkPal.claySurface)

        val lightColors = buildMochiExecutingColors(darkMode = false)
        val darkColors = buildMochiExecutingColors(darkMode = true)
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
        assertEquals(settings.mochiWidgetLayoutJson, reset.mochiWidgetLayoutJson)
    }

    @Test
    fun mochiTabs_preserveFourRouteNavigationStructure() {
        assertEquals(
            listOf("Habits", "Plan", "Status", "Profile"),
            MochiTab.entries.map { it.label }
        )
    }

    @Test
    fun mochiLightPalette_matchesExactClayTokens() {
        val pal = buildMochiPalette(darkMode = false)
        assertEquals(0xFFEDE8F4.toInt(), pal.bgTop.toArgb())
        assertEquals(0xFFF6F3FA.toInt(), pal.claySurface.toArgb())
        assertEquals(0xFF1D1B26.toInt(), pal.inkPrimary.toArgb())
        assertEquals(0xFF8B68DF.toInt(), pal.purpleBottom.toArgb())
    }

    @Test
    fun mochiWidgetLayoutStore_roundtripsReordersResizesAndTogglesModes() {
        val defaults = MochiWidgetLayoutStore.defaultLayout()
        assertTrue(defaults.size >= 4)

        val serialized = MochiWidgetLayoutStore.encode(defaults)
        val decoded = MochiWidgetLayoutStore.decode(serialized)
        assertEquals(defaults, decoded)

        // Blank or invalid JSON safely falls back to defaults
        assertEquals(defaults, MochiWidgetLayoutStore.decode(""))
        assertEquals(defaults, MochiWidgetLayoutStore.decode("{bad json"))

        // Drag-reorder moves cleanly
        val reordered = MochiWidgetLayoutStore.reorder(defaults, fromIndex = 0, toIndex = 2)
        assertEquals(defaults[0].id, reordered[2].id)
        assertEquals(defaults[1].id, reordered[0].id)

        // Edge-handle resize cycles SMALL -> MEDIUM -> WIDE -> LARGE -> SMALL
        val firstId = defaults.first().id
        val resized = MochiWidgetLayoutStore.resize(
            listOf(MochiWidgetInstance(id = firstId, kind = MochiWidgetKind.CONSISTENCY_RING, size = MochiWidgetSize.SMALL)),
            id = firstId
        )
        assertEquals(MochiWidgetSize.MEDIUM, resized.first().size)
        val resizedWide = MochiWidgetLayoutStore.resize(resized, id = firstId)
        assertEquals(MochiWidgetSize.WIDE, resizedWide.first().size)
        val resizedLarge = MochiWidgetLayoutStore.resize(resizedWide, id = firstId)
        assertEquals(MochiWidgetSize.LARGE, resizedLarge.first().size)
        val wrappedSmall = MochiWidgetLayoutStore.resize(resizedLarge, id = firstId)
        assertEquals(MochiWidgetSize.SMALL, wrappedSmall.first().size)

        // Compact <-> Expanded toggle (MochiWidgetInstance defaults to EXPANDED)
        val toggledCompact = MochiWidgetLayoutStore.toggleMode(wrappedSmall, id = firstId)
        assertEquals(MochiWidgetMode.COMPACT, toggledCompact.first().mode)
        val toggledExpanded = MochiWidgetLayoutStore.toggleMode(toggledCompact, id = firstId)
        assertEquals(MochiWidgetMode.EXPANDED, toggledExpanded.first().mode)

        // Add adds new instance and Remove deletes cleanly
        val added = MochiWidgetLayoutStore.addWidget(defaults, MochiWidgetKind.HYDRATION_PULSE)
        assertTrue(added.any { it.kind == MochiWidgetKind.HYDRATION_PULSE })
        assertEquals(defaults.size + 1, added.size)
        val removed = MochiWidgetLayoutStore.removeWidget(added, added.last().id)
        assertEquals(defaults.size, removed.size)
    }

    @Test
    fun clayWidgetsDefaultOff_andNavPillsAreOpaque_andIconInferenceMatchesHabits() {
        assertFalse(AppSettings().showClayWidgets)

        assertEquals(1f, buildMochiPalette(darkMode = false).navBg.alpha, 0.001f)
        assertEquals(1f, buildMochiPalette(darkMode = true).navBg.alpha, 0.001f)
        assertEquals(1f, buildLuminaPalette(darkMode = false).navBg.alpha, 0.001f)
        assertEquals(1f, buildLuminaPalette(darkMode = true).navBg.alpha, 0.001f)
        assertEquals(1f, neonColorsFor(isDark = false).navBg.alpha, 0.001f)
        assertEquals(1f, neonColorsFor(isDark = true).navBg.alpha, 0.001f)
        assertEquals(1f, obsidianColorsFor(isDark = false).navBg.alpha, 0.001f)
        assertEquals(1f, obsidianColorsFor(isDark = true).navBg.alpha, 0.001f)

        val hydrationTemplate = BuiltInTemplates.ALL
            .flatMap { it.habits }
            .first { it.name == "Morning Sunlight & Hydration" }
        assertEquals("water", hydrationTemplate.iconKey)
        assertEquals("water", inferHabitIconKey("Morning Sunlight & Hydration"))
        assertEquals("reading", inferHabitIconKey("Read 20 pages"))
        assertEquals("fitness", inferHabitIconKey("Gym Workout"))
        assertEquals("meditation", inferHabitIconKey("Morning Meditation"))
        assertEquals("sleep", inferHabitIconKey("Sleep 8 Hours"))
    }
}
