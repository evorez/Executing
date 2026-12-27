package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
internal fun LuminaInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: LuminaWidgetHostContext,
    onJumpToCalendar: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val insightsListState = rememberLazyListState()
    var weeklyScope by rememberSaveable { mutableStateOf(true) }

    val periodDays = if (weeklyScope) 7 else 30
    val periodStart = remember(today, periodDays) { today.minusDays(periodDays.toLong() - 1) }
    val prevStart = remember(periodStart, periodDays) { periodStart.minusDays(periodDays.toLong()) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val currentSummary = remember(allHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, periodStart, today, today)
    }
    val previousSummary = remember(allHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate: Int? = if (hasHistory) currentSummary.ratePercent else null
    val rateDelta: Int? = if (hasHistory && currentRate != null && previousSummary.ratePercent != null && previousSummary.scheduledCount >= 4) {
        currentRate - previousSummary.ratePercent
    } else null

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, logsByHabit, today, rescuedDates) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, rescuedDates).currentStreak } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, logsByHabit, today, rescuedDates) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, rescuedDates).longestStreak } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }
    val periodFocusMinutes = remember(focusSessions, periodStart, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, periodStart, today).totalMinutes
    }
    val energyScore: Int? = remember(
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        periodStart,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = allHabits,
            logs = allLogs,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val trendPoints = remember(allHabits, allLogs, weeklyScope, today) {
        if (weeklyScope) {
            (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val rate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, d, d, today).ratePercent ?: 0
                DateLabels.weekdayShort(d.dayOfWeek) to rate
            }
        } else {
            (3 downTo 0).map { w ->
                val end = today.minusDays((w * 7).toLong())
                val start = end.minusDays(6)
                val rate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, start, end, today).ratePercent ?: 0
                "W${4 - w}" to rate
            }
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "General" } }.map { (cat, list) ->
            val rate = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent
            Triple(cat, list.first(), rate)
        }.sortedByDescending { it.third ?: -1 }.take(4)
    }

    val habitPerformances = remember(activeHabits, logsByHabit, periodStart, today) {
        activeHabits.mapNotNull { h ->
            val hLogs = logsByHabit[h.id].orEmpty()
            if (!ExecutionStatsCalculator.hasSufficientHistory(h, hLogs, today)) return@mapNotNull null
            val summary = ExecutionStatsCalculator.summarizeRange(listOf(h), hLogs, periodStart, today, today)
            val rate = summary.ratePercent ?: return@mapNotNull null
            if (summary.scheduledCount < 3) return@mapNotNull null
            h to rate
        }.sortedByDescending { it.second }
    }
    val mostConsistent = habitPerformances.firstOrNull()
    val needsAttention = habitPerformances.lastOrNull()?.takeIf { habitPerformances.size > 1 && it.second < 80 }

    LazyColumn(
        state = insightsListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.ui_insights),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(stringResource(R.string.ui_discover_your_patterns_track_your_progress_and_fuel_your),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        item(key = "lumina_insights_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = insightsListState,
                showHeaderWhenEmpty = false
            )
        }

        // Weekly | Monthly Segmented Bar + Calendar shortcut (matches 1165.png)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(true to "Weekly", false to "Monthly").forEach { (isWeekly, label) ->
                            val sel = weeklyScope == isWeekly
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) palette.violet else Color.Transparent)
                                    .clickable {
                                        haptics.segmentSwitch()
                                        weeklyScope = isWeekly
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
                LuminaCircleIconBtn(Icons.Outlined.CalendarToday, onClick = onJumpToCalendar)
            }
        }

        // Top Bento Stats (Ring + 2x2 Grid)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(
                    modifier = Modifier.weight(0.92f).height(166.dp),
                    cornerRadius = 22.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val hasPeriodData = currentRate != null
                        LuminaProgressRing(
                            progress = if (hasPeriodData) (currentRate ?: 0) / 100f else 0f,
                            percentText = if (hasPeriodData) "${currentRate}%" else "—",
                            subtitleText = when {
                                !hasPeriodData -> "No tasks yet"
                                !hasHistory -> "${currentSummary.completedCount}/${currentSummary.scheduledCount} done"
                                else -> "Completion"
                            },
                            deltaText = if (hasHistory && hasPeriodData && rateDelta != null) {
                                when {
                                    rateDelta > 0 -> "↑ +$rateDelta%"
                                    rateDelta < 0 -> "↓ $rateDelta%"
                                    else -> "0%"
                                }
                            } else null,
                            ringSize = 124.dp,
                            strokeWidth = 11.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.28f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.LocalFireDepartment,
                            tint = palette.orange,
                            bg = palette.peachSoft,
                            value = "$bestStreak days",
                            label = "Current Streak"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.EmojiEvents,
                            tint = palette.sky,
                            bg = Color(0xFFE0F2FE),
                            value = "$bestAllTimeStreak days",
                            label = "Best Streak"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Check,
                            tint = palette.violet,
                            bg = palette.violetSoft,
                            value = "${currentSummary.completedCount}",
                            label = "Total Completed"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Spa,
                            tint = palette.emerald,
                            bg = palette.emeraldSoft,
                            value = energyScore?.let { "$it/100" } ?: "—",
                            label = "Energy Score"
                        )
                    }
                }
            }
        }

        // Completion Trend Line Chart (matches 1165.png)
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(stringResource(R.string.ui_completion_trend),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (weeklyScope) "This Week" else "Last 4 Weeks",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        val trendPillBg = when {
                            rateDelta == null -> palette.cardSoft
                            rateDelta > 0 -> palette.emeraldSoft
                            rateDelta < 0 -> palette.peachSoft
                            else -> palette.cardSoft
                        }
                        val trendPillText = when {
                            rateDelta == null -> "Collecting data"
                            rateDelta > 0 -> "↑ +$rateDelta% vs. prev"
                            rateDelta < 0 -> "↓ $rateDelta% vs. prev"
                            else -> "0% vs. prev"
                        }
                        val trendPillColor = when {
                            rateDelta == null -> palette.inkSecondary
                            rateDelta > 0 -> palette.emerald
                            rateDelta < 0 -> palette.orange
                            else -> palette.inkSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = trendPillBg
                        ) {
                            Text(
                                text = trendPillText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = trendPillColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LuminaCompletionTrendChart(
                        points = trendPoints,
                        modifier = Modifier.fillMaxWidth().height(148.dp)
                    )
                }
            }
        }

        // Concise Habit Breakdown
        if (activeHabits.isNotEmpty()) {
            item(key = "lumina_habit_breakdown") {
                LuminaGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.ui_habit_breakdown),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        activeHabits.take(6).forEach { habit ->
                            val hLogs = logsByHabit[habit.id].orEmpty()
                            val hasEnough = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
                            val hRate = if (hasEnough) {
                                ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, periodStart, today, today).ratePercent
                            } else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHabitDetail(habit.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.violetSoft)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(((hRate ?: 0) / 100f).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.violet)
                                    )
                                }
                                Text(
                                    text = hRate?.let { "$it%" } ?: "—",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (hRate != null) palette.violet else palette.inkMuted,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "lumina_vs_past_you") {
            `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                allHabits = allHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                routines = emptyList(),
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                firstDayOfWeek = settings.resolvedFirstDayOfWeek()
            )
        }
        item(key = "lumina_at_risk_habits") {
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = settings.dismissedRiskHabitKeys,
                onOpenHabitDetail = onOpenHabitDetail,
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        // Secondary Insights collapsed under More Insights
        item(key = "lumina_more_insights_toggle") {
            LuminaGlassCard(
                cornerRadius = 18.dp,
                onClick = {
                    haptics.buttonPress()
                    moreInsightsExpanded = !moreInsightsExpanded
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_more_insights),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.violet,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            // Habit Categories + Consistency Heatmap Row (equal height)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_habit_categories),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_completion_rate),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            if (categoryRates.isEmpty()) {
                                Text(stringResource(R.string.ui_add_habits_to_see_category_rates), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            } else {
                                categoryRates.forEach { (cat, sampleHabit, rate) ->
                                    val catIconRes = fluentHabitIconRes(sampleHabit.iconKey, sampleHabit.category, sampleHabit.name)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (sampleHabit.emoji.isNotBlank()) {
                                            Box(
                                                modifier = Modifier.size(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = sampleHabit.emoji,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        } else {
                                            Image(
                                                painter = painterResource(id = catIconRes),
                                                contentDescription = null,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = cat.take(10),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.width(56.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.violetSoft)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(((rate ?: 0) / 100f).coerceIn(0f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(palette.violet)
                                            )
                                        }
                                        Text(
                                            text = rate?.let { "$it%" } ?: "—",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_consistency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_your_habit_activity_by_day),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            LuminaConsistencyHeatmap(
                                activeHabits = allHabits,
                                allLogs = allLogs,
                                today = today
                            )
                        }
                    }
                }
            }

            // Smart Insights Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_smart_insights),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.emeraldSoft,
                            borderColor = palette.emerald.copy(alpha = 0.25f),
                            onClick = { mostConsistent?.first?.let { onOpenHabitDetail(it.id) } }
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(stringResource(R.string.ui_most_consistent), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = mostConsistent?.first?.name ?: "Collecting data",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.emerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mostConsistent?.let { "${it.second}% completion rate" }
                                        ?: "Complete ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE}+ active days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.violetSoft.copy(alpha = 0.7f),
                            borderColor = palette.violet.copy(alpha = 0.22f)
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(stringResource(R.string.ui_focus_momentum), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = "$periodFocusMinutes minutes",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.violet,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${focusSessions.size} total deep sessions logged",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.peachSoft,
                            borderColor = palette.orange.copy(alpha = 0.25f),
                            onClick = { needsAttention?.first?.let { onOpenHabitDetail(it.id) } }
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(stringResource(R.string.ui_needs_attention), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = needsAttention?.first?.name ?: "All steady!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.orange,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = needsAttention?.let { "At ${it.second}% — try an easier target" }
                                        ?: if (mostConsistent == null) "More history needed" else "No lagging habits right now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Insights Summary Card with Mountain Summit Flag Art
            item {
                LuminaGlassCard(cornerRadius = 22.dp) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LuminaMiniMountainFlagArt(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .width(120.dp)
                                .height(74.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.ui_insights_summary),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = if ((currentRate ?: 0) >= 70) "You're building strong, consistent habits!" else "Small daily steps build lasting momentum.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.violet
                            )
                            val deltaStr = rateDelta?.let { if (it >= 0) "+$it%" else "$it%" } ?: "—"
                            Text(
                                text = "Completion rate is ${currentRate?.let { "$it%" } ?: "—"} ($deltaStr vs previous period) with $periodFocusMinutes focus minutes.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
