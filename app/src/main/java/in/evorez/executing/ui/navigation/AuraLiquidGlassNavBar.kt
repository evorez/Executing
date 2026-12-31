package `in`.evorez.executing.ui.navigation

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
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
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private tailrec fun findAuraGlassHost(view: View?): LiquidGlassView? = when (view) {
    null -> null
    is LiquidGlassView -> view
    else -> findAuraGlassHost(view.parent as? View)
}

private class AuraNavGestureState(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = mutableFloatStateOf(initialPos)
    val dragStretch = mutableFloatStateOf(0f)
    val dragBend = mutableFloatStateOf(0f)
}

private object AuraNavMetrics {
    val VerticalInset: Dp = 7.dp
    val ExpansionHeight: Dp = 2.5.dp
    val LabelGap: Dp = 3.dp
    val HostHorizontalMargin: Dp = 18.dp
    val HostBottomMargin: Dp = 10.dp
    val FallbackHeight: Dp = 64.dp
    const val MaxMagnification: Float = 0.07f
    const val ExpandMs: Int = 90
    const val ContractMs: Int = 150
    const val TapContractMs: Int = 140
}

@Composable
private fun rememberStroke(widthDp: Float): Stroke {
    val density = LocalDensity.current
    return remember(density, widthDp) {
        Stroke(width = with(density) { widthDp.dp.toPx() }, cap = StrokeCap.Round)
    }
}

/**
 * Aura-only Liquid Glass navigation bar.
 *
 * Aura renders its own capsule inside the shell's floating pill host, which already owns the real
 * backdrop blur, the raised position, the navigation-bar inset and the scroll auto-hide. Nothing
 * in this file blurs: no second glass surface, no second blur pass, no second inset.
 *
 * What it draws — all in the draw phase, so a drag frame never recomposes:
 *  - a transparent, dimensional selected-tab lens that travels 1:1 with the finger,
 *  - elastic squash-and-stretch plus a velocity bend while dragging,
 *  - a celadon-tinted refraction edge and an inner specular rim,
 *  - a soft tinted shadow under the lens,
 *  - proximity magnification of the active icon and a gentle selection bounce.
 *
 * It also publishes its lens geometry to the shared glass host's bubble reader, which is what
 * makes the live backdrop magnification and refraction appear beneath the lens. That reader is
 * scoped to this bar and cleared on dispose, so a protected edition never inherits it.
 *
 * Lite Mode (or glass off): flat tinted outline, no shadow, no refraction, no deformation.
 * Reduced Motion: lens snaps instead of springing, squash/bend/magnification switch off.
 */
@Composable
fun AuraLiquidGlassNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    activeContentColor: Color,
    inactiveContentColor: Color,
    tabDescriptions: List<String>,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = true,
    iconSize: Dp = 22.dp,
    labelFontSize: TextUnit = 11.5.sp,
    showNavLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    if (items.isEmpty()) return

    val palette = LocalAuraColors.current
    val settings = ExecutingTheme.settings
    val resolved = ExecutingTheme.resolved
    val reduceMotion = resolved.reducedMotion
    val flatLens = resolved.liteMode || !resolved.glassEnabled
    val isDark = palette.isDark

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
    val settledPosition = remember { Animatable(clampedSelected.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    val releaseStretch = remember { Animatable(0f) }
    val releaseBend = remember { Animatable(0f) }
    val selectionBounce = remember { Animatable(1f) }
    var hasSettledSelection by remember { mutableStateOf(false) }
    val gestureState = remember { AuraNavGestureState(clampedSelected.toFloat()) }

    val currentSelectedIndex by rememberUpdatedState(clampedSelected)
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val currentReducedMotion by rememberUpdatedState(reduceMotion)
    val currentItemCount by rememberUpdatedState(items.size)
    val currentFlatLens by rememberUpdatedState(flatLens)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)

    // Aura's editorial spring, read from the edition's own motion tokens so the bar settles with
    // the same weight as the rest of the edition.
    val motionTokens = ExecutingTheme.motionTokens
    val springStiffness = when {
        reduceMotion -> 4_000f
        settings.animationIntensity >= 1.1f -> motionTokens.springStiffness * 1.35f
        settings.animationIntensity <= 0.6f -> motionTokens.springStiffness * 0.85f
        else -> motionTokens.springStiffness
    }
    val springDamping = if (reduceMotion) 1f else motionTokens.springDamping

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

    // Gentle bounce on selection: the lens swells a few percent, then settles. Never during a
    // drag, never in Reduced Motion, never in the flat Lite path.
    LaunchedEffect(clampedSelected, reduceMotion, flatLens) {
        if (!hasSettledSelection) {
            // First composition: the bar appears already settled, without a bounce.
            hasSettledSelection = true
            return@LaunchedEffect
        }
        if (!reduceMotion && !flatLens && !gestureState.isDragging) {
            selectionBounce.snapTo(1.055f)
            selectionBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = springStiffness * 0.9f)
            )
        }
    }

    val visualPosProvider: () -> Float = {
        if (gestureState.isDragging) gestureState.dragPosition.floatValue else settledPosition.value
    }
    val expansionProvider: () -> Float = { lensExpansion.value }
    val bounceProvider: () -> Float = { selectionBounce.value }
    val stretchProvider: () -> Float = {
        if (flatLens || reduceMotion) 0f
        else if (gestureState.isDragging) gestureState.dragStretch.floatValue else releaseStretch.value
    }
    val bendProvider: () -> Float = {
        if (flatLens || reduceMotion) 0f
        else if (gestureState.isDragging) gestureState.dragBend.floatValue else releaseBend.value
    }

    // Static brushes, built once per palette: a drag frame allocates nothing.
    val lensFillBrush = remember(isDark, palette.accent, palette.accentMid, palette.accentSoft) {
        if (!isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.86f),
                    palette.accentSoft.copy(alpha = 0.62f),
                    palette.accentMid.copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.17f),
                    palette.accent.copy(alpha = 0.30f),
                    palette.accent.copy(alpha = 0.13f)
                )
            )
        }
    }
    val lensRimBrush = remember(isDark, palette.accent, palette.accentMid) {
        if (!isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    palette.accentMid.copy(alpha = 0.44f),
                    palette.accent.copy(alpha = 0.28f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    palette.accentMid.copy(alpha = 0.40f),
                    palette.accent.copy(alpha = 0.30f)
                )
            )
        }
    }
    val specularBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.32f else 0.86f),
                Color.White.copy(alpha = 0f),
                Color.White.copy(alpha = if (isDark) 0.12f else 0.30f)
            )
        )
    }
    val refractionBrush = remember(isDark, palette.accent) {
        Brush.horizontalGradient(
            listOf(
                palette.accent.copy(alpha = if (isDark) 0.32f else 0.20f),
                palette.accentMid.copy(alpha = if (isDark) 0.24f else 0.14f)
            )
        )
    }
    val lensShadowColor = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.42f else 0.16f)
    }
    val flatFillColor = remember(isDark, palette.accent) {
        palette.accent.copy(alpha = if (isDark) 0.14f else 0.10f)
    }
    val flatRingColor = remember(palette.accent) { palette.accent.copy(alpha = 0.68f) }
    val refractionStroke = rememberStroke(widthDp = 2.4f)
    val rimStroke = rememberStroke(widthDp = 1.05f)
    val specularStroke = rememberStroke(widthDp = 0.75f)
    val flatRingStroke = rememberStroke(widthDp = 1f)

    val innerPadPx = with(density) { ExecutingSpacing.xxs.toPx() }
    val vertPadPx = with(density) { AuraNavMetrics.VerticalInset.toPx() }
    val expHeightPx = with(density) { AuraNavMetrics.ExpansionHeight.toPx() }
    val maxLensRadiusPx = with(density) { ExecutingRadii.pill.toPx() }

    val composeSkewMatrix = remember { Matrix() }
    val localView = LocalView.current
    val liquidGlassHost = remember(localView) { findAuraGlassHost(localView) }
    val pillWidthPx = remember { mutableFloatStateOf(0f) }
    val pillHeightPx = remember { mutableFloatStateOf(0f) }

    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = labelFontSize,
        letterSpacing = 0.1.sp
    )

    // Lens geometry shared by the draw phase and the glass host's bubble reader. One remembered
    // holder, mutated in place, so neither path allocates per frame and the drawn lens and the
    // magnified backdrop can never disagree.
    val lensGeometry = remember {
        AuraLensGeometry(
            left = 0f, top = 0f, width = 0f, height = 0f,
            radius = 0f, expansion = 0f, stretch = 0f, bend = 0f
        )
    }
    fun computeLensGeometry(totalW: Float, totalH: Float): AuraLensGeometry {
        val pos = visualPosProvider()
        val exp = expansionProvider()
        val bounce = bounceProvider()
        val stretch = stretchProvider()
        val bend = bendProvider()

        val usableW = (totalW - innerPadPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = usableW / items.size

        val lensWidthPx = (tabWidthPx * (0.94f + 0.04f * exp + stretch) * bounce)
            .coerceAtMost(usableW)
        val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
        val lensCenterY = totalH / 2f
        val squashScale = (1f - stretch * 0.26f).coerceIn(0.84f, 1f)
        val lensHeightPx = ((totalH - vertPadPx + expHeightPx * exp) * squashScale)
            .coerceAtLeast(24f)

        val maxLeft = (totalW - innerPadPx - lensWidthPx).coerceAtLeast(innerPadPx)
        val left = (lensCenterX - lensWidthPx / 2f).coerceIn(innerPadPx, maxLeft)
        val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(3.5f)
        val radius = minOf(maxLensRadiusPx, lensHeightPx / 2f)

        lensGeometry.left = left
        lensGeometry.top = top
        lensGeometry.width = lensWidthPx
        lensGeometry.height = lensHeightPx
        lensGeometry.radius = radius
        lensGeometry.expansion = exp
        lensGeometry.stretch = stretch
        lensGeometry.bend = bend
        return lensGeometry
    }

    // Publish the lens to the shared glass host only while the glass path is active. In Lite Mode
    // the reader is removed so the host draws no bubble refraction at all.
    DisposableEffect(liquidGlassHost, items.size, flatLens, reduceMotion) {
        if (liquidGlassHost != null && !flatLens) {
            liquidGlassHost.setBubbleLensReader {
                val geometry = computeLensGeometry(pillWidthPx.floatValue, pillHeightPx.floatValue)
                if (geometry.width > 2f && geometry.height > 2f) {
                    BubbleLensState(
                        active = true,
                        centerX = geometry.left + geometry.width * 0.5f,
                        centerY = geometry.top + geometry.height * 0.5f,
                        halfWidth = geometry.width * 0.5f,
                        halfHeight = geometry.height * 0.5f,
                        cornerRadiusPx = geometry.radius,
                        skewX = if (reduceMotion) 0f else (-geometry.bend * 0.45f).coerceIn(-0.11f, 0.11f),
                        expansion = geometry.expansion,
                        stretch = geometry.stretch,
                        velocityBend = geometry.bend,
                        reduceMotion = reduceMotion
                    )
                } else {
                    BubbleLensState(active = false, reduceMotion = reduceMotion)
                }
            }
        } else {
            liquidGlassHost?.setBubbleLensReader(null)
        }
        onDispose {
            liquidGlassHost?.setBubbleLensReader(null)
        }
    }

    val capsuleShape = RoundedCornerShape(ExecutingRadii.pill)

    Box(
        modifier = modifier
            .then(
                if (hostedInExternalPill) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(
                            start = AuraNavMetrics.HostHorizontalMargin,
                            end = AuraNavMetrics.HostHorizontalMargin,
                            bottom = AuraNavMetrics.HostBottomMargin
                        )
                }
            )
            .then(
                if (hostedInExternalPill) {
                    Modifier
                } else {
                    Modifier
                        .height(AuraNavMetrics.FallbackHeight)
                        .background(
                            brush = if (flatLens) {
                                Brush.verticalGradient(listOf(palette.navBg, palette.navBg))
                            } else {
                                Brush.verticalGradient(
                                    if (isDark) {
                                        listOf(palette.cardBg, palette.bgBottom)
                                    } else {
                                        listOf(palette.cardBg, palette.cardSoftBg)
                                    }
                                )
                            },
                            shape = capsuleShape
                        )
                }
            )
            .onSizeChanged { size ->
                pillWidthPx.floatValue = size.width.toFloat()
                pillHeightPx.floatValue = size.height.toFloat()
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
                    val downTab = ((down.position.x - innerPadPx) / tabWidthPx).toInt()
                        .coerceIn(0, currentItemCount - 1)
                    val startedOnLens = downTab == currentSelectedIndex ||
                        abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                    if (startedOnLens && !currentReducedMotion && !currentFlatLens) {
                        scope.launch { lensExpansion.animateTo(1f, tween(AuraNavMetrics.ExpandMs)) }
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
                            if (!currentReducedMotion && !currentFlatLens && lensExpansion.value < 0.8f) {
                                scope.launch { lensExpansion.animateTo(1f, tween(AuraNavMetrics.ExpandMs)) }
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
                            val targetStretch = if (currentReducedMotion || currentFlatLens) {
                                0f
                            } else {
                                (abs(delta.x) / 15f).coerceIn(0f, 0.22f)
                            }
                            val targetBend = if (currentReducedMotion || currentFlatLens) {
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
                            launch { lensExpansion.animateTo(0f, tween(AuraNavMetrics.ContractMs)) }
                            launch {
                                releaseStretch.animateTo(0f, spring(dampingRatio = 0.64f, stiffness = 360f))
                            }
                            launch {
                                releaseBend.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 360f))
                            }
                            if (currentReducedMotion) {
                                settledPosition.snapTo(currentSelectedIndex.toFloat())
                            } else {
                                settledPosition.animateTo(
                                    currentSelectedIndex.toFloat(),
                                    spring(dampingRatio = springDamping, stiffness = springStiffness)
                                )
                            }
                        }
                    } else if (dragged) {
                        val targetIdx = NavPhysics.resolveReleaseTargetTab(
                            currentPosition = localPos,
                            velocityPxPerSec = velocity,
                            tabWidthPx = tabWidthPx,
                            tabCount = currentItemCount
                        )
                        if (targetIdx != currentSelectedIndex) {
                            currentOnSelectIndex(targetIdx)
                        }
                        scope.launch {
                            settledPosition.snapTo(localPos)
                            releaseStretch.snapTo(releaseStretchStart)
                            releaseBend.snapTo(releaseBendStart)
                            gestureState.isDragging = false
                            currentOnInteractionChanged(false)
                            launch { lensExpansion.animateTo(0f, tween(AuraNavMetrics.ContractMs + 20)) }
                            launch {
                                if (currentReducedMotion) releaseStretch.snapTo(0f)
                                else releaseStretch.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 350f))
                            }
                            launch {
                                if (currentReducedMotion) releaseBend.snapTo(0f)
                                else releaseBend.animateTo(0f, spring(dampingRatio = 0.54f, stiffness = 360f))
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
                            lensExpansion.animateTo(0f, tween(AuraNavMetrics.TapContractMs))
                            releaseStretch.snapTo(0f)
                            releaseBend.snapTo(0f)
                        }
                        // The selection haptic comes from the caller's onSelectTab chain so one tap
                        // never fires two ticks.
                        if (tappedIdx != currentSelectedIndex) {
                            currentOnSelectIndex(tappedIdx)
                        }
                    }
                }
            }
            .drawBehind {
                val geometry = computeLensGeometry(size.width, size.height)
                val cr = CornerRadius(geometry.radius, geometry.radius)
                val topLeft = Offset(geometry.left, geometry.top)
                val rectSize = Size(geometry.width, geometry.height)

                if (currentFlatLens) {
                    // Lite Mode: flat tinted outline, identical position, no shadow, no refraction.
                    drawRoundRect(
                        color = flatFillColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = flatRingColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = flatRingStroke
                    )
                    return@drawBehind
                }

                val clampedCy = geometry.top + geometry.height * 0.5f
                val skewX = if (reduceMotion) 0f else (-geometry.bend * 0.45f).coerceIn(-0.11f, 0.11f)
                val sheenShift = (geometry.bend * geometry.width * 0.10f)
                    .coerceIn(-geometry.width * 0.08f, geometry.width * 0.08f)

                val lensLayers: () -> Unit = {
                    // Soft depth shadow under the bubble.
                    drawRoundRect(
                        color = lensShadowColor,
                        topLeft = Offset(geometry.left, geometry.top + 2.5f),
                        size = rectSize,
                        cornerRadius = cr
                    )

                    // Translucent dimensional interior.
                    drawRoundRect(
                        brush = lensFillBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )

                    // Subtle edge refraction: a narrow accent-tinted rim just inside the bubble.
                    val refRadius = (geometry.radius - 1.2f).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = refractionBrush,
                        topLeft = Offset(geometry.left + 1.2f, geometry.top + 1.2f),
                        size = Size(
                            (geometry.width - 2.4f).coerceAtLeast(1f),
                            (geometry.height - 2.4f).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(refRadius, refRadius),
                        style = refractionStroke
                    )

                    // Delicate inner highlight: the top sheen drifts with drag velocity.
                    withTransform({ translate(left = sheenShift, top = 0f) }) {
                        drawRoundRect(
                            brush = specularBrush,
                            topLeft = Offset(geometry.left + 1f, geometry.top + 1f),
                            size = Size(
                                (geometry.width - 2f).coerceAtLeast(1f),
                                (geometry.height - 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(
                                (geometry.radius - 1f).coerceAtLeast(0f),
                                (geometry.radius - 1f).coerceAtLeast(0f)
                            ),
                            style = specularStroke
                        )
                    }

                    // Crisp accent rim.
                    drawRoundRect(
                        brush = lensRimBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = rimStroke
                    )
                }

                if (abs(skewX) > 0.002f) {
                    composeSkewMatrix.reset()
                    composeSkewMatrix.values[Matrix.SkewX] = skewX
                    composeSkewMatrix.values[Matrix.TranslateX] = -skewX * clampedCy
                    withTransform({ transform(composeSkewMatrix) }) {
                        lensLayers()
                    }
                } else {
                    lensLayers()
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == clampedSelected
                val description = tabDescriptions.getOrNull(index) ?: item.label
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            selected = isSelected
                            contentDescription = description
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Inactive layer: crisp at 1.0x, crossfades out as the lens approaches.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = (1f - NavPhysics.tabProximityWeight(index, visualPosProvider()))
                                .coerceIn(0f, 1f)
                        }
                    ) {
                        Icon(
                            imageVector = item.unselectedIcon,
                            contentDescription = null,
                            tint = inactiveContentColor,
                            modifier = Modifier.size(iconSize)
                        )
                        if (showNavLabels) {
                            Spacer(modifier = Modifier.height(AuraNavMetrics.LabelGap))
                            Text(
                                text = item.label,
                                style = labelStyle.copy(fontWeight = FontWeight.Medium),
                                color = inactiveContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Active layer: magnified by lens proximity, drawn in the accent colour.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                val proximity = NavPhysics.tabProximityWeight(index, visualPosProvider())
                                alpha = proximity.coerceIn(0f, 1f)
                                val magnification = if (reduceMotion || currentFlatLens) {
                                    1f
                                } else {
                                    1f + AuraNavMetrics.MaxMagnification * proximity
                                }
                                scaleX = magnification
                                scaleY = magnification
                            }
                    ) {
                        Icon(
                            imageVector = item.selectedIcon,
                            contentDescription = null,
                            tint = activeContentColor,
                            modifier = Modifier.size(iconSize)
                        )
                        if (showNavLabels) {
                            Spacer(modifier = Modifier.height(AuraNavMetrics.LabelGap))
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

private class AuraLensGeometry(
    var left: Float,
    var top: Float,
    var width: Float,
    var height: Float,
    var radius: Float,
    var expansion: Float,
    var stretch: Float,
    var bend: Float
)
