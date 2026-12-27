package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun FontStudioScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetFonts: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    // The slider below asserts 0.85..1.25; a stored or imported value outside it would park the
    // thumb at the end while the label printed the real number, and the first press would rewrite
    // it. Clamp where the control reads, so the thumb and the label agree.
    var fontScaleDraft by remember(settings.fontScaleMultiplier) {
        mutableFloatStateOf(settings.fontScaleMultiplier.coerceIn(0.85f, 1.25f))
    }
    var lastDetentBucket by remember(settings.fontScaleMultiplier) {
        mutableIntStateOf((settings.fontScaleMultiplier * 20f).roundToInt())
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Font Studio",
            onBack = onBack,
            actions = {
                TextButton(onClick = {
                    haptics.buttonPress()
                    onResetFonts()
                }) {
                    Text(stringResource(R.string.a11y_reset), color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "specimen") {
                val ratio = (fontScaleDraft / settings.fontScaleMultiplier.coerceAtLeast(0.5f)).coerceIn(0.75f, 1.4f)
                ExecutingCard(elevated = true) {
                    Text(stringResource(R.string.brand_philosophy),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = MaterialTheme.typography.headlineSmall.fontSize * ratio
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "0123456789 · 84% · 14d",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = MaterialTheme.typography.titleMedium.fontSize * ratio
                        ),
                        color = colors.accent
                    )
                }
            }

            item(key = "families") {
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FontChoice.entries.forEach { choice ->
                            val selected = settings.fontChoice == choice
                            val previewFamily = ExecutingFonts.resolve(choice)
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
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.copy(fontChoice = choice) }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = choice.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = previewFamily),
                                    color = colors.textPrimary
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.a11y_active), tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "text_scale") {
                ExecutingCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_size_2), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            text = "${(fontScaleDraft * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                    Slider(
                        value = fontScaleDraft,
                        onValueChange = { v ->
                            fontScaleDraft = v
                            val bucket = (v * 20f).roundToInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptics.sliderDetent()
                            }
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(fontScaleMultiplier = fontScaleDraft) }
                        },
                        valueRange = 0.85f..1.25f
                    )
                }
            }
        }
    }
}
