package com.executing.app.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.staticCompositionLocalOf

/** App-level reduced-motion switch (Settings > Motion). */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Whether the platform or the user asks the app to minimise non-essential animation. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val appReduced = LocalReduceMotion.current
    val systemReduced = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    return appReduced || systemReduced
}

/** A non-consuming press observer: callers keep their normal clickable semantics. */
@Composable
fun Modifier.pressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    var pressed by remember { mutableStateOf(false) }
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = tween(if (reduced) 0 else 120),
        label = "press-scale",
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pressed = false
                }
            }
        }
}
