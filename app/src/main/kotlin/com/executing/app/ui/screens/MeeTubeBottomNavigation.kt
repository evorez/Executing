package com.executing.app.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as NativePaint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
private const val MeeTubeStretch = 0.26f

/**
 * The content behind the floating navigation. The glass only ever samples a small band of the
 * page (the pill plus a refraction margin), so the recorded layer is cropped to that region
 * instead of holding the whole screen. The page itself is always painted directly; the layer
 * is a sampling source, never a display path.
 */
internal class MeeTubeBackdrop {
    var layer: GraphicsLayer? = null
    var originInRoot: Offset = Offset.Zero
    /** Root-space band the glass needs. Null means "record the whole page". */
    var region: Rect? = null
    private val generationState = mutableStateOf(0)

    /**
     * Bumped whenever [layer] is re-recorded. It is snapshot state so the glass that samples the
     * layer redraws (and re-records its own crop) when the page behind it changes.
     */
    var generation: Int
        get() = generationState.value
        private set(value) {
            generationState.value = value
        }

    internal fun bumpGeneration() {
        generation += 1
    }
}

private val LocalMeeTubeBackdrop = staticCompositionLocalOf<MeeTubeBackdrop?> { null }

/**
 * Records page content into [MeeTubeBackdrop] and places the floating navigation above it.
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
                        // Always paint the page directly. A recorded GraphicsLayer is only a
                        // sampling source for the glass; hardware drivers and Robolectric can
                        // both hand back an empty display list, which must never blank the app.
                        drawContent()
                        val native = drawContext.canvas.nativeCanvas
                        if (Build.VERSION.SDK_INT >= 31 && native.isHardwareAccelerated) {
                            // Crop the sampling layer to the band the glass actually reads.
                            // Everything outside it would be recorded and never sampled.
                            val region = backdrop.region
                            val left = region?.left?.let { (it - backdrop.originInRoot.x).coerceIn(0f, size.width) } ?: 0f
                            val top = region?.top?.let { (it - backdrop.originInRoot.y).coerceIn(0f, size.height) } ?: 0f
                            val right = region?.right?.let { (it - backdrop.originInRoot.x).coerceIn(left, size.width) }
                                ?: size.width
                            val bottom = region?.bottom?.let { (it - backdrop.originInRoot.y).coerceIn(top, size.height) }
                                ?: size.height
                            val width = (right - left).roundToInt()
                            val height = (bottom - top).roundToInt()
                            if (width > 0 && height > 0) {
                                val layer = slot.layer ?: obtainGraphicsLayer().also { slot.layer = it }
                                val recorded = runCatching {
                                    layer.record(
                                        density = this,
                                        layoutDirection = layoutDirection,
                                        size = IntSize(width, height),
                                    ) {
                                        drawContext.canvas.save()
                                        drawContext.canvas.translate(-left, -top)
                                        drawRect(groundState.value)
                                        this@onDrawWithContent.drawContent()
                                        drawContext.canvas.restore()
                                    }
                                }
                                if (recorded.isSuccess) {
                                    backdrop.layer = layer
                                    backdrop.originInRoot = Offset(left, top) + backdrop.originInRoot
                                    backdrop.bumpGeneration()
                                } else {
                                    backdrop.layer = null
                                }
                            } else {
                                backdrop.layer = null
                            }
                        } else {
                            backdrop.layer = null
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
    val tabCount: Int,
)

/** The lens is always in exactly one of these states. No animation runs while it is [Idle]. */
private enum class LensPhase { Idle, Pressed, Dragging, Settling }

private const val LENS_CENTRE_STIFFNESS = 900f
private const val LENS_CENTRE_DAMPING = 0.92f
private const val LENS_PRESENCE_STIFFNESS = 1600f
private const val LENS_PRESS_PRESENCE = 0.08f
private const val LENS_TAB_POP = 1.3f
private const val LENS_POP_STIFFNESS = 1400f
private const val LENS_POP_DAMPING = 0.62f

/**
 * One persistent glass lens.
 *
 * Dragging writes the centre straight from the pointer, so no spring or tween restarts on a
 * pointer event and the lens never waits for a gesture to finish before moving. Releasing hands
 * the spring the finger's position *and* velocity; any new gesture cancels the settling loop
 * before it can fight the finger. Every animated value is read in the placement or
 * graphicsLayer phase, so a drag never recomposes the navigation bar.
 */
private class NavLensController(
    private val scope: CoroutineScope,
    private val density: Float,
) {
    private val frameState = mutableStateOf(LensFrame())
    var frame: LensFrame
        get() = frameState.value
        private set(value) {
            frameState.value = value
        }

    var barScaleX by mutableStateOf(1f)
        private set
    var barScaleY by mutableStateOf(1f)
        private set
    var barTranslationX by mutableStateOf(0f)
        private set

    var phase by mutableStateOf(LensPhase.Idle)
        private set
    var onPhaseChanged: ((LensPhase) -> Unit)? = null

    /** The tab under the finger, or null when the bar is at rest. */
    var hovered by mutableStateOf<Int?>(null)
        private set

    val isDragging: Boolean
        get() = phase == LensPhase.Dragging

    private val pops = ArrayList<MutableState<Float>>(4)
    private val popVelocities = ArrayList<Float>(4)

    private var lensJob: Job? = null
    private var barJob: Job? = null
    private var metricsRef: LensMetrics? = null
    private var initialised = false
    private var lensFlagged = false

    // The centre spring, in pill pixels and pill pixels per second.
    private var centerX = 0f
    private var centerVelocity = 0f
    private var centerTarget = 0f

    // 0 is the resting capsule, 1 the fully grown lens.
    private var presence = 0f
    private var presenceVelocity = 0f
    private var presenceTarget = 0f

    // Finger velocity while dragging, in pill pixels per millisecond.
    private var dragVelocity = 0f
    private var lastDragX = 0f
    private var lastDragT = 0L
    private var motionReduced = false

    /** Scale of an individual tab, animated by the same frame loop as the lens. */
    fun popState(index: Int): MutableState<Float> {
        while (pops.size <= index) {
            pops.add(mutableStateOf(1f))
            popVelocities.add(0f)
        }
        return pops[index]
    }

    /** The finger landed on the bar: the lens swells a little, in place. */
    fun press(metrics: LensMetrics, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (!initialised) {
            snapToRest(metrics, selectedIndex)
            return
        }
        // A press must never interrupt a glide that is already on its way to a tab.
        if (phase == LensPhase.Dragging || phase == LensPhase.Settling) return
        centerTarget = centreOf(metrics, selectedIndex)
        presenceTarget = LENS_PRESS_PRESENCE
        updatePhase(LensPhase.Pressed)
        startLoop(reducedMotion)
    }

    /** The finger crossed touch slop: the same lens grows and starts tracking directly. */
    fun dragStart(metrics: LensMetrics, x: Float, timeMs: Long, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        cancelLensJob()
        updatePhase(LensPhase.Dragging)
        presenceTarget = 1f
        centerX = clampCentre(metrics, x)
        centerVelocity = 0f
        dragVelocity = 0f
        lastDragX = centerX
        lastDragT = timeMs
        updateHovered(indexFor(metrics, centerX))
        writeFrame(metrics)
        startLoop(reducedMotion)
        popBar(out = true, reducedMotion = reducedMotion)
    }

    /** Every pointer move lands here. Nothing is restarted: the centre is simply written. */
    fun dragTo(metrics: LensMetrics, x: Float, timeMs: Long) {
        if (phase != LensPhase.Dragging) return
        val target = clampCentre(metrics, x)
        val dt = (timeMs - lastDragT).coerceAtLeast(1L)
        val instantaneous = (target - lastDragX) / dt
        dragVelocity = if (dragVelocity == 0f) instantaneous else dragVelocity * 0.65f + instantaneous * 0.35f
        lastDragX = target
        lastDragT = timeMs
        centerX = target
        updateHovered(indexFor(metrics, centerX))
        writeFrame(metrics)
    }

    /**
     * The finger lifted. Navigation is committed here and only here, to the tab nearest the
     * release point; the finger's velocity is carried into the spring so the lens glides to it
     * instead of snapping. Returns the tab that was committed.
     */
    fun release(metrics: LensMetrics, releaseX: Float, reducedMotion: Boolean): Int {
        metricsRef = metrics
        motionReduced = reducedMotion
        val target = indexFor(metrics, releaseX)
        if (phase != LensPhase.Dragging && phase != LensPhase.Pressed) return target
        updatePhase(LensPhase.Settling)
        centerTarget = centreOf(metrics, target)
        centerVelocity = (dragVelocity * 1000f).coerceIn(
            -metrics.tabWidth * 12f,
            metrics.tabWidth * 12f,
        )
        presenceTarget = 0f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
        popBar(out = false, reducedMotion = reducedMotion)
        return target
    }

    /** A cancelled gesture: the lens returns to the tab that is still selected. */
    fun cancel(metrics: LensMetrics, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (phase != LensPhase.Dragging) {
            endPress(reducedMotion)
            return
        }
        updatePhase(LensPhase.Settling)
        centerTarget = centreOf(metrics, selectedIndex)
        centerVelocity = 0f
        presenceTarget = 0f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
        popBar(out = false, reducedMotion = reducedMotion)
    }

    /** A tap that never became a drag: the lens only loses its press swell. */
    fun endPress(reducedMotion: Boolean) {
        motionReduced = reducedMotion
        if (phase != LensPhase.Pressed) return
        updatePhase(LensPhase.Settling)
        presenceTarget = 0f
        startLoop(reducedMotion)
    }

    /** A tap glides the lens between tabs with the same spring. */
    fun tap(
        metrics: LensMetrics,
        fromIndex: Int,
        toIndex: Int,
        reducedMotion: Boolean,
    ) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (!initialised) {
            snapToRest(metrics, toIndex)
            return
        }
        if (fromIndex == toIndex) {
            endPress(reducedMotion)
            return
        }
        cancelLensJob()
        updatePhase(LensPhase.Settling)
        centerTarget = centreOf(metrics, toIndex)
        centerVelocity = 0f
        presenceTarget = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** Keep the one lens resting on [index]; glide there when it is already on screen. */
    fun rest(metrics: LensMetrics, index: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (!initialised) {
            snapToRest(metrics, index)
            return
        }
        if (phase == LensPhase.Dragging) return
        val target = centreOf(metrics, index)
        if (phase == LensPhase.Settling && abs(centerTarget - target) < 0.5f) return
        if (phase == LensPhase.Idle && abs(centerX - target) < 0.5f && presence < 0.01f) return
        if (phase != LensPhase.Settling) updatePhase(LensPhase.Settling)
        centerTarget = target
        presenceTarget = 0f
        startLoop(reducedMotion)
    }

    fun nudge(direction: Int, reducedMotion: Boolean) {
        jiggle(direction, reducedMotion)
    }

    private fun snapToRest(metrics: LensMetrics, index: Int) {
        cancelLensJob()
        initialised = true
        updatePhase(LensPhase.Idle)
        centerX = centreOf(metrics, index)
        centerVelocity = 0f
        centerTarget = centerX
        presence = 0f
        presenceVelocity = 0f
        presenceTarget = 0f
        dragVelocity = 0f
        updateHovered(null)
        writeFrame(metrics)
    }

    private fun updatePhase(value: LensPhase) {
        if (phase == value) return
        phase = value
        onPhaseChanged?.invoke(value)
    }

    private fun updateHovered(index: Int?) {
        if (hovered == index) return
        hovered = index
        EvoGeometry.flag("evo-nav-state", "hoveredNull", index == null)
        EvoGeometry.flag("evo-nav-state", "hovered0", index == 0)
        EvoGeometry.flag("evo-nav-state", "hovered2", index == 2)
    }

    private fun indexFor(metrics: LensMetrics, x: Float): Int =
        ((x - metrics.barPadding) / metrics.tabWidth).toInt().coerceIn(0, metrics.tabCount - 1)

    /**
     * One coroutine drives every animated value, and only while something is actually moving.
     * The frame delta comes from vsync timestamps, so the physics are identical at 60, 90 and
     * 120Hz instead of assuming a 16ms step.
     */
    private fun startLoop(reducedMotion: Boolean) {
        cancelLensJob()
        if (reducedMotion) {
            // Reduced motion still tracks the finger and lands exactly, without oscillation.
            if (phase != LensPhase.Dragging) {
                centerX = centerTarget
                centerVelocity = 0f
            }
            presence = presenceTarget
            presenceVelocity = 0f
            for (index in 0 until pops.size) {
                pops[index].value = if (index == hovered) LENS_TAB_POP else 1f
                popVelocities[index] = 0f
            }
            if (phase == LensPhase.Settling) updatePhase(LensPhase.Idle)
            writeFrame(metricsRef ?: return)
            return
        }
        lensJob = scope.launch {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceIn(1f / 240f, 1f / 30f)
                last = now
                val metrics = metricsRef ?: break
                updateTargets(metrics)
                if (phase != LensPhase.Dragging) {
                    val acceleration = springAcceleration(
                        centerX,
                        centerVelocity,
                        centerTarget,
                        LENS_CENTRE_STIFFNESS,
                        LENS_CENTRE_DAMPING,
                    )
                    centerVelocity += acceleration * dt
                    centerX += centerVelocity * dt
                }
                val presenceAcceleration = springAcceleration(
                    presence,
                    presenceVelocity,
                    presenceTarget,
                    LENS_PRESENCE_STIFFNESS,
                    damping = 1f,
                )
                presenceVelocity += presenceAcceleration * dt
                presence = (presence + presenceVelocity * dt).coerceIn(0f, 1.15f)
                val popsMoving = updatePops(dt)
                writeFrame(metrics)
                val centreDone = phase == LensPhase.Dragging ||
                    (abs(centerX - centerTarget) < 0.25f && abs(centerVelocity) < 4f)
                val presenceDone =
                    abs(presence - presenceTarget) < 0.003f && abs(presenceVelocity) < 0.05f
                // While the finger is down the loop stays alive so the hovered tab's pop and
                // the press swell keep animating; it stops as soon as the lens settles.
                if (phase != LensPhase.Dragging && centreDone && presenceDone && !popsMoving) {
                    if (phase == LensPhase.Settling) {
                        updatePhase(LensPhase.Idle)
                        centerX = centerTarget
                        centerVelocity = 0f
                        presence = 0f
                        presenceVelocity = 0f
                        writeFrame(metrics)
                    }
                    break
                }
            }
        }
    }

    /** While the lens travels it stays grown; it shrinks only as it reaches its tab. */
    private fun updateTargets(metrics: LensMetrics) {
        presenceTarget = when (phase) {
            LensPhase.Dragging -> 1f
            LensPhase.Pressed -> LENS_PRESS_PRESENCE
            LensPhase.Settling ->
                if (abs(centerX - centerTarget) > metrics.tabWidth * 0.3f) 1f else 0f
            LensPhase.Idle -> 0f
        }
    }

    /** Returns true while any tab is still springing to its pop scale. */
    private fun updatePops(dt: Float): Boolean {
        var moving = false
        for (index in 0 until pops.size) {
            val state = pops[index]
            val target = if (index == hovered) LENS_TAB_POP else 1f
            var velocity = popVelocities[index]
            val value = state.value
            velocity += springAcceleration(value, velocity, target, LENS_POP_STIFFNESS, LENS_POP_DAMPING) * dt
            var next = value + velocity * dt
            if (abs(next - target) < 0.0015f && abs(velocity) < 0.02f) {
                next = target
                velocity = 0f
            } else {
                moving = true
            }
            popVelocities[index] = velocity
            if (next != value) state.value = next
        }
        return moving
    }

    private fun writeFrame(metrics: LensMetrics) {
        val grown = presence.coerceIn(0f, 1f)
        val speed = if (phase == LensPhase.Dragging && !motionReduced) {
            (abs(dragVelocity) / (metrics.tabWidth / 120f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        frame = LensFrame(
            visible = true,
            centerX = centerX,
            centerY = metrics.pillHeight / 2f,
            width = metrics.lensWidth,
            height = metrics.lensHeight,
            // The stretch is mostly horizontal (along the drag axis); the vertical squeeze stays
            // small enough that a fast drag never pulls the lens back inside the bar.
            scaleX = lerp(restScaleX(metrics), 1f, grown) * (1f + MeeTubeStretch * speed),
            scaleY = lerp(restScaleY(metrics), 1f, grown) * (1f - MeeTubeStretch / 6f * speed),
            alpha = 1f,
            magnify = lerp(1f, MeeTubeLensZoom, grown),
        )
        if (!lensFlagged) {
            lensFlagged = true
            EvoGeometry.flag("evo-nav-state", "lens", true)
        }
        // Test hooks: the drawn state, without asking tests to infer it from layout bounds.
        EvoGeometry.flag("evo-nav-state", "lensGrown", grown > 0.9f)
        EvoGeometry.flag("evo-nav-state", "lensSwell", grown in 0.03f..0.4f)
    }

    private fun restScaleX(metrics: LensMetrics): Float =
        (metrics.tabWidth - 4f * density) / metrics.lensWidth

    private fun restScaleY(metrics: LensMetrics): Float =
        metrics.tabHeight / metrics.lensHeight

    private fun centreOf(metrics: LensMetrics, index: Int): Float =
        metrics.barPadding + metrics.tabWidth * (index + 0.5f)

    private fun clampCentre(metrics: LensMetrics, x: Float): Float {
        val first = centreOf(metrics, 0)
        val last = centreOf(metrics, metrics.tabCount - 1)
        return x.coerceIn(min(first, last), max(first, last))
    }

    private fun cancelLensJob() {
        lensJob?.cancel()
        lensJob = null
    }

    private fun popBar(out: Boolean, reducedMotion: Boolean) {
        barJob?.cancel()
        val fromX = barScaleX
        val fromY = barScaleY
        val target = if (out) 1.06f else 1f
        if (reducedMotion) {
            barScaleX = 1f
            barScaleY = 1f
            barTranslationX = 0f
            return
        }
        barJob = scope.launch {
            val started = withFrameNanos { it }
            val duration = 260f
            while (true) {
                val now = withFrameNanos { it }
                val t = ((now - started) / 1_000_000f / duration).coerceIn(0f, 1f)
                val p = 1f - exp(-7.0 * t).toFloat()
                barScaleX = lerp(fromX, target, p)
                barScaleY = lerp(fromY, target, p)
                if (t >= 1f) break
            }
            barScaleX = target
            barScaleY = target
        }
    }

    private fun jiggle(direction: Int, reducedMotion: Boolean) {
        barJob?.cancel()
        if (reducedMotion) {
            barScaleX = 1f
            barScaleY = 1f
            barTranslationX = 0f
            return
        }
        val fromX = barScaleX
        val fromY = barScaleY
        val lean = 6f * density * direction
        barJob = scope.launch {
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

    private fun springAcceleration(
        value: Float,
        velocity: Float,
        target: Float,
        stiffness: Float,
        damping: Float,
    ): Float {
        val critical = 2f * sqrt(stiffness) * damping
        return -stiffness * (value - target) - critical * velocity
    }
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** A window-level refresh-rate hint, the compatible path on every API level this app ships on. */
private class FrameRateHint(private val view: View) {
    private val power = view.context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val maxRate: Float = runCatching {
        (view.context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager)
            .displays
            .firstOrNull()
            ?.supportedModes
            ?.maxOfOrNull { it.refreshRate }
    }.getOrNull() ?: 60f
    private var active = false

    fun request(high: Boolean) {
        if (high == active) return
        active = high
        if (!high) {
            apply(0f)
            EvoGeometry.flag("evo-nav-state", "highRefresh", false)
            return
        }
        // Respect the device: never ask for a high rate while power saving or thermally limited.
        if (power?.isPowerSaveMode == true) return
        val thermal = if (Build.VERSION.SDK_INT >= 29) {
            power?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
        } else {
            PowerManager.THERMAL_STATUS_NONE
        }
        if (thermal >= PowerManager.THERMAL_STATUS_MODERATE) return
        apply(maxRate)
        EvoGeometry.flag("evo-nav-state", "highRefresh", true)
    }

    private fun apply(rate: Float) {
        if (Build.VERSION.SDK_INT >= 35) {
            // View.setRequestedFrameRate is the per-view API Compose's requestedFrameRate
            // modifier wraps; it only exists from API 35, which this project does not compile
            // against yet, so it is used reflectively and is strictly optional.
            runCatching {
                View::class.java
                    .getMethod("setRequestedFrameRate", java.lang.Float.TYPE)
                    .invoke(view, rate)
            }
        }
        runCatching {
            val window = view.context.findActivity()?.window ?: return@runCatching
            window.attributes = window.attributes.apply { preferredRefreshRate = rate }
        }
    }
}

private fun Context.findActivity(): android.app.Activity? {
    var context: Context = this
    while (context is ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return null
}

@Composable
private fun rememberFrameRateHint(): FrameRateHint {
    val view = LocalView.current
    return remember(view) { FrameRateHint(view) }
}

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
    val frameRate = rememberFrameRateHint()
    val count = destinations.size.coerceAtLeast(1)
    val safeSelected = selected.coerceIn(0, count - 1)
    EvoGeometry.flag("evo-nav-state", "param$selected", true)
    EvoGeometry.flag("evo-nav-state", "selected$safeSelected", true)
    EvoGeometry.flag("evo-nav-state", "reducedMotion", reducedMotion)
    // Ask the display for its highest mode only while the lens is moving, then release the hint
    // so the system can drop back to an adaptive rate while the bar is idle.
    DisposableEffect(controller, frameRate) {
        controller.onPhaseChanged = { phase -> frameRate.request(phase != LensPhase.Idle) }
        onDispose {
            controller.onPhaseChanged = null
            frameRate.request(false)
        }
    }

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
                    tabCount = count,
                )
            }
            val pillBounds = remember { mutableStateOf<Rect?>(null) }
            val backdrop = LocalMeeTubeBackdrop.current
            // The lens is the only selection indicator: it rests on the selected tab and
            // glides there when selection changes from outside the navigation gestures.
            LaunchedEffect(safeSelected, metrics) { controller.rest(metrics, safeSelected, reducedMotion) }

            // Pointer positions already arrive in the row's unscaled local space (Compose inverts
            // the bar's graphicsLayer), so the pill-space centre is simply the local x plus the
            // row inset. The lens placement re-applies the bar scale, which keeps it under the
            // finger even while the bar pops.
            fun centerFor(x: Float): Float = x + barPaddingPx

            // 1. Outer floating glass container. It paints only the glass, directly: the
            //    icons never travel through a recorded layer, so no driver can drop them.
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
                    .onGloballyPositioned {
                        val bounds = Rect(it.positionInRoot(), it.size.toSize())
                        pillBounds.value = bounds
                        // Tell the backdrop recorder which band of the page the glass samples.
                        backdrop?.region = Rect(
                            bounds.left - 32f * density,
                            bounds.top - 32f * density,
                            bounds.right + 32f * density,
                            bounds.bottom + 32f * density,
                        )
                    }
                    .evoGeometry("evo-bottom-nav"),
            ) {
                MeeTubePillGlass(
                    tokens = tokens,
                    metrics = metrics,
                    backdrop = backdrop,
                    pillBounds = pillBounds.value,
                )
            }

            // 2. The one animated glass lens, above the container glass and below the icons,
            //    so it can never obscure the selected tab's icon or label.
            MeeTubeLens(
                backdrop = backdrop,
                pillBounds = pillBounds,
                controller = controller,
                metrics = metrics,
                dark = tokens.isDark,
                modifier = Modifier.align(Alignment.TopStart),
            )

            // 3. Icons and labels are the front-most layer of the navigation.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = controller.barScaleX
                        scaleY = controller.barScaleY
                        translationX = controller.barTranslationX
                    }
                    .clip(RoundedCornerShape(MeeTubeNavCornerDp.dp)),
            ) {
                MeeTubePillContent(
                    destinations = destinations,
                    count = count,
                    safeSelected = safeSelected,
                    controller = controller,
                    dark = tokens.isDark,
                    onSelect = { index ->
                        EvoGeometry.flag("evo-nav-state", "tap", true)
                        EvoGeometry.flag("evo-nav-state", "tap$index", true)
                        controller.tap(metrics, safeSelected, index, reducedMotion)
                        onSelect(index)
                    },
                    onPress = { controller.press(metrics, safeSelected, reducedMotion) },
                    onDragStart = { x, timeMs ->
                        EvoGeometry.flag("evo-nav-state", "dragStart", true)
                        EvoGeometry.flag("evo-nav-state", "dragTabWidth", tabWidthPx > 0f)
                        if (tabWidthPx > 0f) {
                            controller.dragStart(metrics, centerFor(x), timeMs, reducedMotion)
                            EvoGeometry.flag("evo-nav-state", "lensAfterStart", controller.frame.visible)
                            EvoGeometry.flag("evo-nav-state", "draggingAfterStart", controller.isDragging)
                        }
                    },
                    onDrag = { x, timeMs ->
                        EvoGeometry.flag("evo-nav-state", "dragMove", true)
                        controller.dragTo(metrics, centerFor(x), timeMs)
                    },
                    onDragEnd = { x ->
                        EvoGeometry.flag("evo-nav-state", "dragEnd", true)
                        val target = controller.release(metrics, centerFor(x), reducedMotion)
                        if (target != safeSelected) {
                            if (!reducedMotion) {
                                val targetX = barPaddingPx + tabWidthPx * (target + 0.5f)
                                val currentX = barPaddingPx + tabWidthPx * (safeSelected + 0.5f)
                                controller.nudge(if (targetX > currentX) 1 else -1, reducedMotion)
                            }
                            onSelect(target)
                        }
                    },
                    onDragCancel = {
                        EvoGeometry.flag("evo-nav-state", "dragCancel", true)
                        controller.cancel(metrics, safeSelected, reducedMotion)
                    },
                    onGestureEnd = { controller.endPress(reducedMotion) },
                )
            }
        }
    }
}

/**
 * The floating container glass. It paints only the glass, straight to the canvas: the
 * icons and labels are a separate layer drawn after the lens, so no recorded layer can
 * ever swallow them.
 */
@Composable
private fun MeeTubePillGlass(
    tokens: com.executing.app.ui.theme.ExecutingTokens,
    metrics: LensMetrics,
    backdrop: MeeTubeBackdrop?,
    pillBounds: Rect?,
) {
    val density = LocalDensity.current.density
    val darkState = rememberUpdatedState(tokens.isDark)
    val pillBoundsState = rememberUpdatedState(pillBounds)
    // The blurred backdrop sample only has to be re-recorded when the page behind it changes
    // or the pill is resized; dragging never touches it.
    val cropCache = remember { PillCropCache() }
    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val cropLayer = obtainGraphicsLayer()
                val path = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            0f,
                            0f,
                            size.width,
                            size.height,
                            metrics.barRadius,
                            metrics.barRadius,
                        ),
                    )
                }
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
                    val hardware = native.isHardwareAccelerated && Build.VERSION.SDK_INT >= 31 && effect != null
                    clipPath(path) {
                        this@onDrawWithContent.drawPillBackdrop(
                            backdrop = backdrop,
                            bounds = currentBounds,
                            effect = if (hardware) effect else null,
                            crop = cropLayer,
                            dark = currentDark,
                            fallback = !hardware,
                            cache = cropCache,
                        )
                        drawRect(brush = grain, alpha = MeeTubeNoiseAlpha)
                    }
                }
            },
    ) {}
}

/**
 * The tab icons and labels. This is the front-most navigation layer: it is drawn after
 * the selection lens, so the lens can never obscure the selected icon or label.
 *
 * Gestures are resolved here, once, for the whole bar: the pointer is tracked continuously
 * from the first frame past touch slop, and every move is forwarded to the controller as it
 * arrives. Nothing about the drag is buffered until the gesture ends, and no pointer event
 * restarts an animation.
 */
@Composable
private fun MeeTubePillContent(
    destinations: List<EvoDestination>,
    count: Int,
    safeSelected: Int,
    controller: NavLensController,
    dark: Boolean,
    onSelect: (Int) -> Unit,
    onPress: (Float) -> Unit,
    onDragStart: (Float, Long) -> Unit,
    onDrag: (Float, Long) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDragCancel: () -> Unit,
    onGestureEnd: () -> Unit,
) {
    EvoGeometry.flag("evo-nav-state", "pill$safeSelected", true)
    val contentColor = if (dark) Color.White else Color.Black
    // pointerInput keeps its block across recompositions, so the handlers must be read through
    // updated state: a stale capture would navigate with a stale selected tab.
    val pressHandler = rememberUpdatedState(onPress)
    val dragStartHandler = rememberUpdatedState(onDragStart)
    val dragHandler = rememberUpdatedState(onDrag)
    val dragEndHandler = rememberUpdatedState(onDragEnd)
    val dragCancelHandler = rememberUpdatedState(onDragCancel)
    val gestureEndHandler = rememberUpdatedState(onGestureEnd)
    Box(
        Modifier
            .fillMaxSize()
            .padding(MeeTubeNavPaddingDp.dp),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    // The bar resolves its gesture in the Initial pass, so it claims a drag
                    // before the tab click handlers see it: a drag that ends on a tab must not
                    // also fire that tab's click.
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val downX = down.position.x
                        val downY = down.position.y
                        val slop = viewConfiguration.touchSlop
                        var dragging = false
                        var pointerId = down.id
                        pressHandler.value(downX)
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!dragging) {
                                if (!change.pressed) {
                                    // A tap, or a gesture someone else owns: only the press
                                    // swell is undone. Tab selection is handled by `selectable`,
                                    // and a tap that was consumed still leaves the lens to shrink.
                                    gestureEndHandler.value()
                                    break
                                }
                                val dx = change.position.x - downX
                                val dy = change.position.y - downY
                                if (abs(dx) >= slop && abs(dx) >= abs(dy)) {
                                    dragging = true
                                    change.consume()
                                    dragStartHandler.value(change.position.x, change.uptimeMillis)
                                }
                            } else {
                                if (!change.pressed) {
                                    // Claim the release too, so no tab click fires underneath
                                    // a drag that happens to end on it.
                                    val alreadyConsumed = change.isConsumed
                                    change.consume()
                                    if (alreadyConsumed) {
                                        dragCancelHandler.value()
                                    } else {
                                        dragEndHandler.value(change.position.x)
                                    }
                                    break
                                }
                                change.consume()
                                dragHandler.value(change.position.x, change.uptimeMillis)
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                // Read in this tab's own scope: only the tab that gains or loses the hover
                // recomposes, and only when the hovered tab actually changes.
                EvoGeometry.flag("evo-nav-$index", "lit", index == (controller.hovered ?: safeSelected))
                val pop = controller.popState(index)
                // Each tab owns its interaction source so `selectable` can stay pressable while
                // drawing nothing: the Material indication (ripple plus its focus/hover state
                // layer) is a flat grey capsule clipped to this tab, i.e. a second selection
                // surface stacked over the glass. The lens is the only selection indicator, so
                // the tab must not paint one.
                val tabInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val scale = pop.value
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .selectable(
                            selected = index == safeSelected,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                            interactionSource = tabInteraction,
                            indication = null,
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

/** Remembers what the blurred pill sample was last recorded from, so redraws skip the work. */
private class PillCropCache {
    var generation = -1
    var width = -1
    var height = -1
}

private fun ContentDrawScope.drawPillBackdrop(
    backdrop: MeeTubeBackdrop?,
    bounds: Rect?,
    effect: androidx.compose.ui.graphics.RenderEffect?,
    crop: GraphicsLayer,
    dark: Boolean,
    fallback: Boolean,
    cache: PillCropCache,
) {
    val source = backdrop?.layer
    if (fallback || effect == null || source == null || bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
        drawRect(Color(if (dark) MeeTubeNavFallbackDark else MeeTubeNavFallbackLight))
        return
    }
    val generation = backdrop?.generation ?: -1
    crop.renderEffect = effect
    val width = size.width.roundToInt()
    val height = size.height.roundToInt()
    if (cache.generation != generation || cache.width != width || cache.height != height) {
        val recorded = runCatching {
            crop.record(
                density = this,
                layoutDirection = layoutDirection,
                size = IntSize(width, height),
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
        cache.generation = if (recorded.isSuccess) generation else -1
        cache.width = width
        cache.height = height
        if (recorded.isFailure) {
            drawRect(Color(if (dark) MeeTubeNavFallbackDark else MeeTubeNavFallbackLight))
            return
        }
    }
    drawLayer(crop)
    drawRect(Color(if (dark) MeeTubeNavTintDark else MeeTubeNavTintLight))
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
            .evoGeometry("evo-nav-indicator", clipBounds = false)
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
                val rimPaint = if (Build.VERSION.SDK_INT >= 33) lensRimPaint(size.width, size.height, density) else null
                val grain = ShaderBrush(
                    BitmapShader(meeTubeNoiseBitmap(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT),
                )
                var recordedGeneration = -1
                var recordedFrame: LensFrame? = null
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
                    val currentBounds = pillBounds.value
                    val currentBarScaleX = controller.barScaleX
                    val currentBarScaleY = controller.barScaleY
                    val currentDark = darkState.value
                    val frost = if (currentDark) {
                        Color.White.copy(alpha = MeeTubeLensFrost)
                    } else {
                        Color.Black.copy(alpha = MeeTubeLensFrost)
                    }
                    // Observe the backdrop's generation: when the page re-records, this draw is
                    // invalidated and the sample below is re-recorded against the new content.
                    val generation = backdrop?.generation ?: -1
                    if (Build.VERSION.SDK_INT >= 33 && native.isHardwareAccelerated && currentBounds != null) {
                        if (recordedGeneration != generation || recordedFrame != current) {
                            recordedGeneration = generation
                            recordedFrame = current
                            runCatching {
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
                                // Match the container glass so the lens reads as one capsule
                                // rather than a hole cut through the bar.
                                drawRect(Color(if (currentDark) MeeTubeNavTintDark else MeeTubeNavTintLight))
                                drawRect(brush = grain, alpha = MeeTubeNoiseAlpha)
                                drawContext.canvas.restore()
                            }
                        }
                        }
                        clipPath(lensPath) {
                            drawLayer(layer)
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
        val left = controller.barTranslationX + metrics.pillWidth / 2f +
            (current.centerX - metrics.pillWidth / 2f) * controller.barScaleX - metrics.lensWidth / 2f
        val top = metrics.pillHeight / 2f +
            (current.centerY - metrics.pillHeight / 2f) * controller.barScaleY - metrics.lensHeight / 2f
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
