package `in`.evorez.executing.ui.navigation

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private tailrec fun findLiquidGlassHost(view: View?): LiquidGlassView? = when (view) {
    null -> null
    is LiquidGlassView -> view
    else -> findLiquidGlassHost(view.parent as? View)
}

internal fun SharedLiquidGlassPillEngine(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    accentColor: Color,
    activeContentColor: Color,
    inactiveContentColor: Color,
    liteLensFillColor: Color,
    liteLensBorderColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") editionLensTintBrush: Brush? = null,
    lensCornerRadius: Dp = 999.dp,
    iconSize: Dp = 22.dp,
    labelFontSize: TextUnit = 11.5.sp,
    showLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    if (items.isEmpty()) return

    val settings = ExecutingTheme.settings
    val resolved = ExecutingTheme.resolved
    val reduceMotion = resolved.reducedMotion
    val useLitePill = resolved.liteMode || !resolved.glassEnabled
    val isDark = resolved.isDark

    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val density = LocalDensity.current

    val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
    val settledPosition = remember { Animatable(clampedSelected.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    val releaseStretch = remember { Animatable(0f) }
    val releaseBend = remember { Animatable(0f) }
    val gestureState = remember { NavGestureState(clampedSelected.toFloat()) }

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
        if (useLitePill || reduceMotion) 0f
        else if (gestureState.isDragging) gestureState.dragStretch.floatValue else releaseStretch.value
    }
    val bendProvider: () -> Float = {
        if (useLitePill || reduceMotion) 0f
        else if (gestureState.isDragging) gestureState.dragBend.floatValue else releaseBend.value
    }

    // Thin, refined accent-colored optical lens outline + subtle Fresnel edge catchlights
    val ringStrokeBrush = remember(isDark, accentColor) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    accentColor.copy(alpha = 0.78f),
                    accentColor.copy(alpha = 0.56f),
                    accentColor.copy(alpha = 0.74f)
                )
            } else {
                listOf(
                    accentColor.copy(alpha = 0.72f),
                    accentColor.copy(alpha = 0.50f),
                    accentColor.copy(alpha = 0.68f)
                )
            }
        )
    }
    val specularBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.68f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.28f)
                )
            }
        )
    }

    val ringStrokeWidthPx = with(density) { 1.0.dp.toPx() }
    val specStrokeWidthPx = with(density) { 0.75.dp.toPx() }
    val liteBorderStroke = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
    val ringStroke = remember(ringStrokeWidthPx) { Stroke(width = ringStrokeWidthPx) }
    val specStroke = remember(specStrokeWidthPx) { Stroke(width = specStrokeWidthPx) }

    val innerPadPx = with(density) { 5.dp.toPx() }
    val vertPadPx = with(density) { 7.dp.toPx() }
    val expHeightPx = with(density) { 2.5.dp.toPx() }
    val maxLensRadiusPx = with(density) { lensCornerRadius.toPx() }

    val composeSkewMatrix = remember { Matrix() }
    val localView = LocalView.current
    val liquidGlassHost = remember(localView) { findLiquidGlassHost(localView) }
    val pillWidthPx = remember { mutableFloatStateOf(0f) }
    val pillHeightPx = remember { mutableFloatStateOf(0f) }

    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = labelFontSize,
        letterSpacing = 0.1.sp
    )

    fun computeBubbleLensState(totalW: Float, totalH: Float): BubbleLensState {
        if (useLitePill || totalW <= 2f || totalH <= 2f) {
            return BubbleLensState(active = false, reduceMotion = reduceMotion)
        }
        val pos = visualPosProvider()
        val exp = expansionProvider()
        val stretch = stretchProvider()
        val bend = bendProvider()

        val usableW = (totalW - innerPadPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = usableW / items.size

        val lensWidthPx = (tabWidthPx * (0.94f + 0.04f * exp + stretch))
            .coerceAtMost(usableW)
        val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
        val lensCenterY = totalH / 2f
        val squashScale = (1f - stretch * 0.26f).coerceIn(0.84f, 1f)
        val lensHeightPx = ((totalH - vertPadPx + expHeightPx * exp) * squashScale)
            .coerceAtLeast(24f)

        val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
            innerPadPx,
            totalW - innerPadPx - lensWidthPx
        )
        val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(3.5f)
        val radius = minOf(maxLensRadiusPx, lensHeightPx / 2f)
        val skewX = if (reduceMotion) 0f else (-bend * 0.45f).coerceIn(-0.11f, 0.11f)

        return BubbleLensState(
            active = true,
            centerX = left + lensWidthPx * 0.5f,
            centerY = top + lensHeightPx * 0.5f,
            halfWidth = lensWidthPx * 0.5f,
            halfHeight = lensHeightPx * 0.5f,
            cornerRadiusPx = radius,
            skewX = skewX,
            expansion = exp,
            stretch = stretch,
            velocityBend = bend,
            reduceMotion = reduceMotion
        )
    }

    val lastNotifiedCx = remember { mutableFloatStateOf(Float.NaN) }
    val lastNotifiedCy = remember { mutableFloatStateOf(Float.NaN) }
    val lastNotifiedHw = remember { mutableFloatStateOf(-1f) }
    val lastNotifiedHh = remember { mutableFloatStateOf(-1f) }
    val lastNotifiedSkew = remember { mutableFloatStateOf(0f) }
    val lastNotifiedExp = remember { mutableFloatStateOf(0f) }

    DisposableEffect(liquidGlassHost, items.size, useLitePill, reduceMotion) {
        liquidGlassHost?.setBubbleLensReader {
            computeBubbleLensState(pillWidthPx.floatValue, pillHeightPx.floatValue)
        }
        onDispose {
            liquidGlassHost?.setBubbleLensReader(null)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { sz ->
                pillWidthPx.floatValue = sz.width.toFloat()
                pillHeightPx.floatValue = sz.height.toFloat()
            }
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
                    var smoothedBend = 0f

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
                            gestureState.dragBend.floatValue = 0f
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
                                (abs(delta.x) / 15f).coerceIn(0f, 0.22f)
                            }
                            val targetBend = if (currentReducedMotion) {
                                0f
                            } else {
                                (delta.x / 16f).coerceIn(-0.22f, 0.22f)
                            }
                            smoothedStretch = smoothedStretch * 0.60f + targetStretch * 0.40f
                            smoothedBend = smoothedBend * 0.58f + targetBend * 0.42f

                            gestureState.dragPosition.floatValue = localPos
                            gestureState.dragStretch.floatValue = smoothedStretch
                            gestureState.dragBend.floatValue = smoothedBend
                        }
                    }

                    val velocity = velocityTracker.calculateVelocity().x
                    val releaseStretchStart = smoothedStretch
                    val releaseBendStart = smoothedBend

                    if (canceled) {
                        scope.launch {
                            settledPosition.snapTo(localPos)
                            releaseStretch.snapTo(releaseStretchStart)
                            releaseBend.snapTo(releaseBendStart)
                            gestureState.isDragging = false
                            currentOnInteractionChanged(false)
                            launch { lensExpansion.animateTo(0f, tween(150)) }
                            launch {
                                releaseStretch.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.64f, stiffness = 360f)
                                )
                            }
                            launch {
                                releaseBend.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.56f, stiffness = 360f)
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
                            releaseBend.snapTo(releaseBendStart)
                            gestureState.isDragging = false
                            currentOnInteractionChanged(false)
                            launch { lensExpansion.animateTo(0f, tween(170)) }
                            launch {
                                if (currentReducedMotion) {
                                    releaseStretch.snapTo(0f)
                                } else {
                                    releaseStretch.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.60f, stiffness = 350f)
                                    )
                                }
                            }
                            launch {
                                if (currentReducedMotion) {
                                    releaseBend.snapTo(0f)
                                } else {
                                    releaseBend.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.54f, stiffness = 360f)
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
                            releaseBend.snapTo(0f)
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
                val bend = bendProvider()

                val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                val tabWidthPx = usableW / items.size

                val lensWidthPx = (tabWidthPx * (0.94f + 0.04f * exp + stretch))
                    .coerceAtMost(usableW)
                val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
                val lensCenterY = size.height / 2f
                val squashScale = (1f - stretch * 0.26f).coerceIn(0.84f, 1f)
                val lensHeightPx = ((size.height - vertPadPx + expHeightPx * exp) * squashScale)
                    .coerceAtLeast(24f)

                val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                    innerPadPx,
                    size.width - innerPadPx - lensWidthPx
                )
                val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(3.5f)
                val radius = minOf(maxLensRadiusPx, lensHeightPx / 2f)
                val cr = CornerRadius(radius, radius)
                val topLeft = Offset(left, top)
                val rectSize = Size(lensWidthPx, lensHeightPx)

                if (useLitePill) {
                    // Clean Lite Mode active capsule (no outer glow, no optical bend, same position)
                    drawRoundRect(
                        color = liteLensFillColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = liteLensBorderColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = liteBorderStroke
                    )
                    return@drawBehind
                }

                val clampedCx = left + lensWidthPx * 0.5f
                val clampedCy = top + lensHeightPx * 0.5f
                val skewX = if (reduceMotion) 0f else (-bend * 0.45f).coerceIn(-0.11f, 0.11f)

                if (liquidGlassHost != null && (
                    lastNotifiedCx.floatValue.isNaN() ||
                        abs(clampedCx - lastNotifiedCx.floatValue) > 0.05f ||
                        abs(clampedCy - lastNotifiedCy.floatValue) > 0.05f ||
                        abs(lensWidthPx * 0.5f - lastNotifiedHw.floatValue) > 0.05f ||
                        abs(lensHeightPx * 0.5f - lastNotifiedHh.floatValue) > 0.05f ||
                        abs(skewX - lastNotifiedSkew.floatValue) > 0.001f ||
                        abs(exp - lastNotifiedExp.floatValue) > 0.002f
                    )
                ) {
                    lastNotifiedCx.floatValue = clampedCx
                    lastNotifiedCy.floatValue = clampedCy
                    lastNotifiedHw.floatValue = lensWidthPx * 0.5f
                    lastNotifiedHh.floatValue = lensHeightPx * 0.5f
                    lastNotifiedSkew.floatValue = skewX
                    lastNotifiedExp.floatValue = exp
                    liquidGlassHost.notifyBubbleLensChanged()
                }

                val drawLensLayers: () -> Unit = {
                    // Layer 4a: Subtle inner optical edge catchlight (optically neutral transparent interior)
                    val specRadius = (radius - 1f).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = specularBrush,
                        topLeft = Offset(left + 1f, top + 1f),
                        size = Size((lensWidthPx - 2f).coerceAtLeast(1f), (lensHeightPx - 2f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(specRadius, specRadius),
                        style = specStroke
                    )

                    // Layer 4b: Thin, refined accent-colored bubble outline
                    drawRoundRect(
                        brush = ringStrokeBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = ringStroke
                    )
                }

                if (abs(skewX) > 0.002f) {
                    composeSkewMatrix.reset()
                    composeSkewMatrix.values[Matrix.SkewX] = skewX
                    composeSkewMatrix.values[Matrix.TranslateX] = -skewX * clampedCy
                    withTransform({ transform(composeSkewMatrix) }) {
                        drawLensLayers()
                    }
                } else {
                    drawLensLayers()
                }
            }
    ) {
        // Layer 5: Undistorted, sharp, stationary navigation icons and labels at original 1.0x size
        Row(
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
                    // Inactive layer (crossfades cleanly without scaling or optical distortion)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer {
                            val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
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
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = labelStyle.copy(fontWeight = FontWeight.Medium),
                                color = inactiveContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Active layer (crossfades cleanly without scaling or optical distortion)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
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
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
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
