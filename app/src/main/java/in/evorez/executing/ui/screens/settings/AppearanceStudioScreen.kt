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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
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
            subtitle = "Independent base theme & accent",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Interactive Preview
            item {
                ExecutingCard(elevated = true, accentBorder = true) {
                    Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Execute the day.", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Every surface, progress indicator, and glass lens adapts instantaneously.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { 0.72f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                        color = colors.accent,
                        trackColor = colors.surfaceMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {},
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) { Text("Primary") }
                        ExecutingPillChip("Completed", true, {})
                    }
                }
            }

            // Base Appearances
            item {
                ExecutingCard {
                    Text("Base Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BaseAppearance.entries.forEach { base ->
                            val selected = settings.baseAppearance == base
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accentSoft else colors.surfaceElevated)
                                    .border(1.dp, if (selected) colors.accentBorder else colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings { it.copy(baseAppearance = base) } }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(base.label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(base.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (selected) {
                                    Text("Active", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }

            // Five Signature Accents
            item {
                ExecutingCard {
                    Text("Signature Accent", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) colors.textPrimary else colors.border,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.accent else colors.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Accent Intensity (${(settings.accentIntensity * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Slider(
                        value = settings.accentIntensity,
                        onValueChange = { v -> onUpdateSettings { it.copy(accentIntensity = v) } },
                        valueRange = 0.65f..1.1f
                    )
                }
            }

            // Surface & Visual Toggles
            item {
                ExecutingCard {
                    Text("Layout & Visual Options", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardDensity.entries.forEach { d ->
                            ExecutingPillChip(
                                label = "${d.label} Cards",
                                selected = settings.cardDensity == d,
                                onClick = { onUpdateSettings { it.copy(cardDensity = d) } }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow("Glass Effects", settings.glassEffectsEnabled) { v ->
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
