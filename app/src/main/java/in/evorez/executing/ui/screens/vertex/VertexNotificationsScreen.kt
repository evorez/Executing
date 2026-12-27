package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.material.icons.outlined.WbSunny
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.isThemeDefaultAccent
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import `in`.evorez.executing.ui.theme.withResetEditionCustomization
import kotlin.math.abs
import kotlin.math.roundToInt
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun VertexNotificationsScreen(
    settings: AppSettings,
    notificationsGranted: Boolean,
    bottomClearance: Dp,
    onRequestNotifPermission: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    var showDebriefTimePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard(highlighted = true) {
                VertexSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    tint = palette.accent,
                    title = "Enable Notifications",
                    subtitle = if (notificationsGranted) "Get timely reminders and updates" else "Tap to allow standard notifications",
                    checked = settings.notificationsEnabled && notificationsGranted,
                    onCheckedChange = { enabled ->
                        if (enabled && !notificationsGranted) {
                            onRequestNotifPermission()
                        } else {
                            onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                        }
                    }
                )
            }
        }

        item {
            Text(stringResource(R.string.ui_notification_types), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        tint = palette.accent,
                        title = "Habit Reminders",
                        subtitle = "Build daily consistency",
                        checked = settings.habitRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(habitRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Schedule,
                        tint = Color(0xFFA855F7),
                        title = "Planner Reminders",
                        subtitle = "Stay on schedule",
                        checked = settings.plannerRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(plannerRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Insights,
                        tint = Color(0xFF3B82F6),
                        title = "Focus Completion Alerts",
                        subtitle = "When deep-work blocks finish",
                        checked = settings.focusCompletionAlertEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusCompletionAlertEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.StarOutline,
                        tint = Color(0xFFF59E0B),
                        title = "Daily Debrief Reminder",
                        subtitle = "Evening reflection prompt",
                        checked = settings.dailyDebriefReminderEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dailyDebriefReminderEnabled = v) } }
                    )
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDebriefTimePicker = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.ui_notification_time), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_daily_debrief_time), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Text(
                            text = "${formatTime12Hour(settings.dailyDebriefTimeMinutes)} >",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.WbSunny,
                        tint = Color(0xFFF59E0B),
                        title = "Morning Summary",
                        subtitle = formatTime12Hour(settings.morningSummaryTimeMinutes.coerceIn(0, 1439)),
                        checked = settings.morningSummaryEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(morningSummaryEnabled = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.Nightlight,
                        tint = Color(0xFF84CC16),
                        title = "Quiet Hours",
                        subtitle = "${formatTime12Hour(settings.quietHoursStartMinutes)} – ${formatTime12Hour(settings.quietHoursEndMinutes)}",
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.AutoAwesome,
                        tint = palette.accent,
                        title = "Daily Quotes",
                        subtitle = "Show daily execution prompt on Home",
                        checked = settings.showDailyQuotes,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showDailyQuotes = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    var showVertexSavedQuotes by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVertexSavedQuotes = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_saved_quotes),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${`in`.evorez.executing.domain.engine.DailyQuoteCatalog.resolveFavoriteQuotes(settings.favoriteQuoteIds).size} saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = palette.inkMuted
                        )
                    }
                    if (showVertexSavedQuotes) {
                        `in`.evorez.executing.ui.components.SavedQuotesSheet(
                            favoriteQuoteIds = settings.favoriteQuoteIds,
                            onRemoveFavorite = { quoteId ->
                                onUpdateSettings { cur ->
                                    cur.copy(favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.removeFavoriteIds(cur.favoriteQuoteIds, quoteId))
                                }
                            },
                            onDismiss = { showVertexSavedQuotes = false }
                        )
                    }
                }
            }
        }
    }

    if (showDebriefTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = settings.dailyDebriefTimeMinutes,
            onDismiss = { showDebriefTimePicker = false },
            onConfirm = { h, m ->
                onUpdateSettings { it.copy(dailyDebriefTimeMinutes = h * 60 + m) }
                showDebriefTimePicker = false
            }
        )
    }
}

/* --- 6d. Vertex Privacy & Security (1172.png Screen 5) --- */
@Composable
internal fun VertexPrivacySecurityScreen(
    settings: AppSettings,
    bottomClearance: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var lockStatusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.Lock,
                        tint = palette.accent,
                        title = "App Lock",
                        subtitle = "Protect your Executing data",
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enable ->
                            AppLockManager.requestAppLockToggle(
                                context = context,
                                activity = activity,
                                desiredEnabled = enable,
                                onUpdateSettings = onUpdateSettings,
                                onStatusMessage = { lockStatusMessage = it }
                            )
                        }
                    )
                    if (lockStatusMessage != null) {
                        Text(
                            text = lockStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExecutingTheme.colors.warning,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.VisibilityOff,
                        tint = Color(0xFF06B6D4),
                        title = "Hide Sensitive Widgets",
                        subtitle = "Mask habit names on lock screen",
                        checked = settings.hideSensitiveWidgets,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideSensitiveWidgets = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Shield,
                        tint = Color(0xFF10B981),
                        title = "Hide Notification Content",
                        subtitle = "Private reminder banners",
                        checked = settings.hideNotificationContent,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideNotificationContent = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.EditNote,
                        tint = palette.accent,
                        title = "Show Journal Previews",
                        subtitle = if (settings.appLockEnabled) "Disabled while App Lock is active" else "Preview journal snippets on calendar & timeline",
                        checked = settings.showJournalPreviews && !settings.appLockEnabled,
                        onCheckedChange = { v ->
                            if (!settings.appLockEnabled) {
                                onUpdateSettings { it.copy(showJournalPreviews = v) }
                            }
                        }
                    )
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Policy,
                        tint = Color(0xFF84CC16),
                        title = "100% Local-First Storage",
                        subtitle = "No cloud tracking or analytics"
                    ) {
                        Toast.makeText(context, "All data stays stored locally on your device.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

/* --- 6e. Vertex Data & Backup (1172.png Screen 6) --- */
@Composable
internal fun VertexDataBackupScreen(
    habitsCount: Int,
    logsCount: Int,
    bottomClearance: Dp,
    onOpenBackup: () -> Unit
) {
    val palette = LocalVertexColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard(highlighted = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.ui_local_vault), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("$habitsCount active items · $logsCount check-in logs", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenBackup,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, palette.accent),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.accentSoft, contentColor = palette.inkPrimary)
                    ) {
                        Text(stringResource(R.string.ui_open_backup_restore), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            val vertexCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.CloudQueue,
                        tint = palette.accent,
                        title = "Account & Cloud Backup",
                        subtitle = "Google Sign-In, Drive appDataFolder backup & recovery",
                        onClick = { vertexCloudAction?.invoke() ?: onOpenBackup() }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.CloudUpload,
                        tint = palette.accent,
                        title = "Backup File, Spreadsheet & Google Drive",
                        subtitle = "Create local backups or link Google Drive export",
                        onClick = onOpenBackup
                    )
                }
            }
        }
    }
}

/* --- 6g. Vertex About Executing (1172.png Screen 8) --- */
@Composable
internal fun VertexAboutScreen(
    bottomClearance: Dp,
    onOpenLicenses: () -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VertexSlantedBarsLogo(barWidth = 11.dp, barHeight = 32.dp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.ui_executing),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(stringResource(R.string.ui_version_1_6_0_vertex_edition),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
                Text(stringResource(R.string.ui_minimal_powerful_yours),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent
                )
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.EmojiEvents,
                        tint = palette.accent,
                        title = "Developer",
                        subtitle = "EVOREZ LABS"
                    ) {}
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Gavel,
                        tint = Color(0xFF06B6D4),
                        title = "Open Source Licenses",
                        subtitle = "Fonts & AndroidX libraries",
                        onClick = onOpenLicenses
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.History,
                        tint = Color(0xFFF59E0B),
                        title = "Changelog",
                        subtitle = "v1.6.0 · Vertex Special Edition"
                    ) {}
                }
            }
        }

        item {
            VertexGlassCard(highlighted = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.ui_thank_you_for_being_part_of_executing),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.inkPrimary
                    )
                }
            }
        }
    }
}

/* --- Shared Switch & Action Rows --- */
@Composable
internal fun VertexSwitchRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = if (subtitle.isBlank()) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.inkMuted,
                uncheckedTrackColor = palette.cardSoft
            )
        )
    }
}

@Composable
internal fun VertexActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}
