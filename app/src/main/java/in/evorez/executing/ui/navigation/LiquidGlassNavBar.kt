package `in`.evorez.executing.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.GraphicsQuality
import `in`.evorez.executing.domain.model.NavStyle
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * EXECUTING Signature Floating Liquid Glass Navigation Bar.
 *
 * Guarantees:
 * - Single authoritative active lens (`lensPosition` Animatable).
 * - Immediate 1:1 horizontal finger tracking without premature tab switches.
 * - Velocity-aware spring settling on release; supports interrupted animations & cancellation.
 * - Zero duplicate selection pills or overlapping grey slabs.
 * - Theme-aware across Obsidian AMOLED, Evorez Dark, Paper Ledger, and Porcelain White.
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

    if (settings.navStyle == NavStyle.CLASSIC) {
        ClassicBottomNavBar(
            tabs = tabs,
            selectedTab = selectedTab,
            showLabels = settings.showNavLabels,
            onSelectTab = onSelectTab,
            modifier = modifier
        )
        return
    }

    val isLiquidGlass = settings.navStyle == NavStyle.LIQUID_GLASS
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var activeDragOffsetX by remember { mutableFloatStateOf(0f) }

    val springStiffness = when {
        settings.reducedMotion -> Spring.StiffnessHigh
        settings.animationIntensity >= 1.1f -> 520f
        settings.animationIntensity <= 0.6f -> 300f
        else -> 420f
    }
    val springDamping = if (settings.reducedMotion) 1.0f else 0.76f

    // Sync lens cleanly when selectedTab changes externally (e.g., Quick Action or Back)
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
    val navHeight = if (settings.showNavLabels) 66.dp else 56.dp
    val effectiveGlass = isLiquidGlass && settings.glassEffectsEnabled &&
        settings.graphicsQuality != GraphicsQuality.REDUCED

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(navHeight)
                .clip(capsuleShape)
                .background(
                    color = if (effectiveGlass) {
                        colors.glassFill.copy(alpha = (0.68f + settings.glassIntensity * 0.25f).coerceIn(0.65f, 0.96f))
                    } else {
                        colors.surfaceElevated
                    },
                    shape = capsuleShape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassHighlight,
                            colors.border.copy(alpha = 0.7f)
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

            val lensWidthPx = tabWidthPx * (0.94f + 0.08f * lensExpansion.value)
            val lensCenterX = innerHorizontalPadPx + tabWidthPx * (lensPosition.value + 0.5f)
            val lensCenterY = containerHeightPx / 2f
            val lensHeightPx = containerHeightPx - with(density) { 10.dp.toPx() } +
                with(density) { (3.dp * lensExpansion.value).toPx() }

            // Single authoritative active glass lens layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                    innerHorizontalPadPx,
                    size.width - innerHorizontalPadPx - lensWidthPx
                )
                val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(3f)
                val radius = lensHeightPx / 2f

                // Ambient refraction glow when expanding/dragging
                if (effectiveGlass && lensExpansion.value > 0.02f) {
                    drawRoundRect(
                        color = colors.accent.copy(alpha = 0.10f * lensExpansion.value),
                        topLeft = Offset(left - 2f, top - 2f),
                        size = Size(lensWidthPx + 4f, lensHeightPx + 4f),
                        cornerRadius = CornerRadius(radius + 2f, radius + 2f)
                    )
                }

                // Primary translucent lens fill
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassLensFill.copy(
                                alpha = (colors.glassLensFill.alpha + 0.07f * lensExpansion.value).coerceAtMost(0.45f)
                            ),
                            colors.accentSoft
                        ),
                        startY = top,
                        endY = top + lensHeightPx
                    ),
                    topLeft = Offset(left, top),
                    size = Size(lensWidthPx, lensHeightPx),
                    cornerRadius = CornerRadius(radius, radius)
                )

                // Specular rim reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassHighlight.copy(alpha = if (colors.isDark) 0.48f else 0.9f),
                            colors.accentBorder.copy(alpha = 0.45f)
                        ),
                        startY = top,
                        endY = top + lensHeightPx
                    ),
                    topLeft = Offset(left, top),
                    size = Size(lensWidthPx, lensHeightPx),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Unified gesture layer: handles both tap & continuous horizontal lens drag
            val refractionModifier = LiquidGlassShader.createLensRefractionModifier(
                enabled = effectiveGlass && (isDragging || lensExpansion.value > 0.05f),
                lensCenterX = lensCenterX,
                lensCenterY = lensCenterY,
                lensHalfWidth = lensWidthPx / 2f,
                lensHalfHeight = lensHeightPx / 2f,
                strength = if (isDragging) 0.9f * settings.glassIntensity else 0.35f * lensExpansion.value
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
                    .then(refractionModifier)
                    .pointerInput(tabs.size, settings.hapticsEnabled, settings.reducedMotion) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            val downTab = ((down.position.x / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                            val startedOnSelected = downTab == selectedIndex ||
                                abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                            if (startedOnSelected && !settings.reducedMotion) {
                                scope.launch {
                                    lensExpansion.animateTo(1f, tween(120))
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
                                    activeDragOffsetX = 0f
                                    if (settings.hapticsEnabled) {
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
                                        if (!settings.reducedMotion) lensExpansion.snapTo(1f)
                                    }
                                }
                            }

                            val velocity = velocityTracker.calculateVelocity().x
                            isDragging = false

                            if (canceled) {
                                scope.launch {
                                    lensExpansion.animateTo(0f, tween(160))
                                    lensPosition.animateTo(
                                        selectedIndex.toFloat(),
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
                                if (targetTab != selectedTab) {
                                    if (settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onSelectTab(targetTab)
                                }
                                scope.launch {
                                    lensExpansion.animateTo(0f, tween(180))
                                }
                                scope.launch {
                                    if (settings.reducedMotion) {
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
                                // Clean tap
                                val tappedIdx = ((down.position.x / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                                val tappedTab = tabs[tappedIdx]
                                scope.launch {
                                    lensExpansion.animateTo(0f, tween(160))
                                }
                                if (tappedTab != selectedTab) {
                                    if (settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(tappedTab)
                                }
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val proximity = NavPhysics.tabProximityWeight(index, lensPosition.value)
                    val isSelected = tab == selectedTab
                    val iconScale = if (settings.reducedMotion) 1f else (1f + 0.09f * proximity)
                    val tint by animateColorAsState(
                        targetValue = if (proximity > 0.5f) colors.accent else colors.textSecondary,
                        animationSpec = tween(140),
                        label = "navTint"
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
                            imageVector = if (proximity > 0.5f) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        if (settings.showNavLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun ClassicBottomNavBar(
    tabs: List<PrimaryTab>,
    selectedTab: PrimaryTab,
    showLabels: Boolean,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = ExecutingTheme.settings.hapticsEnabled

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.borderSubtle)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showLabels) 62.dp else 52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                val tint = if (isSelected) colors.accent else colors.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        }
                        .semantics {
                            selected = isSelected
                            contentDescription = "${tab.label} tab"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    if (showLabels) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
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
