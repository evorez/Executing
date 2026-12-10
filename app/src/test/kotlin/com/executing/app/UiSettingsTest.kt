package com.executing.app

import com.executing.app.core.AccentPresets
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.BackupCodec
import com.executing.app.core.BackupPayload
import com.executing.app.core.GlassQuality
import com.executing.app.core.GlassStyle
import com.executing.app.core.LedgerJson
import com.executing.app.core.SettingsSnapshot
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.theme.LedgerTypography
import com.executing.app.ui.theme.resolveExecutingTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class UiSettingsTest {
    @Test
    fun versionedVisualSettingsRoundTripWithoutTouchingHabitSchema() {
        val original = UiSettings(
            theme = UiTheme.GRAPHITE,
            accentArgb = 0xFF4C8DFF,
            glassQuality = GlassQuality.LITE,
            blurRadiusDp = 27f,
            glassTint = 0.63f,
            rimBrightness = 0.7f,
            refraction = 0.2f,
            saturation = 1.4f,
            noise = 0.02f,
            fontFamily = AppFontStyle.TECH_MONO,
            fontScale = 1.1f,
            ambientBackground = false,
            autoResolvedQuality = GlassQuality.LITE,
            autoQualityMeasured = true,
        )
        val restored = LedgerJson.decodeFromString<UiSettings>(LedgerJson.encodeToString(original))
        assertEquals(original, restored)
        assertEquals(1, restored.schemaVersion)
    }

    @Test
    fun backupCarriesOptionalVisualSettingsAndOlderBackupsRemainValid() {
        val settings = SettingsSnapshot(
            uiSettings = UiSettings(
                theme = UiTheme.MIDNIGHT,
                accentArgb = AccentPresets.all[2].second,
                glassQuality = GlassQuality.OFF,
                autoResolvedQuality = GlassQuality.LITE,
                autoQualityMeasured = true,
            ),
        )
        val payload = BackupPayload(settings = settings)
        val restored = BackupCodec.decode(BackupCodec.encode(payload))
        assertEquals(settings.uiSettings, restored.settings.uiSettings)
        assertEquals(1, restored.schemaVersion)
        assertNull(BackupCodec.decode("""{"schemaVersion":1}""").settings.uiSettings)
    }

    @Test
    fun everyThemeAndAccentKeepsAccessibleTokenContrast() {
        UiTheme.choices.forEach { theme ->
            AccentPresets.all.forEach { (_, accent) ->
                val dark = theme != UiTheme.LIGHT
                val tokens = resolveExecutingTokens(
                    UiSettings(theme = theme, accentArgb = accent, glassQuality = GlassQuality.FULL),
                    effectiveQuality = GlassQuality.FULL,
                    systemDark = dark,
                )
                assertTrue(
                    "$theme $accent primary contrast",
                    contrast(tokens.textPrimary, tokens.background) >= 4.5f,
                )
                assertTrue(
                    "$theme $accent secondary contrast",
                    contrast(tokens.textSecondary, tokens.background) >= 4.5f,
                )
                assertTrue(
                    "$theme $accent muted contrast",
                    contrast(tokens.textMuted, tokens.surface) >= 4.5f,
                )
                assertTrue(
                    "$theme $accent on-accent contrast",
                    contrast(tokens.onAccent, tokens.accent) >= 4.5f,
                )
                assertTrue(
                    "$theme $accent accent text contrast",
                    contrast(tokens.accentText, tokens.background) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun automaticGlassCapabilityUsesLiteBeforeRenderEffect() {
        assertEquals(GlassQuality.LITE, GlassQuality.automaticCapability(30))
        assertEquals(GlassQuality.FULL, GlassQuality.automaticCapability(31))
        assertEquals(GlassQuality.FULL, GlassQuality.automaticCapability(34))
    }

    @Test
    fun glassMasterSwitchOldGlassAndTextRangeResolveConsistently() {
        val disabled = resolveExecutingTokens(
            UiSettings(glassEnabled = false, glassQuality = GlassQuality.FULL),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        assertFalse(disabled.glass.isTranslucent)
        assertFalse(disabled.glass.realBlur)

        val classic = resolveExecutingTokens(
            UiSettings(glassStyle = GlassStyle.CLASSIC, glassQuality = GlassQuality.FULL),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        assertTrue(classic.glass.isTranslucent)
        assertTrue(classic.glass.classic)
        assertFalse(classic.glass.realBlur)

        assertEquals(0.5f, AppTextSize.clampScale(0.1f))
        assertEquals(2f, AppTextSize.clampScale(4f))
        val largeType = resolveExecutingTokens(
            UiSettings(fontScale = 2f),
            effectiveQuality = GlassQuality.FULL,
            systemDark = true,
        )
        assertEquals(2f, largeType.fontScale)
    }

    @Test
    fun glassOffDisablesTranslucencyAndTypographyNeverDropsBelowTwelveSp() {
        val tokens = resolveExecutingTokens(
            UiSettings(glassQuality = GlassQuality.OFF),
            effectiveQuality = GlassQuality.OFF,
            systemDark = true,
        )
        assertFalse(tokens.glass.isTranslucent)
        assertFalse(tokens.glass.realBlur)
        assertTrue(LedgerTypography.labelSmall.fontSize.value >= 12f)
        assertTrue(LedgerTypography.bodySmall.fontSize.value >= 12f)
    }
}

private fun contrast(foreground: androidx.compose.ui.graphics.Color, background: androidx.compose.ui.graphics.Color): Float {
    fun luminance(color: androidx.compose.ui.graphics.Color): Float {
        fun channel(value: Float): Float {
            val c = value.toDouble()
            return if (c <= 0.04045) (c / 12.92).toFloat()
            else Math.pow((c + 0.055) / 1.055, 2.4).toFloat()
        }
        return 0.2126f * channel(color.red) + 0.7152f * channel(color.green) + 0.0722f * channel(color.blue)
    }
    val first = luminance(foreground)
    val second = luminance(background)
    val light = maxOf(first, second)
    val dark = minOf(first, second)
    return (light + 0.05f) / (dark + 0.05f)
}
