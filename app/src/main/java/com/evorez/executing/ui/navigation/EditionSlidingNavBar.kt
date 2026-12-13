package com.evorez.executing.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

data class EditionNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector = selectedIcon
)

private class EditionNavGestureState(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = mutableFloatStateOf(initialPos)
    val dragStretch = mutableFloatStateOf(0f)
}

/**
 * Shared 1:1 finger-sliding navigation bar for all Special Editions.
 * Mirrors Classic's [ExecutingBottomNavBar] gesture physics ([NavPhysics]) while
 * preserving each edition's custom pill styling, lens brush, and active/inactive colors.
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
    lensBorderBrush: Brush? = null,
    lensBorderWidth: Dp = 1.dp,
    containerCornerRadius: Dp = 28.dp,
    lensCornerRadius: Dp = 20.dp,
    horizontalMargin: Dp = 14.dp,
    verticalMargin: Dp = 10.dp,
    navHeight: Dp = 62.dp,
    shadowElevation: Dp = 10.dp,
    iconSize: Dp = 20.dp,
    labelFontSize: TextUnit = 10.5.sp,
    dockedFullWidth: Boolean = false,
    hostedInExternalPill: Boolean = false,
    showLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    if (items.isEmpty()) return

    val settings = ExecutingTheme.settings
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val density = LocalDensity.current

    val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
    val settledPosition = remember { Animatable(clampedSelected.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    val releaseStretch = remember { Animatable(0f) }
    val gestureState = remember { EditionNavGestureState(clampedSelected.toFloat()) }

    val currentSelectedIndex by rememberUpdatedState(clampedSelected)
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val currentReducedMotion by rememberUpdatedState(reduceMotion)
    val currentItemCount by rememberUpdatedState(items.size)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)

    val springStiffness = when {
        reduceMotion -> Spring.StiffnessHigh
        settings.animationIntensity >= 1.1f -> 520f
        settings.animationIntensity <= 0.6f -> 320f
        else -> ExecutingMotion.SharedSpringStiffness
    }
    val springDamping = if (reduceMotion) 1.0f else ExecutingMotion.SharedSpringDamping

    LaunchedEffect(clampedSelected, reduceMotion) {
        if (!gestureState.isDragging) {
            if (reduceMotion) {
                settledPosition.snapTo(clampedSelected.toFloat())
            } else {
                settledPosition.animateTo(
                    targetValue = clampedSelected.toFloat(),
                    animationSpec = spring(dampingRatio = springDamping, stiffness = springStiffness)
                )
            }
        }
    }

    val visualPosProvider: () -> Float = {
        if (gestureState.isDragging) gestureState.dragPosition.floatValue else settledPosition.value
    }
    val expansionProvider: () -> Float = { lensExpansion.value }
    val stretchProvider: () -> Float = {
        if (gestureState.isDragging) gestureState.dragStretch.floatValue else releaseStretch.value
    }

    val innerPadPx = with(density) { 6.dp.toPx() }
    val vertPadPx = with(density) { 12.dp.toPx() }
    val expHeightPx = with(density) { 2.dp.toPx() }
    val lensRadiusPx = with(density) { lensCornerRadius.toPx() }
    val borderStroke = remember(density, lensBorderWidth) {
        Stroke(width = with(density) { lensBorderWidth.toPx() })
    }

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
            .padding(horizontal = horizontalMargin, vertical = verticalMargin)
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
            val contentAreaModifier = Modifier
                .fillMaxWidth()
                .let { m -> if (hostedInExternalPill) m.fillMaxHeight() else m.height(navHeight) }
                .let { m -> if (!hostedInExternalPill && dockedFullWidth) m.windowInsetsPadding(WindowInsets.navigationBars) else m }
                .pointerInput(items.size) {
                    val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                    val tabWidthPx = usableW / currentItemCount

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        currentOnInteractionChanged(true)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val startVisualPos = if (gestureState.isDragging) {
                            gestureState.dragPosition.floatValue
                        } else {
                            settledPosition.value
                        }
                        val lensCenterX = innerPadPx + tabWidthPx * (startVisualPos + 0.5f)
                        val downTab = (((down.position.x - innerPadPx) / tabWidthPx).toInt())
                            .coerceIn(0, currentItemCount - 1)
                        val startedOnLens = downTab == currentSelectedIndex ||
                            abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                        if (startedOnLens && !currentReducedMotion) {
                            scope.launch { lensExpansion.animateTo(1f, tween(90)) }
                        }

                        var totalDx = 0f
                        var dragged = false
                        var canceled = false
                        var localPos = startVisualPos
                        var smoothedStretch = 0f

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                break
                            }
                            if (change.isConsumed) {
                                canceled = true
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (!dragged && abs(totalDx) > touchSlop) {
                                dragged = true
                                localPos = settledPosition.value
                                gestureState.dragPosition.floatValue = localPos
                                gestureState.dragStretch.floatValue = 0f
                                gestureState.isDragging = true
                                if (!currentReducedMotion && lensExpansion.value < 0.8f) {
                                    scope.launch { lensExpansion.animateTo(1f, tween(90)) }
                                }
                            }

                            if (dragged) {
                                change.consume()
                                localPos = NavPhysics.applyDragDelta(
                                    currentPosition = localPos,
                                    deltaPx = delta.x,
                                    tabWidthPx = tabWidthPx,
                                    tabCount = currentItemCount
                                )
                                val targetStretch = if (currentReducedMotion) {
                                    0f
                                } else {
                                    (abs(delta.x) / 18f).coerceIn(0f, 0.18f)
                                }
                                smoothedStretch = smoothedStretch * 0.62f + targetStretch * 0.38f
                                gestureState.dragPosition.floatValue = localPos
                                gestureState.dragStretch.floatValue = smoothedStretch
                            }
                        }

                        val velocity = velocityTracker.calculateVelocity().x
                        val releaseStretchStart = smoothedStretch

                        if (canceled) {
                            scope.launch {
                                settledPosition.snapTo(localPos)
                                releaseStretch.snapTo(releaseStretchStart)
                                gestureState.isDragging = false
                                currentOnInteractionChanged(false)
                                launch { lensExpansion.animateTo(0f, tween(150)) }
                                launch {
                                    releaseStretch.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.72f, stiffness = 380f)
                                    )
                                }
                                settledPosition.animateTo(
                                    currentSelectedIndex.toFloat(),
                                    spring(dampingRatio = springDamping, stiffness = springStiffness)
                                )
                            }
                        } else if (dragged) {
                            val targetIdx = NavPhysics.resolveReleaseTargetTab(
                                currentPosition = localPos,
                                velocityPxPerSec = velocity,
                                tabWidthPx = tabWidthPx,
                                tabCount = currentItemCount
                            )
                            if (targetIdx != currentSelectedIndex) {
                                haptics.tabSettle()
                                currentOnSelectIndex(targetIdx)
                            }
                            scope.launch {
                                settledPosition.snapTo(localPos)
                                releaseStretch.snapTo(releaseStretchStart)
                                gestureState.isDragging = false
                                currentOnInteractionChanged(false)
                                launch { lensExpansion.animateTo(0f, tween(170)) }
                                launch {
                                    if (currentReducedMotion) {
                                        releaseStretch.snapTo(0f)
                                    } else {
                                        releaseStretch.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.68f, stiffness = 360f)
                                        )
                                    }
                                }
                                if (currentReducedMotion) {
                                    settledPosition.snapTo(targetIdx.toFloat())
                                } else {
                                    settledPosition.animateTo(
                                        targetValue = targetIdx.toFloat(),
                                        initialVelocity = (velocity / tabWidthPx).coerceIn(-8f, 8f),
                                        animationSpec = spring(
                                            dampingRatio = springDamping,
                                            stiffness = springStiffness
                                        )
                                    )
                                }
                            }
                        } else {
                            gestureState.isDragging = false
                            currentOnInteractionChanged(false)
                            val tappedIdx = (((down.position.x - innerPadPx) / tabWidthPx).toInt())
                                .coerceIn(0, currentItemCount - 1)
                            scope.launch {
                                lensExpansion.animateTo(0f, tween(140))
                                releaseStretch.snapTo(0f)
                            }
                            if (tappedIdx != currentSelectedIndex) {
                                haptics.tabSelect()
                                currentOnSelectIndex(tappedIdx)
                            }
                        }
                    }
                }
                .drawBehind {
                    val pos = visualPosProvider()
                    val exp = expansionProvider()
                    val stretch = stretchProvider()

                    val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                    val tabWidthPx = usableW / items.size

                    val lensWidthPx = (tabWidthPx * (0.92f + 0.05f * exp + stretch))
                        .coerceAtMost(usableW)
                    val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
                    val lensCenterY = size.height / 2f
                    val squashScale = (1f - stretch * 0.22f).coerceIn(0.88f, 1f)
                    val lensHeightPx = ((size.height - vertPadPx + expHeightPx * exp) * squashScale)
                        .coerceAtLeast(24f)

                    val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                        innerPadPx,
                        size.width - innerPadPx - lensWidthPx
                    )
                    val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(4f)
                    val effectiveLensRadiusPx = if (hostedInExternalPill) lensHeightPx / 2f else minOf(lensRadiusPx, lensHeightPx / 2f)
                    val cr = CornerRadius(effectiveLensRadiusPx, effectiveLensRadiusPx)
                    val topLeft = Offset(left, top)
                    val rectSize = Size(lensWidthPx, lensHeightPx)

                    drawRoundRect(
                        brush = lensFillBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    if (lensBorderBrush != null && !resolved.liteMode) {
                        drawRoundRect(
                            brush = lensBorderBrush,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = cr,
                            style = borderStroke
                        )
                    }
                }

            Box(modifier = contentAreaModifier) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == clampedSelected
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    selected = isSelected
                                    contentDescription = "${item.label} tab"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Inactive layer (fades out as lens slides over)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.graphicsLayer {
                                    val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
                                    val exp = expansionProvider()
                                    val sc = if (reduceMotion) 1f else (1f + 0.14f * prox + 0.04f * exp * prox)
                                    scaleX = sc
                                    scaleY = sc
                                    alpha = (1f - prox).coerceIn(0f, 1f)
                                }
                            ) {
                                Icon(
                                    imageVector = item.unselectedIcon,
                                    contentDescription = null,
                                    tint = inactiveContentColor,
                                    modifier = Modifier.size(iconSize)
                                )
                                if (showLabels) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = labelFontSize,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = inactiveContentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Active layer (morphs in smoothly as lens passes over)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.graphicsLayer {
                                    val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
                                    val exp = expansionProvider()
                                    val sc = if (reduceMotion) 1f else (1f + 0.14f * prox + 0.04f * exp * prox)
                                    scaleX = sc
                                    scaleY = sc
                                    alpha = prox.coerceIn(0f, 1f)
                                }
                            ) {
                                Icon(
                                    imageVector = item.selectedIcon,
                                    contentDescription = null,
                                    tint = activeContentColor,
                                    modifier = Modifier.size(iconSize)
                                )
                                if (showLabels) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = labelFontSize,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = activeContentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
