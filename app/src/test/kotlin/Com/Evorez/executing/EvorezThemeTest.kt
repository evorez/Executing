package Com.Evorez.executing

import Com.Evorez.executing.core.AccentPresets
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LedgerTypography
import Com.Evorez.executing.ui.theme.DefaultNumericFont
import Com.Evorez.executing.ui.theme.resolveExecutingTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvorezThemeTest {
    @Test
    fun freshInstallDefaultsToAmoledAndCrimsonAccent() {
        val settings = UiSettings()
        assertEquals(UiTheme.AMOLED, settings.theme)
        assertEquals(AccentPresets.DEFAULT, settings.accentArgb)
    }

    @Test
    fun amoledTokensMatchTheBlackGlassContract() {
        val tokens = resolveExecutingTokens(UiSettings(), systemDark = true)
        assertEquals(Color.Black, tokens.background)
        assertEquals(EvoTokens.AmoledSurface, tokens.surface)
        assertEquals(EvoTokens.AmoledCard, tokens.card)
        assertEquals(EvoTokens.AmoledCardElevated, tokens.cardElevated)
        assertEquals(1f, tokens.card.alpha)
        assertEquals(1f, tokens.cardElevated.alpha)
        assertEquals(16f, tokens.radii.medium.value)
    }

    @Test
    fun everyAccentIsHonouredOnEveryThemeAndStaysReadable() {
        UiTheme.choices.forEach { theme ->
            val dark = theme != UiTheme.PAPER_LEDGER
            AccentPresets.all.forEach { (name, accent) ->
                val tokens = resolveExecutingTokens(
                    UiSettings(theme = theme, accentArgb = accent),
                    systemDark = dark,
                )
                assertEquals("$theme $name accent text", theme, tokens.theme)
                assertTrue(
                    "$theme $name accent text",
                    contrastRatioForTest(tokens.accentText, tokens.background) >= 4.5f,
                )
                assertTrue(
                    "$theme $name on-accent",
                    contrastRatioForTest(tokens.onAccent, tokens.accent) >= 4.5f,
                )
                assertTrue(
                    "$theme $name primary text",
                    contrastRatioForTest(tokens.textPrimary, tokens.background) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun typographyUsesTheCentralEvorezScaleAndTabularStats() {
        assertEquals(28f, LedgerTypography.displaySmall.fontSize.value)
        assertEquals(34f, LedgerTypography.displaySmall.lineHeight.value)
        assertEquals(FontWeight.Bold, LedgerTypography.displaySmall.fontWeight)
        assertEquals(16f, LedgerTypography.titleMedium.fontSize.value)
        assertEquals(22f, LedgerTypography.titleMedium.lineHeight.value)
        assertEquals(14f, LedgerTypography.bodyMedium.fontSize.value)
        assertEquals(21f, LedgerTypography.bodyMedium.lineHeight.value)
        assertEquals(12f, LedgerTypography.bodySmall.fontSize.value)
        assertEquals(16f, LedgerTypography.bodySmall.lineHeight.value)
        assertEquals(32f, LedgerTypography.headlineMedium.fontSize.value)
        assertEquals(36f, LedgerTypography.headlineMedium.lineHeight.value)
        assertEquals(DefaultNumericFont, LedgerTypography.headlineMedium.fontFamily)
        assertEquals(FontWeight.Bold, LedgerTypography.headlineMedium.fontWeight)
    }

    @Test
    fun systemUsesAmoledAtNightAndPaperLedgerByDay() {
        val dark = resolveExecutingTokens(UiSettings(theme = UiTheme.AUTO), systemDark = true)
        val light = resolveExecutingTokens(UiSettings(theme = UiTheme.AUTO), systemDark = false)
        assertEquals(Color.Black, dark.background)
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
        assertEquals(EvoTokens.PaperBackground, light.background)
        assertEquals(EvoTokens.PaperSurface, light.surface)
        assertEquals(EvoTokens.PaperCard, light.card)
        assertEquals(EvoTokens.PaperText, light.textPrimary)
        assertEquals(UiTheme.PAPER_LEDGER, UiTheme.LIGHT)
    }

    @Test
    fun removedThemesDecodeOntoTheRemainingChoices() {
        assertEquals(listOf(UiTheme.AMOLED, UiTheme.PAPER_LEDGER, UiTheme.AUTO), UiTheme.choices)
        listOf(UiTheme.EVOREZ_DARK, UiTheme.MIDNIGHT, UiTheme.GRAPHITE).forEach { legacy ->
            assertEquals("$legacy must resolve to AMOLED", UiTheme.AMOLED, UiTheme.normalize(legacy))
            val tokens = resolveExecutingTokens(UiSettings(theme = legacy), systemDark = true)
            assertTrue(tokens.isDark)
            assertEquals(UiTheme.AMOLED, tokens.theme)
        }
        assertEquals(UiTheme.PAPER_LEDGER, UiTheme.normalize(UiTheme.LIGHT))
        assertEquals(UiTheme.AUTO, UiTheme.normalize(UiTheme.AUTO))
    }

    @Test
    fun threeFontStylesResolveToThreeDistinctDisplayFamilies() {
        val families = Com.Evorez.executing.core.AppFontStyle.choices.map {
            Com.Evorez.executing.ui.theme.displayFamily(it)
        }.toSet()
        assertEquals(3, families.size)
        assertEquals(
            Com.Evorez.executing.ui.theme.displayFamily(Com.Evorez.executing.core.AppFontStyle.MODERN),
            Com.Evorez.executing.ui.theme.displayFamily(Com.Evorez.executing.core.AppFontStyle.SYSTEM),
        )
    }
}

private fun contrastRatioForTest(
    foreground: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color,
): Float {
    fun channel(value: Float): Float {
        val c = value.toDouble()
        return if (c <= 0.04045) (c / 12.92).toFloat() else Math.pow((c + 0.055) / 1.055, 2.4).toFloat()
    }
    fun luminance(color: androidx.compose.ui.graphics.Color): Float = 0.2126f * channel(color.red) +
        0.7152f * channel(color.green) + 0.0722f * channel(color.blue)
    val first = luminance(foreground)
    val second = luminance(background)
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}
