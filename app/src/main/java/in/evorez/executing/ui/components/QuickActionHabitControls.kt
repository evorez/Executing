package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitSmartQuickActionPill(
    habit: HabitEntity,
    log: HabitLogEntity?,
    linkedTracker: PersonalTrackerEntity? = null,
    waterCupSizeMl: Int = 250,
    canComplete: Boolean = true,
    accentColor: Color = ExecutingTheme.colors.accent,
    onAccentColor: Color = ExecutingTheme.colors.onAccent,
    doneColor: Color = ExecutingTheme.colors.success,
    surfaceColor: Color = ExecutingTheme.colors.surfaceMuted,
    borderColor: Color = ExecutingTheme.colors.border,
    textColor: Color = ExecutingTheme.colors.textPrimary,
    mutedColor: Color = ExecutingTheme.colors.textTertiary,
    onToggleBoolean: () -> Unit,
    onQuickIncrement: (Double) -> Unit,
    onOpenQuickLog: () -> Unit,
    onLaunchFocus: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val haptics = LocalExecutingHaptics.current
    val isCompleted = log?.state == HabitDayState.COMPLETED
    val recorded = log?.recordedValue ?: 0.0
    val target = HabitScheduleEngine.effectiveTargetValue(habit)

    val bg by animateColorAsState(
        targetValue = when {
            !canComplete -> surfaceColor.copy(alpha = 0.55f)
            isCompleted -> doneColor
            habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> accentColor.copy(alpha = 0.14f)
            else -> surfaceColor
        },
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "quickActionBg"
    )
    val fg = when {
        !canComplete -> mutedColor
        isCompleted -> Color.White
        habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> accentColor
        else -> textColor
    }
    val stroke = when {
        !canComplete -> borderColor.copy(alpha = 0.5f)
        isCompleted -> doneColor
        habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> accentColor.copy(alpha = 0.45f)
        else -> borderColor
    }

    if (!canComplete) {
        Surface(
            modifier = modifier.clip(RoundedCornerShape(999.dp)),
            shape = RoundedCornerShape(999.dp),
            color = bg,
            border = BorderStroke(ExecutingBorders.hairline, stroke)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.a11y_locked_date),
                    tint = mutedColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        return
    }

    when (habit.type) {
        HabitType.BOOLEAN, HabitType.AVOIDANCE -> {
            Surface(
                modifier = modifier
                    .clip(RoundedCornerShape(999.dp))
                    .combinedClickable(
                        onClick = {
                            haptics.habitCheck(!isCompleted)
                            onToggleBoolean()
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onOpenQuickLog()
                        }
                    )
                    .semantics {
                        contentDescription = if (isCompleted) "Undo ${habit.name}" else "Complete ${habit.name}"
                    },
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(ExecutingBorders.hairline, stroke)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (isCompleted) Color.White else mutedColor,
                        modifier = Modifier.size(14.dp)
                    )
                    if (!isCompleted) {
                        Text(
                            text = if (habit.type == HabitType.AVOIDANCE) "Clean" else "Done",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HabitType.NUMERICAL -> {
            val step = LinkedTrackerEngine.quickStepForHabit(habit, linkedTracker, waterCupSizeMl)
            val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
            val labelText = if (isCompleted) {
                "Done"
            } else {
                val qty = LinkedTrackerEngine.formatQuantity(step, unitLabel)
                "+$qty"
            }

            Surface(
                modifier = modifier
                    .clip(RoundedCornerShape(999.dp))
                    .combinedClickable(
                        onClick = {
                            if (isCompleted) {
                                haptics.buttonPress()
                                onOpenQuickLog()
                            } else {
                                val nextVal = recorded + step
                                haptics.habitCheck(nextVal >= target)
                                onQuickIncrement(step)
                            }
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onOpenQuickLog()
                        }
                    )
                    .semantics {
                        contentDescription = if (isCompleted) {
                            "Edit ${habit.name} log"
                        } else {
                            "Add $labelText to ${habit.name}. Long press for quick log"
                        }
                    },
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(ExecutingBorders.hairline, stroke)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Outlined.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }

        HabitType.DURATION -> {
            val remainingMin = (target - recorded).toInt().coerceAtLeast(1)
            val labelText = if (isCompleted) "Done" else "${remainingMin}m"
            Surface(
                modifier = modifier
                    .clip(RoundedCornerShape(999.dp))
                    .combinedClickable(
                        onClick = {
                            haptics.buttonPress()
                            if (isCompleted) {
                                onOpenQuickLog()
                            } else if (onLaunchFocus != null) {
                                onLaunchFocus()
                            } else {
                                onOpenQuickLog()
                            }
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onOpenQuickLog()
                        }
                    )
                    .semantics {
                        contentDescription = if (isCompleted) {
                            "Edit ${habit.name} duration"
                        } else {
                            "Start Focus for ${habit.name}. Long press to log duration"
                        }
                    },
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(ExecutingBorders.hairline, stroke)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Outlined.Check else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
