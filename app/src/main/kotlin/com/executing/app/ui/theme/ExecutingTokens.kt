package com.executing.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme

@Immutable
data class RadiusTokens(
    val small: Dp = 12.dp,
    val medium: Dp = 20.dp,
    val large: Dp = 28.dp,
    val pill: Dp = 999.dp,
)

@Immutable
data class SpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

@Immutable
data class MotionTokens(
    val fastMillis: Int = 120,
    val standardMillis: Int = 220,
    val slowMillis: Int = 380,
    val pressScale: Float = 0.96f,
)

@Immutable
data class GlassTokens(
    val requestedQuality: String,
    val effectiveQuality: String,
    val blurRadiusDp: Float,
    val tintAlpha: Float,
    val rimBrightness: Float,
    val refraction: Float,
    val saturation: Float,
    val noise: Float,
    val isTranslucent: Boolean,
) {
    val realBlur: Boolean
        get() = effectiveQuality == com.executing.app.core.GlassQuality.FULL && isTranslucent
}

@Immutable
data class ExecutingTokens(
    val isDark: Boolean,
    val theme: String,
    val accent: Color,
    val onAccent: Color,
    val background: Color,
    val backgroundTop: Color,
    val surface: Color,
    val surfaceGradient: List<Color>,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val danger: Color,
    val warning: Color,
    val info: Color,
    val aura: Color,
    val radii: RadiusTokens = RadiusTokens(),
    val spacing: SpacingTokens = SpacingTokens(),
    val motion: MotionTokens = MotionTokens(),
    val glass: GlassTokens,
    val fontScale: Float,
)

val LocalExecutingTokens = staticCompositionLocalOf {
    resolveExecutingTokens(UiSettings(), effectiveQuality = "FULL", systemDark = true)
}

fun resolveExecutingTokens(
    settings: UiSettings,
    effectiveQuality: String,
    systemDark: Boolean,
): ExecutingTokens {
    val dark = when (settings.theme) {
        UiTheme.LIGHT -> false
        UiTheme.AUTO -> systemDark
        else -> true
    }
    val background = when (settings.theme) {
        UiTheme.LIGHT -> Color(0xFFF2F5F3)
        UiTheme.MIDNIGHT -> Color(0xFF05070A)
        UiTheme.GRAPHITE -> Color(0xFF111418)
        UiTheme.AUTO -> if (dark) Color(0xFF05070A) else Color(0xFFF2F5F3)
        else -> Color(0xFF000000)
    }
    val accent = Color(settings.accentArgb).let { base ->
        if (dark) base else base.darkenedForContrast(background)
    }
    val surface = when {
        !dark -> Color(0xFFFFFFFF)
        settings.theme == UiTheme.GRAPHITE -> Color(0xFF191D22)
        settings.theme == UiTheme.MIDNIGHT -> Color(0xFF0B1016)
        else -> Color(0xFF07090C)
    }
    val textPrimary = if (dark) Color(0xFFF4F7F5) else Color(0xFF121715)
    val textSecondary = if (dark) Color(0xFFB1BAB5) else Color(0xFF4F5B55)
    val textMuted = if (dark) Color(0xFF929C96) else Color(0xFF647069)
    val success = if (dark) Color(0xFF63E6A7) else Color(0xFF087A4B)
    val danger = if (dark) Color(0xFFFF8B8B) else Color(0xFFB42318)
    val warning = if (dark) Color(0xFFFFC766) else Color(0xFF9A5B00)
    val info = if (dark) Color(0xFF82B7FF) else Color(0xFF175CD3)
    val glass = GlassTokens(
        requestedQuality = settings.glassQuality,
        effectiveQuality = effectiveQuality,
        blurRadiusDp = settings.blurRadiusDp.coerceIn(0f, 40f),
        tintAlpha = settings.glassTint.coerceIn(0.20f, 0.90f),
        rimBrightness = settings.rimBrightness.coerceIn(0f, 1f),
        refraction = settings.refraction.coerceIn(0f, 1f),
        saturation = settings.saturation.coerceIn(1f, 2f),
        noise = settings.noise.coerceIn(0f, 0.08f),
        isTranslucent = effectiveQuality != com.executing.app.core.GlassQuality.OFF,
    )
    return ExecutingTokens(
        isDark = dark,
        theme = settings.theme,
        accent = accent,
        onAccent = if (accent.luminance() > 0.18f) Color(0xFF04110B) else Color.White,
        background = background,
        backgroundTop = if (dark) Color(0xFF030507) else Color(0xFFFAFCFB),
        surface = surface,
        surfaceGradient = if (dark) {
            listOf(Color.White.copy(alpha = 0.070f), Color.White.copy(alpha = 0.025f))
        } else {
            listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.72f))
        },
        hairline = if (dark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.09f),
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        success = success,
        danger = danger,
        warning = warning,
        info = info,
        aura = accent,
        glass = glass,
        fontScale = settings.fontScale.coerceIn(0.90f, 1.20f),
    )
}

/** Preserve the chosen hue while making accent icons/text readable on light surfaces. */
private fun Color.darkenedForContrast(background: Color): Color {
    var candidate = this
    repeat(32) {
        val first = candidate.luminance()
        val second = background.luminance()
        val ratio = (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
        if (ratio >= 4.5f) return candidate
        candidate = Color(
            red = candidate.red * 0.90f,
            green = candidate.green * 0.90f,
            blue = candidate.blue * 0.90f,
            alpha = candidate.alpha,
        )
    }
    return Color.Black
}

fun ExecutingTokens.toLedgerPalette(): LedgerPalette {
    val dark = isDark
    return LedgerPalette(
        background = background,
        surface = surface,
        grid = hairline,
        ink = textPrimary,
        muted = textSecondary,
        done = success,
        missed = danger,
        pillText = textPrimary,
        pink = if (dark) Color(0xFF3B2230) else Color(0xFFF2E2E9),
        sky = if (dark) Color(0xFF17324B) else Color(0xFFDCEAFA),
        mint = if (dark) Color(0xFF153828) else Color(0xFFDDF1E6),
        lavender = if (dark) Color(0xFF2E2546) else Color(0xFFEAE4F6),
        peach = if (dark) Color(0xFF3C2B20) else Color(0xFFF7E8DA),
        cyan = if (dark) Color(0xFF15383D) else Color(0xFFDDF0F3),
        sleepBar = if (dark) Color(0xFFB8A2FF) else Color(0xFF6850A5),
        targetLine = danger,
        now = success,
        spine = hairline,
    )
}
