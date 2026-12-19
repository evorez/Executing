package `in`.evorez.executing

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.isDefaultVibrancy
import `in`.evorez.executing.ui.theme.isThemeDefaultAccent
import `in`.evorez.executing.ui.theme.resolveAppearance
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import `in`.evorez.executing.ui.theme.withResetEditionCustomization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAccentCatalogTest {

    @Test
    fun eachThemeHasThemeDefaultPlusSixDistinctCuratedAccents() {
        val seenCuratedIds = mutableSetOf<String>()
        AppEdition.entries.forEach { edition ->
            val options = ThemeAccentCatalog.optionsFor(edition)
            assertEquals("Expected Theme Default + 6 accents for $edition", 7, options.size)
            assertTrue("First option must be Theme Default for $edition", options.first().isDefault)
            assertEquals(THEME_DEFAULT_ACCENT_ID, options.first().id)

            val curated = options.drop(1)
            assertEquals(6, curated.size)
            curated.forEach { opt ->
                assertFalse("Curated accent must not be marked default", opt.isDefault)
                assertTrue("Curated accent id ${opt.id} should be unique across themes", seenCuratedIds.add(opt.id))
                assertNotEquals(
                    "Curated accent ${opt.id} must differ from Theme Default dark",
                    options.first().darkPrimary,
                    opt.darkPrimary
                )
                assertNotEquals(
                    "Curated accent ${opt.id} must differ from Theme Default light",
                    options.first().lightPrimary,
                    opt.lightPrimary
                )
            }
            assertEquals(7, options.map { it.label }.toSet().size)
        }
    }

    @Test
    fun themeDefaultRestoresExactOriginalPaletteColors() {
        assertEquals(Color(0xFF7CFF1B), vertexColorsFor(isDark = true).accent)
        assertEquals(Color(0xFF16A34A), vertexColorsFor(isDark = false).accent)
        assertEquals(Color(0xFF00F0FF), neonColorsFor(isDark = true).cyan)
        assertEquals(Color(0xFF00A6C4), neonColorsFor(isDark = false).cyan)
        assertEquals(Color(0xFF8B5CF6), buildLuminaPalette(darkMode = true).violet)
        assertEquals(Color(0xFF7C3AED), buildLuminaPalette(darkMode = false).violet)
        assertEquals(Color(0xFF9E7EFF), buildMochiPalette(darkMode = true).purpleBottom)
        assertEquals(Color(0xFF8B68DF), buildMochiPalette(darkMode = false).purpleBottom)
        assertEquals(Color(0xFF8C7EF8), buildAuraPalette(isDark = true).accent)
        assertEquals(Color(0xFF7364F0), buildAuraPalette(isDark = false).accent)

        AppEdition.entries.forEach { edition ->
            assertNull(ThemeAccentCatalog.resolveAccentOverrideOrNull(edition, isDark = true, selectedId = null, accentIntensity = 1.0f))
            assertNull(ThemeAccentCatalog.resolveAccentOverrideOrNull(edition, isDark = false, selectedId = THEME_DEFAULT_ACCENT_ID, accentIntensity = 1.0f))
        }
    }

    @Test
    fun editionAccentsAreStoredPerEditionAndResetRestoresDefaults() {
        var settings = AppSettings(appEdition = AppEdition.VERTEX)
        assertTrue(settings.isThemeDefaultAccent(AppEdition.VERTEX))

        settings = settings.withEditionAccent(AppEdition.VERTEX, "vertex_cyan")
        assertFalse(settings.isThemeDefaultAccent(AppEdition.VERTEX))
        assertEquals("vertex_cyan", settings.selectedAccentIdFor(AppEdition.VERTEX))
        // Other themes stay on their Theme Default
        assertTrue(settings.isThemeDefaultAccent(AppEdition.NEON))
        assertTrue(settings.isThemeDefaultAccent(AppEdition.MOCHI))

        val resolved = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        assertEquals("vertex_cyan", resolved.editionAccentId)

        // Restore Theme Default for Vertex
        val restored = settings.withEditionAccent(AppEdition.VERTEX, null)
        assertTrue(restored.isThemeDefaultAccent(AppEdition.VERTEX))
        assertNull(restored.selectedAccentIdFor(AppEdition.VERTEX))

        // Full reset clears all per-edition accents
        val multi = settings
            .withEditionAccent(AppEdition.NEON, "neon_magenta")
            .withEditionAccent(AppEdition.LUMINA, "lumina_apricot")
            .withResetAppearance()
        AppEdition.entries.forEach { edition ->
            assertTrue(multi.isThemeDefaultAccent(edition))
        }
    }

    @Test
    fun switchingThemesPreservesCustomizationsAndResetEditionCustomizationTargetsOnlyActiveTheme() {
        var settings = AppSettings(appEdition = AppEdition.VERTEX)
            .withEditionAccent(AppEdition.VERTEX, "vertex_amber")
            .withEditionVibrancy(AppEdition.VERTEX, 1.50f)
            .withEditionAccent(AppEdition.NEON, "neon_magenta")
            .withEditionVibrancy(AppEdition.NEON, 0.50f)

        // Switch to NEON -> NEON customization active
        settings = settings.copy(appEdition = AppEdition.NEON)
        val neonResolved = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        assertEquals("neon_magenta", neonResolved.editionAccentId)
        assertEquals(0.50f, neonResolved.accentIntensity, 0.001f)

        // Switch back to VERTEX -> VERTEX customization restored
        settings = settings.copy(appEdition = AppEdition.VERTEX)
        val vertexResolved = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        assertEquals("vertex_amber", vertexResolved.editionAccentId)
        assertEquals(1.50f, vertexResolved.accentIntensity, 0.001f)

        // Reset VERTEX to theme defaults -> NEON customization untouched
        val afterVertexReset = settings.withResetEditionCustomization(AppEdition.VERTEX)
        assertTrue(afterVertexReset.isThemeDefaultAccent(AppEdition.VERTEX))
        assertTrue(afterVertexReset.isDefaultVibrancy(AppEdition.VERTEX))
        assertEquals("neon_magenta", afterVertexReset.selectedAccentIdFor(AppEdition.NEON))
        assertEquals(0.50f, afterVertexReset.vibrancyFor(AppEdition.NEON), 0.001f)

        AppEdition.entries.forEach { edition ->
            assertTrue(ThemeAccentCatalog.defaultSignatureName(edition).isNotBlank())
        }
    }
}
