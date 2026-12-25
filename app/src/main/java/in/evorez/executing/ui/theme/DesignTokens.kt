package `in`.evorez.executing.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

object ExecutingSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 44.dp
    val navClearance: Dp = 136.dp
}

/**
 * P3 iOS card language: every card, sheet, dialog and picker surface lands in the 16..20dp band.
 * `pill` remains 999dp for capsule controls (sliders, segmented controls, the nav pill).
 */
object ExecutingRadii {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 18.dp
    val lg: Dp = 20.dp
    val xl: Dp = 20.dp
    val card: Dp = 18.dp
    val cardLarge: Dp = 20.dp
    val dialog: Dp = 20.dp
    val sheet: Dp = 20.dp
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

    // Single shared iOS-like critically damped spring spec across the app
    const val SharedSpringDamping: Float = 0.88f
    const val SharedSpringStiffness: Float = 380f
    const val TabFadeDurationMs: Int = 200
    const val SlideDurationMs: Int = 300

    fun <T> iosSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = SharedSpringDamping,
                stiffness = SharedSpringStiffness
            )
        }

    fun <T> iosSlideTween(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        crispTween(reducedMotion, SlideDurationMs)

    fun <T> crispTween(reducedMotion: Boolean, durationMs: Int = TabFadeDurationMs): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = durationMs,
                easing = StandardEasing
            )
        }

    fun <T> calmSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        iosSpring(reducedMotion)
}

fun areSystemAnimationsDisabled(context: Context): Boolean {
    val animatorScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    return animatorScale == 0f || !ValueAnimator.areAnimatorsEnabled()
}

@Composable
fun rememberSystemAnimationsDisabled(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var disabled by remember(context) { mutableStateOf(areSystemAnimationsDisabled(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                disabled = areSystemAnimationsDisabled(context)
            }
        }
        runCatching {
            resolver.registerContentObserver(uri, false, observer)
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                disabled = areSystemAnimationsDisabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    return disabled
}
