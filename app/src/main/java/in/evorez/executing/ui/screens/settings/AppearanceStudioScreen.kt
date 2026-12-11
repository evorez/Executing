package `in`.evorez.executing.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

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
            subtitle = "Surface & accent palette",
            onBack = onBack,
            actions = {
                TextButton(onClick = onResetAppearance) {
                    Text("Reset", color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Mini Studio Preview (Action & Selected pills unified identically)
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text("Execute the day.", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            LinearProgressIndicator(
                                progress = { 0.72f },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                color = colors.accent,
                                trackColor = colors.surfaceMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Both Action and Selected pills share identical unified pill styling
                                UnifiedPreviewPill("Action", colors.accent, colors.onAccent)
                                UnifiedPreviewPill("Selected", colors.accent, colors.onAccent)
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
                            val (previewBg, previewSurface, previewDot) = when (base) {
                                BaseAppearance.OBSIDIAN_AMOLED -> Triple(Color(0xFF000000), Color(0xFF13161C), colors.accent)
                                BaseAppearance.EVOREZ_DARK -> Triple(Color(0xFF0E1015), Color(0xFF1E232D), colors.accent)
                                BaseAppearance.PAPER_LEDGER -> Triple(Color(0xFFF4EFE4), Color(0xFFFFFFFF), colors.accent)
                                BaseAppearance.PORCELAIN_WHITE -> Triple(Color(0xFFF5F6F8), Color(0xFFFFFFFF), colors.accent)
                                BaseAppearance.SYSTEM -> Triple(colors.background, colors.surfaceElevated, colors.accent)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                                    .background(if (selected) colors.surfaceMuted else colors.surfaceRecessed)
                                    .border(
                                        width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                        color = if (selected) colors.accent else colors.borderSubtle,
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
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(previewDot)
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

            // Five Signature Vivid Accents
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
                            val checkTint = if (palette == AccentPalette.GOLDEN) Color(0xFF1F1600) else Color.White
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings { it.copy(accentPalette = palette) } }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatch.copy(alpha = if (selected) 0.22f else 0f))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 0.75.dp,
                                                color = if (selected) colors.textPrimary else swatch.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = palette.label, tint = checkTint, modifier = Modifier.size(17.dp))
                                        }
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
                        Text("Accent Vibrancy", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text("${(settings.accentIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.textPrimary)
                    }
                    Slider(
                        value = settings.accentIntensity,
                        onValueChange = { v -> onUpdateSettings { it.copy(accentIntensity = v) } },
                        valueRange = 0.65f..1.1f
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedPreviewPill(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
