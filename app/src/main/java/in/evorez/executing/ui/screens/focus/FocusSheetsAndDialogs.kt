package `in`.evorez.executing.ui.screens.focus

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCapabilityStatus
import `in`.evorez.executing.domain.model.FocusCompletionSummary
import `in`.evorez.executing.domain.model.FocusInstalledAppInfo
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusAmbientAudioEngine
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.permissions.VisualPermissionKind
import `in`.evorez.executing.ui.components.permissions.VisualPermissionPrimerSheet
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusOnboardingSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onCompleteOnboarding: () -> Unit,
    onRequestTile: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = ExecutingTheme.colors
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val caps = remember(refreshTick, settings.focusShortFormGuardEnabled, settings.focusProtectionEnabled, settings.focusAccessibilityGuardEnabled) {
        FocusCapabilities.snapshot(context, settings.focusShortFormGuardEnabled, settings)
    }
    var pendingPrimerKind by remember { mutableStateOf<VisualPermissionKind?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Focus & Wellbeing Setup",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                FocusProtectionReadinessBadge(readiness = caps.protectionReadiness)
            }
            Text(
                text = "Every permission is optional. Executing works offline and never reads passwords, messages, or personal journals.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            PermissionOnboardingCard(
                icon = Icons.Outlined.Apps,
                title = "Usage Access (Insights & Reminders)",
                description = "Reads local app usage for daily limits and reminder-only prompts. Usage Access alone does not suspend apps natively.",
                granted = caps.hasUsageStatsPermission,
                actionLabel = if (caps.hasUsageStatsPermission) "Granted" else "Open Usage Access",
                onAction = {
                    if (caps.hasUsageStatsPermission) {
                        FocusCapabilities.openUsageAccessSettings(context)
                        refreshTick++
                    } else {
                        pendingPrimerKind = VisualPermissionKind.USAGE_ACCESS
                    }
                }
            )

            PermissionOnboardingCard(
                icon = Icons.Outlined.AccessibilityNew,
                title = "Optional Accessibility Guard",
                description = if (caps.supportsAccessibility) {
                    "Enables instant blocking & experimental short-form feed guard. Zero keystroke or message logging."
                } else {
                    "Accessibility protection is unavailable on this device configuration."
                },
                granted = caps.isAccessibilityServiceEnabled,
                actionLabel = when {
                    !caps.supportsAccessibility -> "Unsupported"
                    caps.isAccessibilityServiceEnabled -> "Active"
                    else -> "Configure"
                },
                enabled = caps.supportsAccessibility,
                onAction = {
                    if (caps.isAccessibilityServiceEnabled) {
                        FocusCapabilities.openAccessibilitySettings(context)
                        refreshTick++
                    } else {
                        pendingPrimerKind = VisualPermissionKind.ACCESSIBILITY_GUARD
                    }
                }
            )

            PermissionOnboardingCard(
                icon = Icons.Outlined.Notifications,
                title = "Focus Timer Notifications",
                description = "Shows live countdown chronometer with Pause / +5m / End controls on your lockscreen.",
                granted = caps.hasNotificationPermission,
                actionLabel = if (caps.hasNotificationPermission) "Granted" else "Notification Settings",
                onAction = {
                    if (caps.hasNotificationPermission) {
                        runCatching {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                        refreshTick++
                    } else {
                        pendingPrimerKind = VisualPermissionKind.NOTIFICATIONS
                    }
                }
            )

            PermissionOnboardingCard(
                icon = Icons.Outlined.TouchApp,
                title = "Quick Settings Tile",
                description = if (caps.supportsQuickSettingsTile) {
                    "Add EXECUTING FOCUS to Android Quick Settings to start or pause from anywhere."
                } else {
                    "Quick Settings Tile is not supported on this device."
                },
                granted = false,
                actionLabel = if (caps.supportsQuickSettingsTile) "Add Tile" else "Unsupported",
                enabled = caps.supportsQuickSettingsTile,
                onAction = onRequestTile
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onCompleteOnboarding()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Skip for now")
                }
                Button(
                    onClick = {
                        onCompleteOnboarding()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Done")
                }
            }
        }
    }

    pendingPrimerKind?.let { kind ->
        VisualPermissionPrimerSheet(
            kind = kind,
            onConfirmContinue = {
                pendingPrimerKind = null
                when (kind) {
                    VisualPermissionKind.USAGE_ACCESS -> FocusCapabilities.openUsageAccessSettings(context)
                    VisualPermissionKind.ACCESSIBILITY_GUARD -> FocusCapabilities.openAccessibilitySettings(context)
                    VisualPermissionKind.NOTIFICATIONS -> {
                        runCatching {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    }
                    else -> Unit
                }
                refreshTick++
            },
            onDecline = { pendingPrimerKind = null }
        )
    }
}

@Composable
private fun PermissionOnboardingCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    enabled: Boolean = true,
    onAction: () -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (granted) colors.success else colors.accent)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            OutlinedButton(
                onClick = onAction,
                enabled = enabled,
                shape = RoundedCornerShape(ExecutingRadii.pill)
            ) {
                Text(actionLabel, color = if (granted) colors.success else if (enabled) colors.accent else colors.textTertiary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusProfileEditorSheet(
    initial: FocusProfile?,
    isDefaultProfile: Boolean = false,
    onSetDefaultProfile: ((String) -> Unit)? = null,
    onSave: (FocusProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var mode by remember { mutableStateOf(initial?.mode ?: FocusModeType.POMODORO) }
    var durationMin by remember { mutableIntStateOf(initial?.durationMinutes ?: 25) }
    var shortBreakMin by remember { mutableIntStateOf(initial?.shortBreakMinutes ?: 5) }
    var longBreakMin by remember { mutableIntStateOf(initial?.longBreakMinutes ?: 15) }
    var cycles by remember { mutableIntStateOf(initial?.cyclesBeforeLongBreak ?: 4) }
    var autoBreaks by remember { mutableStateOf(initial?.autoStartBreaks ?: true) }
    var autoNext by remember { mutableStateOf(initial?.autoStartNextSession ?: false) }
    var blockerMode by remember { mutableStateOf(initial?.blockerMode ?: FocusBlockerMode.BALANCED) }
    var shortFormGuard by remember { mutableStateOf(initial?.shortFormGuardEnabled ?: false) }
    var ambientSound by remember { mutableStateOf(initial?.ambientSound ?: FocusAmbientSound.NONE) }
    var ambientVolume by remember { mutableFloatStateOf(initial?.ambientVolume ?: 0.45f) }
    var markAsDefault by remember(isDefaultProfile) { mutableStateOf(isDefaultProfile) }
    val selectedPackages = remember {
        mutableStateListOf<String>().apply { addAll(initial?.blockedPackages.orEmpty()) }
    }
    val intentionalPackages = remember {
        mutableStateListOf<String>().apply { addAll(initial?.intentionalOpeningPackages.orEmpty()) }
    }
    var appSearch by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<FocusInstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        installedApps = FocusCapabilities.queryLaunchableApps(context)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Focus Profile" else "Edit ${initial.name}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile Name") },
                singleLine = true,
                enabled = initial?.isBuiltIn != true,
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Timer Mode", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusModeType.entries.forEach { m ->
                    ExecutingPillChip(
                        label = m.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = mode == m,
                        onClick = { mode = m }
                    )
                }
            }

            if (mode != FocusModeType.STOPWATCH) {
                Text("Focus Duration: ${durationMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                Slider(
                    value = durationMin.toFloat(),
                    onValueChange = { durationMin = it.roundToInt().coerceIn(5, 180) },
                    valueRange = 5f..120f
                )
            }

            if (mode == FocusModeType.POMODORO) {
                Text("Short Break: ${shortBreakMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(value = shortBreakMin.toFloat(), onValueChange = { shortBreakMin = it.roundToInt().coerceIn(1, 30) }, valueRange = 1f..30f)
                Text("Long Break: ${longBreakMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(value = longBreakMin.toFloat(), onValueChange = { longBreakMin = it.roundToInt().coerceIn(5, 60) }, valueRange = 5f..60f)
                Text("Cycles Before Long Break: $cycles", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(value = cycles.toFloat(), onValueChange = { cycles = it.roundToInt().coerceIn(2, 6) }, valueRange = 2f..6f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-start breaks", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = autoBreaks, onCheckedChange = { autoBreaks = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-start next work block", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = autoNext, onCheckedChange = { autoNext = it })
                }
            }

            if (onSetDefaultProfile != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Default Profile (Tile & Quick Start)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text("Used when starting Focus from the Android Quick Settings Tile.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Switch(checked = markAsDefault, onCheckedChange = { markAsDefault = it })
                }
            }

            Text("Distraction Protection", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusBlockerMode.entries.forEach { bm ->
                    ExecutingPillChip(
                        label = bm.label,
                        selected = blockerMode == bm,
                        onClick = { blockerMode = bm }
                    )
                }
            }
            Text(blockerMode.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Short-Form Feed Guard (Experimental)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("Selective Reels/Shorts detection via optional Accessibility Guard.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Switch(checked = shortFormGuard, onCheckedChange = { shortFormGuard = it })
            }

            Text("Ambient Sound", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusAmbientSound.entries.forEach { snd ->
                    ExecutingPillChip(
                        label = snd.label,
                        selected = ambientSound == snd,
                        onClick = { ambientSound = snd }
                    )
                }
            }
            if (ambientSound != FocusAmbientSound.NONE) {
                Text("Ambient Volume: ${(ambientVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(
                    value = ambientVolume,
                    onValueChange = { ambientVolume = it.coerceIn(0f, 1f) },
                    valueRange = 0f..1f
                )
            }

            Text(
                text = "Blocked Apps (${selectedPackages.size}) & Intentional Opening (${intentionalPackages.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            OutlinedTextField(
                value = appSearch,
                onValueChange = { appSearch = it },
                label = { Text("Search installed apps") },
                singleLine = true,
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            val filteredApps = remember(installedApps, appSearch) {
                val q = appSearch.trim().lowercase()
                if (q.isEmpty()) installedApps.take(40)
                else installedApps.filter { it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(40)
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    val isIntentional = app.packageName in intentionalPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) {
                                    selectedPackages.remove(app.packageName)
                                    intentionalPackages.remove(app.packageName)
                                } else {
                                    selectedPackages.add(app.packageName)
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { on ->
                                if (on) {
                                    if (!checked) selectedPackages.add(app.packageName)
                                } else {
                                    selectedPackages.remove(app.packageName)
                                    intentionalPackages.remove(app.packageName)
                                }
                            }
                        )
                        FocusAppIconBox(app.packageName, sizeDp = 30.dp)
                        Spacer(modifier = Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                text = if (app.isSuggestedDistraction) "${app.category.label} · Suggested" else app.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app.isSuggestedDistraction) colors.accent else colors.textSecondary
                            )
                        }
                        if (checked && blockerMode == FocusBlockerMode.BALANCED) {
                            ExecutingPillChip(
                                label = if (isIntentional) "Mindful" else "Block",
                                selected = isIntentional,
                                onClick = {
                                    if (isIntentional) intentionalPackages.remove(app.packageName)
                                    else intentionalPackages.add(app.packageName)
                                }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val finalName = name.trim().ifEmpty { "Custom Focus" }
                    val finalId = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}"
                    onSave(
                        FocusProfile(
                            id = finalId,
                            name = finalName,
                            iconKey = initial?.iconKey ?: "target",
                            mode = mode,
                            durationMinutes = durationMin,
                            shortBreakMinutes = shortBreakMin,
                            longBreakMinutes = longBreakMin,
                            cyclesBeforeLongBreak = cycles,
                            autoStartBreaks = autoBreaks,
                            autoStartNextSession = autoNext,
                            blockerMode = blockerMode,
                            blockedPackages = selectedPackages.distinct(),
                            intentionalOpeningPackages = intentionalPackages.distinct().filter { it in selectedPackages },
                            allowedPackages = initial?.allowedPackages.orEmpty(),
                            shortFormGuardEnabled = shortFormGuard,
                            ambientSound = ambientSound,
                            ambientVolume = ambientVolume,
                            isBuiltIn = initial?.isBuiltIn == true
                        )
                    )
                    if (markAsDefault) {
                        onSetDefaultProfile?.invoke(finalId)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("Save Profile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScheduleEditorSheet(
    profiles: List<FocusProfile>,
    initial: FocusScheduleRule?,
    onSave: (FocusScheduleRule) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var label by remember { mutableStateOf(initial?.label ?: "Deep Work Block") }
    var startHour by remember { mutableIntStateOf((initial?.startMinutes ?: 9 * 60) / 60) }
    var startQuarter by remember { mutableIntStateOf(((initial?.startMinutes ?: 0) % 60) / 15) }
    val initialDurationMin = if (initial != null) {
        if (initial.endMinutes > initial.startMinutes) {
            initial.endMinutes - initial.startMinutes
        } else {
            (1440 - initial.startMinutes) + initial.endMinutes
        }
    } else {
        120
    }
    var durationHours by remember { mutableIntStateOf((initialDurationMin / 60).coerceIn(1, 10)) }
    var profileId by remember { mutableStateOf(initial?.profileId ?: profiles.firstOrNull()?.id ?: "deep_work") }
    var autoActivate by remember { mutableStateOf(initial?.autoActivate ?: false) }
    val selectedDays = remember {
        mutableStateListOf<Int>().apply { addAll(initial?.daysOfWeek ?: setOf(1, 2, 3, 4, 5)) }
    }
    val dayLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    val previewStartMin = (startHour * 60 + startQuarter * 15).coerceIn(0, 1439)
    val rawEndMin = previewStartMin + durationHours * 60
    val previewEndMin = if (rawEndMin == 1440) 1440 else rawEndMin % 1440
    val isOvernight = rawEndMin > 1440

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Schedule Focus Window" else "Edit Schedule",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Window Label") },
                singleLine = true,
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Start: ${formatTime12Hour(previewStartMin)} -> End: ${formatTime12Hour(previewEndMin % 1440)}" +
                    if (isOvernight) " (Overnight) · ${durationHours}h" else " · ${durationHours}h",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Slider(value = startHour.toFloat(), onValueChange = { startHour = it.roundToInt().coerceIn(0, 23) }, valueRange = 0f..23f)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to ":00", 1 to ":15", 2 to ":30", 3 to ":45").forEach { (q, lbl) ->
                    ExecutingPillChip(
                        label = lbl,
                        selected = startQuarter == q,
                        onClick = { startQuarter = q }
                    )
                }
            }
            Slider(value = durationHours.toFloat(), onValueChange = { durationHours = it.roundToInt().coerceIn(1, 10) }, valueRange = 1f..10f)

            Text("Repeat Days", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayLabels.forEach { (iso, text) ->
                    ExecutingPillChip(
                        label = text,
                        selected = iso in selectedDays,
                        onClick = {
                            if (iso in selectedDays) {
                                if (selectedDays.size > 1) selectedDays.remove(iso)
                            } else {
                                selectedDays.add(iso)
                            }
                        }
                    )
                }
            }

            Text("Linked Focus Profile", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profiles.forEach { prof ->
                    ExecutingPillChip(
                        label = prof.name,
                        selected = profileId == prof.id,
                        onClick = { profileId = prof.id }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-ready profile during window", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("Highlights this schedule on Focus Home when active.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Switch(checked = autoActivate, onCheckedChange = { autoActivate = it })
            }

            Button(
                onClick = {
                    val startMin = previewStartMin
                    val endMin = previewEndMin.coerceIn(1, 1440)
                    onSave(
                        FocusScheduleRule(
                            id = initial?.id ?: "sched_${UUID.randomUUID().toString().take(8)}",
                            label = label.trim().ifEmpty { "Scheduled Focus" },
                            startMinutes = startMin,
                            endMinutes = endMin,
                            daysOfWeek = selectedDays.toSet(),
                            profileId = profileId,
                            autoActivate = autoActivate,
                            enabled = true
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("Save Schedule")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusAmbientSoundSheet(
    currentSound: FocusAmbientSound,
    currentVolume: Float,
    isSessionRunning: Boolean,
    onSelectSound: (FocusAmbientSound, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    var sound by remember(currentSound) { mutableStateOf(currentSound) }
    var volume by remember(currentVolume) { mutableFloatStateOf(currentVolume) }
    var previewing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isSessionRunning) FocusAmbientAudioEngine.stop(context)
            onDismiss()
        },
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Offline Ambient Soundscape", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = colors.accent)
            }
            Text(
                text = "100% offline procedural audio synthesis — zero downloads, zero network usage.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusAmbientSound.entries.forEach { item ->
                    val label = if (item.provisionalProTag) "${item.label} · Plus" else item.label
                    ExecutingPillChip(
                        label = label,
                        selected = sound == item,
                        onClick = {
                            sound = item
                            onSelectSound(item, volume)
                            if (previewing || isSessionRunning) {
                                FocusAmbientAudioEngine.syncPlayback(context, item, volume, item != FocusAmbientSound.NONE)
                            }
                        }
                    )
                }
            }

            Text("Volume: ${(volume * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
            Slider(
                value = volume,
                onValueChange = {
                    volume = it
                    onSelectSound(sound, it)
                    FocusAmbientAudioEngine.updateVolume(it)
                },
                valueRange = 0f..1f
            )

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        previewing = !previewing
                        FocusAmbientAudioEngine.syncPlayback(context, sound, volume, previewing && sound != FocusAmbientSound.NONE)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(if (previewing) "Stop Preview" else "Preview Sound")
                }
                Button(
                    onClick = {
                        if (!isSessionRunning) FocusAmbientAudioEngine.stop(context)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusProtectionConsoleSheet(
    settings: AppSettings,
    activeProfile: FocusProfile,
    onToggleShortFormOptIn: (Boolean) -> Unit,
    onOpenOnboarding: () -> Unit,
    onEditActiveProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = ExecutingTheme.colors
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val caps = remember(refreshTick, settings.focusShortFormGuardEnabled, settings.focusProtectionEnabled, settings.focusAccessibilityGuardEnabled) {
        FocusCapabilities.snapshot(context, settings.focusShortFormGuardEnabled, settings)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Modular Distraction Protection", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, modifier = Modifier.weight(1f))
                FocusProtectionReadinessBadge(readiness = caps.protectionReadiness)
            }

            CapabilityRowCard(
                title = "App Blocker (${activeProfile.blockedPackages.size} apps in ${activeProfile.name})",
                status = caps.appBlockerStatus,
                detail = "Essential phone, dialer, emergency & Settings apps are permanently excluded."
            )
            CapabilityRowCard(
                title = "Intentional Opening Mode",
                status = caps.intentionalOpeningStatus,
                detail = "Adds a ${settings.focusIntentionalDelaySeconds}s mindful breathing pause + reason check before allowing ${settings.focusIntentionalAllowMinutes}m access."
            )
            ExecutingCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Short-Form Feed Guard · ${caps.shortFormFeedStatus.label}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Optional experimental detection for Reels/Shorts containers via Accessibility Guard. Never harvests text or keystrokes.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Switch(checked = settings.focusShortFormGuardEnabled, onCheckedChange = onToggleShortFormOptIn)
                }
            }
            CapabilityRowCard(
                title = "Website Protection",
                status = caps.websiteProtectionStatus,
                detail = "Executing uses NO VpnService permission and never inspects network traffic (internet access is strictly limited to Google Sign-In and user-authorized Drive backup), so network/DNS/VPN filtering is not claimed."
            )

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenOnboarding()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Permissions")
                }
                Button(
                    onClick = {
                        onDismiss()
                        onEditActiveProfile()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Edit Blocked Apps")
                }
            }
        }
    }
}

@Composable
private fun CapabilityRowCard(
    title: String,
    status: FocusCapabilityStatus,
    detail: String
) {
    val colors = ExecutingTheme.colors
    val statusColor = when (status) {
        FocusCapabilityStatus.ACTIVE -> colors.success
        FocusCapabilityStatus.REQUIRES_PERMISSION -> colors.warning
        FocusCapabilityStatus.EXPERIMENTAL -> colors.accent
        FocusCapabilityStatus.POLICY_BOUNDED -> colors.textSecondary
        FocusCapabilityStatus.UNSUPPORTED -> colors.danger
    }
    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                Text(status.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusColor)
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
fun FocusCompletionSummaryDialog(
    summary: FocusCompletionSummary,
    onStartNextSuggested: (FocusSessionPhase) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val mins = (summary.actualDurationSec / 60).coerceAtLeast(if (summary.savedToHistory) 1 else 0)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (summary.phase == FocusSessionPhase.WORK) Icons.Outlined.CheckCircle else Icons.Outlined.Coffee,
                    contentDescription = null,
                    tint = colors.success
                )
                Text(
                    text = if (summary.completedNaturally) "Session Complete" else "Session Saved",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${mins}m focused on \"${summary.linkedLabel}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                if (summary.linkedHabitUpdated) {
                    Text("• Linked task/habit automatically credited.", style = MaterialTheme.typography.bodySmall, color = colors.success)
                }
                if (summary.linkedTaskCompleted) {
                    Text("• Linked priority marked complete.", style = MaterialTheme.typography.bodySmall, color = colors.success)
                }
                if (!summary.savedToHistory) {
                    Text("• Under 10 seconds — not logged to Focus history.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                } else {
                    Text("• Cycle ${summary.cycleIndex}/${summary.cyclesTotal} recorded to Insights.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        },
        confirmButton = {
            val next = summary.nextPhaseSuggestion
            if (next != null && summary.completedNaturally) {
                Button(
                    onClick = {
                        onDismiss()
                        onStartNextSuggested(next)
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text(
                        when (next) {
                            FocusSessionPhase.SHORT_BREAK -> "Start Short Break"
                            FocusSessionPhase.LONG_BREAK -> "Start Long Break"
                            FocusSessionPhase.WORK -> "Start Next Work"
                        }
                    )
                }
            } else {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (summary.nextPhaseSuggestion != null && summary.completedNaturally) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        }
    )
}
