package com.executing.app

import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.theme.EvoTokens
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
