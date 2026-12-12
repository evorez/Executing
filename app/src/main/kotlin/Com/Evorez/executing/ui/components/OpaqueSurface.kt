package Com.Evorez.executing.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import Com.Evorez.executing.ui.theme.LocalExecutingTokens

/** The single clean, fully opaque surface treatment used by cards and controls. */
@Composable
fun Modifier.opaqueSurface(
    shape: Shape,
    elevated: Boolean = false,
): Modifier {
    val tokens = LocalExecutingTokens.current
    return this
        .background(if (elevated) tokens.cardElevated else tokens.card, shape)
        .border(tokens.elevation.hairline, tokens.hairline, shape)
}
