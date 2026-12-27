package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
internal fun LuminaProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current

    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath) }
        } else null
    }

    val luminaPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(settings)
        if (updated.notificationsEnabled) {
            onEnsureRemindersEnabled()
        } else {
            onUpdateSettings { s -> s.copy(notificationsEnabled = false) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val luminaPhase4 = LocalPhase4Actions.current
            val luminaMaxAura = luminaPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LuminaGlassCard(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MaxAuraAvatarFrame(
                            enabled = luminaMaxAura,
                            size = 64.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(palette.violetSoft)
                                    .border(2.dp, palette.violet.copy(alpha = 0.45f), CircleShape)
                                    .clickable { luminaPhotoController.openActionMenu() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap!!.asImageBitmap(),
                                        contentDescription = stringResource(R.string.a11y_avatar),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.violet, modifier = Modifier.size(38.dp))
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = settings.userName.ifBlank { "Tap to set your name" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.inkPrimary
                            )
                        }

                        LuminaCircleIconBtn(Icons.Outlined.Edit) { showNameDialog = true }
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = luminaPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = luminaPhase4?.featuredBadgeRank,
                    maxAuraActive = luminaMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // Appearance
        item(key = "lumina_settings_appearance") {
            Text(stringResource(R.string.ui_appearance_2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = palette.violet
                            )
                            Text(stringResource(R.string.ui_dark_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = {
                                haptics.segmentSwitch()
                                onUpdateSettings { s -> s.withUnifiedDarkMode(it) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.Palette, "Appearance Studio", "Customize theme & visual style", onOpenAppearanceStudio)
                    if (palette.isDark) {
                        HorizontalDivider(color = palette.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_amoled_glow),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LuminaGlowStyle.entries.forEach { glowOption ->
                                    val selected = settings.luminaGlowStyle == glowOption
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) palette.violetSoft else palette.cardSoft)
                                            .border(
                                                width = if (selected) 1.4.dp else 1.dp,
                                                color = if (selected) palette.violet else palette.cardBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                onUpdateSettings { it.copy(luminaGlowStyle = glowOption) }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = glowOption.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) palette.inkPrimary else palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.violet)
                            Column {
                                Text(stringResource(R.string.ui_lite_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_simplify_surfaces_for_speed), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.liteMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(liteMode = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                }
            }
        }

        // Notifications
        item(key = "lumina_settings_notifications") {
            Text(stringResource(R.string.ui_notifications),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_habit_reminders), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.segmentSwitch()
                                if (enabled) {
                                    if (notifController.hasSystemPermission) {
                                        onEnsureRemindersEnabled()
                                    } else {
                                        notifController.requestEnable()
                                    }
                                } else {
                                    onUpdateSettings { s -> s.copy(notificationsEnabled = false) }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.NotificationsActive, "Reminder Schedule", "Daily briefing, quiet hours & alerts", onOpenNotifications)
                }
            }
        }

        // Focus & Behavior
        item(key = "lumina_settings_behavior") {
            Text(stringResource(R.string.ui_focus_behavior),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_sound_effects), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_haptic_feedback), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { s ->
                                    s.copy(
                                        hapticsEnabled = enabled,
                                        hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                    )
                                }
                                if (enabled) {
                                    haptics.updateConfig(true, HapticIntensity.STANDARD)
                                    haptics.buttonPress()
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.AutoAwesome, "Habit Templates", "Browse starter templates", onOpenTemplates)
                    HorizontalDivider(color = palette.divider)
                    val luminaLibraryAction = LocalPhase4Actions.current?.openLibrary
                    LuminaNavListRow(Icons.Outlined.Book, "EXECUTING Library", "Books & applied learning") {
                        luminaLibraryAction?.invoke()
                    }
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.TrackChanges, "Goals & Milestones", "Track long-term goals", onOpenGoals)
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.Book, "Journal & Reflections", "Write daily reflections", onOpenJournal)
                }
            }
        }

        // Data, Backup & About
        item(key = "lumina_settings_data_about") {
            Text(stringResource(R.string.ui_data_backup_about),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    val luminaCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
                    LuminaNavListRow(Icons.Outlined.CloudQueue, "Account & Cloud Backup", "", { luminaCloudAction?.invoke() ?: onOpenBackup() })
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Backup, "Backup & Restore", "", onOpenBackup)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Settings, "All Settings & About", "", onOpenSettings)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", "", onOpenRanksAndRewards)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.AutoAwesome, "Executing Premium", "Free", onOpenPremiumPlans)
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_your_display_name), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.ui_name)) }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings { it.copy(userName = draftName.trim()) }
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet)
                ) {
                    Text(stringResource(R.string.ui_save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
internal fun LuminaCircleIconBtn(icon: ImageVector, onClick: () -> Unit) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(palette.cardSoft)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable {
                haptics.buttonPress()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun LuminaSegmentedProgressDots(
    fraction: Float,
    accentColor: Color,
    segments: Int
) {
    val palette = LocalLuminaColors.current
    val filled = (fraction.coerceIn(0f, 1f) * segments).toInt()
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(segments) { idx ->
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (idx < filled) accentColor else palette.violetSoft)
            )
        }
    }
}

@Composable
internal fun LuminaCalendarStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier, cornerRadius = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp),
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
internal fun LuminaInsightsMiniStat(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier.height(79.dp), cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun LuminaMiniSparkline(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()
        val coords = points.mapIndexed { idx, p ->
            val x = pad + (w - pad * 2) * (idx.toFloat() / (points.size - 1).toFloat())
            val y = h - pad - (h - pad * 2) * p.coerceIn(0f, 1f)
            Offset(x, y)
        }
        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val midX = (prev.x + cur.x) / 2f
                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)))
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = coords.last())
        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = coords.last())
    }
}

@Composable
internal fun LuminaCompletionTrendChart(
    points: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 6.dp, start = 12.dp, end = 12.dp)) {
                if (points.size < 2) return@Canvas
                val w = size.width
                val h = size.height

                // Horizontal faint guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = palette.divider,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, (_, pct) ->
                    val x = w * (idx.toFloat() / (points.size - 1).toFloat())
                    val y = h - h * (pct.coerceIn(0, 100) / 100f)
                    Offset(x, y)
                }
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val cur = coords[i]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }
                val area = Path().apply {
                    addPath(path)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.25f), palette.violet.copy(alpha = 0f)))
                )
                drawPath(
                    path = path,
                    color = palette.violet,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                coords.forEach { c ->
                    drawCircle(color = palette.violet, radius = 4.dp.toPx(), center = c)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = c)
                }
            }

            // Percentage labels across top
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val maxPct = points.maxOfOrNull { it.second } ?: 0
                points.forEach { (_, pct) ->
                    val isPeak = pct == maxPct && maxPct > 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPeak) palette.violet else Color.Transparent
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = if (isPeak) Color.White else palette.inkSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, (label, _) ->
                val isLast = idx == points.lastIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLast) palette.violet else Color.Transparent
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.5.sp
                        ),
                        color = if (isLast) Color.White else palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LuminaConsistencyHeatmap(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    today: LocalDate
) {
    val palette = LocalLuminaColors.current
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val offset = (4 - row) * 7 + (6 - col)
                    val date = today.minusDays(offset.toLong())
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(activeHabits, dLogs, date)
                    val rate = if (dSched.isEmpty()) 0f
                    else dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }.toFloat() / dSched.size.toFloat()

                    val cellColor = when {
                        rate >= 0.8f -> palette.violet
                        rate >= 0.5f -> palette.violet.copy(alpha = 0.55f)
                        rate > 0f -> palette.violet.copy(alpha = 0.26f)
                        else -> palette.violetSoft
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_low), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(palette.violetSoft, palette.violet.copy(alpha = 0.28f), palette.violet.copy(alpha = 0.58f), palette.violet).forEach { c ->
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
                }
            }
            Text(stringResource(R.string.ui_high), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
        }
    }
}

@Composable
internal fun LuminaNavListRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(palette.violetSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}
