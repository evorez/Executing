package com.executing.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.executing.app.R
import androidx.core.view.WindowCompat
import android.app.Activity
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.ThemeMode
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.motion.LocalGlassIntensity
import com.executing.app.ui.motion.LocalHighRefreshRate
import com.executing.app.ui.motion.LocalNavHaptics
import com.executing.app.ui.motion.LocalReduceMotion

data class LedgerPalette(
    val background: Color,
    val surface: Color,
    val grid: Color,
    val ink: Color,
    val muted: Color,
    val done: Color,
    val missed: Color,
    val pillText: Color,
    val pink: Color,
    val sky: Color,
    val mint: Color,
    val lavender: Color,
    val peach: Color,
    val cyan: Color,
    val sleepBar: Color,
    val targetLine: Color,
    val now: Color,
    val spine: Color,
)

/** Legacy palette references retained for compatibility with older helpers/tests. */
val PaperPalette = LedgerPalette(
    background = Color(0xFFF2F5F3), surface = Color(0xFFFFFFFF), grid = Color(0x17000000),
    ink = Color(0xFF121715), muted = Color(0xFF4F5B55), done = Color(0xFF087A4B),
    missed = Color(0xFFB42318), pillText = Color(0xFF121715), pink = Color(0xFFF2E2E9),
    sky = Color(0xFFDCEAFA), mint = Color(0xFFDDF1E6), lavender = Color(0xFFEAE4F6),
    peach = Color(0xFFF7E8DA), cyan = Color(0xFFDDF0F3), sleepBar = Color(0xFF6850A5),
    targetLine = Color(0xFFB42318), now = Color(0xFF087A4B), spine = Color(0x17000000),
)

val MidnightPalette = LedgerPalette(
    background = Color(0xFF05070A), surface = Color(0xFF0B1016), grid = Color(0x1CFFFFFF),
    ink = Color(0xFFF4F7F5), muted = Color(0xFFB1BAB5), done = Color(0xFF63E6A7),
    missed = Color(0xFFFF8B8B), pillText = Color(0xFFF4F7F5), pink = Color(0xFF3B2230),
    sky = Color(0xFF17324B), mint = Color(0xFF153828), lavender = Color(0xFF2E2546),
    peach = Color(0xFF3C2B20), cyan = Color(0xFF15383D), sleepBar = Color(0xFFB8A2FF),
    targetLine = Color(0xFFFF8B8B), now = Color(0xFF63E6A7), spine = Color(0x1CFFFFFF),
)

val LocalLedgerPalette = staticCompositionLocalOf { MidnightPalette }
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily> { Inter }
val LocalDisplayFontFamily = staticCompositionLocalOf<FontFamily> { SpaceGrotesk }

private val Inter = FontFamily(
    Font(R.font.inter_variable, FontWeight.Normal),
    Font(R.font.inter_variable, FontWeight.Medium),
    Font(R.font.inter_variable, FontWeight.SemiBold),
    Font(R.font.inter_variable, FontWeight.Bold),
)
private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_variable, FontWeight.Normal),
    Font(R.font.space_grotesk_variable, FontWeight.Medium),
    Font(R.font.space_grotesk_variable, FontWeight.SemiBold),
    Font(R.font.space_grotesk_variable, FontWeight.Bold),
)
// FONT-01: five shipped styles. Every family is bundled under the SIL Open Font License 1.1;
// licences live in assets/licenses and no font is fetched at runtime.
private val PatrickHand = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal),
)
private val SourceSerif = FontFamily(
    Font(R.font.source_serif4_variable, FontWeight.Normal),
    Font(R.font.source_serif4_variable, FontWeight.Medium),
    Font(R.font.source_serif4_variable, FontWeight.SemiBold),
    Font(R.font.source_serif4_variable, FontWeight.Bold),
)
private val IBMPlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
)
private val Manrope = FontFamily(
    Font(R.font.manrope_variable, FontWeight.Normal),
    Font(R.font.manrope_variable, FontWeight.Medium),
    Font(R.font.manrope_variable, FontWeight.SemiBold),
    Font(R.font.manrope_variable, FontWeight.Bold),
)

// Modern is the default: Space Grotesk carries headings and numbers, Inter carries body and labels.
val BodyFont: FontFamily get() = Inter
val DisplayFont: FontFamily get() = SpaceGrotesk
internal val DefaultNumericFont: FontFamily = SpaceGrotesk

/** Numbers follow the selected style's display family so stats stay part of the typography. */
val LocalNumericFontFamily = staticCompositionLocalOf<FontFamily> { DefaultNumericFont }

internal fun bodyFamily(fontStyle: String): FontFamily = when (AppFontStyle.normalize(fontStyle)) {
    AppFontStyle.TERMINAL -> IBMPlexMono
    AppFontStyle.NEO -> Manrope
    else -> Inter
}

internal fun displayFamily(fontStyle: String): FontFamily = when (AppFontStyle.normalize(fontStyle)) {
    AppFontStyle.NOTEBOOK -> PatrickHand
    AppFontStyle.EDITORIAL -> SourceSerif
    AppFontStyle.TERMINAL -> IBMPlexMono
    AppFontStyle.NEO -> Manrope
    else -> SpaceGrotesk
}

/** Handwritten numerals hurt stat legibility, so Notebook keeps Space Grotesk digits. */
internal fun numericFamily(fontStyle: String): FontFamily = when (AppFontStyle.normalize(fontStyle)) {
    AppFontStyle.EDITORIAL -> SourceSerif
    AppFontStyle.TERMINAL -> IBMPlexMono
    AppFontStyle.NEO -> Manrope
    else -> SpaceGrotesk
}

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int = size + 6,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

private fun TextStyle.scale(factor: Float): TextStyle = copy(
    fontSize = fontSize * factor,
    lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight,
)

private fun buildTypography(
    display: FontFamily,
    body: FontFamily,
    numeric: FontFamily,
    factor: Float,
): Typography {
    val base = Typography(
        // L6: geometric Display 28 Bold / Title 20 SemiBold / Section 16 SemiBold.
        displaySmall = style(display, FontWeight.Bold, EvoTokens.DisplaySize, EvoTokens.DisplayLineHeight),
        headlineMedium = style(numeric, FontWeight.Bold, EvoTokens.StatSize, EvoTokens.StatLineHeight),
        headlineSmall = style(display, FontWeight.Bold, EvoTokens.DisplaySize, EvoTokens.DisplayLineHeight),
        titleLarge = style(display, FontWeight.SemiBold, EvoTokens.TitleSize, EvoTokens.TitleLineHeight),
        titleMedium = style(display, FontWeight.SemiBold, EvoTokens.SectionSize, EvoTokens.SectionLineHeight),
        titleSmall = style(body, FontWeight.Medium, EvoTokens.BodySize, 20),
        // Inter-like Body 14 Regular / Caption 12.
        bodyLarge = style(body, FontWeight.Normal, EvoTokens.BodySize, EvoTokens.BodyLineHeight),
        bodyMedium = style(body, FontWeight.Normal, EvoTokens.BodySize, EvoTokens.BodyLineHeight),
        bodySmall = style(body, FontWeight.Normal, EvoTokens.CaptionSize, EvoTokens.CaptionLineHeight),
        labelLarge = style(body, FontWeight.SemiBold, EvoTokens.BodySize, 20),
        labelMedium = style(body, FontWeight.Medium, EvoTokens.CaptionSize, EvoTokens.CaptionLineHeight),
        labelSmall = style(body, FontWeight.Medium, EvoTokens.CaptionSize, EvoTokens.CaptionLineHeight),
    )
    if (factor == 1f) return base
    return base.copy(
        displaySmall = base.displaySmall.scale(factor),
        headlineMedium = base.headlineMedium.scale(factor),
        headlineSmall = base.headlineSmall.scale(factor),
        titleLarge = base.titleLarge.scale(factor),
        titleMedium = base.titleMedium.scale(factor),
        titleSmall = base.titleSmall.scale(factor),
        bodyLarge = base.bodyLarge.scale(factor),
        bodyMedium = base.bodyMedium.scale(factor),
        bodySmall = base.bodySmall.scale(factor),
        labelLarge = base.labelLarge.scale(factor),
        labelMedium = base.labelMedium.scale(factor),
        labelSmall = base.labelSmall.scale(factor),
    )
}

val LedgerTypography = buildTypography(SpaceGrotesk, Inter, DefaultNumericFont, 1f)

@Composable
fun ExecutingTheme(
    uiSettings: UiSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val tokens = remember(uiSettings, systemDark) {
        resolveExecutingTokens(uiSettings, systemDark)
    }
    val palette = remember(tokens) { tokens.toLedgerPalette() }
    val scheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surface,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.hairline,
            outlineVariant = tokens.hairline,
            error = tokens.danger,
            onError = tokens.background,
            surfaceTint = Color.Transparent,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surface,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.hairline,
            outlineVariant = tokens.hairline,
            error = tokens.danger,
            onError = Color.White,
            surfaceTint = Color.Transparent,
        )
    }
    val body = bodyFamily(uiSettings.fontFamily)
    val display = displayFamily(uiSettings.fontFamily)
    val numeric = numericFamily(uiSettings.fontFamily)
    val typography = remember(uiSettings.fontFamily, uiSettings.fontScale) {
        buildTypography(display, body, numeric, AppTextSize.clampScale(uiSettings.fontScale))
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLedgerPalette provides palette,
        LocalExecutingTokens provides tokens,
        LocalAppFontFamily provides body,
        LocalDisplayFontFamily provides display,
        LocalNumericFontFamily provides numeric,
        LocalReduceMotion provides uiSettings.reduceMotion,
        LocalHighRefreshRate provides uiSettings.highRefreshRate,
        LocalGlassIntensity provides uiSettings.glassIntensity,
        LocalNavHaptics provides uiSettings.navHaptics,
    ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !tokens.isDark
                        isAppearanceLightNavigationBars = !tokens.isDark
                    }
                }
            }
        }
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Backward-compatible entry point used by older screens/tests. */
@Composable
fun ExecutingTheme(
    themeMode: String = ThemeMode.PAPER,
    fontStyle: String = AppFontStyle.MODERN,
    textSize: String = AppTextSize.DEFAULT,
    content: @Composable () -> Unit,
) {
    val theme = when (themeMode) {
        ThemeMode.MIDNIGHT -> UiTheme.MIDNIGHT
        ThemeMode.SYSTEM -> UiTheme.AUTO
        else -> UiTheme.LIGHT
    }
    ExecutingTheme(
        uiSettings = UiSettings(
            theme = theme,
            fontFamily = fontStyle,
            fontScale = when (textSize) {
                AppTextSize.COMPACT -> 0.92f
                AppTextSize.LARGE -> 1.10f
                else -> 1.0f
            },
        ),
        content = content,
    )
}
