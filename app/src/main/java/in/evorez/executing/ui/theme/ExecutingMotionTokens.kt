package `in`.evorez.executing.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Immutable
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import kotlin.math.roundToInt

/**
 * Centralized reusable motion tokens across all six Executing editions.
 *
 * Timing targets:
 * - Immediate feedback: 60–100ms
 * - Micro-interactions: 100–180ms
 * - Component transitions: 180–260ms
 * - Content transitions: 220–320ms
 * - Celebrations: 400–800ms
 */
@Immutable
data class EditionMotionTokens(
    val personality: EditionMotionPersonality,
    val immediateMs: Int,
    val microMs: Int,
    val componentMs: Int,
    val contentMs: Int,
    val celebrationMs: Int,
    val springDamping: Float,
    val springStiffness: Float,
    val bounceDamping: Float,
    val bounceStiffness: Float,
    val easing: Easing,
    val completionPulseScale: Float
)

object ExecutingMotionTokens {

    val PrecisionEasing: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val MechanicalEasing: Easing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
    val EnergyEasing: Easing = CubicBezierEasing(0.20f, 0.90f, 0.28f, 1.0f)
    val FluidEasing: Easing = CubicBezierEasing(0.25f, 0.85f, 0.35f, 1.0f)
    val TactileEasing: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val EditorialEasing: Easing = CubicBezierEasing(0.28f, 0.90f, 0.36f, 1.0f)

    fun tokensFor(policy: ResolvedMotionPolicy): EditionMotionTokens {
        val base = baseTokensFor(policy.edition)
        if (policy.isOff) {
            return base.copy(
                immediateMs = 0,
                microMs = 0,
                componentMs = 0,
                contentMs = 0,
                celebrationMs = 0,
                completionPulseScale = 1.0f
            )
        }
        val scale = policy.durationScale
        val pulseBoost = when (policy.effectiveIntensity) {
            AnimationIntensity.OFF -> 0f
            AnimationIntensity.SUBTLE -> 0.45f
            AnimationIntensity.BALANCED -> 1.0f
            AnimationIntensity.EXPRESSIVE -> 1.35f
        }
        return base.copy(
            immediateMs = (base.immediateMs * scale).roundToInt().coerceIn(50, 100),
            microMs = (base.microMs * scale).roundToInt().coerceIn(85, 195),
            componentMs = (base.componentMs * scale).roundToInt().coerceIn(130, 280),
            contentMs = (base.contentMs * scale).roundToInt().coerceIn(160, 340),
            celebrationMs = (base.celebrationMs * scale).roundToInt().coerceIn(320, 800),
            completionPulseScale = 1f + (base.completionPulseScale - 1f) * pulseBoost
        )
    }

    fun baseTokensFor(edition: AppEdition): EditionMotionTokens = when (edition) {
        AppEdition.CLASSIC -> EditionMotionTokens(
            personality = EditionMotionPersonality.PRECISION,
            immediateMs = 75,
            microMs = 135,
            componentMs = 200,
            contentMs = 240,
            celebrationMs = 520,
            springDamping = 0.92f,
            springStiffness = 410f,
            bounceDamping = 0.84f,
            bounceStiffness = 380f,
            easing = PrecisionEasing,
            completionPulseScale = 1.06f
        )
        AppEdition.VERTEX -> EditionMotionTokens(
            personality = EditionMotionPersonality.MECHANICAL,
            immediateMs = 65,
            microMs = 115,
            componentMs = 180,
            contentMs = 220,
            celebrationMs = 460,
            springDamping = 0.88f,
            springStiffness = 480f,
            bounceDamping = 0.80f,
            bounceStiffness = 460f,
            easing = MechanicalEasing,
            completionPulseScale = 1.07f
        )
        AppEdition.NEON -> EditionMotionTokens(
            personality = EditionMotionPersonality.ENERGY,
            immediateMs = 70,
            microMs = 125,
            componentMs = 195,
            contentMs = 240,
            celebrationMs = 560,
            springDamping = 0.78f,
            springStiffness = 440f,
            bounceDamping = 0.68f,
            bounceStiffness = 420f,
            easing = EnergyEasing,
            completionPulseScale = 1.11f
        )
        AppEdition.LUMINA -> EditionMotionTokens(
            personality = EditionMotionPersonality.FLUID,
            immediateMs = 85,
            microMs = 155,
            componentMs = 225,
            contentMs = 275,
            celebrationMs = 600,
            springDamping = 0.85f,
            springStiffness = 320f,
            bounceDamping = 0.74f,
            bounceStiffness = 300f,
            easing = FluidEasing,
            completionPulseScale = 1.08f
        )
        AppEdition.MOCHI -> EditionMotionTokens(
            personality = EditionMotionPersonality.TACTILE,
            immediateMs = 80,
            microMs = 150,
            componentMs = 220,
            contentMs = 265,
            celebrationMs = 620,
            springDamping = 0.68f,
            springStiffness = 370f,
            bounceDamping = 0.58f,
            bounceStiffness = 360f,
            easing = TactileEasing,
            completionPulseScale = 1.13f
        )
        AppEdition.AURA -> EditionMotionTokens(
            personality = EditionMotionPersonality.EDITORIAL,
            immediateMs = 85,
            microMs = 160,
            componentMs = 235,
            contentMs = 285,
            celebrationMs = 580,
            springDamping = 0.90f,
            springStiffness = 300f,
            bounceDamping = 0.82f,
            bounceStiffness = 290f,
            easing = EditorialEasing,
            completionPulseScale = 1.06f
        )
    }

    fun <T> immediateSpec(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return tween(durationMillis = t.immediateMs, easing = t.easing)
    }

    fun <T> microSpec(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return tween(durationMillis = t.microMs, easing = t.easing)
    }

    fun <T> componentSpec(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return tween(durationMillis = t.componentMs, easing = t.easing)
    }

    fun <T> contentSpec(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return tween(durationMillis = t.contentMs, easing = t.easing)
    }

    fun <T> pressSpring(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return spring(dampingRatio = t.springDamping, stiffness = t.springStiffness)
    }

    fun <T> bounceSpring(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        if (policy.effectiveIntensity == AnimationIntensity.SUBTLE) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
        }
        val t = tokensFor(policy)
        return spring(dampingRatio = t.bounceDamping, stiffness = t.bounceStiffness)
    }

    fun <T> celebrationSpec(policy: ResolvedMotionPolicy): FiniteAnimationSpec<T> {
        if (policy.isOff) return snap()
        val t = tokensFor(policy)
        return tween(durationMillis = t.celebrationMs, easing = t.easing)
    }

    fun panelEnter(policy: ResolvedMotionPolicy): EnterTransition {
        if (policy.isOff) return EnterTransition.None
        val t = tokensFor(policy)
        return fadeIn(tween(t.microMs, easing = t.easing)) +
            expandVertically(tween(t.componentMs, easing = t.easing))
    }

    fun panelExit(policy: ResolvedMotionPolicy): ExitTransition {
        if (policy.isOff) return ExitTransition.None
        val t = tokensFor(policy)
        return fadeOut(tween(t.immediateMs, easing = t.easing)) +
            shrinkVertically(tween(t.microMs, easing = t.easing))
    }

    fun dialogEnter(policy: ResolvedMotionPolicy): EnterTransition {
        if (policy.isOff) return EnterTransition.None
        val t = tokensFor(policy)
        val initialScale = if (policy.effectiveIntensity == AnimationIntensity.SUBTLE) 0.98f else 0.94f
        return fadeIn(tween(t.componentMs, easing = t.easing)) +
            scaleIn(initialScale = initialScale, animationSpec = tween(t.componentMs, easing = t.easing))
    }

    fun dialogExit(policy: ResolvedMotionPolicy): ExitTransition {
        if (policy.isOff) return ExitTransition.None
        val t = tokensFor(policy)
        return fadeOut(tween(t.microMs, easing = t.easing))
    }
}
