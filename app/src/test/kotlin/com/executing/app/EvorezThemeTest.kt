package com.executing.app

import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import androidx.compose.ui.text.font.FontWeight
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LedgerTypography
import com.executing.app.ui.theme.NumericFont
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
        assertEquals(0xFFE5252A, settings.accentArgb)
    }

    @Test
    fun evorezTokensMatchTheRedesignContract() {
        val tokens = resolveExecutingTokens(
            UiSettings(),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        assertEquals(EvoTokens.Background, tokens.background)
        assertEquals(EvoTokens.Surface, tokens.surface)
        assertEquals(EvoTokens.Card, tokens.card)
        assertEquals(EvoTokens.CardElevated, tokens.cardElevated)
        assertEquals(EvoTokens.Hairline, tokens.hairline)
        assertEquals(EvoTokens.AccentFill, tokens.accent)
        assertEquals(EvoTokens.AccentText, tokens.accentText)
        assertTrue(tokens.glass.isTranslucent)
        assertTrue(tokens.glass.realBlur)
        assertEquals(16f, tokens.radii.medium.value)
    }

    @Test
    fun savedAccentCannotOverrideTheEvorezRedIdentity() {
        val tokens = resolveExecutingTokens(
            UiSettings(accentArgb = 0xFF38CDE5),
            effectiveQuality = GlassQuality.FULL,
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
        assertEquals(NumericFont, LedgerTypography.headlineMedium.fontFamily)
        assertEquals(FontWeight.Bold, LedgerTypography.headlineMedium.fontWeight)
    }

    @Test
    fun systemUsesEvorezAtNightAndPaperLedgerByDay() {
        val dark = resolveExecutingTokens(
            UiSettings(theme = UiTheme.AUTO),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        val light = resolveExecutingTokens(
            UiSettings(theme = UiTheme.AUTO),
            effectiveQuality = GlassQuality.FULL,
            systemDark = false,
        )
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
        val tokens = resolveExecutingTokens(
            UiSettings(theme = UiTheme.AMOLED),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        assertTrue(tokens.isDark)
        assertEquals(UiTheme.AMOLED, tokens.theme)
    }
}
