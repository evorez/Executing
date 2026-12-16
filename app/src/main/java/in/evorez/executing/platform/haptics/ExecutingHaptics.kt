package `in`.evorez.executing.platform.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import `in`.evorez.executing.domain.model.HapticIntensity

/**
 * Centralized haptic feedback controller.
 *
 * - Respects user preference ([HapticIntensity.OFF], [HapticIntensity.SUBTLE], [HapticIntensity.STANDARD])
 *   and system touch-feedback settings.
 * - Uses native View.performHapticFeedback with Vibrator/VibrationEffect fallback when supported.
 * - Debounces rapid events (min 28ms) so slider detents or rapid gestures never cause continuous buzz.
 */
class ExecutingHapticsController(
    private val viewProvider: () -> View?,
    private val context: Context?,
    private var enabled: Boolean = true,
    private var intensity: HapticIntensity = HapticIntensity.STANDARD,
    private var soundEnabled: Boolean = true,
    private var comicSoundMode: Boolean = false,
    private var medievalSoundMode: Boolean = false
) {
    private var lastTriggerElapsedMs: Long = 0L

    init {
        if (context != null && soundEnabled) {
            ExecutingSoundEngine.ensureInitialized(context)
        }
    }

    private val vibrator: Vibrator? by lazy {
        val ctx = context ?: return@lazy null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun updateConfig(
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity,
        soundEffectsEnabled: Boolean = soundEnabled,
        comicSoundEnabled: Boolean = comicSoundMode,
        medievalSoundEnabled: Boolean = medievalSoundMode
    ) {
        enabled = hapticsEnabled && hapticIntensity != HapticIntensity.OFF
        intensity = hapticIntensity
        soundEnabled = soundEffectsEnabled
        comicSoundMode = comicSoundEnabled
        medievalSoundMode = medievalSoundEnabled
        if (context != null && soundEffectsEnabled) {
            ExecutingSoundEngine.ensureInitialized(context)
        }
    }

    fun tabSelect() {
        ExecutingSoundEngine.playSwitch(context, soundEnabled, comicSoundMode, medievalSoundMode)
        trigger(
            viewConst = if (intensity == HapticIntensity.SUBTLE) {
                HapticFeedbackConstants.CLOCK_TICK
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            },
            durationMs = if (intensity == HapticIntensity.SUBTLE) 8L else 12L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 48 else 92
        )
    }

    fun tabSettle() = trigger(
        viewConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        },
        durationMs = if (intensity == HapticIntensity.SUBTLE) 10L else 15L,
        amplitude = if (intensity == HapticIntensity.SUBTLE) 60 else 115
    )

    fun habitComplete() {
        ExecutingSoundEngine.playComplete(context, soundEnabled, comicSoundMode, medievalSoundMode)
        trigger(
            viewConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            },
            durationMs = if (intensity == HapticIntensity.SUBTLE) 12L else 18L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 70 else 135
        )
    }

    fun undo() {
        ExecutingSoundEngine.playUncheck(context, soundEnabled)
        trigger(
            viewConst = HapticFeedbackConstants.CONTEXT_CLICK,
            durationMs = 12L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 55 else 100
        )
    }

    fun buttonPress() {
        ExecutingSoundEngine.playTap(context, soundEnabled)
        trigger(
            viewConst = HapticFeedbackConstants.VIRTUAL_KEY,
            durationMs = if (intensity == HapticIntensity.SUBTLE) 7L else 11L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 45 else 85
        )
    }

    fun dateSelect() {
        ExecutingSoundEngine.playTap(context, soundEnabled)
        trigger(
            viewConst = HapticFeedbackConstants.CLOCK_TICK,
            durationMs = 8L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 42 else 78
        )
    }

    fun segmentChange() {
        ExecutingSoundEngine.playSwitch(context, soundEnabled, comicSoundMode, medievalSoundMode)
        trigger(
            viewConst = HapticFeedbackConstants.CLOCK_TICK,
            durationMs = 9L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 46 else 85
        )
    }

    fun segmentSwitch() = segmentChange()

    fun calendarSelect() = dateSelect()

    fun habitCheck(completed: Boolean) {
        if (completed) habitComplete() else undo()
    }

    fun destructiveAction() = undo()

    fun sliderDetent() = trigger(
        viewConst = HapticFeedbackConstants.CLOCK_TICK,
        durationMs = 6L,
        amplitude = if (intensity == HapticIntensity.SUBTLE) 35 else 65,
        minIntervalMs = 42L
    )

    fun saveSuccess() {
        ExecutingSoundEngine.playChime(context, soundEnabled)
        trigger(
            viewConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            },
            durationMs = if (intensity == HapticIntensity.SUBTLE) 12L else 20L,
            amplitude = if (intensity == HapticIntensity.SUBTLE) 72 else 140
        )
    }

    fun celebration() {
        ExecutingSoundEngine.playCelebration(context, soundEnabled, comicSoundMode, medievalSoundMode)
        habitComplete()
    }

    private fun trigger(
        viewConst: Int,
        durationMs: Long,
        amplitude: Int,
        minIntervalMs: Long = 28L
    ) {
        if (!enabled || intensity == HapticIntensity.OFF) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerElapsedMs < minIntervalMs) return
        lastTriggerElapsedMs = now

        val ctx = context
        if (ctx != null) {
            try {
                val sysEnabled = Settings.System.getInt(
                    ctx.contentResolver,
                    Settings.System.HAPTIC_FEEDBACK_ENABLED,
                    1
                )
                if (sysEnabled == 0) return
            } catch (_: Throwable) {
                // Ignore restricted Settings reads on custom ROMs
            }
        }

        val v = viewProvider()
        val performedByView = if (v != null && v.isAttachedToWindow) {
            try {
                v.performHapticFeedback(viewConst)
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }

        if (!performedByView) {
            val vib = vibrator ?: return
            try {
                if (!vib.hasVibrator()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        intensity == HapticIntensity.STANDARD &&
                        durationMs >= 16L
                    ) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        val amp = if (vib.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                        VibrationEffect.createOneShot(durationMs, amp)
                    }
                    vib.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(durationMs)
                }
            } catch (_: Throwable) {
                // Never crash on missing vibrator hardware
            }
        }
    }
}

val LocalExecutingHaptics = staticCompositionLocalOf<ExecutingHapticsController> {
    ExecutingHapticsController(viewProvider = { null }, context = null, enabled = false, intensity = HapticIntensity.OFF, soundEnabled = false)
}

@Composable
fun rememberExecutingHaptics(
    hapticsEnabled: Boolean,
    intensity: HapticIntensity,
    soundEnabled: Boolean = true,
    comicSoundEnabled: Boolean = false,
    medievalSoundEnabled: Boolean = false
): ExecutingHapticsController {
    val view = LocalView.current
    val controller = remember(view) {
        ExecutingHapticsController(
            viewProvider = { view },
            context = view.context.applicationContext,
            enabled = hapticsEnabled && intensity != HapticIntensity.OFF,
            intensity = intensity,
            soundEnabled = soundEnabled,
            comicSoundMode = comicSoundEnabled,
            medievalSoundMode = medievalSoundEnabled
        )
    }
    controller.updateConfig(hapticsEnabled, intensity, soundEnabled, comicSoundEnabled, medievalSoundEnabled)
    return controller
}
