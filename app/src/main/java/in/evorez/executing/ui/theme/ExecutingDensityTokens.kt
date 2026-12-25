package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.CardDensity

data class ExecutingDensityTokens(
    val mode: CardDensity,
    val cardPadding: Dp,
    val cardCompactPadding: Dp,
    val listSpacing: Dp,
    val sectionSpacing: Dp,
    val horizontalMargin: Dp,
    val rowMinHeight: Dp,
    val iconTileSize: Dp,
    val secondaryIconSize: Dp
) {
    companion object {
        fun forDensity(density: CardDensity): ExecutingDensityTokens = when (density) {
            CardDensity.COMPACT -> ExecutingDensityTokens(
                mode = CardDensity.COMPACT,
                cardPadding = 16.dp,
                cardCompactPadding = 12.dp,
                listSpacing = 12.dp,
                sectionSpacing = 12.dp,
                horizontalMargin = 14.dp,
                rowMinHeight = 48.dp, // Preserves >= 48dp accessibility touch target
                iconTileSize = 36.dp,
                secondaryIconSize = 18.dp
            )
            CardDensity.COMFORTABLE -> ExecutingDensityTokens(
                mode = CardDensity.COMFORTABLE,
                cardPadding = 16.dp,
                cardCompactPadding = 12.dp,
                listSpacing = 12.dp,
                sectionSpacing = 16.dp,
                horizontalMargin = 16.dp,
                rowMinHeight = 52.dp,
                iconTileSize = 40.dp,
                secondaryIconSize = 20.dp
            )
            CardDensity.SPACIOUS -> ExecutingDensityTokens(
                mode = CardDensity.SPACIOUS,
                cardPadding = 20.dp,
                cardCompactPadding = 16.dp,
                listSpacing = 16.dp,
                sectionSpacing = 22.dp,
                horizontalMargin = 18.dp,
                rowMinHeight = 58.dp,
                iconTileSize = 44.dp,
                secondaryIconSize = 22.dp
            )
        }
    }
}

val LocalExecutingDensity = staticCompositionLocalOf {
    ExecutingDensityTokens.forDensity(CardDensity.COMFORTABLE)
}
