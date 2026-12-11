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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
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
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Studio, 1 = Focus & Tasks, 2 = System

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Settings",
            subtitle = "EVOREZ OS",
            onBack = onBack
        )

        // Clean Segmented Tabs inside Settings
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
                        .clickable { selectedTab = idx }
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
                                onClick = onOpenAppearance
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.FontDownload,
                                title = "Font Studio",
                                subtitle = settings.fontChoice.label,
                                onClick = onOpenFontStudio
                            )
                        }
                    }

                    item(key = "feel_toggles") {
                        ExecutingCard {
                            SettingsSwitchRow("Show Tab Labels", settings.showNavLabels) { v ->
                                onUpdateSettings { it.copy(showNavLabels = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow("Show Home Greetings", settings.showGreetings) { v ->
                                onUpdateSettings { it.copy(showGreetings = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow("Haptic Feedback", settings.hapticsEnabled) { v ->
                                onUpdateSettings { it.copy(hapticsEnabled = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow("Reduced Motion", settings.reducedMotion) { v ->
                                onUpdateSettings { it.copy(reducedMotion = v) }
                            }
                        }
                    }
                }

                1 -> {
                    item(key = "execution_settings") {
                        ExecutingCard {
                            SettingsSwitchRow("Discipline Mode", settings.disciplineModeEnabled) { v ->
                                onUpdateSettings { it.copy(disciplineModeEnabled = v) }
                            }
                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                            SliderRowHeader("Pomodoro Focus Block", "${settings.defaultPomodoroWorkMin} min")
                            Slider(
                                value = settings.defaultPomodoroWorkMin.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(defaultPomodoroWorkMin = v.roundToInt()) } },
                                valueRange = 15f..60f,
                                steps = 8
                            )
                            SettingsSwitchRow("Focus Completion Sound", settings.focusSoundEnabled) { v ->
                                onUpdateSettings { it.copy(focusSoundEnabled = v) }
                            }
                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))
                            SettingsNavRow(
                                icon = Icons.Outlined.ViewModule,
                                title = "Starter & Custom Templates",
                                subtitle = "Manage task & planner blueprints",
                                onClick = onOpenTemplates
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
                                onClick = onOpenNotifications
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.Lock,
                                title = "Privacy & Security",
                                subtitle = if (settings.appLockEnabled) "App Lock enabled" else "Offline-only · Zero telemetry",
                                onClick = onOpenPrivacySecurity
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.Backup,
                                title = "Backup, Restore & Export",
                                subtitle = "Verified JSON & CSV export",
                                onClick = onOpenBackupRestore
                            )
                            ExecutingHairlineDivider(indentStart = 46.dp)
                            SettingsNavRow(
                                icon = Icons.Outlined.Info,
                                title = "About",
                                subtitle = "EVOREZ",
                                onClick = onOpenAbout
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
            .clip(RoundedCornerShape(ExecutingRadii.sm))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textTertiary)
    }
}

@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ExecutingTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
