package Com.Evorez.executing.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import Com.Evorez.executing.core.NavStyle
import Com.Evorez.executing.core.NavQuality
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.motion.rememberReducedMotion
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * Glass navigation: an inset capsule that frosts the page behind it, and one selection
 * capsule that follows the finger exactly while a drag is live and springs to the committed
 * tab when the gesture ends.
 *
 * Every value that moves is applied from inside the draw phase through one immutable
 * [NavFrame], so a drag never recomposes, re-measures or re-places the navigation. The
 * gesture engine keeps the selected tab and the finger apart: only a release or a tap
 * commits a tab, so a drag can never switch screens.
 */

private const val GlassNavMaxWidthDp = 480
private const val GlassNavOuterHeightDp = 68
private const val GlassNavInnerHeightDp = 56
private const val GlassNavPaddingDp = 6
private const val GlassNavCornerDp = 34
// One frost for the whole bar. It has to be strong enough that a busy page behind the
// capsule reads as colour and light rather than as sharp noise: that is the difference
// between a material that only looks like glass over a calm page and one that looks like
// glass everywhere.
private const val GlassNavBlurDp = 16f
private const val GlassNavSaturation = 1.35f
// A whisper of tint so the glass reads as glass; anything denser hides the page behind it.
private val GlassNavTintDark = 0x1F121212
private val GlassNavTintLight = 0x1AFFFFFF
private const val GlassNavNoiseAlpha = 10 / 255f
private const val RELEASE_PROJECTION_MS = 90f

/** How much the lens grows while a finger owns it. */
private const val LENS_EXPANSION = 1.06f

/** How much the lens magnifies the page sample it sits over. */
private const val LensMagnification = 1.1f

/**
 * The lens keeps more of the page's detail than the container does: it is an optical
 * element, so it magnifies a *lighter* frost instead of repeating the container's. That is
 * what makes it read as a swelling of the glass rather than as a second surface on top.
 */
private const val LensBlurShare = 0.45f
private const val CENTRE_STIFFNESS = 900f
private const val CENTRE_DAMPING = 0.92f

/**
 * The content behind the floating navigation. The glass only ever samples a small band of the
 * page, so the recorded layer is cropped to that region instead of holding the whole screen.
 * The page itself is always painted directly; the layer is a sampling source, never a
 * display path.
 */
internal class GlassBackdrop {
    var layer: GraphicsLayer? = null

    /** Where the page's own top-left sits in root space. Written on layout only. */
    var pageOrigin: Offset = Offset.Zero

    /**
     * Where the recorded sample's top-left sits in root space. Derived from [pageOrigin] and
     * the crop offset on every record; it must never be accumulated, or the glass samples a
     * band that walks up the screen a little further on every frame.
     */
    var originInRoot: Offset = Offset.Zero

    /** Root-space band the glass needs. Null means "record the whole page". */
    var region: Rect? = null
    private val generationState = mutableStateOf(0)

    /**
     * Bumped whenever [layer] is re-recorded. It is snapshot state so the glass that samples
     * the layer redraws (and re-records its own crop) when the page behind it changes.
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

private val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/**
 * Records page content into [GlassBackdrop] and places the floating navigation above it. The
 * navigation is deliberately outside the recorder so blur can never feed back into itself.
 */
@Composable
internal fun GlassBackdropHost(
    modifier: Modifier = Modifier,
    floating: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    val backdrop = remember { GlassBackdrop() }
    val ground = LocalExecutingTokens.current.background
    val groundState = rememberUpdatedState(ground)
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
                        if (Build.VERSION.SDK_INT >= 31 && native.isHardwareAccelerated) {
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
        CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
            Box(Modifier.fillMaxSize(), content = floating)
        }
    }
}

/**
 * One immutable snapshot per frame: the only navigation state the drawing observes. It is
 * read exclusively inside draw blocks, so a moving selection never recomposes the bar.
 */
internal data class NavFrame(
    val visible: Boolean = false,
    /** Selection lens centre, in bar-local pixels. */
    val centerX: Float = 0f,
    /** 1f at rest; the lens grows slightly while a finger owns it. */
    val scale: Float = 1f,
)

internal data class NavMetrics(
    val pillWidth: Float,
    val pillHeight: Float,
    val tabWidth: Float,
    val tabHeight: Float,
    val barPadding: Float,
    val barRadius: Float,
    val tabCount: Int,
)

/** The selection is always in exactly one of these states. No animation runs while it is [Idle]. */
internal enum class NavPhase { Idle, Pressed, Dragging, Settling }

/**
 * One selection capsule, one spring loop.
 *
 *  - [committedIndex] is the tab that is actually selected. Only a release or a tap writes it,
 *    so a drag can never switch screens.
 *  - [pointerX] is the raw finger position in bar pixels, written on every pointer move.
 *  - `x` is the capsule position. While a drag owns it, it *is* the finger, exactly; otherwise
 *    a spring carries it to `target` with the release velocity.
 *  - [phase] says whether a gesture owns the capsule, so a selection change can never yank it.
 *
 * The spring is integrated by one coroutine from vsync timestamps, so the motion is identical
 * at 60, 90 and 120Hz and no pointer event ever restarts an animation.
 */
internal class NavController(private val scope: CoroutineScope) {
    private val frameState = mutableStateOf(NavFrame())

    /** How strongly the spring pulls; the animation-intensity setting scales it. */
    var motionScale: Float = 1f

    var frame: NavFrame
        get() = frameState.value
        private set(value) {
            frameState.value = value
        }

    var phase by mutableStateOf(NavPhase.Idle)
        private set

    /** The tab under the finger while a drag is live, or null at rest. */
    var hovered by mutableStateOf<Int?>(null)
        private set

    /** The selected tab. A drag never writes this: only a release or a tap does. */
    var committedIndex: Int = 0
        private set

    private var metricsRef: NavMetrics? = null
    private var hidden = false
    private var initialised = false
    private var job: Job? = null

    // The finger, in bar-local pixels.
    private var pointerX = 0f
    private var lastDragX = 0f
    private var lastDragT = 0L
    private var dragVelocity = 0f // bar pixels per millisecond

    // The capsule, in bar-local pixels, and its velocity in pixels per second.
    private var x = 0f
    private var velocity = 0f
    private var target = 0f
    private var lensScale = 1f
    private var lensScaleTarget = 1f

    /** Settings is open: the bar stays as chrome, but no tab is selected and the capsule is not drawn. */
    fun hide() {
        hidden = true
        cancelJob()
        updatePhase(NavPhase.Idle)
        writeFrame(metricsRef ?: return)
    }

    /** The tab a bar-local x sits in. */
    fun indexAt(metrics: NavMetrics, x: Float): Int = indexFor(metrics, x)

    /**
     * The finger landed on the bar: the capsule goes straight under it, with no animation in
     * between. A new touch also takes it back from a glide that is still running.
     */
    fun press(metrics: NavMetrics, x: Float, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        if (!initialised) {
            snapToRest(metrics, selectedIndex)
            return
        }
        if (phase == NavPhase.Dragging) return
        cancelJob()
        pointerX = clampCentre(metrics, x)
        this.x = pointerX
        velocity = 0f
        target = this.x
        dragVelocity = 0f
        lastDragX = this.x
        lensScaleTarget = LENS_EXPANSION
        updatePhase(NavPhase.Pressed)
        writeFrame(metrics)
        // The expansion is animated by the same single loop: pressing must start it, otherwise
        // the lens would only grow once a drag began.
        startLoop(reducedMotion)
    }

    /** The finger crossed touch slop: the capsule tracks the finger directly. */
    fun dragStart(metrics: NavMetrics, x: Float, timeMs: Long) {
        metricsRef = metrics
        cancelJob()
        lensScaleTarget = LENS_EXPANSION
        updatePhase(NavPhase.Dragging)
        pointerX = clampCentre(metrics, x)
        // The capsule jumps to the finger at once: no spring may lag behind the first move.
        this.x = pointerX
        velocity = 0f
        dragVelocity = 0f
        lastDragX = this.x
        lastDragT = timeMs
        updateHovered(indexFor(metrics, this.x))
        writeFrame(metrics)
    }

    /** Every pointer move lands here. Nothing restarts: the centre is simply written. */
    fun dragTo(metrics: NavMetrics, x: Float, timeMs: Long) {
        if (phase != NavPhase.Dragging) return
        val next = clampCentre(metrics, x)
        val dt = (timeMs - lastDragT).coerceAtLeast(1L)
        val instantaneous = (next - lastDragX) / dt
        dragVelocity = if (dragVelocity == 0f) instantaneous else dragVelocity * 0.65f + instantaneous * 0.35f
        lastDragX = next
        lastDragT = timeMs
        pointerX = next
        this.x = next
        updateHovered(indexFor(metrics, this.x))
        writeFrame(metrics)
    }

    /**
     * The finger lifted. Navigation commits here and only here, to the tab nearest the release
     * point; the finger's velocity is carried into the spring so the capsule glides to it
     * instead of snapping. Returns the tab that was committed.
     */
    fun release(metrics: NavMetrics, releaseX: Float, reducedMotion: Boolean): Int {
        metricsRef = metrics
        // Velocity-aware commit. A flick may carry the commit one tab further, but only once the
        // finger has already passed the current tab's centre line in that direction: a release
        // that is squarely on a tab always commits that tab, however fast it arrived.
        val releaseIndex = indexFor(metrics, releaseX)
        val projected = releaseX + dragVelocity * RELEASE_PROJECTION_MS
        val direction = (indexFor(metrics, projected) - releaseIndex).coerceIn(-1, 1)
        val pastCentre = direction > 0 && releaseX > centreOf(metrics, releaseIndex) ||
            direction < 0 && releaseX < centreOf(metrics, releaseIndex)
        val committed = if (pastCentre) {
            (releaseIndex + direction).coerceIn(0, metrics.tabCount - 1)
        } else {
            releaseIndex
        }
        committedIndex = committed
        lensScaleTarget = 1f
        if (phase != NavPhase.Dragging && phase != NavPhase.Pressed) return committed
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, committed)
        velocity = (dragVelocity * 1000f).coerceIn(-metrics.tabWidth * 12f, metrics.tabWidth * 12f)
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
        return committed
    }

    /** A cancelled gesture: the capsule returns to the tab that is still selected. */
    fun cancel(metrics: NavMetrics, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        if (phase != NavPhase.Dragging) {
            endPress(reducedMotion)
            return
        }
        lensScaleTarget = 1f
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, selectedIndex)
        velocity = 0f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** A tap that never became a drag: the capsule returns to the tab that is still selected. */
    fun endPress(reducedMotion: Boolean) {
        if (phase != NavPhase.Pressed) return
        val metrics = metricsRef ?: return
        lensScaleTarget = 1f
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, committedIndex)
        velocity = 0f
        startLoop(reducedMotion)
    }

    /** A tap glides the capsule to the tapped tab with the same spring. */
    fun tap(metrics: NavMetrics, fromIndex: Int, toIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        committedIndex = toIndex
        if (!initialised) {
            snapToRest(metrics, toIndex)
            return
        }
        if (fromIndex == toIndex) {
            endPress(reducedMotion)
            return
        }
        cancelJob()
        lensScaleTarget = 1f
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, toIndex)
        velocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** Keep the capsule resting on [index]; glide there when it is already on screen. */
    fun rest(metrics: NavMetrics, index: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        if (hidden) {
            hidden = false
            writeFrame(metrics)
        }
        if (!initialised) {
            snapToRest(metrics, index)
            return
        }
        // A gesture owns the capsule: a selection change must never override it.
        if (phase == NavPhase.Dragging || phase == NavPhase.Pressed) return
        val centre = centreOf(metrics, index)
        if (phase == NavPhase.Settling && abs(target - centre) < 0.5f) return
        if (phase == NavPhase.Idle && abs(x - centre) < 0.5f) return
        updatePhase(NavPhase.Settling)
        committedIndex = index
        target = centre
        startLoop(reducedMotion)
    }

    private fun snapToRest(metrics: NavMetrics, index: Int) {
        cancelJob()
        initialised = true
        updatePhase(NavPhase.Idle)
        x = centreOf(metrics, index)
        target = x
        velocity = 0f
        pointerX = x
        dragVelocity = 0f
        committedIndex = index
        updateHovered(null)
        writeFrame(metrics)
    }

    private fun updatePhase(value: NavPhase) {
        phase = value
    }

    private fun updateHovered(index: Int?) {
        hovered = index
    }

    private fun indexFor(metrics: NavMetrics, x: Float): Int =
        ((x - metrics.barPadding) / metrics.tabWidth).toInt().coerceIn(0, metrics.tabCount - 1)

    private fun centreOf(metrics: NavMetrics, index: Int): Float =
        metrics.barPadding + metrics.tabWidth * (index + 0.5f)

    private fun clampCentre(metrics: NavMetrics, x: Float): Float {
        val first = centreOf(metrics, 0)
        val last = centreOf(metrics, metrics.tabCount - 1)
        return x.coerceIn(minOf(first, last), maxOf(first, last))
    }

    private fun cancelJob() {
        job?.cancel()
        job = null
    }

    /**
     * One coroutine drives the capsule, and only while it is actually moving. Frame deltas
     * come from vsync timestamps, so the physics are identical at 60, 90 and 120Hz instead of
     * assuming a 16ms step.
     */
    private fun startLoop(reducedMotion: Boolean) {
        cancelJob()
        val metrics = metricsRef ?: return
        if (reducedMotion) {
            // Reduced motion still tracks the finger and lands exactly, without oscillation.
            x = target
            velocity = 0f
            lensScale = 1f
            lensScaleTarget = 1f
            // A live gesture keeps its phase: only a settle may end here.
            if (phase == NavPhase.Settling) updatePhase(NavPhase.Idle)
            writeFrame(metrics)
            return
        }
        job = scope.launch {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceIn(1f / 240f, 1f / 30f)
                last = now
                velocity += springAcceleration(x, velocity, target) * dt
                x += velocity * dt
                stepScale(dt)
                writeFrame(metrics)
                if (abs(x - target) < 0.25f && abs(velocity) < 4f && abs(lensScale - lensScaleTarget) < 0.01f) {
                    x = target
                    velocity = 0f
                    lensScale = lensScaleTarget
                    // Only a settle ends the gesture. A press that has finished expanding stays
                    // Pressed, so the release still animates back instead of snapping.
                    if (phase == NavPhase.Settling) updatePhase(NavPhase.Idle)
                    writeFrame(metrics)
                    break
                }
            }
        }
    }

    private fun springAcceleration(value: Float, currentVelocity: Float, goal: Float): Float {
        val stiffness = CENTRE_STIFFNESS * motionScale
        val critical = 2f * sqrt(stiffness) * CENTRE_DAMPING
        return -stiffness * (value - goal) - critical * currentVelocity
    }

    /** One easing step for the lens scale; called from the same vsync loop. */
    private fun stepScale(dt: Float) {
        lensScale += (lensScaleTarget - lensScale) * (dt * 18f).coerceIn(0f, 1f)
    }

    private fun writeFrame(metrics: NavMetrics) {
        frame = NavFrame(
            visible = initialised && !hidden,
            centerX = x,
            scale = lensScale,
        )
    }
}

/**
 * The floating glass navigation. [selected] is the selected tab, or null while a non-tab
 * destination (Settings) is open.
 */
@Composable
internal fun GlassNavigation(
    destinations: List<EvoDestination>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: String = NavStyle.LIQUID_GLASS,
    glassIntensity: Float = 1f,
    animationIntensity: Float = 1f,
    labels: Boolean = true,
    haptics: Boolean = true,
    quality: String = NavQuality.AUTO,
    reducedMotionOverride: Boolean? = null,
) {
    val tokens = LocalExecutingTokens.current
    val systemReducedMotion = rememberReducedMotion()
    val reducedMotion = reducedMotionOverride ?: systemReducedMotion
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val controller = remember { NavController(scope) }
    val material = NavStyle.normalize(style)
    val context = LocalContext.current
    // "Adaptive" keeps the real backdrop blur unless the device declares itself low-RAM.
    val lowRam = remember {
        runCatching {
            context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
        }.getOrDefault(false)
    }
    val blurEnabled = material == NavStyle.LIQUID_GLASS &&
        Build.VERSION.SDK_INT >= 31 &&
        when (NavQuality.normalize(quality)) {
            NavQuality.LOW -> false
            NavQuality.HIGH -> true
            else -> !lowRam
        }
    val intensity = glassIntensity.coerceIn(0.2f, 1.6f)
    controller.motionScale = animationIntensity.coerceIn(0.4f, 1.8f)
    val count = destinations.size.coerceAtLeast(1)
    val highlight = selected != null
    val safeSelected = (selected ?: 0).coerceIn(0, count - 1)

    // "Classic" is a full-width bar; the other two materials are floating capsules.
    val classic = material == NavStyle.CLASSIC
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .then(
                if (classic) {
                    Modifier
                } else {
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .then(if (classic) Modifier else Modifier.widthIn(max = GlassNavMaxWidthDp.dp))
                .fillMaxWidth()
                .height(GlassNavOuterHeightDp.dp)
                .semantics { contentDescription = "Primary navigation" },
        ) {
            val metrics = remember(maxWidth, count, density, classic) {
                val innerWidthPx = (maxWidth.value - GlassNavPaddingDp * 2f).coerceAtLeast(0f) * density
                NavMetrics(
                    pillWidth = maxWidth.value * density,
                    pillHeight = GlassNavOuterHeightDp * density,
                    tabWidth = innerWidthPx / count,
                    tabHeight = GlassNavInnerHeightDp * density,
                    barPadding = GlassNavPaddingDp * density,
                    barRadius = if (classic) 0f else GlassNavCornerDp * density,
                    tabCount = count,
                )
            }
            val pillBounds = remember { mutableStateOf<Rect?>(null) }
            val backdrop = LocalGlassBackdrop.current
            // The capsule is the only selection indicator: it rests on the selected tab and
            // glides there when the selection changes from outside the navigation gestures.
            LaunchedEffect(safeSelected, metrics, highlight) {
                if (highlight) {
                    controller.rest(metrics, safeSelected, reducedMotion)
                } else {
                    controller.hide()
                }
            }

            // 1. The floating glass container. It paints only the glass, directly: the icons
            //    never travel through a recorded layer, so no driver can drop them.
            Box(
                Modifier
                    .fillMaxSize()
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
                GlassPill(
                    isDark = tokens.isDark,
                    metrics = metrics,
                    backdrop = backdrop,
                    pillBounds = pillBounds.value,
                    material = material,
                    blurEnabled = blurEnabled,
                    intensity = intensity,
                    surface = tokens.surface,
                )
            }

            // 2. The selection capsule, above the container glass and below the icons, so it can
            //    never obscure the selected tab's icon or label.
            SelectionCapsule(
                controller = controller,
                metrics = metrics,
                isDark = tokens.isDark,
                backdrop = backdrop,
                pillBounds = pillBounds.value,
                blurEnabled = blurEnabled,
                intensity = intensity,
            )

            // 3. Icons and labels are the front-most layer of the navigation.
            GlassPillContent(
                destinations = destinations,
                count = count,
                safeSelected = safeSelected,
                highlight = highlight,
                controller = controller,
                metrics = metrics,
                reducedMotion = reducedMotion,
                textColor = tokens.textPrimary,
                mutedColor = tokens.textSecondary,
                onSelect = onSelect,
                labels = labels,
                haptics = haptics,
            )
        }
    }
}

/**
 * The floating container glass: a blurred, saturated sample of the page behind the capsule,
 * a whisper of tint, a little grain and a single light hairline for an edge.
 */
@Composable
private fun GlassPill(
    isDark: Boolean,
    metrics: NavMetrics,
    backdrop: GlassBackdrop?,
    pillBounds: Rect?,
    material: String,
    blurEnabled: Boolean,
    intensity: Float,
    surface: Color,
) {
    val density = LocalDensity.current.density
    val darkState = rememberUpdatedState(isDark)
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
                        RoundRect(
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
                    pillEffect(density, intensity)
                } else {
                    null
                }
                val grain = ShaderBrush(
                    BitmapShader(glassNoiseBitmap(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT),
                )
                onDrawWithContent {
                    val native = drawContext.canvas.nativeCanvas
                    val hardware = native.isHardwareAccelerated && Build.VERSION.SDK_INT >= 31 &&
                        effect != null && blurEnabled
                    clipPath(path) {
                        when (material) {
                            NavStyle.CLASSIC -> drawRect(color = surface)
                            NavStyle.MINIMAL -> drawRect(
                                color = if (darkState.value) {
                                    Color(0xCC141416)
                                } else {
                                    Color(0xCCFFFDF8)
                                },
                            )
                            else -> {
                                this@onDrawWithContent.drawPillBackdrop(
                                    backdrop = backdrop,
                                    bounds = pillBoundsState.value,
                                    effect = if (hardware) effect else null,
                                    crop = cropLayer,
                                    isDark = darkState.value,
                                    cache = cropCache,
                                )
                                drawRect(brush = grain, alpha = GlassNavNoiseAlpha * intensity)
                                // A whisper of tint scaled by the glass-intensity setting.
                                drawRect(
                                    color = if (darkState.value) {
                                        Color(0x14121212)
                                    } else {
                                        Color(0x14FAFAFA)
                                    },
                                    alpha = intensity,
                                )
                            }
                        }
                    }
                    // The only edge the glass has: a single light hairline, no shadow tint.
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0f to Color(0x40FFFFFF),
                            0.5f to Color(0x14FFFFFF),
                            1f to Color(0x33FFFFFF),
                        ),
                        cornerRadius = CornerRadius(metrics.barRadius, metrics.barRadius),
                        style = Stroke(width = density),
                    )
                }
            },
    )
}

/**
 * The one selection lens.
 *
 * It is not a pill painted on top of the glass: it is the same glass, swollen. Inside the lens
 * the page sample is magnified and frosted *less* than the container around it, which is what
 * makes it read as an optical element with depth rather than as a grey capsule sitting on the
 * bar. It carries no border of its own - the container already has the only hairline - and no
 * flat fill: just the sample, a whisper of tint and one specular highlight on its top edge.
 *
 * Placed from the draw phase, so a drag invalidates drawing only.
 */
@Composable
private fun SelectionCapsule(
    controller: NavController,
    metrics: NavMetrics,
    isDark: Boolean,
    backdrop: GlassBackdrop?,
    pillBounds: Rect?,
    blurEnabled: Boolean,
    intensity: Float,
) {
    val darkState = rememberUpdatedState(isDark)
    val backdropState = rememberUpdatedState(backdrop)
    val boundsState = rememberUpdatedState(pillBounds)
    val lensCropCache = remember { PillCropCache() }
    Box(
        Modifier
            .fillMaxSize()
            .evoGeometry("evo-nav-indicator")
            .drawWithCache {
                // Created in the draw cache, exactly like the container's own sample layer:
                // the layer is a draw-phase resource, not composition state.
                val cropLayer = obtainGraphicsLayer()
                val lensEffect = if (Build.VERSION.SDK_INT >= 31) {
                    pillEffect(density, intensity * LensBlurShare)
                } else {
                    null
                }
                val capsuleWidth = metrics.tabWidth - 4.dp.toPx()
                val capsuleHeight = metrics.tabHeight
                val radius = capsuleHeight / 2f
                val corner = CornerRadius(radius, radius)
                onDrawWithContent {
                    val frame = controller.frame
                    if (!frame.visible) return@onDrawWithContent
                    val dark = darkState.value
                    val width = capsuleWidth * frame.scale
                    val height = capsuleHeight * frame.scale
                    val left = frame.centerX - width / 2f
                    val top = (size.height - height) / 2f
                    val topLeft = Offset(left, top)
                    val capsuleSize = Size(width, height)
                    // Published for the layout contract: the lens is the one authoritative
                    // selection, so its position and width are observable.
                    Com.Evorez.executing.ui.components.EvoGeometry.metric("evo-nav-lens-center", frame.centerX)
                    Com.Evorez.executing.ui.components.EvoGeometry.metric("evo-nav-lens-width", width)
                    val path = Path().apply {
                        addRoundRect(RoundRect(left, top, left + width, top + height, radius, radius))
                    }
                    // A sample needs a hardware canvas; anything else would turn the lens into
                    // a flat block, so it falls back to plain glass instead.
                    val canSample = blurEnabled && Build.VERSION.SDK_INT >= 31 &&
                        drawContext.canvas.nativeCanvas.isHardwareAccelerated &&
                        backdropState.value?.layer != null && boundsState.value != null
                    clipPath(path) {
                        if (canSample) {
                            withTransform({
                                scale(
                                    LensMagnification,
                                    LensMagnification,
                                    pivot = Offset(left + width / 2f, top + height / 2f),
                                )
                            }) {
                                this@onDrawWithContent.drawPillBackdrop(
                                    backdrop = backdropState.value,
                                    bounds = boundsState.value,
                                    effect = lensEffect,
                                    crop = cropLayer,
                                    isDark = dark,
                                    cache = lensCropCache,
                                    tint = false,
                                )
                            }
                        } else {
                            // No recorded page to sample: the lens stays a lightening of the
                            // material, never a solid slab.
                            drawRoundRect(
                                color = Color.White.copy(alpha = if (dark) 0.10f else 0.34f),
                                topLeft = topLeft,
                                size = capsuleSize,
                                cornerRadius = corner,
                            )
                        }
                        // A whisper of tint keeps the lens in the same material family as the
                        // container without hiding what is behind it.
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (dark) 0.06f else 0.12f),
                            topLeft = topLeft,
                            size = capsuleSize,
                            cornerRadius = corner,
                        )
                        // One specular highlight, top edge only. This is the whole "border" the
                        // lens gets, so the bar can never show two outlines.
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (dark) 0.30f else 0.55f),
                                1f to Color.Transparent,
                                startY = top,
                                endY = top + height * 0.62f,
                            ),
                            topLeft = Offset(left, top),
                            size = Size(width, height * 0.62f),
                        )
                    }
                }
            },
    )
}

/**
 * The tab icons and labels. This is the front-most navigation layer.
 *
 * Gestures are resolved here, once, for the whole bar: the pointer is tracked continuously
 * from the first frame past touch slop, and every move is forwarded to the controller as it
 * arrives. Nothing about the drag is buffered until the gesture ends, and no pointer event
 * restarts an animation.
 */
@Composable
private fun GlassPillContent(
    destinations: List<EvoDestination>,
    count: Int,
    safeSelected: Int,
    /** False while Settings is open: no tab is lit and the capsule stays hidden. */
    highlight: Boolean,
    controller: NavController,
    metrics: NavMetrics,
    reducedMotion: Boolean,
    textColor: Color,
    mutedColor: Color,
    onSelect: (Int) -> Unit,
    labels: Boolean,
    haptics: Boolean,
) {
    // pointerInput keeps its block across recompositions, so the handlers must be read through
    // updated state: a stale capture would navigate with a stale selected tab.
    val selectedState = rememberUpdatedState(safeSelected)
    val hapticsState = rememberUpdatedState(haptics)
    val labelsState = rememberUpdatedState(labels)
    val hapticFeedback = LocalHapticFeedback.current
    val reducedMotionState = rememberUpdatedState(reducedMotion)
    val selectState = rememberUpdatedState(onSelect)
    // The handler must keep the same identity for the life of the bar: Compose compares a
    // pointerInput node by its lambda, so a lambda recreated on recomposition tears the node
    // down, and with it any gesture in flight.
    val gestureHandler = remember(controller, metrics) {
        val block: suspend PointerInputScope.() -> Unit = {
            awaitEachGesture {
                // A system cancel (shade pulled, window focus lost) delivers no pointer event at
                // all: Compose cancels this coroutine instead. The gesture must still unwind, or
                // the capsule would stay under a finger that is already gone.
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
                    controller.press(metrics, downX, selectedState.value, reducedMotionState.value)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (change.isConsumed) {
                            // Someone else took the pointer: unwind without committing anything.
                            finished = true
                            if (dragging) {
                                controller.cancel(metrics, selectedState.value, reducedMotionState.value)
                            } else {
                                controller.endPress(reducedMotionState.value)
                            }
                            break
                        }
                        if (!change.pressed) {
                            change.consume()
                            finished = true
                            if (dragging) {
                                // The release is claimed too, so no tab click fires underneath a
                                // drag that happens to end on it. Navigation commits here, once.
                                val from = selectedState.value
                                val target = controller.release(metrics, change.position.x, reducedMotionState.value)
                                if (target != from) {
                                    if (hapticsState.value) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    selectState.value(target)
                                }
                            } else {
                                // A tap. Navigation commits here, once, on the release: there is
                                // no second click path that could commit it again. Tapping a tab
                                // while Settings is open leaves Settings for that tab.
                                val from = selectedState.value
                                val target = controller.indexAt(metrics, change.position.x)
                                controller.tap(metrics, from, target, reducedMotionState.value)
                                if (target != from && hapticsState.value) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                selectState.value(target)
                            }
                            break
                        }
                        if (!dragging) {
                            val dx = change.position.x - downX
                            val dy = change.position.y - downY
                            if (abs(dx) >= slop && abs(dx) >= abs(dy)) {
                                dragging = true
                                change.consume()
                                controller.dragStart(metrics, change.position.x, change.uptimeMillis)
                            }
                        } else {
                            change.consume()
                            controller.dragTo(metrics, change.position.x, change.uptimeMillis)
                        }
                    }
                } finally {
                    if (!finished) {
                        if (dragging) {
                            controller.cancel(metrics, selectedState.value, reducedMotionState.value)
                        } else {
                            controller.endPress(reducedMotionState.value)
                        }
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
            .padding(GlassNavPaddingDp.dp),
    ) {
        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                GlassTab(
                    index = index,
                    destination = destination,
                    selected = highlight && index == safeSelected,
                    textColor = textColor,
                    mutedColor = mutedColor,
                    onSelect = onSelect,
                    labels = labelsState.value,
                    // The weight belongs to the row, so it is handed in from the row's scope.
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One tab. The capsule is the selection indicator, so the tab itself paints none. */
@Composable
private fun GlassTab(
    index: Int,
    destination: EvoDestination,
    selected: Boolean,
    textColor: Color,
    mutedColor: Color,
    onSelect: (Int) -> Unit,
    labels: Boolean,
    modifier: Modifier = Modifier,
) {
    // Each tab owns its interaction source so `selectable` can stay pressable while drawing
    // nothing: the Material indication (ripple plus its focus/hover state layer) is a flat grey
    // capsule clipped to this tab, i.e. a second selection surface stacked over the glass.
    val tabInteraction = remember { MutableInteractionSource() }
    val tint = if (selected) textColor else mutedColor
    Column(
        modifier = modifier
            .fillMaxHeight()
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
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        if (labels) {
            Text(
                destination.label,
                style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    Com.Evorez.executing.ui.components.EvoGeometry.flag(
                        "evo-nav-$index",
                        "truncated",
                        result.hasVisualOverflow,
                    )
                },
            )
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
    backdrop: GlassBackdrop?,
    bounds: Rect?,
    effect: androidx.compose.ui.graphics.RenderEffect?,
    crop: GraphicsLayer,
    isDark: Boolean,
    cache: PillCropCache,
    tint: Boolean = true,
) {
    val recorder = backdrop ?: return
    val source = recorder.layer
    if (source == null || bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
        // No recorded page to sample (API 26-30, software rendering): draw nothing. The
        // hairline border is what keeps the edge visible.
        return
    }
    val generation = recorder.generation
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
                    -(bounds.left - recorder.originInRoot.x),
                    -(bounds.top - recorder.originInRoot.y),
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
    if (tint) {
        drawRect(Color(if (isDark) GlassNavTintDark else GlassNavTintLight))
    }
}

/** The glass itself: a 3dp frost with lifted saturation. No refraction, no magnification. */
private fun pillEffect(
    density: Float,
    intensity: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    // The glass-intensity slider scales the frost itself, not just the tint on top of it.
    val blur = GlassNavBlurDp * density * intensity.coerceIn(0.4f, 1.6f)
    val matrix = ColorMatrix().apply { setSaturation(GlassNavSaturation) }
    RenderEffect.createBlurEffect(
        blur,
        blur,
        RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)),
        Shader.TileMode.CLAMP,
    )
}.getOrNull()?.asComposeRenderEffect()

private val glassNoise: Bitmap by lazy {
    val size = 96
    val pixels = IntArray(size * size)
    val random = Random(7)
    for (index in pixels.indices) {
        val value = random.nextInt(256)
        pixels[index] = (0xFF shl 24) or (value shl 16) or (value shl 8) or value
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

private fun glassNoiseBitmap(): Bitmap = glassNoise
