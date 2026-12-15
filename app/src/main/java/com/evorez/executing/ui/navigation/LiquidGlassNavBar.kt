package com.evorez.executing.ui.navigation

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
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private class NavGestureState(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = mutableFloatStateOf(initialPos)
    val dragStretch = mutableFloatStateOf(0f)
    val dragBend = mutableFloatStateOf(0f)
}

/**
 * Crisp custom line icons matching the frosted capsule navbar design:
 * - [Home]: Soft rounded gable roof + arched doorway cutout
 * - [Habits]: Uniform outline circle + rounded checkmark
 * - [Planner]: Rounded calendar frame + twin top rings + 3x2 dot grid
 * - [Insights]: 4 ascending vertical rounded bars
 */
object ExecutingNavbarIcons {
    val Home: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.6f, 10.6f)
                lineTo(11.1f, 4.2f)
                quadTo(12f, 3.4f, 12.9f, 4.2f)
                lineTo(20.4f, 10.6f)
                quadTo(21f, 11.2f, 21f, 12.0f)
                lineTo(21f, 18.2f)
                quadTo(21f, 20.2f, 19f, 20.2f)
                lineTo(15.1f, 20.2f)
                lineTo(15.1f, 15.8f)
                quadTo(15.1f, 13.7f, 13.3f, 13.7f)
                lineTo(10.7f, 13.7f)
                quadTo(8.9f, 13.7f, 8.9f, 15.8f)
                lineTo(8.9f, 20.2f)
                lineTo(5f, 20.2f)
                quadTo(3f, 20.2f, 3f, 18.2f)
                lineTo(3f, 12.0f)
                quadTo(3f, 11.2f, 3.6f, 10.6f)
                close()
            }
        }.build()
    }

    val Habits: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarHabits",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                arcTo(8.8f, 8.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 3.2f)
                close()
                moveTo(8.4f, 12.2f)
                lineTo(10.9f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
        }.build()
    }

    val Planner: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarPlanner",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Rounded outer calendar body
                moveTo(6.2f, 5.5f)
                lineTo(17.8f, 5.5f)
                quadTo(20.5f, 5.5f, 20.5f, 8.2f)
                lineTo(20.5f, 17.5f)
                quadTo(20.5f, 20.2f, 17.8f, 20.2f)
                lineTo(6.2f, 20.2f)
                quadTo(3.5f, 20.2f, 3.5f, 17.5f)
                lineTo(3.5f, 8.2f)
                quadTo(3.5f, 5.5f, 6.2f, 5.5f)
                close()
                // Two top ring lugs
                moveTo(8.3f, 3.3f)
                lineTo(8.3f, 6.4f)
                moveTo(15.7f, 3.3f)
                lineTo(15.7f, 6.4f)
            }
            // 3x2 grid of crisp calendar dots
            val xs = listOf(7.8f, 12.0f, 16.2f)
            val ys = listOf(11.3f, 15.3f)
            for (y in ys) {
                for (x in xs) {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(x, y - 1.0f)
                        arcTo(1.0f, 1.0f, 0f, true, true, x - 0.01f, y - 1.0f)
                        close()
                    }
                }
            }
        }.build()
    }

    val Insights: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarInsights",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.3f, 16.4f)
                lineTo(5.3f, 19.3f)
                moveTo(9.7f, 13.0f)
                lineTo(9.7f, 19.3f)
                moveTo(14.3f, 9.4f)
                lineTo(14.3f, 19.3f)
                moveTo(18.7f, 5.4f)
                lineTo(18.7f, 19.3f)
            }
        }.build()
    }
}

/**
 * EXECUTING Universal Liquid Glass Navigation Bar (Basic Appearance wrapper).
 * Delegates directly to [SharedLiquidGlassPillEngine] so Basic and all 8 Special Editions
 * share the single authoritative optical Liquid Glass engine.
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
    val items = remember(tabs) {
        tabs.map { tab ->
            EditionNavItem(
                label = tab.label,
                selectedIcon = tab.unselectedIcon,
                unselectedIcon = tab.unselectedIcon
            )
        }
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val inactiveColor = if (colors.isDark) Color(0xFFB5BAC7) else Color(0xFF2D323C)
    val capsuleShape = RoundedCornerShape(ExecutingRadii.pill)
    val navHeight = EditionNavbarLayout.pillHeightDp(settings.showNavLabels).dp

    val pillContent: @Composable (Modifier) -> Unit = { pillModifier ->
        SharedLiquidGlassPillEngine(
            items = items,
            selectedIndex = selectedIndex,
            onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
            accentColor = colors.accent,
            activeContentColor = colors.accent,
            inactiveContentColor = inactiveColor,
            liteLensFillColor = colors.accentSoft,
            liteLensBorderColor = colors.accent.copy(alpha = 0.35f),
            showLabels = settings.showNavLabels,
            onInteractionChanged = onInteractionChanged,
            modifier = pillModifier
        )
    }

    if (useExternalGlassSurface) {
        pillContent(
            modifier
                .fillMaxSize()
                .background(Color.Transparent)
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = EditionNavbarLayout.HorizontalMarginDp,
                    end = EditionNavbarLayout.HorizontalMarginDp,
                    bottom = EditionNavbarLayout.PillBottomMarginDp
                ),
            contentAlignment = Alignment.Center
        ) {
            val blurFallbackMod = LiquidGlassShader.createBackdropBlurModifier(
                enabled = !ExecutingTheme.resolved.liteMode && ExecutingTheme.resolved.glassEnabled,
                radiusPx = 22f
            )
            pillContent(
                Modifier
                    .widthIn(max = EditionNavbarLayout.MaxWidthDp)
                    .fillMaxWidth()
                    .height(navHeight)
                    .shadow(
                        elevation = if (colors.isDark) 16.dp else 12.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.14f)
                    )
                    .clip(capsuleShape)
                    .then(blurFallbackMod)
                    .background(
                        brush = if (ExecutingTheme.resolved.liteMode) {
                            Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surfaceElevated))
                        } else if (colors.isDark) {
                            Brush.verticalGradient(listOf(Color(0xB8181C28), Color(0x9C121622)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xD8FFFFFF), Color(0xBCEDF1F5)))
                        },
                        shape = capsuleShape
                    )
                    .border(
                        width = 1.05.dp,
                        brush = Brush.verticalGradient(
                            colors = if (colors.isDark) {
                                listOf(Color(0x5AFFFFFF), Color(0x22FFFFFF), Color(0x34FFFFFF))
                            } else {
                                listOf(Color(0xFCFFFFFF), Color(0xCCFFFFFF), Color(0xEBFFFFFF))
                            }
                        ),
                        shape = capsuleShape
                    )
            )
        }
    }
}

/**
 * Single authoritative Liquid Glass pill engine shared across Basic Appearance and all Special Editions.
 *
 * Restores the original EXECUTING Liquid Glass experience:
 * - Immediate 1:1 horizontal finger tracking ([NavPhysics]) without premature tab switching.
 * - Velocity-aware spring settling with elastic squash-and-stretch + bendy directional shear.
 * - AGSL RuntimeShader optical refraction over tab icons/labels on Android 13+ during interaction.
 * - Multi-layer optical glass lens: exterior accent glow, translucent optical interior + optional
 *   edition tint glaze, upper specular highlight dome, crisp accent-colored outer ring, and inner catchlight.
 * - Clean Lite Mode bypass: lightweight opaque active capsule with zero blur/refraction/glow.
 */
@Composable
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
    editionLensTintBrush: Brush? = null,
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

    // Cached frosted-bubble lens brushes & strokes (exact match to 1792.png)
    val lensFillBrush = remember(isDark, accentColor) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.07f),
                    accentColor.copy(alpha = 0.22f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.34f),
                    accentColor.copy(alpha = 0.16f)
                )
            }
        )
    }
    val dropletDomeBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.24f else 0.74f),
                Color.Transparent
            )
        )
    }
    val ringStrokeBrush = remember(isDark, accentColor) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.44f),
                    accentColor.copy(alpha = 0.34f),
                    accentColor.copy(alpha = 0.56f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    accentColor.copy(alpha = 0.22f),
                    accentColor.copy(alpha = 0.44f)
                )
            }
        )
    }
    val specularBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.38f else 0.94f),
                Color.Transparent
            )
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
    val glowExpandPx = with(density) { 2.0.dp.toPx() }
    val domeInsetXPx = with(density) { 6.dp.toPx() }
    val domeInsetYPx = with(density) { 1.5.dp.toPx() }
    val maxLensRadiusPx = with(density) { lensCornerRadius.toPx() }

    val composeSkewMatrix = remember { Matrix() }
    val cachedLensShader = remember { LiquidGlassShader.createRefractionShaderOrNull() }

    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = labelFontSize,
        letterSpacing = 0.1.sp
    )

    val refractionModifier = LiquidGlassShader.createDynamicLensRefractionModifier(
        enabled = !useLitePill && !reduceMotion,
        cachedShader = cachedLensShader,
        lensCenterXProvider = { sz ->
            val usableW = (sz.width - innerPadPx * 2f).coerceAtLeast(1f)
            val tabWidthPx = usableW / items.size
            innerPadPx + tabWidthPx * (visualPosProvider() + 0.5f)
        },
        lensCenterYProvider = { sz -> sz.height / 2f },
        lensHalfWidthProvider = { sz ->
            val usableW = (sz.width - innerPadPx * 2f).coerceAtLeast(1f)
            val tabWidthPx = usableW / items.size
            val exp = expansionProvider()
            val stretch = stretchProvider()
            ((tabWidthPx * (0.91f + 0.06f * exp + stretch)).coerceAtMost(usableW)) * 0.5f
        },
        lensHalfHeightProvider = { sz ->
            val exp = expansionProvider()
            val stretch = stretchProvider()
            val squashScale = (1f - stretch * 0.26f).coerceIn(0.84f, 1f)
            (((sz.height - vertPadPx + expHeightPx * exp) * squashScale).coerceAtLeast(24f)) * 0.5f
        },
        strengthProvider = {
            val exp = expansionProvider()
            val stretch = stretchProvider()
            ((0.36f * exp + stretch * 3.1f).coerceIn(0f, 1.0f)) *
                resolved.effectiveGlassIntensity.coerceAtLeast(0.45f)
        },
        velocityTiltProvider = {
            (bendProvider() * 1.15f).coerceIn(-0.24f, 0.24f)
        }
    )

    Box(
        modifier = modifier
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

                val skewX = (-bend * 0.45f).coerceIn(-0.11f, 0.11f)
                val drawLensLayers: () -> Unit = {
                    val glowAlpha = ((if (isDark) 0.34f else 0.25f) + 0.08f * exp + stretch * 0.22f)
                        .coerceIn(0f, 0.48f)

                    // 1. Soft accent mist radiating from the bottom-center of the active pill (1792.png)
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = glowAlpha),
                                accentColor.copy(alpha = glowAlpha * 0.40f),
                                Color.Transparent
                            ),
                            center = Offset(lensCenterX, top + lensHeightPx * 0.88f),
                            radius = maxOf(lensWidthPx * 0.78f, lensHeightPx * 1.15f)
                        ),
                        topLeft = Offset(left - glowExpandPx * 2.5f, top - glowExpandPx),
                        size = Size(lensWidthPx + glowExpandPx * 5f, lensHeightPx + glowExpandPx * 3.5f),
                        cornerRadius = CornerRadius(radius + glowExpandPx * 2.5f, radius + glowExpandPx * 2.5f)
                    )

                    // 2. Translucent milky frosted glass bubble + radial bottom-center tint mist
                    drawRoundRect(
                        brush = lensFillBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                                accentColor.copy(alpha = if (isDark) 0.10f else 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(lensCenterX, top + lensHeightPx * 0.86f),
                            radius = maxOf(lensWidthPx * 0.65f, lensHeightPx * 0.85f)
                        ),
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    if (editionLensTintBrush != null) {
                        drawRoundRect(
                            brush = editionLensTintBrush,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = cr,
                            alpha = if (isDark) 0.14f else 0.10f
                        )
                    }

                    // 3. Upper droplet specular highlight dome
                    val domeW = (lensWidthPx - domeInsetXPx * 2f).coerceAtLeast(1f)
                    val domeH = (lensHeightPx * 0.42f).coerceAtLeast(1f)
                    drawRoundRect(
                        brush = dropletDomeBrush,
                        topLeft = Offset(left + domeInsetXPx, top + domeInsetYPx),
                        size = Size(domeW, domeH),
                        cornerRadius = CornerRadius(domeH * 0.5f, domeH * 0.5f)
                    )

                    // 4. Delicate 1dp frosted glass rim around the active pill
                    drawRoundRect(
                        brush = ringStrokeBrush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = ringStroke
                    )

                    // 5. Inner optical specular rim catchlight
                    drawRoundRect(
                        brush = specularBrush,
                        topLeft = Offset(left + 1f, top + 1f),
                        size = Size((lensWidthPx - 2f).coerceAtLeast(1f), (lensHeightPx - 2f).coerceAtLeast(1f)),
                        cornerRadius = cr,
                        style = specStroke
                    )
                }

                if (abs(skewX) > 0.002f) {
                    composeSkewMatrix.reset()
                    composeSkewMatrix.values[Matrix.SkewX] = skewX
                    composeSkewMatrix.values[Matrix.TranslateX] = -skewX * lensCenterY
                    withTransform({ transform(composeSkewMatrix) }) {
                        drawLensLayers()
                    }
                } else {
                    drawLensLayers()
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp)
                .then(refractionModifier),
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
                    // Inactive layer (crossfades cleanly as liquid lens slides over)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer {
                            val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
                            val exp = expansionProvider()
                            val sc = if (reduceMotion) 1f else (1f + 0.05f * prox + 0.03f * exp * prox)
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

                    // Active layer (morphs in smoothly as liquid lens arrives)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer {
                            val prox = NavPhysics.tabProximityWeight(index, visualPosProvider())
                            val exp = expansionProvider()
                            val sc = if (reduceMotion) 1f else (1f + 0.05f * prox + 0.03f * exp * prox)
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
