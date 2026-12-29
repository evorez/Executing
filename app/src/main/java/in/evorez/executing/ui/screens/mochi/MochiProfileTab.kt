package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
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
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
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
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MochiProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onOpenAchievements: () -> Unit,
    onOpenWidgetGallery: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).currentStreak
        } ?: 0
    }
    val totalDone = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val overallSuccess = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }

    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var avatarBitmap by remember(settings.profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }
    val photoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { path ->
            onUpdateSettings { it.copy(profilePhotoPath = path) }
        }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Centered 3D Clay Profile Avatar + Name (airier clay layout matching 1576.png + no top header 2!)
        item(key = "mochi_profile_hero") {
            val mochiPhase4 = LocalPhase4Actions.current
            val mochiMaxAura = mochiPhase4?.isMaxAuraActive == true
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    MaxAuraAvatarFrame(
                        enabled = mochiMaxAura,
                        size = 92.dp,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        MochiClayAvatarFrame(
                            profilePhotoPath = settings.profilePhotoPath,
                            userName = settings.userName,
                            size = 92.dp,
                            onClick = { photoController.openActionMenu() }
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(38.dp)
                            .clickable {
                                haptics.buttonPress()
                                onOpenSettings()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.a11y_settings), tint = palette.inkPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable {
                        nameDraft = settings.userName
                        showNameDialog = true
                    }
                ) {
                    Text(
                        text = settings.userName.ifBlank { "Builder" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_name), tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                }
                ProfileFeaturedBadgeStrip(
                    highestRank = mochiPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = mochiPhase4?.featuredBadgeRank,
                    maxAuraActive = mochiMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // 2. 3-tile Clay Lifetime Row (Streak / Done / Success matching 1576.png)
        item(key = "mochi_profile_stats") {
            val phase4Actions = LocalPhase4Actions.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(14.dp),
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                ) {
                    MochiClayFlame3D(size = 24.dp, animate = bestStreak > 0)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$bestStreak", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text(stringResource(R.string.a11y_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp), modifier = Modifier.weight(1f)) {
                    MochiClayIcon3D(iconKey = "done_green", size = 24.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$totalDone", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text(stringResource(R.string.a11y_done), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp), modifier = Modifier.weight(1f)) {
                    MochiClayIcon3D(iconKey = "target", size = 24.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$overallSuccess%", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text(stringResource(R.string.ui_success), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
            }
        }

        // 3. Appearance
        item(key = "mochi_settings_appearance") {
            Text(stringResource(R.string.ui_appearance_2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                MochiToggleRow(
                    icon = if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                    title = "Dark Mode",
                    subtitle = "Switch app light or dark theme",
                    checked = palette.isDark,
                    onCheckedChange = { dark ->
                        haptics.segmentSwitch()
                        onUpdateSettings { it.withUnifiedDarkMode(dark) }
                    }
                )
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiNavListRow(Icons.Outlined.Palette, "Appearance Studio", "Theme, widgets & visual style", onOpenAppearanceStudio)
                if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                    HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                    MochiNavListRow(Icons.Outlined.Widgets, "Widget Gallery", "Add or customize dashboard widgets", onOpenWidgetGallery)
                }
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.Bolt,
                    title = "Lite Mode",
                    subtitle = "Simplify surfaces for speed",
                    checked = settings.liteMode,
                    onCheckedChange = { enabled ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(liteMode = enabled) }
                    }
                )
            }
        }

        // 4. Notifications & Behavior
        item(key = "mochi_settings_notifications_behavior") {
            Text(stringResource(R.string.ui_notifications_behavior),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                MochiNavListRow(Icons.Outlined.NotificationsActive, "Notifications", "Manage alerts and quiet hours", onOpenNotifications)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Sound Effects",
                    subtitle = "Play sound on completion",
                    checked = settings.focusSoundEnabled,
                    onCheckedChange = { enabled ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                    }
                )
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Vibration feedback on taps",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings {
                            it.copy(
                                hapticsEnabled = enabled,
                                hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                            )
                        }
                    }
                )
            }
        }

        // 5. Data, Backup & About
        item(key = "mochi_settings_data_about") {
            Text(stringResource(R.string.ui_data_backup_about),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(vertical = 6.dp)) {
                val mochiCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
                MochiNavListRow(Icons.Outlined.CloudQueue, "Account & Cloud Backup", "", { mochiCloudAction?.invoke() ?: onOpenBackup() })
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Backup, "Data & Backup", "", onOpenBackup)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Settings, "All Settings & About", "", onOpenSettings)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", "", onOpenRanksAndRewards)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.EmojiEvents, "Achievements", "", onOpenAchievements)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.AutoAwesome, "Executing Premium", "Free", onOpenPremiumPlans)
            }
        }

        // 6. Productivity Suite
        item(key = "mochi_profile_suite") {
            Text(stringResource(R.string.ui_tools),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(vertical = 6.dp)) {
                MochiNavListRow(Icons.Outlined.TrackChanges, "Goals & Milestones", "", onOpenGoals)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Repeat, "Routines", "", onOpenRoutines)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Book, "Journal & Reflections", "", onOpenJournal)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.TrendingUp, "Personal Trackers", "", onOpenTrackers)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.AutoAwesome, "Habit Templates", "", onOpenTemplates)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                val mochiLibraryAction = LocalPhase4Actions.current?.openLibrary
                MochiNavListRow(Icons.Outlined.Book, "EXECUTING Library", "") {
                    mochiLibraryAction?.invoke()
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = palette.clayElevated,
            title = { Text(stringResource(R.string.ui_your_name_2), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.ui_display_name)) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = nameDraft.trim()) }
                    showNameDialog = false
                }) { Text(stringResource(R.string.ui_save), color = palette.purpleBottom, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary) }
            }
        )
    }
}

@Composable
internal fun MochiNavListRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.purpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.purpleBottom, modifier = Modifier.size(18.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun MochiToggleRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMochiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.purpleSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.purpleBottom, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = resolveAccentOnColor(palette.purpleBottom),
                checkedTrackColor = palette.purpleBottom
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MochiAchievementsSheet(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    bestStreak: Int,
    onDismiss: () -> Unit
) {
    val palette = LocalMochiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalCompleted = remember(allLogs) { allLogs.count { it.state == HabitDayState.COMPLETED } }
    val totalFocusMin = remember(focusSessions) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions).totalMinutes
    }

    val milestones = listOf(
        Triple("First Step", "Complete 1 habit", totalCompleted >= 1),
        Triple("7-Day Rhythm", "Reach a 7-day active streak", bestStreak >= 7),
        Triple("Consistency Builder", "Complete 25 habits total", totalCompleted >= 25),
        Triple("Deep Focus", "Log 60 minutes of focus time", totalFocusMin >= 60),
        Triple("Habit Architect", "Maintain 3+ active habits", activeHabits.size >= 3)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.claySurface,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MochiClayTrophy3D(size = 96.dp, animate = true)
            Text(stringResource(R.string.ui_achievements),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
            Text(
                text = "${milestones.count { it.third }} of ${milestones.size} real milestones unlocked",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )

            milestones.forEach { (title, desc, unlocked) ->
                MochiClayCard(
                    cornerRadius = 20.dp,
                    selectedBorder = unlocked,
                    padding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (unlocked) palette.mintSoft else palette.clayWell,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = if (unlocked) "Unlocked" else "In progress",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (unlocked) palette.mint else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
