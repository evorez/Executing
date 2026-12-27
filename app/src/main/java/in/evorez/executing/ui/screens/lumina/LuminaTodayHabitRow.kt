package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import android.content.ComponentName
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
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
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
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
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
internal fun LuminaCompactHabitRow(
    habit: HabitEntity,
    isDone: Boolean,
    isSkipped: Boolean = false,
    dateIso: String = LocalDate.now().toString(),
    streakDays: Int = 0,
    canComplete: Boolean = true,
    trailingExtra: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    onCheck: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val phase4Actions = LocalPhase4Actions.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = ExecutingTheme.settings.liteMode
    val iconRes = remember(habit.iconKey, habit.category, habit.name) {
        fluentHabitIconRes(habit.iconKey, habit.category, habit.name)
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isDone,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(12.dp),
        liteMode = liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardSoft.copy(alpha = 0.92f))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (habit.emoji.isNotBlank()) {
                Text(text = habit.emoji, fontSize = 15.sp)
            } else {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            trailingExtra?.invoke()
            if (canComplete) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isDone) palette.emerald else Color.Transparent)
                        .border(
                            width = if (isDone) 0.dp else 1.5.dp,
                            color = if (isDone) Color.Transparent else palette.inkMuted,
                            shape = CircleShape
                        )
                        .clickable(onClick = onCheck),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_done), tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LuminaTodayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    isDone: Boolean,
    dateIso: String = log?.dateIso ?: LocalDate.now().toString(),
    streakDays: Int = 0,
    canComplete: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onCheck: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val palette = LocalLuminaColors.current
    val phase4Actions = LocalPhase4Actions.current
    val haptics = LocalExecutingHaptics.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = ExecutingTheme.settings.liteMode
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    val progress = HabitScheduleEngine.progressFraction(habit, log)
    val visual = luminaHabitVisual(habit.iconKey, habit.colorKey, habit.name)
    val iconRes = remember(habit.iconKey, habit.category, habit.name) {
        fluentHabitIconRes(habit.iconKey, habit.category, habit.name)
    }

    val subtitle = when (habit.type) {
        HabitType.NUMERICAL -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
            val unitLabel = habit.unit.ifBlank { "times" }
            "$cur of $tgt $unitLabel"
        }
        HabitType.DURATION -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
            if (cur > 0) "$cur of $tgt min" else "$tgt min · Anytime today"
        }
        else -> {
            val rem = habit.reminderTimeMinutes ?: habit.startTimeMinutes
            if (rem != null) "Target: ${formatTime12Hour(rem)}" else habit.category
        }
    }

    val chipText = when (habit.type) {
        HabitType.DURATION -> (habit.reminderTimeMinutes ?: habit.startTimeMinutes)
            ?.let { formatTime12Hour(it) }
        HabitType.NUMERICAL -> (habit.reminderTimeMinutes ?: habit.startTimeMinutes)
            ?.let { formatTime12Hour(it) }
        else -> null
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isDone,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(14.dp),
        liteMode = liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardSoft.copy(alpha = 0.92f))
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val resolvedBadgeBg = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                colorKey = habit.colorKey,
                customColorHex = habit.customColorHex,
                isDark = palette.isDark
            )?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: visual.badgeBg
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(resolvedBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                if (habit.emoji.isNotBlank()) {
                    Text(text = habit.emoji, fontSize = 20.sp)
                } else {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (habit.type != HabitType.BOOLEAN) {
                LuminaSegmentedProgressDots(
                    fraction = progress,
                    accentColor = visual.tint,
                    segments = if (habit.type == HabitType.NUMERICAL) 6 else 4
                )
            }

            if (chipText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardSoft
                ) {
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.peachSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(11.dp))
                        Text("${streakDays}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.orange)
                    }
                }
            }

            trailingExtra?.invoke()

            if (isSkipped && canComplete && phase4Actions != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.violetSoft,
                    modifier = Modifier.clickable {
                        haptics.buttonPress()
                        phase4Actions.unskipHabit(habit, dateIso)
                    }
                ) {
                    Text(stringResource(R.string.ui_restore),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.violet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (canComplete) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isDone) palette.emerald else Color.Transparent)
                        .border(
                            width = if (isDone) 0.dp else 1.8.dp,
                            color = if (isDone) Color.Transparent else palette.inkMuted.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable(onClick = onCheck),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_done), tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
