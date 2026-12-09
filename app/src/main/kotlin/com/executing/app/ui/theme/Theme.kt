package com.executing.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.executing.app.R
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

val PaperPalette = LedgerPalette(
    background = Color(0xFFFAF7F0),
    surface = Color(0xFFFFFDF8),
    grid = Color(0xFFD8D2C5),
    ink = Color(0xFF1B1B1E),
    muted = Color(0xFF6F6A61),
    done = Color(0xFF1E7E34),
    missed = Color(0xFFC92A2A),
    pillText = Color(0xFF1B1B1E),
    pink = Color(0xFFFFD6E0),
    sky = Color(0xFFCDE8FF),
    mint = Color(0xFFD9F2D0),
    lavender = Color(0xFFE4D7FF),
    peach = Color(0xFFFFE2C6),
    cyan = Color(0xFFCCF2F4),
    sleepBar = Color(0xFF7965C1),
    targetLine = Color(0xFFC92A2A),
    now = Color(0xFF1E7E34),
    spine = Color(0xFFC9BFAE),
)

/** Darkened pill bases with pale pastel text for at least 4.5:1 contrast. */
val MidnightPalette = LedgerPalette(
    background = Color(0xFF111315),
    surface = Color(0xFF191C20),
    grid = Color(0xFF2B3038),
    ink = Color(0xFFF1F3F5),
    muted = Color(0xFFB9C0C8),
    done = Color(0xFF7BE29B),
    missed = Color(0xFFFF8E8E),
    pillText = Color(0xFFF1F3F5),
    pink = Color(0xFF5B2638),
    sky = Color(0xFF173A5A),
    mint = Color(0xFF234B2A),
    lavender = Color(0xFF382C5C),
    peach = Color(0xFF5A3621),
    cyan = Color(0xFF17474A),
    sleepBar = Color(0xFFA996F4),
    targetLine = Color(0xFFFF8E8E),
    now = Color(0xFF7BE29B),
    spine = Color(0xFF3B424C),
)

val LocalLedgerPalette = staticCompositionLocalOf { PaperPalette }

private val Handwriting = FontFamily(Font(R.font.patrick_hand, FontWeight.Normal))
private val Script = FontFamily(Font(R.font.caveat_variable, FontWeight.Normal))
private val Inter = FontFamily(
    Font(R.font.inter_variable, FontWeight.Normal),
    Font(R.font.inter_variable, FontWeight.Medium),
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

val LedgerTypography = Typography(
    displaySmall = TextStyle(fontFamily = Script, fontWeight = FontWeight.Bold, fontSize = 36.sp),
    headlineSmall = TextStyle(fontFamily = Handwriting, fontWeight = FontWeight.Normal, fontSize = 27.sp),
    titleLarge = TextStyle(fontFamily = Handwriting, fontWeight = FontWeight.Normal, fontSize = 23.sp),
    titleMedium = TextStyle(fontFamily = Handwriting, fontWeight = FontWeight.Normal, fontSize = 19.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Normal, fontSize = 10.sp),
)

@Composable
fun ExecutingTheme(
    themeMode: String = ThemeMode.PAPER,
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
            onPrimary = Color(0xFF0B1F10),
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFF23272D),
            onSurfaceVariant = palette.muted,
            outline = palette.grid,
            error = palette.missed,
            onError = Color(0xFF2A0B0B),
        )
    } else {
        lightColorScheme(
            primary = palette.done,
            onPrimary = Color.White,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFFF1ECDF),
            onSurfaceVariant = palette.muted,
            outline = palette.grid,
            error = palette.missed,
            onError = Color.White,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalLedgerPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = LedgerTypography,
            content = content,
        )
    }
}
