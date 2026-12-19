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
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SwipeActionDirection {
    NONE,
    COMPLETE,
    SKIP
}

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

    val effectiveComplete = enabled && canSwipeComplete && !isCompleted && onSwipeComplete != null
    val effectiveSkip = enabled && canSwipeSkip && !isSkipped && onSwipeSkip != null
    val effectiveUnskip = enabled && isSkipped && onSwipeUnskip != null
    val hasAnyAction = effectiveComplete || effectiveSkip || effectiveUnskip

    val minThresholdPx = with(density) { 82.dp.toPx() }
    val maxThresholdPx = with(density) { 132.dp.toPx() }
    val maxDragPx = with(density) { 164.dp.toPx() }
    val minFlickVelPxPerSec = remember(density.density) {
        SwipeGesturePhysics.computeFlickVelocityPxPerSec(density.density)
    }

    var widthPx by remember { mutableIntStateOf(0) }
    var actionCommittedInGesture by remember { mutableStateOf(false) }
    val offsetAnim = remember { Animatable(0f) }

    val latestComplete = rememberUpdatedState(onSwipeComplete)
    val latestSkip = rememberUpdatedState(onSwipeSkip)
    val latestUnskip = rememberUpdatedState(onSwipeUnskip)
    val latestEffectiveComplete = rememberUpdatedState(effectiveComplete)
    val latestEffectiveSkip = rememberUpdatedState(effectiveSkip)
    val latestLite = rememberUpdatedState(liteMode)
    val latestReduceMotion = rememberUpdatedState(reduceMotion)
    val latestIsRtl = rememberUpdatedState(isRtl)

    val thresholdPx = remember(widthPx, minThresholdPx, maxThresholdPx) {
        SwipeGesturePhysics.computeThresholdPx(
            widthPx = widthPx.toFloat(),
            minThresholdPx = minThresholdPx,
            maxThresholdPx = maxThresholdPx
        )
    }

    val settleSpec = remember(liteMode, reduceMotion) {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (liteMode || reduceMotion) Spring.StiffnessHigh else Spring.StiffnessMedium
        )
    }

    val currentOffset = offsetAnim.value
    val revealFraction = SwipeGesturePhysics.computeSwipeRevealFraction(currentOffset, thresholdPx)
    val thresholdReached = abs(currentOffset) >= thresholdPx

    val semanticModifier = if (hasAnyAction) {
        Modifier.semantics {
            customActions = buildList {
                if (effectiveComplete) {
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

    val gestureModifier = if (enabled && (onSwipeComplete != null || onSwipeSkip != null)) {
        Modifier.pointerInput(enabled, effectiveComplete, effectiveSkip, thresholdPx, maxDragPx, minFlickVelPxPerSec, isRtl) {
            val touchSlopPx = viewConfiguration.touchSlop * 1.15f
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.isConsumed || actionCommittedInGesture) return@awaitEachGesture

                val pointerId = down.id
                var totalDx = 0f
                var totalDy = 0f
                var isDragging = false
                var rawDragPx = offsetAnim.value
                var crossedThresholdTick = abs(rawDragPx) >= thresholdPx
                val velocityTracker = VelocityTracker()

                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.count { it.pressed } > 1) {
                        if (isDragging) {
                            scope.launch {
                                if (latestReduceMotion.value || latestLite.value) offsetAnim.snapTo(0f)
                                else offsetAnim.animateTo(0f, animationSpec = settleSpec)
                            }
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
                        isDragging = true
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
                        maxSwipeDistancePx = maxDragPx,
                        canSwipeComplete = compAllowed,
                        canSwipeSkip = skipAllowed,
                        isRtl = rtlNow
                    )
                    val isRightSide = clamped > 0f
                    val directionAllowed = if (isRightSide) {
                        if (rtlNow) skipAllowed else compAllowed
                    } else {
                        if (rtlNow) compAllowed else skipAllowed
                    }
                    val isNowOver = abs(clamped) >= thresholdPx && directionAllowed
                    if (isNowOver && !crossedThresholdTick) {
                        crossedThresholdTick = true
                        haptics.buttonPress()
                    } else if (!isNowOver && crossedThresholdTick) {
                        crossedThresholdTick = false
                    }
                    scope.launch {
                        offsetAnim.snapTo(clamped)
                    }
                }

                if (!isDragging) return@awaitEachGesture

                val velocityX = runCatching { velocityTracker.calculateVelocity().x }.getOrDefault(0f)
                val outcome = SwipeGesturePhysics.evaluateSwipeOutcome(
                    offsetPx = offsetAnim.value,
                    velocityPxPerSec = velocityX,
                    thresholdPx = thresholdPx,
                    canSwipeComplete = latestEffectiveComplete.value,
                    canSwipeSkip = latestEffectiveSkip.value,
                    isLocked = actionCommittedInGesture,
                    minFlickVelocityPxPerSec = minFlickVelPxPerSec,
                    isRtl = latestIsRtl.value
                )
                if (outcome != SwipeActionDirection.NONE) {
                    actionCommittedInGesture = true
                    when (outcome) {
                        SwipeActionDirection.COMPLETE -> {
                            haptics.habitCheck(true)
                            latestComplete.value?.invoke()
                        }
                        SwipeActionDirection.SKIP -> {
                            // Avoid duplicate detent haptic if threshold tick already fired during drag
                            if (!crossedThresholdTick) {
                                haptics.buttonPress()
                            }
                            latestSkip.value?.invoke()
                        }
                        SwipeActionDirection.NONE -> Unit
                    }
                }
                scope.launch {
                    try {
                        if (latestReduceMotion.value || latestLite.value) {
                            offsetAnim.snapTo(0f)
                        } else {
                            offsetAnim.animateTo(0f, animationSpec = settleSpec)
                        }
                    } finally {
                        actionCommittedInGesture = false
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width }
            .clip(shape)
            .then(semanticModifier)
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
                                if (isCompleted) "Done" else completeLabel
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
                                if (isCompleted) "Done" else completeLabel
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
                .then(gestureModifier),
            content = content
        )
    }
}
