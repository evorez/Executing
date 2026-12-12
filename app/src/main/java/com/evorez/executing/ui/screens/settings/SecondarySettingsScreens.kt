package com.evorez.executing.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.evorez.executing.BuildConfig
import com.evorez.executing.R
import com.evorez.executing.data.backup.BackupPreview
import com.evorez.executing.data.backup.BackupValidationResult
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingConfirmDialog
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingFonts
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingSpacing
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val permPrefs = remember(context) {
        context.getSharedPreferences("executing_perm_prefs", Context.MODE_PRIVATE)
    }

    var hasSystemPermission by remember {
        mutableStateOf(NotificationChannels.hasNotificationPermission(context))
    }
    var canExactAlarms by remember {
        mutableStateOf(NotificationChannels.canScheduleExactAlarms(context))
    }
    var canFullScreenAlarms by remember {
        mutableStateOf(NotificationChannels.canUseFullScreenIntent(context))
    }
    var permissionDeniedNote by remember {
        mutableStateOf(false)
    }
    var pendingEnableAfterSettings by remember {
        mutableStateOf(false)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = NotificationChannels.hasNotificationPermission(context)
                hasSystemPermission = nowGranted
                canExactAlarms = NotificationChannels.canScheduleExactAlarms(context)
                canFullScreenAlarms = NotificationChannels.canUseFullScreenIntent(context)
                if (nowGranted) {
                    permissionDeniedNote = false
                    if (pendingEnableAfterSettings) {
                        pendingEnableAfterSettings = false
                        onUpdateSettings { it.copy(notificationsEnabled = true) }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val fullAccess = granted && NotificationChannels.hasNotificationPermission(context)
        hasSystemPermission = fullAccess
        if (fullAccess) {
            permissionDeniedNote = false
            pendingEnableAfterSettings = false
            onUpdateSettings { it.copy(notificationsEnabled = true) }
        } else {
            permissionDeniedNote = true
            pendingEnableAfterSettings = true
            onUpdateSettings { it.copy(notificationsEnabled = false) }
        }
    }

    fun requestOrOpenNotificationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasPostNotificationsPermission(context)
        ) {
            val wasRequested = permPrefs.getBoolean("notif_perm_requested", false)
            val shouldShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
            if (!wasRequested || shouldShowRationale) {
                permPrefs.edit().putBoolean("notif_perm_requested", true).apply()
                AppLockManager.suppressNextRelockForSystemActivity()
                runCatching {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure {
                    permissionDeniedNote = true
                    pendingEnableAfterSettings = true
                    openSystemNotificationSettings(context)
                }
            } else {
                permissionDeniedNote = true
                pendingEnableAfterSettings = true
                openSystemNotificationSettings(context)
            }
        } else {
            permissionDeniedNote = true
            pendingEnableAfterSettings = true
            openSystemNotificationSettings(context)
        }
    }

    val showSystemSettingsAction = permissionDeniedNote ||
        !hasSystemPermission

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Notifications", subtitle = "Calm, non-intrusive reminders", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    SettingsSwitchRow(
                        title = "Enable Reminders",
                        checked = settings.notificationsEnabled && hasSystemPermission,
                        subtitle = if (!hasSystemPermission) {
                            "Android notification permission required"
                        } else {
                            "Receive scheduled task and review reminders"
                        }
                    ) { enable ->
                        if (!enable) {
                            pendingEnableAfterSettings = false
                            onUpdateSettings { it.copy(notificationsEnabled = false) }
                        } else if (!NotificationChannels.hasNotificationPermission(context)) {
                            requestOrOpenNotificationSettings()
                        } else {
                            permissionDeniedNote = false
                            pendingEnableAfterSettings = false
                            onUpdateSettings { it.copy(notificationsEnabled = true) }
                        }
                    }

                    if (showSystemSettingsAction) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = executingWordmark(
                                if (permissionDeniedNote) {
                                    "Notification permission is blocked. Allow notifications for EXECUTING in Android System Settings to turn reminders on."
                                } else {
                                    "Grant Android notification permission so EXECUTING can deliver scheduled reminders."
                                },
                                baseColor = if (permissionDeniedNote) colors.warning else colors.textSecondary
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                pendingEnableAfterSettings = true
                                requestOrOpenNotificationSettings()
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            border = BorderStroke(
                                ExecutingBorders.standard,
                                if (permissionDeniedNote) colors.warning.copy(alpha = 0.6f) else colors.border
                            )
                        ) {
                            Text(
                                text = if (permissionDeniedNote) "Open System Notification Settings" else "Allow Notification Permission",
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        "ALARM PERMISSIONS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exact Alarm Scheduling", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                text = if (canExactAlarms) "Allowed · alarms ring at exact scheduled times" else "Needed so task alarms fire on the exact minute",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (canExactAlarms) colors.success else colors.warning
                            )
                        }
                        if (!canExactAlarms) {
                            OutlinedButton(
                                onClick = {
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    NotificationChannels.openExactAlarmSettings(context)
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Allow", color = colors.textPrimary)
                            }
                        }
                    }
                    ExecutingHairlineDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Full-Screen Alarm Display", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                text = if (canFullScreenAlarms) "Allowed · alarm screen opens over lock screen" else "Needed for full-screen Snooze / Stop / Done view",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (canFullScreenAlarms) colors.success else colors.warning
                            )
                        }
                        if (!canFullScreenAlarms) {
                            OutlinedButton(
                                onClick = {
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    NotificationChannels.openFullScreenIntentSettings(context)
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Allow", color = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        "REMINDER TYPES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow("Recurring Task Reminders", settings.habitRemindersEnabled) { v ->
                        onUpdateSettings { it.copy(habitRemindersEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("One-Time Task Reminders", settings.plannerRemindersEnabled) { v ->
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
                        text = "Notifications honor Quiet Hours. Alarms ring at their scheduled time and reschedule automatically after reboot or timezone changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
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
    var statusIsError by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val backupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isWorking = true
            runCatching {
                val jsonStr = onCreateBackupJson()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for the selected destination.")
                    out.use { stream ->
                        stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
            }.onSuccess {
                statusIsError = false
                statusMsg = "Full JSON backup saved successfully."
            }.onFailure { err ->
                statusIsError = true
                statusMsg = "Backup export failed: ${err.readableMessage()}"
            }
            isWorking = false
        }
    }

    val csvSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isWorking = true
            runCatching {
                val csv = onCreateCsv()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for the selected CSV file.")
                    out.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
            }.onSuccess {
                statusIsError = false
                statusMsg = "CSV exported successfully."
            }.onFailure { err ->
                statusIsError = true
                statusMsg = "CSV export failed: ${err.readableMessage()}"
            }
            isWorking = false
        }
    }

    val backupOpener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isWorking = true
            runCatching {
                withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Unable to open the selected backup file.")
                    input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            }.onSuccess { raw ->
                when (val res = onValidateBackup(raw)) {
                    is BackupValidationResult.Valid -> {
                        pendingRestoreJson = raw
                        pendingPreview = res.preview
                        statusMsg = null
                        statusIsError = false
                    }
                    is BackupValidationResult.Invalid -> {
                        statusIsError = true
                        statusMsg = res.reason
                    }
                }
            }.onFailure { err ->
                statusIsError = true
                statusMsg = "Could not read selected file: ${err.readableMessage()}"
            }
            isWorking = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Backup & Restore", subtitle = "Local data ownership", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text(
                        "LOCAL STORAGE INVENTORY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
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
                    ExecutingCard(accentBorder = statusIsError) {
                        Text(
                            text = statusMsg!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (statusIsError) colors.danger else colors.success
                        )
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        "EXPORT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            backupSaver.launch("executing_backup_${System.currentTimeMillis()}.json")
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("Create Full JSON Backup") }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            csvSaver.launch("executing_records_${System.currentTimeMillis()}.csv")
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Export Task & Focus CSV", color = colors.textPrimary) }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        "RESTORE FROM BACKUP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Backups are verified with SHA-256 checksums and previewed before replacing local records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            backupOpener.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Select Backup File", color = colors.textPrimary) }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        "DANGER ZONE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.danger
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = !isWorking,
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
                    isWorking = true
                    val res = onRestoreBackup(raw)
                    if (res.isSuccess) {
                        statusIsError = false
                        statusMsg = "Backup restored successfully."
                    } else {
                        statusIsError = true
                        statusMsg = "Restore failed (existing data preserved): ${res.exceptionOrNull()?.readableMessage() ?: "Unknown error"}"
                    }
                    isWorking = false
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
                statusIsError = false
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
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var lockStatusMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Privacy & Security", subtitle = "Offline-first architecture", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text(
                        "PRIVACY GUARANTEES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• No INTERNET permission requested.\n• No accounts, ads, telemetry, or analytics SDKs.\n• Journal entries never appear in notifications.\n• Cloud auto-backup is disabled so your data stays strictly on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow(
                        title = "Require Device Lock on Launch",
                        checked = settings.appLockEnabled,
                        subtitle = "Uses Android BiometricPrompt / device PIN to protect app access"
                    ) { enable ->
                        if (!enable) {
                            lockStatusMessage = null
                            onUpdateSettings { it.copy(appLockEnabled = false) }
                        } else if (!AppLockManager.isDeviceAuthAvailable(context)) {
                            lockStatusMessage = "Set up a screen lock (PIN, pattern, or biometric) in Android Settings first."
                        } else if (activity == null) {
                            lockStatusMessage = "Unable to launch authentication prompt from this context."
                        } else {
                            AppLockManager.authenticate(
                                activity = activity,
                                title = "Enable App Lock",
                                subtitle = "Verify your identity to lock EXECUTING on launch",
                                onSuccess = {
                                    lockStatusMessage = null
                                    onUpdateSettings { it.copy(appLockEnabled = true) }
                                },
                                onError = { msg ->
                                    lockStatusMessage = msg
                                }
                            )
                        }
                    }
                    if (lockStatusMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lockStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning
                        )
                    }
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
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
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
        border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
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

private fun openSystemNotificationSettings(context: Context) {
    AppLockManager.suppressNextRelockForSystemActivity()
    val appSettingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val fallbackIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(appSettingsIntent)
    }.onFailure {
        runCatching { context.startActivity(fallbackIntent) }
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

private fun Throwable.readableMessage(): String {
    return localizedMessage?.takeIf { it.isNotBlank() }
        ?: message?.takeIf { it.isNotBlank() }
        ?: this::class.java.simpleName
}

private fun fmtTime(minutes: Int): String {
    val safe = minutes.coerceIn(0, 1439)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
