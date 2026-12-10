package com.executing.app.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.executing.app.ui.theme.EvoTokens

/**
 * L1/L4: the top bar is reserved by Scaffold and therefore needs no screen-level
 * top padding. Scroll containers add [EvoTokens.ScrollEndClearance] above the
 * already-reserved docked nav, giving an effective bottom clearance of nav
 * height + 16dp without drawing content underneath the dock.
 */
data class EvoChromeInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = EvoTokens.ScrollEndClearance,
)

val LocalEvoChromeInsets = staticCompositionLocalOf { EvoChromeInsets() }