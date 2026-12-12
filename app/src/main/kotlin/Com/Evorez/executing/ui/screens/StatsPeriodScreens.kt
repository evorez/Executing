package Com.Evorez.executing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.evorezMonthSummary
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.ui.components.BlankLoadingCard
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.EvoMonthNavigator
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.components.EvoSectionCard
import Com.Evorez.executing.ui.components.StatTile
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import java.time.LocalDate
import java.time.YearMonth

/** Month/Year overview for the Insights period switch. Both ranges come from Room. */
@Composable
internal fun StatsPeriodOverview(
    period: Int,
    container: AppContainer,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    /** True = a section inside the Insights scroll: no navigator, no padding, no scrolling. */
    embedded: Boolean = false,
) {
    if (period == 1) {
        MonthOverview(container, month, onMonthChange, onOpenCalendar, modifier, embedded)
    } else {
        YearOverview(container, month, onMonthChange, modifier, embedded)
    }
}

/** The year navigator shown above the Insights scroll while the Year period is selected. */
@Composable
internal fun EvoYearNavigator(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = modifier, contentPadding = EvoTokens.Space4) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonthChange(month.minusYears(1)) }) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Previous year", tint = tokens.textPrimary)
            }
            Text(
                month.year.toString(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = LocalNumericFontFamily.current,
                color = tokens.textPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(onClick = { onMonthChange(month.plusYears(1)) }) {
                Icon(LucideIcons.ChevronRight, contentDescription = "Next year", tint = tokens.textPrimary)
            }
        }
    }
}

@Composable
private fun MonthOverview(
    container: AppContainer,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier,
    embedded: Boolean = false,
) {
    val dao = container.database.dao()
    val bounds = DateLedger.monthBounds(month)
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(bounds.first, bounds.last) {
        dao.observeHabitLogs(bounds.first, bounds.last)
    }.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val today = remember { LocalDate.now() }
    Column(
        modifier = if (embedded) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxSize()
                .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
        },
    ) {
        if (!embedded) {
            EvoMonthNavigator(month, onMonthChange, onOpenCalendar = onOpenCalendar)
            Spacer(Modifier.height(EvoTokens.Space8))
        }
        if (habitsReady == null || logsReady == null) {
            BlankLoadingCard()
            return@Column
        }
        if (month.isAfter(YearMonth.from(today))) {
            EvoCard {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        "This period hasn't started",
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalExecutingTokens.current.textPrimary,
                    )
                    Spacer(Modifier.height(EvoTokens.Space4))
                    Text(
                        "This month is still ahead, so there is nothing to report yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalExecutingTokens.current.textSecondary,
                    )
                }
            }
            return@Column
        }
        val habits = habitsReady.value
        val logs = logsReady.value
        val summary = remember(habits, logs, month, today) {
            evorezMonthSummary(habits, logs, month, today)
        }
        val overview = remember(habits, logs, month, today) {
            habitOverviewForMonth(habits, logs, month, today)
        }
        Column(
            if (embedded) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                StatTile(
                    value = "${summary.completionPercent}%",
                    caption = "Completion",
                    modifier = Modifier.weight(1f).evoGeometry("stats-month-completion"),
                )
                StatTile(
                    value = "${summary.bestStreak}",
                    caption = "Best Streak",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = "${summary.activeHabitsThisMonth}",
                    caption = "Active Habits",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(EvoTokens.CardGap))
            EvoSectionCard(
                title = "Monthly execution",
                subtitle = "Completed scheduled habits in ${DateLedger.formatMonth(month)}.",
            ) {
                ProgressLine(summary.completionPercent)
            }
            Spacer(Modifier.height(EvoTokens.CardGap))
            EvoSectionCard(
                title = "Habit consistency",
                subtitle = "Archived habits keep the history they earned.",
            ) {
                if (overview.isEmpty()) {
                    Text(
                        "No habits are active in this month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalExecutingTokens.current.textSecondary,
                    )
                } else {
                    overview.forEachIndexed { index, row ->
                        HabitOverviewLine(row)
                        if (index != overview.lastIndex) Spacer(Modifier.height(EvoTokens.Space8))
                    }
                }
            }
            if (!embedded) {
                Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("stats-end"))
            }
        }
    }
}

@Composable
private fun YearOverview(
    container: AppContainer,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier,
    embedded: Boolean = false,
) {
    val dao = container.database.dao()
    val year = month.year
    val yearStart = remember(year) { LocalDate.of(year, 1, 1) }
    val yearEnd = remember(year) { LocalDate.of(year, 12, 31) }
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(year) {
        dao.observeHabitLogs(yearStart.toEpochDay(), yearEnd.toEpochDay())
    }.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val today = remember { LocalDate.now() }
    val summaries = remember(habitsReady?.value, logsReady?.value, year, today) {
        val habits = habitsReady?.value ?: return@remember emptyList()
        val logs = logsReady?.value ?: return@remember emptyList()
        List(12) { index ->
            val current = YearMonth.of(year, index + 1)
            current to evorezMonthSummary(habits, logs, current, today)
        }
    }
    Column(
        modifier = if (embedded) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxSize()
                .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
        },
    ) {
        if (!embedded) {
            EvoYearNavigator(month = month, onMonthChange = onMonthChange)
            Spacer(Modifier.height(EvoTokens.Space8))
        }
        if (habitsReady == null || logsReady == null) {
            BlankLoadingCard()
            return@Column
        }
        if (month.year > today.year) {
            EvoCard {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        "This period hasn't started",
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalExecutingTokens.current.textPrimary,
                    )
                    Spacer(Modifier.height(EvoTokens.Space4))
                    Text(
                        "This year is still ahead, so there is nothing to report yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalExecutingTokens.current.textSecondary,
                    )
                }
            }
            return@Column
        }
        val elapsed = summaries.filter { (summaryMonth, _) -> !summaryMonth.isAfter(YearMonth.from(today)) }
        val average = if (elapsed.isEmpty()) 0 else elapsed.map { it.second.completionPercent }.average().toInt()
        val bestStreak = summaries.maxOfOrNull { it.second.bestStreak } ?: 0
        val active = summaries.maxOfOrNull { it.second.activeHabitsThisMonth } ?: 0
        Column(
            if (embedded) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                StatTile(
                    value = "$average%",
                    caption = "Avg Month",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = "$bestStreak",
                    caption = "Best Streak",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = "$active",
                    caption = "Active Habits",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(EvoTokens.CardGap))
            EvoSectionCard(
                title = "$year by month",
                subtitle = "Completion uses the same scheduled-habit ledger as Month and Week.",
            ) {
                summaries.forEachIndexed { index, (summaryMonth, summary) ->
                    MonthProgressLine(
                        label = summaryMonth.month.name.take(3),
                        percent = summary.completionPercent,
                    )
                    if (index != summaries.lastIndex) Spacer(Modifier.height(EvoTokens.Space8))
                }
            }
            if (!embedded) {
                Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("stats-end"))
            }
        }
    }
}

@Composable
private fun HabitOverviewLine(row: HabitOverviewRow) {
    val tokens = LocalExecutingTokens.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${row.habit.icon} ${row.habit.title}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                "${row.percent}%",
                fontFamily = LocalNumericFontFamily.current,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.accentText,
            )
        }
        Spacer(Modifier.height(EvoTokens.Space4))
        ProgressLine(row.percent)
    }
}

@Composable
private fun MonthProgressLine(label: String, percent: Int) {
    val tokens = LocalExecutingTokens.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.padding(end = EvoTokens.Space8),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textSecondary,
        )
        ProgressLine(percent, Modifier.weight(1f))
        Text(
            "$percent%",
            modifier = Modifier.padding(start = EvoTokens.Space8),
            fontFamily = LocalNumericFontFamily.current,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun ProgressLine(percent: Int, modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxWidth()
            .height(EvoTokens.Space8)
            .clip(RoundedCornerShape(EvoTokens.PillRadius))
            .background(tokens.hairline),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                .fillMaxHeight()
                .background(tokens.accent, RoundedCornerShape(EvoTokens.PillRadius)),
        )
    }
}