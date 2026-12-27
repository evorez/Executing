package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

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
