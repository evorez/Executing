package com.executing.app.ui.glass

import com.executing.app.core.GlassQuality
import kotlin.math.ceil
import kotlin.math.roundToInt

/** User-facing engine state: FULL includes the AGSL lens, BLUR is real backdrop blur, SOLID is fallback. */
data class GlassEngineStatus(
    val mode: String,
    val reason: String,
)

object GlassEngineMode {
    const val FULL = "FULL"
    const val BLUR = "BLUR"
    const val SOLID = "SOLID"
}

/**
 * Pure diagnostic mapping so the Glass lab reports the actual rendering path rather than
 * implying that a translucent fallback is real glass.
 */
fun resolveGlassEngineStatus(
    requestedQuality: String,
    effectiveQuality: String,
    sdkInt: Int,
    hardwareAccelerated: Boolean,
    batterySaver: Boolean,
    lensEnabled: Boolean,
): GlassEngineStatus {
    val base = when {
        !hardwareAccelerated -> GlassEngineStatus(
            GlassEngineMode.SOLID,
            "Software canvas: hardware RenderEffect cannot run, so the honest fallback is shown.",
        )
        sdkInt < 31 -> GlassEngineStatus(
            GlassEngineMode.SOLID,
            "Android API $sdkInt has no RenderEffect. Real backdrop blur requires API 31+.",
        )
        effectiveQuality == GlassQuality.OFF -> GlassEngineStatus(
            GlassEngineMode.SOLID,
            "Glass quality is Off, so surfaces are intentionally opaque.",
        )
        effectiveQuality == GlassQuality.LITE -> GlassEngineStatus(
            GlassEngineMode.SOLID,
            if (requestedQuality == GlassQuality.AUTO) {
                "Auto resolved to Lite. This is the translucent fallback, not real backdrop blur."
            } else {
                "Lite is selected. This is the translucent fallback, not real backdrop blur."
            },
        )
        effectiveQuality == GlassQuality.FULL && sdkInt >= 33 && lensEnabled -> GlassEngineStatus(
            GlassEngineMode.FULL,
            "Hardware backdrop blur + saturation + the AGSL displacement lens are active.",
        )
        effectiveQuality == GlassQuality.FULL && sdkInt >= 33 -> GlassEngineStatus(
            GlassEngineMode.BLUR,
            "Real blur + saturation are active. The AGSL lens is not enabled on the pill in P1.",
        )
        effectiveQuality == GlassQuality.FULL -> GlassEngineStatus(
            GlassEngineMode.BLUR,
            "Android 12: real blur + saturation are active; AGSL requires API 33+.",
        )
        else -> GlassEngineStatus(
            GlassEngineMode.SOLID,
            "Unknown glass mode \"$effectiveQuality\"; no real rendering path is claimed.",
        )
    }
    if (!batterySaver) return base
    return base.copy(reason = base.reason + " Battery saver is on; this build does not silently change the selected mode.")
}

data class FrameTimeSummary(
    val count: Int,
    val p50Millis: Float,
    val p95Millis: Float,
)

/** Nearest-rank frame percentiles, in milliseconds, over the supplied frame intervals. */
fun summarizeFrameTimes(frameIntervalsNanos: List<Long>): FrameTimeSummary {
    val sorted = frameIntervalsNanos.filter { it > 0L }.sorted()
    if (sorted.isEmpty()) return FrameTimeSummary(count = 0, p50Millis = 0f, p95Millis = 0f)
    fun percentile(fraction: Float): Float {
        val rank = ceil(fraction * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1] / 1_000_000f
    }
    return FrameTimeSummary(
        count = sorted.size,
        p50Millis = percentile(0.50f),
        p95Millis = percentile(0.95f),
    )
}

fun formatFrameMillis(value: Float): String =
    if (value <= 0f) "—" else "${(value * 10f).roundToInt() / 10f} ms"