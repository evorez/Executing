package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.round

/**
 * A running segmented-control lens: fractional segment position plus its elastic deformation.
 *
 * Every value is read from a `graphicsLayer` / `drawBehind` block, so a drag frame invalidates
 * only the layer — never the composition. This is the same drag policy the bottom navigation uses
 * (1:1 finger tracking, velocity-projected release, spring settling, no travel under Reduced
 * Motion), lifted into one place so five edition controls share a single implementation.
 *
 * The caller owns the visual identity: this only reports where the lens is and how far it is
 * stretched or bent.
 */
class SegmentedLens internal constructor(
    private val settled: Animatable<Float, *>,
    private val expansion: Animatable<Float, *>,
    private val releaseStretch: Animatable<Float, *>,
    private val releaseBend: Animatable<Float, *>,
    private val dragPositionState: () -> Float,
    private val dragStretchState: () -> Float,
    private val dragBendState: () -> Float,
    private val draggingState: () -> Boolean,
    /** Attach to the control's container: owns the drag gesture and the measured width. */
    val modifier: Modifier
) {
    /** Fractional segment index of the lens centre, including an in-flight drag. */
    val position: Float get() = if (draggingState()) dragPositionState() else settled.value

    /** `1f` while pressed or dragged, animating back to `0f` when idle. */
    val expand: Float get() = expansion.value

    /** Elastic horizontal stretch, `0f .. 0.22f`. */
    val stretch: Float get() = if (draggingState()) dragStretchState() else releaseStretch.value

    /** Velocity bend, `-0.22f .. 0.22f`, used for skew and highlight drift. */
    val bend: Float get() = if (draggingState()) dragBendState() else releaseBend.value

    /** True while the finger is down and moving the lens. */
    val isDragging: Boolean get() = draggingState()
}

/**
 * Remembers a [SegmentedLens] for a control with [count] equal-width segments.
 *
 * @param count number of segments — must match the items the caller renders
 * @param selectedIndex committed selection
 * @param enabled false disables the drag gesture while keeping the settling animation
 * @param reduceMotion snap to the selection and disable elastic deformation and velocity
 * @param springStiffness settling stiffness, normally read from the edition's motion tokens
 * @param springDamping settling damping ratio
 * @param onSelect notified with the new index on tap or drag release
 */
@Composable
fun rememberSegmentedLens(
    count: Int,
    selectedIndex: Int,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    springStiffness: Float = 380f,
    springDamping: Float = 0.88f,
    onSelect: (Int) -> Unit
): SegmentedLens {
    val safeCount = count.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val settled = remember { Animatable(clampedIndex.toFloat()) }
    val expansion = remember { Animatable(0f) }
    val releaseStretch = remember { Animatable(0f) }
    val releaseBend = remember { Animatable(0f) }
    val dragPosition = remember { mutableFloatStateOf(clampedIndex.toFloat()) }
    val dragStretch = remember { mutableFloatStateOf(0f) }
    val dragBend = remember { mutableFloatStateOf(0f) }
    val dragging = remember { mutableFloatStateOf(0f) }
    val widthPx = remember { mutableFloatStateOf(0f) }

    val currentIndex by rememberUpdatedState(clampedIndex)
    val currentCount by rememberUpdatedState(safeCount)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentReducedMotion by rememberUpdatedState(reduceMotion)
    val currentEnabled by rememberUpdatedState(enabled)

    LaunchedEffect(clampedIndex, reduceMotion) {
        if (dragging.floatValue == 0f) {
            if (reduceMotion) {
                settled.snapTo(clampedIndex.toFloat())
            } else {
                settled.animateTo(
                    targetValue = clampedIndex.toFloat(),
                    animationSpec = spring(dampingRatio = springDamping, stiffness = springStiffness)
                )
            }
        }
    }

    val modifier = Modifier
        .onSizeChanged { widthPx.floatValue = it.width.toFloat() }
        .pointerInput(safeCount) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!currentEnabled || widthPx.floatValue <= 1f) return@awaitEachGesture

                val segmentW = widthPx.floatValue / currentCount
                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)
                val startPos = if (dragging.floatValue == 1f) dragPosition.floatValue else settled.value

                scope.launch { expansion.animateTo(1f, tween(90)) }

                var totalDx = 0f
                var dragged = false
                var canceled = false
                var localPos = startPos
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
                        localPos = settled.value
                        dragPosition.floatValue = localPos
                        dragStretch.floatValue = 0f
                        dragBend.floatValue = 0f
                        dragging.floatValue = 1f
                    }

                    if (dragged) {
                        change.consume()
                        val deltaTabs = if (segmentW > 0f) delta.x / segmentW else 0f
                        localPos = (localPos + deltaTabs).coerceIn(0f, (currentCount - 1).toFloat())
                        val targetStretch = if (currentReducedMotion) 0f else (abs(delta.x) / 14f).coerceIn(0f, 0.22f)
                        val targetBend = if (currentReducedMotion) 0f else (delta.x / 16f).coerceIn(-0.22f, 0.22f)
                        smoothedStretch = smoothedStretch * 0.60f + targetStretch * 0.40f
                        smoothedBend = smoothedBend * 0.58f + targetBend * 0.42f

                        dragPosition.floatValue = localPos
                        dragStretch.floatValue = smoothedStretch
                        dragBend.floatValue = smoothedBend
                    }
                }

                val velocity = velocityTracker.calculateVelocity().x
                val releaseStretchStart = smoothedStretch
                val releaseBendStart = smoothedBend

                if (canceled) {
                    scope.launch {
                        settled.snapTo(localPos)
                        releaseStretch.snapTo(releaseStretchStart)
                        releaseBend.snapTo(releaseBendStart)
                        dragging.floatValue = 0f
                        launch { expansion.animateTo(0f, tween(150)) }
                        launch { releaseStretch.animateTo(0f, spring(dampingRatio = 0.64f, stiffness = 360f)) }
                        launch { releaseBend.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 360f)) }
                        if (currentReducedMotion) {
                            settled.snapTo(currentIndex.toFloat())
                        } else {
                            settled.animateTo(
                                currentIndex.toFloat(),
                                spring(dampingRatio = springDamping, stiffness = springStiffness)
                            )
                        }
                    }
                } else if (dragged) {
                    val projectedTabs = (velocity / segmentW) * 0.11f
                    val targetIdx = (localPos + projectedTabs.coerceIn(-0.55f, 0.55f))
                        .roundToInt()
                        .coerceIn(0, currentCount - 1)
                    if (targetIdx != currentIndex) {
                        currentOnSelect(targetIdx)
                    }
                    scope.launch {
                        settled.snapTo(localPos)
                        releaseStretch.snapTo(releaseStretchStart)
                        releaseBend.snapTo(releaseBendStart)
                        dragging.floatValue = 0f
                        launch { expansion.animateTo(0f, tween(170)) }
                        launch {
                            if (currentReducedMotion) releaseStretch.snapTo(0f)
                            else releaseStretch.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 350f))
                        }
                        launch {
                            if (currentReducedMotion) releaseBend.snapTo(0f)
                            else releaseBend.animateTo(0f, spring(dampingRatio = 0.54f, stiffness = 360f))
                        }
                        if (currentReducedMotion) {
                            settled.snapTo(targetIdx.toFloat())
                        } else {
                            settled.animateTo(
                                targetValue = targetIdx.toFloat(),
                                initialVelocity = (velocity / segmentW).coerceIn(-8f, 8f),
                                animationSpec = spring(dampingRatio = springDamping, stiffness = springStiffness)
                            )
                        }
                    }
                } else {
                    dragging.floatValue = 0f
                    val tappedIdx = (down.position.x / segmentW).toInt().coerceIn(0, currentCount - 1)
                    scope.launch {
                        expansion.animateTo(0f, tween(140))
                        releaseStretch.snapTo(0f)
                        releaseBend.snapTo(0f)
                    }
                    if (tappedIdx != currentIndex) {
                        currentOnSelect(tappedIdx)
                    }
                }
            }
        }

    return remember(settled, expansion, releaseStretch, releaseBend, modifier) {
        SegmentedLens(
            settled = settled,
            expansion = expansion,
            releaseStretch = releaseStretch,
            releaseBend = releaseBend,
            dragPositionState = { dragPosition.floatValue },
            dragStretchState = { dragStretch.floatValue },
            dragBendState = { dragBend.floatValue },
            draggingState = { dragging.floatValue == 1f },
            modifier = modifier
        )
    }
}

private fun Float.roundToInt(): Int = round(this).toInt()
