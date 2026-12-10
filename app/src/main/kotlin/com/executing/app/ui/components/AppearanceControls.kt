package com.executing.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.executing.app.core.AppTextSize
import kotlin.math.roundToInt
import com.executing.app.core.GlassQuality
import com.executing.app.core.GlassStyle
import com.executing.app.core.UiSettings
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens

/** Persistent 50%–200% app-wide text sizing with an immediate typographic preview. */
@Composable
fun TextSizeControl(
    scale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    var liveScale by remember(scale) { mutableFloatStateOf(AppTextSize.clampScale(scale)) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Text size",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Text(
                    "Applies to every screen and is saved on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Text(
                "${AppTextSize.percent(liveScale)}%",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.accentText,
            )
        }
        Slider(
            value = liveScale,
            onValueChange = { value ->
                // 5% detents keep DataStore writes and visual feedback predictable.
                liveScale = AppTextSize.clampScale((value * 100f).roundToInt() / 100f)
                onScaleChange(liveScale)
            },
            valueRange = AppTextSize.MIN_SCALE..AppTextSize.MAX_SCALE,
            steps = 29,
            colors = SliderDefaults.colors(
                thumbColor = tokens.accent,
                activeTrackColor = tokens.accent,
                inactiveTrackColor = tokens.hairline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Text size, 50 to 200 percent" },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("50%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Text("100%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Text("200%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
        }
        Spacer(Modifier.height(12.dp))
        EvoCard(contentPadding = 14.dp) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Execute the day.",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = LocalDisplayFontFamily.current,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "A clear plan, consistently executed. Preview at ${AppTextSize.percent(liveScale)}%.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }
        }
    }
}

/** Glass/Blur master switch plus the requested legacy (old) glass treatment. */
@Composable
fun GlassAppearanceControl(
    settings: UiSettings,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val glassActive = settings.glassEnabled && settings.glassEffectsEnabled &&
        settings.glassQuality != GlassQuality.OFF
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Glass / Blur",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Text(
                    if (glassActive) {
                        "On — translucent surfaces and backdrop blur are enabled."
                    } else {
                        "Off — every surface uses the clean opaque fallback."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Switch(
                checked = glassActive,
                onCheckedChange = { enabled ->
                    onUpdate {
                        it.copy(
                            glassEnabled = enabled,
                            glassEffectsEnabled = enabled,
                            glassQuality = when {
                                !enabled -> it.glassQuality
                                it.glassQuality == GlassQuality.OFF -> GlassQuality.AUTO
                                else -> it.glassQuality
                            },
                        )
                    }
                },
                modifier = Modifier.semantics { contentDescription = "Glass and blur" },
            )
        }
        if (settings.glassEnabled) {
            Spacer(Modifier.height(14.dp))
            SettingsLabel("Glass style")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassStyle.choices.forEach { style ->
                    Chip(
                        text = GlassStyle.label(style),
                        selected = settings.glassStyle == style,
                        onClick = { onUpdate { it.copy(glassStyle = style) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (settings.glassStyle == GlassStyle.CLASSIC) {
                    "Old glass restores translucent gradients and bright rims without the new backdrop lens."
                } else {
                    "Evorez glass adds the new real backdrop blur and lens treatment on supported devices."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
            Spacer(Modifier.height(14.dp))
            SettingsLabel("Blur quality")
            SettingsChoiceRows(
                values = GlassQuality.choices,
                selected = settings.glassQuality,
                label = GlassQuality::label,
                onSelect = { quality ->
                    onUpdate { it.copy(glassQuality = quality) }
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    settings.glassStyle == GlassStyle.CLASSIC ->
                        "Classic mode intentionally uses the old lightweight glass renderer."
                    settings.glassQuality == GlassQuality.OFF ->
                        "Quality is Off. Turn it to Auto, Lite or Full to re-enable glass."
                    settings.glassQuality == GlassQuality.LITE ->
                        "Lite keeps translucency without real backdrop blur."
                    settings.glassQuality == GlassQuality.AUTO ->
                        "Auto chooses Full or Lite once, using this device's capability and frame pacing."
                    else -> "Full enables real backdrop blur on Android 12 and newer."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }
    }
}

@Composable
fun SettingsLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalExecutingTokens.current.textSecondary,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
internal fun SettingsChoiceRows(
    values: List<String>,
    selected: String,
    label: (String) -> String,
    onSelect: (String) -> Unit,
) {
    values.chunked(2).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { value ->
                Chip(
                    text = label(value),
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
