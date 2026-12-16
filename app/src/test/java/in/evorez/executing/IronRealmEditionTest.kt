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
import `in`.evorez.executing.ui.screens.ironrealm.IronRealmTab
import `in`.evorez.executing.ui.screens.ironrealm.buildIronRealmPalette
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.buildIronRealmExecutingColors
import `in`.evorez.executing.ui.theme.resolveAppearance
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IronRealmEditionTest {

    @Test
    fun ironRealmPaletteAndColors_supportDarkLightAndAccents() {
        assertEquals(AppEdition.IRON_REALM, migrateAppEdition("IRON_REALM"))
        assertEquals(AppEdition.IRON_REALM, migrateAppEdition("IRONREALM"))
        assertEquals(
            listOf("Home", "Habits", "Plan", "Stats", "Profile"),
            IronRealmTab.entries.map { it.label }
        )

        val dark = buildIronRealmPalette(isDark = true)
        val light = buildIronRealmPalette(isDark = false)
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
        assertNotEquals(dark.obsidianBg, dark.inkPrimary)
        assertNotEquals(light.obsidianBg, light.inkPrimary)
        assertEquals(Color(0xFF0A0B0F), dark.obsidianBg)
        assertEquals(Color(0xFFF3EBD6), light.obsidianBg)

        val darkColors = buildIronRealmExecutingColors(darkMode = true, accentOverride = null)
        val lightColors = buildIronRealmExecutingColors(darkMode = false, accentOverride = null)
        assertTrue(darkColors.isDark)
        assertFalse(lightColors.isDark)
        assertEquals(Color(0xFF0B0C10), darkColors.background)
        assertEquals(Color(0xFFF3EBD6), lightColors.background)

        val customAccent = Color(0xFFB91C1C)
        val overridden = buildIronRealmExecutingColors(darkMode = true, accentOverride = customAccent)
        assertEquals(customAccent, overridden.accent)
    }

    @Test
    fun ironRealmAccentsVibrancyLiteModeAndReducedMotion_resolveCleanly() {
        val options = ThemeAccentCatalog.optionsFor(AppEdition.IRON_REALM)
        assertEquals(7, options.size)
        assertEquals(THEME_DEFAULT_ACCENT_ID, options.first().id)
        assertEquals(
            listOf(
                "Theme Default",
                "Burnished Gold",
                "Blood Crimson",
                "Royal Sapphire",
                "Forest Emerald",
                "Imperial Amethyst",
                "Forged Silver"
            ),
            options.map { it.label }
        )

        val settings = AppSettings(
            appEdition = AppEdition.IRON_REALM,
            baseAppearance = BaseAppearance.AMOLED,
            liteMode = true,
            reducedMotion = true
        )
            .withEditionAccent(AppEdition.IRON_REALM, "iron_realm_blood_crimson")
            .withEditionVibrancy(AppEdition.IRON_REALM, 0.85f)

        assertEquals(0.85f, settings.vibrancyFor(AppEdition.IRON_REALM), 0.001f)
        val resolved = resolveAppearance(settings = settings, systemIsDark = false, sdkInt = 34)
        assertEquals(AppEdition.IRON_REALM, resolved.edition)
        assertTrue(resolved.isDark)
        assertTrue(resolved.liteMode)
        assertTrue(resolved.reducedMotion)
        assertFalse(resolved.blurEnabled)
        assertFalse(resolved.shadowsEnabled)
        assertFalse(resolved.illustrationsEnabled)
    }

    @Test
    fun ironRealmWidgetsAndPremiumCatalog_areRegistered() {
        val widgets = UniversalWidgetLayoutStore.defaultLayoutFor(AppEdition.IRON_REALM)
        assertTrue(widgets.any { it.kind == UniversalWidgetKind.IRON_REALM_QUEST_PROGRESS })
        assertTrue(widgets.any { it.kind == UniversalWidgetKind.IRON_REALM_FOCUS_VIGIL })
        assertTrue(
            UniversalWidgetKind.entries.count { it.origin == WidgetOriginTheme.IRON_REALM } == 3
        )
        assertTrue(
            PremiumPlanCatalog.includedFeatures.any {
                it.first == "All 8 Design Editions" && it.second.contains("Iron Realm")
            }
        )
    }

    @Test
    fun ironRealmMedievalSoundSynthesis_producesNonEmptyAudioFrames() {
        val anvil = ExecutingSoundEngine.buildMedievalAnvilImpactPcm()
        val scroll = ExecutingSoundEngine.buildMedievalScrollTurnPcm()
        val horn = ExecutingSoundEngine.buildMedievalHornFanfarePcm()
        assertTrue(anvil.isNotEmpty())
        assertTrue(scroll.isNotEmpty())
        assertTrue(horn.isNotEmpty())
        assertTrue(anvil.any { it != 0.toShort() })
        assertTrue(scroll.any { it != 0.toShort() })
        assertTrue(horn.any { it != 0.toShort() })
    }
}
