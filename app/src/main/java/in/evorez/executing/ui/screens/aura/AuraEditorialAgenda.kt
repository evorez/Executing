package `in`.evorez.executing.ui.screens.aura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.HomeBlockLabel
import `in`.evorez.executing.ui.components.HomeNumeral
import `in`.evorez.executing.ui.theme.LocalEditionDesignTokens
import `in`.evorez.executing.ui.theme.LocalEditionStateTints
import java.time.LocalDate
import java.time.LocalTime

/**
 * Phase 02 — AURA home, rebuilt as an editorial agenda with a weather-like atmosphere.
 *
 * One big serif day number anchors the page; the atmosphere line sits under it in muted ink;
 * then the day's agenda reads as a quiet table of contents. There are no cards, no widgets
 * stacked in three zones and no quote footer competing with the list — just the day and what it
 * holds, in the light edition's own warm paper palette.
 *
 * Contrast: completed rows are drawn in the edition's done tint (deep, not near-white), so the
 * light AURA palette no longer washes out checked items.
 */
@Composable
internal fun AuraEditorialAgenda(
    today: LocalDate,
    widgetCtx: AuraWidgetHostContext,
    scheduledToday: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>,
    completedToday: Int,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    /**
     * The edition-agnostic quick-access strip, passed in by the caller so it sits at the top of
     * this edition's list. Renders nothing when its actions are absent.
     */
    header: (@Composable () -> Unit)? = null
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalAuraColors.current
    val tints = LocalEditionStateTints.current
    val now = remember(today) { LocalTime.now() }
    val todayTasks = remember(widgetCtx.data.allTasks, today) {
        val iso = today.toString()
        widgetCtx.data.allTasks.filter { it.dateIso == iso }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = tokens.pagePadding,
            end = tokens.pagePadding,
            top = 12.dp,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(tokens.blockGap)
    ) {
        if (header != null) {
            item(key = "aura_smart_productivity_strip") { header() }
        }

        item(key = "aura_masthead") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = today.format(
                        java.time.format.DateTimeFormatter.ofPattern(
                            "EEEE, d MMMM",
                            java.util.Locale.getDefault()
                        )
                    ),
                    style = tokens.caption,
                    color = palette.accent
                )
                Text(
                    text = today.dayOfMonth.toString(),
                    style = tokens.display.copy(fontSize = tokens.display.fontSize * 2.4f),
                    color = palette.inkPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (scheduledToday.isEmpty()) {
                            stringResource(R.string.ui_today_s_nothing_planned)
                        } else if (completedToday >= scheduledToday.size) {
                            stringResource(R.string.ui_home_all_done)
                        } else {
                            stringResource(
                                R.string.ui_home_done_of,
                                completedToday.toString(),
                                scheduledToday.size.toString()
                            )
                        },
                        style = tokens.body,
                        color = palette.inkSecondary
                    )
                    HomeNumeral(
                        text = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}",
                        color = palette.accent
                    )
                }
            }
        }

        // The summary line above already says "Nothing planned for today" when empty; repeating
        // it under a "Planned 0" heading is the same fact twice.
        if (scheduledToday.isNotEmpty()) {
            item(key = "aura_agenda_label") {
                HomeBlockLabel(
                    text = stringResource(R.string.ui_home_today_agenda),
                    trailing = {
                        Text(
                            text = stringResource(R.string.ui_home_planned) + " " + scheduledToday.size,
                            style = tokens.caption,
                            color = palette.inkSecondary
                        )
                    }
                )
            }
            items(count = scheduledToday.size, key = { index -> "aura_agenda_${scheduledToday[index].id}" }) { index ->
                val habit = scheduledToday[index]
                val log = todayLogsMap[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
                val done = state == HabitDayState.COMPLETED
                val accentColor = when (state) {
                    HabitDayState.COMPLETED -> tints.done
                    HabitDayState.INTENTIONALLY_SKIPPED -> tints.skipped
                    HabitDayState.MISSED -> tints.missed
                    else -> palette.inkPrimary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.cornerSmall))
                        .clickable(role = Role.Button) { widgetCtx.onOpenHabitDetail(habit.id) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = (index + 1).toString().padStart(2, '0'),
                        style = tokens.numeral,
                        color = palette.inkSecondary,
                        modifier = Modifier.size(width = 26.dp, height = 18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            style = tokens.title,
                            color = if (done) accentColor else palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = when (state) {
                            HabitDayState.INTENTIONALLY_SKIPPED -> stringResource(R.string.ui_skipped)
                            HabitDayState.MISSED -> stringResource(R.string.ui_home_missed)
                            else -> ""
                        }
                        if (detail.isNotEmpty()) {
                            Text(
                                text = detail,
                                style = tokens.caption,
                                color = when (state) {
                                    HabitDayState.INTENTIONALLY_SKIPPED -> tints.skipped
                                    HabitDayState.MISSED -> tints.missed
                                    else -> palette.inkSecondary
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (done) 0.dp else 1.5.dp,
                                color = if (done) accentColor else palette.cardBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .background(if (done) accentColor else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable(role = Role.Checkbox) { widgetCtx.onToggleHabitToday(habit) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) {
                            Text(
                                text = "✓",
                                style = tokens.caption,
                                color = palette.cardBg
                            )
                        }
                    }
                }
                if (index < scheduledToday.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 40.dp)
                            .background(if (palette.isDark) palette.cardBorder.copy(alpha = 0.6f) else palette.cardBorder.copy(alpha = 0.55f))
                            .height(1.dp)
                    )
                }
            }
        }

        if (todayTasks.isNotEmpty()) {
            item(key = "aura_tasks_label") {
                HomeBlockLabel(
                    text = stringResource(R.string.ui_home_tasks),
                    trailing = {
                        Text(
                            text = todayTasks.size.toString(),
                            style = tokens.caption,
                            color = palette.accent
                        )
                    }
                )
            }
            items(count = todayTasks.size, key = { index -> "aura_task_${todayTasks[index].id}" }) { index ->
                val task = todayTasks[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.accent)
                    )
                    Text(
                        text = task.title,
                        style = tokens.body,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
