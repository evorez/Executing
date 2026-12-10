package com.executing.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * EVOREZ DARK design tokens. This is the single source for the redesign palette;
 * the legacy Glass/Paper palettes remain available for users who already saved them.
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

    val NavBar = Color(0xFF101013)
    val CardRadius = 16.dp
    val ControlRadius = 12.dp
    val RingSweepMillis = 600
    val TabCrossfadeMillis = 150
}
