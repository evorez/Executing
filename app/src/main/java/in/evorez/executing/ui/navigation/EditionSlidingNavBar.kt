package `in`.evorez.executing.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingTheme

data class EditionNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector = selectedIcon
)

/**
 * Special Edition wrapper around [SharedLiquidGlassPillEngine].
 * All 8 Special Editions and Basic Appearance share the exact same restored original
 * Liquid Glass navigation engine while preserving each edition's accent palette,
 * subtle lens glaze, and active/inactive content colors.
 */
@Composable
fun EditionSlidingNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    containerColor: Color,
    containerBorderColor: Color,
    lensFillBrush: Brush,
    activeContentColor: Color,
    inactiveContentColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") lensBorderBrush: Brush? = null,
    @Suppress("UNUSED_PARAMETER") lensBorderWidth: Dp = 1.dp,
    containerCornerRadius: Dp = 28.dp,
    lensCornerRadius: Dp = 999.dp,
    horizontalMargin: Dp = EditionNavbarLayout.HorizontalMarginDp,
    @Suppress("UNUSED_PARAMETER") verticalMargin: Dp = EditionNavbarLayout.PillBottomMarginDp,
    navHeight: Dp = 64.dp,
    shadowElevation: Dp = 10.dp,
    iconSize: Dp = 22.dp,
    labelFontSize: TextUnit = 11.5.sp,
    dockedFullWidth: Boolean = false,
    hostedInExternalPill: Boolean = false,
    showLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    if (items.isEmpty()) return

    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved

    val barShape = when {
        hostedInExternalPill -> RoundedCornerShape(999.dp)
        dockedFullWidth -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(containerCornerRadius)
    }

    val outerModifier = when {
        hostedInExternalPill -> modifier.fillMaxSize()
        dockedFullWidth -> modifier.fillMaxWidth()
        else -> modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = horizontalMargin,
                end = horizontalMargin,
                bottom = EditionNavbarLayout.PillBottomMarginDp
            )
    }

    val contentModifier = Modifier
        .fillMaxWidth()
        .let { m -> if (hostedInExternalPill) m.fillMaxHeight() else m.height(navHeight) }
        .let { m ->
            if (!hostedInExternalPill && dockedFullWidth) m.windowInsetsPadding(WindowInsets.navigationBars) else m
        }

    Box(modifier = outerModifier) {
        Surface(
            modifier = if (hostedInExternalPill) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            shape = barShape,
            color = if (hostedInExternalPill) Color.Transparent else containerColor,
            shadowElevation = if (hostedInExternalPill || resolved.liteMode) 0.dp else shadowElevation,
            border = if (hostedInExternalPill || containerBorderColor == Color.Transparent) {
                null
            } else {
                BorderStroke(1.dp, containerBorderColor)
            }
        ) {
            SharedLiquidGlassPillEngine(
                items = items,
                selectedIndex = selectedIndex,
                onSelectIndex = onSelectIndex,
                accentColor = colors.accent,
                activeContentColor = activeContentColor,
                inactiveContentColor = inactiveContentColor,
                liteLensFillColor = Color.Transparent,
                liteLensBorderColor = colors.accent.copy(alpha = 0.68f),
                editionLensTintBrush = lensFillBrush,
                lensCornerRadius = lensCornerRadius,
                iconSize = iconSize,
                labelFontSize = labelFontSize,
                showLabels = showLabels,
                onInteractionChanged = onInteractionChanged,
                modifier = contentModifier
            )
        }
    }
}
