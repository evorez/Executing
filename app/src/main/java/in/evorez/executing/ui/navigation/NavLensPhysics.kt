package `in`.evorez.executing.ui.navigation

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The motion and geometry of the floating liquid-glass navigation bar, written independently in
 * Kotlin from the behaviour described by the reference implementation.
 *
 * Reference: MeeTube (`yashoncode/meetube`) at commit
 * `5d6e4c2b3411da27b22789ae96a30635119a59cb`, files
 * `mobile/src/stmobile/java/com/newtube/mobile/ui/common/{NavLens,GlassView,NavHider}.java` and
 * `ui/browse/MobileBrowseActivity.java`. MeeTube is GPL-3.0; nothing here is a port, a translation
 * or a derivative of that source — only the observable motion and its measured constants are
 * shared. See `docs/meetube-liquid-glass-reference.md` for the measurement table.
 *
 * The reference plays a tab change as four overlapping phases, and this file encodes exactly those:
 *
 *  1. GROW   (0→90 ms)    the selected pill swells into a lens larger than its tab, easing out
 *                         hard so the first frame already moves.
 *  2. GLIDE  (16 ms on)   the lens travels between tab centres on a lightly damped spring
 *                         (per the reference: ~1% overshoot as it lands).
 *  3. STRETCH (with GLIDE) the lens widens and flattens in proportion to its real speed along
 *                         that spring, so it stretches into the move and relaxes as it lands.
 *  4. SETTLE (last 30%)   the lens contracts back into the resting pill while fading out.
 *
 * Everything is pure maths over a normalised timeline, so the whole animation is one function of
 * elapsed time and stays interruptible: a new switch re-enters at whatever phase the last one
 * had reached.
 */
object NavLensPhysics {

    /** How long the lens swells in place before it starts travelling. */
    const val GlideDelayMs: Int = 16

    /** Swell-in duration, ms. */
    const val GrowMs: Int = 90

    /** Contract-into-pill duration at the tail of the move, ms. */
    const val SettleMs: Int = 140

    /** Spring stiffness for the glide. */
    const val GlideStiffness: Float = 1000f

    /** Spring damping ratio for the glide (~1% overshoot). */
    const val GlideDamping: Float = 0.82f

    /** Springs stop counting here: below this displacement the glide is over. */
    private const val GlidePrecision: Float = 0.004f

    /**
     * How much larger than its tab the lens swells, in dp. 12dp wider, 6dp taller — the same on
     * every eligible edition; edition identity lives in colour, rim and label treatment, not in
     * the geometry of the motion.
     */
    const val GrowWidthDp: Float = 12f
    const val GrowHeightDp: Float = 6f

    /** At peak speed the lens is this much wider, and a third of that flatter. */
    const val Stretch: Float = 0.26f

    /** Fraction of the glide at which the lens begins contracting back into the pill. */
    private const val SettleStart: Float = 0.7f

    /**
     * Horizontal lean of the whole bar towards the picked tab, in dp, settling in ~0.7 s.
     * The bar leans first, then wobbles — wider and flatter, then narrower and taller.
     */
    const val JiggleLeanDp: Float = 6f
    const val JiggleMs: Int = 700

    /** How many samples the speed curve is measured with. Fixed, so it allocates once. */
    private const val SpeedSamples: Int = 39

    /**
     * Eased deceleration curve for the swell: starts fast, lands soft. Cubic bezier
     * (0.05, 0.7, 0.1, 1.0) — the curve the reference names for anything arriving.
     */
    fun emphasizedDecelerate(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return cubicBezier(0.05f, 0.7f, 0.1f, 1f, x)
    }

    /**
     * Standard easing for the contract-into-pill phase: cubic bezier (0.2, 0, 0, 1).
     */
    fun standard(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return cubicBezier(0.2f, 0f, 0f, 1f, x)
    }

    /** Solves a cubic bezier curve for y at x by bisection. Cheap, allocation-free, exact enough. */
    private fun cubicBezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        var low = 0f
        var high = 1f
        var t = x
        repeat(18) {
            val cx = bezierAxis(t, x1, x2)
            if (cx < x) low = t else high = t
            t = (low + high) * 0.5f
        }
        return bezierAxis(t, y1, y2)
    }

    private fun bezierAxis(t: Float, p1: Float, p2: Float): Float {
        val inv = 1f - t
        return 3f * inv * inv * t * p1 + 3f * inv * t * t * p2 + t * t * t
    }

    /**
     * A damped spring resolving to 1, sampled over its own settling time. `x0` is the starting
     * displacement from target, `v0` the initial velocity.
     *
     * This mirrors the standard under/critically-damped spring solution so the glide can be
     * sampled for its instantaneous speed, which is what drives the stretch.
     */
    class Glide(
        private val from: Float,
        private val to: Float,
        velocity: Float = 0f,
        stiffness: Float = GlideStiffness,
        private val dampingRatio: Float = GlideDamping,
        private val precision: Float = GlidePrecision
    ) {
        private val x0: Float = from - to
        private val v0: Float = velocity
        private val omega: Float = sqrt(stiffness)

        /** Time, in ms, until the spring is within [precision] of its target. */
        val durationMs: Int

        init {
            var settled = 0
            if (abs(to - from) > 1e-6f) {
                for (ms in 1..2000) {
                    if (abs(offset(ms / 1000f)) > precision) settled = ms
                }
            }
            durationMs = settled
        }

        /** Displacement from the target after [t] seconds. */
        private fun offset(t: Float): Float {
            return if (dampingRatio < 1f) {
                val damped = omega * sqrt(1f - dampingRatio * dampingRatio)
                exp(-dampingRatio * omega * t) * (
                    x0 * cos(damped * t) + (v0 + dampingRatio * omega * x0) / damped * sin(damped * t)
                    )
            } else {
                (x0 + (v0 + omega * x0) * t) * exp(-omega * t)
            }
        }

        /**
         * Position at [fraction] of its run, normalised to 0..1. Past 1 it rests on the target.
         */
        fun at(fraction: Float): Float {
            if (fraction >= 1f || durationMs <= 0) return 1f
            val value = to + offset(fraction * durationMs / 1000f)
            return (value - from) / (to - from)
        }
    }

    /**
     * Peak speed of [glide] across its run, sampled on a fixed grid so the stretch term stays in
     * 0..1 regardless of how far the lens is actually travelling.
     */
    fun peakSpeed(glide: Glide): Float {
        var peak = 1e-3f
        for (i in 1..SpeedSamples) {
            peak = maxOf(peak, speedAt(glide, i / 40f))
        }
        return peak
    }

    /** Instantaneous speed of [glide] at [u], as an absolute change over a small step. */
    fun speedAt(glide: Glide, u: Float): Float {
        val du = 0.01f
        return abs(glide.at((u + du).coerceAtMost(1f)) - glide.at((u - du).coerceAtLeast(0f)))
    }

    /**
     * How far the lens stretches horizontally during a move of [distance] over a tab [tabWidth],
     * in 0..1. A short move stretches proportionally less — a drag released on its own tab
     * travels nowhere and must not poke past the bar's rounded end.
     */
    fun reachFactor(distance: Float, tabWidth: Float): Float =
        if (tabWidth <= 0f) 0f else (abs(distance) / tabWidth).coerceIn(0f, 1f)

    /**
     * The lean of the whole bar towards the picked tab over the jiggle. Two damped swings scaled
     * so the first peaks at one, and the wobble of width against height that accompanies it.
     */
    fun jiggleWobble(t: Float): Float {
        if (t >= 1f) return 0f
        return (1.57f * exp(-4f * t) * sin(4f * Math.PI.toFloat() * t)).toFloat()
    }

    /**
     * A press-out of the bar under the finger while it is being dragged: the reference pops the
     * bar up to 1.06 while a finger is on it. Returns the scale for the given drag state.
     */
    fun barDragScale(dragging: Boolean): Float = if (dragging) 1.06f else 1f

    /** Energy retained per frame when smoothing the drag's stretch and bend. */
    fun smoothDrag(previous: Float, target: Float, freshWeight: Float): Float =
        previous * (1f - freshWeight) + target * freshWeight
}
