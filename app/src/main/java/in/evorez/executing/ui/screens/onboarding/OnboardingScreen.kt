package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EVOREZ LABS",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary
            )
            TextButton(onClick = onSkip) {
                Text("Skip", color = colors.textSecondary)
            }
        }

        MountainSunriseArt(height = 96.dp)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "EXECUTING",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary
            )
            Text(
                text = "Less intention. More execution.",
                style = MaterialTheme.typography.titleMedium,
                color = colors.accent
            )
            Text(
                text = "A calm, offline-first personal operating system for habits, planning, focus, and reflection. No account required.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        ExecutingCard {
            Text(
                text = "1. Choose Appearance",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BaseAppearance.entries.forEach { base ->
                    ExecutingPillChip(
                        label = base.label,
                        selected = selectedBase == base,
                        onClick = {
                            selectedBase = base
                            onPreviewAppearance(base, selectedAccent)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccentPalette.entries.forEach { accent ->
                    val swatchColor = Color(android.graphics.Color.parseColor(accent.hexPreview))
                    val active = selectedAccent == accent
                    Box(
                        modifier = Modifier
                            .size(if (active) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) colors.textPrimary else colors.border,
                                shape = CircleShape
                            )
                            .clickable {
                                selectedAccent = accent
                                onPreviewAppearance(selectedBase, accent)
                            }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = selectedAccent.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }

        ExecutingCard {
            Text(
                text = "2. Starting Workspace",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pick a starter discipline template or begin completely blank. You can import templates anytime later.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExecutingPillChip(
                    label = "Empty Workspace",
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = selectedTemplate!!.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Includes: ${selectedTemplate!!.habits.joinToString(", ") { it.name }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
            }
        }

        ExecutingCard {
            Text(
                text = "3. Optional First Habit",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = firstHabitName,
                onValueChange = { firstHabitName = it },
                placeholder = { Text("e.g., Read 20 pages, Train 45 min") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = {
                onComplete(selectedBase, selectedAccent, selectedTemplate, firstHabitName)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(ExecutingRadii.pill),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(
                text = "Execute the Day",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
