package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.sharedTaskBounds
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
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
