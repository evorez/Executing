package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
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
