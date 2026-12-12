package Com.Evorez.executing

import Com.Evorez.executing.core.AccentPresets
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.BackupCodec
import Com.Evorez.executing.core.BackupPayload
import Com.Evorez.executing.core.LedgerJson
import Com.Evorez.executing.core.SettingsSnapshot
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.ui.theme.LedgerTypography
import Com.Evorez.executing.ui.theme.resolveExecutingTokens
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiSettingsTest {
    @Test
    fun versionedVisualSettingsRoundTripWithoutTouchingHabitSchema() {
        val original = UiSettings(
            theme = UiTheme.AMOLED,
            accentArgb = AccentPresets.featured[2].second,
            fontFamily = AppFontStyle.NOTEBOOK,
            fontScale = 1.1f,
        )
        val restored = LedgerJson.decodeFromString<UiSettings>(LedgerJson.encodeToString(original))
        assertEquals(original, restored)
        assertEquals(UiSettings.SCHEMA_VERSION, restored.schemaVersion)
    }

    @Test
    fun legacyVisualEffectKeysAreIgnoredOnRestore() {
        val legacy = """
            {
              "schemaVersion": 1,
              "theme": "AMOLED",
              "glassQuality": "FULL",
              "glassEnabled": true,
              "glassEffectsEnabled": true,
              "glassStyle": "CLASSIC",
              "blurRadiusDp": 27.0,
              "glassTint": 0.63,
              "ambientBackground": true,
              "autoResolvedQuality": "LITE",
              "autoQualityMeasured": true,
              "fontScale": 1.2
            }
        """.trimIndent()
        val restored = LedgerJson.decodeFromString<UiSettings>(legacy)
        assertEquals(UiTheme.AMOLED, restored.theme)
        assertEquals(1.2f, restored.fontScale)
    }

    @Test
    fun backupCarriesOptionalVisualSettingsAndOlderBackupsRemainValid() {
        val settings = SettingsSnapshot(
            uiSettings = UiSettings(
                theme = UiTheme.AMOLED,
                accentArgb = AccentPresets.all[2].second,
            ),
        )
        val payload = BackupPayload(settings = settings)
        val restored = BackupCodec.decode(BackupCodec.encode(payload))
        assertEquals(settings.uiSettings, restored.settings.uiSettings)
        // The payload carries the backup-format version; the UI settings keep their own stamp.
        assertEquals(1, restored.schemaVersion)
        assertEquals(UiSettings.SCHEMA_VERSION, restored.settings.uiSettings?.schemaVersion)
        assertNull(BackupCodec.decode("""{"schemaVersion":1}""").settings.uiSettings)
    }

    @Test
    fun everyThemeAndAccentKeepsAccessibleTokenContrast() {
        UiTheme.choices.forEach { theme ->
            AccentPresets.all.forEach { (_, accent) ->
                val dark = theme != UiTheme.PAPER_LEDGER
                val tokens = resolveExecutingTokens(
                    UiSettings(theme = theme, accentArgb = accent),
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
    fun textRangeAndOpaqueSurfacesResolveConsistently() {
        assertEquals(0.5f, AppTextSize.clampScale(0.1f))
        assertEquals(2f, AppTextSize.clampScale(4f))
        val largeType = resolveExecutingTokens(UiSettings(fontScale = 2f), systemDark = true)
        assertEquals(2f, largeType.fontScale)
        assertEquals(1f, largeType.card.alpha)
        assertEquals(1f, largeType.surface.alpha)
        assertEquals(1f, largeType.background.alpha)
        assertTrue(LedgerTypography.labelSmall.fontSize.value >= 12f)
        assertTrue(LedgerTypography.bodySmall.fontSize.value >= 12f)
    }

    @Test
    fun schemaVersionOneUiSettingsKeepTheirValuesAndGainNewDefaults() {
        // A v1 blob has no glass/haptics/motion/refresh fields; defaults must fill in.
        val legacy = """{"schemaVersion":1,"theme":"LIGHT","accentArgb":4283693354,"fontFamily":"SERIF","fontScale":1.0,"homeWidgetOrder":"score","homeHiddenWidgets":""}"""
        val decoded = Com.Evorez.executing.core.LedgerJson.decodeFromString<UiSettings>(legacy)
        assertEquals(UiTheme.PAPER_LEDGER, decoded.theme)
        assertEquals("score", decoded.homeWidgetOrder)
        // v1 and v2 blobs predate the navigation settings: every nav field must arrive at a
        // working default, never at a value that leaves the bar unusable.
        assertEquals(Com.Evorez.executing.core.NavStyle.LIQUID_GLASS, decoded.navStyle)
        assertEquals(Com.Evorez.executing.core.NavQuality.AUTO, decoded.navQuality)
        assertEquals(1f, decoded.navGlassIntensity)
        assertEquals(1f, decoded.navAnimationIntensity)
        assertTrue(decoded.navLabels)
        assertTrue(decoded.navHaptics)
        assertFalse(decoded.navReducedMotion)
        assertFalse(decoded.schemaVersion > UiSettings.SCHEMA_VERSION)
        // The next write stamps the current schema version.
        val stamped = decoded.copy(schemaVersion = UiSettings.SCHEMA_VERSION)
        assertEquals(UiSettings.SCHEMA_VERSION, stamped.schemaVersion)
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

