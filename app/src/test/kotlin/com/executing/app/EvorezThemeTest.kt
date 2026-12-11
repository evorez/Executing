package com.executing.app

import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import androidx.compose.ui.text.font.FontWeight
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LedgerTypography
import com.executing.app.ui.theme.DefaultNumericFont
import com.executing.app.ui.theme.resolveExecutingTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvorezThemeTest {
    @Test
    fun freshInstallDefaultsToEvorezDarkAndRedAccent() {
        val settings = UiSettings()
        assertEquals(UiTheme.EVOREZ_DARK, settings.theme)
        assertEquals(com.executing.app.core.AccentPresets.DEFAULT, settings.accentArgb)
    }

    @Test
    fun evorezTokensMatchTheRedesignContract() {
        val tokens = resolveExecutingTokens(UiSettings(), systemDark = true)
        assertEquals(EvoTokens.Background, tokens.background)
        assertEquals(EvoTokens.Surface, tokens.surface)
        assertEquals(EvoTokens.Card, tokens.card)
        assertEquals(EvoTokens.CardElevated, tokens.cardElevated)
        assertEquals(EvoTokens.Hairline, tokens.hairline)
        assertEquals(EvoTokens.AccentFill, tokens.accent)
        assertEquals(EvoTokens.AccentText, tokens.accentText)
        assertEquals(1f, tokens.card.alpha)
        assertEquals(1f, tokens.cardElevated.alpha)
        assertEquals(16f, tokens.radii.medium.value)
    }

    @Test
    fun savedAccentCannotOverrideTheEvorezRedIdentity() {
        val tokens = resolveExecutingTokens(
            UiSettings(accentArgb = 0xFF38CDE5),
            systemDark = true,
        )
        assertEquals(EvoTokens.AccentFill, tokens.accent)
        assertEquals(EvoTokens.AccentText, tokens.accentText)
        assertEquals(EvoTokens.AccentText, tokens.info)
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
    fun systemUsesEvorezAtNightAndPaperLedgerByDay() {
        val dark = resolveExecutingTokens(UiSettings(theme = UiTheme.AUTO), systemDark = true)
        val light = resolveExecutingTokens(UiSettings(theme = UiTheme.AUTO), systemDark = false)
        assertEquals(EvoTokens.Background, dark.background)
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
        assertEquals(EvoTokens.PaperBackground, light.background)
        assertEquals(EvoTokens.PaperSurface, light.surface)
        assertEquals(EvoTokens.PaperCard, light.card)
        assertEquals(EvoTokens.PaperText, light.textPrimary)
        assertEquals(UiTheme.PAPER_LEDGER, UiTheme.LIGHT)
    }

    @Test
    fun legacySavedThemesRemainRenderable() {
        assertTrue(UiTheme.AMOLED in UiTheme.legacyChoices)
        assertTrue(UiTheme.AMOLED in UiTheme.choicesFor(UiTheme.AMOLED))
        val tokens = resolveExecutingTokens(UiSettings(theme = UiTheme.AMOLED), systemDark = true)
        assertTrue(tokens.isDark)
        assertEquals(UiTheme.AMOLED, tokens.theme)
    }

    @Test
    fun accentTextStaysReadableOnLegacyDarkThemes() {
        val legacyDark = listOf(UiTheme.MIDNIGHT, UiTheme.GRAPHITE, UiTheme.AMOLED)
        legacyDark.forEach { theme ->
            com.executing.app.core.AccentPresets.featured.forEach { (_, accent) ->
                val tokens = resolveExecutingTokens(
                    UiSettings(theme = theme, accentArgb = accent),
                    systemDark = true,
                )
                assertTrue(
                    "$theme accent text",
                    contrastRatioForTest(tokens.accentText, tokens.background) >= 4.5f,
                )
                assertTrue(
                    "$theme on-accent",
                    contrastRatioForTest(tokens.onAccent, tokens.accent) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun fiveFontStylesResolveToDistinctDisplayFamilies() {
        val families = com.executing.app.core.AppFontStyle.choices.map {
            com.executing.app.ui.theme.displayFamilyFor(it)
        }.toSet()
        assertTrue("expected distinct display families, got ${families.size}", families.size >= 4)
        assertEquals(
            com.executing.app.ui.theme.displayFamilyFor(com.executing.app.core.AppFontStyle.MODERN),
            com.executing.app.ui.theme.displayFamilyFor(com.executing.app.core.AppFontStyle.SYSTEM),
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
    fun luminance(color: androidx.compose.ui.graphics.Color): Float =
        0.2126f * channel(color.red) + 0.7152f * channel(color.green) + 0.0722f * channel(color.blue)
    val first = luminance(foreground)
    val second = luminance(background)
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}
