package `in`.evorez.executing.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * iOS 18 design language — BASE APPEARANCE (CLASSIC) ONLY.
 *
 * Every colour, radius, type ramp and glass recipe the base (Basic) edition uses lives here so the
 * restyle has one source of truth. The other five special editions never read this file: they
 * keep their own owned screens and palettes (see docs/edition-design-matrix.md).
 *
 * Tokens follow the owner's reference sheet: light canvas #F8FAFC, pure #000000 Focus Studio, Royal
 * Violet #5B5CE5 / Electric Indigo #4F46E5 / Emerald #10B981 / Amber #F59E0B accents, ink #0F172A,
 * slate #64748B, 24–28dp squircles, and heavy frosted glass with 0.5dp white inner borders.
 */
@Immutable
data class Ios18Palette(
    val dark: Boolean,
    val canvas: Color,
    val ink: Color,
    val slate: Color,
    val slateSoft: Color,
    val violet: Color,
    val indigo: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val lavender: Color,
    val card: Color,
    val cardStroke: Color,
    val cardShadow: Color,
    val glassFill: Color,
    val glassStroke: Color,
    val glassHighlight: Color,
    val tabBarFill: Color,
    val tabInactive: Color,
    val trackFill: Color,
    val focusCanvas: Color,
    val focusCard: Color,
    val focusCardStroke: Color,
    val focusInk: Color,
    val focusSlate: Color,
    val cyan: Color,
    val positive: Color,
    val positiveSoft: Color
)

/** The base appearance's light canvas palette. */
val Ios18Light = Ios18Palette(
    dark = false,
    canvas = Color(0xFFF8FAFC),
    ink = Color(0xFF0F172A),
    slate = Color(0xFF64748B),
    slateSoft = Color(0xFF94A3B8),
    violet = Color(0xFF5B5CE5),
    indigo = Color(0xFF4F46E5),
    emerald = Color(0xFF10B981),
    emeraldSoft = Color(0xFFD1FAE5),
    amber = Color(0xFFF59E0B),
    amberSoft = Color(0xFFFEF3C7),
    lavender = Color(0xFFEEF2FF),
    card = Color(0xFFFFFFFF),
    cardStroke = Color(0x140F172A),
    cardShadow = Color(0x140F172A),
    glassFill = Color(0xB8FFFFFF),
    glassStroke = Color(0x660F172A),
    glassHighlight = Color(0xFFFFFFFF),
    tabBarFill = Color(0xCCFFFFFF),
    tabInactive = Color(0xFF64748B),
    trackFill = Color(0xFFE2E8F0),
    focusCanvas = Color(0xFF000000),
    focusCard = Color(0xFF0B0B0F),
    focusCardStroke = Color(0x330F172A),
    focusInk = Color(0xFFF8FAFC),
    focusSlate = Color(0xFF94A3B8),
    cyan = Color(0xFF22D3EE),
    positive = Color(0xFF10B981),
    positiveSoft = Color(0xFF064E3B)
)

/** The base appearance's dark canvas palette (AMOLED surface, still light-agnostic chrome). */
val Ios18Dark = Ios18Light.copy(
    dark = true,
    canvas = Color(0xFF000000),
    ink = Color(0xFFF8FAFC),
    slate = Color(0xFF94A3B8),
    slateSoft = Color(0xFF64748B),
    lavender = Color(0xFF1E1B4B),
    card = Color(0xFF0B0B0F),
    cardStroke = Color(0xFF26262E),
    cardShadow = Color(0x66000000),
    glassFill = Color(0x330B0B0F),
    glassStroke = Color(0x33FFFFFF),
    glassHighlight = Color(0x22FFFFFF),
    tabBarFill = Color(0xB80B0B0F),
    tabInactive = Color(0xFF94A3B8),
    trackFill = Color(0xFF1F1F27),
    focusCardStroke = Color(0xFF26262E),
    emeraldSoft = Color(0xFF064E3B),
    amberSoft = Color(0xFF451A03),
    positiveSoft = Color(0xFF064E3B)
)

/** Radii: 24–28dp squircles for cards, 32dp for the floating frosted tab bar, pill caps elsewhere. */
object Ios18Radii {
    val chip: Dp = 16.dp
    val card: Dp = 24.dp
    val cardLarge: Dp = 28.dp
    val tabBar: Dp = 32.dp
    val pill: Dp = 999.dp
    val sheet: Dp = 28.dp
}

/**
 * iOS type ramp. SF Pro Display for titles, SF Pro Text for body, SF Pro Rounded for numerals that
 * read as scores, SF Mono for the timer. The bundled Inter / IBM Plex Mono families stand in for
 * the Apple faces (Android ships neither), keeping the proportions, weights and tabular numerals.
 */
object Ios18Type {
    private val Display = ExecutingFonts.InterFamily
    private val Text = ExecutingFonts.InterFamily
    private val Rounded = ExecutingFonts.ManropeFamily
    private val Mono = ExecutingFonts.IbmPlexMonoFamily

    val largeTitle = TextStyle(
        fontFamily = Display, fontSize = 28.sp, lineHeight = 32.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp
    )
    val title = TextStyle(
        fontFamily = Display, fontSize = 20.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp
    )
    val cardTitle = TextStyle(
        fontFamily = Display, fontSize = 16.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp
    )
    val body = TextStyle(
        fontFamily = Text, fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    )
    val callout = TextStyle(
        fontFamily = Text, fontSize = 13.sp, lineHeight = 17.sp,
        fontWeight = FontWeight.Medium
    )
    val caption = TextStyle(
        fontFamily = Text, fontSize = 11.5.sp, lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp
    )
    val eyebrow = TextStyle(
        fontFamily = Text, fontSize = 11.sp, lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp
    )
    val score = TextStyle(
        fontFamily = Rounded, fontSize = 34.sp, lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp
    )
    val statValue = TextStyle(
        fontFamily = Rounded, fontSize = 18.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.Bold
    )
    val timer = TextStyle(
        fontFamily = Mono, fontSize = 52.sp, lineHeight = 56.sp,
        fontWeight = FontWeight.Medium, letterSpacing = (-1.5).sp
    )
    val pillLabel = TextStyle(
        fontFamily = Text, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold
    )
}

/**
 * Frosted glass recipes. Heavy blur, a translucent white fill and a 0.5dp inner border are what make
 * the base surface read as iOS 18 glass; `night` swaps the fill for a dark frosted panes recipe.
 */
object Ios18Glass {
    const val BLUR_RADIUS_DP = 28f
    const val STROKE_DP = 0.5f
    val cardShape = RoundedCornerShape(Ios18Radii.card)
    val largeShape = RoundedCornerShape(Ios18Radii.cardLarge)
    val tabBarShape = RoundedCornerShape(Ios18Radii.tabBar)
    val chipShape = RoundedCornerShape(Ios18Radii.chip)
    val pillShape = RoundedCornerShape(Ios18Radii.pill)
}

/** Provides the base appearance's palette to the CLASSIC screens. */
val LocalIos18Palette = staticCompositionLocalOf { Ios18Light }

/** Resolves the base appearance palette for the current surface mode. */
@Composable
fun ios18Palette(dark: Boolean): Ios18Palette = if (dark) Ios18Dark else Ios18Light

/** Convenience: the rounded numeral family, for scores and counters. */
fun ios18Rounded(): FontFamily = ExecutingFonts.ManropeFamily
