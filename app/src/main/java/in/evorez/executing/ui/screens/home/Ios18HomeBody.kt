package `in`.evorez.executing.ui.screens.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ios.Ios18ActionPill
import `in`.evorez.executing.ui.components.ios.Ios18BodyText
import `in`.evorez.executing.ui.components.ios.Ios18DeltaPill
import `in`.evorez.executing.ui.components.ios.Ios18Eyebrow
import `in`.evorez.executing.ui.components.ios.Ios18FrostedCard
import `in`.evorez.executing.ui.components.ios.Ios18Glass
import `in`.evorez.executing.ui.components.ios.Ios18MetaText
import `in`.evorez.executing.ui.components.ios.Ios18PillChip
import `in`.evorez.executing.ui.components.ios.Ios18ProgressBar
import `in`.evorez.executing.ui.components.ios.Ios18ScoreRing
import `in`.evorez.executing.ui.components.ios.Ios18StatCard
import `in`.evorez.executing.ui.theme.Ios18Palette
import `in`.evorez.executing.ui.theme.Ios18Type
import `in`.evorez.executing.ui.theme.Ios18Glass
import `in`.evorez.executing.ui.components.ios.Ios18WeeklyBars
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * The iOS 18 base-appearance Home body (CLASSIC only).
 *
 * Reads only what the caller passes in, so the screen keeps owning all the business logic. Order
 * follows the owner's reference: greeting + date → calendar strip → Execution Score ring → NEXT UP
 * banner → quick pills → Weekly Activity → micro-cards (Water, Focus Session).
 */
@Composable
internal fun Ios18HomeBody(
    palette: Ios18Palette,
    settingsGreetingEnabled: Boolean,
    greetingText: String,
    selectedDate: LocalDate,
    today: LocalDate,
    weekDays: List<LocalDate>,
    completedCount: Int,
    scheduledCount: Int,
    todayRatePercent: Int?,
    scorePercent: Int?,
    scoreDeltaPercent: Int?,
    streakDays: Int,
    weeklyActivity: List<Float>,
    nextUpTitle: String,
    nextUpSubtitle: String,
    focusPaused: Boolean,
    waterCups: Int,
    waterTargetCups: Int,
    focusMinutes: Int,
    focusGoalMinutes: Int,
    hasQuickActions: Boolean,
    onSelectDate: (String) -> Unit,
    onResetToday: () -> Unit,
    onOpenStreakDetails: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenStats: () -> Unit,
    onQuickCapture: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenTimetable: () -> Unit,
    onDismissNextUp: (() -> Unit)?,
    onAddWater: (() -> Unit)?,
    isViewingToday: Boolean,
    bottomClearance: Dp,
    header: (@Composable () -> Unit)? = null
) {
    val haptics = LocalExecutingHaptics.current

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (header != null) {
            item(key = "ios18_home_header") { header() }
        }

        // Greeting + Today label
        item(key = "ios18_home_greeting") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (settingsGreetingEnabled) {
                        Text(
                            text = greetingText,
                            style = Ios18Type.largeTitle,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val dateLabel = if (selectedDate == today) {
                        "Today · " + selectedDate.format(
                            DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)
                        )
                    } else {
                        selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH))
                    }
                    Ios18MetaText(text = dateLabel, color = palette.slate)
                }
                if (!isViewingToday) {
                    Ios18PillChip(
                        label = stringResource(R.string.a11y_today),
                        selected = true,
                        palette = palette,
                        onClick = {
                            haptics.calendarSelect()
                            onResetToday()
                        }
                    )
                }
            }
        }

        // Calendar pill strip
        item(key = "ios18_home_week") {
            Ios18FrostedCard(palette = palette, shadowElevation = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        val prev = day.isBefore(today)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) palette.violet else Color.Transparent)
                                .clickable {
                                    haptics.calendarSelect()
                                    onSelectDate(day.toString())
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(1),
                                style = Ios18Type.eyebrow,
                                color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.slateSoft
                            )
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = Ios18Type.cardTitle.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) Color.White else palette.ink
                            )
                            if (isToday && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.emerald)
                                )
                            } else if (prev && !isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.emerald.copy(alpha = 0.7f),
                                    modifier = Modifier.size(9.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(9.dp))
                            }
                        }
                    }
                }
            }
        }

        // Execution Score card
        item(key = "ios18_home_score") {
            Ios18FrostedCard(palette = palette, large = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val pct = scorePercent ?: todayRatePercent ?: 0
                    Ios18ScoreRing(
                        progress = pct / 100f,
                        value = pct.toString(),
                        suffix = null,
                        palette = palette,
                        diameter = 92.dp,
                        stroke = 10.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_ios_execution_score),
                            style = Ios18Type.cardTitle,
                            color = palette.ink
                        )
                        Ios18MetaText(
                            text = when {
                                pct >= 80 -> stringResource(R.string.ui_ios_execution_score_excellent)
                                pct >= 50 -> stringResource(R.string.ui_ios_execution_score_good)
                                else -> stringResource(R.string.ui_ios_execution_score_building)
                            },
                            color = palette.slate
                        )
                        val delta = scoreDeltaPercent
                        if (delta != null && delta != 0) {
                            Ios18DeltaPill(
                                text = stringResource(
                                    R.string.ui_ios_vs_last_week,
                                    (if (delta > 0) "+" else "") + delta + "%"
                                ),
                                palette = palette
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Ios18MetaText(
                        text = stringResource(R.string.ui_ios_tasks_completed, completedCount, scheduledCount),
                        color = palette.slate,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(Ios18Glass.pillShape)
                            .background(palette.amberSoft.copy(alpha = 0.5f))
                            .clickable { haptics.buttonPress(); onOpenStreakDetails() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.amber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (streakDays == 1) {
                                stringResource(R.string.ui_ios_streak_days, streakDays)
                            } else {
                                stringResource(R.string.ui_ios_streak_days_plural, streakDays)
                            },
                            style = Ios18Type.caption,
                            color = palette.amber
                        )
                    }
                }
                Ios18ProgressBar(
                    fraction = if (scheduledCount <= 0) 0f else completedCount.toFloat() / scheduledCount
                )
            }
        }

        // NEXT UP — paused focus or smart next action
        if (nextUpTitle.isNotBlank()) {
            item(key = "ios18_home_next_up") {
                Ios18FrostedCard(palette = palette, shadowElevation = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Ios18Eyebrow(
                            text = if (focusPaused) {
                                stringResource(R.string.ui_ios_next_up) + " · " + stringResource(R.string.ui_ios_next_up_paused_focus)
                            } else {
                                stringResource(R.string.ui_ios_next_up)
                            },
                            color = palette.violet
                        )
                        if (onDismissNextUp != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { haptics.tabSelect(); onDismissNextUp() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = palette.slateSoft,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Ios18BodyText(
                        text = nextUpTitle,
                        color = palette.ink,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (nextUpSubtitle.isNotBlank()) {
                        Ios18MetaText(text = nextUpSubtitle, color = palette.slate)
                    }
                    Ios18ActionPill(
                        label = if (focusPaused) {
                            stringResource(R.string.ui_ios_resume_focus)
                        } else {
                            stringResource(R.string.ui_ios_record)
                        },
                        palette = palette,
                        onClick = {
                            haptics.buttonPress()
                            onOpenFocus()
                        },
                        leading = Icons.Outlined.PlayArrow
                    )
                }
            }
        }

        // Quick pills
        if (hasQuickActions) {
            item(key = "ios18_home_quick") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Ios18PillChip(
                        label = stringResource(R.string.ui_ios_quick_capture_short),
                        selected = false,
                        palette = palette,
                        onClick = { haptics.buttonPress(); onQuickCapture() },
                        leading = Icons.Outlined.Add,
                        modifier = Modifier.weight(1f)
                    )
                    Ios18PillChip(
                        label = stringResource(R.string.ui_ios_inbox),
                        selected = false,
                        palette = palette,
                        onClick = { haptics.buttonPress(); onOpenInbox() },
                        leading = Icons.Outlined.Inbox,
                        modifier = Modifier.weight(1f)
                    )
                    Ios18PillChip(
                        label = stringResource(R.string.ui_ios_timetable),
                        selected = false,
                        palette = palette,
                        onClick = { haptics.buttonPress(); onOpenTimetable() },
                        leading = Icons.Outlined.CalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Weekly Activity
        item(key = "ios18_home_activity") {
            Ios18FrostedCard(palette = palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.ui_ios_weekly_activity),
                        style = Ios18Type.cardTitle,
                        color = palette.ink
                    )
                    Ios18MetaText(
                        text = todayRatePercent?.let { "$it%" } ?: stringResource(R.string.ui_ios_average),
                        color = palette.slateSoft
                    )
                }
                Ios18WeeklyBars(values = weeklyActivity, palette = palette)
            }
        }

        // Micro-cards: Water + Focus Session
        item(key = "ios18_home_micro") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Ios18StatCard(
                    palette = palette,
                    value = stringResource(R.string.ui_ios_water_cups, waterCups, waterTargetCups),
                    caption = stringResource(R.string.ui_ios_water),
                    glyph = Icons.Outlined.WaterDrop,
                    glyphTint = palette.indigo,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onAddWater != null) Modifier.clickable { onAddWater() } else Modifier
                        )
                )
                Ios18StatCard(
                    palette = palette,
                    value = stringResource(R.string.ui_ios_focus_minutes, focusMinutes, focusGoalMinutes),
                    caption = stringResource(R.string.ui_ios_focus_session),
                    glyph = Icons.Outlined.PlayArrow,
                    glyphTint = palette.violet,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { haptics.buttonPress(); onOpenFocus() }
                )
            }
        }

        item(key = "ios18_home_tail") {
            Ios18MetaText(
                text = stringResource(R.string.ui_ios_focus_tab) + " · " + stringResource(R.string.ui_ios_insights_tab),
                color = palette.slateSoft,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Small helper: a bar value from a fraction, clamped for the weekly strip. */
internal fun ios18BarValue(done: Int, total: Int): Float =
    if (total <= 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0.08f, 1f)
