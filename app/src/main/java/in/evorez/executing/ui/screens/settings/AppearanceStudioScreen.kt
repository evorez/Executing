package `in`.evorez.executing.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetAppearance: () -> Unit
) {
    val colors = ExecutingTheme.colors

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Appearance Studio",
            subtitle = "Surface palette & signature accent",
            onBack = onBack,
            actions = {
                TextButton(onClick = onResetAppearance) {
                    Text("Reset", color = colors.textSecondary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Mini Studio Preview
            item(key = "live_preview") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = 0.78f,
                            centerLabel = "78%",
                            centerSubLabel = "Live",
                            size = 86.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text("Execute the day.", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            LinearProgressIndicator(
                                progress = { 0.72f },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                color = colors.accent,
                                trackColor = colors.surfaceMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {},
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) { Text("Action", style = MaterialTheme.typography.labelMedium) }
                                ExecutingPillChip("Selected", true, {})
                            }
                        }
                    }
                }
            }

            // Base Appearances with visual mini swatches
            item(key = "base_appearances") {
                ExecutingCard {
                    Text("BASE APPEARANCE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BaseAppearance.entries.forEach { base ->
                            val selected = settings.baseAppearance == base
                            val (previewBg, previewSurface, previewText) = when (base) {
                                BaseAppearance.OBSIDIAN_AMOLED -> Triple(Color(0xFF000000), Color(0xFF13161B), Color(0xFFF4F5F7))
                                BaseAppearance.EVOREZ_DARK -> Triple(Color(0xFF0E1014), Color(0xFF1E222B), Color(0xFFF3F5F8))
                                BaseAppearance.PAPER_LEDGER -> Triple(Color(0xFFF4EFE4), Color(0xFFFFFFFF), Color(0xFF1D1B17))
                                BaseAppearance.PORCELAIN_WHITE -> Triple(Color(0xFFF5F6F8), Color(0xFFFFFFFF), Color(0xFF11141B))
                                BaseAppearance.SYSTEM -> Triple(colors.background, colors.surfaceElevated, colors.textPrimary)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                                    .background(if (selected) colors.surfaceMuted else colors.surfaceRecessed)
                                    .border(
                                        width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                        color = if (selected) colors.textPrimary else colors.borderSubtle,
                                        shape = RoundedCornerShape(ExecutingRadii.sm)
                                    )
                                    .clickable { onUpdateSettings { it.copy(baseAppearance = base) } }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(previewBg)
                                        .border(ExecutingBorders.hairline, colors.border, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(previewSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(previewText)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(base.label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(base.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Five Signature Accents
            item(key = "signature_accents") {
                ExecutingCard {
                    Text("SIGNATURE ACCENT", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = settings.accentPalette == palette
                            val swatch = Color(android.graphics.Color.parseColor(palette.hexPreview))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onUpdateSettings { it.copy(accentPalette = palette) } }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else ExecutingBorders.hairline,
                                            color = if (selected) colors.textPrimary else colors.border,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = palette.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accent Saturation", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text("${(settings.accentIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
                    }
                    Slider(
                        value = settings.accentIntensity,
                        onValueChange = { v -> onUpdateSettings { it.copy(accentIntensity = v) } },
                        valueRange = 0.65f..1.1f
                    )
                }
            }

            // Surface & Visual Toggles
            item(key = "surface_options") {
                ExecutingCard {
                    Text("LAYOUT & ATMOSPHERE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardDensity.entries.forEach { d ->
                            ExecutingPillChip(
                                label = "${d.label} Density",
                                selected = settings.cardDensity == d,
                                onClick = { onUpdateSettings { it.copy(cardDensity = d) } }
                            )
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsSwitchRow("Liquid Glass Effects", settings.glassEffectsEnabled) { v ->
                        onUpdateSettings { it.copy(glassEffectsEnabled = v) }
                    }
                    SettingsSwitchRow("Background Horizon Illustration", settings.backgroundIllustrationEnabled) { v ->
                        onUpdateSettings { it.copy(backgroundIllustrationEnabled = v) }
                    }
                }
            }
        }
    }
}
