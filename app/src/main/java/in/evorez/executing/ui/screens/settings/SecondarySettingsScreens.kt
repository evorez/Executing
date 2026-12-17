package `in`.evorez.executing.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val notifController = `in`.evorez.executing.ui.components.rememberNotificationPermissionController(onUpdateSettings)
    val hasSystemPermission = notifController.hasSystemPermission

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Notifications", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    SettingsSwitchRow(
                        title = "Enable Reminders",
                        checked = notifController.isChecked(settings)
                    ) { enable ->
                        notifController.setEnabled(enable)
                    }

                    if (!hasSystemPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = executingWordmark(
                                "Grant Android notification permission so EXECUTING can deliver scheduled reminders.",
                                baseColor = colors.textSecondary
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { notifController.requestEnable() },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            border = BorderStroke(ExecutingBorders.standard, colors.border)
                        ) {
                            Text(
                                text = "Allow Notification Permission",
                                color = colors.textPrimary
                            )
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
    onClearAllData: () -> Unit,
    settings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var workingLabel by remember { mutableStateOf<String?>(null) }
    var cloudSyncFailed by remember { mutableStateOf(false) }
    var hasVerifiedDriveAccess by remember(settings.cloudSyncUri) { mutableStateOf<Boolean?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(settings.cloudSyncUri, settings.lastCloudSyncAtMillis) {
        val uriStr = settings.cloudSyncUri
        if (uriStr.isBlank()) {
            hasVerifiedDriveAccess = null
            return@LaunchedEffect
        }
        hasVerifiedDriveAccess = withContext(Dispatchers.IO) {
            runCatching {
                val targetUri = Uri.parse(uriStr)
                val hasPersistedWrite = context.contentResolver.persistedUriPermissions.any {
                    it.uri == targetUri && it.isWritePermission
                }
                val canOpen = context.contentResolver.openFileDescriptor(targetUri, "r")?.use { true } ?: false
                hasPersistedWrite && canOpen
            }.getOrDefault(false)
        }
    }

    val cloudSyncSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            statusIsError = false
            statusMsg = "Google Drive linking cancelled — existing sync state unchanged."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Linking & exporting backup to Google Drive..."
            cloudSyncFailed = false
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val jsonStr = onCreateBackupJson()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for Google Drive destination.")
                    out.use { stream ->
                        stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
                val nowMs = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        cloudSyncEnabled = true,
                        cloudSyncUri = uri.toString(),
                        lastCloudSyncAtMillis = nowMs
                    )
                }
                nowMs
            }.onSuccess { nowMs ->
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = "Google Drive file linked & exported at $fmt."
            }.onFailure { err ->
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Google Drive export failed: ${err.readableMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val syncLinkedCloudNow: () -> Unit = {
        val uriStr = settings.cloudSyncUri
        if (uriStr.isBlank()) {
            AppLockManager.suppressNextRelockForSystemActivity()
            cloudSyncSaver.launch("executing_gdrive_sync.json")
        } else {
            scope.launch {
                isWorking = true
                workingLabel = "Exporting backup to linked Google Drive file..."
                cloudSyncFailed = false
                runCatching {
                    val uri = Uri.parse(uriStr)
                    val jsonStr = onCreateBackupJson()
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri, "wt")
                            ?: context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Permission to Google Drive file expired. Please re-link.")
                        out.use { stream ->
                            stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    }
                    val nowMs = System.currentTimeMillis()
                    onUpdateSettings { it.copy(cloudSyncEnabled = true, lastCloudSyncAtMillis = nowMs) }
                    nowMs
                }.onSuccess { nowMs ->
                    val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                    statusIsError = false
                    cloudSyncFailed = false
                    statusMsg = "Exported to Google Drive at $fmt."
                }.onFailure { err ->
                    statusIsError = true
                    cloudSyncFailed = true
                    statusMsg = "Google Drive export failed: ${err.readableMessage()}"
                }
                workingLabel = null
                isWorking = false
            }
        }
    }

    val backupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            statusIsError = false
            statusMsg = "Backup export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Generating full backup file..."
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
                statusMsg = "Full backup saved successfully."
            }.onFailure { err ->
                statusIsError = true
                statusMsg = "Backup export failed: ${err.readableMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val csvSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) {
            statusIsError = false
            statusMsg = "CSV export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Exporting CSV..."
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
            workingLabel = null
            isWorking = false
        }
    }

    val backupOpener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            statusIsError = false
            statusMsg = "Backup selection cancelled — existing data unchanged."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Validating backup checksum..."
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
            workingLabel = null
            isWorking = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Backup & Restore", onBack = onBack)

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

            if (isWorking && workingLabel != null) {
                item {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = workingLabel!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accent
                            )
                        }
                    }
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
                val isDriveLinked = settings.cloudSyncUri.isNotBlank()
                val isSyncActive = settings.cloudSyncEnabled && isDriveLinked
                val accessLost = isDriveLinked && hasVerifiedDriveAccess == false
                val hasConfirmedBackup = isSyncActive && hasVerifiedDriveAccess == true && settings.lastCloudSyncAtMillis > 0L
                val badgeText = when {
                    isWorking -> "SYNCING"
                    cloudSyncFailed -> "FAILED"
                    !isDriveLinked -> "UNLINKED"
                    accessLost -> "ACCESS LOST"
                    !isSyncActive -> "OFF"
                    hasVerifiedDriveAccess == null -> "CHECKING"
                    !hasConfirmedBackup -> "NOT BACKED UP"
                    else -> "LINKED"
                }
                val badgeBg = when {
                    cloudSyncFailed || accessLost -> colors.danger.copy(alpha = 0.14f)
                    hasConfirmedBackup -> colors.success.copy(alpha = 0.14f)
                    isSyncActive && hasVerifiedDriveAccess == true -> colors.accentSoft
                    else -> colors.surfaceMuted
                }
                val badgeFg = when {
                    cloudSyncFailed || accessLost -> colors.danger
                    hasConfirmedBackup -> colors.success
                    isSyncActive && hasVerifiedDriveAccess == true -> colors.accent
                    else -> colors.textSecondary
                }
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "MANUAL GOOGLE DRIVE EXPORT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                            color = colors.accent
                        )
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = badgeBg
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow(
                        title = "Enable Linked Drive Export",
                        checked = isSyncActive
                    ) { enabled ->
                        if (enabled && !isDriveLinked) {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            cloudSyncSaver.launch("executing_gdrive_sync.json")
                        } else {
                            cloudSyncFailed = false
                            onUpdateSettings { it.copy(cloudSyncEnabled = enabled) }
                        }
                    }
                    when {
                        !isDriveLinked -> {
                            Text(
                                text = "Google Drive file is not linked yet. Link a Drive document below for manual backup export.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        accessLost -> {
                            Text(
                                text = "Saved Drive link lost file permission or the file was removed. Re-link a Drive file to export.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger
                            )
                        }
                        !isSyncActive -> {
                            Text(
                                text = "Linked Google Drive export is paused. Turn it on above to export to your linked file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        hasVerifiedDriveAccess == null -> {
                            Text(
                                text = "Checking Drive file access…",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        settings.lastCloudSyncAtMillis > 0L -> {
                            val fmt = remember(settings.lastCloudSyncAtMillis) {
                                SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
                                    .format(Date(settings.lastCloudSyncAtMillis))
                            }
                            Text(
                                text = "Last confirmed Drive export: $fmt",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        else -> {
                            Text(
                                text = "Drive file link verified, but no backup has been exported yet. Tap below to create one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (accessLost) {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                cloudSyncSaver.launch("executing_gdrive_sync.json")
                            } else {
                                syncLinkedCloudNow()
                            }
                        },
                        enabled = !isWorking && (!isDriveLinked || accessLost || isSyncActive),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(
                            when {
                                !isDriveLinked -> "Link Google Drive File & Export"
                                accessLost -> "Re-link Google Drive File"
                                cloudSyncFailed -> "Retry Google Drive Export"
                                else -> "Export to Google Drive Now"
                            }
                        )
                    }
                    if (isDriveLinked) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                cloudSyncSaver.launch("executing_gdrive_sync.json")
                            },
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) { Text("Change Google Drive Destination", color = colors.textPrimary) }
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
                    ) { Text("Save Full Backup File") }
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
                        text = "Backups are checked for integrity and previewed before replacing your local records.",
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
        val warningSection = if (p.warnings.isNotEmpty()) {
            "\n\nCompatibility notices:\n" + p.warnings.joinToString("\n") { "• $it" }
        } else {
            ""
        }
        ExecutingConfirmDialog(
            title = "Restore Backup?",
            message = "Backup format v${p.schemaVersion}\n" +
                "Tasks: ${p.habitCount} · Logs: ${p.habitLogCount}\n" +
                "Goals: ${p.goalCount} · Priorities: ${p.taskCount}\n" +
                "Planner Blocks: ${p.blockCount} · Journal: ${p.journalCount}\n" +
                "Focus Sessions: ${p.focusSessionCount}" +
                warningSection +
                "\n\nThis safely replaces your current local records.",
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
        ExecutingTopBar(title = "Privacy & Security", onBack = onBack)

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
                        text = "• No accounts, ads, third-party tracking, or analytics.\n• Journal entries never appear in notifications.\n• Journal text previews stay hidden outside the journal unless you enable them below.\n• Google Drive cloud backup is user-controlled in Backup & Restore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow(
                        title = "Require Device Lock on Launch",
                        checked = settings.appLockEnabled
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
                    SettingsSwitchRow(
                        title = "Hide Reminder Details on Lockscreen",
                        checked = settings.hideNotificationContent
                    ) { v ->
                        onUpdateSettings { it.copy(hideNotificationContent = v) }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSwitchRow(
                        title = "Show Journal Previews",
                        checked = settings.showJournalPreviews && !settings.appLockEnabled,
                        subtitle = if (settings.appLockEnabled) {
                            "Disabled automatically while App Lock is enabled"
                        } else {
                            "Allow short entry previews on calendar, timeline, and widgets"
                        }
                    ) { v ->
                        if (!settings.appLockEnabled) {
                            onUpdateSettings { it.copy(showJournalPreviews = v) }
                        }
                    }
                }
            }
        }
    }
}

private data class AboutLinkItem(
    @DrawableRes val iconRes: Int,
    val contentDescription: String,
    val url: String
)

private val aboutLinks = listOf(
    AboutLinkItem(
        iconRes = R.drawable.ic_brand_telegram,
        contentDescription = "Telegram",
        url = "https://t.me/evorezlabs"
    ),
    AboutLinkItem(
        iconRes = R.drawable.ic_brand_website,
        contentDescription = "Website",
        url = "https://evorez.in"
    )
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val bottomClearance = LocalExecutingBottomClearance.current

    val heroProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val linkProgress = remember { List(aboutLinks.size) { Animatable(if (reducedMotion) 1f else 0f) } }
    val ideasProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            heroProgress.snapTo(1f)
            linkProgress.forEach { it.snapTo(1f) }
            ideasProgress.snapTo(1f)
        } else {
            launch {
                heroProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 360,
                        easing = ExecutingMotion.StandardEasing
                    )
                )
            }
            linkProgress.forEachIndexed { index, anim ->
                launch {
                    delay(120L + index * 80L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.62f,
                            stiffness = 420f
                        )
                    )
                }
            }
            launch {
                delay(260L)
                ideasProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 280,
                        easing = ExecutingMotion.StandardEasing
                    )
                )
            }
        }
    }

    val glowPulse = if (reducedMotion) {
        0.4f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "aboutAvatarGlow")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aboutGlowPulse"
        )
        pulse
    }

    val slideOffsetPx = with(density) { 18.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(title = "About", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ExecutingSpacing.md,
                end = ExecutingSpacing.md,
                top = ExecutingSpacing.md,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(ExecutingSpacing.lg)
        ) {
            item(key = "about_hero") {
                val heroVal = heroProgress.value
                ExecutingCard(
                    elevated = true,
                    customPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = heroVal.coerceIn(0f, 1f)
                        translationY = (1f - heroVal) * slideOffsetPx
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(116.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxRadius = size.minDimension / 2f
                                val glowAlpha = 0.14f + 0.12f * glowPulse
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            colors.accent.copy(alpha = glowAlpha),
                                            colors.accent.copy(alpha = glowAlpha * 0.35f),
                                            Color.Transparent
                                        ),
                                        radius = maxRadius
                                    ),
                                    radius = maxRadius
                                )
                                val ringRadius = 47.dp.toPx() + 2.5.dp.toPx() * glowPulse
                                drawCircle(
                                    color = colors.accent.copy(alpha = 0.22f + 0.18f * glowPulse),
                                    radius = ringRadius,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.evorez_profile),
                                contentDescription = "EVOREZ avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .border(ExecutingBorders.focused, colors.accentBorder, CircleShape)
                            )
                        }

                        Text(
                            text = "EVOREZ",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.surfaceRecessed,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
                        ) {
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            item(key = "about_links") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    aboutLinks.forEachIndexed { index, item ->
                        AboutClayIconButton(
                            iconRes = item.iconRes,
                            contentDescription = item.contentDescription,
                            entranceProgress = linkProgress[index].value,
                            onClick = {
                                haptics.buttonPress()
                                openExternalUrl(context, item.url)
                            }
                        )
                    }
                }
            }

            item(key = "about_ideas") {
                val ideasVal = ideasProgress.value
                ExecutingCard(
                    elevated = true,
                    customPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = ideasVal.coerceIn(0f, 1f)
                        translationY = (1f - ideasVal) * (slideOffsetPx * 0.7f)
                    },
                    onClick = {
                        haptics.buttonPress()
                        openExternalUrl(context, "https://t.me/evorezlabs")
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Any new ideas? \uD83D\uDCA1",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.accentSoft,
                            border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
                        ) {
                            Text(
                                text = "DM me",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutClayIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    entranceProgress: Float,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val reducedMotion = ExecutingTheme.reduceMotion
    val lite = resolved.liteMode

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.90f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.58f,
            stiffness = 520f
        ),
        label = "aboutClayBtnScale"
    )
    val pressSinkDp by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 2.5f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.58f,
            stiffness = 520f
        ),
        label = "aboutClayBtnSink"
    )

    val popScale = 0.70f + 0.30f * entranceProgress
    val totalScale = popScale * pressScale

    val shadowElev = if (!lite && resolved.shadowsEnabled) 10.dp else 0.dp
    val shadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.48f)
    } else {
        colors.accent.copy(alpha = 0.20f)
    }

    val fillBrush = if (lite) {
        Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surfaceElevated))
    } else {
        Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surface))
    }
    val rimBrush = if (lite) {
        Brush.verticalGradient(listOf(colors.border, colors.border))
    } else {
        Brush.verticalGradient(
            listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.96f),
                colors.border.copy(alpha = 0.65f)
            )
        )
    }

    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                alpha = entranceProgress.coerceIn(0f, 1f)
                scaleX = totalScale
                scaleY = totalScale
                translationY = pressSinkDp.dp.toPx()
            }
            .outwardGlassShadow(
                cornerRadius = 999.dp,
                elevation = shadowElev,
                shadowColor = shadowColor
            )
            .clip(CircleShape)
            .background(fillBrush)
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.90f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.48f
                            )
                        )
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    colors.border.copy(alpha = if (colors.isDark) 0.30f else 0.42f)
                                ),
                                startY = size.height * 0.62f,
                                endY = size.height
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .border(width = 1.2.dp, brush = rimBrush, shape = CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = ExecutingTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Licenses", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = ExecutingSpacing.navClearance)
        ) {
            item {
                ExecutingCard {
                    Text("Version ${BuildConfig.VERSION_NAME}", color = colors.textPrimary)
                }
            }
        }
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

private fun fmtTime(minutes: Int): String = formatTime12Hour(minutes)
