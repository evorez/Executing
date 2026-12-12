package `in`.evorez.executing.ui.navigation

import kotlin.math.roundToInt

/**
 * Pure gesture physics helper for the floating navigation lens.
 * Decouples continuous finger drag position from committed navigation destination.
 */
object NavPhysics {

    /**
     * Converts horizontal pixel delta into fractional tab delta, clamped safely to [0, tabCount - 1].
     */
    fun applyDragDelta(
        currentPosition: Float,
        deltaPx: Float,
        tabWidthPx: Float,
        tabCount: Int
    ): Float {
        if (tabWidthPx <= 0f || tabCount <= 1) return 0f
        val deltaTabs = deltaPx / tabWidthPx
        return (currentPosition + deltaTabs).coerceIn(0f, (tabCount - 1).toFloat())
    }

    /**
     * Resolves the destination tab when the user releases the lens,
     * applying velocity projection so brisk flicks land intuitively on the intended tab.
     */
    fun resolveReleaseTargetTab(
        currentPosition: Float,
        velocityPxPerSec: Float,
        tabWidthPx: Float,
        tabCount: Int
    ): Int {
        if (tabCount <= 1 || tabWidthPx <= 0f) return 0
        val velocityTabsPerSec = velocityPxPerSec / tabWidthPx
        // Small projection window (~110ms) gives responsive flick behavior without overshooting
        val projected = currentPosition + (velocityTabsPerSec * 0.11f).coerceIn(-0.65f, 0.65f)
        return projected.roundToInt().coerceIn(0, tabCount - 1)
    }

    /**
     * Computes visual magnification/proximity weight [0..1] for tab [tabIndex]
     * based on distance from the continuous lens center [lensPosition].
     */
    fun tabProximityWeight(tabIndex: Int, lensPosition: Float): Float {
        val dist = kotlin.math.abs(tabIndex.toFloat() - lensPosition)
        return (1f - dist).coerceIn(0f, 1f)
    }
}
