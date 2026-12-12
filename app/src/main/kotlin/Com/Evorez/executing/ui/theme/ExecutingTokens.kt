package Com.Evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme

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
data class ElevationTokens(
    val hairline: Dp = 1.dp,
    val pressedOverlay: Float = 0.08f,
)

@Immutable
data class MotionTokens(
    val fastMillis: Int = 120,
    val standardMillis: Int = 220,
    val slowMillis: Int = 380,
    val pressScale: Float = 0.96f,
)

@Immutable
data class ExecutingTokens(
    val isDark: Boolean,
    val theme: String,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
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
    val elevation: ElevationTokens = ElevationTokens(),
    val fontScale: Float,
)

val LocalExecutingTokens = staticCompositionLocalOf {
    resolveExecutingTokens(UiSettings(), systemDark = true)
}

fun resolveExecutingTokens(
    settings: UiSettings,
    systemDark: Boolean,
): ExecutingTokens {
    // Only AMOLED, Paper and System exist. Anything else stored by an older build was a dark
    // theme, so it resolves to AMOLED rather than to a theme that no longer renders.
    val theme = UiTheme.normalize(settings.theme)
    val dark = when (theme) {
        UiTheme.PAPER_LEDGER -> false
        UiTheme.AUTO -> systemDark
        else -> true
    }
    val paper = !dark
    val background = if (paper) EvoTokens.PaperBackground else Color.Black
    val surface = if (paper) EvoTokens.PaperSurface else EvoTokens.AmoledSurface
    // The five accents are the identity on every theme; each one is only shifted as far as it
    // needs to clear 4.5:1 for text on this background (ACCESS-01).
    val savedAccent = Color(settings.accentArgb)
    val accent = if (paper) savedAccent.darkenedForContrast(background) else savedAccent
    val accentText = if (paper) accent else savedAccent.lightenedForContrast(background)
    val textPrimary = if (paper) EvoTokens.PaperText else Color(0xFFF4F7F5)
    val textSecondary = if (paper) EvoTokens.PaperTextSecondary else Color(0xFFB1BAB5)
    val textMuted = if (paper) EvoTokens.PaperTextSecondary else Color(0xFF929C96)
    val success = if (paper) Color(0xFF087A4B) else Color(0xFF63E6A7)
    val danger = if (paper) Color(0xFFB42318) else Color(0xFFFF8B8B)
    val warning = if (paper) Color(0xFF9A5B00) else Color(0xFFFFC766)
    return ExecutingTokens(
        isDark = dark,
        theme = theme,
        accent = accent,
        accentText = accentText,
        onAccent = onAccentTextFor(accent),
        background = background,
        surface = surface,
        card = if (paper) EvoTokens.PaperCard else EvoTokens.AmoledCard,
        cardElevated = if (paper) EvoTokens.PaperCardElevated else EvoTokens.AmoledCardElevated,
        hairline = if (paper) EvoTokens.PaperHairline else Color.White.copy(alpha = 0.11f),
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        success = success,
        danger = danger,
        warning = warning,
        info = accentText,
        aura = accentText,
        radii = RadiusTokens(small = 12.dp, medium = 16.dp, large = 16.dp),
        fontScale = Com.Evorez.executing.core.AppTextSize.clampScale(settings.fontScale),
    )
}

/** Preserve the chosen hue while making accent icons/text readable on dark surfaces. */
private fun Color.lightenedForContrast(background: Color): Color {
    var candidate = this
    repeat(48) {
        val first = candidate.luminance()
        val second = background.luminance()
        val ratio = (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
        if (ratio >= 4.5f) return candidate
        candidate = Color(
            red = candidate.red + (1f - candidate.red) * 0.08f,
            green = candidate.green + (1f - candidate.green) * 0.08f,
            blue = candidate.blue + (1f - candidate.blue) * 0.08f,
            alpha = candidate.alpha,
        )
    }
    return Color.White
}

/** Preserve the chosen hue while making accent icons/text readable on light surfaces. */
private fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

/** White or near-black, whichever reads better on [accent]. */
internal fun onAccentTextFor(accent: Color): Color {
    val darkText = Color(0xFF04110B)
    return if (contrastRatio(Color.White, accent) >= contrastRatio(darkText, accent)) {
        Color.White
    } else {
        darkText
    }
}

private fun Color.readableOn(background: Color): Color {
    var candidate = this
    repeat(24) {
        if (contrastRatio(candidate, background) >= 4.5f) return candidate
        candidate = Color(
            red = candidate.red + (1f - candidate.red) * 0.16f,
            green = candidate.green + (1f - candidate.green) * 0.16f,
            blue = candidate.blue + (1f - candidate.blue) * 0.16f,
            alpha = candidate.alpha,
        )
    }
    return Color.White
}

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
    val paper = !dark
    val evorez = dark
    return LedgerPalette(
        background = background,
        surface = surface,
        grid = hairline,
        ink = textPrimary,
        muted = textSecondary,
        done = success,
        missed = danger,
        pillText = textPrimary,
        pink = when {
            evorez -> EvoTokens.BlockPersonal
            paper -> EvoTokens.PaperBlockPersonal
            dark -> Color(0xFF3B2230)
            else -> Color(0xFFF2E2E9)
        },
        sky = when {
            evorez -> EvoTokens.BlockDeepWork
            paper -> EvoTokens.PaperBlockDeepWork
            dark -> Color(0xFF17324B)
            else -> Color(0xFFDCEAFA)
        },
        mint = when {
            evorez -> EvoTokens.BlockRoutine
            paper -> EvoTokens.PaperBlockRoutine
            dark -> Color(0xFF153828)
            else -> Color(0xFFDDF1E6)
        },
        lavender = when {
            evorez -> EvoTokens.BlockNight
            paper -> EvoTokens.PaperBlockNight
            dark -> Color(0xFF2E2546)
            else -> Color(0xFFEAE4F6)
        },
        peach = when {
            evorez -> EvoTokens.BlockBreak
            paper -> EvoTokens.PaperBlockBreak
            dark -> Color(0xFF3C2B20)
            else -> Color(0xFFF7E8DA)
        },
        cyan = when {
            evorez -> EvoTokens.BlockCreative
            paper -> EvoTokens.PaperBlockCreative
            dark -> Color(0xFF15383D)
            else -> Color(0xFFDDF0F3)
        },
        sleepBar = if (evorez || paper) accentText else if (dark) Color(0xFFB8A2FF) else Color(0xFF6850A5),
        targetLine = danger,
        now = success,
        spine = hairline,
    )
}
