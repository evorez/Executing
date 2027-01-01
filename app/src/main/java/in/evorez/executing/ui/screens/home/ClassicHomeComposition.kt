package `in`.evorez.executing.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Base Appearance home header: one compact stacked dashboard band instead of a greeting block,
 * a week card and a progress card. Date and progress share the top line; the seven-day strip
 * sits beneath a hairline inside the same surface.
 */
@Composable
internal fun ClassicCompactDashboardHeader(
    settings: `in`.evorez.executing.data.preferences.AppSettings,
    nowMinutes: Int,
    today: LocalDate,
    selectedDate: LocalDate,
    isViewingToday: Boolean,
    weekOffset: Int,
    weekDays: List<LocalDate>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    completedToday: Int,
    effectiveScheduledToday: Int,
    completionFraction: Float,
    todayRatePercent: Int?,
    topCurrentStreak: Int,
    streakScaleValue: Float,
    streakTint: Color,
    completeTint: Color,
    onSelectDate: (String) -> Unit,
    onResetToday: () -> Unit,
    onWeekOffsetChange: (Int) -> Unit,
    onOpenStreakDetails: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    val trimmedName = settings.userName.trim()
    val timeWord = when (nowMinutes / 60) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val greetingText = if (trimmedName.isNotEmpty()) "$timeWord, $trimmedName" else timeWord
    val dateLabel = remember(selectedDate, today) {
        val fmt = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)
        if (selectedDate == today) "Today · ${selectedDate.format(fmt)}" else selectedDate.format(fmt)
    }

    ExecutingCard(
        elevated = true,
        customPadding = PaddingValues(
            horizontal = ExecutingSpacing.sm,
            vertical = ExecutingSpacing.sm
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ExecutingSpacing.xs)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (settings.showGreetings) {
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ExecutingSpacing.xs)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = todayRatePercent?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (completionFraction >= 1f) completeTint else colors.textPrimary
                    )
                    Text(
                        text = if (effectiveScheduledToday == 0) {
                            "No tasks"
                        } else {
                            "$completedToday / $effectiveScheduledToday"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = streakScaleValue
                            scaleY = streakScaleValue
                        }
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(
                            if (topCurrentStreak > 0) streakTint.copy(alpha = 0.16f)
                            else colors.surfaceMuted
                        )
                        .border(
                            ExecutingBorders.hairline,
                            if (topCurrentStreak > 0) streakTint.copy(alpha = 0.45f)
                            else colors.borderSubtle,
                            RoundedCornerShape(ExecutingRadii.pill)
                        )
                        .clickable {
                            haptics.buttonPress()
                            onOpenStreakDetails()
                        }
                        .padding(horizontal = ExecutingSpacing.xs, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = stringResource(R.string.a11y_streak),
                        tint = if (topCurrentStreak > 0) streakTint else colors.textTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${topCurrentStreak}d",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (topCurrentStreak > 0) streakTint else colors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(ExecutingSpacing.xs))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        ) {
            drawRect(color = colors.borderSubtle)
            if (completionFraction > 0f) {
                drawRect(
                    color = if (completionFraction >= 1f) completeTint else colors.accent,
                    size = Size(size.width * completionFraction.coerceIn(0f, 1f), size.height)
                )
            }
        }

        Spacer(modifier = Modifier.height(ExecutingSpacing.xs))
        ExecutingHairlineDivider()
        Spacer(modifier = Modifier.height(ExecutingSpacing.xxs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val weekLabel = remember(weekDays) {
                val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
                "${weekDays.first().format(fmt)} – ${weekDays.last().format(fmt)}"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ExecutingSpacing.xs)
            ) {
                Text(
                    text = weekLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary
                )
                if (!isViewingToday || weekOffset != 0) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.accentSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                            .clickable {
                                haptics.calendarSelect()
                                onResetToday()
                            }
                    ) {
                        Text(
                            stringResource(R.string.a11y_today),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.calendarSelect()
                            onWeekOffsetChange(weekOffset - 1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "‹",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.calendarSelect()
                            onWeekOffsetChange(weekOffset + 1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(ExecutingSpacing.xxs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { d ->
                val iso = d.toString()
                val isFuture = d.isAfter(today)
                val isToday = d == today
                val isSelected = iso == selectedDate.toString()
                val daySummary = remember(allHabits, allLogs, d, today, isFuture, iso) {
                    if (isFuture) null
                    else {
                        val dLogs = allLogs.filter { it.dateIso == iso }.associateBy { it.habitId }
                        ExecutionStatsCalculator.summarizeDay(allHabits, dLogs, d, today)
                    }
                }
                val isFull = daySummary != null && daySummary.scheduledCount > 0 &&
                    daySummary.completedCount == daySummary.scheduledCount
                val isPartial = daySummary != null && daySummary.completedCount > 0 && !isFull

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(ExecutingRadii.xs))
                        .background(if (isSelected) colors.accentSoft.copy(alpha = 0.7f) else Color.Transparent)
                        .clickable {
                            haptics.calendarSelect()
                            onSelectDate(iso)
                        }
                        .padding(vertical = 5.dp)
                        .alpha(if (isFuture && !isSelected) 0.55f else 1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = when {
                            isSelected -> colors.accent
                            isToday -> colors.textPrimary
                            else -> colors.textTertiary
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isFull -> completeTint
                                    isSelected -> colors.accent
                                    isPartial -> colors.accentSoft
                                    else -> colors.surface
                                }
                            )
                            .border(
                                width = if (isToday && !isSelected) ExecutingBorders.standard else ExecutingBorders.hairline,
                                color = when {
                                    isFull -> completeTint
                                    isSelected -> colors.accent
                                    isToday -> colors.accentBorder
                                    else -> colors.border
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isFull -> Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.a11y_completed),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            else -> Text(
                                text = d.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = when {
                                    isSelected -> colors.onAccent
                                    isPartial -> colors.accent
                                    isToday -> colors.textPrimary
                                    else -> colors.textSecondary
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
