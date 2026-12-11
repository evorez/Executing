package `in`.evorez.executing.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object ExecutingSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 44.dp
    val navClearance: Dp = 112.dp
}

object ExecutingRadii {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 18.dp
    val lg: Dp = 24.dp
    val xl: Dp = 28.dp
    val pill: Dp = 999.dp
}

object ExecutingIconSizes {
    val xs: Dp = 14.dp
    val sm: Dp = 16.dp
    val md: Dp = 20.dp
    val lg: Dp = 22.dp
    val xl: Dp = 28.dp
}

object ExecutingBorders {
    val hairline: Dp = 0.6.dp
    val standard: Dp = 1.dp
    val focused: Dp = 1.5.dp
}

object ExecutingMotion {
    val StandardEasing: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val FastOutEasing: Easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)

    fun <T> crispTween(reducedMotion: Boolean, durationMs: Int = 220) =
        tween<T>(
            durationMillis = if (reducedMotion) 0 else durationMs,
            easing = StandardEasing
        )

    fun <T> calmSpring(reducedMotion: Boolean) =
        spring<T>(
            dampingRatio = if (reducedMotion) Spring.DampingRatioNoBouncy else 0.84f,
            stiffness = if (reducedMotion) Spring.StiffnessHigh else 440f
        )
}
