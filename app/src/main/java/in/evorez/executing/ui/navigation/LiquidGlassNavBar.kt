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
import `in`.evorez.executing.domain.model.GraphicsQuality
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * EXECUTING Minimal Floating Pill Navigation Bar.
 *
 * - Minimal Floating capsule with soft translucent glass sheen and crisp specular rim.
 * - Single authoritative indicator (`lensPosition` Animatable).
 * - Uses `rememberUpdatedState` inside `pointerInput` so tap/drag ALWAYS read live
 *   `selectedTab`, `selectedIndex`, and `onSelectTab` — guaranteeing Home and every tab
 *   switches reliably on every single tap or swipe.
 */
@Composable
fun ExecutingBottomNavBar(
    selectedTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier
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

    // Live state holders so pointerInput never captures stale tab/callback closures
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
    val effectiveGlass = settings.glassEffectsEnabled && settings.graphicsQuality != GraphicsQuality.REDUCED

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.background.copy(alpha = 0.62f),
                        colors.background.copy(alpha = 0.92f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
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
                .background(
                    brush = if (effectiveGlass) {
                        val alphaBoost = (0.76f + settings.glassIntensity * 0.18f).coerceIn(0.72f, 0.94f)
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.glassFill.copy(alpha = alphaBoost),
                                colors.glassBottomFill.copy(alpha = (alphaBoost + 0.04f).coerceAtMost(0.97f))
                            )
                        )
                    } else {
                        Brush.verticalGradient(colors = listOf(colors.surfaceElevated, colors.surface))
                    },
                    shape = capsuleShape
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (effectiveGlass) colors.glassHighlight.copy(alpha = 0.65f) else colors.border,
                            colors.borderSubtle
                        )
                    ),
                    shape = capsuleShape
                )
        ) {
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

            // Soft minimal floating pill indicator (no harsh clipped edges)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                    innerHorizontalPadPx,
                    size.width - innerHorizontalPadPx - lensWidthPx
                )
                val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(4f)
                val radius = lensHeightPx / 2f

                // Soft frosted elevated pill
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (colors.isDark) colors.surfaceElevated.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.92f),
                            if (colors.isDark) colors.surfaceMuted.copy(alpha = 0.85f) else colors.surfaceMuted.copy(alpha = 0.65f)
                        ),
                        startY = top,
                        endY = top + lensHeightPx
                    ),
                    topLeft = Offset(left, top),
                    size = Size(lensWidthPx, lensHeightPx),
                    cornerRadius = CornerRadius(radius, radius)
                )

                // Subtle accent wash + soft top specular rim
                drawRoundRect(
                    color = colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                    topLeft = Offset(left, top),
                    size = Size(lensWidthPx, lensHeightPx),
                    cornerRadius = CornerRadius(radius, radius)
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassHighlight.copy(alpha = if (colors.isDark) 0.30f else 0.85f),
                            colors.accentBorder.copy(alpha = 0.35f)
                        ),
                        startY = top,
                        endY = top + lensHeightPx
                    ),
                    topLeft = Offset(left, top),
                    size = Size(lensWidthPx, lensHeightPx),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 0.8.dp.toPx())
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
                            val startedOnSelected = downTab == currentSelectedIndex ||
                                abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                            if (startedOnSelected && !currentReducedMotion) {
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
                                    isDragging = true
                                    if (currentHapticsEnabled) {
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
                                        if (!currentReducedMotion) lensExpansion.snapTo(1f)
                                    }
                                }
                            }

                            val velocity = velocityTracker.calculateVelocity().x
                            isDragging = false

                            if (canceled) {
                                scope.launch {
                                    lensExpansion.animateTo(0f, tween(160))
                                    lensPosition.animateTo(
                                        currentSelectedIndex.toFloat(),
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
                                if (targetTab != currentSelectedTab) {
                                    if (currentHapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    currentOnSelectTab(targetTab)
                                }
                                scope.launch {
                                    lensExpansion.animateTo(0f, tween(180))
                                }
                                scope.launch {
                                    if (currentReducedMotion) {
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
                                if (tappedTab != currentSelectedTab) {
                                    if (currentHapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    currentOnSelectTab(tappedTab)
                                }
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val proximity = NavPhysics.tabProximityWeight(index, lensPosition.value)
                    val isSelected = tab == selectedTab
                    val iconScale = if (settings.reducedMotion) 1f else (0.98f + 0.07f * proximity)
                    val tint by animateColorAsState(
                        targetValue = if (proximity > 0.55f) colors.textPrimary else colors.textSecondary,
                        animationSpec = tween(140),
                        label = "navTint"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (proximity > 0.55f) colors.accent else colors.textSecondary,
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
                            tint = iconTint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = 0.72f + 0.28f * proximity
                                }
                        )
                        if (settings.showNavLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.2.sp,
                                    fontWeight = if (proximity > 0.55f) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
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
