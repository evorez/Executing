package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withP3AppearanceDesignOnce
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.migrateAppEdition
import `in`.evorez.executing.domain.model.migrateBaseAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's appearance rules, pinned: a fresh install is Light with Sapphire Blue, and nobody who
 * already chose AMOLED, Crimson or a custom accent gets their choice taken away.
 *
 * The migration runs exactly once (`p3AppearanceMigrated`), which is the only reason this is safe to
 * ship at all — these tests exist so that stays true.
 */
class AppearanceDefaultsTest {

    @Test
    fun `a fresh install opens light`() {
        val fresh = AppSettings()
        assertEquals(BaseAppearance.WHITE, fresh.baseAppearance)
        assertEquals(AppEdition.CLASSIC, fresh.appEdition)
        assertFalse(fresh.p3AppearanceMigrated)
    }

    @Test
    fun `a fresh install opens in sapphire blue`() {
        val fresh = AppSettings()
        assertEquals(AccentPalette.SAPPHIRE, fresh.accentPalette)
        assertEquals(1.0f, fresh.accentIntensity, 0.001f)
    }

    @Test
    fun `the migration sets light plus sapphire once`() {
        val migrated = AppSettings().withP3AppearanceDesignOnce()
        assertEquals(BaseAppearance.WHITE, migrated.baseAppearance)
        assertEquals(AccentPalette.SAPPHIRE, migrated.accentPalette)
        assertTrue(migrated.p3AppearanceMigrated)
    }

    @Test
    fun `the migration never runs twice, so a later choice survives`() {
        val choseAmoled = AppSettings()
            .withP3AppearanceDesignOnce()
            .withBaseAppearanceMode(BaseAppearance.AMOLED)
        val afterAnotherLaunch = choseAmoled.withP3AppearanceDesignOnce()

        assertEquals(BaseAppearance.AMOLED, afterAnotherLaunch.baseAppearance)
        assertTrue(afterAnotherLaunch.p3AppearanceMigrated)
    }

    @Test
    fun `someone who already chose dark keeps dark when the migration runs`() {
        // migrated flag already set = an existing user from before; the migration is a no-op
        val existing = AppSettings(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = AccentPalette.SAPPHIRE,
            p3AppearanceMigrated = true
        )
        val untouched = existing.withP3AppearanceDesignOnce()
        assertEquals(existing, untouched)
    }

    @Test
    fun `one dark switch still drives every edition`() {
        val dark = AppSettings().withUnifiedDarkMode(true)
        assertEquals(BaseAppearance.AMOLED, dark.baseAppearance)
        assertTrue(dark.vertexDarkMode)
        assertTrue(dark.neonDarkMode)
        assertTrue(dark.luminaDarkMode)
        assertTrue(dark.mochiDarkMode)

        val light = dark.withUnifiedDarkMode(false)
        assertEquals(BaseAppearance.WHITE, light.baseAppearance)
        assertFalse(light.vertexDarkMode)
        assertFalse(light.neonDarkMode)
        assertFalse(light.luminaDarkMode)
        assertFalse(light.mochiDarkMode)
    }

    @Test
    fun `system appearance is stored as system, not flattened to one mode`() {
        val following = AppSettings().withBaseAppearanceMode(BaseAppearance.SYSTEM)
        assertEquals(BaseAppearance.SYSTEM, following.baseAppearance)
    }

    @Test
    fun `an unknown legacy appearance value falls back to light`() {
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance(null))
        assertEquals(BaseAppearance.WHITE, migrateBaseAppearance("SOMETHING_OLD"))
        assertEquals(BaseAppearance.AMOLED, migrateBaseAppearance("amoled"))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition(null))
        assertEquals(AppEdition.CLASSIC, migrateAppEdition("LEGACY_GOLD"))
    }

    @Test
    fun `reset appearance returns to light plus sapphire and keeps it that way`() {
        val messed = AppSettings()
            .withUnifiedDarkMode(true)
            .withResetAppearance()
        assertEquals(BaseAppearance.WHITE, messed.baseAppearance)
        assertEquals(AccentPalette.SAPPHIRE, messed.accentPalette)
        assertEquals(AppEdition.CLASSIC, messed.appEdition)
        assertTrue(messed.p3AppearanceMigrated)
    }
}
