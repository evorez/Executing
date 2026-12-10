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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.executing.app.core.AccentPresets
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.l2Glass
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont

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
            .padding(horizontal = 16.dp)
            .padding(
                top = com.executing.app.ui.components.LocalEvoChromeInsets.current.top,
                bottom = com.executing.app.ui.components.LocalEvoChromeInsets.current.bottom + 32.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Customize",
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = LocalDisplayFontFamily.current,
            color = tokens.textPrimary,
        )
        Text(
            "A calm surface, tuned to you. Changes preview immediately and stay on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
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

        CustomizeSection("Accent", "Emerald is home base. Every accent keeps readable foreground contrast.") {
            AccentGrid(
                selected = settings.accentArgb,
                onSelect = { accent -> onUpdate { it.copy(accentArgb = accent) } },
            )
        }

        CustomizeSection(
            title = "Glass",
            description = "Auto measures startup frame pacing once, then remembers the result. Tap this heading seven times for native diagnostics.",
            onTitleTap = {
                glassTaps += 1
                if (glassTaps >= 7) {
                    glassTaps = 0
                    glassLabOpen = true
                }
            },
        ) {
            ChoiceRows(
                values = GlassQuality.choices,
                selected = settings.glassQuality,
                label = GlassQuality::label,
                onSelect = { quality -> onUpdate { it.copy(glassQuality = quality) } },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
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

        CustomizeSection("Typography", "Space Grotesk display, Inter body and JetBrains Mono numerals by default.") {
            ChoiceRows(
                values = AppFontStyle.choices,
                selected = settings.fontFamily,
                label = AppFontStyle::label,
                onSelect = { font -> onUpdate { it.copy(fontFamily = font) } },
            )
            Spacer(Modifier.height(10.dp))
            ChoiceRows(
                values = AppTextSize.choices,
                selected = textSizeFor(settings.fontScale),
                label = AppTextSize::label,
                onSelect = { size -> onUpdate { it.copy(fontScale = AppTextSize.factor(size)) } },
            )
        }

        CustomizeSection("Ambient background", "Static radial glows only. Hidden animation work is avoided.") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Show ambient glow", color = tokens.textPrimary)
                    Text(
                        "Turn off for a pure, flat backdrop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted,
                    )
                }
                Switch(
                    checked = settings.ambientBackground,
                    onCheckedChange = { enabled -> onUpdate { it.copy(ambientBackground = enabled) } },
                )
            }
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
    val shape = RoundedCornerShape(tokens.radii.large)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .l2Glass(shape)
            .padding(20.dp),
    ) {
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
    Column(
        modifier = modifier
            .l1Glass(RoundedCornerShape(tokens.radii.small))
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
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

@Composable
private fun CustomizeSection(
    title: String,
    description: String,
    onTitleTap: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .l2Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(16.dp),
    ) {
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
private fun AccentGrid(
    selected: Long,
    onSelect: (Long) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    AccentPresets.all.chunked(4).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (name, argb) ->
                val isSelected = argb == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) tokens.textPrimary else tokens.hairline,
                            shape = CircleShape,
                        )
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(argb) },
                        )
                        .semantics { contentDescription = "$name accent" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            LucideIcons.Check,
                            contentDescription = null,
                            tint = if (Color(argb).luminance() > 0.18f) Color.Black else Color.White,
                        )
                    }
                }
            }
        }
    }
}

private fun textSizeFor(scale: Float): String = when {
    scale <= 0.95f -> AppTextSize.COMPACT
    scale >= 1.075f -> AppTextSize.LARGE
    else -> AppTextSize.DEFAULT
}

private fun Color.luminance(): Float {
    fun channel(value: Float): Float {
        val c = value.toDouble()
        return if (c <= 0.04045) (c / 12.92).toFloat()
        else Math.pow((c + 0.055) / 1.055, 2.4).toFloat()
    }
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}
