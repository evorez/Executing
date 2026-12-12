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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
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
    val haptics = LocalExecutingHaptics.current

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
                top = 12.dp,
                bottom = ExecutingSpacing.navClearance
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "profile_snapshot") {
                ExecutingCard(elevated = true, customPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE THEME",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${settings.baseAppearance.label} · ${settings.accentPalette.label}",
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
                                .size(34.dp)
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
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Palette,
                            title = "Appearance Studio",
                            subtitle = "${settings.baseAppearance.label} · ${settings.accentPalette.label}",
                            onClick = {
                                haptics.buttonPress()
                                onOpenAppearance()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 36.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.FontDownload,
                            title = "Font Studio",
                            subtitle = settings.fontChoice.label,
                            onClick = {
                                haptics.buttonPress()
                                onOpenFontStudio()
                            }
                        )
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Show Tab Labels",
                            checked = settings.showNavLabels,
                            subtitle = "Display text labels inside the bottom navigation bar"
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(showNavLabels = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Auto-hide Navigation on Scroll",
                            checked = settings.autoHideNavOnScroll,
                            subtitle = "Hide bar when scrolling down; reveal on scroll up"
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(autoHideNavOnScroll = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Show Home Greetings",
                            checked = settings.showGreetings,
                            subtitle = "Display daily greeting and date header on Home"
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
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                        SettingsSwitchRow(
                            title = "Discipline Mode",
                            checked = settings.disciplineModeEnabled,
                            subtitle = "Emphasize overdue and daily execution accountability"
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(disciplineModeEnabled = v) }
                        }
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SliderRowHeader("Pomodoro Focus Block", "${pomoDraft.roundToInt()} min")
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
                            steps = 8
                        )
                        ExecutingHairlineDivider()
                        SettingsSwitchRow(
                            title = "Focus Completion Sound",
                            checked = settings.focusSoundEnabled,
                            subtitle = "Play an audio chime when a focus session finishes"
                        ) { v ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(focusSoundEnabled = v) }
                        }
                        ExecutingHairlineDivider()
                        SettingsNavRow(
                            icon = Icons.Outlined.ViewModule,
                            title = "Starter & Custom Templates",
                            subtitle = "Manage task & planner blueprints",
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
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsSwitchRow(
                            title = "Haptic Feedback",
                            checked = settings.hapticsEnabled,
                            subtitle = "Tactile response on completions, switches, and navigation"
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
                    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications & Reminders",
                            subtitle = if (settings.notificationsEnabled) "Active" else "Off",
                            onClick = {
                                haptics.buttonPress()
                                onOpenNotifications()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 36.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Lock,
                            title = "Privacy & Security",
                            subtitle = if (settings.appLockEnabled) "App Lock enabled" else "Offline-only · Zero telemetry",
                            onClick = {
                                haptics.buttonPress()
                                onOpenPrivacySecurity()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 36.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Backup,
                            title = "Backup, Restore & Export",
                            subtitle = "Verified JSON & CSV export",
                            onClick = {
                                haptics.buttonPress()
                                onOpenBackupRestore()
                            }
                        )
                        ExecutingHairlineDivider(indentStart = 36.dp)
                        SettingsNavRow(
                            icon = Icons.Outlined.Info,
                            title = "About",
                            subtitle = "EVOREZ",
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
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SliderRowHeader(title: String, value: String) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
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
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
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
