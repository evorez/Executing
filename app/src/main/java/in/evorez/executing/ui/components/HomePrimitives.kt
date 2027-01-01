package `in`.evorez.executing.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.theme.EditionStateTints
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalEditionDesignTokens
import `in`.evorez.executing.ui.theme.LocalEditionStateTints
import java.time.LocalDate

/**
 * Phase 02 — the row, the one place a user actually touches a habit.
 *
 * Shared by all four rebuilt homes on purpose: the *tokens* make it look like CLASSIC in CLASSIC
 * and like VERTEX in VERTEX, but the interaction — one tap area, one completion affordance, one
 * state colour per state — is the same everywhere. Fourteen near-identical row implementations is
 * exactly the debt this rebuild exists to remove.
 *
 * States are read from [HabitScheduleEngine.resolveDayState], not from a boolean, so a skipped or
 * missed day renders as itself instead of hiding inside "not done".
 */
@Composable
fun HomeHabitRow(
    habit: HabitEntity,
    state: HabitDayState,
    onClick: () -> Unit,
    onToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true
) {
    val tokens = LocalEditionDesignTokens.current
    val tints = LocalEditionStateTints.current
    val colors = ExecutingTheme.colors
    val isDone = state == HabitDayState.COMPLETED
    val isSkipped = state == HabitDayState.INTENTIONALLY_SKIPPED
    val isMissed = state == HabitDayState.MISSED
    val stateTint = when (state) {
        HabitDayState.COMPLETED -> tints.done
        HabitDayState.INTENTIONALLY_SKIPPED -> tints.skipped
        HabitDayState.MISSED -> tints.missed
        HabitDayState.PARTIALLY_COMPLETED -> tints.pending
        else -> tints.pending
    }
    val titleColor = if (isDone || isSkipped) colors.textTertiary else colors.textPrimary
    val shape = RoundedCornerShape(if (tokens.rowsAsCards) tokens.cornerSmall else 0.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = tokens.rowHeight)
            .clip(shape)
            .then(
                if (tokens.rowsAsCards) {
                    Modifier.background(colors.surfaceElevated)
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .then(
                if (tokens.cardHasBorder && tokens.rowsAsCards) {
                    Modifier.border(1.dp, colors.borderSubtle, shape)
                } else {
                    Modifier
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TaskIconTile(
            iconKey = habit.iconKey,
            category = habit.category,
            isCompleted = isDone,
            size = 34.dp,
            habitName = habit.name,
            emoji = habit.emoji,
            colorKey = habit.colorKey,
            customColorHex = habit.customColorHex
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = habit.name,
                style = tokens.title,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else null
            )
            val sub = detail ?: habitDetailLine(habit, state)
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = tokens.body.copy(fontWeight = FontWeight.Normal),
                    color = if (isMissed) stateTint else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (onToggle != null) {
            val checkLabel = stringResource(R.string.a11y_complete_task, habit.name)
            val completedWord = stringResource(R.string.a11y_completed)
            val stateLabel = if (isDone) "$checkLabel — $completedWord" else checkLabel
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isDone) stateTint else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (isDone) stateTint else if (isSkipped) tints.skipped else colors.border,
                        shape = CircleShape
                    )
                    .clickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle)
                    .semantics { contentDescription = stateLabel },
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/** One-line supporting copy for a habit row, built from the habit's own shape. */
internal fun habitDetailLine(habit: HabitEntity, state: HabitDayState): String = when {
    state == HabitDayState.INTENTIONALLY_SKIPPED -> "Skipped"
    state == HabitDayState.MISSED -> "Missed"
    else -> buildString {
        when {
            habit.unit.isNotEmpty() && habit.targetValue > 1.0 -> {
                append(formatTarget(habit.targetValue))
                append(" ")
                append(habit.unit)
            }
            habit.unit == "min" && habit.durationMinutes > 0 -> {
                append(habit.durationMinutes)
                append(" min")
            }
            habit.durationMinutes > 0 && habit.type.name == "DURATION" -> {
                append(habit.durationMinutes)
                append(" min")
            }
            habit.category.isNotEmpty() -> append(habit.category)
        }
    }
}

private fun formatTarget(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)

/**
 * The completion ring, shared shape but token-driven size and stroke. Used large by CLASSIC and
 * NEON, and small in a VERTEX stat cell.
 */
@Composable
fun HomeCompletionRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    stroke: Dp = 8.dp,
    trackColor: Color = ExecutingTheme.colors.surfaceMuted,
    progressColor: Color = ExecutingTheme.colors.accent,
    content: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
            val strokePx = stroke.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
        content()
    }
}

/** The overline label used above a block of rows. */
@Composable
fun HomeBlockLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalEditionDesignTokens.current
    val colors = ExecutingTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = tokens.caption,
            color = colors.textTertiary
        )
        trailing?.invoke()
    }
}

/** A quiet, non-interactive separator that matches the edition's row language. */
@Composable
fun HomeDivider(modifier: Modifier = Modifier) {
    val tokens = LocalEditionDesignTokens.current
    if (tokens.rowsAsCards) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 58.dp)
            .height(1.dp)
            .background(ExecutingTheme.colors.borderSubtle)
    )
}

/** Right-aligned tabular count, used in headers and matrix cells. */
@Composable
fun HomeNumeral(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ExecutingTheme.colors.textSecondary
) {
    val tokens = LocalEditionDesignTokens.current
    Text(
        text = text,
        style = tokens.numeral,
        color = color,
        modifier = modifier
    )
}

/** A habit's resolved state for a given date, from the schedule engine. */
internal fun resolvedState(
    habit: HabitEntity,
    date: LocalDate,
    log: (`in`.evorez.executing.data.db.HabitLogEntity)?,
    today: LocalDate
): HabitDayState = HabitScheduleEngine.resolveDayState(habit, date, log, today)

/** Shared "nothing here yet" line, used by every edition's empty state. */
@Composable
fun HomeEmptyLine(text: String, modifier: Modifier = Modifier) {
    val colors = ExecutingTheme.colors
    Text(
        text = text,
        style = LocalEditionDesignTokens.current.body,
        color = colors.textTertiary,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

/** Spacer alias so screens read `HomeGap(8.dp)` instead of `Spacer(height)`. */
@Composable
fun HomeGap(width: Dp = 0.dp, height: Dp = 0.dp) {
    Spacer(modifier = Modifier.width(width).height(height))
}

/** Alpha helper for a disabled row without changing its colour identity. */
internal fun Modifier.rowDim(enabled: Boolean): Modifier = if (enabled) this else this.alpha(0.55f)

/** Convenience so a screen can read the tint set once. */
@Composable
internal fun stateTints(): EditionStateTints = LocalEditionStateTints.current
