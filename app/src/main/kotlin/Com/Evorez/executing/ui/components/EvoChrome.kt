package Com.Evorez.executing.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.ui.theme.EvoTokens

/**
 * L1/L4: the top bar is reserved by Scaffold and therefore needs no screen-level top
 * padding. The floating navigation overlays the page rather than reserving a band, so scroll
 * containers add [EvoTokens.ScrollEndClearance] at the end: content scrolls behind the glass,
 * and the last row can always be scrolled clear of it.
 */
data class EvoChromeInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = EvoTokens.ScrollEndClearance,
)

val LocalEvoChromeInsets = staticCompositionLocalOf { EvoChromeInsets() }