package `in`.evorez.executing.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Independent navigation containers for the eligible editions.
 *
 * The shared Liquid Glass engine ([EditionSlidingNavBar] → `SharedLiquidGlassPillEngine`) stays exactly
 * as it is: the two frozen editions keep calling it from their own files, and nothing here is
 * reachable from either of them. These editions stop sharing one container and get four
 * different ones:
 *
 *  CLASSIC — a flat bottom-docked bar with a sliding hairline underline and no chrome at all.
 *  VERTEX  — a segmented instrument panel: square cells, hairline dividers, a filled active cell
 *            and a solid indicator bar sitting on its top edge.
 *  NEON    — a floating capsule with a glow halo, an expanding active tab (it grows wider to make
 *            room for its label) and a hard accent rim.
 *  AURA    — no container: a hairline rule, floating icons, and a small accent dot under the active
 *            item with a letterspaced label that only the active item shows.
 *
 * They differ in container shape, edge treatment, indicator geometry, label behaviour, density and
 * colour strategy — not in accent colour. That is what survives a greyscale screenshot.
 *
 * The parameter list mirrors [EditionSlidingNavBar] on purpose, so wiring an edition over is a
 * one-word change at its call site and the diff stays reviewable.
 */
/**
 * The single floating liquid-glass navigation bar for the eligible editions.
 *
 * Geometry, motion, drag handling, settling and accessibility come from
 * [FloatingGlassNavBar]; the edition contributes only its own ink and tint
 * ([EditionFloatingNavBar]). Every eligible edition mounts this one composable, so they cannot
 * drift apart in behaviour, only in surface treatment.
 */
@Composable
fun EngineNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dockedFullWidth: Boolean = false,
    hostedInExternalPill: Boolean = false,
    showLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    iconSize: Dp = 22.dp,
    labelFontSize: TextUnit = 11.5.sp,
    tabDescriptions: List<String> = emptyList(),
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val surface = editionNavSurface(ExecutingTheme.settings.appEdition)
    Box(
        modifier = modifier.then(
            when {
                hostedInExternalPill -> Modifier.fillMaxSize()
                dockedFullWidth -> Modifier.fillMaxWidth()
                else -> Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(
                        start = EditionNavbarLayout.HorizontalMarginDp,
                        end = EditionNavbarLayout.HorizontalMarginDp,
                        bottom = EditionNavbarLayout.PillBottomMarginDp
                    )
            }
        )
    ) {
        FloatingGlassNavBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelectIndex = onSelectIndex,
            surface = surface,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hostedInExternalPill) Modifier.fillMaxSize() else Modifier.height(surface.barHeight)),
            iconSize = iconSize,
            labelFontSize = labelFontSize,
            showNavLabels = showLabels,
            tabDescriptions = tabDescriptions,
            onInteractionChanged = onInteractionChanged
        )
    }
}

@Composable
fun EditionChromeNavBar(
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
    val edition = ExecutingTheme.settings.appEdition
    when (edition) {
        AppEdition.VERTEX -> EngineNavBar(
            items, selectedIndex, onSelectIndex, containerColor, containerBorderColor,
            activeContentColor, inactiveContentColor, modifier, horizontalMargin, navHeight,
            iconSize, showLabels, hostedInExternalPill, dockedFullWidth
        )
        AppEdition.NEON -> EngineNavBar(
            items, selectedIndex, onSelectIndex, containerColor, containerBorderColor,
            activeContentColor, inactiveContentColor, modifier, horizontalMargin, navHeight,
            iconSize, labelFontSize, showLabels, hostedInExternalPill, dockedFullWidth
        )
        AppEdition.AURA -> EngineNavBar(
            items, selectedIndex, onSelectIndex, containerBorderColor,
            activeContentColor, inactiveContentColor, modifier, horizontalMargin, navHeight,
            iconSize, showLabels, hostedInExternalPill, dockedFullWidth
        )
        AppEdition.CLASSIC -> EngineNavBar(
            items, selectedIndex, onSelectIndex, containerColor, containerBorderColor,
            activeContentColor, inactiveContentColor, modifier, horizontalMargin, navHeight,
            iconSize, showLabels, hostedInExternalPill, dockedFullWidth
        )
        // Any edition that is not one of the four redesign targets keeps the untouched Liquid Glass
        // engine. This is not a placeholder for the protected editions — they never reach this
        // composable, their own files call that engine directly — it is the safe default for an
        // edition this file was not asked to redesign.
        else -> EditionSlidingNavBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelectIndex = onSelectIndex,
            containerColor = containerColor,
            containerBorderColor = containerBorderColor,
            lensFillBrush = lensFillBrush,
            activeContentColor = activeContentColor,
            inactiveContentColor = inactiveContentColor,
            modifier = modifier,
            containerCornerRadius = containerCornerRadius,
            lensCornerRadius = lensCornerRadius,
            horizontalMargin = horizontalMargin,
            navHeight = navHeight,
            shadowElevation = shadowElevation,
            iconSize = iconSize,
            labelFontSize = labelFontSize,
            dockedFullWidth = dockedFullWidth,
            hostedInExternalPill = hostedInExternalPill,
            showLabels = showLabels,
            onInteractionChanged = onInteractionChanged
        )
    }
}

/** Docks a bar the way the rest of the app expects: full width, safe from the gesture pill. */
@Composable
private fun Modifier.navDock(
    hostedInExternalPill: Boolean,
    dockedFullWidth: Boolean,
    horizontalMargin: Dp
): Modifier = when {
    hostedInExternalPill -> this.fillMaxSize()
    dockedFullWidth -> this.fillMaxWidth()
    else -> this
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(start = horizontalMargin, end = horizontalMargin, bottom = 8.dp)
}

@Composable
private fun ClassicUnderlineNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    containerColor: Color,
    containerBorderColor: Color,
    activeContentColor: Color,
    inactiveContentColor: Color,
    modifier: Modifier,
    horizontalMargin: Dp,
    navHeight: Dp,
    iconSize: Dp,
    showLabels: Boolean,
    hostedInExternalPill: Boolean,
    dockedFullWidth: Boolean
) {
    // Flat, edge-to-edge, no radius, no shadow, no blur. The only chrome is one hairline on top.
    Column(
        modifier = modifier
            .navDock(hostedInExternalPill, dockedFullWidth = true, horizontalMargin = 0.dp)
            .background(if (hostedInExternalPill) Color.Transparent else containerColor)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (hostedInExternalPill) Color.Transparent else containerBorderColor.copy(alpha = 0.55f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(navHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(
                    if (selected) activeContentColor else inactiveContentColor,
                    label = "classicNavTint"
                )
                val underline by animateDpAsState(
                    if (selected) 2.dp else 0.dp,
                    label = "classicNavUnderline"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectIndex(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(iconSize)
                    )
                    if (showLabels) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = tint
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(18.dp)
                            .height(underline)
                            .background(activeContentColor, RoundedCornerShape(1.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun VertexSegmentedNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    containerColor: Color,
    containerBorderColor: Color,
    activeContentColor: Color,
    inactiveContentColor: Color,
    modifier: Modifier,
    horizontalMargin: Dp,
    navHeight: Dp,
    iconSize: Dp,
    showLabels: Boolean,
    hostedInExternalPill: Boolean,
    dockedFullWidth: Boolean
) {
    // An instrument panel, not a pill: square corners, cells divided by hairlines, the active cell
    // filled and marked by a solid bar on its top edge.
    Surface(
        modifier = modifier.navDock(hostedInExternalPill, dockedFullWidth = true, horizontalMargin = 0.dp),
        shape = RoundedCornerShape(0.dp),
        color = if (hostedInExternalPill) Color.Transparent else containerColor,
        shadowElevation = 0.dp,
        border = if (hostedInExternalPill || containerBorderColor == Color.Transparent) {
            null
        } else {
            BorderStroke(1.dp, containerBorderColor)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(navHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(
                    if (selected) activeContentColor else inactiveContentColor,
                    label = "vertexNavTint"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectIndex(index) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(activeContentColor.copy(alpha = 0.08f))
                        )
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(activeContentColor)
                        )
                    }
                    if (index > 0) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(1.dp)
                                .fillMaxHeight(0.52f)
                                .background(containerBorderColor.copy(alpha = 0.7f))
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(iconSize)
                        )
                        if (showLabels) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = item.label.uppercase(),
                                fontSize = 9.sp,
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.Medium,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonCapsuleNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    containerColor: Color,
    containerBorderColor: Color,
    activeContentColor: Color,
    inactiveContentColor: Color,
    modifier: Modifier,
    horizontalMargin: Dp,
    navHeight: Dp,
    iconSize: Dp,
    labelFontSize: TextUnit,
    showLabels: Boolean,
    hostedInExternalPill: Boolean,
    dockedFullWidth: Boolean
) {
    // Floating capsule with a halo. The active tab physically grows to make room for its label —
    // the geometry, not just the colour, tells you where you are.
    val halo = activeContentColor.copy(alpha = 0.20f)
    Box(
        modifier = modifier.navDock(hostedInExternalPill, dockedFullWidth, horizontalMargin),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (hostedInExternalPill) Color.Transparent else halo,
            modifier = Modifier
                .fillMaxWidth()
                .height(navHeight + 8.dp)
        ) {}
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (hostedInExternalPill) Color.Transparent else containerColor,
            border = BorderStroke(1.5.dp, activeContentColor.copy(alpha = 0.55f)),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(
                        if (selected) activeContentColor else inactiveContentColor,
                        label = "neonNavTint"
                    )
                    val weight by animateFloatAsState(
                        if (selected && showLabels) 1.55f else 1f,
                        label = "neonNavWeight"
                    )
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .clickable { onSelectIndex(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .background(activeContentColor.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.selectedIcon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(iconSize)
                                )
                                if (showLabels) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        fontSize = labelFontSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tint
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraRuleNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    containerBorderColor: Color,
    activeContentColor: Color,
    inactiveContentColor: Color,
    modifier: Modifier,
    horizontalMargin: Dp,
    navHeight: Dp,
    iconSize: Dp,
    showLabels: Boolean,
    hostedInExternalPill: Boolean,
    dockedFullWidth: Boolean
) {
    // No container at all. A hairline rule, icons floating on the content's own surface, and a dot
    // under the active item. The label belongs to the active item only — an editorial choice, and
    // the single most recognisable difference in greyscale.
    Column(
        modifier = modifier
            .navDock(hostedInExternalPill, dockedFullWidth, horizontalMargin)
            .padding(horizontal = if (hostedInExternalPill) 0.dp else horizontalMargin)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(containerBorderColor.copy(alpha = 0.45f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .height(navHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(
                    if (selected) activeContentColor else inactiveContentColor,
                    label = "auraNavTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectIndex(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .size(if (selected) 4.dp else 0.dp)
                            .background(activeContentColor, CircleShape)
                    )
                    if (selected && showLabels) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = item.label.uppercase(),
                            fontSize = 9.sp,
                            letterSpacing = 1.6.sp,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
