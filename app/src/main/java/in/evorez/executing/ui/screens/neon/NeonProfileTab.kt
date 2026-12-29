package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun NeonProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    journalEntries: List<JournalEntryEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    bottomClearance: Dp = 104.dp,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()

    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val neonPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { saved ->
            onUpdateSettings { it.copy(profilePhotoPath = saved) }
        }
    )

    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(settings)
        onUpdateSettings { updated }
        if (updated.notificationsEnabled) onEnsureRemindersEnabled()
    }

    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }
    val rescuedDates = ExecutingTheme.settings
    val currentBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }
    val totalCompletedAllTime = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val todayScore = remember(activeHabits, allLogs, allTasks, journalEntries, trackerLogs, settings.scoreWeights, today, hasHistory) {
        if (!hasHistory) null
        else {
            ExecutionScoreCalculator.calculateForDate(
                date = today,
                habits = activeHabits,
                logsForDate = allLogs.filter { it.dateIso == today.toString() },
                tasksForDate = allTasks.filter { it.dateIso == today.toString() },
                journalEntriesForDate = journalEntries.filter { it.dateIso == today.toString() },
                trackerLogsForDate = trackerLogs.filter { it.dateIso == today.toString() },
                weights = settings.scoreWeights,
                today = today
            ).totalScore
        }
    }
    val totalFocusMinutes = remember(focusSessions) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions).totalMinutes
    }

    var showEditName by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cyberpunk Identity Hero Card
        item(key = "neon_profile_identity") {
            val neonPhase4 = LocalPhase4Actions.current
            val neonMaxAura = neonPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlassCard(
                    cornerRadius = 20.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.cyan, palette.magenta))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        NeonCyberCityHeaderArt(modifier = Modifier.matchParentSize())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val avatarShape = CyberChamferShape(cutDp = 12.dp, topLeftCut = true, topRightCut = false, bottomRightCut = true, bottomLeftCut = false)
                            MaxAuraAvatarFrame(
                                enabled = neonMaxAura,
                                size = 76.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(avatarShape)
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(listOf(palette.cyan, palette.magenta)),
                                            shape = avatarShape
                                        )
                                        .clickable {
                                            haptics.buttonPress()
                                            neonPhotoController.openActionMenu()
                                        }
                                ) {
                                    val bmp = avatarBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = stringResource(R.string.a11y_profile_photo),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        NeonCyberExecutorAvatar()
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable { showEditName = true }
                                ) {
                                    Text(
                                        text = settings.userName.ifBlank { "Executor" },
                                        fontFamily = ExecutingFonts.ManropeFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_name), tint = palette.cyan, modifier = Modifier.size(16.dp))
                                }
                                Text(stringResource(R.string.ui_build_execute_stay_locked_in),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NeonBadgeChip(
                                        text = "${currentBestStreak}D STREAK",
                                        accent = palette.flameOrange
                                    )
                                    NeonBadgeChip(
                                        text = "${totalFocusMinutes / 60}H ${totalFocusMinutes % 60}M FOCUS",
                                        accent = palette.lime
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = neonPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = neonPhase4?.featuredBadgeRank,
                    maxAuraActive = neonMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // Appearance
        item(key = "neon_settings_appearance") {
            NeonSectionHeader(title = "APPEARANCE")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_dark_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.withUnifiedDarkMode(v) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.cyan), checkedTrackColor = palette.cyan)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Palette,
                        accent = palette.magenta,
                        title = "Theme & Appearance",
                        trailingText = "",
                        onClick = onOpenAppearanceStudio
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.cyan)
                            Column {
                                Text(stringResource(R.string.ui_lite_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_simplify_glow_glass_for_speed), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.liteMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(liteMode = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.cyan), checkedTrackColor = palette.cyan)
                        )
                    }
                }
            }
        }

        // Notifications
        item(key = "neon_settings_notifications") {
            NeonSectionHeader(title = "NOTIFICATIONS")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.a11y_reminders), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = notifController.isChecked(settings),
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                notifController.setEnabled(enabled)
                                if (enabled && notifController.hasSystemPermission) onEnsureRemindersEnabled()
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF050814), checkedTrackColor = palette.lime)
                        )
                    }
                }
            }
        }

        // Focus & Behavior
        item(key = "neon_settings_focus_behavior") {
            NeonSectionHeader(title = "FOCUS & BEHAVIOR")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonProfileNavRow(
                        icon = Icons.Outlined.FlashOn,
                        accent = palette.lime,
                        title = "Focus Studio",
                        trailingText = "",
                        onClick = onOpenFocus
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_sound_effects), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_haptic_feedback), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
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
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.TrackChanges,
                        accent = palette.magenta,
                        title = "Goals",
                        trailingText = "",
                        onClick = onOpenGoals
                    )
                }
            }
        }

        // Data, Backup & About
        item(key = "neon_settings_data_about") {
            NeonSectionHeader(title = "DATA, BACKUP & ABOUT")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val neonCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
                    NeonProfileNavRow(
                        icon = Icons.Outlined.CloudQueue,
                        accent = palette.cyan,
                        title = "Account & Cloud Backup",
                        trailingText = "",
                        onClick = { neonCloudAction?.invoke() ?: onOpenBackup() }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Backup,
                        accent = palette.cyan,
                        title = "Backup & Restore",
                        trailingText = "",
                        onClick = onOpenBackup
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Settings,
                        accent = palette.inkSecondary,
                        title = "All Preferences & About",
                        trailingText = "",
                        onClick = onOpenSettings
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.cyan,
                        title = "Ranks & Rewards",
                        trailingText = "",
                        onClick = onOpenRanksAndRewards
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.AutoAwesome,
                        accent = palette.lime,
                        title = "Executing Premium",
                        trailingText = "Free",
                        onClick = onOpenPremiumPlans
                    )
                }
            }
        }

        // Bottom Genuine Telemetry Row (Execution Score | Habits Completed)
        item(key = "neon_profile_bottom_telemetry") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(palette.magenta.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.magenta)
                        }
                        Column {
                            Text(stringResource(R.string.ui_execution_score),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 9.sp,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = todayScore?.let { "$it / 100" } ?: "—",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
                NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(palette.lime.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.lime)
                        }
                        Column {
                            Text(stringResource(R.string.ui_habits_completed),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 9.sp,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = "$totalCompletedAllTime",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_profile_name), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text(stringResource(R.string.ui_display_name_2)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = draftName.trim()) }
                    showEditName = false
                }) { Text(stringResource(R.string.ui_save), color = palette.cyan) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary) }
            }
        )
    }
}

@Composable
internal fun NeonProfileNavRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    trailingText: String,
    onClick: () -> Unit
) {
    val palette = LocalNeonColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (trailingText.isNotEmpty()) {
                Text(trailingText, style = MaterialTheme.typography.labelSmall, color = palette.cyan)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}
