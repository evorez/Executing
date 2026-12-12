package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.pm.ApplicationInfo
import Com.Evorez.executing.ui.components.SettingsChoiceRows
import Com.Evorez.executing.ui.components.SettingsLabel
import Com.Evorez.executing.core.NavQuality
import Com.Evorez.executing.core.NavStyle
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import kotlin.math.roundToInt

/**
 * Navigation material controls. Everything here feeds [UiSettings] only: no screen, no
 * destination and no stored habit data is touched by a look change.
 */
@Composable
fun NavSettingsContent(
    ui: UiSettings,
    onUpdate: (UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current

    SettingsLabel("Material")
    SettingsChoiceRows(
        values = NavStyle.choices,
        selected = ui.navStyle,
        label = NavStyle::label,
        onSelect = { style -> onUpdate(ui.copy(navStyle = NavStyle.normalize(style))) },
    )
    Spacer(Modifier.height(6.dp))
    Text(
        when (NavStyle.normalize(ui.navStyle)) {
            NavStyle.MINIMAL ->
                "A quiet floating capsule. Blur is dropped, so it is the lightest option and " +
                    "stays perfectly smooth on older devices."
            NavStyle.CLASSIC ->
                "A solid bar in the surface colour. No blur, no lens refraction: the plainest " +
                    "and most predictable material."
            else ->
                "Frosted glass with a live lens over the selected tab. Needs Android 12 or " +
                    "newer for the real backdrop blur; older versions fall back to a tinted capsule."
        },
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )

    Spacer(Modifier.height(16.dp))
    SettingsLabel("Glass intensity")
    NavIntensitySlider(
        value = ui.navGlassIntensity,
        onValueChange = { value -> onUpdate(ui.copy(navGlassIntensity = value)) },
        range = 0.3f..1.5f,
        label = "Glass intensity",
        describe = { "${(it * 100f).roundToInt()}%" },
    )

    Spacer(Modifier.height(16.dp))
    SettingsLabel("Animation intensity")
    NavIntensitySlider(
        value = ui.navAnimationIntensity,
        onValueChange = { value -> onUpdate(ui.copy(navAnimationIntensity = value)) },
        range = 0.4f..1.6f,
        label = "Animation intensity",
        describe = { "${(it * 100f).roundToInt()}%" },
    )

    Spacer(Modifier.height(16.dp))
    SettingsLabel("Graphics quality")
    SettingsChoiceRows(
        values = NavQuality.choices,
        selected = ui.navQuality,
        label = NavQuality::label,
        onSelect = { quality -> onUpdate(ui.copy(navQuality = NavQuality.normalize(quality))) },
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Adaptive keeps the full glass on devices that can hold 60fps and drops the blur " +
            "on weaker ones. Low always drops the backdrop blur.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )

    Spacer(Modifier.height(16.dp))
    SettingsSwitchRow(
        title = "Tab labels",
        subtitle = if (ui.navLabels) "Names shown under each icon." else "Icons only.",
        checked = ui.navLabels,
        onCheckedChange = { checked -> onUpdate(ui.copy(navLabels = checked)) },
    )
    SettingsSwitchRow(
        title = "Haptic feedback",
        subtitle = "A light tick when the lens settles on a tab.",
        checked = ui.navHaptics,
        onCheckedChange = { checked -> onUpdate(ui.copy(navHaptics = checked)) },
    )
    if (isDebuggable()) {
        // Debug builds only: shows what the bar is really rendering, including any fallback.
        SettingsSwitchRow(
            title = "Navigation diagnostics",
            subtitle = if (NavDiagnostics.enabled) {
                "Overlay on. Shows material, quality, sampling and fallback reason."
            } else {
                "Overlay off. Turn on to see why the glass looks the way it does."
            },
            checked = NavDiagnostics.enabled,
            onCheckedChange = { checked -> NavDiagnostics.enabled = checked },
        )
    }
    SettingsSwitchRow(
        title = "Reduced motion",
        subtitle = "Snappier springs and no lens expansion.",
        checked = ui.navReducedMotion,
        onCheckedChange = { checked -> onUpdate(ui.copy(navReducedMotion = checked)) },
    )
}

/** A labelled slider for the two 0..1 navigation intensities. */
@Composable
private fun NavIntensitySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    label: String,
    describe: (Float) -> String,
) {
    val tokens = LocalExecutingTokens.current
    var live by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .widthIn(min = 56.dp)
                    .padding(start = 12.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                Text(
                    describe(live),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.accentText,
                    maxLines = 1,
                )
            }
        }
        Slider(
            value = live,
            onValueChange = { next ->
                // 5% detents keep DataStore writes and visual feedback predictable.
                live = (next * 100f).roundToInt() / 100f
                onValueChange(live)
            },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = tokens.accent,
                activeTrackColor = tokens.accent,
                inactiveTrackColor = tokens.hairline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$label, ${describe(live)}" },
        )
    }
}

/** Diagnostics exist to explain a real device, so they only appear on a debuggable build. */
@Composable
private fun isDebuggable(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}
