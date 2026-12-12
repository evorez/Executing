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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * EXECUTING Optical Liquid Glass Bottom Navigation Bar.
 *
 * - Selected tab indicator is a refined transparent/softly-frosted optical glass lens
 *   rimmed by the accent color with a subtle outer halo (no solid accent-filled slab).
 * - High-frequency drag state stays inside synchronous [MutableFloatState] and draws in
 *   [Modifier.drawBehind], avoiding coroutine allocation and Compose recomposition during
 *   1:1 finger tracking.
 * - Selected destination commits only once on gesture release.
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
    val colors = ExecutingTheme.colors
    val tabs = PrimaryTab.entries

    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val settledPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensExpansion = remember { Animatable(0f) }

    // High-frequency gesture visual state (no coroutine launch during drag!)
    var isDragging by remember { mutableStateOf(false) }
    val dragPosition = remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val velocityStretch = remember { mutableFloatStateOf(0f) }

    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentReducedMotion by rememberUpdatedState(settings.reducedMotion)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)

    val springStiffness = when {
        settings.reducedMotion -> Spring.StiffnessHigh
        settings.animationIntensity >= 1.1f -> 520f
        settings.animationIntensity <= 0.6f -> 320f
        else -> 440f
    }
    val springDamping = if (settings.reducedMotion) 1.0f else 0.82f

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            if (settings.reducedMotion) {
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
            visualPositionProvider = { if (isDragging) dragPosition.floatValue else settledPosition.value },
            lensExpansionProvider = { lensExpansion.value },
            velocityStretchProvider = { velocityStretch.floatValue },
            showNavLabels = settings.showNavLabels,
            reducedMotion = settings.reducedMotion,
            modifier = pillModifier.pointerInput(tabs.size) {
                val innerPadPx = 6.dp.toPx()
                val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                val tabWidthPx = usableW / tabs.size

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    currentOnInteractionChanged(true)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    val startVisualPos = if (isDragging) dragPosition.floatValue else settledPosition.value
                    val lensCenterX = innerPadPx + tabWidthPx * (startVisualPos + 0.5f)
                    val downTab = (((down.position.x - innerPadPx) / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                    val startedOnSelected = downTab == currentSelectedIndex ||
                        abs(down.position.x - lensCenterX) <= tabWidthPx * 0.65f

                    if (startedOnSelected && !currentReducedMotion) {
                        scope.launch {
                            lensExpansion.animateTo(1f, tween(95))
                        }
                    }

                    var totalDx = 0f
                    var dragged = false
                    var canceled = false
                    var localPos = startVisualPos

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
                            localPos = settledPosition.value
                            dragPosition.floatValue = localPos
                        }

                        if (dragged) {
                            change.consume()
                            localPos = NavPhysics.applyDragDelta(
                                currentPosition = localPos,
                                deltaPx = delta.x,
                                tabWidthPx = tabWidthPx,
                                tabCount = tabs.size
                            )
                            // Synchronous update — zero coroutine spawn per move frame
                            dragPosition.floatValue = localPos
                            velocityStretch.floatValue = (abs(delta.x) / 28f).coerceIn(0f, 0.10f)
                        }
                    }

                    val velocity = velocityTracker.calculateVelocity().x
                    velocityStretch.floatValue = 0f

                    if (canceled) {
                        isDragging = false
                        currentOnInteractionChanged(false)
                        scope.launch {
                            lensExpansion.animateTo(0f, tween(150))
                            settledPosition.snapTo(localPos)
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
                            isDragging = false
                            currentOnInteractionChanged(false)
                            launch { lensExpansion.animateTo(0f, tween(170)) }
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
                        isDragging = false
                        currentOnInteractionChanged(false)
                        val tappedIdx = (((down.position.x - innerPadPx) / tabWidthPx).toInt()).coerceIn(0, tabs.size - 1)
                        val tappedTab = tabs[tappedIdx]
                        scope.launch {
                            lensExpansion.animateTo(0f, tween(140))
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
            val fallbackFill = if (colors.isDark) Color(0xEC1C1C1E) else Color(0xECFFFFFF)
            content(
                Modifier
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
    visualPositionProvider: () -> Float,
    lensExpansionProvider: () -> Float,
    velocityStretchProvider: () -> Float,
    showNavLabels: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val density = LocalDensity.current

    // Cached lens styling resources (rebuilt only on theme/color change, not per frame)
    val lensFillBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.025f))
            } else {
                listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.35f))
            }
        )
    }
    val ringStrokeBrush = remember(colors.accent, colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                colors.accent,
                colors.accent.copy(alpha = 0.72f),
                colors.accent.copy(alpha = 0.90f)
            )
        )
    }
    val specularBrush = remember(colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.34f else 0.85f),
                Color.Transparent
            )
        )
    }
    val outerHaloColor = remember(colors.accent, colors.isDark) {
        colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.13f)
    }
    val ringStrokeWidthPx = with(density) { 1.5.dp.toPx() }
    val outerHaloWidthPx = with(density) { 3.5.dp.toPx() }
    val specStrokeWidthPx = with(density) { 0.65.dp.toPx() }
    val innerPadPx = with(density) { 6.dp.toPx() }
    val vertPadPx = with(density) { 10.dp.toPx() }
    val expHeightPx = with(density) { 2.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier.drawBehind {
            val pos = visualPositionProvider()
            val exp = lensExpansionProvider()
            val stretch = velocityStretchProvider()

            val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
            val tabWidthPx = usableW / tabs.size

            val lensWidthPx = (tabWidthPx * (0.92f + 0.05f * exp + stretch))
                .coerceAtMost(usableW)
            val lensCenterX = innerPadPx + tabWidthPx * (pos + 0.5f)
            val lensCenterY = size.height / 2f
            val lensHeightPx = (size.height - vertPadPx + expHeightPx * exp).coerceAtLeast(24f)

            val left = (lensCenterX - lensWidthPx / 2f).coerceIn(
                innerPadPx,
                size.width - innerPadPx - lensWidthPx
            )
            val top = (lensCenterY - lensHeightPx / 2f).coerceAtLeast(4f)
            val radius = lensHeightPx / 2f
            val cr = CornerRadius(radius, radius)
            val topLeft = Offset(left, top)
            val rectSize = Size(lensWidthPx, lensHeightPx)

            // 1. Subtle outward accent halo around the selected lens
            drawRoundRect(
                color = outerHaloColor,
                topLeft = Offset(left - 1.5f, top - 1.5f),
                size = Size(lensWidthPx + 3f, lensHeightPx + 3f),
                cornerRadius = cr,
                style = Stroke(width = outerHaloWidthPx)
            )

            // 2. Neutral translucent/softly frosted interior (no solid accent slab)
            drawRoundRect(
                brush = lensFillBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = cr
            )

            // 3. Crisp capsule-shaped accent optical ring
            drawRoundRect(
                brush = ringStrokeBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = cr,
                style = Stroke(width = ringStrokeWidthPx)
            )

            // 4. Thin optical specular reflection edge
            drawRoundRect(
                brush = specularBrush,
                topLeft = Offset(left + 1f, top + 1f),
                size = Size((lensWidthPx - 2f).coerceAtLeast(1f), (lensHeightPx - 2f).coerceAtLeast(1f)),
                cornerRadius = cr,
                style = Stroke(width = specStrokeWidthPx)
            )
        }
    ) {
        val activeColor = colors.textPrimary
        val inactiveColor = if (colors.isDark) Color(0xFFB5BAC7) else Color(0xFF5A606E)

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
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = null,
                        tint = if (isSelected) activeColor else inactiveColor,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                val pos = visualPositionProvider()
                                val prox = NavPhysics.tabProximityWeight(index, pos)
                                val sc = if (reducedMotion) 1f else (0.98f + 0.06f * prox)
                                scaleX = sc
                                scaleY = sc
                                alpha = 0.78f + 0.22f * prox
                            }
                    )
                    if (showNavLabels) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.2.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) activeColor else inactiveColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
