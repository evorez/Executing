package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingTheme

object CompletionCelebrationPolicy {
    fun shouldTrigger(
        onboardingCompleted: Boolean,
        previous: Pair<Int, Int>?,
        current: Pair<Int, Int>,
        alreadyCelebratedToday: Boolean = false
    ): Boolean {
        if (!onboardingCompleted || previous == null || alreadyCelebratedToday) return false
        val (prevDone, prevTotal) = previous
        val (done, total) = current
        return prevTotal > 0 &&
            prevDone < prevTotal &&
            total > 0 &&
            done == total &&
            done >= prevDone
    }
}

object StreakMilestonePolicy {
    fun isSeventhDayMilestone(streakDays: Int): Boolean =
        streakDays >= 7 && streakDays % 7 == 0

    fun highestNewlyReachedSeventhDayMilestone(
        onboardingCompleted: Boolean,
        previousStreaks: Map<Long, Int>?,
        currentStreaks: Map<Long, Int>
    ): Int? {
        if (!onboardingCompleted || previousStreaks == null) return null
        var highest: Int? = null
        for ((habitId, current) in currentStreaks) {
            val prev = previousStreaks[habitId] ?: 0
            if (current > prev && isSeventhDayMilestone(current)) {
                if (highest == null || current > highest) {
                    highest = current
                }
            }
        }
        return highest
    }
}

@Composable
internal fun ThemedCelebrationTrophyCup(
    pedestalTop: Color,
    pedestalBottom: Color,
    cupColors: List<Color> = listOf(Color(0xFFFFE57D), Color(0xFFF9B82C), Color(0xFFE69415)),
    handleColor: Color = Color(0xFFF5B731),
    stemColor: Color = Color(0xFFE79F20),
    checkColor: Color = Color.White,
    size: Dp = 104.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduced = ExecutingTheme.reduceMotion
    val bounce = remember { Animatable(if (animate && !reduced) 0.72f else 1f) }
    LaunchedEffect(animate, reduced) {
        if (animate && !reduced) {
            bounce.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
        } else {
            bounce.snapTo(1f)
        }
    }
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Theme-matched pedestal disc
        drawOval(
            brush = Brush.verticalGradient(listOf(pedestalTop, pedestalBottom)),
            topLeft = Offset(w * 0.20f, h * 0.78f),
            size = Size(w * 0.60f, h * 0.14f)
        )
        // Trophy handles
        val handleStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        drawArc(
            color = handleColor,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        drawArc(
            color = handleColor,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        // Stem
        drawRoundRect(
            color = stemColor,
            topLeft = Offset(w * 0.43f, h * 0.60f),
            size = Size(w * 0.14f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Cup body
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.18f)
            cubicTo(w * 0.76f, h * 0.54f, w * 0.64f, h * 0.66f, w * 0.50f, h * 0.66f)
            cubicTo(w * 0.36f, h * 0.66f, w * 0.24f, h * 0.54f, w * 0.24f, h * 0.18f)
            close()
        }
        drawPath(
            cup,
            brush = Brush.linearGradient(
                colors = cupColors,
                start = Offset(w * 0.24f, h * 0.18f),
                end = Offset(w * 0.76f, h * 0.66f)
            )
        )
        // Embossed checkmark on cup
        val check = Path().apply {
            moveTo(w * 0.39f, h * 0.40f)
            lineTo(w * 0.47f, h * 0.49f)
            lineTo(w * 0.63f, h * 0.31f)
        }
        drawPath(
            check,
            color = checkColor,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Centered theme-styled completion & 7-day fire streak celebration card across all editions
 * (without full-screen polygon/circle overlay effects).
 */
