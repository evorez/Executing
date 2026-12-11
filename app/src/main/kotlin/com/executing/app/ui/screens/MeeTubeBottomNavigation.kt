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
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.executing.app.core.GlassIntensity
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.motion.LocalGlassIntensity
import com.executing.app.ui.motion.LocalHighRefreshRate
import com.executing.app.ui.motion.LocalNavHaptics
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
// A whisper of tint so the glass reads as glass; anything denser hides the page behind it.
private val MeeTubeNavTintDark = 0x14121212.toInt()
private val MeeTubeNavTintLight = 0x14FAFAFA.toInt()
private const val MeeTubeLensZoom = 1.12f
private const val MeeTubeLensRefractionDp = 16f
private const val MeeTubeLensFrost = 0.06f
private const val MeeTubeNoiseAlpha = 10 / 255f
private const val MeeTubeStretch = 0.26f
private const val RELEASE_PROJECTION_MS = 90f
private const val LENS_BAR_DRAG_SCALE = 1.06f
private const val LENS_BAR_STIFFNESS = 1400f
private const val LENS_BAR_DAMPING = 0.9f
private const val LENS_BAR_LEAN_STIFFNESS = 320f
private const val LENS_BAR_LEAN_DAMPING = 0.72f

/**
 * The content behind the floating navigation. The glass only ever samples a small band of the
 * page (the pill plus a refraction margin), so the recorded layer is cropped to that region
 * instead of holding the whole screen. The page itself is always painted directly; the layer
 * is a sampling source, never a display path.
 */
internal class MeeTubeBackdrop {
    var layer: GraphicsLayer? = null

    /** Where the page's own top-left sits in root space. Written on layout only. */
    var pageOrigin: Offset = Offset.Zero

    /**
     * Where the recorded sample's top-left sits in root space. Derived from [pageOrigin] and the
     * crop offset on every record; it must never be accumulated, or the glass samples a band
     * that walks up the screen a little further on every frame.
     */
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
    // NAV-01: "Off" skips backdrop sampling entirely, so the glass costs nothing to draw.
    val glassIntensity = LocalGlassIntensity.current
    val glassIntensityState = rememberUpdatedState(glassIntensity)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { backdrop.pageOrigin = it.positionInRoot() }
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
                        if (Build.VERSION.SDK_INT >= 31 && native.isHardwareAccelerated &&
                            glassIntensityState.value != GlassIntensity.OFF
                        ) {
                            // Crop the sampling layer to the band the glass actually reads.
                            // Everything outside it would be recorded and never sampled.
                            val region = backdrop.region
                            val pageX = backdrop.pageOrigin.x
                            val pageY = backdrop.pageOrigin.y
                            val left = region?.left?.let { (it - pageX).coerceIn(0f, size.width) } ?: 0f
                            val top = region?.top?.let { (it - pageY).coerceIn(0f, size.height) } ?: 0f
                            val right = region?.right?.let { (it - pageX).coerceIn(left, size.width) }
                                ?: size.width
                            val bottom = region?.bottom?.let { (it - pageY).coerceIn(top, size.height) }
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
                                    // Absolute, never incremental: an accumulating origin would
                                    // slide the sampled band off the page over time.
                                    backdrop.originInRoot = backdrop.pageOrigin + Offset(left, top)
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

/**
 * One immutable snapshot per frame: the only navigation state the UI observes. It is read
 * exclusively inside draw blocks, so a moving lens never recomposes, re-measures or re-places
 * the navigation.
 */
internal data class NavFrame(
    val visible: Boolean = false,
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val lensScaleX: Float = 1f,
    val lensScaleY: Float = 1f,
    val alpha: Float = 0f,
    val magnify: Float = 1f,
    val barScaleX: Float = 1f,
    val barScaleY: Float = 1f,
    val barTranslationX: Float = 0f,
)

internal data class LensMetrics(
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
internal enum class LensPhase { Idle, Pressed, Dragging, Settling }

private const val LENS_CENTRE_STIFFNESS = 900f
private const val LENS_CENTRE_DAMPING = 0.92f
private const val LENS_PRESENCE_STIFFNESS = 1600f
private const val LENS_PRESS_PRESENCE = 0.08f
private const val LENS_TAB_POP = 1.3f
private const val LENS_POP_STIFFNESS = 1400f
private const val LENS_POP_DAMPING = 0.62f

/**
 * One lens, one spring loop.
 *
 * The gesture state is deliberately separated:
 *  - [committedIndex] is the tab that is actually selected. Only a release or a tap writes it,
 *    so a drag can never switch screens.
 *  - [pointerX] is the raw finger position in bar pixels, written on every pointer move.
 *  - [lensX] is the animated lens position. While a drag owns the lens it *is* the finger,
 *    exactly; otherwise a spring carries it to [lensTarget] with the release velocity.
 *  - [presence] is the lens expansion: 0 is the resting capsule, 1 the grown lens.
 *  - [phase] says whether a gesture owns the lens, so a selection change can never yank it.
 *
 * Every animated value is integrated by one coroutine from vsync timestamps, so the motion is
 * identical at 60, 90 and 120Hz and no pointer event ever restarts an animation.
 */
internal class NavLensController(
    private val scope: CoroutineScope,
    private val density: Float,
) {
    private val frameState = mutableStateOf(NavFrame())
    var frame: NavFrame
        get() = frameState.value
        private set(value) {
            frameState.value = value
        }

    var phase by mutableStateOf(LensPhase.Idle)
        private set
    var onPhaseChanged: ((LensPhase) -> Unit)? = null

    /** The tab under the finger while a drag is live, or null at rest. Drives the tab pop. */
    var hovered by mutableStateOf<Int?>(null)
        private set

    val isDragging: Boolean
        get() = phase == LensPhase.Dragging

    /** The selected tab. A drag never writes this: only a release or a tap does. */
    var committedIndex: Int = 0
        private set

    private val pops = ArrayList<MutableState<Float>>(4)
    private val popVelocities = ArrayList<Float>(4)
    private var popsMoving = false

    private var metricsRef: LensMetrics? = null
    private var lensHidden = false
    private var initialised = false
    private var lensJob: Job? = null
    private var motionReduced = false

    // The finger, in bar-local pixels.
    private var pointerX = 0f
    private var lastDragX = 0f
    private var lastDragT = 0L
    private var dragVelocity = 0f // bar pixels per millisecond

    // The lens, in bar-local pixels, and its velocity in pixels per second.
    private var lensX = 0f
    private var lensVelocity = 0f
    private var lensTarget = 0f

    // Expansion: 0 is the resting capsule, 1 the grown lens.
    private var presence = 0f
    private var presenceVelocity = 0f
    private var presenceTarget = 0f

    // The bar's own pop and settle lean, integrated by the same loop as the lens.
    private var barScale = 1f
    private var barScaleVelocity = 0f
    private var barScaleTarget = 1f
    private var barShift = 0f
    private var barShiftVelocity = 0f

    // Work counters for the capture harness: what a gesture actually did, not a guess.
    var frameWrites = 0
        private set
    var dragFrames = 0
        private set
    var moveWrites = 0
        private set
    var lensRecords = 0
        private set

    /** How many frame loops were started. A drag must start exactly one. */
    var loopsStarted = 0
        private set

    /** The lens draw re-recorded its glass sample. */
    fun onLensRecorded() {
        lensRecords++
    }

    /** Records how the settle actually ran, so a device can be profiled without a debugger. */
    private fun publishFrameStats(intervals: FloatArray, count: Int) {
        if (count == 0) return
        val sorted = intervals.copyOf(count).sortedArray()
        fun percentile(fraction: Float): Float = sorted[((sorted.size - 1) * fraction).toInt()]
        val p50 = percentile(0.5f)
        val p95 = percentile(0.95f)
        val worst = sorted.last()
        EvoGeometry.metric("nav-release-frames", count.toFloat())
        EvoGeometry.metric("nav-release-p50-ms", p50)
        EvoGeometry.metric("nav-release-p95-ms", p95)
        EvoGeometry.metric("nav-release-max-ms", worst)
        // A plain JVM unit test has no android.util.Log; only a real device or Robolectric logs.
        if (Build.VERSION.SDK_INT > 0) {
            runCatching {
                android.util.Log.i(
                    "ExecNav",
                    "release settle frames=$count p50=" + "%.1f".format(p50) +
                        "ms p95=" + "%.1f".format(p95) + "ms max=" + "%.1f".format(worst) + "ms",
                )
            }
        }
    }

    private fun publishMetrics() {
        EvoGeometry.metric("nav-frame-writes", frameWrites.toFloat())
        EvoGeometry.metric("nav-drag-frames", dragFrames.toFloat())
        EvoGeometry.metric("nav-move-writes", moveWrites.toFloat())
        EvoGeometry.metric("nav-lens-records", lensRecords.toFloat())
    }

    /** Scale of an individual tab, animated by the same frame loop as the lens. */
    fun popState(index: Int): MutableState<Float> {
        while (pops.size <= index) {
            pops.add(mutableStateOf(1f))
            popVelocities.add(0f)
        }
        return pops[index]
    }

    /**
     * Settings is open: the bar stays as chrome, but no tab is selected and the lens is not
     * drawn. Its position is kept, so returning to a tab needs no catch-up.
     */
    fun hideLens() {
        lensHidden = true
        cancelLensJob()
        writeFrame(metricsRef ?: return)
    }

    /** The tab a bar-local x sits in. */
    fun indexAt(metrics: LensMetrics, x: Float): Int = indexFor(metrics, x)

    /**
     * The finger landed on the bar: the bubble goes straight under it, with no animation in
     * between, and swells a little. A new touch also takes the bubble back from a glide that is
     * still running.
     */
    fun press(metrics: LensMetrics, x: Float, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (!initialised) {
            snapToRest(metrics, selectedIndex)
            return
        }
        if (phase == LensPhase.Dragging) return
        cancelLensJob()
        pointerX = clampCentre(metrics, x)
        lensX = pointerX
        lensVelocity = 0f
        lensTarget = lensX
        dragVelocity = 0f
        lastDragX = lensX
        presenceTarget = LENS_PRESS_PRESENCE
        barScaleTarget = 1f
        updatePhase(LensPhase.Pressed)
        writeFrame(metrics)
        startLoop(reducedMotion)
    }

    /** The finger crossed touch slop: the lens grows and tracks the finger directly. */
    fun dragStart(metrics: LensMetrics, x: Float, timeMs: Long, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        cancelLensJob()
        updatePhase(LensPhase.Dragging)
        presenceTarget = 1f
        barScaleTarget = LENS_BAR_DRAG_SCALE
        pointerX = clampCentre(metrics, x)
        // The lens jumps to the finger at once: no spring may lag behind the first move.
        lensX = pointerX
        lensVelocity = 0f
        dragVelocity = 0f
        lastDragX = lensX
        lastDragT = timeMs
        updateHovered(indexFor(metrics, lensX))
        writeFrame(metrics)
        startLoop(reducedMotion)
    }

    /** Every pointer move lands here. Nothing restarts: the centre is simply written. */
    fun dragTo(metrics: LensMetrics, x: Float, timeMs: Long) {
        if (phase != LensPhase.Dragging) return
        val target = clampCentre(metrics, x)
        val dt = (timeMs - lastDragT).coerceAtLeast(1L)
        val instantaneous = (target - lastDragX) / dt
        dragVelocity = if (dragVelocity == 0f) instantaneous else dragVelocity * 0.65f + instantaneous * 0.35f
        lastDragX = target
        lastDragT = timeMs
        pointerX = target
        lensX = target
        moveWrites++
        updateHovered(indexFor(metrics, lensX))
        writeFrame(metrics)
    }

    /**
     * The finger lifted. Navigation commits here and only here, to the tab nearest the release
     * point; the finger's velocity is carried into the spring so the lens glides to it instead
     * of snapping. Returns the tab that was committed.
     */
    fun release(metrics: LensMetrics, releaseX: Float, reducedMotion: Boolean): Int {
        metricsRef = metrics
        motionReduced = reducedMotion
        // Velocity-aware commit. A flick may carry the commit one tab further, but only once the
        // finger has already passed the current tab's centre line in that direction: a release
        // that is squarely on a tab always commits that tab, however fast it arrived.
        val releaseIndex = indexFor(metrics, releaseX)
        val projected = releaseX + dragVelocity * RELEASE_PROJECTION_MS
        val direction = (indexFor(metrics, projected) - releaseIndex).coerceIn(-1, 1)
        val pastCentre = direction > 0 && releaseX > centreOf(metrics, releaseIndex) ||
            direction < 0 && releaseX < centreOf(metrics, releaseIndex)
        val target = if (pastCentre) {
            (releaseIndex + direction).coerceIn(0, metrics.tabCount - 1)
        } else {
            releaseIndex
        }
        committedIndex = target
        if (phase != LensPhase.Dragging && phase != LensPhase.Pressed) return target
        updatePhase(LensPhase.Settling)
        lensTarget = centreOf(metrics, target)
        lensVelocity = (dragVelocity * 1000f).coerceIn(
            -metrics.tabWidth * 12f,
            metrics.tabWidth * 12f,
        )
        presenceTarget = 0f
        barScaleTarget = 1f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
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
        lensTarget = centreOf(metrics, selectedIndex)
        lensVelocity = 0f
        presenceTarget = 0f
        barScaleTarget = 1f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** A tap that never became a drag: the lens only loses its press swell. */
    fun endPress(reducedMotion: Boolean) {
        motionReduced = reducedMotion
        if (phase != LensPhase.Pressed) return
        updatePhase(LensPhase.Settling)
        presenceTarget = 0f
        barScaleTarget = 1f
        startLoop(reducedMotion)
    }

    /** A tap glides the lens to the tapped tab with the same spring, without growing it. */
    fun tap(metrics: LensMetrics, fromIndex: Int, toIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        committedIndex = toIndex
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
        lensTarget = centreOf(metrics, toIndex)
        lensVelocity = 0f
        presenceTarget = 0f
        barScaleTarget = 1f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** Keep the one lens resting on [index]; glide there when it is already on screen. */
    fun rest(metrics: LensMetrics, index: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        motionReduced = reducedMotion
        if (lensHidden) {
            lensHidden = false
            writeFrame(metrics)
        }
        if (!initialised) {
            snapToRest(metrics, index)
            return
        }
        // A gesture owns the lens: a selection change must never override it.
        if (phase == LensPhase.Dragging || phase == LensPhase.Pressed) return
        val target = centreOf(metrics, index)
        if (phase == LensPhase.Settling && abs(lensTarget - target) < 0.5f) return
        if (phase == LensPhase.Idle && abs(lensX - target) < 0.5f && presence < 0.01f) return
        if (phase != LensPhase.Settling) updatePhase(LensPhase.Settling)
        committedIndex = index
        lensTarget = target
        presenceTarget = 0f
        barScaleTarget = 1f
        startLoop(reducedMotion)
    }

    /** A commit leans the bar into the direction of travel; the same loop springs it back. */
    fun nudge(direction: Int, reducedMotion: Boolean) {
        if (reducedMotion) return
        barShiftVelocity += 34f * density * direction
        if (lensJob == null) startLoop(false)
    }

    private fun snapToRest(metrics: LensMetrics, index: Int) {
        cancelLensJob()
        initialised = true
        updatePhase(LensPhase.Idle)
        lensX = centreOf(metrics, index)
        lensTarget = lensX
        lensVelocity = 0f
        pointerX = lensX
        presence = 0f
        presenceVelocity = 0f
        presenceTarget = 0f
        barScale = 1f
        barScaleVelocity = 0f
        barScaleTarget = 1f
        barShift = 0f
        barShiftVelocity = 0f
        dragVelocity = 0f
        committedIndex = index
        updateHovered(null)
        writeFrame(metrics)
        publishMetrics()
    }

    private fun updatePhase(value: LensPhase) {
        if (phase == value) return
        phase = value
        publishMetrics()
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

    /**
     * One coroutine drives every animated value, and only while something is actually moving.
     * Frame deltas come from vsync timestamps, so the physics are identical at 60, 90 and 120Hz
     * instead of assuming a 16ms step.
     */
    private fun startLoop(reducedMotion: Boolean) {
        cancelLensJob()
        if (reducedMotion) {
            // Reduced motion still tracks the finger and lands exactly, without oscillation.
            if (phase != LensPhase.Dragging) {
                lensX = lensTarget
                lensVelocity = 0f
            }
            presence = presenceTarget
            presenceVelocity = 0f
            barScale = barScaleTarget
            barScaleVelocity = 0f
            barShift = 0f
            barShiftVelocity = 0f
            for (index in 0 until pops.size) {
                pops[index].value = if (index == hovered) LENS_TAB_POP else 1f
                popVelocities[index] = 0f
            }
            if (phase == LensPhase.Settling || phase == LensPhase.Pressed) updatePhase(LensPhase.Idle)
            writeFrame(metricsRef ?: return)
            publishMetrics()
            return
        }
        loopsStarted++
        lensJob = scope.launch {
            var last = withFrameNanos { it }
            // Vsync intervals are the honest frame-timing signal available to an animation loop:
            // a dropped frame shows up as a gap. The buffer is allocated once per gesture, never
            // per frame, and is only summarised when the motion comes to rest.
            val intervals = FloatArray(600)
            var samples = 0
            while (true) {
                val now = withFrameNanos { it }
                val intervalMs = (now - last) / 1_000_000f
                val dt = ((now - last) / 1_000_000_000f).coerceIn(1f / 240f, 1f / 30f)
                last = now
                if (samples < intervals.size) {
                    intervals[samples] = intervalMs
                    samples++
                }
                val metrics = metricsRef ?: break
                step(metrics, dt)
                writeFrame(metrics)
                if (settled(metrics)) {
                    publishFrameStats(intervals, samples)
                    if (phase == LensPhase.Settling || phase == LensPhase.Pressed) {
                        updatePhase(LensPhase.Idle)
                        lensX = lensTarget
                        lensVelocity = 0f
                        presence = presenceTarget
                        presenceVelocity = 0f
                        barScale = barScaleTarget
                        barScaleVelocity = 0f
                        barShift = 0f
                        barShiftVelocity = 0f
                        writeFrame(metrics)
                    }
                    publishMetrics()
                    break
                }
            }
        }
    }

    private fun step(metrics: LensMetrics, dt: Float) {
        if (phase == LensPhase.Dragging) {
            // The finger owns the lens: no spring may lag behind it.
            lensX = pointerX
            lensVelocity = 0f
            dragFrames++
            if (dragFrames == 1) EvoGeometry.flag("evo-nav-state", "dragLoopRan", true)
        } else {
            lensVelocity += springAcceleration(
                lensX,
                lensVelocity,
                lensTarget,
                LENS_CENTRE_STIFFNESS,
                LENS_CENTRE_DAMPING,
            ) * dt
            lensX += lensVelocity * dt
        }
        presenceVelocity += springAcceleration(
            presence,
            presenceVelocity,
            presenceTarget,
            LENS_PRESENCE_STIFFNESS,
            damping = 1f,
        ) * dt
        presence = (presence + presenceVelocity * dt).coerceIn(0f, 1.15f)
        barScaleVelocity += springAcceleration(
            barScale,
            barScaleVelocity,
            barScaleTarget,
            LENS_BAR_STIFFNESS,
            LENS_BAR_DAMPING,
        ) * dt
        barScale += barScaleVelocity * dt
        barShiftVelocity += springAcceleration(
            barShift,
            barShiftVelocity,
            0f,
            LENS_BAR_LEAN_STIFFNESS,
            LENS_BAR_LEAN_DAMPING,
        ) * dt
        barShift += barShiftVelocity * dt
        popsMoving = updatePops(dt)
    }

    /** True once every spring has landed, so the loop can stop and the bar can idle. */
    private fun settled(metrics: LensMetrics): Boolean {
        if (phase == LensPhase.Dragging) return false
        val lensDone = abs(lensX - lensTarget) < 0.25f && abs(lensVelocity) < 4f
        val presenceDone =
            abs(presence - presenceTarget) < 0.003f && abs(presenceVelocity) < 0.05f
        val barDone = abs(barScale - barScaleTarget) < 0.001f && abs(barScaleVelocity) < 0.01f &&
            abs(barShift) < 0.2f && abs(barShiftVelocity) < 1f
        return lensDone && presenceDone && barDone && !popsMoving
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
        frameWrites++
        val grown = presence.coerceIn(0f, 1f)
        val speed = if (phase == LensPhase.Dragging && !motionReduced) {
            (abs(dragVelocity) / (metrics.tabWidth / 120f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        frame = NavFrame(
            visible = true,
            centerX = lensX,
            centerY = metrics.pillHeight / 2f,
            // The stretch is mostly horizontal, along the drag axis; the vertical squeeze stays
            // small enough that a fast drag never pulls the lens back inside the bar.
            lensScaleX = lerp(restScaleX(metrics), 1f, grown) * (1f + MeeTubeStretch * speed),
            lensScaleY = lerp(restScaleY(metrics), 1f, grown) * (1f - MeeTubeStretch / 6f * speed),
            alpha = if (initialised && !lensHidden) 1f else 0f,
            magnify = lerp(1f, MeeTubeLensZoom, grown),
            barScaleX = barScale,
            barScaleY = barScale,
            barTranslationX = barShift,
        )
        EvoGeometry.flag("evo-nav-state", "lens", initialised)
        // Test hooks: the drawn state, without asking tests to infer it from layout bounds.
        EvoGeometry.flag("evo-nav-state", "lensGrown", grown > 0.9f)
        EvoGeometry.flag("evo-nav-state", "lensSwell", grown in 0.03f..0.4f)
    }

    private fun restScaleX(metrics: LensMetrics): Float =
        (metrics.tabWidth - 4f * density) / metrics.lensWidth

    private fun restScaleY(metrics: LensMetrics): Float =
        metrics.tabHeight / metrics.lensHeight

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
    /** The selected tab, or null while a non-tab destination (Settings) is open. */
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val controller = remember(density) { NavLensController(scope, density) }
    val frameRate = rememberFrameRateHint()
    val glassIntensity = LocalGlassIntensity.current
    val highRefreshRate = LocalHighRefreshRate.current
    val navHaptics = LocalNavHaptics.current
    val haptic = LocalHapticFeedback.current
    val count = destinations.size.coerceAtLeast(1)
    // NAV-01: exactly one commit per completed gesture, and one light tick with it.
    val commit: (Int) -> Unit = { index ->
        if (navHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelect(index)
    }
    val highlight = selected != null
    val safeSelected = (selected ?: 0).coerceIn(0, count - 1)
    EvoGeometry.flag("evo-nav-state", "param$selected", true)
    EvoGeometry.flag("evo-nav-state", "selected$safeSelected", true)
    EvoGeometry.flag("evo-nav-state", "reducedMotion", reducedMotion)
    // Ask the display for its highest mode only while the lens is moving, then release the hint
    // so the system can drop back to an adaptive rate while the bar is idle.
    DisposableEffect(controller, frameRate, highRefreshRate) {
        controller.onPhaseChanged = { phase ->
            frameRate.request(highRefreshRate && phase != LensPhase.Idle)
        }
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
            LaunchedEffect(safeSelected, metrics, highlight) {
                if (highlight) {
                    controller.rest(metrics, safeSelected, reducedMotion)
                } else {
                    controller.hideLens()
                }
            }

            // 1. Outer floating glass container. It paints only the glass, directly: the
            //    icons never travel through a recorded layer, so no driver can drop them.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        // Read in the draw, not in composition: the bar's pop and settle lean
                        // must never recompose the navigation.
                        val current = controller.frame
                        drawContext.canvas.save()
                        drawContext.canvas.translate(
                            size.width / 2f + current.barTranslationX,
                            size.height / 2f,
                        )
                        drawContext.canvas.scale(current.barScaleX, current.barScaleY)
                        drawContext.canvas.translate(-size.width / 2f, -size.height / 2f)
                        drawContent()
                        drawContext.canvas.restore()
                    }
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
                    intensity = glassIntensity,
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
                glassEnabled = glassIntensity != GlassIntensity.OFF,
                modifier = Modifier.align(Alignment.TopStart),
            )

            // 3. Icons and labels are the front-most layer of the navigation.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val corner = MeeTubeNavCornerDp.dp.toPx()
                        val pill = Path().apply {
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    0f,
                                    0f,
                                    size.width,
                                    size.height,
                                    corner,
                                    corner,
                                ),
                            )
                        }
                        onDrawWithContent {
                            val current = controller.frame
                            drawContext.canvas.save()
                            drawContext.canvas.translate(
                                size.width / 2f + current.barTranslationX,
                                size.height / 2f,
                            )
                            drawContext.canvas.scale(current.barScaleX, current.barScaleY)
                            drawContext.canvas.translate(-size.width / 2f, -size.height / 2f)
                            // Clipped inside the transform, so the icons stay inside the glass
                            // while the bar pops.
                            drawContext.canvas.clipPath(pill)
                            drawContent()
                            drawContext.canvas.restore()
                        }
                    },
            ) {
                MeeTubePillContent(
                    destinations = destinations,
                    count = count,
                    safeSelected = safeSelected,
                    highlight = highlight,
                    controller = controller,
                    dark = tokens.isDark,
                    onSelect = { index ->
                        EvoGeometry.flag("evo-nav-state", "tap", true)
                        EvoGeometry.flag("evo-nav-state", "tap$index", true)
                        controller.tap(metrics, safeSelected, index, reducedMotion)
                        commit(index)
                    },
                    onPress = { x -> controller.press(metrics, x, safeSelected, reducedMotion) },
                    // A tap commits here, in the bar's own gesture handler, on the release. The
                    // tab's click action is kept for accessibility services only.
                    onTap = { x -> commit(controller.indexAt(metrics, x)) },
                    onDragStart = { x, timeMs ->
                        EvoGeometry.flag("evo-nav-state", "dragStart", true)
                        EvoGeometry.flag("evo-nav-state", "dragTabWidth", tabWidthPx > 0f)
                        if (tabWidthPx > 0f) {
                            controller.dragStart(metrics, x, timeMs, reducedMotion)
                            EvoGeometry.flag("evo-nav-state", "lensAfterStart", controller.frame.visible)
                            EvoGeometry.flag("evo-nav-state", "draggingAfterStart", controller.isDragging)
                        }
                    },
                    onDrag = { x, timeMs ->
                        EvoGeometry.flag("evo-nav-state", "dragMove", true)
                        controller.dragTo(metrics, x, timeMs)
                    },
                    onDragEnd = { x ->
                        EvoGeometry.flag("evo-nav-state", "dragEnd", true)
                        val target = controller.release(metrics, x, reducedMotion)
                        if (target != safeSelected) {
                            if (!reducedMotion) {
                                val targetX = barPaddingPx + tabWidthPx * (target + 0.5f)
                                val currentX = barPaddingPx + tabWidthPx * (safeSelected + 0.5f)
                                controller.nudge(if (targetX > currentX) 1 else -1, reducedMotion)
                            }
                            commit(target)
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
    intensity: String,
) {
    val density = LocalDensity.current.density
    val darkState = rememberUpdatedState(tokens.isDark)
    val pillBoundsState = rememberUpdatedState(pillBounds)
    val solidState = rememberUpdatedState(tokens.surface)
    val glassOffState = rememberUpdatedState(intensity == GlassIntensity.OFF)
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
                val blurScale = if (intensity == GlassIntensity.SUBTLE) 0.45f else 1f
                val saturation = if (intensity == GlassIntensity.SUBTLE) 1.1f else MeeTubeNavSaturation
                val effect = if (Build.VERSION.SDK_INT >= 31 && intensity != GlassIntensity.OFF) {
                    pillEffect(size.width, size.height, metrics.barRadius, density, blurScale, saturation)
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
                        if (glassOffState.value) {
                            // No sampling and no blur: a quiet opaque capsule with the same edge.
                            drawRoundRect(
                                color = solidState.value,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    metrics.barRadius,
                                    metrics.barRadius,
                                ),
                            )
                        } else {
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
                    // The only edge the glass has: a single light hairline, no shadow tint.
                    drawRoundRect(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            0f to Color(0x40FFFFFF),
                            0.5f to Color(0x14FFFFFF),
                            1f to Color(0x33FFFFFF),
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(metrics.barRadius, metrics.barRadius),
                        style = Stroke(width = density),
                    )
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
    /** False while Settings is open: no tab is lit and the lens stays hidden. */
    highlight: Boolean,
    controller: NavLensController,
    dark: Boolean,
    onSelect: (Int) -> Unit,
    onPress: (Float) -> Unit,
    onDragStart: (Float, Long) -> Unit,
    onDrag: (Float, Long) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDragCancel: () -> Unit,
    onTap: (Float) -> Unit,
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
    val tapHandler = rememberUpdatedState(onTap)
    val gestureEndHandler = rememberUpdatedState(onGestureEnd)
    // The handler must keep the same identity for the life of the bar: Compose compares a
    // pointerInput node by its lambda, so a lambda recreated on recomposition tears the node
    // down, and with it any gesture in flight. The lambdas above are read through their State
    // holders, so this block never has to be recreated.
    val gestureHandler = remember(count) {
        val press = pressHandler
        val dragStart = dragStartHandler
        val drag = dragHandler
        val dragEnd = dragEndHandler
        val dragCancel = dragCancelHandler
        val tap = tapHandler
        val gestureEnd = gestureEndHandler
        val block: suspend PointerInputScope.() -> Unit = {
            awaitEachGesture {
                // A system cancel (shade pulled, window focus lost) delivers no pointer event at
                // all: Compose cancels this coroutine instead. The gesture must still unwind, or
                // the lens would stay grown under a finger that is already gone.
                var finished = false
                var dragging = false
                try {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val downX = down.position.x
                    val downY = down.position.y
                    val slop = viewConfiguration.touchSlop
                    val pointerId = down.id
                    // Claim the stream from the first touch so nothing above the bar - a scroll,
                    // a pager - can take the gesture away from the finger.
                    down.consume()
                    press.value(downX)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (change.isConsumed) {
                            // Someone else took the pointer: unwind without committing anything.
                            finished = true
                            if (dragging) dragCancel.value() else gestureEnd.value()
                            break
                        }
                        if (!change.pressed) {
                            change.consume()
                            finished = true
                            if (dragging) {
                                // The release is claimed too, so no tab click fires underneath a
                                // drag that happens to end on it.
                                dragEnd.value(change.position.x)
                            } else {
                                // A tap. Navigation commits here, once, on the release: there is
                                // no second click path that could commit it again.
                                tap.value(change.position.x)
                                gestureEnd.value()
                            }
                            break
                        }
                        if (!dragging) {
                            val dx = change.position.x - downX
                            val dy = change.position.y - downY
                            if (abs(dx) >= slop && abs(dx) >= abs(dy)) {
                                dragging = true
                                change.consume()
                                dragStart.value(change.position.x, change.uptimeMillis)
                            }
                        } else {
                            change.consume()
                            drag.value(change.position.x, change.uptimeMillis)
                        }
                    }
                } finally {
                    if (!finished) {
                        if (dragging) dragCancel.value() else gestureEnd.value()
                    }
                }
            }
        }
        block
    }
    Box(
        Modifier
            .fillMaxSize()
            // One handler, at the bar level, for the whole bar: it owns the pointer from the
            // first down, so no tab child can consume a drag, and a tap commits here too. The
            // handler sits outside the padding so the glass margin is draggable as well, and it
            // resolves in the Initial pass, before the tab semantics, so a drag that ends on a
            // tab cannot also fire that tab's click. Exactly one commit happens, on release.
            .pointerInput(count, gestureHandler)
            .padding(MeeTubeNavPaddingDp.dp),
    ) {
        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                MeeTubeTab(
                    index = index,
                    destination = destination,
                    selected = highlight && index == safeSelected,
                    selectedIndex = if (highlight) safeSelected else -1,
                    controller = controller,
                    contentColor = contentColor,
                    onSelect = onSelect,
                    // The weight belongs to the row, so it is handed in from the row's scope.
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * One tab. The hover read happens in this composable's own scope, so a drag across the bar
 * recomposes one tab at a time instead of the whole row.
 */
@Composable
private fun MeeTubeTab(
    index: Int,
    destination: EvoDestination,
    selected: Boolean,
    selectedIndex: Int,
    controller: NavLensController,
    contentColor: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pop = controller.popState(index)
    // Each tab owns its interaction source so `selectable` can stay pressable while drawing
    // nothing: the Material indication (ripple plus its focus/hover state layer) is a flat grey
    // capsule clipped to this tab, i.e. a second selection surface stacked over the glass. The
    // lens is the only selection indicator, so the tab must not paint one.
    val tabInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .drawWithContent {
                // Both the pop and the hover are read here, in the draw: a drag across the bar
                // then invalidates drawing only, and never recomposes the row - which is what
                // keeps the gesture handler's node alive while the finger is moving.
                EvoGeometry.flag("evo-nav-$index", "lit", index == (controller.hovered ?: selectedIndex))
                val scale = pop.value
                drawContext.canvas.save()
                drawContext.canvas.translate(size.width / 2f, size.height / 2f)
                drawContext.canvas.scale(scale, scale)
                drawContext.canvas.translate(-size.width / 2f, -size.height / 2f)
                drawContent()
                drawContext.canvas.restore()
            }
            .clip(CircleShape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                // Pointer taps never reach this: the bar's own gesture handler consumes the
                // release and commits once. The action stays for accessibility services.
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
        // No blur source: draw nothing. The solid fill that used to be drawn here was the grey
        // slab; the hairline border below is what keeps the edge visible.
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
    blurScale: Float = 1f,
    saturation: Float = MeeTubeNavSaturation,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val blur = MeeTubeNavBlurDp * density * blurScale
    val matrix = ColorMatrix().apply { setSaturation(saturation) }
    val frost = RenderEffect.createBlurEffect(
        blur,
        blur,
        RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)),
        Shader.TileMode.CLAMP,
    )
    if (Build.VERSION.SDK_INT < 33 || width <= 0f || height <= 0f || blurScale < 0.99f) {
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

/**
 * The one selection lens.
 *
 * Everything that moves is applied to the canvas from inside the draw: the lens is measured
 * once and never again, so an animation frame invalidates drawing only. The placement is
 * fractional, which is what keeps the motion smooth at 90 and 120Hz - integer placement would
 * quantise it to whole pixels and read as stutter.
 *
 * The refraction sample is re-recorded only when an input of the sample actually changed. The
 * bar's own settle lean and the lens alpha do not change what is sampled, so they must not pay
 * for a re-record.
 */
@Composable
private fun MeeTubeLens(
    backdrop: MeeTubeBackdrop?,
    pillBounds: androidx.compose.runtime.State<Rect?>,
    controller: NavLensController,
    metrics: LensMetrics,
    dark: Boolean,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val darkState = rememberUpdatedState(dark)
    Layout(
        modifier = modifier,
        content = {
            // The node's own window position is stable: the lens is laid out once at the origin
            // of the bar and moved only on the canvas. Reading it here, outside any transform,
            // is what makes the drawn geometry below exact.
            var lensOrigin = Offset.Zero
            Box(
                Modifier
                    .onGloballyPositioned { lensOrigin = it.localToWindow(Offset.Zero) }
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
                        val sample = LensSampleKey()
                        val fallbackRim = androidx.compose.ui.graphics.Brush.linearGradient(
                            0f to Color(0x66FFFFFF.toInt()),
                            0.35f to Color(0x14FFFFFF.toInt()),
                            0.7f to Color(0x0AFFFFFF.toInt()),
                            1f to Color(0x2EFFFFFF.toInt()),
                        )
                        onDrawWithContent {
                            val native = drawContext.canvas.nativeCanvas
                            val current = controller.frame
                            // The geometry the harness reads is the geometry that is actually
                            // drawn, so it is recorded here rather than from a layout callback,
                            // which cannot see a transform that changes every frame.
                            val drawnWidth = size.width * current.lensScaleX
                            val drawnHeight = size.height * current.lensScaleY
                            val drawnCentreX = lensOrigin.x + lensPlacementX(current, metrics) + size.width / 2f
                            val drawnCentreY = lensOrigin.y + lensPlacementY(current, metrics) + size.height / 2f
                            val drawn = Rect(
                                drawnCentreX - drawnWidth / 2f,
                                drawnCentreY - drawnHeight / 2f,
                                drawnCentreX + drawnWidth / 2f,
                                drawnCentreY + drawnHeight / 2f,
                            )
                            EvoGeometry.record("evo-nav-lens", drawn)
                            EvoGeometry.record("evo-nav-indicator", drawn)
                            if (current.alpha <= 0.001f) return@onDrawWithContent
                            // The lens is laid out once, at the bar's origin, and everything that
                            // moves is applied to the canvas here. A frame therefore invalidates
                            // drawing only, and the placement stays fractional, which is what
                            // keeps the motion smooth at 90 and 120Hz.
                            drawContext.canvas.save()
                            drawContext.canvas.translate(
                                lensPlacementX(current, metrics) + size.width / 2f,
                                lensPlacementY(current, metrics) + size.height / 2f,
                            )
                            drawContext.canvas.scale(current.lensScaleX, current.lensScaleY)
                            drawContext.canvas.translate(-size.width / 2f, -size.height / 2f)
                            val currentBounds = pillBounds.value
                            val currentDark = darkState.value
                            val frost = if (currentDark) {
                                Color.White.copy(alpha = MeeTubeLensFrost)
                            } else {
                                Color.Black.copy(alpha = MeeTubeLensFrost)
                            }
                            // Observe the backdrop's generation: when the page re-records, this draw
                            // is invalidated and the sample below is re-recorded against the new page.
                            val generation = backdrop?.generation ?: -1
                            if (glassEnabled && Build.VERSION.SDK_INT >= 33 && native.isHardwareAccelerated && currentBounds != null) {
                                if (sample.needsRecord(
                                        generation = generation,
                                        centerX = current.centerX,
                                        centerY = current.centerY,
                                        scaleX = current.lensScaleX,
                                        scaleY = current.lensScaleY,
                                        magnify = current.magnify,
                                        barScaleX = current.barScaleX,
                                        barScaleY = current.barScaleY,
                                        left = currentBounds.left,
                                        top = currentBounds.top,
                                    )
                                ) {
                                    runCatching {
                                        layer.renderEffect = effect
                                        layer.record(
                                            density = this,
                                            layoutDirection = layoutDirection,
                                            size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                        ) {
                                            val sx = current.magnify * current.barScaleX / current.lensScaleX.coerceAtLeast(0.01f)
                                            val sy = current.magnify * current.barScaleY / current.lensScaleY.coerceAtLeast(0.01f)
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
                                        controller.onLensRecorded()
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
                            drawContext.canvas.restore()
                            drawContent()
                        }
                    },
            )
        },
    ) { measurables, constraints ->
        // Measured exactly once: the lens is a fixed-size node whose position lives on the
        // canvas, so no animation frame can invalidate layout.
        val placeable = measurables.first().measure(
            Constraints.fixed(
                metrics.lensWidth.roundToInt(),
                metrics.lensHeight.roundToInt(),
            ),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(0, 0)
        }
    }
}

/**
 * Where the lens sits inside the bar, in bar pixels.
 *
 * The lens is a sibling of the bar's own glass, not a child of it, so it is drawn in the bar's
 * unscaled space: pointer coordinates arrive in that same space, which is what keeps the lens
 * exactly under the finger while the bar pops around it. Fractional, and only ever applied to
 * the canvas, so a moving lens never invalidates layout.
 */
private fun lensPlacementX(frame: NavFrame, metrics: LensMetrics): Float =
    frame.centerX - metrics.lensWidth / 2f

private fun lensPlacementY(frame: NavFrame, metrics: LensMetrics): Float =
    frame.centerY - metrics.lensHeight / 2f

/** The inputs of a refraction sample, so an unchanged sample is never re-recorded. */
private class LensSampleKey {
    private var generation = Int.MIN_VALUE
    private var centerX = Float.NaN
    private var centerY = Float.NaN
    private var scaleX = Float.NaN
    private var scaleY = Float.NaN
    private var magnify = Float.NaN
    private var barScaleX = Float.NaN
    private var barScaleY = Float.NaN
    private var left = Float.NaN
    private var top = Float.NaN

    fun needsRecord(
        generation: Int,
        centerX: Float,
        centerY: Float,
        scaleX: Float,
        scaleY: Float,
        magnify: Float,
        barScaleX: Float,
        barScaleY: Float,
        left: Float,
        top: Float,
    ): Boolean {
        val changed = generation != this.generation ||
            diff(centerX, this.centerX) || diff(centerY, this.centerY) ||
            diff(scaleX, this.scaleX) || diff(scaleY, this.scaleY) ||
            diff(magnify, this.magnify) ||
            diff(barScaleX, this.barScaleX) || diff(barScaleY, this.barScaleY) ||
            diff(left, this.left) || diff(top, this.top)
        if (changed) {
            this.generation = generation
            this.centerX = centerX
            this.centerY = centerY
            this.scaleX = scaleX
            this.scaleY = scaleY
            this.magnify = magnify
            this.barScaleX = barScaleX
            this.barScaleY = barScaleY
            this.left = left
            this.top = top
        }
        return changed
    }

    private fun diff(a: Float, b: Float): Boolean =
        if (a.isNaN() || b.isNaN()) true else abs(a - b) > 0.01f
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
