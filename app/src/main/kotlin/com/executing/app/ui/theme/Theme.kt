package com.executing.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.executing.app.R
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.ThemeMode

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

/** Warm neutral paper, restrained accents and crisp ink for a professional ledger. */
val PaperPalette = LedgerPalette(
    background = Color(0xFFF5F5F1),
    surface = Color(0xFFFFFFFF),
    grid = Color(0xFFE2E4E0),
    ink = Color(0xFF171A1F),
    muted = Color(0xFF626B75),
    done = Color(0xFF18794E),
    missed = Color(0xFFB42318),
    pillText = Color(0xFF1D2939),
    pink = Color(0xFFF1E5EA),
    sky = Color(0xFFE3ECF5),
    mint = Color(0xFFE2EEE6),
    lavender = Color(0xFFEAE6F3),
    peach = Color(0xFFF3E9DD),
    cyan = Color(0xFFE1EDEF),
    sleepBar = Color(0xFF69569B),
    targetLine = Color(0xFFB42318),
    now = Color(0xFF18794E),
    spine = Color(0xFFD8DAD5),
)

/** Deep neutral surfaces with the same restrained accent hierarchy. */
val MidnightPalette = LedgerPalette(
    background = Color(0xFF0E1116),
    surface = Color(0xFF171B21),
    grid = Color(0xFF2A3038),
    ink = Color(0xFFF2F4F7),
    muted = Color(0xFFAAB2BD),
    done = Color(0xFF6CE9A6),
    missed = Color(0xFFFDA29B),
    pillText = Color(0xFFF9FAFB),
    pink = Color(0xFF472533),
    sky = Color(0xFF1C3550),
    mint = Color(0xFF1D3D2B),
    lavender = Color(0xFF342A50),
    peach = Color(0xFF493223),
    cyan = Color(0xFF193C40),
    sleepBar = Color(0xFFB7A5F4),
    targetLine = Color(0xFFFDA29B),
    now = Color(0xFF6CE9A6),
    spine = Color(0xFF343B45),
)

val LocalLedgerPalette = staticCompositionLocalOf { PaperPalette }
val LocalAppFontFamily = staticCompositionLocalOf { Inter }

private val Handwriting = FontFamily(Font(R.font.patrick_hand, FontWeight.Normal))
private val Script = FontFamily(Font(R.font.caveat_variable, FontWeight.Normal))
private val Inter = FontFamily(
    Font(R.font.inter_variable, FontWeight.Normal),
    Font(R.font.inter_variable, FontWeight.Medium),
    Font(R.font.inter_variable, FontWeight.SemiBold),
    Font(R.font.inter_variable, FontWeight.Bold),
)
private val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_variable, FontWeight.Normal),
    Font(R.font.jetbrains_mono_variable, FontWeight.Medium),
    Font(R.font.jetbrains_mono_variable, FontWeight.Bold),
)

val HandwritingFont: FontFamily get() = Handwriting
val ScriptFont: FontFamily get() = Script
val BodyFont: FontFamily get() = Inter
val NumericFont: FontFamily get() = JetBrainsMono

private fun appFontFamily(fontStyle: String): FontFamily = when (fontStyle) {
    AppFontStyle.SYSTEM -> FontFamily.Default
    AppFontStyle.SERIF -> FontFamily.Serif
    AppFontStyle.NOTEBOOK -> Handwriting
    AppFontStyle.SCRIPT -> Script
    else -> Inter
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

private fun buildTypography(family: FontFamily, factor: Float): Typography {
    val base = Typography(
        displaySmall = style(family, FontWeight.Bold, 36, 42),
        headlineMedium = style(family, FontWeight.SemiBold, 28, 34),
        headlineSmall = style(family, FontWeight.SemiBold, 24, 30),
        titleLarge = style(family, FontWeight.SemiBold, 20, 26),
        titleMedium = style(family, FontWeight.SemiBold, 16, 22),
        titleSmall = style(family, FontWeight.Medium, 14, 20),
        bodyLarge = style(family, FontWeight.Normal, 16, 24),
        bodyMedium = style(family, FontWeight.Normal, 14, 21),
        bodySmall = style(family, FontWeight.Normal, 12, 18),
        labelLarge = style(family, FontWeight.Medium, 14, 20),
        labelMedium = style(family, FontWeight.Medium, 12, 16),
        labelSmall = style(family, FontWeight.Medium, 11, 16),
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

val LedgerTypography = buildTypography(Inter, 1f)

@Composable
fun ExecutingTheme(
    themeMode: String = ThemeMode.PAPER,
    fontStyle: String = AppFontStyle.MODERN,
    textSize: String = AppTextSize.DEFAULT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.MIDNIGHT -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        else -> false
    }
    val palette = if (dark) MidnightPalette else PaperPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.done,
            onPrimary = Color(0xFF06281A),
            secondary = palette.sleepBar,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFF22272E),
            onSurfaceVariant = palette.muted,
            outline = palette.grid,
            outlineVariant = palette.grid,
            error = palette.missed,
            onError = Color(0xFF3A0B07),
            surfaceTint = Color.Transparent,
        )
    } else {
        lightColorScheme(
            primary = palette.done,
            onPrimary = Color.White,
            secondary = palette.sleepBar,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFFEFF1ED),
            onSurfaceVariant = palette.muted,
            outline = palette.grid,
            outlineVariant = palette.grid,
            error = palette.missed,
            onError = Color.White,
            surfaceTint = Color.Transparent,
        )
    }
    val family = appFontFamily(fontStyle)
    val typography = remember(fontStyle, textSize) {
        buildTypography(family, AppTextSize.factor(textSize))
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLedgerPalette provides palette,
        LocalAppFontFamily provides family,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content,
        )
    }
}
