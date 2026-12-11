package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.MountainSunriseArt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    currentBase: BaseAppearance,
    currentAccent: AccentPalette,
    onPreviewAppearance: (BaseAppearance, AccentPalette) -> Unit,
    onComplete: (BaseAppearance, AccentPalette, StarterTemplate?, String?) -> Unit,
    onSkip: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var selectedBase by remember { mutableStateOf(currentBase) }
    var selectedAccent by remember { mutableStateOf(currentAccent) }
    var selectedTemplate by remember { mutableStateOf<StarterTemplate?>(BuiltInTemplates.ALL.first()) }
    var firstHabitName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
                Text(
                    text = "EVOREZ LABS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = colors.textTertiary
                )
            }
            TextButton(onClick = onSkip) {
                Text("Skip", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MountainSunriseArt(height = 96.dp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "EXECUTING",
                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = (-0.6).sp),
                color = colors.textPrimary
            )
            Text(
                text = "Less intention. More execution.",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary
            )
            Text(
                text = "An offline-first discipline operating system for daily habits, structured time blocks, deep focus, and quiet reflection.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary
            )
        }

        ExecutingCard(elevated = true) {
            Text(
                text = "01 · SURFACE & ACCENT",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BaseAppearance.entries.forEach { base ->
                    val isSel = selectedBase == base
                    val swatchBg = when (base) {
                        BaseAppearance.OBSIDIAN_AMOLED -> Color(0xFF000000)
                        BaseAppearance.EVOREZ_DARK -> Color(0xFF131720)
                        BaseAppearance.PAPER_LEDGER -> Color(0xFFF4EFE4)
                        BaseAppearance.PORCELAIN_WHITE -> Color(0xFFFFFFFF)
                        BaseAppearance.SYSTEM -> colors.surfaceElevated
                    }
                    val swatchDot = when (base) {
                        BaseAppearance.OBSIDIAN_AMOLED, BaseAppearance.EVOREZ_DARK -> Color(0xFFF3F5F8)
                        BaseAppearance.PAPER_LEDGER, BaseAppearance.PORCELAIN_WHITE -> Color(0xFF1D1B17)
                        BaseAppearance.SYSTEM -> colors.accent
                    }
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.sm))
                            .background(if (isSel) colors.surfaceMuted else colors.surface)
                            .border(
                                width = if (isSel) ExecutingBorders.focused else ExecutingBorders.hairline,
                                color = if (isSel) colors.textPrimary else colors.borderSubtle,
                                shape = RoundedCornerShape(ExecutingRadii.sm)
                            )
                            .clickable {
                                selectedBase = base
                                onPreviewAppearance(base, selectedAccent)
                            }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(swatchBg)
                                .border(ExecutingBorders.hairline, colors.border, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(swatchDot)
                            )
                        }
                        Text(
                            text = base.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ExecutingHairlineDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPalette.entries.forEach { accent ->
                        val swatchColor = Color(android.graphics.Color.parseColor(accent.hexPreview))
                        val active = selectedAccent == accent
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (active) 2.dp else 0.75.dp,
                                    color = if (active) colors.textPrimary else colors.border,
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedAccent = accent
                                    onPreviewAppearance(selectedBase, accent)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = accent.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = selectedAccent.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }

        ExecutingCard {
            Text(
                text = "02 · STARTER BLUEPRINT",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Begin with a structured discipline pack or an empty slate.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExecutingPillChip(
                    label = "Blank Slate",
                    selected = selectedTemplate == null,
                    onClick = { selectedTemplate = null }
                )
                BuiltInTemplates.ALL.take(5).forEach { tpl ->
                    ExecutingPillChip(
                        label = tpl.name,
                        selected = selectedTemplate?.id == tpl.id,
                        onClick = { selectedTemplate = tpl }
                    )
                }
            }
            if (selectedTemplate != null) {
                Spacer(modifier = Modifier.height(12.dp))
                ExecutingHairlineDivider()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = selectedTemplate!!.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = selectedTemplate!!.habits.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }

        ExecutingCard {
            Text(
                text = "03 · OPTIONAL FIRST HABIT",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = firstHabitName,
                onValueChange = { firstHabitName = it },
                placeholder = { Text("e.g., Read 20 pages, Train 45 min") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                modifier = Modifier.fillMaxWidth(),
                colors = executingTextFieldColors()
            )
        }

        Button(
            onClick = {
                onComplete(selectedBase, selectedAccent, selectedTemplate, firstHabitName)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(ExecutingRadii.pill),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.textPrimary,
                contentColor = colors.background
            )
        ) {
            Text(
                text = "Enter EXECUTING",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
