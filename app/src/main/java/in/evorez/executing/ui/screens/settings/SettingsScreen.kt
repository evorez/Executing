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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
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
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Studio, 1 = Execution, 2 = System

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Settings",
            subtitle = "EVOREZ OS",
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(ExecutingRadii.pill))
                .background(colors.surface)
                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Studio", "Execution", "System").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(if (active) colors.accent else colors.surface)
                        .clickable {
                            haptics.segmentSwitch()
                            selectedTab = idx
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) colors.onAccent else colors.textSecondary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item(key = "profile_snapshot") {
                        ExecutingCard(elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ACTIVE THEME", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${settings.baseAppearance.label} · ${settings.accentPalette.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${settings.fontChoice.label} · ${(settings.fontScaleMultiplier * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                        .border(ExecutingBorders.standard, colors.textPrimary.copy(alpha = 0.25f), CircleShape)
                                )
                            }
                        }
                    }

                    item(key = "studio_nav") {
                        ExecutingCard(customPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                            SettingsNavRow(
                                icon = Icons.Outlined.Palette,
                                title = "Appearance Studio",
                                subtitle = "${settings.baseAppearance.label} · ${settings.accentPalette.label}",
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenAppearance()
                                }
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.FontDownload,
                                title = "Font Studio",
                                subtitle = settings.fontChoice.label,
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenFontStudio()
                                }
                            )
                        }
                    }

                    item(key = "nav_and_effects") {
                        ExecutingCard {
                            Text("NAVIGATION & EFFECTS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Spacer(modifier = Modifier.height(6.dp))
                            SettingsSwitchRow("Show Tab Labels", settings.showNavLabels) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showNavLabels = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Auto-hide navigation on scroll",
                                checked = settings.autoHideNavOnScroll,
                                subtitle = "Hide bar on scroll down; reveal on scroll up"
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(autoHideNavOnScroll = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow("Show Home Greetings", settings.showGreetings) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showGreetings = v) }
                            }
                        }
                    }

                    item(key = "performance_and_haptics") {
                        ExecutingCard {
                            Text("PERFORMANCE & HAPTICS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Haptic Feedback", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .background(colors.surfaceRecessed)
                                    .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HapticIntensity.entries.forEach { level ->
                                    val active = settings.hapticIntensity == level
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                                            .background(if (active) colors.accent else colors.surfaceRecessed)
                                            .clickable {
                                                onUpdateSettings {
                                                    it.copy(
                                                        hapticIntensity = level,
                                                        hapticsEnabled = level != HapticIntensity.OFF
                                                    )
                                                }
                                                if (level != HapticIntensity.OFF) {
                                                    haptics.segmentSwitch()
                                                }
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = level.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) colors.onAccent else colors.textSecondary
                                        )
                                    }
                                }
                            }
                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                            SettingsSwitchRow(
                                title = "High Refresh Rate (Adaptive)",
                                checked = settings.highRefreshRatePreferred,
                                subtitle = "Prefer 90/120Hz when supported; respects battery policy"
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(highRefreshRatePreferred = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow("Reduced Motion", settings.reducedMotion) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(reducedMotion = v) }
                            }
                        }
                    }
                }

                1 -> {
                    item(key = "execution_settings") {
                        var pomoDraft by remember(settings.defaultPomodoroWorkMin) {
                            mutableFloatStateOf(settings.defaultPomodoroWorkMin.toFloat())
                        }
                        ExecutingCard {
                            SettingsSwitchRow("Discipline Mode", settings.disciplineModeEnabled) { v ->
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
                            SettingsSwitchRow("Focus Completion Sound", settings.focusSoundEnabled) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(focusSoundEnabled = v) }
                            }
                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))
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

                else -> {
                    item(key = "system_group") {
                        ExecutingCard(customPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                            SettingsNavRow(
                                icon = Icons.Outlined.Notifications,
                                title = "Notifications & Reminders",
                                subtitle = if (settings.notificationsEnabled) "Active" else "Off",
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenNotifications()
                                }
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.Lock,
                                title = "Privacy & Security",
                                subtitle = if (settings.appLockEnabled) "App Lock enabled" else "Offline-only · Zero telemetry",
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenPrivacySecurity()
                                }
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.Backup,
                                title = "Backup, Restore & Export",
                                subtitle = "Verified JSON & CSV export",
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenBackupRestore()
                                }
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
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
}

@Composable
private fun SliderRowHeader(title: String, value: String) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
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
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
