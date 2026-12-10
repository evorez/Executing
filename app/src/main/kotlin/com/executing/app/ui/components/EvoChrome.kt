package com.executing.app.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Space reserved inside each screen's scrollable content so the first item starts
 * below the floating header/pill, while later items can travel underneath them.
 */
data class EvoChromeInsets(
    val top: Dp = 72.dp,
    val bottom: Dp = 104.dp,
)

val LocalEvoChromeInsets = staticCompositionLocalOf { EvoChromeInsets() }
