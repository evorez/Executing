package com.executing.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.motion.rememberReducedMotion
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/*
 * The bottom dock: an opaque, full-width bar with a hairline on top and one selection pill
 * that follows the finger exactly while a drag is live and springs to the committed tab when
 * the gesture ends.
 *
 * Every value that moves is applied from inside the draw phase through one immutable
 * [NavFrame], so a drag never recomposes, re-measures or re-places the dock. The gesture
 * engine keeps the selected tab and the finger apart: only a release or a tap commits a
 * tab, so a drag can never switch screens.
 */

private const val RELEASE_PROJECTION_MS = 90f
private const val CENTRE_STIFFNESS = 900f
private const val CENTRE_DAMPING = 0.92f

/** Space between the dock edge and the selection pill, on every side. */
private val DockPillInset = 6.dp

/**
 * One immutable snapshot per frame: the only navigation state the drawing observes. It is
 * read exclusively inside draw blocks, so a moving selection never recomposes the dock.
 */
internal data class NavFrame(
    val visible: Boolean = false,
    /** Selection pill centre, in dock-local pixels. */
    val centerX: Float = 0f,
)

internal data class NavMetrics(
    val tabWidth: Float,
    val pillHeight: Float,
    val tabCount: Int,
)

/** The selection is always in exactly one of these states. No animation runs while it is [Idle]. */
internal enum class NavPhase { Idle, Pressed, Dragging, Settling }

/**
 * One selection pill, one spring loop.
 *
 *  - [committedIndex] is the tab that is actually selected. Only a release or a tap writes it,
 *    so a drag can never switch screens.
 *  - [pointerX] is the raw finger position in dock pixels, written on every pointer move.
 *  - `x` is the pill position. While a drag owns it, it *is* the finger, exactly; otherwise a
 *    spring carries it to `target` with the release velocity.
 *  - [phase] says whether a gesture owns the pill, so a selection change can never yank it.
 *
 * The spring is integrated by one coroutine from vsync timestamps, so the motion is identical
 * at 60, 90 and 120Hz and no pointer event ever restarts an animation.
 */
internal class NavController(private val scope: CoroutineScope) {
    private val frameState = mutableStateOf(NavFrame())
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

    // The finger, in dock-local pixels.
    private var pointerX = 0f
    private var lastDragX = 0f
    private var lastDragT = 0L
    private var dragVelocity = 0f // dock pixels per millisecond

    // The pill, in dock-local pixels, and its velocity in pixels per second.
    private var x = 0f
    private var velocity = 0f
    private var target = 0f

    /** Settings is open: the dock stays as chrome, but no tab is selected and the pill is not drawn. */
    fun hide() {
        hidden = true
        cancelJob()
        updatePhase(NavPhase.Idle)
        writeFrame(metricsRef ?: return)
    }

    /** The tab a dock-local x sits in. */
    fun indexAt(metrics: NavMetrics, pointer: Float): Int = indexFor(metrics, pointer)

    /**
     * The finger landed on the dock: the pill goes straight under it, with no animation in
     * between. A new touch also takes it back from a glide that is still running.
     */
    fun press(metrics: NavMetrics, pointer: Float, selectedIndex: Int) {
        metricsRef = metrics
        if (!initialised) {
            snapToRest(metrics, selectedIndex)
            return
        }
        if (phase == NavPhase.Dragging) return
        cancelJob()
        pointerX = clampCentre(metrics, pointer)
        this.x = pointerX
        velocity = 0f
        target = this.x
        dragVelocity = 0f
        lastDragX = this.x
        updatePhase(NavPhase.Pressed)
        writeFrame(metrics)
    }

    /** The finger crossed touch slop: the pill tracks the finger directly. */
    fun dragStart(metrics: NavMetrics, pointer: Float, timeMs: Long) {
        metricsRef = metrics
        cancelJob()
        updatePhase(NavPhase.Dragging)
        pointerX = clampCentre(metrics, pointer)
        // The pill jumps to the finger at once: no spring may lag behind the first move.
        this.x = pointerX
        velocity = 0f
        dragVelocity = 0f
        lastDragX = this.x
        lastDragT = timeMs
        updateHovered(indexFor(metrics, this.x))
        writeFrame(metrics)
    }

    /** Every pointer move lands here. Nothing restarts: the centre is simply written. */
    fun dragTo(metrics: NavMetrics, pointer: Float, timeMs: Long) {
        if (phase != NavPhase.Dragging) return
        val next = clampCentre(metrics, pointer)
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
     * point; the finger's velocity is carried into the spring so the pill glides to it instead
     * of snapping. Returns the tab that was committed.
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
        if (phase != NavPhase.Dragging && phase != NavPhase.Pressed) return committed
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, committed)
        velocity = (dragVelocity * 1000f).coerceIn(-metrics.tabWidth * 12f, metrics.tabWidth * 12f)
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
        return committed
    }

    /** A cancelled gesture: the pill returns to the tab that is still selected. */
    fun cancel(metrics: NavMetrics, selectedIndex: Int, reducedMotion: Boolean) {
        metricsRef = metrics
        if (phase != NavPhase.Dragging) {
            endPress(reducedMotion)
            return
        }
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, selectedIndex)
        velocity = 0f
        dragVelocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** A tap that never became a drag: the pill returns to the tab that is still selected. */
    fun endPress(reducedMotion: Boolean) {
        if (phase != NavPhase.Pressed) return
        val metrics = metricsRef ?: return
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, committedIndex)
        velocity = 0f
        startLoop(reducedMotion)
    }

    /** A tap glides the pill to the tapped tab with the same spring. */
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
        updatePhase(NavPhase.Settling)
        target = centreOf(metrics, toIndex)
        velocity = 0f
        updateHovered(null)
        startLoop(reducedMotion)
    }

    /** Keep the pill resting on [index]; glide there when it is already on screen. */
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
        // A gesture owns the pill: a selection change must never override it.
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

    private fun indexFor(metrics: NavMetrics, pointer: Float): Int =
        (pointer / metrics.tabWidth).toInt().coerceIn(0, metrics.tabCount - 1)

    private fun centreOf(metrics: NavMetrics, index: Int): Float = metrics.tabWidth * (index + 0.5f)

    private fun clampCentre(metrics: NavMetrics, pointer: Float): Float =
        pointer.coerceIn(centreOf(metrics, 0), centreOf(metrics, metrics.tabCount - 1))

    private fun cancelJob() {
        job?.cancel()
        job = null
    }

    /**
     * One coroutine drives the pill, and only while it is actually moving. Frame deltas come
     * from vsync timestamps, so the physics are identical at 60, 90 and 120Hz instead of
     * assuming a 16ms step.
     */
    private fun startLoop(reducedMotion: Boolean) {
        cancelJob()
        val metrics = metricsRef ?: return
        if (reducedMotion) {
            // Reduced motion still tracks the finger and lands exactly, without oscillation.
            x = target
            velocity = 0f
            if (phase == NavPhase.Settling || phase == NavPhase.Pressed) updatePhase(NavPhase.Idle)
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
                writeFrame(metrics)
                if (abs(x - target) < 0.25f && abs(velocity) < 4f) {
                    x = target
                    velocity = 0f
                    updatePhase(NavPhase.Idle)
                    writeFrame(metrics)
                    break
                }
            }
        }
    }

    private fun springAcceleration(value: Float, currentVelocity: Float, goal: Float): Float {
        val critical = 2f * sqrt(CENTRE_STIFFNESS) * CENTRE_DAMPING
        return -CENTRE_STIFFNESS * (value - goal) - critical * currentVelocity
    }

    private fun writeFrame(metrics: NavMetrics) {
        frame = NavFrame(
            visible = initialised && !hidden,
            centerX = x,
        )
    }
}

/**
 * The opaque bottom dock, styled exactly like the Settings segmented control: a full-width
 * surface with an inset, hairline-bordered container whose selected tab is a solid accent
 * pill. [selected] is the selected tab, or null while a non-tab destination (Settings) is open.
 */
@Composable
internal fun DockNavigation(
    destinations: List<EvoDestination>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val controller = remember { NavController(scope) }
    val count = destinations.size.coerceAtLeast(1)
    val highlight = selected != null
    val safeSelected = (selected ?: 0).coerceIn(0, count - 1)
    val shape = RoundedCornerShape(EvoTokens.ControlRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            // The dock band is the page background itself, so nothing shows through it: the
            // segmented container sits on a fully opaque, completely dark surface.
            .background(tokens.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(EvoTokens.BottomNavHeight)
                .clip(shape)
                .background(tokens.surface, shape)
                .border(1.dp, tokens.hairline, shape)
                .evoGeometry("evo-bottom-nav")
                .semantics { contentDescription = "Primary navigation" },
        ) {
            val metrics = remember(maxWidth, count, density) {
                NavMetrics(
                    // One tab's width, not the whole row: the pill, the tap targets and the
                    // spring target all index by this value.
                    tabWidth = maxWidth.value * density / count,
                    pillHeight = (EvoTokens.BottomNavHeight - DockPillInset * 2).value * density,
                    tabCount = count,
                )
            }
            // The pill is the only selection indicator: it rests on the selected tab and glides
            // there when the selection changes from outside the dock's own gestures.
            LaunchedEffect(safeSelected, metrics, highlight) {
                if (highlight) {
                    controller.rest(metrics, safeSelected, reducedMotion)
                } else {
                    controller.hide()
                }
            }

            // 1. The selection pill, below the icons so it can never obscure them.
            SelectionPill(
                controller = controller,
                metrics = metrics,
                fillColor = tokens.accent,
                edgeColor = tokens.accent,
            )

            // 2. Icons and labels are the front-most layer of the dock.
            DockContent(
                destinations = destinations,
                count = count,
                safeSelected = safeSelected,
                highlight = highlight,
                controller = controller,
                metrics = metrics,
                reducedMotion = reducedMotion,
                textColor = tokens.onAccent,
                mutedColor = tokens.textSecondary,
                onSelect = onSelect,
            )
        }
    }
}

/** The one selection pill. It is placed from the draw phase, so a drag invalidates drawing only. */
@Composable
private fun SelectionPill(
    controller: NavController,
    metrics: NavMetrics,
    fillColor: Color,
    edgeColor: Color,
) {
    val fillState = rememberUpdatedState(fillColor)
    val edgeState = rememberUpdatedState(edgeColor)
    Box(
        Modifier
            .fillMaxSize()
            .evoGeometry("evo-nav-indicator")
            .drawWithCache {
                val pillWidth = metrics.tabWidth - DockPillInset.toPx() * 2f
                val pillHeight = metrics.pillHeight
                val radius = pillHeight / 2f
                val top = (size.height - pillHeight) / 2f
                val corner = CornerRadius(radius, radius)
                val stroke = Stroke(width = 1.dp.toPx())
                onDrawWithContent {
                    val frame = controller.frame
                    if (!frame.visible) return@onDrawWithContent
                    val topLeft = Offset(frame.centerX - pillWidth / 2f, top)
                    val pillSize = Size(pillWidth, pillHeight)
                    drawRoundRect(
                        color = fillState.value,
                        topLeft = topLeft,
                        size = pillSize,
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = edgeState.value,
                        topLeft = topLeft,
                        size = pillSize,
                        cornerRadius = corner,
                        style = stroke,
                    )
                }
            },
    )
}

/**
 * The tab icons and labels. This is the front-most dock layer.
 *
 * Gestures are resolved here, once, for the whole dock: the pointer is tracked continuously
 * from the first frame past touch slop, and every move is forwarded to the controller as it
 * arrives. Nothing about the drag is buffered until the gesture ends, and no pointer event
 * restarts an animation.
 */
@Composable
private fun DockContent(
    destinations: List<EvoDestination>,
    count: Int,
    safeSelected: Int,
    /** False while Settings is open: no tab is lit and the pill stays hidden. */
    highlight: Boolean,
    controller: NavController,
    metrics: NavMetrics,
    reducedMotion: Boolean,
    textColor: Color,
    mutedColor: Color,
    onSelect: (Int) -> Unit,
) {
    // pointerInput keeps its block across recompositions, so the handlers must be read through
    // updated state: a stale capture would navigate with a stale selected tab.
    val selectedState = rememberUpdatedState(safeSelected)
    val reducedMotionState = rememberUpdatedState(reducedMotion)
    val selectState = rememberUpdatedState(onSelect)
    // The handler must keep the same identity for the life of the dock: Compose compares a
    // pointerInput node by its lambda, so a lambda recreated on recomposition tears the node
    // down, and with it any gesture in flight.
    val gestureHandler = remember(controller, metrics) {
        val block: suspend PointerInputScope.() -> Unit = {
            awaitEachGesture {
                // A system cancel (shade pulled, window focus lost) delivers no pointer event at
                // all: Compose cancels this coroutine instead. The gesture must still unwind, or
                // the pill would stay under a finger that is already gone.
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
                    // Claim the stream from the first touch so nothing above the dock - a scroll,
                    // a pager - can take the gesture away from the finger.
                    down.consume()
                    controller.press(metrics, downX, selectedState.value)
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
                                if (target != from) selectState.value(target)
                            } else {
                                // A tap. Navigation commits here, once, on the release: there is
                                // no second click path that could commit it again. Tapping a tab
                                // while Settings is open leaves Settings for that tab.
                                val from = selectedState.value
                                val target = controller.indexAt(metrics, change.position.x)
                                controller.tap(metrics, from, target, reducedMotionState.value)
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
            // One handler, at the dock level, for the whole dock: it owns the pointer from the
            // first down, so no tab child can consume a drag, and a tap commits here too. It
            // resolves in the Initial pass, before the tab semantics, so a drag that ends on a
            // tab cannot also fire that tab's click. Exactly one commit happens, on release.
            .pointerInput(count, gestureHandler),
    ) {
        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, destination ->
                DockTab(
                    index = index,
                    destination = destination,
                    selected = highlight && index == safeSelected,
                    textColor = textColor,
                    mutedColor = mutedColor,
                    onSelect = onSelect,
                    // The weight belongs to the row, so it is handed in from the row's scope.
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One tab. The pill is the selection indicator, so the tab itself paints none. */
@Composable
private fun DockTab(
    index: Int,
    destination: EvoDestination,
    selected: Boolean,
    textColor: Color,
    mutedColor: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Each tab owns its interaction source so `selectable` can stay pressable while drawing
    // nothing: the Material indication (ripple plus its focus/hover state layer) is a flat grey
    // capsule clipped to this tab, i.e. a second selection surface stacked over the pill.
    val tabInteraction = remember { MutableInteractionSource() }
    val tint = if (selected) textColor else mutedColor
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                role = Role.Tab,
                // Pointer taps never reach this: the dock's own gesture handler consumes the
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
        Text(
            destination.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                com.executing.app.ui.components.EvoGeometry.flag(
                    "evo-nav-$index",
                    "truncated",
                    result.hasVisualOverflow,
                )
            },
        )
    }
}
