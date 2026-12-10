package com.executing.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitStats
import com.executing.app.core.evorezMonthSummary
import com.executing.app.core.hasHabitActivity
import com.executing.app.core.mondayFirstMonthGrid
import com.executing.app.data.AppContainer
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.MonthPickerPopover
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.components.StatTile
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    container: AppContainer,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val today = remember { LocalDate.now() }
    val grid = remember(month) { mondayFirstMonthGrid(month) }
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(month) {
        dao.observeHabitLogs(grid.first().toEpochDay(), grid.last().toEpochDay())
    }.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    if (habitsReady == null || logsReady == null) {
        Column(
            modifier
                .fillMaxSize()
                .padding(
                    start = EvoTokens.ScreenPadding,
                    end = EvoTokens.ScreenPadding,
                    top = EvoTokens.Space8,
                    bottom = EvoTokens.ScrollEndClearance,
                ),
        ) {
            CalendarMonthBar(month = month, onMonthChange = onMonthChange, onToday = { onMonthChange(YearMonth.from(today)) })
            Spacer(Modifier.height(EvoTokens.CardGap))
            BlankLoadingCard()
        }
        return
    }
    val habits = habitsReady.value
    val logs = logsReady.value
    val doneByDay = remember(logs) { HabitStats.doneIdsByDay(logs) }
    val summary = remember(habits, logs, month, today) {
        evorezMonthSummary(habits, logs, month, today)
    }
    var selectedDate by rememberSaveable(month) { mutableStateOf(today) }
    val tokens = LocalExecutingTokens.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EvoTokens.ScreenPadding,
            end = EvoTokens.ScreenPadding,
            top = EvoTokens.Space8,
            bottom = EvoTokens.ScrollEndClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(EvoTokens.CardGap),
    ) {
        item(key = "calendar-month-bar") {
            CalendarMonthBar(
                month = month,
                onMonthChange = onMonthChange,
                onToday = { onMonthChange(YearMonth.from(today)) },
            )
        }
        item(key = "calendar-grid") {
            EvoCard(contentPadding = 6.dp) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                            Text(
                                label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    grid.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                val inMonth = YearMonth.from(day) == month
                                val active = hasHabitActivity(habits, doneByDay, day.toEpochDay())
                                val selected = day == selectedDate || day == today
                                CalendarDayCell(
                                    date = day,
                                    inMonth = inMonth,
                                    activity = active,
                                    selected = selected,
                                    today = day == today,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        selectedDate = day
                                        onDaySelected(day)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "calendar-summary") {
            Column(Modifier.fillMaxWidth()) {
                SectionTitle("Monthly Summary")
                Spacer(Modifier.height(EvoTokens.Space8))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                    StatTile(
                        value = "${summary.completionPercent}%",
                        caption = "Completion",
                        icon = LucideIcons.ChartNoAxesColumnIncreasing,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        value = "${summary.bestStreak}",
                        caption = "Best Streak",
                        icon = LucideIcons.Flame,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        value = "${summary.activeHabitsThisMonth}",
                        caption = "Active This Month",
                        icon = LucideIcons.ListChecks,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item(key = "calendar-legend") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).background(tokens.success, CircleShape))
                Spacer(Modifier.size(7.dp))
                Text(
                    "Activity logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.size(16.dp))
                Box(
                    Modifier
                        .size(13.dp)
                        .background(tokens.accent, RoundedCornerShape(4.dp)),
                )
                Spacer(Modifier.size(7.dp))
                Text(
                    "Today / selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthBar(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onToday: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(contentPadding = 4.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Previous month", tint = tokens.textPrimary)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                MonthPickerPopover(month = month, onMonthSelected = onMonthChange)
            }
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
                Icon(LucideIcons.ChevronRight, contentDescription = "Next month", tint = tokens.textPrimary)
            }
            TextButton(onClick = onToday, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Today", color = tokens.accentText)
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    inMonth: Boolean,
    activity: Boolean,
    selected: Boolean,
    today: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val description = buildString {
        append(DateLedger.formatDate(date))
        if (today) append(", today")
        if (!inMonth) append(", outside this month")
        append(if (activity) ", activity logged" else ", no activity")
        if (selected) append(", selected")
    }
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(EvoTokens.ControlRadius))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .background(
                    if (selected) tokens.accent else androidx.compose.ui.graphics.Color.Transparent,
                    RoundedCornerShape(EvoTokens.ControlRadius),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = NumericFont,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> tokens.onAccent
                    inMonth -> tokens.textPrimary
                    else -> tokens.textMuted.copy(alpha = 0.55f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(5.dp)
                .background(
                    if (activity) tokens.success else androidx.compose.ui.graphics.Color.Transparent,
                    CircleShape,
                ),
        )
    }
}