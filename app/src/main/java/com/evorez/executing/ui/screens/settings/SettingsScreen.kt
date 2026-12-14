package com.evorez.executing.ui.screens.settings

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.HapticIntensity
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.pressScale
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTemplates: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current
    val modeLabel = if (resolved.isDark) "Dark" else "Light"
    val appearanceSummary = buildString {
        append(resolved.edition.label)
        append(" · ")
        append(modeLabel)
        if (resolved.liteMode) append(" · Lite")
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Settings",
            subtitle = "EVOREZ OS",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "profile_snapshot") {
                ExecutingCard(elevated = true, customPadding = PaddingValues(13.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.appEdition == AppEdition.CLASSIC) {
                                    "$appearanceSummary · ${settings.accentPalette.label}"
                                } else {
                                    "$appearanceSummary · Signature Palette"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${settings.fontChoice.label} · ${(settings.fontScaleMultiplier * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .border(ExecutingBorders.standard, colors.textPrimary.copy(alpha = 0.25f), CircleShape)
                        )
                    }
                }
            }

            item(key = "appearance_and_interface") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader("APPEARANCE & INTERFACE")
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Palette,
                            title = "Appearance",
                            value = appearanceSummary,
                            onClick = {
                                haptics.buttonPress()
                                onOpenAppearance()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 34.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.FontDownload,
                            title = "Fonts",
                            value = settings.fontChoice.label,
                            onClick = {
                                haptics.buttonPress()
                                onOpenFontStudio()
                            }
                        )
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Lite Mode",
                            checked = settings.liteMode
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(liteMode = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Tab Labels",
                            checked = settings.showNavLabels
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(showNavLabels = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Auto-hide Bar on Scroll",
                            checked = settings.autoHideNavOnScroll
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(autoHideNavOnScroll = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Home Mini Pet",
                            checked = settings.showHomeMiniPet
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(showHomeMiniPet = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Home Greetings",
                            checked = settings.showGreetings
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(showGreetings = v) }
                        }
                    }
                }
            }

            item(key = "execution_and_focus") {
                var pomoDraft by remember(settings.defaultPomodoroWorkMin) {
                    mutableFloatStateOf(settings.defaultPomodoroWorkMin.toFloat())
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader("EXECUTION & FOCUS")
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsSwitchRow(
                            title = "Discipline Mode",
                            checked = settings.disciplineModeEnabled
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(disciplineModeEnabled = v) }
                        }
                        ExecutingHairlineDivider()
                        SliderRowHeader("Focus Block", "${pomoDraft.roundToInt()} min")
                        Slider(
                            value = pomoDraft,
                            onValueChange = { v ->
                                if (v.roundToInt() != pomoDraft.roundToInt()) {
                                    haptics.sliderDetent()
                                }
                                pomoDraft = v
                            },
                            onValueChangeFinished = {
                                onUpdateSettings { it.copy(defaultPomodoroWorkMin = pomoDraft.roundToInt()) }
                            },
                            valueRange = 15f..60f,
                            steps = 8,
                            modifier = Modifier.height(34.dp)
                        )
                        ExecutingHairlineDivider()
                        SettingsNavRow(
                            icon = Icons.Outlined.ViewModule,
                            title = "Templates",
                            value = "Manage",
                            onClick = {
                                haptics.buttonPress()
                                onOpenTemplates()
                            }
                        )
                    }
                }
            }

            item(key = "feedback_group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader("FEEDBACK")
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
                        SettingsSwitchRow(
                            title = "Sound Effects",
                            checked = settings.focusSoundEnabled
                        ) { v ->
                            if (v) haptics.updateConfig(settings.hapticsEnabled, if (settings.hapticsEnabled) HapticIntensity.STANDARD else HapticIntensity.OFF, true)
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(focusSoundEnabled = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Haptics",
                            checked = settings.hapticsEnabled
                        ) { enabled ->
                            onUpdateSettings {
                                it.copy(
                                    hapticsEnabled = enabled,
                                    hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                )
                            }
                            if (enabled) {
                                haptics.updateConfig(true, HapticIntensity.STANDARD)
                                haptics.buttonPress()
                            }
                        }
                    }
                }
            }

            item(key = "system_and_data") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader("SYSTEM & DATA")
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications",
                            value = if (settings.notificationsEnabled) "On" else "Off",
                            onClick = {
                                haptics.buttonPress()
                                onOpenNotifications()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 34.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Lock,
                            title = "Privacy & Security",
                            value = if (settings.appLockEnabled) "Locked" else "Local",
                            onClick = {
                                haptics.buttonPress()
                                onOpenPrivacySecurity()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 34.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Backup,
                            title = "Backup & Export",
                            value = "JSON · CSV",
                            onClick = {
                                haptics.buttonPress()
                                onOpenBackupRestore()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 34.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Info,
                            title = "About",
                            value = "EVOREZ",
                            onClick = {
                                haptics.buttonPress()
                                onOpenAbout()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = ExecutingTheme.colors
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.85.sp
        ),
        color = colors.textSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SliderRowHeader(title: String, value: String) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = colors.accent
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, targetScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = if (subtitle.isNullOrBlank()) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = if (subtitle.isNullOrBlank()) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceRecessed,
                uncheckedBorderColor = colors.border
            )
        )
    }
}
