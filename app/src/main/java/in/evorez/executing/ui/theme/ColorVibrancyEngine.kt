package `in`.evorez.executing.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Perceptual OKLCH Color Vibrancy Engine.
 *
 * Adjusts chroma perceptually across 0%..200% (default 100%) while:
 * - Preserving exact hue angle and returning the curated color verbatim at 100%.
 * - Clamping strictly within the sRGB gamut along the constant-hue, constant-lightness ray
 *   (no naive RGB channel clipping or hue distortion).
 * - Protecting foreground/background contrast against both dark and light theme surfaces.
 */
object ColorVibrancyEngine {
    const val MIN_VIBRANCY = 0.0f
    const val DEFAULT_VIBRANCY = 1.0f
    const val MAX_VIBRANCY = 2.0f

    private const val GAMUT_EPSILON = 0.0005f
    private const val MAX_CHROMA_SEARCH = 0.42f

    fun apply(
        rawAccent: Color,
        isDark: Boolean,
        vibrancy: Float
    ): Color {
        val v = vibrancy.coerceIn(MIN_VIBRANCY, MAX_VIBRANCY)
        if (abs(v - DEFAULT_VIBRANCY) < 0.005f) {
            return rawAccent
        }

        val (baseL, baseC, baseH) = srgbToOklch(rawAccent.red, rawAccent.green, rawAccent.blue)
        val rawLum = relativeLuminance(rawAccent.red, rawAccent.green, rawAccent.blue)

        val isAchromatic = baseC < 1e-4f
        var targetL = baseL
        val targetC = when {
            isAchromatic -> baseC
            v < 1.0f -> baseC * v
            else -> {
                val desiredC = baseC * v
                val maxAtBaseL = maxInGamutChroma(baseL, baseH)
                if (desiredC > maxAtBaseL) {
                    // Gently explore a tight ±0.045 lightness window near the sRGB gamut cusp
                    // so already-saturated accents still gain perceptible vividness without drifting identity.
                    val overFactor = ((v - 1.0f) / (MAX_VIBRANCY - 1.0f)).coerceIn(0f, 1f)
                    val maxShift = 0.045f * overFactor
                    var bestL = baseL
                    var bestScore = maxAtBaseL
                    val steps = 8
                    for (i in -steps..steps) {
                        val candidateL = (baseL + (i / steps.toFloat()) * maxShift).coerceIn(0.20f, 0.90f)
                        val maxAtCandidate = maxInGamutChroma(candidateL, baseH)
                        val penalty = abs(candidateL - baseL) * 0.25f
                        val score = minOf(desiredC, maxAtCandidate) - penalty
                        if (score > bestScore + 0.002f) {
                            bestScore = score
                            bestL = candidateL
                        }
                    }
                    targetL = bestL
                }
                desiredC
            }
        }

        val minAllowedLum = if (isDark) minOf(rawLum, 0.14f) else minOf(rawLum, 0.03f)
        val maxAllowedLum = if (isDark) maxOf(rawLum, 0.86f) else maxOf(rawLum, 0.46f)

        val protectedL = protectLightnessForContrast(
            initialL = targetL,
            targetChroma = targetC,
            hueRad = baseH,
            minLum = minAllowedLum,
            maxLum = maxAllowedLum
        )

        val clamped = clampChromaToSrgb(protectedL, targetC, baseH)
        return Color(
            red = clamped.r.coerceIn(0f, 1f),
            green = clamped.g.coerceIn(0f, 1f),
            blue = clamped.b.coerceIn(0f, 1f),
            alpha = rawAccent.alpha
        )
    }

    fun labelFor(vibrancy: Float): String {
        val v = vibrancy.coerceIn(MIN_VIBRANCY, MAX_VIBRANCY)
        return when {
            v < 0.12f -> "Desaturated"
            v < 0.75f -> "Soft & Muted"
            v <= 1.04f -> "Curated Default"
            v < 1.75f -> "Rich & Vivid"
            else -> "Max Safe Vibrancy"
        }
    }

    private data class LinearRgb(val r: Float, val g: Float, val b: Float)
    private data class SrgbTriplet(val r: Float, val g: Float, val b: Float)
    private data class Oklch(val l: Float, val c: Float, val h: Float)

    private fun protectLightnessForContrast(
        initialL: Float,
        targetChroma: Float,
        hueRad: Float,
        minLum: Float,
        maxLum: Float
    ): Float {
        val initialSrgb = clampChromaToSrgb(initialL, targetChroma, hueRad)
        val initialLum = relativeLuminance(initialSrgb.r, initialSrgb.g, initialSrgb.b)
        if (initialLum in minLum..maxLum) return initialL

        val desiredLum = initialLum.coerceIn(minLum, maxLum)
        var lo = if (initialLum < desiredLum) initialL else 0.08f
        var hi = if (initialLum < desiredLum) 0.96f else initialL
        for (i in 0 until 18) {
            val mid = (lo + hi) * 0.5f
            val srgb = clampChromaToSrgb(mid, targetChroma, hueRad)
            val lum = relativeLuminance(srgb.r, srgb.g, srgb.b)
            if (lum < desiredLum) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return (lo + hi) * 0.5f
    }

    private fun maxInGamutChroma(l: Float, hueRad: Float): Float {
        val cosH = cos(hueRad)
        val sinH = sin(hueRad)
        var lo = 0f
        var hi = MAX_CHROMA_SEARCH
        for (i in 0 until 20) {
            val mid = (lo + hi) * 0.5f
            val lin = oklabToLinearSrgb(l, mid * cosH, mid * sinH)
            if (isInLinearSrgbGamut(lin)) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return lo
    }

    private fun clampChromaToSrgb(l: Float, targetChroma: Float, hueRad: Float): SrgbTriplet {
        val cosH = cos(hueRad)
        val sinH = sin(hueRad)
        val direct = oklabToLinearSrgb(l, targetChroma * cosH, targetChroma * sinH)
        if (isInLinearSrgbGamut(direct)) {
            return SrgbTriplet(
                linearToSrgb(direct.r.coerceIn(0f, 1f)),
                linearToSrgb(direct.g.coerceIn(0f, 1f)),
                linearToSrgb(direct.b.coerceIn(0f, 1f))
            )
        }
        var lo = 0f
        var hi = targetChroma
        for (i in 0 until 20) {
            val mid = (lo + hi) * 0.5f
            val lin = oklabToLinearSrgb(l, mid * cosH, mid * sinH)
            if (isInLinearSrgbGamut(lin)) {
                lo = mid
            } else {
                hi = mid
            }
        }
        val safeLin = oklabToLinearSrgb(l, lo * cosH, lo * sinH)
        return SrgbTriplet(
            linearToSrgb(safeLin.r.coerceIn(0f, 1f)),
            linearToSrgb(safeLin.g.coerceIn(0f, 1f)),
            linearToSrgb(safeLin.b.coerceIn(0f, 1f))
        )
    }

    private fun isInLinearSrgbGamut(rgb: LinearRgb): Boolean =
        rgb.r >= -GAMUT_EPSILON && rgb.r <= 1f + GAMUT_EPSILON &&
            rgb.g >= -GAMUT_EPSILON && rgb.g <= 1f + GAMUT_EPSILON &&
            rgb.b >= -GAMUT_EPSILON && rgb.b <= 1f + GAMUT_EPSILON

    private fun srgbToOklch(r: Float, g: Float, b: Float): Oklch {
        val lr = srgbToLinear(r)
        val lg = srgbToLinear(g)
        val lb = srgbToLinear(b)

        val l = 0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb
        val m = 0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb
        val s = 0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb

        val lRoot = cbrt(l.toDouble()).toFloat()
        val mRoot = cbrt(m.toDouble()).toFloat()
        val sRoot = cbrt(s.toDouble()).toFloat()

        val okL = 0.2104542553f * lRoot + 0.7936177850f * mRoot - 0.0040720468f * sRoot
        val okA = 1.9779984951f * lRoot - 2.4285922050f * mRoot + 0.4505937099f * sRoot
        val okB = 0.0259040371f * lRoot + 0.7827717662f * mRoot - 0.8086757660f * sRoot

        val chroma = hypot(okA, okB)
        val hue = atan2(okB, okA)
        return Oklch(okL, chroma, hue)
    }

    private fun oklabToLinearSrgb(okL: Float, okA: Float, okB: Float): LinearRgb {
        val lRoot = okL + 0.3963377774f * okA + 0.2158037573f * okB
        val mRoot = okL - 0.1055613458f * okA - 0.0638541728f * okB
        val sRoot = okL - 0.0894841775f * okA - 1.2914855480f * okB

        val l = lRoot * lRoot * lRoot
        val m = mRoot * mRoot * mRoot
        val s = sRoot * sRoot * sRoot

        val r = +4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s
        val g = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s
        val b = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s
        return LinearRgb(r, g, b)
    }

    private fun relativeLuminance(r: Float, g: Float, b: Float): Float =
        0.2126f * srgbToLinear(r) + 0.7152f * srgbToLinear(g) + 0.0722f * srgbToLinear(b)

    private fun srgbToLinear(c: Float): Float {
        val clamped = c.coerceIn(0f, 1f)
        return if (clamped <= 0.04045f) {
            clamped / 12.92f
        } else {
            ((clamped + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        }
    }

    private fun linearToSrgb(c: Float): Float {
        val clamped = c.coerceIn(0f, 1f)
        return if (clamped <= 0.0031308f) {
            12.92f * clamped
        } else {
            (1.055 * clamped.toDouble().pow(1.0 / 2.4) - 0.055).toFloat()
        }
    }
}
