package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.migrateAppEdition
import `in`.evorez.executing.domain.model.migrateBaseAppearance
import `in`.evorez.executing.ui.theme.buildExecutingColors
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefinementAndMigrationTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun migrateBaseAppearance_mapsAllLegacyValuesSafely() {
        assertEquals(BaseAppearance.AMOLED, migrateBaseAppearance("AMOLED"))
        assertEquals(BaseAppearance.AMOLED, migrateBaseAppearance("OBSIDIAN_AMOLED"))
        assertEquals(BaseAppearance.AMOLED, migrateBaseAppearance("EVOREZ_DARK"))
        assertEquals(BaseAppearance.AMOLED, migrateBaseAppearance("PURPLE_TWILIGHT"))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance("WHITE"))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance("PORCELAIN_WHITE"))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance("PAPER_LEDGER"))
        assertEquals(BaseAppearance.SYSTEM, migrateBaseAppearance("SYSTEM"))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance(null))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance("UNKNOWN_THEME"))
    }

    @Test
    fun specialEditions_migrateAndSeparateFromBaseAppearance() {
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("CLASSIC"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("CUSTOM"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("CUSTOMISABLE"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("CUSTOMIZABLE"))
        assertEquals(AppEdition.VERTEX, migrateAppEdition("VERTEX"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("OBSIDIAN"))
        assertEquals(AppEdition.NEON, migrateAppEdition("NEON"))
        assertEquals(AppEdition.LUMINA, migrateAppEdition("LUMINA"))
        assertEquals(AppEdition.MOCHI, migrateAppEdition("MOCHI"))
        assertEquals(AppEdition.AURA, migrateAppEdition("AURA"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("VANGUARD"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("IRON_REALM"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("IRONREALM"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("RETIRED_EDITION"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("UNKNOWN_EDITION"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition(null))
        assertEquals(6, AppEdition.entries.size)
        assertEquals(10, AccentPalette.entries.size)
        assertEquals(3, BaseAppearance.entries.size)

        val amoled = buildExecutingColors(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = AccentPalette.CRIMSON,
            systemIsDark = true
        )
        assertTrue(amoled.isAmoled)
    }

    @Test
    fun appSettingsJson_deserializesLegacyThemesSafely() {
        val legacyDarkJson = """{"baseAppearance":"EVOREZ_DARK","onboardingCompleted":true}"""
        val legacyLightJson = """{"baseAppearance":"PAPER_LEDGER","onboardingCompleted":true}"""

        val dark = json.decodeFromString(AppSettings.serializer(), legacyDarkJson)
        val light = json.decodeFromString(AppSettings.serializer(), legacyLightJson)

        assertEquals(BaseAppearance.AMOLED, dark.baseAppearance)
        assertEquals(BaseAppearance.WHITE, light.baseAppearance)
        assertTrue(dark.onboardingCompleted)
        assertTrue(light.onboardingCompleted)
    }

    @Test
    fun appSettingsDefaults_enableRefinementDefaults() {
        val defaults = AppSettings()
        assertEquals(AppEdition.CLASSIC, defaults.appEdition)
        assertEquals(BaseAppearance.WHITE, defaults.baseAppearance)
        assertEquals(`in`.evorez.executing.domain.model.AccentPalette.SAPPHIRE, defaults.accentPalette)
        assertEquals(HapticIntensity.STANDARD, defaults.hapticIntensity)
        assertTrue(defaults.hapticsEnabled)
        assertFalse(defaults.autoHideNavOnScroll)
        assertTrue(defaults.highRefreshRatePreferred)
        assertTrue(defaults.showNavLabels)
        assertEquals(1.0f, defaults.accentIntensity, 0.001f)
        assertFalse(defaults.hideNotificationContent)
    }
}
