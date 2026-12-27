package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.QuickLogKind
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingColors
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ResolvedAppearance
import kotlin.math.abs

@Immutable
data class QuickLogEditionStyle(
    val edition: AppEdition,
    val sheetBg: Color,
    val cardBg: Color,
    val cardSoftBg: Color,
    val cardBorder: Color,
    val trackBg: Color,
    val activeStart: Color,
    val activeEnd: Color,
    val thumbFill: Color,
    val thumbBorder: Color,
    val tickColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val success: Color,
    val trackHeight: Dp,
    val thumbRadius: Dp,
    val cardCornerRadius: Dp,
    val pillCornerRadius: Dp,
    val segmentedTicks: Boolean,
    val glowTrack: Boolean,
    val clayBevel: Boolean,
    val glassHighlight: Boolean
) {
    companion object {
        fun resolve(
            edition: AppEdition,
            colors: ExecutingColors,
            resolved: ResolvedAppearance
        ): QuickLogEditionStyle {
            val accent = colors.accent
            val dark = resolved.isDark
            return when (edition) {
                AppEdition.CLASSIC -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surfaceRecessed,
                    cardSoftBg = colors.surface,
                    cardBorder = colors.borderSubtle,
                    trackBg = colors.border.copy(alpha = 0.55f),
                    activeStart = accent,
                    activeEnd = accent,
                    thumbFill = if (dark) colors.surfaceElevated else Color.White,
                    thumbBorder = accent,
                    tickColor = colors.textTertiary.copy(alpha = 0.45f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = colors.accentSoft,
                    success = colors.success,
                    trackHeight = 7.dp,
                    thumbRadius = 12.dp,
                    cardCornerRadius = 16.dp,
                    pillCornerRadius = 999.dp,
                    segmentedTicks = false,
                    glowTrack = false,
                    clayBevel = false,
                    glassHighlight = false
                )

                AppEdition.VERTEX -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surfaceRecessed,
                    cardSoftBg = colors.surface,
                    cardBorder = colors.border,
                    trackBg = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.11f),
                    activeStart = accent,
                    activeEnd = accent.copy(alpha = 0.85f),
                    thumbFill = colors.surfaceElevated,
                    thumbBorder = accent,
                    tickColor = colors.textSecondary.copy(alpha = 0.45f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = colors.accentSoft,
                    success = colors.success,
                    trackHeight = 8.dp,
                    thumbRadius = 12.dp,
                    cardCornerRadius = 12.dp,
                    pillCornerRadius = 10.dp,
                    segmentedTicks = true,
                    glowTrack = false,
                    clayBevel = false,
                    glassHighlight = false
                )

                AppEdition.NEON -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = if (dark) Color(0xFF0F1624) else colors.surfaceElevated,
                    cardBg = if (dark) Color(0xFF161F31) else colors.surfaceRecessed,
                    cardSoftBg = if (dark) Color(0xFF1D283E) else colors.surface,
                    cardBorder = accent.copy(alpha = if (dark) 0.32f else 0.24f),
                    trackBg = if (dark) Color(0xFF223049) else colors.border.copy(alpha = 0.45f),
                    activeStart = accent,
                    activeEnd = lerp(accent, Color.White, 0.22f),
                    thumbFill = if (dark) Color(0xFF0B1220) else Color.White,
                    thumbBorder = accent,
                    tickColor = accent.copy(alpha = 0.45f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = accent.copy(alpha = 0.16f),
                    success = colors.success,
                    trackHeight = 8.dp,
                    thumbRadius = 13.dp,
                    cardCornerRadius = 16.dp,
                    pillCornerRadius = 14.dp,
                    segmentedTicks = false,
                    glowTrack = resolved.glowEnabled && !resolved.liteMode,
                    clayBevel = false,
                    glassHighlight = false
                )

                AppEdition.LUMINA -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surface.copy(alpha = if (resolved.liteMode) 0.96f else 0.86f),
                    cardSoftBg = colors.surfaceRecessed,
                    cardBorder = colors.borderSubtle.copy(alpha = 0.8f),
                    trackBg = accent.copy(alpha = 0.16f),
                    activeStart = accent.copy(alpha = 0.78f),
                    activeEnd = accent,
                    thumbFill = Color.White,
                    thumbBorder = accent.copy(alpha = 0.85f),
                    tickColor = accent.copy(alpha = 0.35f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = accent.copy(alpha = 0.14f),
                    success = colors.success,
                    trackHeight = 10.dp,
                    thumbRadius = 13.dp,
                    cardCornerRadius = 20.dp,
                    pillCornerRadius = 999.dp,
                    segmentedTicks = false,
                    glowTrack = false,
                    clayBevel = false,
                    glassHighlight = !resolved.liteMode
                )

                AppEdition.MOCHI -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surface,
                    cardSoftBg = colors.surfaceRecessed,
                    cardBorder = colors.borderSubtle,
                    trackBg = colors.surfaceRecessed,
                    activeStart = accent.copy(alpha = 0.82f),
                    activeEnd = accent,
                    thumbFill = Color.White,
                    thumbBorder = accent,
                    tickColor = colors.textTertiary.copy(alpha = 0.35f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = accent.copy(alpha = 0.16f),
                    success = colors.success,
                    trackHeight = 13.dp,
                    thumbRadius = 14.dp,
                    cardCornerRadius = 22.dp,
                    pillCornerRadius = 999.dp,
                    segmentedTicks = false,
                    glowTrack = false,
                    clayBevel = !resolved.liteMode,
                    glassHighlight = false
                )

                AppEdition.AURA -> QuickLogEditionStyle(
                    edition = edition,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surfaceRecessed,
                    cardSoftBg = colors.surface,
                    cardBorder = colors.borderSubtle,
                    trackBg = colors.border.copy(alpha = 0.42f),
                    activeStart = accent,
                    activeEnd = accent,
                    thumbFill = colors.surfaceElevated,
                    thumbBorder = accent,
                    tickColor = colors.textTertiary.copy(alpha = 0.35f),
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    textTertiary = colors.textTertiary,
                    accent = accent,
                    onAccent = colors.onAccent,
                    accentSoft = colors.accentSoft,
                    success = colors.success,
                    trackHeight = 5.dp,
                    thumbRadius = 11.dp,
                    cardCornerRadius = 18.dp,
                    pillCornerRadius = 999.dp,
                    segmentedTicks = false,
                    glowTrack = false,
                    clayBevel = false,
                    glassHighlight = false
                )
            }
        }
    }
}

/**
 * Reusable interactive progress slider with:
 * - Direct finger tracking & tap-anywhere support
 * - Gesture isolation (consumes horizontal drag/tap before parent swipe rows or sheets)
 * - Yielding on vertical scroll drags so sheet scrolling remains responsive
 * - Unit-aware snapping, subtle single-detent haptics, reduced motion/lite mode support
 * - Full TalkBack adjustable progress semantics & 48dp minimum touch target
 */
@Composable
fun ExecutingInteractiveProgressSlider(
    value: Double,
    maxRange: Double,
    targetValue: Double?,
    kind: QuickLogKind,
    unitLabel: String,
    style: QuickLogEditionStyle,
    valueFormatter: (Double) -> String,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    trackerStep: Double? = null,
    enabled: Boolean = true,
    accessibilityLabel: String = "Progress"
) {
    val haptics = LocalExecutingHaptics.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = ExecutingTheme.resolved.liteMode
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val safeMax = maxRange.coerceAtLeast(0.05)
    val clampedFraction = (value / safeMax).toFloat().coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(clampedFraction) }
    var widthPx by remember { mutableIntStateOf(0) }

    val latestValue = rememberUpdatedState(value)
    val latestMax = rememberUpdatedState(safeMax)
    val latestTarget = rememberUpdatedState(targetValue)
    val latestKind = rememberUpdatedState(kind)
    val latestUnit = rememberUpdatedState(unitLabel)
    val latestTrackerStep = rememberUpdatedState(trackerStep)
    val latestOnValueChange = rememberUpdatedState(onValueChange)
    val latestEnabled = rememberUpdatedState(enabled)
    val latestIsRtl = rememberUpdatedState(isRtl)
    val childGestureLock = LocalSwipeRowChildGestureLock.current
    val latestChildGestureLock = rememberUpdatedState(childGestureLock)

    val displayedFraction = if (isDragging) dragFraction else clampedFraction
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion && !liteMode) 1.15f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "sliderThumbScale"
    )

    val targetFraction = targetValue?.takeIf { it > 0.0 && it < safeMax }?.let {
        (it / safeMax).toFloat().coerceIn(0f, 1f)
    }

    val valueRangeFloat = 0f..safeMax.toFloat()
    val accessibleDesc = "$accessibilityLabel, ${valueFormatter(value)}"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .height(48.dp)
            .onSizeChanged { widthPx = it.width }
            .semantics {
                contentDescription = accessibleDesc
                stateDescription = valueFormatter(value)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.toFloat().coerceIn(0f, safeMax.toFloat()),
                    range = valueRangeFloat,
                    steps = 0
                )
                setProgress { targetFloat ->
                    if (!latestEnabled.value) return@setProgress false
                    val frac = (targetFloat / safeMax.toFloat()).coerceIn(0f, 1f)
                    val snapped = QuickLogEngine.snapSliderValue(
                        fraction = frac,
                        sliderMax = latestMax.value,
                        target = latestTarget.value,
                        kind = latestKind.value,
                        unit = latestUnit.value,
                        trackerStep = latestTrackerStep.value
                    )
                    latestOnValueChange.value(snapped)
                    true
                }
            }
            .pointerInput(Unit) {
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!latestEnabled.value) return@awaitEachGesture

                    latestChildGestureLock.value?.value = true
                    val pointerId = down.id
                    val paddingPx = with(this) { style.thumbRadius.toPx() }
                    val usableWidth = (widthPx.toFloat() - paddingPx * 2f).coerceAtLeast(1f)

                    fun fractionFromX(xPx: Float): Float {
                        val rawFrac = ((xPx - paddingPx) / usableWidth).coerceIn(0f, 1f)
                        return if (latestIsRtl.value) 1f - rawFrac else rawFrac
                    }

                    var totalDx = 0f
                    var totalDy = 0f
                    var horizontalActive = false
                    var lastEmitted = latestValue.value

                    fun emitAt(xPx: Float) {
                        val frac = fractionFromX(xPx)
                        dragFraction = frac
                        val snapped = QuickLogEngine.snapSliderValue(
                            fraction = frac,
                            sliderMax = latestMax.value,
                            target = latestTarget.value,
                            kind = latestKind.value,
                            unit = latestUnit.value,
                            trackerStep = latestTrackerStep.value
                        )
                        if (abs(snapped - lastEmitted) > 1e-6) {
                            lastEmitted = snapped
                            haptics.sliderDetent()
                            latestOnValueChange.value(snapped)
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                // Tap release without scroll: apply tap position directly and consume up
                                if (!horizontalActive && abs(totalDx) < touchSlopPx && abs(totalDy) < touchSlopPx) {
                                    change?.consume()
                                    emitAt(change?.position?.x ?: down.position.x)
                                }
                                break
                            }

                            val delta = change.positionChange()
                            if (!horizontalActive) {
                                totalDx += delta.x
                                totalDy += delta.y
                                val distSq = totalDx * totalDx + totalDy * totalDy
                                if (distSq >= touchSlopPx * touchSlopPx) {
                                    if (abs(totalDy) > abs(totalDx) * 1.15f) {
                                        // Vertical scroll intent: yield to sheet/list verticalScroll
                                        return@awaitEachGesture
                                    }
                                    horizontalActive = true
                                    isDragging = true
                                    change.consume()
                                    emitAt(change.position.x)
                                }
                            } else {
                                change.consume()
                                emitAt(change.position.x)
                            }
                        }
                    } finally {
                        isDragging = false
                        latestChildGestureLock.value?.value = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val thumbR = style.thumbRadius.toPx()
            val trackH = style.trackHeight.toPx()
            val trackLeft = thumbR
            val trackRight = (size.width - thumbR).coerceAtLeast(trackLeft + 1f)
            val trackWidth = trackRight - trackLeft
            val centerY = size.height / 2f
            val corner = CornerRadius(trackH / 2f, trackH / 2f)

            val visualFraction = if (isRtl) 1f - displayedFraction else displayedFraction
            val thumbX = trackLeft + trackWidth * visualFraction

            // Clay outer shadow / depth when enabled
            if (style.clayBevel) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.08f),
                    topLeft = Offset(trackLeft, centerY - trackH / 2f + 1.5.dp.toPx()),
                    size = Size(trackWidth, trackH),
                    cornerRadius = corner
                )
            }

            // Base inactive track
            drawRoundRect(
                color = if (enabled) style.trackBg else style.trackBg.copy(alpha = 0.45f),
                topLeft = Offset(trackLeft, centerY - trackH / 2f),
                size = Size(trackWidth, trackH),
                cornerRadius = corner
            )

            // Segmented ticks (Vertex / precision mode)
            if (style.segmentedTicks && trackWidth > 20f) {
                val segments = 8
                for (i in 1 until segments) {
                    val tx = trackLeft + trackWidth * (i.toFloat() / segments.toFloat())
                    drawLine(
                        color = style.tickColor,
                        start = Offset(tx, centerY - trackH * 0.65f),
                        end = Offset(tx, centerY + trackH * 0.65f),
                        strokeWidth = 1.4.dp.toPx()
                    )
                }
            }

            // Active filled track
            val fillLeft = if (isRtl) thumbX else trackLeft
            val fillWidth = if (isRtl) (trackRight - thumbX) else (thumbX - trackLeft)
            if (fillWidth > 0.5f) {
                if (style.glowTrack) {
                    drawRoundRect(
                        color = style.accent.copy(alpha = 0.28f),
                        topLeft = Offset(fillLeft, centerY - trackH * 0.95f),
                        size = Size(fillWidth, trackH * 1.9f),
                        cornerRadius = CornerRadius(trackH, trackH)
                    )
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(style.activeStart, style.activeEnd),
                        startX = fillLeft,
                        endX = fillLeft + fillWidth
                    ),
                    topLeft = Offset(fillLeft, centerY - trackH / 2f),
                    size = Size(fillWidth, trackH),
                    cornerRadius = corner
                )
                if (style.glassHighlight || style.clayBevel) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(fillLeft + 2.dp.toPx(), centerY - trackH / 2f + 1.dp.toPx()),
                        size = Size((fillWidth - 4.dp.toPx()).coerceAtLeast(0f), (trackH * 0.34f).coerceAtLeast(1f)),
                        cornerRadius = corner
                    )
                }
            }

            // Target marker when over-target expanded the slider max
            if (targetFraction != null) {
                val visualTargetFrac = if (isRtl) 1f - targetFraction else targetFraction
                val targetX = trackLeft + trackWidth * visualTargetFrac
                drawLine(
                    color = style.success.copy(alpha = 0.85f),
                    start = Offset(targetX, centerY - trackH * 1.15f),
                    end = Offset(targetX, centerY + trackH * 1.15f),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Thumb halo / shadow + thumb
            val scaledR = thumbR * thumbScale
            if (style.glowTrack || style.glassHighlight) {
                drawCircle(
                    color = style.accent.copy(alpha = 0.22f),
                    radius = scaledR + 4.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
            } else if (style.clayBevel) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.14f),
                    radius = scaledR,
                    center = Offset(thumbX, centerY + 2.dp.toPx())
                )
            }

            drawCircle(
                color = style.thumbFill,
                radius = scaledR,
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = if (enabled) style.thumbBorder else style.thumbBorder.copy(alpha = 0.5f),
                radius = scaledR,
                center = Offset(thumbX, centerY),
                style = Stroke(width = if (style.edition == AppEdition.AURA) 2.dp.toPx() else 2.5.dp.toPx())
            )
            if (style.edition == AppEdition.NEON || style.edition == AppEdition.MOCHI) {
                drawCircle(
                    color = style.accent,
                    radius = scaledR * 0.32f,
                    center = Offset(thumbX, centerY)
                )
            }
        }
    }
}
