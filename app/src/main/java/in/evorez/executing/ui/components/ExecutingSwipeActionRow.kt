package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SwipeActionDirection {
    NONE,
    COMPLETE,
    SKIP
}

/**
 * Shared gesture-ownership lock so interactive child controls (such as progress sliders)
 * can immediately claim pointer events on [PointerEventPass.Initial] before the parent
 * swipe row evaluates horizontal drag intent.
 */
val LocalSwipeRowChildGestureLock = compositionLocalOf<MutableState<Boolean>?> { null }

/**
 * Pure gesture physics helper for [ExecutingSwipeActionRow].
 * Kept framework-free so threshold, density-aware flick velocity, RTL mirroring,
 * and directional locks can be verified exhaustively by unit tests.
 */
object SwipeGesturePhysics {
    const val DEFAULT_THRESHOLD_FRACTION = 0.28f
    const val FLICK_MIN_FRACTION = 0.45f
    const val FLICK_MIN_VELOCITY_DP_PER_SEC = 420f
    const val FLICK_MIN_VELOCITY_PX_PER_SEC = 950f
    const val HORIZONTAL_INTENT_RATIO = 1.4f
    const val DISABLED_RUBBERBAND_FACTOR = 0.14f
    const val DISABLED_RUBBERBAND_CAP_FRACTION = 0.18f

    fun computeThresholdPx(
        widthPx: Float,
        minThresholdPx: Float,
        maxThresholdPx: Float
    ): Float {
        if (widthPx <= 0f) return minThresholdPx.coerceAtLeast(1f)
        return (widthPx * DEFAULT_THRESHOLD_FRACTION)
            .coerceIn(minThresholdPx.coerceAtLeast(1f), maxThresholdPx.coerceAtLeast(minThresholdPx))
    }

    /**
     * Converts density-independent velocity threshold (dp/s) into device pixels/s.
     */
    fun computeFlickVelocityPxPerSec(density: Float): Float {
        val safeDensity = density.coerceAtLeast(0.75f)
        return FLICK_MIN_VELOCITY_DP_PER_SEC * safeDensity
    }

    /**
     * Checks whether a drag delta represents intentional horizontal swipe intent rather than
     * vertical or diagonal scrolling.
     */
    fun isHorizontalIntentDominant(totalDx: Float, totalDy: Float): Boolean =
        abs(totalDx) >= abs(totalDy) * HORIZONTAL_INTENT_RATIO

    fun clampDragOffset(
        rawOffsetPx: Float,
        maxSwipeDistancePx: Float,
        canSwipeComplete: Boolean,
        canSwipeSkip: Boolean,
        isRtl: Boolean = false
    ): Float {
        val safeMax = maxSwipeDistancePx.coerceAtLeast(1f)
        val rubberCap = safeMax * DISABLED_RUBBERBAND_CAP_FRACTION
        val allowRight = if (isRtl) canSwipeSkip else canSwipeComplete
        val allowLeft = if (isRtl) canSwipeComplete else canSwipeSkip
        return when {
            rawOffsetPx > 0f -> {
                if (allowRight) {
                    rawOffsetPx.coerceIn(0f, safeMax)
                } else {
                    (rawOffsetPx * DISABLED_RUBBERBAND_FACTOR).coerceIn(0f, rubberCap)
                }
            }
            rawOffsetPx < 0f -> {
                if (allowLeft) {
                    rawOffsetPx.coerceIn(-safeMax, 0f)
                } else {
                    (rawOffsetPx * DISABLED_RUBBERBAND_FACTOR).coerceIn(-rubberCap, 0f)
                }
            }
            else -> 0f
        }
    }

    fun computeSwipeRevealFraction(offsetPx: Float, thresholdPx: Float): Float {
        if (thresholdPx <= 0f) return 0f
        return (abs(offsetPx) / thresholdPx).coerceIn(0f, 1f)
    }

    fun evaluateSwipeOutcome(
        offsetPx: Float,
        velocityPxPerSec: Float,
        thresholdPx: Float,
        canSwipeComplete: Boolean,
        canSwipeSkip: Boolean,
        isLocked: Boolean,
        minFlickVelocityPxPerSec: Float = FLICK_MIN_VELOCITY_PX_PER_SEC,
        isRtl: Boolean = false
    ): SwipeActionDirection {
        if (isLocked || thresholdPx <= 0f) return SwipeActionDirection.NONE

        val flickMinDist = thresholdPx * FLICK_MIN_FRACTION
        val safeVelThreshold = minFlickVelocityPxPerSec.coerceAtLeast(1f)
        val rightAction = if (isRtl) SwipeActionDirection.SKIP else SwipeActionDirection.COMPLETE
        val leftAction = if (isRtl) SwipeActionDirection.COMPLETE else SwipeActionDirection.SKIP
        val allowRight = if (isRtl) canSwipeSkip else canSwipeComplete
        val allowLeft = if (isRtl) canSwipeComplete else canSwipeSkip

        return when {
            offsetPx > 0f && allowRight -> {
                val crossedDist = offsetPx >= thresholdPx
                val crossedFlick = offsetPx >= flickMinDist && velocityPxPerSec >= safeVelThreshold
                if (crossedDist || crossedFlick) rightAction else SwipeActionDirection.NONE
            }
            offsetPx < 0f && allowLeft -> {
                val crossedDist = abs(offsetPx) >= thresholdPx
                val crossedFlick = abs(offsetPx) >= flickMinDist && velocityPxPerSec <= -safeVelThreshold
                if (crossedDist || crossedFlick) leftAction else SwipeActionDirection.NONE
            }
            else -> SwipeActionDirection.NONE
        }
    }
}

/**
 * Universal task & habit swipe row:
 * - LTR: Swipe RIGHT -> Complete (`onSwipeComplete`), Swipe LEFT -> Skip (`onSwipeSkip`)
 * - RTL: Mirrored (Swipe LEFT -> Complete, Swipe RIGHT -> Skip)
 *
 * Enforces horizontal-intent dominance over vertical/diagonal scroll, multi-touch rejection,
 * density-aware flick velocity thresholds, single-fire haptics, single-trigger gesture lock,
 * and TalkBack custom accessibility actions.
 */
@Composable
fun ExecutingSwipeActionRow(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    canSwipeComplete: Boolean = true,
    canSwipeSkip: Boolean = true,
    isCompleted: Boolean = false,
    isSkipped: Boolean = false,
    completeLabel: String = "Done",
    skipLabel: String = "Skip",
    unskipLabel: String = "Restore",
    shape: Shape = RoundedCornerShape(16.dp),
    liteMode: Boolean = false,
    reduceMotion: Boolean = false,
    onSwipeComplete: (() -> Unit)? = null,
    onSwipeSkip: (() -> Unit)? = null,
    onSwipeUnskip: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val effectiveUnskip = enabled && isSkipped && onSwipeUnskip != null
    val effectiveComplete = enabled && !isCompleted && (
        (canSwipeComplete && onSwipeComplete != null) || effectiveUnskip
    )
    val effectiveSkip = enabled && canSwipeSkip && !isSkipped && onSwipeSkip != null
    val hasAnyAction = effectiveComplete || effectiveSkip || effectiveUnskip

    val minThresholdPx = with(density) { 64.dp.toPx() }
    val maxThresholdPx = with(density) { 124.dp.toPx() }
    val maxDragPx = with(density) { 164.dp.toPx() }
    val minFlickVelPxPerSec = remember(density.density) {
        SwipeGesturePhysics.computeFlickVelocityPxPerSec(density.density)
    }

    var widthPx by remember { mutableIntStateOf(0) }
    var actionCommittedInGesture by remember { mutableStateOf(false) }
    var isUserDragging by remember { mutableStateOf(false) }
    var activeDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val offsetAnim = remember { Animatable(0f) }
    var activeSettleJob by remember { mutableStateOf<Job?>(null) }
    val childGestureLock = remember { mutableStateOf(false) }

    LaunchedEffect(isCompleted, isSkipped, enabled) {
        actionCommittedInGesture = false
    }

    DisposableEffect(Unit) {
        onDispose {
            actionCommittedInGesture = false
            isUserDragging = false
            activeDragOffsetPx = 0f
            childGestureLock.value = false
            activeSettleJob?.cancel()
            activeSettleJob = null
        }
    }

    val latestEnabled = rememberUpdatedState(enabled)
    val latestComplete = rememberUpdatedState(onSwipeComplete)
    val latestSkip = rememberUpdatedState(onSwipeSkip)
    val latestUnskip = rememberUpdatedState(onSwipeUnskip)
    val latestEffectiveComplete = rememberUpdatedState(effectiveComplete)
    val latestEffectiveSkip = rememberUpdatedState(effectiveSkip)
    val latestEffectiveUnskip = rememberUpdatedState(effectiveUnskip)
    val latestIsSkipped = rememberUpdatedState(isSkipped)
    val latestLite = rememberUpdatedState(liteMode)
    val latestReduceMotion = rememberUpdatedState(reduceMotion)
    val latestIsRtl = rememberUpdatedState(isRtl)
    val latestMaxDragPx = rememberUpdatedState(maxDragPx)
    val latestMinFlickVelPxPerSec = rememberUpdatedState(minFlickVelPxPerSec)

    val thresholdPx = remember(widthPx, minThresholdPx, maxThresholdPx) {
        SwipeGesturePhysics.computeThresholdPx(
            widthPx = widthPx.toFloat(),
            minThresholdPx = minThresholdPx,
            maxThresholdPx = maxThresholdPx
        )
    }
    val latestThresholdPx = rememberUpdatedState(thresholdPx)

    val settleSpec = remember(liteMode, reduceMotion) {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (liteMode || reduceMotion) Spring.StiffnessHigh else Spring.StiffnessMedium
        )
    }
    val latestSettleSpec = rememberUpdatedState(settleSpec)

    val currentOffset = if (isUserDragging) activeDragOffsetPx else offsetAnim.value
    val revealFraction = SwipeGesturePhysics.computeSwipeRevealFraction(currentOffset, thresholdPx)
    val thresholdReached = abs(currentOffset) >= thresholdPx

    val semanticModifier = if (hasAnyAction) {
        Modifier.semantics {
            customActions = buildList {
                if (effectiveComplete && !effectiveUnskip) {
                    add(
                        CustomAccessibilityAction(completeLabel) {
                            latestComplete.value?.invoke()
                            true
                        }
                    )
                }
                if (effectiveSkip) {
                    add(
                        CustomAccessibilityAction(skipLabel) {
                            latestSkip.value?.invoke()
                            true
                        }
                    )
                }
                if (effectiveUnskip) {
                    add(
                        CustomAccessibilityAction(unskipLabel) {
                            latestUnskip.value?.invoke()
                            true
                        }
                    )
                }
            }
        }
    } else {
        Modifier
    }

    fun settleToRest(fromOffsetPx: Float) {
        activeSettleJob?.cancel()
        activeSettleJob = scope.launch {
            try {
                offsetAnim.snapTo(fromOffsetPx)
                isUserDragging = false
                activeDragOffsetPx = 0f
                if (latestReduceMotion.value || latestLite.value) {
                    offsetAnim.snapTo(0f)
                } else {
                    offsetAnim.animateTo(0f, animationSpec = latestSettleSpec.value)
                }
            } finally {
                isUserDragging = false
                activeDragOffsetPx = 0f
                actionCommittedInGesture = false
            }
        }
    }

    // Gesture modifier stays on the UN-TRANSLATED outer Box so graphicsLayer translationX
    // never shifts pointer coordinates frame-to-frame (prevents coordinate oscillation).
    // PointerEventPass.Initial lets taps/long-presses/nested buttons pass cleanly while
    // intercepting confirmed horizontal swipes before child clickable/combinedClickable or LazyColumn.
    val gestureModifier = Modifier.pointerInput(Unit) {
        val touchSlopPx = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!latestEnabled.value || (!latestEffectiveComplete.value && !latestEffectiveSkip.value)) {
                return@awaitEachGesture
            }
            if (down.isConsumed || actionCommittedInGesture || childGestureLock.value) return@awaitEachGesture

            val pointerId = down.id
            var totalDx = 0f
            var totalDy = 0f
            var isDragging = false
            val initialOffset = if (isUserDragging) activeDragOffsetPx else offsetAnim.value
            var rawDragPx = initialOffset
            var crossedThresholdTick = abs(initialOffset) >= latestThresholdPx.value
            val velocityTracker = VelocityTracker()
            var handedOffToSettle = false

            try {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    if (childGestureLock.value && !isDragging) {
                        return@awaitEachGesture
                    }
                    if (event.changes.count { it.pressed } > 1) {
                        if (isDragging) {
                            handedOffToSettle = true
                            settleToRest(activeDragOffsetPx)
                        }
                        return@awaitEachGesture
                    }

                    val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        break
                    }
                    if (change.isConsumed && !isDragging) {
                        return@awaitEachGesture
                    }

                    val delta = change.positionChange()
                    if (!isDragging) {
                        totalDx += delta.x
                        totalDy += delta.y
                        val distSq = totalDx * totalDx + totalDy * totalDy
                        if (distSq < touchSlopPx * touchSlopPx) {
                            continue
                        }
                        if (!SwipeGesturePhysics.isHorizontalIntentDominant(totalDx, totalDy)) {
                            // Vertical or diagonal scroll intent: yield immediately to parent scrollables
                            return@awaitEachGesture
                        }
                        activeSettleJob?.cancel()
                        activeSettleJob = null
                        isDragging = true
                        isUserDragging = true
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        rawDragPx = offsetAnim.value + totalDx
                        change.consume()
                    } else {
                        if (actionCommittedInGesture) continue
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        rawDragPx += delta.x
                    }

                    val rtlNow = latestIsRtl.value
                    val compAllowed = latestEffectiveComplete.value
                    val skipAllowed = latestEffectiveSkip.value
                    val clamped = SwipeGesturePhysics.clampDragOffset(
                        rawOffsetPx = rawDragPx,
                        maxSwipeDistancePx = latestMaxDragPx.value,
                        canSwipeComplete = compAllowed,
                        canSwipeSkip = skipAllowed,
                        isRtl = rtlNow
                    )
                    activeDragOffsetPx = clamped

                    val thrNow = latestThresholdPx.value
                    val isRightSide = clamped > 0f
                    val directionAllowed = if (isRightSide) {
                        if (rtlNow) skipAllowed else compAllowed
                    } else {
                        if (rtlNow) compAllowed else skipAllowed
                    }
                    val isNowOver = abs(clamped) >= thrNow && directionAllowed
                    if (isNowOver && !crossedThresholdTick) {
                        crossedThresholdTick = true
                        haptics.buttonPress()
                    } else if (!isNowOver && crossedThresholdTick) {
                        crossedThresholdTick = false
                    }
                }

                if (!isDragging) return@awaitEachGesture

                val finalOffset = activeDragOffsetPx
                val velocityX = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                val outcome = SwipeGesturePhysics.evaluateSwipeOutcome(
                    offsetPx = finalOffset,
                    velocityPxPerSec = velocityX,
                    thresholdPx = latestThresholdPx.value,
                    canSwipeComplete = latestEffectiveComplete.value,
                    canSwipeSkip = latestEffectiveSkip.value,
                    isLocked = actionCommittedInGesture,
                    minFlickVelocityPxPerSec = latestMinFlickVelPxPerSec.value,
                    isRtl = latestIsRtl.value
                )
                if (outcome != SwipeActionDirection.NONE) {
                    actionCommittedInGesture = true
                    when (outcome) {
                        SwipeActionDirection.COMPLETE -> {
                            haptics.habitCheck(true)
                            if (latestIsSkipped.value && latestComplete.value == null && latestEffectiveUnskip.value) {
                                latestUnskip.value?.invoke()
                            } else {
                                latestComplete.value?.invoke()
                            }
                        }
                        SwipeActionDirection.SKIP -> {
                            if (!crossedThresholdTick) {
                                haptics.buttonPress()
                            }
                            latestSkip.value?.invoke()
                        }
                        SwipeActionDirection.NONE -> Unit
                    }
                }
                handedOffToSettle = true
                settleToRest(finalOffset)
            } finally {
                if (!handedOffToSettle && isDragging) {
                    settleToRest(activeDragOffsetPx)
                }
            }
        }
    }

    val rowMinHeight = ExecutingTheme.density.rowMinHeight
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = rowMinHeight)
            .onSizeChanged { widthPx = it.width }
            .clip(shape)
            .then(semanticModifier)
            .then(gestureModifier)
    ) {
        // Background action reveal layer (rendered only while displaced to prevent overdraw at rest)
        if (abs(currentOffset) > 0.5f) {
            val slidRight = currentOffset > 0f
            val isCompleteReveal = if (isRtl) !slidRight else slidRight
            val actionAllowed = if (isCompleteReveal) effectiveComplete else effectiveSkip
            val bgColor = if (isCompleteReveal) {
                if (actionAllowed) {
                    colors.success.copy(alpha = if (thresholdReached) 0.24f else 0.14f * revealFraction)
                } else {
                    colors.surfaceElevated.copy(alpha = 0.6f)
                }
            } else {
                if (actionAllowed) {
                    colors.warning.copy(alpha = if (thresholdReached) 0.22f else 0.12f * revealFraction)
                } else {
                    colors.surfaceElevated.copy(alpha = 0.6f)
                }
            }
            val borderColor = if (isCompleteReveal && actionAllowed) {
                colors.success.copy(alpha = if (thresholdReached) 0.65f else 0.28f)
            } else if (!isCompleteReveal && actionAllowed) {
                colors.warning.copy(alpha = if (thresholdReached) 0.6f else 0.25f)
            } else {
                colors.borderSubtle
            }
            val contentTint = when {
                isCompleteReveal && actionAllowed -> colors.success
                !isCompleteReveal && actionAllowed -> colors.warning
                else -> colors.textTertiary
            }
            val iconScale = if (reduceMotion) 1f else (0.85f + 0.22f * revealFraction)

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor, shape)
                    .border(1.dp, borderColor, shape)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.align(
                        if (slidRight) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (slidRight) {
                        Icon(
                            imageVector = if (isCompleteReveal) Icons.Rounded.CheckCircle else Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = (0.35f + 0.65f * revealFraction).coerceIn(0f, 1f)
                                }
                        )
                        Text(
                            text = if (isCompleteReveal) {
                                when {
                                    isCompleted -> "Done"
                                    isSkipped && onSwipeComplete == null && effectiveUnskip -> unskipLabel
                                    else -> completeLabel
                                }
                            } else {
                                if (isSkipped) "Skipped" else skipLabel
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = contentTint,
                            modifier = Modifier.graphicsLayer {
                                alpha = (0.4f + 0.6f * revealFraction).coerceIn(0f, 1f)
                            }
                        )
                    } else {
                        Text(
                            text = if (isCompleteReveal) {
                                when {
                                    isCompleted -> "Done"
                                    isSkipped && onSwipeComplete == null && effectiveUnskip -> unskipLabel
                                    else -> completeLabel
                                }
                            } else {
                                if (isSkipped) "Skipped" else skipLabel
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = contentTint,
                            modifier = Modifier.graphicsLayer {
                                alpha = (0.4f + 0.6f * revealFraction).coerceIn(0f, 1f)
                            }
                        )
                        Icon(
                            imageVector = if (isCompleteReveal) Icons.Rounded.CheckCircle else Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = (0.35f + 0.65f * revealFraction).coerceIn(0f, 1f)
                                }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = currentOffset }
        ) {
            CompositionLocalProvider(LocalSwipeRowChildGestureLock provides childGestureLock) {
                content()
            }
        }
    }
}
