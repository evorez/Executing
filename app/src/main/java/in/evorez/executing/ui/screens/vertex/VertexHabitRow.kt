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

internal fun VertexHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    streak: Int,
    isCompleted: Boolean,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    showEditActions: Boolean = false,
    showDetails: Boolean = true,
    canComplete: Boolean = true,
    dateIso: String = LocalDate.now().toString()
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    var showLongPressMenu by remember { mutableStateOf(false) }

    if (showLongPressMenu && onDelete != null) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showLongPressMenu = false },
            onEdit = onEdit,
            onDetails = onClick,
            onDelete = onDelete
        )
    }
    val recorded = (log?.recordedValue ?: 0.0).toInt()
    val target = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
    val subLabel = buildString {
        if (habit.type == HabitType.BOOLEAN || habit.type == HabitType.AVOIDANCE) {
            append(vertexScheduleShortLabel(habit))
        } else {
            val unitText = habit.unit.ifBlank {
                if (habit.type == HabitType.DURATION) "min" else "times"
            }
            append("$recorded/$target $unitText · ${vertexScheduleShortLabel(habit)}")
        }
        (habit.reminderTimeMinutes ?: habit.startTimeMinutes)?.let { mins ->
            append(" · ${formatTime12Hour(mins)}")
        }
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isCompleted,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(14.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBg)
                .then(
                    if (onDelete != null) {
                        Modifier.combinedClickable(
                            onClick = onClick,
                            onLongClick = {
                                haptics.buttonPress()
                                showLongPressMenu = true
                            }
                        )
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VertexCategoryTile(
                iconKey = habit.iconKey,
                category = habit.category,
                size = 40.dp,
                habitName = habit.name,
                emoji = habit.emoji,
                colorKey = habit.colorKey,
                customColorHex = habit.customColorHex
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDetails) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canComplete && !isCompleted && phase4Actions != null &&
                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
            ) {
                val todayIso = LocalDate.now().toString()
                HabitSmartQuickActionPill(
                    habit = habit,
                    log = log,
                    linkedTracker = null,
                    waterCupSizeMl = appSettings.waterCupSizeMl,
                    onToggleBoolean = onCheck,
                    onQuickIncrement = { delta ->
                        phase4Actions.incrementHabitQuickly(habit, log?.dateIso ?: todayIso, delta)
                    },
                    onOpenQuickLog = {
                        phase4Actions.openQuickLogForHabit(habit, log?.dateIso ?: todayIso)
                    },
                    onLaunchFocus = {
                        phase4Actions.launchFocusForHabit(habit, log?.recordedValue ?: 0.0)
                    }
                )
            }

            if (showDetails && streak > 0) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.flameSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.flameOrange,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${streak}d",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.flameOrange
                        )
                    }
                }
            }

            if (showEditActions) {
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.a11y_edit),
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.a11y_delete),
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (isSkipped && canComplete && phase4Actions != null) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.accentSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable {
                            haptics.buttonPress()
                            phase4Actions.unskipHabit(habit, dateIso)
                        }
                ) {
                    Text(stringResource(R.string.ui_restore),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (canComplete) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isCompleted) palette.accent else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (isCompleted) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                        .clickable(onClick = onCheck),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = stringResource(R.string.a11y_completed),
                            tint = palette.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun vertexScheduleShortLabel(habit: HabitEntity): String = when (habit.scheduleType) {
    ScheduleType.HOURLY -> "Every ${habit.intervalDays.coerceIn(1, 12)}h"
    ScheduleType.ONCE -> "Today"
    ScheduleType.DAILY -> "Daily"
    ScheduleType.WEEKLY_FREQUENCY -> "${habit.frequencyTarget}x/wk"
    ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
    ScheduleType.MONTHLY_FREQUENCY -> "${habit.frequencyTarget}x/mo"
    ScheduleType.YEARLY -> "Yearly"
    ScheduleType.EVERY_N_DAYS -> "Every ${habit.intervalDays}d"
    ScheduleType.CUSTOM -> "Custom"
}

/* -------------------------------------------------------------------------- */
/*                           3. PLAN / CALENDAR TAB                           */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalFoundationApi::class)
@Composable
