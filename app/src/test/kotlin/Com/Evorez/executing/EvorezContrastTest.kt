package Com.Evorez.executing

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.ui.theme.resolveExecutingTokens
import org.junit.Assert.assertTrue
import org.junit.Test

class EvorezContrastTest {
    private val tokens = resolveExecutingTokens(UiSettings(), systemDark = true)

    @Test
    fun primaryAndSecondaryTextMeetAaOnEveryOpaqueSurface() {
        val surfaces = listOf(
            "background" to tokens.background,
            "surface" to tokens.surface,
            "card" to tokens.card,
            "elevated" to tokens.cardElevated,
        )
        surfaces.forEach { (name, surface) ->
            assertAa("primary text on $name", tokens.textPrimary, surface)
            assertAa("secondary text on $name", tokens.textSecondary, surface)
        }
    }

    @Test
    fun accentAndStatusColoursMeetAaForTheirUse() {
        assertAa("accent text on card", tokens.accentText, tokens.card)
        // The on-accent colour is chosen by measured contrast, so it is not always white.
        assertAa("on-accent label on accent", tokens.onAccent, tokens.accent)
        assertAa("success on card", tokens.success, tokens.card)
        assertAa("danger on card", tokens.danger, tokens.card)
        assertAa("warning on card", tokens.warning, tokens.card)
        assertAa("info on card", tokens.info, tokens.card)
    }

    private fun assertAa(label: String, foreground: Color, background: Color) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$label should be at least 4.5:1 (was $ratio)", ratio >= 4.5)
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val light = maxOf(first.luminance(), second.luminance())
        val dark = minOf(first.luminance(), second.luminance())
        return (light + 0.05) / (dark + 0.05)
    }
}
