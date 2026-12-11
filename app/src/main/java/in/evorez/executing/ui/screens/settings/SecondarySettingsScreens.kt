package `in`.evorez.executing.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onUpdateSettings { it.copy(notificationsEnabled = true) }
        } else {
            permissionDeniedNote = true
            onUpdateSettings { it.copy(notificationsEnabled = false) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Notifications", subtitle = "Calm, non-intrusive reminders", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    SettingsSwitchRow("Enable Reminders", settings.notificationsEnabled) { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationChannels.hasNotificationPermission(context)
                        ) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdateSettings { it.copy(notificationsEnabled = enable) }
                        }
                    }
                    if (permissionDeniedNote) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Notification permission was denied. Enable it in Android App Settings to receive reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning
                        )
                    }
                }
            }

            item {
                ExecutingCard {
                    Text("REMINDER CHANNELS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow("Task Reminders", settings.habitRemindersEnabled) { v ->
                        onUpdateSettings { it.copy(habitRemindersEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Planner Block Reminders", settings.plannerRemindersEnabled) { v ->
                        onUpdateSettings { it.copy(plannerRemindersEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Focus Completion Alerts", settings.focusCompletionAlertEnabled) { v ->
                        onUpdateSettings { it.copy(focusCompletionAlertEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Morning Planning (${fmtTime(settings.morningPlanningTimeMinutes)})", settings.morningPlanningReminderEnabled) { v ->
                        onUpdateSettings { it.copy(morningPlanningReminderEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Daily Debrief (${fmtTime(settings.dailyDebriefTimeMinutes)})", settings.dailyDebriefReminderEnabled) { v ->
                        onUpdateSettings { it.copy(dailyDebriefReminderEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Weekly Review (${fmtTime(settings.weeklyReviewTimeMinutes)})", settings.weeklyReviewReminderEnabled) { v ->
                        onUpdateSettings { it.copy(weeklyReviewReminderEnabled = v) }
                    }
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow("Quiet Hours", settings.quietHoursEnabled) { v ->
                        onUpdateSettings { it.copy(quietHoursEnabled = v) }
                    }
                    if (settings.quietHoursEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(quietHoursStartMinutes = (it.quietHoursStartMinutes + 30) % 1440) }
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Start: ${fmtTime(settings.quietHoursStartMinutes)}", color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(quietHoursEndMinutes = (it.quietHoursEndMinutes + 30) % 1440) }
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("End: ${fmtTime(settings.quietHoursEndMinutes)}", color = colors.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Reminders use battery-friendly Android scheduling and reschedule automatically after reboot or timezone changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    habitCount: Int,
    logCount: Int,
    journalCount: Int,
    onBack: () -> Unit,
    onCreateBackupJson: suspend () -> String,
    onCreateCsv: suspend () -> String,
    onValidateBackup: (String) -> BackupValidationResult,
    onRestoreBackup: suspend (String) -> Result<BackupPreview>,
    onClearAllData: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var statusMsg by remember { mutableStateOf<String?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val backupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val jsonStr = onCreateBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonStr.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    statusMsg = "Full backup saved successfully."
                }.onFailure {
                    statusMsg = "Backup export failed: ${it.message}"
                }
            }
        }
    }

    val csvSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = onCreateCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    statusMsg = "CSV exported successfully."
                }.onFailure {
                    statusMsg = "CSV export failed: ${it.message}"
                }
            }
        }
    }

    val backupOpener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { raw ->
                when (val res = onValidateBackup(raw)) {
                    is BackupValidationResult.Valid -> {
                        pendingRestoreJson = raw
                        pendingPreview = res.preview
                        statusMsg = null
                    }
                    is BackupValidationResult.Invalid -> {
                        statusMsg = res.reason
                    }
                }
            }.onFailure {
                statusMsg = "Could not read selected file: ${it.message}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Backup & Restore", subtitle = "Local data ownership", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text("LOCAL STORAGE INVENTORY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$habitCount tasks · $logCount logs · $journalCount journal entries",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary
                    )
                }
            }

            if (statusMsg != null) {
                item {
                    ExecutingCard(accentBorder = true) {
                        Text(statusMsg!!, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }

            item {
                ExecutingCard {
                    Text("EXPORT", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { backupSaver.launch("executing_backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("Create Full JSON Backup") }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { csvSaver.launch("executing_records_${System.currentTimeMillis()}.csv") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Export Task & Focus CSV", color = colors.textPrimary) }
                }
            }

            item {
                ExecutingCard {
                    Text("RESTORE FROM BACKUP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Backups are verified with SHA-256 checksums and previewed before replacing local records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { backupOpener.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Select Backup File", color = colors.textPrimary) }
                }
            }

            item {
                ExecutingCard {
                    Text("DANGER ZONE", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Delete All Local Data", color = colors.danger) }
                }
            }
        }
    }

    if (pendingPreview != null && pendingRestoreJson != null) {
        val p = pendingPreview!!
        ExecutingConfirmDialog(
            title = "Restore Validated Backup?",
            message = "Schema v${p.schemaVersion}\n" +
                "Tasks: ${p.habitCount} · Logs: ${p.habitLogCount}\n" +
                "Goals: ${p.goalCount} · Priorities: ${p.taskCount}\n" +
                "Planner Blocks: ${p.blockCount} · Journal: ${p.journalCount}\n" +
                "Focus Sessions: ${p.focusSessionCount}\n\n" +
                "This replaces your current local database atomically.",
            confirmLabel = "Restore Now",
            isDestructive = true,
            onConfirm = {
                val raw = pendingRestoreJson!!
                pendingPreview = null
                pendingRestoreJson = null
                scope.launch {
                    val res = onRestoreBackup(raw)
                    statusMsg = if (res.isSuccess) "Backup restored successfully."
                    else "Restore failed (existing data preserved): ${res.exceptionOrNull()?.message}"
                }
            },
            onDismiss = {
                pendingPreview = null
                pendingRestoreJson = null
            }
        )
    }

    if (showClearConfirm) {
        ExecutingConfirmDialog(
            title = "Delete All Data?",
            message = "This permanently removes all tasks, logs, goals, planner blocks, journal entries, and focus history from this device.",
            confirmLabel = "Delete Everything",
            isDestructive = true,
            onConfirm = {
                onClearAllData()
                showClearConfirm = false
                statusMsg = "Workspace cleared."
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
fun PrivacySecurityScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Privacy & Security", subtitle = "Offline-first architecture", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text("PRIVACY GUARANTEES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• No INTERNET permission requested.\n• No accounts, ads, telemetry, or analytics SDKs.\n• Journal entries never appear in notifications.\n• Cloud auto-backup is disabled so your data stays strictly on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow("Require Device Lock on Launch", settings.appLockEnabled) { v ->
                        onUpdateSettings { it.copy(appLockEnabled = v) }
                    }
                    Text(
                        text = "Uses Android BiometricPrompt / device PIN to protect UI access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsSwitchRow("Hide Details on Home Widgets", settings.hideSensitiveWidgets) { v ->
                        onUpdateSettings { it.copy(hideSensitiveWidgets = v) }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSwitchRow("Hide Reminder Details on Lockscreen", settings.hideNotificationContent) { v ->
                        onUpdateSettings { it.copy(hideNotificationContent = v) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "About", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true, customPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.evorez_profile),
                            contentDescription = "EVOREZ profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .border(ExecutingBorders.focused, colors.accentBorder, CircleShape)
                        )

                        Text(
                            text = "EVOREZ",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = ExecutingFonts.SourceSerif4Family,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp
                            ),
                            color = colors.textPrimary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AboutLinkPill("GitHub · @evorez") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/evorez")))
                            }
                            AboutLinkPill("Telegram · @evorez") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/evorez")))
                            }
                            AboutLinkPill("Website · evorez.in") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://evorez.in")))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.surfaceRecessed,
                            border = androidx.compose.foundation.BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
                        ) {
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutLinkPill(label: String, onClick: () -> Unit) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = colors.accentSoft,
        border = androidx.compose.foundation.BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.accent,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = ExecutingTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Licenses", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                ExecutingCard {
                    Text("Version ${BuildConfig.VERSION_NAME}", color = colors.textPrimary)
                }
            }
        }
    }
}

private fun fmtTime(minutes: Int): String {
    val safe = minutes.coerceIn(0, 1439)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
