package com.evorez.executing.ui.widgets

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.engine.formatTimeRange12Hour
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetSize
import com.evorez.executing.domain.model.WidgetType
import com.evorez.executing.ui.components.CalendarCompletionStatus
import com.evorez.executing.ui.components.CalendarDayCellVisual
import com.evorez.executing.ui.components.UniversalCalendarStyle
import com.evorez.executing.ui.components.UniversalExpandableCalendar
import com.evorez.executing.ui.components.rememberUniversalCalendarController
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

fun WidgetSize.targetMinHeight(): Dp = when (this) {
    WidgetSize.SIZE_1X1 -> 124.dp
    WidgetSize.SIZE_2X1 -> 98.dp
    WidgetSize.SIZE_1X2 -> 212.dp
    WidgetSize.SIZE_2X2 -> 182.dp
    WidgetSize.SIZE_2X3 -> 252.dp
    WidgetSize.SIZE_2X4 -> 320.dp
}

@Composable
fun UniversalWidgetCard(
    instance: WidgetInstance,
    data: UniversalWidgetData,
    actions: UniversalWidgetActions,
    tokens: UniversalWidgetThemeTokens,
    isEditMode: Boolean,
    isPreview: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(tokens.cornerRadius)
    val bgModifier = if (tokens.useGradient) {
        Modifier.background(
            Brush.linearGradient(
                listOf(
                    tokens.gradientStart.copy(alpha = tokens.glassAlpha),
                    tokens.gradientEnd.copy(alpha = tokens.glassAlpha)
                )
            ),
            shape
        )
    } else {
        Modifier.background(tokens.surfaceColor.copy(alpha = tokens.glassAlpha), shape)
    }

    val minH = instance.size.targetMinHeight()
    val sizeModifier = if (instance.type == WidgetType.MINI_CALENDAR || instance.size.isExpandedLayout) {
        Modifier.heightIn(min = minH)
    } else {
        Modifier.heightIn(min = minH)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(sizeModifier)
            .clip(shape)
            .then(bgModifier)
            .border(1.dp, tokens.borderColor, shape)
            .then(if (tokens.reducedMotion) Modifier else Modifier.animateContentSize())
            .padding(14.dp)
    ) {
        if (instance.type == WidgetType.DECORATIVE_SPACER) {
            WidgetSpacerContent(instance, tokens, isEditMode)
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (instance.type != WidgetType.MINI_CALENDAR && instance.type != WidgetType.PERSONALIZED_GREETING) {
                    UniversalWidgetHeader(
                        instance = instance,
                        tokens = tokens,
                        isEditMode = isEditMode,
                        isPreview = isPreview,
                        onToggleExpanded = onToggleExpanded
                    )
                }

                UniversalWidgetBody(
                    instance = instance,
                    data = data,
                    actions = actions,
                    tokens = tokens,
                    interactive = !isEditMode && !isPreview
                )
            }
        }
    }
}

@Composable
private fun UniversalWidgetHeader(
    instance: WidgetInstance,
    tokens: UniversalWidgetThemeTokens,
    isEditMode: Boolean,
    isPreview: Boolean,
    onToggleExpanded: (() -> Unit)?
) {
    val title = instance.overrides.customTitle?.takeIf { it.isNotBlank() } ?: instance.type.title
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = tokens.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!isEditMode && !isPreview && instance.type.supportsCompactExpandedToggle && onToggleExpanded != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.surfaceRecessedColor)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = if (instance.isExpanded) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                    contentDescription = if (instance.isExpanded) "Compact view" else "Expanded view",
                    tint = tokens.inkTertiary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun WidgetSpacerContent(
    instance: WidgetInstance,
    tokens: UniversalWidgetThemeTokens,
    isEditMode: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (instance.size == WidgetSize.SIZE_1X2) 160.dp else 64.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isEditMode) {
            Text(
                text = "Spacer (${instance.size.shortLabel})",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkTertiary
            )
        }
    }
}

@Composable
private fun UniversalWidgetBody(
    instance: WidgetInstance,
    data: UniversalWidgetData,
    actions: UniversalWidgetActions,
    tokens: UniversalWidgetThemeTokens,
    interactive: Boolean
) {
    val today = remember { LocalDate.now() }
    val todayIso = today.toString()
    val sensitiveHidden = data.settings.hideSensitiveWidgets && data.settings.appLockEnabled
    val isExpanded = instance.isExpanded || instance.size.isExpandedLayout

    val todayStats = remember(data.activeHabits, data.allLogs, data.allTasks, data.journalEntries, data.trackerLogs, data.settings.scoreWeights, today) {
        ExecutionStatsCalculator.computeStats(
            habits = data.activeHabits,
            logs = data.allLogs,
            startDate = today,
            endDate = today,
            tasks = data.allTasks,
            journalEntries = data.journalEntries,
            trackerLogs = data.trackerLogs,
            weights = data.settings.scoreWeights,
            today = today
        )
    }

    when (instance.type) {
        WidgetType.DAILY_PROGRESS -> {
            val done = todayStats.completionSummary.completedCount
            val total = todayStats.completionSummary.scheduledCount
            val pct = todayStats.completionSummary.ratePercent ?: 0
            val fraction = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (total == 0) "—" else "$pct%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = tokens.accentColor
                    )
                    Text(
                        text = if (total == 0) "No scheduled items" else "$done / $total done",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.inkSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    color = tokens.accentColor,
                    trackColor = tokens.surfaceRecessedColor
                )
                if (isExpanded) {
                    val remaining = data.activeHabits.filter {
                        HabitScheduleEngine.isScheduledOn(it, today) &&
                            HabitScheduleEngine.resolveDayState(it, today, data.allLogs.firstOrNull { l -> l.habitId == it.id && l.dateIso == todayIso }, today) != HabitDayState.COMPLETED
                    }.take(3)
                    remaining.forEach { h ->
                        WidgetHabitRow(h, isDone = false, tokens = tokens, interactive = interactive) {
                            if (h.type == HabitType.NUMERICAL) actions.onOpenHabitNumericLog(h)
                            else actions.onToggleHabitOnDate(h, today)
                        }
                    }
                }
            }
        }

        WidgetType.TODAYS_HABITS -> {
            val todayHabits = remember(data.activeHabits, today) {
                data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
            }
            val limit = if (isExpanded) 5 else 3
            if (todayHabits.isEmpty()) {
                WidgetEmptyHint("No habits scheduled today", "Tap to create", tokens, interactive) {
                    actions.onOpenHabitCreator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayHabits.take(limit).forEach { h ->
                        val log = data.allLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }
                        val done = HabitScheduleEngine.resolveDayState(h, today, log, today) == HabitDayState.COMPLETED
                        WidgetHabitRow(h, done, tokens, interactive) {
                            if (h.type == HabitType.NUMERICAL && !done) actions.onOpenHabitNumericLog(h)
                            else actions.onToggleHabitOnDate(h, today)
                        }
                    }
                    if (todayHabits.size > limit) {
                        Text(
                            text = "+${todayHabits.size - limit} more in Tasks",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentColor,
                            modifier = if (interactive) Modifier.clickable { actions.onOpenTasks() } else Modifier
                        )
                    }
                }
            }
        }

        WidgetType.TODAYS_TASKS -> {
            val dueToday = remember(data.allTasks, todayIso) {
                data.allTasks.filter { it.dateIso == todayIso }
            }
            val onceHabits = remember(data.activeHabits, today) {
                data.activeHabits.filter { it.scheduleType == ScheduleType.ONCE && HabitScheduleEngine.isScheduledOn(it, today) }
            }
            val limit = if (isExpanded) 5 else 3
            if (dueToday.isEmpty() && onceHabits.isEmpty()) {
                WidgetEmptyHint("Clear task queue today", "Open Tasks", tokens, interactive) {
                    actions.onOpenTasks()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dueToday.take(limit).forEach { task ->
                        WidgetCheckRow(
                            label = if (sensitiveHidden) "Private Task" else task.title,
                            isDone = task.isCompleted,
                            tokens = tokens,
                            interactive = interactive
                        ) { actions.onToggleTaskComplete(task) }
                    }
                    onceHabits.take((limit - dueToday.size).coerceAtLeast(0)).forEach { h ->
                        val log = data.allLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }
                        val done = HabitScheduleEngine.resolveDayState(h, today, log, today) == HabitDayState.COMPLETED
                        WidgetHabitRow(h, done, tokens, interactive) { actions.onToggleHabitOnDate(h, today) }
                    }
                }
            }
        }

        WidgetType.EXECUTION_SCORE -> {
            val score = todayStats.periodScore.totalScore
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = score?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = tokens.accentColor
                )
                Text(
                    text = score?.let { "Weighted execution index" } ?: "Complete actions to score",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2
                )
                if (isExpanded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniChip("Habits ${todayStats.periodScore.habitScore ?: 0}%", tokens)
                        MiniChip("Focus ${todayStats.periodScore.priorityScore ?: 0}%", tokens)
                    }
                }
            }
        }

        WidgetType.CURRENT_STREAK -> {
            val topStreak = todayStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(tokens.warningColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tokens.warningColor, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "${topStreak}d",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = tokens.inkPrimary
                    )
                    Text("Active streak", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
            }
        }

        WidgetType.BEST_STREAK -> {
            val best = todayStats.habitStats.values.maxOfOrNull { it.longestStreak } ?: 0
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(tokens.accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "${best}d",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = tokens.inkPrimary
                    )
                    Text("All-time record", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
            }
        }

        WidgetType.WEEKLY_PROGRESS -> {
            val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
            val weekSummary = remember(data.activeHabits, data.allLogs, today) {
                ExecutionStatsCalculator.summarizeRange(
                    habits = data.activeHabits,
                    logs = data.allLogs,
                    startDate = today.minusDays(6),
                    endDate = today,
                    today = today,
                    includePendingAsScheduled = true
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${weekSummary.ratePercent ?: 0}%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = tokens.accentColor
                    )
                    Text(
                        text = "${weekSummary.completedCount}/${weekSummary.scheduledCount} this week",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(if (isExpanded) 72.dp else 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEach { d ->
                        val s = ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, d, d, today, true)
                        val frac = ((s.ratePercent ?: 0) / 100f).coerceIn(0.08f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (d == today) tokens.accentColor else tokens.accentColor.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }
        }

        WidgetType.MONTHLY_PROGRESS -> {
            val start = today.withDayOfMonth(1)
            val summary = remember(data.activeHabits, data.allLogs, today) {
                ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, start, today, today, true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${summary.ratePercent ?: 0}%",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = tokens.positiveColor
                )
                Text(
                    text = "${summary.completedCount} completed in ${today.month.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        WidgetType.ANNUAL_PROGRESS -> {
            val start = today.withDayOfYear(1)
            val summary = remember(data.activeHabits, data.allLogs, today) {
                ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, start, today, today, true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${summary.ratePercent ?: 0}% YTD",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = tokens.accentColor
                    )
                    Text("Day ${today.dayOfYear}", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
                LinearProgressIndicator(
                    progress = { (today.dayOfYear / 365f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = tokens.accentColor,
                    trackColor = tokens.surfaceRecessedColor
                )
            }
        }

        WidgetType.MINI_CALENDAR -> {
            val calendarController = rememberUniversalCalendarController(
                initialSelectedDate = data.selectedDate,
                initialExpanded = isExpanded
            )
            val logsByHabitDate = remember(data.allLogs) {
                data.allLogs.associateBy { it.habitId to it.dateIso }
            }
            UniversalExpandableCalendar(
                controller = calendarController,
                style = UniversalCalendarStyle(
                    containerBg = Color.Transparent,
                    containerBorder = Color.Transparent,
                    containerCornerRadius = tokens.cornerRadius,
                    titleColor = tokens.inkPrimary,
                    weekdayColor = tokens.inkTertiary,
                    navButtonBg = tokens.surfaceRecessedColor,
                    navButtonIcon = tokens.inkPrimary,
                    accent = tokens.accentColor,
                    onAccent = tokens.accentColor.contrastOnAccent(),
                    selectedBg = tokens.accentColor,
                    selectedBorder = tokens.accentColor,
                    selectedText = tokens.accentColor.contrastOnAccent(),
                    todayBorder = tokens.accentColor,
                    todayText = tokens.accentColor,
                    defaultCellBg = tokens.surfaceRecessedColor,
                    defaultCellBorder = tokens.borderColor,
                    defaultCellText = tokens.inkPrimary,
                    futureMutedText = tokens.inkTertiary,
                    allDoneBg = tokens.positiveColor.copy(alpha = 0.20f),
                    allDoneText = tokens.inkPrimary,
                    partialBg = tokens.accentColor.copy(alpha = 0.16f),
                    missedBg = tokens.warningColor.copy(alpha = 0.16f),
                    plannedBg = tokens.accentColor.copy(alpha = 0.12f),
                    primaryDotColor = tokens.positiveColor,
                    secondaryDotColor = tokens.accentColor,
                    tertiaryDotColor = tokens.warningColor,
                    showContainerCard = false,
                    useShortWeekdayLabels = true
                ),
                today = today,
                visualCacheKey = data.activeHabits to logsByHabitDate,
                dayVisualFor = { d ->
                    val iso = d.toString()
                    val scheduled = data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                    val done = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, logsByHabitDate[it.id to iso], today) == HabitDayState.COMPLETED
                    }
                    val missed = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, logsByHabitDate[it.id to iso], today) == HabitDayState.MISSED
                    }
                    val status = when {
                        scheduled.isNotEmpty() && done == scheduled.size -> CalendarCompletionStatus.ALL_DONE
                        done > 0 -> CalendarCompletionStatus.PARTIAL
                        missed > 0 && d.isBefore(today) -> CalendarCompletionStatus.MISSED
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = done > 0
                    )
                },
                onDateSelected = { picked ->
                    if (interactive) actions.onSelectCalendarDate(picked)
                }
            )
        }

        WidgetType.DAILY_GRID -> {
            val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
            val habits = data.activeHabits.take(if (isExpanded) 5 else 3)
            if (habits.isEmpty()) {
                WidgetEmptyHint("Add habits to see 7-day grid", "Add Habit", tokens, interactive) {
                    actions.onOpenHabitCreator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    habits.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = h.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                days.forEach { d ->
                                    val log = data.allLogs.firstOrNull { it.habitId == h.id && it.dateIso == d.toString() }
                                    val done = HabitScheduleEngine.resolveDayState(h, d, log, today) == HabitDayState.COMPLETED
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (done) tokens.accentColor else tokens.surfaceRecessedColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        WidgetType.HEATMAP -> {
            val totalCells = if (isExpanded) 35 else 28
            val dates = remember(today, totalCells) { (totalCells - 1 downTo 0).map { today.minusDays(it.toLong()) } }
            val cols = 7
            val rows = dates.chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { d ->
                            val cnt = data.allLogs.count { it.dateIso == d.toString() && it.recordedValue > 0.0 }
                            val alpha = when {
                                cnt == 0 -> 0f
                                cnt == 1 -> 0.35f
                                cnt == 2 -> 0.65f
                                else -> 1f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (alpha == 0f) tokens.surfaceRecessedColor else tokens.accentColor.copy(alpha = alpha))
                            )
                        }
                    }
                }
            }
        }

        WidgetType.FOCUS_TIMER -> {
            val active = data.settings.activeFocusRunning
            val mins = data.settings.defaultPomodoroWorkMin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenFocus() } else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (active) "Focus Session Live" else "${mins}m Deep Work",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = data.settings.activeFocusLabel.ifBlank { if (active) "In progress" else "Tap to start Pomodoro" },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (active) Icons.Outlined.Timer else Icons.Outlined.PlayArrow,
                        contentDescription = "Open Focus",
                        tint = tokens.accentColor.contrastOnAccent(),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        WidgetType.FOCUS_SUMMARY -> {
            val todayMins = remember(data.focusSessions, todayIso) {
                data.focusSessions.filter { it.dateIso == todayIso }.sumOf { it.elapsedSeconds } / 60
            }
            val totalCompleted = remember(data.focusSessions) { data.focusSessions.count { it.completed } }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${todayMins}m",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = tokens.accentColor
                )
                Text(
                    text = "$totalCompleted sessions logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        WidgetType.GOALS -> {
            if (data.goals.isEmpty()) {
                WidgetEmptyHint("No active goals yet", "Open Goals", tokens, interactive) { actions.onOpenGoals() }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.goals.take(if (isExpanded) 3 else 2).forEach { g ->
                        val msTotal = g.milestones.size
                        val msDone = g.milestones.count { it.isCompleted }
                        val progress = when {
                            msTotal > 0 -> msDone.toFloat() / msTotal.toFloat()
                            (g.goal.targetValue ?: 0.0) > 0.0 -> (g.goal.currentValue / (g.goal.targetValue ?: 1.0)).toFloat()
                            else -> 0f
                        }.coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.fillMaxWidth().then(if (interactive) Modifier.clickable { actions.onOpenGoals() } else Modifier),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(g.goal.title, style = MaterialTheme.typography.labelLarge, color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = tokens.accentColor)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                color = tokens.accentColor,
                                trackColor = tokens.surfaceRecessedColor
                            )
                        }
                    }
                }
            }
        }

        WidgetType.ROUTINES -> {
            if (data.routines.isEmpty()) {
                WidgetEmptyHint("No routines configured", "Open Routines", tokens, interactive) { actions.onOpenRoutines() }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.routines.take(if (isExpanded) 4 else 2).forEach { rw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.surfaceRecessedColor)
                                .then(if (interactive) Modifier.clickable { actions.onOpenRoutines() } else Modifier)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Repeat, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(15.dp))
                                Text(rw.routine.name, style = MaterialTheme.typography.labelLarge, color = tokens.inkPrimary, maxLines = 1)
                            }
                            Text("${rw.habits.size} steps", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                        }
                    }
                }
            }
        }

        WidgetType.UPCOMING_PLANS -> {
            val todayBlocks = remember(data.allBlocks, todayIso) {
                data.allBlocks.filter { it.dateIso == todayIso }.sortedBy { it.startMinutes }
            }
            if (todayBlocks.isEmpty()) {
                WidgetEmptyHint("No time blocks scheduled", "Open Calendar", tokens, interactive) { actions.onOpenCalendar() }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayBlocks.take(if (isExpanded) 4 else 2).forEach { blk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.surfaceRecessedColor)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sensitiveHidden) "Scheduled Block" else blk.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatTimeRange12Hour(blk.startMinutes, blk.endMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentColor
                            )
                        }
                    }
                }
            }
        }

        WidgetType.TOP_THREE_PRIORITIES -> {
            val topThree = remember(data.activeHabits) { data.activeHabits.filter { it.isTopThree }.take(3) }
            if (topThree.isEmpty()) {
                WidgetEmptyHint("Star up to 3 priorities in Tasks", "Open Tasks", tokens, interactive) { actions.onOpenTasks() }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topThree.forEachIndexed { idx, h ->
                        val log = data.allLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }
                        val done = HabitScheduleEngine.resolveDayState(h, today, log, today) == HabitDayState.COMPLETED
                        WidgetCheckRow(
                            label = "0${idx + 1} · ${h.name}",
                            isDone = done,
                            tokens = tokens,
                            interactive = interactive
                        ) {
                            if (h.type == HabitType.NUMERICAL && !done) actions.onOpenHabitNumericLog(h)
                            else actions.onToggleHabitOnDate(h, today)
                        }
                    }
                }
            }
        }

        WidgetType.QUICK_ACTIONS -> {
            val items = listOf(
                Triple("Habit", Icons.Outlined.Add, actions.onOpenHabitCreator),
                Triple("Focus", Icons.Outlined.Timer, actions.onOpenFocus),
                Triple("Journal", Icons.Outlined.Book, actions.onOpenJournal),
                Triple("Stats", Icons.Outlined.Flag, actions.onOpenStats)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (label, icon, act) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceRecessedColor)
                            .then(if (interactive) Modifier.clickable { act() } else Modifier)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = label, tint = tokens.accentColor, modifier = Modifier.size(18.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.inkPrimary)
                    }
                }
            }
        }

        WidgetType.DAILY_QUOTE -> {
            val quotes = listOf(
                "Discipline is choosing what you want most over what you want now.",
                "Small daily execution compounds into unstoppable momentum.",
                "Protect your morning focus before the world asks for your attention.",
                "Consistency beats intensity when intensity fades."
            )
            val chosen = quotes[today.dayOfYear % quotes.size]
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.FormatQuote, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(20.dp))
                Text(
                    text = chosen,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = tokens.inkPrimary,
                    maxLines = if (isExpanded) 5 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        WidgetType.JOURNAL_SHORTCUT -> {
            val latest = data.journalEntries.firstOrNull()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenJournal() } else Modifier),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        sensitiveHidden -> "Private journal protected"
                        latest != null -> latest.title.ifBlank { latest.content.take(72) }
                        else -> "Capture today's thoughts"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkPrimary,
                    maxLines = if (isExpanded) 4 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Open Journal →", style = MaterialTheme.typography.labelSmall, color = tokens.accentColor)
            }
        }

        WidgetType.DAILY_DEBRIEF -> {
            val doneToday = data.journalEntries.any { it.isDailyDebrief && it.dateIso == todayIso }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenDailyDebrief() } else Modifier),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (doneToday) "Completed" else "Pending",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (doneToday) tokens.positiveColor else tokens.warningColor
                )
                Text(
                    text = if (doneToday) "Evening debrief logged" else "Tap to reflect on today",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        WidgetType.MOOD_TRACKER -> {
            val moodTracker = data.trackers.firstOrNull { it.key == "mood" }
            val currentMood = moodTracker?.let { tr -> data.trackerLogs.firstOrNull { it.trackerId == tr.id && it.dateIso == todayIso }?.value?.roundToInt() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = currentMood?.let { "Mood: $it / 5" } ?: "Tap 1–5 to log mood",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.inkSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { lvl ->
                        val selected = currentMood == lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) tokens.accentColor else tokens.surfaceRecessedColor)
                                .then(
                                    if (interactive && moodTracker != null) {
                                        Modifier.clickable { actions.onLogTrackerValue(moodTracker.id, todayIso, lvl.toDouble()) }
                                    } else Modifier
                                )
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$lvl",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) tokens.accentColor.contrastOnAccent() else tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        WidgetType.SLEEP_TRACKER -> TrackerSingleCard(
            tracker = data.trackers.firstOrNull { it.key == "sleep" },
            trackerLogs = data.trackerLogs,
            todayIso = todayIso,
            fallbackUnit = "hrs",
            icon = Icons.Outlined.Bedtime,
            tokens = tokens,
            interactive = interactive,
            onQuickStep = { tr, next -> actions.onLogTrackerValue(tr.id, todayIso, next) },
            onOpen = actions.onOpenTrackers
        )

        WidgetType.WATER_TRACKER -> TrackerSingleCard(
            tracker = data.trackers.firstOrNull { it.key == "water" },
            trackerLogs = data.trackerLogs,
            todayIso = todayIso,
            fallbackUnit = "cups",
            icon = Icons.Outlined.WaterDrop,
            tokens = tokens,
            interactive = interactive,
            onQuickStep = { tr, next -> actions.onLogTrackerValue(tr.id, todayIso, next) },
            onOpen = actions.onOpenTrackers
        )

        WidgetType.ENERGY_TRACKER -> TrackerSingleCard(
            tracker = data.trackers.firstOrNull { it.key == "energy" },
            trackerLogs = data.trackerLogs,
            todayIso = todayIso,
            fallbackUnit = "/5",
            icon = Icons.Outlined.Bolt,
            tokens = tokens,
            interactive = interactive,
            onQuickStep = { tr, next -> actions.onLogTrackerValue(tr.id, todayIso, next) },
            onOpen = actions.onOpenTrackers
        )

        WidgetType.SCREEN_TIME_TRACKER -> TrackerSingleCard(
            tracker = data.trackers.firstOrNull { it.key == "screen_time" },
            trackerLogs = data.trackerLogs,
            todayIso = todayIso,
            fallbackUnit = "hrs",
            icon = Icons.Outlined.PhoneAndroid,
            tokens = tokens,
            interactive = interactive,
            onQuickStep = { tr, next -> actions.onLogTrackerValue(tr.id, todayIso, next) },
            onOpen = actions.onOpenTrackers
        )

        WidgetType.CUSTOM_TRACKER -> {
            val chosen = data.trackers.firstOrNull { it.id == instance.overrides.trackerId }
                ?: data.trackers.firstOrNull()
            TrackerSingleCard(
                tracker = chosen,
                trackerLogs = data.trackerLogs,
                todayIso = todayIso,
                fallbackUnit = chosen?.unit ?: "",
                icon = Icons.Outlined.Mood,
                tokens = tokens,
                interactive = interactive,
                onQuickStep = { tr, next -> actions.onLogTrackerValue(tr.id, todayIso, next) },
                onOpen = actions.onOpenTrackers
            )
        }

        WidgetType.HABIT_CONSISTENCY -> {
            val ranked = remember(data.activeHabits, data.allLogs, today) {
                data.activeHabits.map { h ->
                    val summary = ExecutionStatsCalculator.summarizeRange(listOf(h), data.allLogs, today.minusDays(13), today, today, true)
                    h to (summary.ratePercent ?: 0)
                }.sortedByDescending { it.second }.take(if (isExpanded) 5 else 3)
            }
            if (ranked.isEmpty()) {
                WidgetEmptyHint("Add habits to rank consistency", "Add Habit", tokens, interactive) { actions.onOpenHabitCreator() }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ranked.forEach { (h, pct) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(h.name, style = MaterialTheme.typography.labelMedium, color = tokens.inkPrimary, maxLines = 1, modifier = Modifier.weight(1f))
                            Text("$pct%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentColor)
                        }
                    }
                }
            }
        }

        WidgetType.WEEKLY_REVIEW -> {
            val latest = data.reviews.firstOrNull()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenWeeklyReview() } else Modifier),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = latest?.periodKey ?: "Week ${today.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary
                )
                Text(
                    text = latest?.reflectionText?.takeIf { it.isNotBlank() } ?: "Reflect on wins, misses & next week priorities",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2
                )
            }
        }

        WidgetType.DATE_AND_TIME -> {
            var nowTime by remember { mutableStateOf(LocalTime.now()) }
            LaunchedEffect(Unit) {
                while (true) {
                    nowTime = LocalTime.now()
                    delay(15_000L)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = nowTime.format(DateTimeFormatter.ofPattern("h:mm a")),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = tokens.inkPrimary
                )
                Text(
                    text = today.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentColor
                )
            }
        }

        WidgetType.PERSONALIZED_GREETING -> {
            val hour = LocalTime.now().hour
            val period = when {
                hour < 12 -> "Good morning"
                hour < 17 -> "Good afternoon"
                else -> "Good evening"
            }
            val name = data.settings.userName.trim().ifBlank { "Builder" }
            val body = instance.overrides.customBody?.takeIf { it.isNotBlank() }
                ?: "${todayStats.completionSummary.completedCount} of ${todayStats.completionSummary.scheduledCount} completed today"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    Text("$period, $name", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                }
                Icon(Icons.Outlined.SelfImprovement, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(22.dp))
            }
        }

        WidgetType.CUSTOM_TEXT -> {
            val body = instance.overrides.customBody?.takeIf { it.isNotBlank() }
                ?: "Tap Style in Edit Mode to write your personal rule, reminder, or focus note."
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.StickyNote2, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(18.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkPrimary,
                    maxLines = if (isExpanded) 8 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        WidgetType.CUSTOM_IMAGE -> {
            val bmp = data.avatarBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Personal Visual",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (instance.size.heightUnits >= 2) 128.dp else 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceRecessedColor),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set a profile visual", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                }
            }
        }

        WidgetType.WEEKLY_PULSE -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekDays = remember(today) { (0..6).map { monday.plusDays(it.toLong()) } }
            val logsByDate = remember(data.allLogs) { data.allLogs.groupBy { it.dateIso } }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekDays.forEach { d ->
                    val dLogs = logsByDate[d.toString()].orEmpty().associateBy { it.habitId }
                    val sched = data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                    val done = sched.count { HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED }
                    val allDone = sched.isNotEmpty() && done == sched.size
                    val partial = done > 0 && !allDone
                    val isToday = d == today
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium),
                            color = if (isToday) tokens.accentColor else tokens.inkSecondary
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        allDone -> tokens.positiveColor
                                        partial -> tokens.accentColor.copy(alpha = 0.24f)
                                        else -> tokens.surfaceRecessedColor
                                    }
                                )
                                .border(
                                    width = if (isToday) 1.5.dp else 1.dp,
                                    color = if (isToday) tokens.accentColor else tokens.borderColor,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (allDone) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            } else {
                                Text(
                                    text = d.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                    color = if (partial) tokens.accentColor else tokens.inkTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        WidgetType.CONSISTENCY_MILESTONE -> {
            val bestStreak = remember(data.activeHabits, data.allLogs, today) {
                val byHabit = data.allLogs.groupBy { it.habitId }
                data.activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).longestStreak } ?: 0
            }
            val milestoneTarget = 30
            val unlocked = bestStreak >= milestoneTarget
            val frac = (bestStreak.toFloat() / milestoneTarget.toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenStats() } else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$milestoneTarget",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.accentColor.contrastOnAccent()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (unlocked) "30-Day Champion Unlocked" else "$bestStreak / $milestoneTarget Days",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = if (unlocked) tokens.positiveColor else tokens.accentColor,
                        trackColor = tokens.surfaceRecessedColor
                    )
                }
            }
        }

        WidgetType.CATEGORY_BREAKDOWN -> {
            val byCategory = remember(data.activeHabits, data.allLogs, today) {
                val logsMap = data.allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
                data.activeHabits.groupBy { it.category.ifBlank { "General" } }.map { (cat, list) ->
                    val done = list.count { HabitScheduleEngine.resolveDayState(it, today, logsMap[it.id], today) == HabitDayState.COMPLETED }
                    Triple(cat, done, list.size)
                }.sortedByDescending { it.third }.take(if (isExpanded) 5 else 3)
            }
            if (byCategory.isEmpty()) {
                WidgetEmptyHint("No habit categories yet", "Add Habit", tokens, interactive) {
                    actions.onOpenHabitCreator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    byCategory.forEach { (cat, done, total) ->
                        val frac = if (total > 0) done.toFloat() / total.toFloat() else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary)
                                Text("$done/$total", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                color = tokens.accentColor,
                                trackColor = tokens.surfaceRecessedColor
                            )
                        }
                    }
                }
            }
        }

        WidgetType.TIME_BLOCKS_TIMELINE -> {
            val todayBlocks = remember(data.allBlocks, todayIso) {
                data.allBlocks.filter { it.dateIso == todayIso }.sortedBy { it.startMinutes }
            }
            if (todayBlocks.isEmpty()) {
                WidgetEmptyHint("No blocks scheduled today", "Plan Day", tokens, interactive) {
                    actions.onOpenCalendar()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayBlocks.take(if (isExpanded) 5 else 3).forEach { block ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.surfaceRecessedColor)
                                .then(if (interactive) Modifier.clickable { actions.onOpenCalendar() } else Modifier)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(block.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatTimeRange12Hour(block.startMinutes, block.endMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentColor
                            )
                        }
                    }
                }
            }
        }

        WidgetType.COMEBACK_COACH -> {
            val pending = remember(data.activeHabits, data.allLogs, today) {
                val logsMap = data.allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
                data.activeHabits.filter {
                    HabitScheduleEngine.isScheduledOn(it, today) &&
                        HabitScheduleEngine.resolveDayState(it, today, logsMap[it.id], today) != HabitDayState.COMPLETED
                }
            }
            val headline = if (pending.isEmpty()) {
                "All scheduled targets cleared today."
            } else {
                "Focus next on: ${pending.first().name}"
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(headline, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary)
                Text(
                    text = if (pending.isEmpty()) "Protect your streak and log a brief reflection." else "${pending.size} remaining · One small win locks in today's momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        }

        WidgetType.POMODORO_QUICK_PRESETS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("15m Sprint", "25m Focus", "50m Deep").forEach { label ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceRecessedColor)
                            .border(1.dp, tokens.borderColor, RoundedCornerShape(12.dp))
                            .then(if (interactive) Modifier.clickable { actions.onOpenFocus() } else Modifier)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentColor
                        )
                    }
                }
            }
        }

        WidgetType.WEEKLY_STREAK_LEADERBOARD -> {
            val topHabits = remember(data.activeHabits, data.allLogs, today) {
                val byHabit = data.allLogs.groupBy { it.habitId }
                data.activeHabits.map { h ->
                    h to StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak
                }.sortedByDescending { it.second }.take(if (isExpanded) 5 else 3)
            }
            if (topHabits.isEmpty()) {
                WidgetEmptyHint("Create habits to rank streaks", "Add Habit", tokens, interactive) {
                    actions.onOpenHabitCreator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topHabits.forEachIndexed { idx, (h, streak) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.surfaceRecessedColor)
                                .then(if (interactive) Modifier.clickable { actions.onOpenHabitDetail(h.id) } else Modifier)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. ${h.name}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${streak}d 🔥", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentColor)
                        }
                    }
                }
            }
        }

        WidgetType.DAILY_ENERGY_CHECKIN -> {
            val energyTracker = data.trackers.firstOrNull { it.key == "energy" }
            val moodTracker = data.trackers.firstOrNull { it.key == "mood" }
            val energyVal = energyTracker?.let { tr -> data.trackerLogs.firstOrNull { it.trackerId == tr.id && it.dateIso == todayIso }?.value }
            val moodVal = moodTracker?.let { tr -> data.trackerLogs.firstOrNull { it.trackerId == tr.id && it.dateIso == todayIso }?.value }
            val focusMins = data.focusSessions.filter { it.dateIso == todayIso }.sumOf { it.elapsedSeconds } / 60
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (interactive) Modifier.clickable { actions.onOpenTrackers() } else Modifier),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniChip("Mood ${moodVal?.toInt() ?: "—"}/5", tokens)
                MiniChip("Energy ${energyVal?.toInt() ?: "—"}/5", tokens)
                MiniChip("${focusMins}m Focus", tokens)
            }
        }

        WidgetType.DECORATIVE_SPACER -> Unit
    }
}

@Composable
private fun TrackerSingleCard(
    tracker: PersonalTrackerEntity?,
    trackerLogs: List<com.evorez.executing.data.db.TrackerLogEntity>,
    todayIso: String,
    fallbackUnit: String,
    icon: ImageVector,
    tokens: UniversalWidgetThemeTokens,
    interactive: Boolean,
    onQuickStep: (PersonalTrackerEntity, Double) -> Unit,
    onOpen: () -> Unit
) {
    val currentVal = tracker?.let { tr ->
        trackerLogs.firstOrNull { it.trackerId == tr.id && it.dateIso == todayIso }?.value
    }
    val unit = tracker?.unit?.ifBlank { fallbackUnit } ?: fallbackUnit
    val displayVal = when {
        currentVal == null -> "—"
        currentVal % 1.0 == 0.0 -> "${currentVal.toInt()} $unit"
        else -> "${String.format(Locale.getDefault(), "%.1f", currentVal)} $unit"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (interactive) Modifier.clickable { onOpen() } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = tokens.accentColor, modifier = Modifier.size(18.dp))
            Text(
                text = displayVal,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = tokens.inkPrimary
            )
        }
        if (tracker != null && interactive) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.accentColor.copy(alpha = 0.16f))
                    .clickable {
                        val next = ((currentVal ?: 0.0) + tracker.step).coerceAtMost(tracker.maxScale)
                        onQuickStep(tracker, next)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("+${tracker.step.toInt().coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentColor)
            }
        }
    }
}

@Composable
private fun WidgetHabitRow(
    habit: HabitEntity,
    isDone: Boolean,
    tokens: UniversalWidgetThemeTokens,
    interactive: Boolean,
    onClick: () -> Unit
) {
    WidgetCheckRow(
        label = habit.name,
        isDone = isDone,
        tokens = tokens,
        interactive = interactive,
        onClick = onClick
    )
}

@Composable
private fun WidgetCheckRow(
    label: String,
    isDone: Boolean,
    tokens: UniversalWidgetThemeTokens,
    interactive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceRecessedColor)
            .then(if (interactive) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                textDecoration = if (isDone) TextDecoration.LineThrough else null,
                fontWeight = FontWeight.Medium
            ),
            color = if (isDone) tokens.inkTertiary else tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isDone) tokens.positiveColor else Color.Transparent)
                .border(1.5.dp, if (isDone) tokens.positiveColor else tokens.inkTertiary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun WidgetEmptyHint(
    title: String,
    actionLabel: String,
    tokens: UniversalWidgetThemeTokens,
    interactive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceRecessedColor)
            .then(if (interactive) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary, modifier = Modifier.weight(1f))
        Text(actionLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.accentColor)
    }
}

@Composable
private fun MiniChip(text: String, tokens: UniversalWidgetThemeTokens) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tokens.surfaceRecessedColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
    }
}
