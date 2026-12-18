package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy

enum class EditionMotionPersonality {
    PRECISION,   // CLASSIC
    MECHANICAL,  // VERTEX
    ENERGY,      // NEON
    FLUID,       // LUMINA
    TACTILE,     // MOCHI
    EDITORIAL    // AURA
}

enum class MotionConstraintReason {
    NONE,
    SYSTEM_ANIMATIONS_DISABLED,
    USER_OFF,
    REDUCED_MOTION,
    LITE_MODE,
    POWER_SAVE_MODE,
    THERMAL_THROTTLED
}

@Immutable
data class ResolvedMotionPolicy(
    val requestedIntensity: AnimationIntensity,
    val effectiveIntensity: AnimationIntensity,
    val personality: EditionMotionPersonality,
    val edition: AppEdition,
    val constraintReason: MotionConstraintReason,
    val systemAnimationsDisabled: Boolean,
    val reducedMotionApplied: Boolean,
    val liteModeApplied: Boolean,
    val powerSaveModeApplied: Boolean,
    val thermalThrottledApplied: Boolean
) {
    val isOff: Boolean get() = effectiveIntensity == AnimationIntensity.OFF
    val isReduced: Boolean get() = isOff || reducedMotionApplied
    val allowAmbientLoops: Boolean
        get() = effectiveIntensity == AnimationIntensity.BALANCED || effectiveIntensity == AnimationIntensity.EXPRESSIVE
    val allowParticles: Boolean
        get() = effectiveIntensity == AnimationIntensity.BALANCED || effectiveIntensity == AnimationIntensity.EXPRESSIVE
    val allowExpressiveEffects: Boolean
        get() = effectiveIntensity == AnimationIntensity.EXPRESSIVE
    val isTemporarilyThrottled: Boolean
        get() = powerSaveModeApplied || thermalThrottledApplied

    val durationScale: Float
        get() = when (effectiveIntensity) {
            AnimationIntensity.OFF -> 0f
            AnimationIntensity.SUBTLE -> 0.65f
            AnimationIntensity.BALANCED -> 1.0f
            AnimationIntensity.EXPRESSIVE -> 1.18f
        }

    val pressScaleTarget: Float
        get() = if (isOff) {
            1f
        } else {
            val base = when (personality) {
                EditionMotionPersonality.PRECISION -> 0.975f
                EditionMotionPersonality.MECHANICAL -> 0.968f
                EditionMotionPersonality.ENERGY -> 0.962f
                EditionMotionPersonality.FLUID -> 0.972f
                EditionMotionPersonality.TACTILE -> 0.94f
                EditionMotionPersonality.EDITORIAL -> 0.98f
            }
            when (effectiveIntensity) {
                AnimationIntensity.OFF -> 1f
                AnimationIntensity.SUBTLE -> 1f - (1f - base) * 0.45f
                AnimationIntensity.BALANCED -> base
                AnimationIntensity.EXPRESSIVE -> (1f - (1f - base) * 1.25f).coerceAtLeast(0.91f)
            }
        }
}

/**
 * Pure deterministic motion policy resolver.
 *
 * Precedence (most restrictive applicable rule wins, without mutating stored preferences):
 * 1. System animation accessibility settings disabled -> OFF
 * 2. User-selected Animation Intensity OFF -> OFF
 * 3. Reduced Motion enabled -> OFF (immediate visual states, touch feedback preserved)
 * 4. Lite Mode enabled -> capped at SUBTLE (minimal fades, no decorative particles/ambient loops)
 * 5. Battery saver or thermal throttling -> capped at SUBTLE (temporary runtime restriction)
 * 6. User-selected Animation Intensity (SUBTLE / BALANCED / EXPRESSIVE)
 * 7. Edition-specific motion personality
 */
object ExecutingMotionPolicy {

    fun personalityFor(edition: AppEdition): EditionMotionPersonality = when (edition) {
        AppEdition.CLASSIC -> EditionMotionPersonality.PRECISION
        AppEdition.VERTEX -> EditionMotionPersonality.MECHANICAL
        AppEdition.NEON -> EditionMotionPersonality.ENERGY
        AppEdition.LUMINA -> EditionMotionPersonality.FLUID
        AppEdition.MOCHI -> EditionMotionPersonality.TACTILE
        AppEdition.AURA -> EditionMotionPersonality.EDITORIAL
    }

    fun resolve(
        settings: AppSettings,
        systemAnimationsDisabled: Boolean = false,
        isPowerSaveMode: Boolean = false,
        thermalStatus: Int = 0
    ): ResolvedMotionPolicy {
        val requested = AnimationIntensity.fromFloat(settings.animationIntensity)
        val thermalThrottled = thermalStatus >= DisplayRefreshRatePolicy.THERMAL_STATUS_MODERATE

        val (effective, reason) = when {
            systemAnimationsDisabled ->
                AnimationIntensity.OFF to MotionConstraintReason.SYSTEM_ANIMATIONS_DISABLED
            requested == AnimationIntensity.OFF ->
                AnimationIntensity.OFF to MotionConstraintReason.USER_OFF
            settings.reducedMotion ->
                AnimationIntensity.OFF to MotionConstraintReason.REDUCED_MOTION
            settings.liteMode ->
                minIntensity(requested, AnimationIntensity.SUBTLE) to MotionConstraintReason.LITE_MODE
            isPowerSaveMode ->
                minIntensity(requested, AnimationIntensity.SUBTLE) to MotionConstraintReason.POWER_SAVE_MODE
            thermalThrottled ->
                minIntensity(requested, AnimationIntensity.SUBTLE) to MotionConstraintReason.THERMAL_THROTTLED
            else ->
                requested to MotionConstraintReason.NONE
        }

        return ResolvedMotionPolicy(
            requestedIntensity = requested,
            effectiveIntensity = effective,
            personality = personalityFor(settings.appEdition),
            edition = settings.appEdition,
            constraintReason = reason,
            systemAnimationsDisabled = systemAnimationsDisabled,
            reducedMotionApplied = settings.reducedMotion || systemAnimationsDisabled || requested == AnimationIntensity.OFF,
            liteModeApplied = settings.liteMode,
            powerSaveModeApplied = isPowerSaveMode,
            thermalThrottledApplied = thermalThrottled
        )
    }

    private fun minIntensity(a: AnimationIntensity, b: AnimationIntensity): AnimationIntensity =
        if (a.ordinal <= b.ordinal) a else b
}

val LocalMotionPolicy = staticCompositionLocalOf {
    ExecutingMotionPolicy.resolve(AppSettings())
}
