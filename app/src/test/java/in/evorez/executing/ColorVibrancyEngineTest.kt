package `in`.evorez.executing

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.applyResolvedAppearanceToColors
import `in`.evorez.executing.ui.theme.buildExecutingColors
import `in`.evorez.executing.ui.theme.isDefaultVibrancy
import `in`.evorez.executing.ui.theme.resolveAppearance
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ColorVibrancyEngineTest {

    @Test
    fun vibrancy100Percent_returnsExactCuratedColorAcrossAllThemes() {
        AppEdition.entries.forEach { edition ->
            ThemeAccentCatalog.optionsFor(edition).forEach { option ->
                listOf(true, false).forEach { isDark ->
                    val raw = option.colorFor(isDark)
                    val out = ColorVibrancyEngine.apply(raw, isDark = isDark, vibrancy = 1.0f)
                    assertEquals("100% vibrancy must keep exact color for $edition/${option.id}/dark=$isDark", raw, out)
                }
            }
        }
    }

    @Test
    fun vibrancyZeroPercent_desaturatesToContrastSafeNeutral() {
        AppEdition.entries.forEach { edition ->
            ThemeAccentCatalog.optionsFor(edition).forEach { option ->
                listOf(true, false).forEach { isDark ->
                    val raw = option.colorFor(isDark)
                    val out = ColorVibrancyEngine.apply(raw, isDark = isDark, vibrancy = 0.0f)
                    assertTrue(abs(out.red - out.green) < 0.02f)
                    assertTrue(abs(out.green - out.blue) < 0.02f)
                    assertTrue("Red out of range", out.red in 0f..1f)
                    assertTrue("Green out of range", out.green in 0f..1f)
                    assertTrue("Blue out of range", out.blue in 0f..1f)
                    if (isDark) {
                        assertTrue("Dark desaturated accent too dim: ${out.luminance()}", out.luminance() >= 0.12f)
                    } else {
                        assertTrue("Light desaturated accent too bright: ${out.luminance()}", out.luminance() <= 0.48f)
                    }
                }
            }
        }
    }

    @Test
    fun vibrancyProgression_staysInSrgbGamutAndProtectsContrastAt200Percent() {
        val stops = listOf(0.0f, 0.5f, 1.0f, 1.5f, 2.0f)
        AppEdition.entries.forEach { edition ->
            ThemeAccentCatalog.optionsFor(edition).forEach { option ->
                listOf(true, false).forEach { isDark ->
                    val raw = option.colorFor(isDark)
                    val results = stops.map { v -> ColorVibrancyEngine.apply(raw, isDark = isDark, vibrancy = v) }
                    results.forEach { c ->
                        assertTrue(c.red in 0f..1f)
                        assertTrue(c.green in 0f..1f)
                        assertTrue(c.blue in 0f..1f)
                        assertEquals(raw.alpha, c.alpha, 0.001f)
                    }
                    // 50% should sit cleanly between desaturated (0%) and 100%
                    assertNotEquals(results[0], results[2])
                    val maxVivid = results.last()
                    if (isDark) {
                        assertTrue("200% dark accent lost contrast: ${maxVivid.luminance()}", maxVivid.luminance() >= 0.12f)
                    } else {
                        assertTrue("200% light accent lost contrast: ${maxVivid.luminance()}", maxVivid.luminance() <= maxOf(raw.luminance(), 0.48f) + 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun vibrancyDoesNotAlterBaseBackgroundsTextOrSemanticColors() {
        val base100 = buildExecutingColors(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = `in`.evorez.executing.domain.model.AccentPalette.CRIMSON,
            systemIsDark = true,
            accentIntensity = 1.0f
        )
        val base200 = buildExecutingColors(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = `in`.evorez.executing.domain.model.AccentPalette.CRIMSON,
            systemIsDark = true,
            accentIntensity = 2.0f
        )
        assertEquals(base100.background, base200.background)
        assertEquals(base100.surface, base200.surface)
        assertEquals(base100.textPrimary, base200.textPrimary)
        assertEquals(base100.textSecondary, base200.textSecondary)
        assertEquals(base100.success, base200.success)
        assertEquals(base100.warning, base200.warning)
        assertEquals(base100.danger, base200.danger)
        assertEquals(base100.skipped, base200.skipped)

        // Verify edition palettes also preserve backgrounds, text, and semantic colors
        val vividOverride = ColorVibrancyEngine.apply(Color(0xFF7364F0), isDark = false, vibrancy = 2.0f)
        val aura100 = buildAuraPalette(isDark = false)
        val aura200 = buildAuraPalette(isDark = false, accentOverride = vividOverride)
        assertEquals(aura100.bgTop, aura200.bgTop)
        assertEquals(aura100.inkPrimary, aura200.inkPrimary)
        assertEquals(aura100.mintInk, aura200.mintInk)
        assertEquals(aura100.danger, aura200.danger)

        val lumina100 = buildLuminaPalette(darkMode = true)
        val lumina200 = buildLuminaPalette(darkMode = true, accentOverride = ColorVibrancyEngine.apply(Color(0xFF8B5CF6), true, 2.0f))
        assertEquals(lumina100.bgTop, lumina200.bgTop)
        assertEquals(lumina100.inkPrimary, lumina200.inkPrimary)
        assertEquals(lumina100.emerald, lumina200.emerald)

        val mochi100 = buildMochiPalette(darkMode = false)
        val mochi200 = buildMochiPalette(darkMode = false, accentOverride = ColorVibrancyEngine.apply(Color(0xFF8B68DF), false, 2.0f))
        assertEquals(mochi100.bgTop, mochi200.bgTop)
        assertEquals(mochi100.inkPrimary, mochi200.inkPrimary)
        assertEquals(mochi100.mint, mochi200.mint)
        assertEquals(mochi100.flameOrange, mochi200.flameOrange)

        val vertex100 = vertexColorsFor(isDark = true)
        val vertex200 = vertexColorsFor(isDark = true, accentOverride = ColorVibrancyEngine.apply(Color(0xFF7CFF1B), true, 0.0f))
        assertEquals(vertex100.canvasBg, vertex200.canvasBg)
        assertEquals(vertex100.inkPrimary, vertex200.inkPrimary)
        assertEquals(vertex100.flameOrange, vertex200.flameOrange)

        val neon100 = neonColorsFor(isDark = true)
        val neon200 = neonColorsFor(isDark = true, accentOverride = ColorVibrancyEngine.apply(Color(0xFF00F0FF), true, 0.0f))
        assertEquals(neon100.canvasBg, neon200.canvasBg)
        assertEquals(neon100.inkPrimary, neon200.inkPrimary)
        assertEquals(neon100.danger, neon200.danger)
    }

    @Test
    fun vibrancyPreferenceIsSavedIndependentlyPerThemeAndResetCleanly() {
        var settings = AppSettings(appEdition = AppEdition.VERTEX)
        assertEquals(1.0f, settings.vibrancyFor(AppEdition.VERTEX), 0.001f)
        assertTrue(settings.isDefaultVibrancy(AppEdition.VERTEX))

        settings = settings
            .withEditionVibrancy(AppEdition.VERTEX, 1.65f)
            .withEditionVibrancy(AppEdition.MOCHI, 0.40f)
            .withEditionVibrancy(AppEdition.NEON, 2.0f)

        assertEquals(1.65f, settings.vibrancyFor(AppEdition.VERTEX), 0.001f)
        assertEquals(0.40f, settings.vibrancyFor(AppEdition.MOCHI), 0.001f)
        assertEquals(2.0f, settings.vibrancyFor(AppEdition.NEON), 0.001f)
        assertEquals(1.0f, settings.vibrancyFor(AppEdition.LUMINA), 0.001f)
        assertFalse(settings.isDefaultVibrancy(AppEdition.VERTEX))
        assertTrue(settings.isDefaultVibrancy(AppEdition.LUMINA))

        val resolvedVertex = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        assertEquals(1.65f, resolvedVertex.accentIntensity, 0.001f)

        val resetVertexOnly = settings.withEditionVibrancy(AppEdition.VERTEX, null)
        assertTrue(resetVertexOnly.isDefaultVibrancy(AppEdition.VERTEX))
        assertEquals(0.40f, resetVertexOnly.vibrancyFor(AppEdition.MOCHI), 0.001f)

        val fullReset = settings.withResetAppearance()
        AppEdition.entries.forEach { edition ->
            assertTrue(fullReset.isDefaultVibrancy(edition))
            assertEquals(1.0f, fullReset.vibrancyFor(edition), 0.001f)
        }
    }
}
