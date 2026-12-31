package `in`.evorez.executing.ui.screens.aura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingFonts
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Aura home editorial composition: a borderless masthead followed by an asymmetric feature
 * spread. Typography and negative space carry the hierarchy; no card chrome wraps these blocks.
 */
@Composable
internal fun AuraEditorialMasthead(
    settings: AppSettings,
    today: LocalDate,
    completedToday: Int,
    scheduledCount: Int,
    showGreetings: Boolean
) {
    val palette = LocalAuraColors.current
    val trimmedName = settings.userName.trim()
    val period = when (LocalTime.now().hour) {
        in 4..11 -> stringResource(R.string.ui_home_morning)
        in 12..16 -> stringResource(R.string.ui_home_afternoon)
        else -> stringResource(R.string.ui_home_evening)
    }
    val kicker = if (trimmedName.isNotEmpty()) "$period, $trimmedName" else period
    val headline = if (trimmedName.isNotEmpty()) "$trimmedName." else stringResource(R.string.ui_home_today_label)
    val dateline = remember(today) {
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
            .format(today).uppercase(Locale.ENGLISH)
    }
    val lead = when {
        scheduledCount == 0 -> stringResource(R.string.ui_home_lead_empty)
        completedToday >= scheduledCount -> stringResource(R.string.ui_home_lead_done)
        else -> stringResource(R.string.ui_home_lead_partial, completedToday, scheduledCount)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateline,
                fontFamily = ExecutingFonts.InterFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp,
                color = palette.inkSecondary
            )
            Text(
                text = if (scheduledCount == 0) {
                    stringResource(R.string.ui_today)
                } else {
                    "$completedToday / $scheduledCount"
                },
                fontFamily = ExecutingFonts.SourceSerif4Family,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (showGreetings) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = palette.inkMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = headline,
                fontFamily = ExecutingFonts.SourceSerif4Family,
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.1).sp,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = lead,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.75f))
    }
}

/**
 * Asymmetric, borderless agenda + progress spread. The wider column holds the day's habits and
 * tasks; the narrower column carries the editorial progress readout, inset on narrow screens so
 * the asymmetry survives at phone widths too.
 */
@Composable
internal fun AuraEditorialFeature(
    widgetCtx: AuraWidgetHostContext,
    today: LocalDate,
    scheduledToday: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>,
    completedToday: Int
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val sideBySide = maxWidth >= 540.dp
        if (sideBySide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column(modifier = Modifier.weight(0.62f)) {
                    AuraAgendaColumn(widgetCtx, today, scheduledToday, todayLogsMap)
                }
                Column(modifier = Modifier.weight(0.38f)) {
                    AuraProgressColumn(widgetCtx, scheduledToday, completedToday)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                AuraAgendaColumn(widgetCtx, today, scheduledToday, todayLogsMap)
                Box(modifier = Modifier.fillMaxWidth().padding(start = 28.dp)) {
                    AuraProgressColumn(widgetCtx, scheduledToday, completedToday)
                }
            }
        }
    }
}

@Composable
private fun AuraAgendaColumn(
    widgetCtx: AuraWidgetHostContext,
    today: LocalDate,
    scheduledToday: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>
) {
    val palette = LocalAuraColors.current
    val haptics = LocalExecutingHaptics.current
    val todayIso = remember(today) { today.toString() }
    val habits = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday
            .filter {
                HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) != HabitDayState.COMPLETED
            }
            .sortedByDescending { it.isTopThree }
            .take(4)
    }
    val tasks = remember(widgetCtx.data.allTasks, todayIso) {
        widgetCtx.data.allTasks.filter { it.dateIso == todayIso && !it.isCompleted }.take(3)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.ui_home_agenda),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
            color = palette.inkSecondary
        )
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.65f))
        habits.forEach { habit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.buttonPress()
                        widgetCtx.onOpenHabitDetail(habit.id)
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuraAgendaCheck(
                    done = false,
                    onToggle = {
                        haptics.habitCheck(true)
                        widgetCtx.onToggleHabitToday(habit)
                    }
                )
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.35f))
        }
        tasks.forEach { task ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.habitCheck(true)
                        widgetCtx.onToggleTask(task)
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuraAgendaCheck(
                    done = false,
                    onToggle = {
                        haptics.habitCheck(true)
                        widgetCtx.onToggleTask(task)
                    }
                )
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.35f))
        }
        if (habits.isEmpty() && tasks.isEmpty()) {
            Text(
                text = stringResource(R.string.ui_home_lead_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        Text(
            text = stringResource(R.string.ui_home_view_all),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.accent,
            modifier = Modifier
                .clickable {
                    haptics.buttonPress()
                    widgetCtx.onOpenHabits()
                }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun AuraAgendaCheck(done: Boolean, onToggle: () -> Unit) {
    val palette = LocalAuraColors.current
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (done) palette.accent else palette.cardSoftBg)
            .border(
                width = 1.dp,
                color = if (done) palette.accent else palette.cardBorder,
                shape = CircleShape
            )
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = stringResource(R.string.a11y_completed),
                tint = palette.inkPrimary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun AuraProgressColumn(
    widgetCtx: AuraWidgetHostContext,
    scheduledToday: List<HabitEntity>,
    completedToday: Int
) {
    val palette = LocalAuraColors.current
    val haptics = LocalExecutingHaptics.current
    val remaining = (scheduledToday.size - completedToday).coerceAtLeast(0)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.ui_home_progress_note),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
            color = palette.inkSecondary
        )
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.65f))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$completedToday",
                fontFamily = ExecutingFonts.SourceSerif4Family,
                fontSize = 46.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.4).sp,
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = "/ ${scheduledToday.size}",
                fontFamily = ExecutingFonts.SourceSerif4Family,
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal,
                color = palette.inkMuted,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.ui_home_complete),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = palette.inkMuted
            )
            Text(
                text = "$completedToday",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.mintInk
            )
        }
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.35f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.ui_home_remaining),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = palette.inkMuted
            )
            Text(
                text = "$remaining",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.inkSecondary
            )
        }
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.35f))
        Text(
            text = stringResource(R.string.ui_home_open_insights),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.accent,
            modifier = Modifier
                .clickable {
                    haptics.buttonPress()
                    widgetCtx.onOpenInsights()
                }
                .padding(vertical = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}
