package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.verticalDrag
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateTimeBlockItem
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateIso
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.sharedTaskBounds
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun TasksScreenHabitRowInner(
    habit: HabitEntity,
    selLog: HabitLogEntity?,
    done: Boolean,
    partial: Boolean,
    skipped: Boolean,
    stats: HabitStatsSummary?,
    showArchived: Boolean,
    showManageActions: Boolean,
    canCompleteDate: Boolean,
    selectedDate: LocalDate,
    today: LocalDate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onToggleTopThree: () -> Unit,
    onSkip: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenNumeric: () -> Unit,
    onToggleDone: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var showLongPressOptions by remember { mutableStateOf(false) }

    if (showLongPressOptions) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showLongPressOptions = false },
            onEdit = onEdit,
            onDetails = onOpenDetail,
            onDelete = onDelete
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedTaskBounds("task_card_${habit.id}")
            .background(colors.surface)
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = {
                    haptics.buttonPress()
                    showLongPressOptions = true
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TaskIconTile(
            iconKey = habit.iconKey,
            category = habit.category,
            emoji = habit.emoji,
            colorKey = habit.colorKey,
            customColorHex = habit.customColorHex,
            isCompleted = done,
            size = 34.dp,
            habitName = habit.name
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            val titleColor by animateColorAsState(
                targetValue = if (done) colors.textTertiary else colors.textPrimary,
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec(ExecutingTheme.motionPolicy),
                label = "taskTitleColor"
            )
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (done) TextDecoration.LineThrough else null
                ),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.sharedTaskBounds("task_title_${habit.id}")
            )
            val metaParts = buildList {
                add(habit.category)
                habit.startTimeMinutes?.let { add(formatTime12Hour(it)) }
                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                    val valNow = selLog?.recordedValue ?: 0.0
                    add("${valNow.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim())
                }
                if (stats != null) {
                    add("${stats.completionRatePercent}%")
                }
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!showArchived) {
            if (habit.reminderMode == ReminderMode.ALARM) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = stringResource(R.string.a11y_alarm),
                    tint = Color(0xFFFB7185),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            } else if (habit.reminderMode == ReminderMode.NOTIFICATION) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = stringResource(R.string.a11y_notification),
                    tint = Color(0xFF60A5FA),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            val p4 = LocalPhase4Actions.current
            val appSettings = ExecutingTheme.settings
            if (!done && !showArchived && canCompleteDate && p4 != null &&
                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
            ) {
                HabitSmartQuickActionPill(
                    habit = habit,
                    log = selLog,
                    linkedTracker = null,
                    waterCupSizeMl = appSettings.waterCupSizeMl,
                    onToggleBoolean = { onToggleDone(!done) },
                    onQuickIncrement = { delta ->
                        p4.incrementHabitQuickly(habit, selectedDate.toString(), delta)
                    },
                    onOpenQuickLog = onOpenNumeric,
                    onLaunchFocus = {
                        p4.launchFocusForHabit(habit, selLog?.recordedValue ?: 0.0)
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            val hStreak = stats?.currentStreak ?: 0
            if (hStreak > 0) {
                val flameColor = Color(0xFFFF9F43)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(flameColor.copy(alpha = if (done) 0.22f else 0.12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = flameColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${hStreak}d",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = flameColor
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }
            if (showManageActions) {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onToggleTopThree()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (habit.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = stringResource(R.string.a11y_star_priority),
                        tint = if (habit.isTopThree) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onEdit()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.a11y_edit_task),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onDelete()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.a11y_delete_task),
                        tint = colors.danger,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (showManageActions) {
            Box {
                IconButton(onClick = { onMenuOpenChange(true) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.a11y_task_options), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { onMenuOpenChange(false) },
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    containerColor = colors.surfaceElevated
                ) {
                    if (!showArchived) {
                        if (canCompleteDate) {
                            DropdownMenuItem(
                                text = { Text("Skip ${formatFriendlyDate(selectedDate, today)}") },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onSkip()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.a11y_edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                onMenuOpenChange(false)
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_duplicate)) },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                onMenuOpenChange(false)
                                onDuplicate()
                            }
                        )
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ui_move_up)) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onMoveUp()
                                }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ui_move_down)) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onMoveDown()
                                }
                            )
                        }
                    }
                    DropdownMenuItem(
                        text = { Text(if (showArchived) "Restore" else "Archive") },
                        leadingIcon = {
                            Icon(
                                if (showArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            onMenuOpenChange(false)
                            onArchive()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.a11y_delete), color = colors.danger) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            onMenuOpenChange(false)
                            onDelete()
                        }
                    )
                }
            }
        }

        if (!showArchived && canCompleteDate) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            done -> colors.success
                            partial -> colors.accentSoft
                            skipped -> colors.surfaceMuted
                            else -> colors.surfaceElevated
                        }
                    )
                    .border(
                        width = ExecutingBorders.standard,
                        color = when {
                            done -> colors.success
                            skipped -> colors.skipped
                            else -> colors.border
                        },
                        shape = CircleShape
                    )
                    .clickable {
                        val willComplete = !done
                        haptics.habitCheck(willComplete)
                        onToggleDone(willComplete)
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    done -> Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_done), tint = colors.onAccent, modifier = Modifier.size(15.dp))
                    partial -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                    skipped -> Text("–", style = MaterialTheme.typography.labelLarge, color = colors.skipped)
                }
            }
        }
    }
}
