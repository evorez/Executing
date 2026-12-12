package `in`.evorez.executing.ui.navigation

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private class NavGestureState(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = mutableFloatStateOf(initialPos)
    val dragStretch = mutableFloatStateOf(0f)
}

/**
 * EXECUTING Optical Liquid Glass Bottom Navigation Bar.
 *
 * - Single pure optical glass lens (no colored/red ring, no grey slab) that tracks the finger
 *   1:1 during drag, stretches subtly with horizontal velocity, scales the icon underneath it,
 *   and springs cleanly to the nearest destination tab on release.
 * - All high-frequency updates stay strictly inside transform (`graphicsLayer`) and draw
 *   (`drawBehind`) phases with zero Compose recomposition, zero layout invalidation, and zero
 *   per-frame draw allocations.
 */
@Composable
fun ExecutingBottomNavBar(
    selectedTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val settings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val colors = ExecutingTheme.colors
    val tabs = PrimaryTab.entries

    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val settledPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    val releaseStretch = remember { Animatable(0f) }
    val gestureState = remember { NavGestureState(selectedIndex.toFloat()) }

    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentReducedMotion by rememberUpdatedState(reduceMotion)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)

    val springStiffness = when {
        reduceMotion -> Spring.StiffnessHigh
        settings.animationIntensity >= 1.1f -> 520f
        settings.animationIntensity <= 0.6f -> 320f
        else -> ExecutingMotion.SharedSpringStiffness
    }
    val springDamping = if (reduceMotion) 1.0f else ExecutingMotion.SharedSpringDamping

    LaunchedEffect(selectedIndex, reduceMotion) {
        if (!gestureState.isDragging) {
            if (reduceMotion) {
                settledPosition.snapTo(selectedIndex.toFloat())
            } else {
                settledPosition.animateTo(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(dampingRatio = springDamping, stiffness = springStiffness)
                )
            }
        }
    }

    val capsuleShape = RoundedCornerShape(ExecutingRadii.pill)
    val navHeight = if (settings.showNavLabels) 64.dp else 54.dp

    val content: @Composable (Modifier) -> Unit = { pillModifier ->
        ExecutingBottomNavPillContent(
            tabs = tabs,
            selectedTab = selectedTab,
            visualPositionProvider = {
                if (gestureState.isDragging) gestureState.dragPosition.floatValue else settledPosition.value
            },
            lensExpansionProvider = { lensExpansion.value },
            velocityStretchProvider = {
                if (gestureState.isDragging) gestureState.dragStretch.floatValue else releaseStretch.value
            },
            showNavLabels = settings.showNavLabels,
            reducedMotion = reduceMotion,
            modifier = pillModifier.pointerInput(tabs.size) {
                val innerPadPx = 6.dp.toPx()
                val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                val tabWidthPx = usableW / tabs.size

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
                    val downTab = (((down.position.x - innerPadPx) / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                    val startedOnLens = downTab == currentSelectedIndex ||
                        abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                    if (startedOnLens && !currentReducedMotion) {
                        scope.launch {
                            lensExpansion.animateTo(1f, tween(90))
                        }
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
                                tabCount = tabs.size
                            )
                            val targetStretch = if (currentReducedMotion) {
                                0f
                            } else {
                                (abs(delta.x) / 18f).coerceIn(0f, 0.18f)
                            }
                            smoothedStretch = smoothedStretch * 0.62f + targetStretch * 0.38f

                            // Synchronous state mutation in draw/layer phase only (zero recomposition)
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
                            launch { releaseStretch.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 380f)) }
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
                            tabCount = tabs.size
                        )
                        val targetTab = tabs[targetIdx]
                        if (targetTab != currentSelectedTab) {
                            haptics.tabSettle()
                            currentOnSelectTab(targetTab)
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
                        val tappedIdx = (((down.position.x - innerPadPx) / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                        val tappedTab = tabs[tappedIdx]
                        scope.launch {
                            lensExpansion.animateTo(0f, tween(140))
                            releaseStretch.snapTo(0f)
                        }
                        if (tappedTab != currentSelectedTab) {
                            haptics.tabSelect()
                            currentOnSelectTab(tappedTab)
                        }
                    }
                }
            }
        )
    }

    if (useExternalGlassSurface) {
        content(
            modifier
                .fillMaxSize()
                .background(Color.Transparent)
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val blurFallbackMod = LiquidGlassShader.createBackdropBlurModifier(
                enabled = true,
                radiusPx = 22f
            )
            content(
                Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .height(navHeight)
                    .shadow(
                        elevation = if (colors.isDark) 16.dp else 12.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.48f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.14f)
                    )
                    .clip(capsuleShape)
                    .then(blurFallbackMod)
                    .background(Color.Transparent, shape = capsuleShape)
                    .border(
                        width = 0.85.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0x8CFFFFFF),
                                Color(0x38FFFFFF),
                                Color(0x4AFFFFFF)
                            )
                        ),
                        shape = capsuleShape
                    )
            )
        }
    }
}

@Composable
private fun ExecutingBottomNavPillContent(
    tabs: List<PrimaryTab>,
    selectedTab: PrimaryTab,
    visualPositionProvider: () -> Float,
    lensExpansionProvider: () -> Float,
    velocityStretchProvider: () -> Float,
    showNavLabels: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val density = LocalDensity.current

    // Pre-allocated pure optical glass lens brushes & strokes (zero heap allocations per frame)
    val lensBodyBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = 0.08f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.28f)
                )
            }
        )
    }
    val lensRimBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.30f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.68f)
                )
            }
        )
    }
    val lensSpecBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.38f else 0.88f),
                Color.Transparent
            )
        )
    }
    val lightContrastColor = remember(colors.isDark) {
        if (colors.isDark) Color.Transparent else Color.Black.copy(alpha = 0.09f)
    }

    val rimStroke = remember(density) { Stroke(width = with(density) { 1.15.dp.toPx() }) }
    val specStroke = remember(density) { Stroke(width = with(density) { 0.75.dp.toPx() }) }
    val contrastStroke = remember(density) { Stroke(width = with(density) { 0.75.dp.toPx() }) }

    val innerPadPx = with(density) { 6.dp.toPx() }
    val vertPadPx = with(density) { 10.dp.toPx() }
    val expHeightPx = with(density) { 2.5.dp.toPx() }

    val activeColor = colors.textPrimary
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        letterSpacing = 0.2.sp,
        fontWeight = FontWeight.Medium
    )

    Box(
        modifier = modifier.drawBehind {
            val pos = visualPositionProvider()
            val exp = lensExpansionProvider()
            val stretch = velocityStretchProvider()

            val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
            val tabWidthPx = usableW / tabs.size

            val lensWidthPx = (tabWidthPx * (0.90f + 0.06f * exp + stretch))
                .coerceAtMost(usableW)
            val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
            val lensCenterY = size.height / 2f
            val squashScale = (1f - stretch * 0.25f).coerceIn(0.88f, 1f)
            val lensHeightPx = ((size.height - vertPadPx + expHeightPx * exp) * squashScale)
                .coerceAtLeast(24f)

            val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                innerPadPx,
                size.width - innerPadPx - lensWidthPx
            )
            val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(4f)
            val radius = lensHeightPx / 2f
            val cr = CornerRadius(radius, radius)
            val topLeft = Offset(left, top)
            val rectSize = Size(lensWidthPx, lensHeightPx)

            // 1. Subtle outer contrast hairline in light mode (zero red ring)
            if (lightContrastColor.alpha > 0f) {
                drawRoundRect(
                    color = lightContrastColor,
                    topLeft = Offset(left - 0.5f, top - 0.5f),
                    size = Size(lensWidthPx + 1f, lensHeightPx + 1f),
                    cornerRadius = cr,
                    style = contrastStroke
                )
            }

            // 2. Pure transparent convex glass interior sheen (zero grey fill)
            drawRoundRect(
                brush = lensBodyBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = cr
            )

            // 3. Crisp optical glass bevel rim (zero red ring)
            drawRoundRect(
                brush = lensRimBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = cr,
                style = rimStroke
            )

            // 4. Inner upper specular highlight
            drawRoundRect(
                brush = lensSpecBrush,
                topLeft = Offset(left + 1f, top + 1f),
                size = Size((lensWidthPx - 2f).coerceAtLeast(1f), (lensHeightPx - 2f).coerceAtLeast(1f)),
                cornerRadius = cr,
                style = specStroke
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = tab == selectedTab

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            selected = isSelected
                            contentDescription = "${tab.label} tab"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.selectedIcon,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                val pos = visualPositionProvider()
                                val exp = lensExpansionProvider()
                                val prox = NavPhysics.tabProximityWeight(index, pos)
                                val sc = if (reducedMotion) {
                                    1f + 0.08f * prox
                                } else {
                                    1f + 0.18f * prox + 0.05f * exp * prox
                                }
                                scaleX = sc
                                scaleY = sc
                                alpha = 0.54f + 0.46f * prox
                            }
                    )
                    if (showNavLabels) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = labelStyle,
                            color = activeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                val pos = visualPositionProvider()
                                val prox = NavPhysics.tabProximityWeight(index, pos)
                                val sc = if (reducedMotion) 1f else (0.98f + 0.05f * prox)
                                scaleX = sc
                                scaleY = sc
                                alpha = 0.56f + 0.44f * prox
                            }
                        )
                    }
                }
            }
        }
    }
}
