package `in`.evorez.executing.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontStudioScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetFonts: () -> Unit
) {
    val colors = ExecutingTheme.colors

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Font Studio",
            subtitle = "Offline bundled typography",
            onBack = onBack,
            actions = {
                TextButton(onClick = onResetFonts) {
                    Text("Reset", color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ExecutingCard(elevated = true, accentBorder = true) {
                    Text("LIVE TYPOGRAPHY PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Less intention. More execution.", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Consistency compounds quietly. Today's targets: 20 pages, 60 min deep focus, 2.5 L water.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "0123456789 · 84% · 14d streak",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary
                    )
                }
            }

            item {
                ExecutingCard {
                    Text("Font Family", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FontChoice.entries.forEach { choice ->
                            val selected = settings.fontChoice == choice
                            val previewFamily = ExecutingFonts.resolve(choice)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accentSoft else colors.surfaceElevated)
                                    .border(1.dp, if (selected) colors.accentBorder else colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings { it.copy(fontChoice = choice) } }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = choice.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = previewFamily),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = choice.tagline,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFamily),
                                        color = colors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Text("Active", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Text("Text Size (${(settings.fontScaleMultiplier * 100).roundToInt()}%)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Slider(
                        value = settings.fontScaleMultiplier,
                        onValueChange = { v -> onUpdateSettings { it.copy(fontScaleMultiplier = v) } },
                        valueRange = 0.85f..1.25f
                    )
                    SettingsSwitchRow("Heading-Only Custom Font", settings.headingOnlyCustomFont) { v ->
                        onUpdateSettings { it.copy(headingOnlyCustomFont = v) }
                    }
                    if (settings.headingOnlyCustomFont) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Heading Style", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FontChoice.entries.forEach { c ->
                                ExecutingPillChip(
                                    label = c.label.substringBefore(" ·"),
                                    selected = settings.headingFontChoice == c,
                                    onClick = { onUpdateSettings { it.copy(headingFontChoice = c) } }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow("Notebook Handwriting in Journal", settings.notebookJournalTypography) { v ->
                        onUpdateSettings { it.copy(notebookJournalTypography = v) }
                    }
                }
            }
        }
    }
}
