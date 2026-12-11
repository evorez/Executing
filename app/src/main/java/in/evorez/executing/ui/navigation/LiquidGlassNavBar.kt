package `in`.evorez.executing.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * EXECUTING Minimal Floating Pill Navigation Bar.
 *
 * - Preserves exact pill dimensions, margins, full-capsule shape, 4 tabs (`Home`, `Tasks`,
 *   `Plan`, `Insights`), icons, labels, and the accent (red) active tab indicator pill.
 * - When hosted inside [LiquidGlassView] (`useExternalGlassSurface = true`), the container
 *   background is completely transparent so the hardware RenderNode Gaussian blur + AGSL
 *   refraction + frosted charcoal wash + specular rim shows cleanly underneath.
 * - Uses `rememberUpdatedState` inside `pointerInput` so tap/drag ALWAYS read live
 *   `selectedTab`, `selectedIndex`, and `onSelectTab`.
 */
@Composable
fun ExecutingBottomNavBar(
    selectedTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier,
    useExternalGlassSurface: Boolean = false
) {
    val settings = ExecutingTheme.settings
    val colors = ExecutingTheme.colors
    val tabs = PrimaryTab.entries

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentHapticsEnabled by rememberUpdatedState(settings.hapticsEnabled)
    val currentReducedMotion by rememberUpdatedState(settings.reducedMotion)

    val springStiffness = when {
        settings.reducedMotion -> Spring.StiffnessHigh
        settings.animationIntensity >= 1.1f -> 500f
        settings.animationIntensity <= 0.6f -> 310f
        else -> 430f
    }
    val springDamping = if (settings.reducedMotion) 1.0f else 0.80f

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            if (settings.reducedMotion) {
                lensPosition.snapTo(selectedIndex.toFloat())
            } else {
                lensPosition.animateTo(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(dampingRatio = springDamping, stiffness = springStiffness)
                )
            }
        }
    }

    val capsuleShape = RoundedCornerShape(ExecutingRadii.pill)
    val navHeight = if (settings.showNavLabels) 64.dp else 54.dp

    if (useExternalGlassSurface) {
        ExecutingBottomNavPillContent(
            tabs = tabs,
            selectedTab = selectedTab,
            lensPosition = lensPosition,
            lensExpansion = lensExpansion,
            currentSelectedTab = currentSelectedTab,
            currentSelectedIndex = currentSelectedIndex,
            currentOnSelectTab = currentOnSelectTab,
            currentHapticsEnabled = currentHapticsEnabled,
            currentReducedMotion = currentReducedMotion,
            springStiffness = springStiffness,
            springDamping = springDamping,
            showNavLabels = settings.showNavLabels,
            reducedMotion = settings.reducedMotion,
            isDraggingProvider = { isDragging },
            onDraggingChange = { isDragging = it },
            scope = scope,
            density = density,
            touchSlop = touchSlop,
            haptics = haptics,
            modifier = modifier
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
            val fallbackFill = if (colors.isDark) Color(0xEC1C1C1E) else Color(0xECFFFFFF)
            ExecutingBottomNavPillContent(
                tabs = tabs,
                selectedTab = selectedTab,
                lensPosition = lensPosition,
                lensExpansion = lensExpansion,
                currentSelectedTab = currentSelectedTab,
                currentSelectedIndex = currentSelectedIndex,
                currentOnSelectTab = currentOnSelectTab,
                currentHapticsEnabled = currentHapticsEnabled,
                currentReducedMotion = currentReducedMotion,
                springStiffness = springStiffness,
                springDamping = springDamping,
                showNavLabels = settings.showNavLabels,
                reducedMotion = settings.reducedMotion,
                isDraggingProvider = { isDragging },
                onDraggingChange = { isDragging = it },
                scope = scope,
                density = density,
                touchSlop = touchSlop,
                haptics = haptics,
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .height(navHeight)
                    .shadow(
                        elevation = if (colors.isDark) 16.dp else 12.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.14f)
                    )
                    .clip(capsuleShape)
                    .background(fallbackFill, shape = capsuleShape)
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
    lensPosition: Animatable<Float, *>,
    lensExpansion: Animatable<Float, *>,
    currentSelectedTab: PrimaryTab,
    currentSelectedIndex: Int,
    currentOnSelectTab: (PrimaryTab) -> Unit,
    currentHapticsEnabled: Boolean,
    currentReducedMotion: Boolean,
    springStiffness: Float,
    springDamping: Float,
    showNavLabels: Boolean,
    reducedMotion: Boolean,
    isDraggingProvider: () -> Boolean,
    onDraggingChange: (Boolean) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    density: androidx.compose.ui.unit.Density,
    touchSlop: Float,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors

    // Keep live references for pointerInput
    val liveSelectedTab by rememberUpdatedState(currentSelectedTab)
    val liveSelectedIndex by rememberUpdatedState(currentSelectedIndex)
    val liveOnSelectTab by rememberUpdatedState(currentOnSelectTab)
    val liveHapticsEnabled by rememberUpdatedState(currentHapticsEnabled)
    val liveReducedMotion by rememberUpdatedState(currentReducedMotion)

    BoxWithConstraints(modifier = modifier) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val innerHorizontalPadPx = with(density) { 6.dp.toPx() }
        val usableWidthPx = (containerWidthPx - innerHorizontalPadPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = usableWidthPx / tabs.size

        val lensWidthPx = tabWidthPx * (0.94f + 0.06f * lensExpansion.value)
        val lensCenterX = innerHorizontalPadPx + tabWidthPx * (lensPosition.value + 0.5f)
        val lensCenterY = containerHeightPx / 2f
        val lensHeightPx = containerHeightPx - with(density) { 10.dp.toPx() } +
            with(density) { (2.dp * lensExpansion.value).toPx() }

        // Crisp accent (red) active tab indicator pill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                innerHorizontalPadPx,
                size.width - innerHorizontalPadPx - lensWidthPx
            )
            val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(4f)
            val radius = lensHeightPx / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.accent,
                        colors.accent.copy(alpha = 0.92f)
                    ),
                    startY = top,
                    endY = top + lensHeightPx
                ),
                topLeft = Offset(left, top),
                size = Size(lensWidthPx, lensHeightPx),
                cornerRadius = CornerRadius(radius, radius)
            )

            // Subtle top specular highlight along the active pill
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    startY = top,
                    endY = top + lensHeightPx
                ),
                topLeft = Offset(left, top),
                size = Size(lensWidthPx, lensHeightPx),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 0.75.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp)
                .pointerInput(tabs.size, tabWidthPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val downTab = ((down.position.x / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                        val startedOnSelected = downTab == liveSelectedIndex ||
                            abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                        if (startedOnSelected && !liveReducedMotion) {
                            scope.launch {
                                lensExpansion.animateTo(1f, tween(110))
                            }
                        }

                        var totalDx = 0f
                        var dragged = false
                        var canceled = false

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
                                onDraggingChange(true)
                                if (liveHapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            if (dragged) {
                                change.consume()
                                val nextPos = NavPhysics.applyDragDelta(
                                    currentPosition = lensPosition.value,
                                    deltaPx = delta.x,
                                    tabWidthPx = tabWidthPx,
                                    tabCount = tabs.size
                                )
                                scope.launch {
                                    lensPosition.snapTo(nextPos)
                                    if (!liveReducedMotion) lensExpansion.snapTo(1f)
                                }
                            }
                        }

                        val velocity = velocityTracker.calculateVelocity().x
                        onDraggingChange(false)

                        if (canceled) {
                            scope.launch {
                                lensExpansion.animateTo(0f, tween(160))
                                lensPosition.animateTo(
                                    liveSelectedIndex.toFloat(),
                                    spring(dampingRatio = springDamping, stiffness = springStiffness)
                                )
                            }
                        } else if (dragged) {
                            val targetIdx = NavPhysics.resolveReleaseTargetTab(
                                currentPosition = lensPosition.value,
                                velocityPxPerSec = velocity,
                                tabWidthPx = tabWidthPx,
                                tabCount = tabs.size
                            )
                            val targetTab = tabs[targetIdx]
                            if (targetTab != liveSelectedTab) {
                                if (liveHapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                liveOnSelectTab(targetTab)
                            }
                            scope.launch {
                                lensExpansion.animateTo(0f, tween(180))
                            }
                            scope.launch {
                                if (liveReducedMotion) {
                                    lensPosition.snapTo(targetIdx.toFloat())
                                } else {
                                    lensPosition.animateTo(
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
                            val tappedIdx = ((down.position.x / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                            val tappedTab = tabs[tappedIdx]
                            scope.launch {
                                lensExpansion.animateTo(0f, tween(150))
                            }
                            if (tappedTab != liveSelectedTab) {
                                if (liveHapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                liveOnSelectTab(tappedTab)
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val inactiveLabelColor = if (colors.isDark) Color(0xFFD2D5DE) else Color(0xFF3E424D)
            tabs.forEachIndexed { index, tab ->
                val proximity = NavPhysics.tabProximityWeight(index, lensPosition.value)
                val isSelected = tab == selectedTab
                val iconScale = if (reducedMotion) 1f else (0.98f + 0.07f * proximity)
                val labelColor by animateColorAsState(
                    targetValue = if (proximity > 0.55f) colors.onAccent else inactiveLabelColor,
                    animationSpec = tween(140),
                    label = "navLabelTint"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (proximity > 0.55f) colors.onAccent else inactiveLabelColor,
                    animationSpec = tween(140),
                    label = "navIconTint"
                )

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
                        imageVector = if (proximity > 0.55f) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                alpha = 0.85f + 0.15f * proximity
                            }
                    )
                    if (showNavLabels) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.2.sp,
                                fontWeight = if (proximity > 0.55f) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
