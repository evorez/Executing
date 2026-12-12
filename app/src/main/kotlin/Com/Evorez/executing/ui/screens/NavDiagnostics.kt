package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.NavQuality
import Com.Evorez.executing.core.NavStyle

/**
 * What the navigation bar is actually doing right now.
 *
 * Previous builds passed every automated test while the glass was broken on hardware, because
 * the failure was silent: the bar fell back to a flat tint and nothing recorded why. This is the
 * record of that decision, published by the renderer and shown by [NavDiagnosticsOverlay].
 */
internal data class NavRenderInfo(
    val renderer: String = "GlassNavigation",
    val material: String = "",
    val requestedQuality: String = "",
    val effectiveQuality: String = "",
    val samplingEnabled: Boolean = false,
    val layerAvailable: Boolean = false,
    val hardwareAccelerated: Boolean = false,
    val blur: String = "",
    val refraction: String = "",
    val fallbackReason: String = "",
)

/** Debug-only switch and the last published [NavRenderInfo]. Off by default. */
internal object NavDiagnostics {
    var enabled by mutableStateOf(false)
    var info by mutableStateOf(NavRenderInfo())

    /** Writes only when something actually changed, so a redraw does not churn the overlay. */
    fun publish(next: NavRenderInfo) {
        if (info != next) info = next
    }
}

/**
 * The one place that decides *why* the bar is not showing blurred, refracting glass.
 *
 * Every branch is a real, reachable condition, and each one names itself so a device screenshot
 * explains the rendering instead of leaving it to guesswork.
 */
internal fun navFallbackReason(
    material: String,
    samplingEnabled: Boolean,
    layerAvailable: Boolean,
    hardwareAccelerated: Boolean,
    sdkInt: Int,
): String = when {
    NavStyle.normalize(material) == NavStyle.CLASSIC ->
        "material: Classic draws an opaque bar by design (no sampling)"
    NavStyle.normalize(material) == NavStyle.MINIMAL ->
        "material: Minimal Floating samples nothing by design"
    !samplingEnabled ->
        "quality: sampling is off (Low, or Adaptive on a low-RAM device)"
    sdkInt < 31 ->
        "platform: RenderEffect needs Android 12 / API 31 (running API $sdkInt)"
    !hardwareAccelerated ->
        "canvas: software rendering cannot draw a GraphicsLayer"
    !layerAvailable ->
        "backdrop: no page band was recorded for the glass"
    else -> "none"
}

/**
 * The effective quality, after the device has had its say. "Adaptive" downgrades itself on a
 * low-RAM device, so the requested value and the effective value are different things and the
 * diagnostics show both.
 */
internal fun effectiveNavQuality(
    requested: String,
    lowRamDevice: Boolean,
): String {
    val quality = NavQuality.normalize(requested)
    return when (quality) {
        NavQuality.AUTO -> if (lowRamDevice) NavQuality.LOW else NavQuality.HIGH
        else -> quality
    }
}

/**
 * Debug-only overlay that shows what the navigation renderer is actually doing.
 *
 * Disabled by default. It exists because a silent fallback is indistinguishable from a working
 * effect in every screenshot, and guessing at that has already cost several builds.
 */
@Composable
internal fun NavDiagnosticsOverlay(modifier: Modifier = Modifier) {
    if (!NavDiagnostics.enabled) return
    val info = NavDiagnostics.info
    val view = LocalView.current
    val refresh = remember { view.display?.refreshRate ?: 0f }
    val rows = remember(info, refresh) {
        listOf(
            "renderer" to info.renderer,
            "material" to info.material,
            "quality" to "${info.requestedQuality} → ${info.effectiveQuality}",
            "sampling" to if (info.samplingEnabled) "on" else "off",
            "backdrop layer" to if (info.layerAvailable) "recorded" else "none",
            "hardware" to if (info.hardwareAccelerated) "accelerated" else "software",
            "blur" to info.blur,
            "refraction" to info.refraction,
            "refresh" to if (refresh > 0f) "${refresh.toInt()}Hz" else "unknown",
            "fallback" to info.fallbackReason,
        )
    }
    Column(
        modifier
            .padding(8.dp)
            .background(Color(0xE6000000), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
            .padding(10.dp),
    ) {
        Text(
            "NAV DIAGNOSTICS",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7FD4A0),
        )
        Spacer(Modifier.height(4.dp))
        rows.forEach { (label, value) ->
            Row {
                Text(
                    "$label  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9AA0A6),
                )
                Text(
                    value,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}
