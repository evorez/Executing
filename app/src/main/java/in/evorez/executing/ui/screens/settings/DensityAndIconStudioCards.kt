package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.display.LauncherIconVariant
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingDensityTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun LayoutDensityStudioCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val currentTokens = remember(settings.cardDensity) {
        ExecutingDensityTokens.forDensity(settings.cardDensity)
    }

    ExecutingCard(elevated = true) {
        Text(
            text = "LAYOUT DENSITY",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Adjust card padding, row rhythm, and list spacing without shrinking tap targets.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CardDensity.entries.forEach { densityOption ->
                val selected = settings.cardDensity == densityOption
                val label = when (densityOption) {
                    CardDensity.COMPACT -> "Compact"
                    CardDensity.COMFORTABLE -> "Comfortable"
                    CardDensity.SPACIOUS -> "Spacious"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                        .background(if (selected) colors.accentSoft else colors.surfaceRecessed)
                        .border(
                            width = if (selected) 1.5.dp else ExecutingBorders.hairline,
                            color = if (selected) colors.accent else colors.borderSubtle,
                            shape = RoundedCornerShape(ExecutingRadii.sm)
                        )
                        .clickable {
                            haptics.segmentSwitch()
                            onUpdateSettings { it.copy(cardDensity = densityOption) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) colors.accent else colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live density spacing preview
        Surface(
            shape = RoundedCornerShape(ExecutingRadii.sm),
            color = colors.surfaceRecessed,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(currentTokens.cardPadding),
                verticalArrangement = Arrangement.spacedBy(currentTokens.listSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preview Card",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${currentTokens.cardPadding.value.toInt()}dp pad · ${currentTokens.listSpacing.value.toInt()}dp gap",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                Text(
                    text = "Sample task row with comfortable >=48dp touch area.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LauncherIconStudioCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val selectedVariant = LauncherIconVariant.fromKey(settings.launcherIconKey)
    val effectiveVariant = remember(settings.launcherIconKey, settings.appEdition) {
        LauncherIconManager.resolveEffectiveVariant(settings.launcherIconKey, settings.appEdition)
    }

    ExecutingCard(elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "APP LAUNCHER ICON",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (selectedVariant == LauncherIconVariant.MATCH_EDITION) {
                        "Match Edition -> ${effectiveVariant.label}"
                    } else {
                        selectedVariant.label
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            if (selectedVariant != LauncherIconVariant.ORIGINAL) {
                TextButton(
                    onClick = {
                        haptics.buttonPress()
                        LauncherIconManager.applyIconVariant(
                            context,
                            LauncherIconVariant.ORIGINAL.key,
                            settings.appEdition
                        )
                        onUpdateSettings { it.copy(launcherIconKey = LauncherIconVariant.ORIGINAL.key) }
                    }
                ) {
                    Text("Reset", color = colors.accent)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 5
        ) {
            LauncherIconVariant.entries.forEach { variant ->
                val isSelected = selectedVariant == variant
                val displayColors = if (variant == LauncherIconVariant.MATCH_EDITION) {
                    LauncherIconManager.resolveEffectiveVariant(variant.key, settings.appEdition)
                } else {
                    variant
                }

                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                        .clickable {
                            haptics.segmentSwitch()
                            LauncherIconManager.applyIconVariant(context, variant.key, settings.appEdition)
                            onUpdateSettings { it.copy(launcherIconKey = variant.key) }
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(displayColors.bgHex))
                            .border(
                                width = if (isSelected) 2.2.dp else 1.dp,
                                color = if (isSelected) colors.accent else colors.borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ExecutingEMonogramCanvas(
                            tint = Color(displayColors.fgHex),
                            modifier = Modifier.size(30.dp)
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.a11y_selected),
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = variant.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) colors.accent else colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(
            text = "Android launchers may take a few seconds to refresh cached home-screen icons.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun ExecutingEMonogramCanvas(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            // Top bar: M9.2,6.5 L16.2,6.5 L14.8,9.0 L7.8,9.0 Z
            moveTo(9.2f * sx, 6.5f * sy)
            lineTo(16.2f * sx, 6.5f * sy)
            lineTo(14.8f * sx, 9.0f * sy)
            lineTo(7.8f * sx, 9.0f * sy)
            close()
            // Middle bar: M7.2,10.8 L13.2,10.8 L11.8,13.2 L5.8,13.2 Z
            moveTo(7.2f * sx, 10.8f * sy)
            lineTo(13.2f * sx, 10.8f * sy)
            lineTo(11.8f * sx, 13.2f * sy)
            lineTo(5.8f * sx, 13.2f * sy)
            close()
            // Bottom spine & flourish: M4.8,15.0 L13.0,15.0 L19.8,6.2 L14.5,17.5 L3.5,17.5 Z
            moveTo(4.8f * sx, 15.0f * sy)
            lineTo(13.0f * sx, 15.0f * sy)
            lineTo(19.8f * sx, 6.2f * sy)
            lineTo(14.5f * sx, 17.5f * sy)
            lineTo(3.5f * sx, 17.5f * sy)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
