package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.pm.PackageManager
import android.os.Build
import com.executing.app.core.AppTextSize
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    settings: UiSettings,
    effectiveGlassQuality: String,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val context = LocalContext.current
    var iconGalleryOpen by rememberSaveable { mutableStateOf(false) }
    var glassLabOpen by rememberSaveable { mutableStateOf(false) }
    var glassTaps by rememberSaveable { mutableStateOf(0) }
    if (iconGalleryOpen) {
        IconDiagnosticsScreen(onBack = { iconGalleryOpen = false }, modifier = modifier)
        return
    }
    if (glassLabOpen) {
        GlassLabScreen(
            settings = settings,
            effectiveGlassQuality = effectiveGlassQuality,
            onBack = { glassLabOpen = false },
            modifier = modifier,
        )
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EvoTokens.ScreenPadding)
            .padding(
                top = EvoTokens.Space8,
                bottom = EvoTokens.ScrollEndClearance + EvoTokens.Space32,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.executing.app.ui.components.EvoLogoMark(Modifier.size(40.dp))
            Spacer(Modifier.size(12.dp))
            Column {
                Text(
                    "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = LocalDisplayFontFamily.current,
                    color = tokens.textPrimary,
                )
                Text(
                    "A calm surface, tuned to you.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }
        }
        Text(
            "Changes preview immediately and stay on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )

        Text(
            "Appearance",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
        )

        LivePreview(settings = settings, effectiveGlassQuality = effectiveGlassQuality)

        CustomizeSection("Theme", "Evorez Dark is the default. Paper Ledger keeps the original light feel.") {
            ChoiceRows(
                values = UiTheme.choicesFor(settings.theme),
                selected = settings.theme,
                label = UiTheme::label,
                onSelect = { theme -> onUpdate { it.copy(theme = theme) } },
            )
        }

        CustomizeSection(
            title = "Glass & blur",
            description = "Turn the effect off for solid surfaces. Choose Old glass for the original translucent look, or Blur for real backdrop blur. Tap this heading seven times for native diagnostics.",
            onTitleTap = {
                glassTaps += 1
                if (glassTaps >= 7) {
                    glassTaps = 0
                    glassLabOpen = true
                }
            },
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Glass / blur",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary,
                    )
                    Text(
                        if (settings.glassEffectsEnabled) {
                            "On — glass is visible on supported surfaces."
                        } else {
                            "Off — cards and navigation use solid surfaces."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                Spacer(Modifier.size(12.dp))
                Switch(
                    checked = settings.glassEffectsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdate {
                            it.copy(
                                glassEffectsEnabled = enabled,
                                glassQuality = if (enabled && it.glassQuality == GlassQuality.OFF) {
                                    GlassQuality.AUTO
                                } else {
                                    it.glassQuality
                                },
                            )
                        }
                    },
                    modifier = Modifier.semantics { contentDescription = "Glass and blur" },
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Glass style",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            ChoiceRows(
                values = GlassQuality.choices,
                selected = if (!settings.glassEffectsEnabled) GlassQuality.OFF else settings.glassQuality,
                label = GlassQuality::label,
                onSelect = { quality ->
                    onUpdate {
                        it.copy(
                            glassEffectsEnabled = quality != GlassQuality.OFF,
                            glassQuality = if (quality == GlassQuality.OFF) {
                                if (it.glassQuality == GlassQuality.OFF) GlassQuality.AUTO else it.glassQuality
                            } else {
                                quality
                            },
                        )
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    !settings.glassEffectsEnabled ->
                        "Glass is off. Turn it on to restore ${GlassQuality.label(settings.glassQuality)} without losing your selection."
                    settings.glassQuality == GlassQuality.LITE ->
                        "Old glass is active: the original translucent gradient and rim, with no real backdrop blur."
                    settings.glassQuality == GlassQuality.OFF ->
                        "Glass is off. Turn it on to restore ${GlassQuality.label(settings.glassQuality)} without losing your selection."
                    settings.glassQuality != GlassQuality.AUTO ->
                        "Using ${GlassQuality.label(settings.glassQuality)}. Your manual choice overrides Auto."
                    settings.autoQualityMeasured ->
                        "Auto resolved to ${GlassQuality.label(settings.autoResolvedQuality)} for this device."
                    else -> "Auto is measuring this device now. Currently ${GlassQuality.label(effectiveGlassQuality)}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }

        CustomizeSection(
            "Typography",
            "Space Grotesk display, Inter body and JetBrains Mono numerals. The 50%–200% scale applies across every screen.",
        ) {
            TextSizeSlider(
                scale = settings.fontScale,
                onScaleChange = { scale -> onUpdate { it.copy(fontScale = scale) } },
            )
        }

        Text(
            "More controls — tracker defaults, reminders, privacy lock and JSON data — remain in Review → Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Text(
            "Bundled locally: Space Grotesk, Inter, JetBrains Mono, Patrick Hand and Caveat (OFL); Lucide icons (ISC; Feather-derived MIT). No network or tracking.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        EvorezSettingsFooter(
            onVersionTap = {
                iconGalleryOpen = true
                Toast.makeText(context, "Icon diagnostics opened", Toast.LENGTH_SHORT).show()
            },
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EvorezSettingsFooter(onVersionTap: () -> Unit) {
    val context = LocalContext.current
    var versionTaps by rememberSaveable { mutableStateOf(0) }
    val version = remember(context) {
        runCatching {
            val manager = context.packageManager
            if (Build.VERSION.SDK_INT >= 33) {
                manager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0)).versionName
            } else {
                @Suppress("DEPRECATION")
                manager.getPackageInfo(context.packageName, 0).versionName
            }
        }.getOrNull() ?: "unknown"
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "EVOREZ LABS . BUILT TO EVOLVE",
            style = MaterialTheme.typography.labelMedium,
            color = LocalExecutingTokens.current.textSecondary,
        )
        Text(
            "Version $version",
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) {
                    versionTaps += 1
                    if (versionTaps >= 7) {
                        versionTaps = 0
                        onVersionTap()
                    }
                }
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .semantics { contentDescription = "Version $version. Tap seven times for icon diagnostics." },
            style = MaterialTheme.typography.bodySmall,
            color = LocalExecutingTokens.current.textMuted,
        )
    }
}

@Composable
private fun LivePreview(
    settings: UiSettings,
    effectiveGlassQuality: String,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(tokens.accent, CircleShape),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    "LIVE PREVIEW · ${GlassQuality.label(effectiveGlassQuality).uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Make today count.",
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = LocalDisplayFontFamily.current,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "A clear plan, consistently executed.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewStat("Aa", "type", Modifier.weight(1f))
                PreviewStat("12", "radius", Modifier.weight(1f))
                PreviewStat("4.5", "contrast", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PreviewStat(value: String, label: String, modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = modifier, contentPadding = 12.dp) {
        Column(Modifier.fillMaxWidth()) {
        Text(
            value,
            fontFamily = NumericFont,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            maxLines = 1,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            maxLines = 1,
        )
        }
    }
}

@Composable
private fun CustomizeSection(
    title: String,
    description: String,
    onTitleTap: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            modifier = if (onTitleTap == null) {
                Modifier
            } else {
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onTitleTap)
                    .padding(vertical = 10.dp)
                    .semantics { contentDescription = "$title heading. Tap seven times to open the Glass lab." }
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(12.dp))
        content()
        }
    }
}

@Composable
private fun ChoiceRows(
    values: List<String>,
    selected: String,
    label: (String) -> String,
    onSelect: (String) -> Unit,
) {
    values.chunked(2).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { value ->
                val isSelected = value == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    label = { Text(label(value), maxLines = 1) },
                    leadingIcon = if (isSelected) {
                        { Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                )
            }
            repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun TextSizeSlider(
    scale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val safeScale = scale.coerceIn(0.50f, 2.00f)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Text size",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${(safeScale * 100).roundToInt()}%",
                fontFamily = NumericFont,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.accentText,
            )
        }
        Slider(
            value = safeScale,
            onValueChange = { onScaleChange((it * 100).roundToInt() / 100f) },
            valueRange = 0.50f..2.00f,
            steps = 29,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Text size, ${(safeScale * 100).roundToInt()} percent" },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("50%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Text("100%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Text("200%", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
        }
    }
}
