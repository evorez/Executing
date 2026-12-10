package com.executing.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as NativePaint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.ui.components.EvoGeometry
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.motion.rememberReducedMotion
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * An independent Compose implementation of the interaction language in MeeTube's GlassView,
 * NavLens and GlassNavBar. No GPL source is included: the spring, lens geometry, backdrop
 * capture and AGSL refraction below were written for EXECUTING against the public behaviour
 * of those components (blur/saturation, swollen capsule, glide, settle and edge refraction).
 */

private const val MeeTubeNavMaxWidthDp = 480
private const val MeeTubeNavOuterHeightDp = 68
private const val MeeTubeNavInnerHeightDp = 56
private const val MeeTubeNavPaddingDp = 6
private const val MeeTubeNavSelectedInsetDp = 4
private const val MeeTubeNavCornerDp = 34
private const val MeeTubeNavBlurDp = 3f
private const val MeeTubeNavRefractionDp = 24f
private const val MeeTubeNavSaturation = 1.5f
private val MeeTubeNavTintDark = 0x66121212.toInt()
private val MeeTubeNavTintLight = 0x66FAFAFA.toInt()
private val MeeTubeNavFallbackDark = 0xEB121212.toInt()
private val MeeTubeNavFallbackLight = 0xEBFAFAFA.toInt()
private const val MeeTubeLensZoom = 1.12f
private const val MeeTubeLensRefractionDp = 16f
private const val MeeTubeLensFrost = 0.06f
private const val MeeTubeNoiseAlpha = 10 / 255f
private const val MeeTubeGrowMs = 90f
private const val MeeTubeGlideDelayMs = 16f
private const val MeeTubeSettleMs = 140f
private const val MeeTubeStretch = 0.26f

private val MeeTubeEmphasizedDecelerate = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val MeeTubeStandard = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val MeeTubeOvershoot = androidx.compose.animation.core.Easing { t ->
    val x = t - 1f
    x * x * (3f * x + 2f) + 1f
}

/** The content behind the floating navigation, recorded once per draw and never recursively. */
internal class MeeTubeBackdrop {
    var layer: GraphicsLayer? = null
    var originInRoot: Offset = Offset.Zero
}

private val LocalMeeTubeBackdrop = staticCompositionLocalOf<MeeTubeBackdrop?> { null }

/**
 * Records normal page content into [MeeTubeBackdrop] and places the floating navigation above it.
 * The nav is deliberately outside the recorder so blur can never feed back into itself.
 */
@Composable
internal fun MeeTubeBackdropHost(
    modifier: Modifier = Modifier,
    floating: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    val backdrop = remember { MeeTubeBackdrop() }
    val ground = LocalExecutingTokens.current.background
    val groundState = rememberUpdatedState(ground)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { backdrop.originInRoot = it.positionInRoot() }
                .drawWithCache {
                    val slot = object {
                        var layer: GraphicsLayer? = null
                    }
                    onDrawWithContent {
                        val native = drawContext.canvas.nativeCanvas
                        val width = size.width.roundToInt()
                        val height = size.height.roundToInt()
                        if (Build.VERSION.SDK_INT >= 31 && native.isHardwareAccelerated && width > 0 && height > 0) {
                            val layer = slot.layer ?: obtainGraphicsLayer().also { slot.layer = it }
                            val recorded = runCatching {
                                layer.record(
                                    density = this,
                                    layoutDirection = layoutDirection,
                                    size = IntSize(width, height),
                                ) {
                                    drawRect(groundState.value)
                                    this@onDrawWithContent.drawContent()
                                }
                            }
                            backdrop.layer = if (recorded.isSuccess) layer else null
                            if (recorded.isSuccess) drawLayer(layer) else drawContent()
                        } else {
                            backdrop.layer = null
                            drawContent()
                        }
                    }
                },
        ) {
            content()
        }
        CompositionLocalProvider(LocalMeeTubeBackdrop provides backdrop) {
            Box(Modifier.fillMaxSize(), content = floating)
        }
    }
}

private data class LensFrame(
    val visible: Boolean = false,
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val width: Float = 0f,
    val height: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val alpha: Float = 0f,
    val magnify: Float = 1f,
)

private data class LensMetrics(
    val pillWidth: Float,
    val pillHeight: Float,
    val tabWidth: Float,
    val tabHeight: Float,
    val barPadding: Float,
    val barRadius: Float,
    val lensWidth: Float,
    val lensHeight: Float,
)

/** A damped spring evaluated analytically, so glide timing and speed share the same curve. */
private class LensSpring(
    from: Float,
    to: Float,
    velocity: Float,
    stiffness: Float,
    dampingRatio: Float,
    precision: Float,
) {
    private val from = from
    private val to = to
    private val x0 = (from - to).toDouble()
    private val v0 = velocity.toDouble()
    private val omega = sqrt(stiffness.toDouble())
    private val zeta = dampingRatio.toDouble()
    val durationMs: Long

    init {
        var settled = 0L
        if (abs(to - from) > 0.000001f) {
            for (ms in 1..2000) {
                if (abs(offset(ms / 1000.0)) > precision) settled = ms.toLong()
            }
        }
        durationMs = settled
    }

    private fun offset(t: Double): Double {
        if (zeta < 1.0) {
            val damped = omega * sqrt(1.0 - zeta * zeta)
            return exp(-zeta * omega * t) * (
                x0 * kotlin.math.cos(damped * t) +
                    (v0 + zeta * omega * x0) / damped * sin(damped * t)
                )
        }
        return (x0 + (v0 + omega * x0) * t) * exp(-omega * t)
    }

    fun interpolation(input: Float): Float {
        if (input >= 1f || durationMs == 0L) return 1f
        val value = to + offset(input * durationMs / 1000.0)
        return ((value - from) / (to - from)).toFloat()
    }
}

private class NavLensController(
    private val scope: CoroutineScope,
    private val density: Float,
) {
    private val frameState = mutableStateOf(LensFrame())
    var frame: LensFrame
        get() = frameState.value
        private set(value) {
            frameState.value = value
            EvoGeometry.flag("evo-nav-state", "frameWrite", true)
            EvoGeometry.flag("evo-nav-state", "frameWriteVisible", value.visible)
            if (!value.visible) EvoGeometry.flag("evo-nav-state", "frameHiddenWrite", true)
        }
    var barScaleX by mutableStateOf(1f)
        private set
    var barScaleY by mutableStateOf(1f)
        private set
    var barTranslationX by mutableStateOf(0f)
        private set
    var highlightSuppressed by mutableStateOf(false)
        private set
    val isDragging: Boolean
        get() = dragging

    private var lensJob: Job? = null
    private var motionJob: Job? = null
    private var dragGrowthJob: Job? = null
    private var dragging = false

    fun dragStart(
        metrics: LensMetrics,
        centerX: Float,
        reducedMotion: Boolean,
        lensSupported: Boolean,
    ) {
        val wasDragging = dragging
        dragging = true
        if (!wasDragging) {
            lensJob?.cancel()
            motionJob?.cancel()
            dragGrowthJob?.cancel()
            if (lensSupported && !reducedMotion) {
                val startScaleX = if (frame.visible) frame.scaleX else (metrics.tabWidth - 4f * density) / metrics.lensWidth
                val startScaleY = if (frame.visible) frame.scaleY else metrics.tabHeight / metrics.lensHeight
                frame = LensFrame(
                    visible = true,
                    centerX = centerX,
                    centerY = metrics.pillHeight / 2f,
                    width = metrics.lensWidth,
                    height = metrics.lensHeight,
                    scaleX = startScaleX,
                    scaleY = startScaleY,
                    alpha = 1f,
                    magnify = MeeTubeLensZoom,
                )
                highlightSuppressed = true
                dragGrowthJob = scope.launch {
                    val started = withFrameNanos { it }
                    while (true) {
                        val now = withFrameNanos { it }
                        val t = ((now - started) / 1_000_000f / MeeTubeGrowMs).coerceIn(0f, 1f)
                        val eased = MeeTubeEmphasizedDecelerate.transform(t)
                        val current = frame
                        frame = current.copy(
                            scaleX = lerp(startScaleX, 1f, eased),
                            scaleY = lerp(startScaleY, 1f, eased),
                            alpha = 1f,
                            magnify = MeeTubeLensZoom,
                        )
                        if (t >= 1f) break
                    }
                }
            } else {
                frame = LensFrame()
                highlightSuppressed = false
            }
            popBar(true, reducedMotion)
        }
        if (frame.visible) {
            frame = frame.copy(centerX = centerX)
        }
    }

    fun dragTo(centerX: Float) {
        if (frame.visible) frame = frame.copy(centerX = centerX)
    }

    fun release(
        metrics: LensMetrics,
        fromX: Float,
        targetIndex: Int,
        reducedMotion: Boolean,
        lensSupported: Boolean,
    ) {
        dragging = false
        dragGrowthJob?.cancel()
        val targetX = metrics.barPadding + metrics.tabWidth * (targetIndex + 0.5f)
        if (lensSupported && !reducedMotion) {
            play(metrics, fromX, targetX, grown = true)
        } else {
            frame = LensFrame()
            highlightSuppressed = false
        }
        popBar(false, reducedMotion)
    }

    fun nudge(direction: Int) {
        jiggle(direction)
    }

    fun tap(
        metrics: LensMetrics,
        fromIndex: Int,
        toIndex: Int,
        reducedMotion: Boolean,
        lensSupported: Boolean,
    ) {
        if (fromIndex == toIndex) return
        val fromX = if (frame.visible) frame.centerX else metrics.barPadding + metrics.tabWidth * (fromIndex + 0.5f)
        val toX = metrics.barPadding + metrics.tabWidth * (toIndex + 0.5f)
        if (lensSupported && !reducedMotion) {
            jiggle(if (toX > fromX) 1 else -1)
            play(metrics, fromX, toX, grown = false)
        } else {
            frame = LensFrame()
            highlightSuppressed = false
            if (!reducedMotion) jiggle(if (toX > fromX) 1 else -1)
        }
    }

    private fun popBar(out: Boolean, reducedMotion: Boolean) {
        motionJob?.cancel()
        val fromX = barScaleX
        val fromY = barScaleY
        val target = if (out) 1.06f else 1f
        if (reducedMotion) {
            barScaleX = 1f
            barScaleY = 1f
            barTranslationX = 0f
            return
        }
        val spring = LensSpring(0f, 1f, 0f, 420f, 0.38f, 0.002f)
        motionJob = scope.launch {
            val started = withFrameNanos { it }
            val duration = max(1L, spring.durationMs)
            while (true) {
                val now = withFrameNanos { it }
                val elapsed = (now - started) / 1_000_000f
                val t = (elapsed / duration).coerceIn(0f, 1f)
                val p = spring.interpolation(t)
                barScaleX = lerp(fromX, target, p)
                barScaleY = lerp(fromY, target, p)
                if (t >= 1f) break
            }
        }
    }

    private fun jiggle(direction: Int) {
        motionJob?.cancel()
        val fromX = barScaleX
        val fromY = barScaleY
        val lean = 6f * density * direction
        motionJob = scope.launch {
            val started = withFrameNanos { it }
            val duration = 700f
            while (true) {
                val now = withFrameNanos { it }
                val t = ((now - started) / 1_000_000f / duration).coerceIn(0f, 1f)
                val popped = exp(-6.0 * t).toFloat()
                val wobble = (exp(-4.2 * t) * sin(2.0 * Math.PI * 2.25 * t)).toFloat()
                barScaleX = (1f + (fromX - 1f) * popped) * (1f + 0.028f * wobble)
                barScaleY = (1f + (fromY - 1f) * popped) * (1f - 0.04f * wobble)
                barTranslationX = lean * (exp(-3.5 * t) * sin(2.0 * Math.PI * 1.4 * t)).toFloat()
                if (t >= 1f) break
            }
            barScaleX = 1f
            barScaleY = 1f
            barTranslationX = 0f
        }
    }

    private fun play(metrics: LensMetrics, fromX: Float, toX: Float, grown: Boolean) {
        lensJob?.cancel()
        val glide = LensSpring(0f, 1f, 0f, 1000f, 0.82f, 0.004f)
        val glideMs = max(1L, glide.durationMs)
        var peakSpeed = 0.001f
        for (i in 1 until 40) {
            peakSpeed = max(peakSpeed, springSpeed(glide, i / 40f))
        }
        val topSpeed = peakSpeed
        val reach = min(1f, abs(toX - fromX) / max(1f, metrics.tabWidth))
        val settleAt = MeeTubeGlideDelayMs + glideMs * 0.7f
        val total = settleAt + MeeTubeSettleMs
        val restScaleX = (metrics.tabWidth - 4f * density) / metrics.lensWidth
        val restScaleY = metrics.tabHeight / metrics.lensHeight
        highlightSuppressed = true
        frame = frame.copy(
            visible = true,
            centerY = metrics.pillHeight / 2f,
            width = metrics.lensWidth,
            height = metrics.lensHeight,
        )
        lensJob = scope.launch {
            val started = withFrameNanos { it }
            var handedBack = false
            while (true) {
                val now = withFrameNanos { it }
                val ms = (now - started) / 1_000_000f
                val grow = if (grown) 1f else MeeTubeEmphasizedDecelerate.transform((ms / MeeTubeGrowMs).coerceIn(0f, 1f))
                val travel = ((ms - MeeTubeGlideDelayMs) / glideMs).coerceIn(0f, 1f)
                val settle = MeeTubeStandard.transform(((ms - settleAt) / MeeTubeSettleMs).coerceIn(0f, 1f))
                if (settle > 0f && !handedBack) {
                    handedBack = true
                    highlightSuppressed = false
                }
                val presence = grow * (1f - settle)
                val speed = if (travel <= 0f || travel >= 1f) {
                    0f
                } else {
                    min(1f, springSpeed(glide, travel) / topSpeed) * reach
                }
                frame = LensFrame(
                    visible = true,
                    centerX = fromX + (toX - fromX) * glide.interpolation(travel),
                    centerY = metrics.pillHeight / 2f,
                    width = metrics.lensWidth,
                    height = metrics.lensHeight,
                    scaleX = lerp(restScaleX, 1f, presence) * (1f + MeeTubeStretch * speed),
                    scaleY = lerp(restScaleY, 1f, presence) * (1f - MeeTubeStretch / 3f * speed),
                    alpha = (presence * 1.6f).coerceIn(0f, 1f),
                    magnify = lerp(1f, MeeTubeLensZoom, presence),
                )
                if (ms >= total) break
            }
            frame = LensFrame()
            highlightSuppressed = false
        }
    }
}

private fun springSpeed(spring: LensSpring, t: Float): Float {
    val d = 0.01f
    return abs(spring.interpolation(min(1f, t + d)) - spring.interpolation(max(0f, t - d)))
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@Composable
internal fun MeeTubeBottomNavigation(
    destinations: List<EvoDestination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val controller = remember(density) { NavLensController(scope, density) }
    val count = destinations.size.coerceAtLeast(1)
    val safeSelected = selected.coerceIn(0, count - 1)
    EvoGeometry.flag("evo-nav-state", "param$selected", true)
    EvoGeometry.flag("evo-nav-state", "selected$safeSelected", true)
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var dragCenterX by remember { mutableStateOf(0f) }
    var hoveredIndex by remember { mutableStateOf<Int?>(null) }
    val lensSupported = Build.VERSION.SDK_INT >= 33 && !reducedMotion
    EvoGeometry.flag("evo-nav-state", "reducedMotion", reducedMotion)
    // Read lens state in this restartable scope so drag updates invalidate the navigation.
    val lens = controller.frame
    EvoGeometry.flag("evo-nav-state", "lens", lens.visible)
    EvoGeometry.flag("evo-nav-state", "highlightSuppressed", controller.highlightSuppressed)
    // MeeTube's item background belongs to the selected tab. On older devices (no lens), dragging
    // still pops the tabs but leaves the pill on the current selection until the tab actually changes.
    val indicatorPosition = safeSelected.toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = MeeTubeNavMaxWidthDp.dp)
                .fillMaxWidth()
                .height(MeeTubeNavOuterHeightDp.dp)
                .evoGeometry("evo-bar-container", clipBounds = false)
                .semantics { contentDescription = "Primary navigation" },
        ) {
            val innerWidth = (maxWidth - (MeeTubeNavPaddingDp * 2).dp).coerceAtLeast(0.dp)
            val tabWidth = innerWidth / count
            val tabWidthPx = tabWidth.value * density
            EvoGeometry.flag("evo-nav-state", "track", tabWidthPx > 0f)
            val barPaddingPx = MeeTubeNavPaddingDp * density
            val metrics = remember(maxWidth, count, density) {
                val innerWidthPx = (maxWidth.value - MeeTubeNavPaddingDp * 2f).coerceAtLeast(0f) * density
                val tabWidthPx = innerWidthPx / count
                val lensHeight = (MeeTubeNavInnerHeightDp + 18f) * density
                LensMetrics(
                    pillWidth = maxWidth.value * density,
                    pillHeight = MeeTubeNavOuterHeightDp * density,
                    tabWidth = tabWidthPx,
                    tabHeight = MeeTubeNavInnerHeightDp * density,
                    barPadding = MeeTubeNavPaddingDp * density,
                    barRadius = MeeTubeNavCornerDp * density,
                    lensWidth = max(tabWidthPx + 24f * density, lensHeight * 1.55f),
                    lensHeight = lensHeight,
                )
            }
            val barLayer = remember { mutableStateOf<GraphicsLayer?>(null) }
            val pillBounds = remember { mutableStateOf<Rect?>(null) }
            val backdrop = LocalMeeTubeBackdrop.current

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = controller.barScaleX
                        scaleY = controller.barScaleY
                        translationX = controller.barTranslationX
                    }
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(MeeTubeNavCornerDp.dp),
                        clip = false,
                    )
                    .onGloballyPositioned { pillBounds.value = Rect(it.positionInRoot(), it.size.toSize()) }
                    .evoGeometry("evo-bottom-nav"),
            ) { MeeTubePill(
                    tokens = tokens,
                    destinations = destinations,
                    metrics = metrics,
                    backdrop = backdrop,
                    barLayer = barLayer,
                    pillBounds = pillBounds.value,
                    sliderPosition = indicatorPosition,
                    count = count,
                    safeSelected = safeSelected,
                    highlightSuppressed = controller.highlightSuppressed,
                    hoveredIndex = hoveredIndex,
                    tabWidth = tabWidth,
                    onSelect = { index ->
                        EvoGeometry.flag("evo-nav-state", "tap", true)
                        EvoGeometry.flag("evo-nav-state", "tap$index", true)
                        dragPosition = null
                        hoveredIndex = null
                        controller.tap(metrics, safeSelected, index, reducedMotion, lensSupported)
                        onSelect(index)
                    },
                    onDragStart = { x ->
                        EvoGeometry.flag("evo-nav-state", "dragStart", true)
                        EvoGeometry.flag("evo-nav-state", "dragTabWidth", tabWidthPx > 0f)
                        if (tabWidthPx > 0f) {
                            val position = navigationPositionForX(x, tabWidthPx, count)
                            dragPosition = position
                            hoveredIndex = navigationTargetForPosition(position, count)
                            val center = barPaddingPx + (position + 0.5f) * tabWidthPx
                            dragCenterX = center
                            controller.dragStart(metrics, center, reducedMotion, lensSupported)
                            EvoGeometry.flag("evo-nav-state", "lensAfterStart", controller.frame.visible)
                            EvoGeometry.flag("evo-nav-state", "draggingAfterStart", controller.isDragging)
                        }
                    },
                    onDrag = { _, dragAmount ->
                        EvoGeometry.flag("evo-nav-state", "dragMove", true)
                        if (tabWidthPx > 0f) {
                            val position = ((dragPosition ?: safeSelected.toFloat()) + dragAmount / tabWidthPx)
                                .coerceIn(0f, (count - 1).toFloat())
                            dragPosition = position
                            hoveredIndex = navigationTargetForPosition(position, count)
                            val center = barPaddingPx + (position + 0.5f) * tabWidthPx
                            dragCenterX = center
                            controller.dragTo(center)
                        }
                    },
                    onDragEnd = {
                        EvoGeometry.flag("evo-nav-state", "dragEnd", true)
                        val targetIndex = navigationTargetForPosition(dragPosition ?: safeSelected.toFloat(), count)
                        dragPosition = null
                        hoveredIndex = null
                        val from = if (controller.frame.visible) controller.frame.centerX else dragCenterX
                        controller.release(metrics, from, targetIndex, reducedMotion, lensSupported)
                        if (targetIndex != safeSelected) {
                            if (!reducedMotion) {
                                val targetX = barPaddingPx + tabWidthPx * (targetIndex + 0.5f)
                                controller.nudge(if (targetX > from) 1 else -1)
                            }
                            onSelect(targetIndex)
                        }
                    },
                    onDragCancel = {
                        EvoGeometry.flag("evo-nav-state", "dragCancel", true)
                        dragPosition = null
                        hoveredIndex = null
                        val from = if (controller.frame.visible) controller.frame.centerX else dragCenterX
                        controller.release(metrics, from, safeSelected, reducedMotion, lensSupported)
                    },
                )
            }

            // Keep the lens in the composition and let its layout/draw blocks observe the
            // animated frame directly. Conditional composition on an animated value can miss
            // the first drag frame (and makes the lens state depend on recomposition).
            MeeTubeLens(
                backdrop = backdrop,
                barLayer = barLayer,
                pillBounds = pillBounds,
                controller = controller,
                metrics = metrics,
                dark = tokens.isDark,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

@Composable
private fun MeeTubePill(
    tokens: com.executing.app.ui.theme.ExecutingTokens,
    destinations: List<EvoDestination>,
    metrics: LensMetrics,
    backdrop: MeeTubeBackdrop?,
    barLayer: androidx.compose.runtime.MutableState<GraphicsLayer?>,
    pillBounds: Rect?,
    sliderPosition: Float,
    count: Int,
    safeSelected: Int,
    highlightSuppressed: Boolean,
    hoveredIndex: Int?,
    tabWidth: androidx.compose.ui.unit.Dp,
    onSelect: (Int) -> Unit,
    onDragStart: (Float) -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val density = LocalDensity.current.density
    val tabWidthPx = tabWidth.value * density
    EvoGeometry.flag("evo-nav-state", "pill$safeSelected", true)
    EvoGeometry.flag("evo-nav-state", "hoveredNull", hoveredIndex == null)
    EvoGeometry.flag("evo-nav-state", "hovered0", hoveredIndex == 0)
    EvoGeometry.flag("evo-nav-state", "hovered2", hoveredIndex == 2)
    val dark = tokens.isDark
    val darkState = rememberUpdatedState(dark)
    val pillBoundsState = rememberUpdatedState(pillBounds)
    val contentColor = if (dark) Color.White else Color.Black
    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val layer = barLayer.value ?: obtainGraphicsLayer().also { barLayer.value = it }
                val cropLayer = obtainGraphicsLayer()
                val path = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, metrics.barRadius, metrics.barRadius)) }
                val effect = if (Build.VERSION.SDK_INT >= 31) {
                    pillEffect(size.width, size.height, metrics.barRadius, density)
                } else null
                EvoGeometry.flag("evo-shader", "pill", effect != null)
                val grain = ShaderBrush(
                    BitmapShader(meeTubeNoiseBitmap(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT),
                )
                onDrawWithContent {
                    val native = drawContext.canvas.nativeCanvas
                    val currentDark = darkState.value
                    val currentBounds = pillBoundsState.value
                    if (native.isHardwareAccelerated && Build.VERSION.SDK_INT >= 31 && effect != null) {
                        val recorded = runCatching {
                            layer.record(
                                density = this,
                                layoutDirection = layoutDirection,
                                size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                            ) {
                                clipPath(path) {
                                    this@onDrawWithContent.drawPillBackdrop(
                                        backdrop = backdrop,
                                        bounds = currentBounds,
                                        effect = effect,
                                        crop = cropLayer,
                                        dark = currentDark,
                                        fallback = false,
                                    )
                                    drawRect(brush = grain, alpha = MeeTubeNoiseAlpha)
                                    this@onDrawWithContent.drawContent()
                                }
                            }
                        }
                        if (recorded.isSuccess) drawLayer(layer) else {
                            clipPath(path) {
                                this@onDrawWithContent.drawPillBackdrop(
                                    backdrop,
                                    currentBounds,
                                    null,
                                    cropLayer,
                                    currentDark,
                                    fallback = true,
                                )
                                drawRect(brush = grain, alpha = MeeTubeNoiseAlpha)
                                this@onDrawWithContent.drawContent()
                            }
                        }
                    } else {
                        clipPath(path) {
                            this@onDrawWithContent.drawPillBackdrop(
                                backdrop,
                                currentBounds,
                                null,
                                cropLayer,
                                currentDark,
                                fallback = true,
                            )
                            drawRect(brush = grain, alpha = MeeTubeNoiseAlpha)
                            this@onDrawWithContent.drawContent()
                        }
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(MeeTubeNavPaddingDp.dp),
        ) {
            if (!highlightSuppressed) {
                Box(
                    Modifier
                        .offset { IntOffset((sliderPosition * tabWidth.toPx()).roundToInt(), 0) }
                        .padding(top = MeeTubeNavSelectedInsetDp.dp, bottom = MeeTubeNavSelectedInsetDp.dp)
                        .size(tabWidth, (MeeTubeNavInnerHeightDp - 2 * MeeTubeNavSelectedInsetDp).dp)
                        .evoGeometry("evo-nav-indicator")
                        .drawWithCache {
                            onDrawWithContent {
                                val currentDark = darkState.value
                                val fill = if (currentDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f)
                                val rim = if (currentDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.20f)
                                drawRoundRect(
                                    color = fill,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                                )
                                drawRoundRect(
                                    color = rim,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                                    style = Stroke(width = density),
                                )
                                drawContent()
                            }
                        },
                )
            }
            Row(
                Modifier
                    .fillMaxSize()
                    .pointerInput(count, tabWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> onDragStart(offset.x) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(change.position.x, dragAmount)
                            },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragCancel,
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val highlighted = if (hoveredIndex != null) hoveredIndex else safeSelected
                destinations.forEachIndexed { index, destination ->
                    val lit = index == highlighted
                    EvoGeometry.flag("evo-nav-$index", "lit", lit)
                    val popped = index == hoveredIndex
                    val pop by animateFloatAsState(
                        targetValue = if (popped) 1.3f else 1f,
                        animationSpec = if (popped) {
                            tween(durationMillis = 240, easing = MeeTubeOvershoot)
                        } else {
                            tween(durationMillis = 180, easing = MeeTubeStandard)
                        },
                        label = "nav-tab-pop",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pop
                                scaleY = pop
                            }
                            .clip(CircleShape)
                            .selectable(
                                selected = index == safeSelected,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .evoGeometry("evo-nav-$index")
                            .semantics { contentDescription = destination.label },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            destination.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            destination.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                EvoGeometry.flag("evo-nav-$index", "truncated", result.hasVisualOverflow)
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun ContentDrawScope.drawPillBackdrop(
    backdrop: MeeTubeBackdrop?,
    bounds: Rect?,
    effect: androidx.compose.ui.graphics.RenderEffect?,
    crop: GraphicsLayer,
    dark: Boolean,
    fallback: Boolean,
) {
    val source = backdrop?.layer
    if (fallback || effect == null || source == null || bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
        drawRect(Color(if (dark) MeeTubeNavFallbackDark else MeeTubeNavFallbackLight))
        return
    }
    crop.renderEffect = effect
    val recorded = runCatching {
        crop.record(
            density = this,
            layoutDirection = layoutDirection,
            size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        ) {
            drawContext.canvas.save()
            drawContext.canvas.translate(
                -(bounds.left - backdrop.originInRoot.x),
                -(bounds.top - backdrop.originInRoot.y),
            )
            drawLayer(source)
            drawContext.canvas.restore()
        }
    }
    if (recorded.isSuccess) {
        drawLayer(crop)
        drawRect(Color(if (dark) MeeTubeNavTintDark else MeeTubeNavTintLight))
    } else {
        drawRect(Color(if (dark) MeeTubeNavFallbackDark else MeeTubeNavFallbackLight))
    }
}

private fun pillEffect(
    width: Float,
    height: Float,
    radius: Float,
    density: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val blur = MeeTubeNavBlurDp * density
    val matrix = ColorMatrix().apply { setSaturation(MeeTubeNavSaturation) }
    val frost = RenderEffect.createBlurEffect(
        blur,
        blur,
        RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)),
        Shader.TileMode.CLAMP,
    )
    if (Build.VERSION.SDK_INT < 33 || width <= 0f || height <= 0f) {
        frost
    } else {
        runCatching {
            val shader = RuntimeShader(LIQUID_REFRACTION_AGSL)
            val bend = MeeTubeNavRefractionDp * density
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("radius", min(radius, min(width, height) / 2f))
            shader.setFloatUniform("band", bend)
            shader.setFloatUniform("amount", -bend)
            shader.setFloatUniform("depthEffect", 1f)
            shader.setFloatUniform("dispersion", 1f)
            RenderEffect.createChainEffect(
                RenderEffect.createRuntimeShaderEffect(shader, "content"),
                frost,
            )
        }.getOrDefault(frost)
    }
}.getOrNull()?.asComposeRenderEffect()

@Composable
private fun MeeTubeLens(
    backdrop: MeeTubeBackdrop?,
    barLayer: androidx.compose.runtime.State<GraphicsLayer?>,
    pillBounds: androidx.compose.runtime.State<Rect?>,
    controller: NavLensController,
    metrics: LensMetrics,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val darkState = rememberUpdatedState(dark)
    Layout(
        modifier = modifier,
        content = {
            Box(
                Modifier
                    .graphicsLayer {
                val current = controller.frame
                scaleX = current.scaleX
                scaleY = current.scaleY
                alpha = current.alpha
            }
            .evoGeometry("evo-nav-lens", clipBounds = false)
            .drawWithCache {
                val layer = obtainGraphicsLayer()
                val effect = if (Build.VERSION.SDK_INT >= 33) {
                    lensEffect(size.width, size.height, min(size.width, size.height) / 2f, density)
                } else null
                EvoGeometry.flag("evo-shader", "lens", effect != null)
                val lensRadius = min(size.width, size.height) / 2f
                val lensPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            0f,
                            0f,
                            size.width,
                            size.height,
                            lensRadius,
                            lensRadius,
                        ),
                    )
                }
                val barPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            0f,
                            0f,
                            metrics.pillWidth,
                            metrics.pillHeight,
                            metrics.barRadius,
                            metrics.barRadius,
                        ),
                    )
                }
                val rimPaint = if (Build.VERSION.SDK_INT >= 33) lensRimPaint(size.width, size.height, density) else null
                val fallbackRim = androidx.compose.ui.graphics.Brush.linearGradient(
                    0f to Color(0x66FFFFFF.toInt()),
                    0.35f to Color(0x14FFFFFF.toInt()),
                    0.7f to Color(0x0AFFFFFF.toInt()),
                    1f to Color(0x2EFFFFFF.toInt()),
                )
                onDrawWithContent {
                    val native = drawContext.canvas.nativeCanvas
                    val current = controller.frame
                    if (current.alpha <= 0.001f) return@onDrawWithContent
                    EvoGeometry.flag("evo-nav-state", "drawVisible", current.visible)
                    EvoGeometry.flag("evo-nav-state", "drawCenterY", current.centerY > 0f)
                    val currentBarLayer = barLayer.value
                    val currentBounds = pillBounds.value
                    val currentBarScaleX = controller.barScaleX
                    val currentBarScaleY = controller.barScaleY
                    val frost = if (darkState.value) {
                        Color.White.copy(alpha = MeeTubeLensFrost)
                    } else {
                        Color.Black.copy(alpha = MeeTubeLensFrost)
                    }
                    if (Build.VERSION.SDK_INT >= 33 && native.isHardwareAccelerated && currentBarLayer != null && currentBounds != null) {
                        val recorded = runCatching {
                            layer.renderEffect = effect
                            layer.record(
                                density = this,
                                layoutDirection = layoutDirection,
                                size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                            ) {
                                val sx = current.magnify * currentBarScaleX / current.scaleX.coerceAtLeast(0.01f)
                                val sy = current.magnify * currentBarScaleY / current.scaleY.coerceAtLeast(0.01f)
                                drawContext.canvas.save()
                                drawContext.canvas.translate(size.width / 2f, size.height / 2f)
                                drawContext.canvas.scale(sx, sy)
                                drawContext.canvas.translate(-current.centerX, -current.centerY)
                                if (backdrop?.layer != null) {
                                    drawContext.canvas.save()
                                    drawContext.canvas.translate(
                                        backdrop.originInRoot.x - currentBounds.left,
                                        backdrop.originInRoot.y - currentBounds.top,
                                    )
                                    drawLayer(backdrop.layer!!)
                                    drawContext.canvas.restore()
                                }
                                clipPath(barPath) {
                                    drawLayer(currentBarLayer)
                                }
                                drawContext.canvas.restore()
                            }
                        }
                        clipPath(lensPath) {
                            if (recorded.isSuccess) drawLayer(layer)
                            drawRect(frost)
                        }
                    } else {
                        clipPath(lensPath) { drawRect(frost) }
                    }
                    if (rimPaint != null && native.isHardwareAccelerated) {
                        native.drawRoundRect(
                            0f,
                            0f,
                            size.width,
                            size.height,
                            lensRadius,
                            lensRadius,
                            rimPaint,
                        )
                    } else {
                        drawRoundRect(
                            brush = fallbackRim,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(lensRadius, lensRadius),
                            style = Stroke(width = density),
                            blendMode = BlendMode.Plus,
                        )
                    }
                            drawContent()
                        }
                    },
            )
        },
    ) { measurables, constraints ->
        val current = controller.frame
        EvoGeometry.flag("evo-nav-state", "offsetVisible", current.visible)
        EvoGeometry.flag("evo-nav-state", "offsetCenterY", current.centerY > 0f)
        EvoGeometry.flag("evo-nav-state", "offsetScale", current.scaleX > 0.7f)
        val left = controller.barTranslationX + metrics.pillWidth / 2f +
            (current.centerX - metrics.pillWidth / 2f) * controller.barScaleX - metrics.lensWidth / 2f
        val top = metrics.pillHeight / 2f +
            (current.centerY - metrics.pillHeight / 2f) * controller.barScaleY - metrics.lensHeight / 2f
        EvoGeometry.record(
            "evo-lens-layout-values",
            androidx.compose.ui.geometry.Rect(left, top, current.centerY, current.scaleY),
        )
        EvoGeometry.record(
            "evo-lens-metric-values",
            androidx.compose.ui.geometry.Rect(
                metrics.pillHeight,
                metrics.lensHeight,
                metrics.pillWidth,
                density,
            ),
        )
        val placeable = measurables.first().measure(
            Constraints.fixed(
                metrics.lensWidth.roundToInt(),
                metrics.lensHeight.roundToInt(),
            ),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(left.roundToInt(), top.roundToInt())
        }
    }
}

private fun lensRimPaint(width: Float, height: Float, density: Float): NativePaint? = runCatching {
    val shader = RuntimeShader(LENS_HIGHLIGHT_AGSL)
    shader.setColorUniform("color", 0x80FFFFFF.toInt())
    shader.setFloatUniform("size", width, height)
    shader.setFloatUniform("radius", min(width, height) / 2f)
    shader.setFloatUniform("angle", (Math.PI / 4.0).toFloat())
    shader.setFloatUniform("falloff", 1f)
    NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
        style = NativePaint.Style.STROKE
        strokeWidth = density
        this.shader = shader
        maskFilter = BlurMaskFilter(0.25f * density, BlurMaskFilter.Blur.NORMAL)
        blendMode = android.graphics.BlendMode.PLUS
    }
}.getOrNull()

private fun lensEffect(
    width: Float,
    height: Float,
    radius: Float,
    density: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val shader = RuntimeShader(LIQUID_REFRACTION_AGSL)
    val bend = min(MeeTubeLensRefractionDp * density, radius * 0.6f)
    shader.setFloatUniform("size", width, height)
    shader.setFloatUniform("radius", radius)
    shader.setFloatUniform("band", bend)
    shader.setFloatUniform("amount", -bend)
    shader.setFloatUniform("depthEffect", 1f)
    shader.setFloatUniform("dispersion", 1f)
    RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}.getOrNull()

private val meeTubeNoise: Bitmap by lazy {
    val size = 96
    val pixels = IntArray(size * size)
    val random = Random(7)
    for (index in pixels.indices) {
        val value = random.nextInt(256)
        pixels[index] = (0xFF shl 24) or (value shl 16) or (value shl 8) or value
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

private fun meeTubeNoiseBitmap(): Bitmap = meeTubeNoise

// Signed distance and surface normal for a capsule. Both liquid surfaces use the same field:
// the bar's rim and the lens's rim, so their refraction meets at the same angle.
private const val LIQUID_ROUNDED_SDF = """
float liquidDistance(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

float2 liquidNormal(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    if (q.x > 0.0 || q.y > 0.0) {
        return sign(p) * normalize(max(q, 0.0));
    }
    float xAxis = step(q.y, q.x);
    return sign(p) * float2(xAxis, 1.0 - xAxis);
}
"""

// An independent seven-sample spectral refraction. The rim bends the already blurred backdrop
// around the capsule normal, with a slight depth bulge and wavelength-dependent edge dispersion.
private const val LIQUID_REFRACTION_AGSL = LIQUID_ROUNDED_SDF + """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float band;
uniform float amount;
uniform float depthEffect;
uniform float dispersion;

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float signedDistance = liquidDistance(centered, halfSize, radius);
    if (amount == 0.0 || band <= 0.0 || -signedDistance >= band) {
        return content.eval(coord);
    }
    signedDistance = min(signedDistance, 0.0);
    float x = clamp(1.0 + signedDistance / band, 0.0, 1.0);
    float profile = 1.0 - sqrt(max(0.0, 1.0 - x * x));
    float reach = profile * amount;
    float normalRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 surfaceNormal = normalize(
        liquidNormal(centered, halfSize, normalRadius) +
        depthEffect * normalize(centered + float2(0.001, 0.001))
    );
    float2 refracted = coord + reach * surfaceNormal;
    float dispersionAmount = dispersion * ((centered.x * centered.y) / (halfSize.x * halfSize.y));
    float2 spectral = reach * surfaceNormal * dispersionAmount;

    half4 result = half4(0.0);
    half4 sampleColor;

    sampleColor = content.eval(refracted + spectral);
    result.r += sampleColor.r / 3.5;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted + spectral * 0.6666667);
    result.r += sampleColor.r / 3.5;
    result.g += sampleColor.g / 7.0;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted + spectral * 0.3333333);
    result.r += sampleColor.r / 3.5;
    result.g += sampleColor.g / 3.5;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted);
    result.g += sampleColor.g / 3.5;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted - spectral * 0.3333333);
    result.g += sampleColor.g / 3.5;
    result.b += sampleColor.b / 3.0;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted - spectral * 0.6666667);
    result.b += sampleColor.b / 3.0;
    result.a += sampleColor.a / 7.0;

    sampleColor = content.eval(refracted - spectral);
    result.r += sampleColor.r / 7.0;
    result.b += sampleColor.b / 3.0;
    result.a += sampleColor.a / 7.0;
    return result;
}
"""

private const val LENS_HIGHLIGHT_AGSL = LIQUID_ROUNDED_SDF + """
uniform float2 size;
uniform float radius;
uniform float angle;
uniform float falloff;
layout(color) uniform half4 color;

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float normalRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 surfaceNormal = liquidNormal(centered, halfSize, normalRadius);
    float2 lightDirection = float2(cos(angle), sin(angle));
    float light = pow(abs(dot(surfaceNormal, lightDirection)), falloff);
    return color * light;
}
"""
