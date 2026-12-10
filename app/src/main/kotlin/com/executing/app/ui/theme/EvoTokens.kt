package com.executing.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * EVOREZ DARK design tokens. This is the single source for the redesign palette,
 * geometry and spacing scale. Screens must consume these values rather than
 * introducing local colours, radii, or one-off spacing.
 */
object EvoTokens {
    val Background = Color(0xFF0B0B0D)
    val Surface = Color(0xFF141417)
    val Card = Color(0xFF17171A)
    val CardElevated = Color(0xFF1C1C20)
    val Hairline = Color(0xFF2A2A2E)

    val TextPrimary = Color(0xFFF2F2F4)
    val TextSecondary = Color(0xFFA0A0A8)

    val AccentFill = Color(0xFFE5252A)
    val AccentText = Color(0xFFFF4B4B)
    val Success = Color(0xFF2ECC71)
    val Miss = Color(0xFFFF4D4D)

    // Neutral semantic/category colours: red remains the only accent.
    val BlockRoutine = Color(0xFF76767C)
    val BlockPersonal = Color(0xFF85786C)
    val BlockDeepWork = Color(0xFF6B6B73)
    val BlockBreak = Color(0xFF896F63)
    val BlockCreative = Color(0xFF747474)
    val BlockNight = Color(0xFF77707D)
    val LegacyPersonalDark = Color(0xFF4A4224)
    val LegacyPersonalLight = Color(0xFFF1E3B8)

    // Ambient/glass neutrals (no cyan, teal or blue cast).
    val AmbientDarkSecondary = Color(0xFF2B2B33)
    val AmbientDarkTertiary = Color(0xFF242429)
    val AmbientLightSecondary = Color(0xFFE8E4DC)
    val AmbientLightTertiary = Color(0xFFF0ECE4)
    val AmbientNeutralGlow = Color(0xFF2B2B33)
    val GlassDarkTint = Color(0xFF16161C)

    // Glass lab specimens (diagnostic fixtures only).
    val SpecimenGreyLight = Color(0xFFF4F4F4)
    val SpecimenGreyDark = Color(0xFF101014)
    val SpecimenRed = Color(0xFFFF3B30)
    val SpecimenTeal = Color(0xFF00C7BE)
    val SpecimenYellow = Color(0xFFFFCC00)
    val SpecimenIndigo = Color(0xFF5E5CE6)
    val SpecimenGreen = Color(0xFF34C759)
    val SpecimenPink = Color(0xFFFF2D92)
    val SpecimenRowDark = Color(0xFF1C1C22)
    val SpecimenRowLight = Color(0xFFE8E8EC)
    val SpecimenTextDark = Color(0xFFF2F2F4)
    val SpecimenTextLight = Color(0xFF101014)

    val TopBar = Color(0xFF0B0B0D)
    val NavBar = Color(0xFF101013)

    // Paper Ledger light surfaces.
    val PaperBackground = Color(0xFFF7F3EA)
    val PaperSurface = Color(0xFFFFFDF8)
    val PaperCard = Color(0xFFFFFFFF)
    val PaperCardElevated = Color(0xFFF0EBE1)
    val PaperHairline = Color(0xFFD8D1C4)
    val PaperText = Color(0xFF171512)
    val PaperTextSecondary = Color(0xFF5C564D)
    val PaperBlockRoutine = Color(0xFFD8D4CC)
    val PaperBlockPersonal = Color(0xFFE2D5C4)
    val PaperBlockDeepWork = Color(0xFFD3D3CF)
    val PaperBlockBreak = Color(0xFFE7D2C2)
    val PaperBlockCreative = Color(0xFFD9D9D5)
    val PaperBlockNight = Color(0xFFD8D3DC)

    val CardRadius = 16.dp
    val ControlRadius = 12.dp
    val HeroRadius = 20.dp
    val PillRadius = 999.dp
    val SegmentedHeight = 44.dp
    val TopBarHeight = 56.dp
    val BottomNavHeight = 64.dp
    val FloatingNavReserve = 88.dp
    val HeroHeight = 180.dp
    val HomeHabitRowHeight = 56.dp
    val HabitRowHeight = 52.dp
    val ProgressRingDiameter = 96.dp
    val TopBarActionSize = 40.dp
    val TouchTarget = 48.dp
    val GridCellWidth = 48.dp
    val GridSummaryWidth = 48.dp
    val NavIndicatorHeight = 3.dp

    // Evorez dark glass gradient stops (opaque-equivalent neutral graphite).
    val GlassGradientTop = Color(0xFF28282E)
    val GlassGradientMiddle = Color(0xFF19191E)
    val GlassGradientBottom = Color(0xFF121216)

    // L5 spacing scale: 4 / 8 / 12 / 16 / 24 / 32.
    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space24 = 24.dp
    val Space32 = 32.dp
    val ScreenPadding: Dp = Space16
    val CardPadding: Dp = Space16
    val CardGap: Dp = Space12
    val SectionGap: Dp = Space24
    val ScrollEndClearance: Dp = Space16

    val DisplaySize = 28
    val DisplayLineHeight = 34
    val TitleSize = 20
    val TitleLineHeight = 26
    val SectionSize = 16
    val SectionLineHeight = 22
    val BodySize = 14
    val BodyLineHeight = 21
    val CaptionSize = 12
    val CaptionLineHeight = 16
    val StatSize = 32
    val StatLineHeight = 36

    val RingSweepMillis = 600
    val TabCrossfadeMillis = 150
    val MotionStandardForNav = 220
}
