package `in`.evorez.executing

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.migrateAppEdition
import `in`.evorez.executing.platform.haptics.ExecutingSoundEngine
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import `in`.evorez.executing.ui.screens.vanguard.VanguardTab
import `in`.evorez.executing.ui.screens.vanguard.buildVanguardPalette
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.buildVanguardExecutingColors
import `in`.evorez.executing.ui.theme.resolveAppearance
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VanguardEditionTest {

    @Test
    fun vanguardPaletteAndColors_supportLightDarkAndAccents() {
        assertEquals(AppEdition.VANGUARD, migrateAppEdition("VANGUARD"))
        assertEquals(
            listOf("Home", "Habits", "Plan", "Stats", "Profile"),
            VanguardTab.entries.map { it.label }
        )

        val light = buildVanguardPalette(isDark = false)
        val dark = buildVanguardPalette(isDark = true)
        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertNotEquals(light.paperBg, light.inkPrimary)
        assertNotEquals(dark.paperBg, dark.inkPrimary)
        assertEquals(Color(0xFFF6EFE0), light.paperBg)
        assertEquals(Color(0xFF091020), dark.paperBg)

        val lightColors = buildVanguardExecutingColors(darkMode = false, accentOverride = null)
        val darkColors = buildVanguardExecutingColors(darkMode = true, accentOverride = null)
        assertFalse(lightColors.isDark)
        assertTrue(darkColors.isDark)
        assertEquals(Color(0xFFF6EFE0), lightColors.background)
        assertEquals(Color(0xFF091020), darkColors.background)

        val customAccent = Color(0xFF1D4ED8)
        val overridden = buildVanguardExecutingColors(darkMode = false, accentOverride = customAccent)
        assertEquals(customAccent, overridden.accent)
    }

    @Test
    fun vanguardAccentsVibrancyLiteModeAndReducedMotion_resolveCleanly() {
        val options = ThemeAccentCatalog.optionsFor(AppEdition.VANGUARD)
        assertEquals(7, options.size)
        assertEquals(THEME_DEFAULT_ACCENT_ID, options.first().id)
        assertEquals(
            listOf("Theme Default", "Crimson", "Royal Blue", "Golden", "Emerald", "Amethyst", "Graphite"),
            options.map { it.label }
        )

        val settings = AppSettings(
            appEdition = AppEdition.VANGUARD,
            baseAppearance = BaseAppearance.WHITE,
            liteMode = true,
            reducedMotion = true
        )
            .withEditionAccent(AppEdition.VANGUARD, "vanguard_royal_blue")
            .withEditionVibrancy(AppEdition.VANGUARD, 0.85f)

        assertEquals(0.85f, settings.vibrancyFor(AppEdition.VANGUARD), 0.001f)
        val resolved = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        assertEquals(AppEdition.VANGUARD, resolved.edition)
        assertFalse(resolved.isDark)
        assertTrue(resolved.liteMode)
        assertTrue(resolved.reducedMotion)
        assertFalse(resolved.blurEnabled)
        assertFalse(resolved.shadowsEnabled)
        assertFalse(resolved.illustrationsEnabled)
    }

    @Test
    fun vanguardWidgetsAndPremiumCatalog_areRegistered() {
        val vanguardWidgets = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.VANGUARD)
        assertTrue(vanguardWidgets.any { it.kind == UniversalWidgetKind.VANGUARD_HERO_STATS })
        assertTrue(vanguardWidgets.any { it.kind == UniversalWidgetKind.VANGUARD_FOCUS_MISSION })
        assertTrue(
            UniversalWidgetKind.entries.count { it.origin == WidgetOriginTheme.VANGUARD } == 3
        )
        assertTrue(
            PremiumPlanCatalog.includedFeatures.any {
                it.first == "All 8 Design Editions" && it.second.contains("Vanguard")
            }
        )
    }

    @Test
    fun vanguardComicSoundSynthesis_producesNonEmptyAudioFrames() {
        val impact = ExecutingSoundEngine.buildComicImpactPcm()
        val whoosh = ExecutingSoundEngine.buildComicWhooshPcm()
        val fanfare = ExecutingSoundEngine.buildComicFanfarePcm()
        assertTrue(impact.isNotEmpty())
        assertTrue(whoosh.isNotEmpty())
        assertTrue(fanfare.isNotEmpty())
        assertTrue(impact.any { it != 0.toShort() })
        assertTrue(whoosh.any { it != 0.toShort() })
        assertTrue(fanfare.any { it != 0.toShort() })
    }
}
