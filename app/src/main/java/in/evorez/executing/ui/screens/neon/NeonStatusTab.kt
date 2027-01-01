package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
internal fun NeonStatusTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onOpenGoals: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenFocus: () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val statusListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(NeonStatusPeriod.WEEK) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val startDate = remember(today, period) { today.minusDays(period.days - 1) }
    val prevStartDate = remember(startDate, period) { startDate.minusDays(period.days) }
    val prevEndDate = remember(startDate) { startDate.minusDays(1) }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val stats = remember(
        allHabits,
        allLogs,
        startDate,
        today,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights
    ) {
        ExecutionStatsCalculator.computeStats(
            habits = allHabits,
            logs = allLogs,
            startDate = startDate,
            endDate = today,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        )
    }

    val prevSummary = remember(allHabits, allLogs, prevStartDate, prevEndDate, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStartDate, prevEndDate, today)
    }

    val hasPrevComparison = remember(hasHistory, stats, prevSummary) {
        hasHistory && stats.completionSummary.ratePercent != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4
    }
    val deltaPct = if (hasPrevComparison) {
        (stats.completionSummary.ratePercent ?: 0) - (prevSummary.ratePercent ?: 0)
    } else null

    val rescuedDates = ExecutingTheme.settings
    val currentBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }
    val allTimeBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).longestStreak } ?: 0
    }
    val totalCompletedCount = remember(allLogs, startDate, today) {
        allLogs.count { l ->
            l.state == HabitDayState.COMPLETED &&
                runCatching {
                    val d = LocalDate.parse(l.dateIso)
                    !d.isBefore(startDate) && !d.isAfter(today)
                }.getOrDefault(false)
        }
    }
    val focusMinutesInPeriod = remember(focusSessions, startDate, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, startDate, today).totalMinutes
    }

    // Weekly / 7-bucket bar chart values
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val monday = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val chartBars = remember(period, monday, today, allHabits, allLogs, logsByDateMap) {
        if (period == NeonStatusPeriod.WEEK) {
            val fmt = DateTimeFormatter.ofPattern("EEE")
            (0..6).map { offset ->
                val d = monday.plusDays(offset.toLong())
                val rate = if (d.isAfter(today)) 0f else {
                    val dLogs = logsByDateMap[d.toString()].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    if (sched.isEmpty()) 0f
                    else sched.count {
                        HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                    }.toFloat() / sched.size.toFloat()
                }
                d.format(fmt) to rate.coerceIn(0f, 1f)
            }
        } else {
            val bucketDays = (period.days / 7L).coerceAtLeast(1L)
            (0 until 7).map { idx ->
                val bStart = startDate.plusDays(idx * bucketDays)
                val bEnd = minOf(bStart.plusDays(bucketDays - 1), today)
                val summary = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, bStart, bEnd, today)
                "W${idx + 1}" to summary.fraction.coerceIn(0f, 1f)
            }
        }
    }

    // 30-day heat grid (real daily ratios)
    val heat30Days = remember(today, allHabits, logsByDateMap) {
        (29L downTo 0L).map { ago ->
            val d = today.minusDays(ago)
            val dLogs = logsByDateMap[d.toString()].orEmpty()
            val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (sched.isEmpty()) 0f
            else {
                val done = sched.count {
                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                }
                (done.toFloat() / sched.size.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    LazyColumn(
        state = statusListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "neon_status_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "INSIGHTS WIDGETS",
                lazyListState = statusListState,
                showHeaderWhenEmpty = false
            )
        }

        // Header + Period Switcher
        item(key = "neon_status_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_status),
                        fontFamily = ExecutingFonts.ManropeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = palette.inkPrimary
                    )
                }
                Surface(
                    shape = CyberChamferShape(cutDp = 7.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.cyan.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable {
                        haptics.segmentSwitch()
                        val entries = NeonStatusPeriod.entries
                        period = entries[(entries.indexOf(period) + 1) % entries.size]
                    }
                ) {
                    Text(
                        text = "${period.label} ▾",
                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = palette.cyan,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Top Split Bento: Completion Ring + Consistency / Execution Score
        item(key = "neon_status_hero_bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonGlassCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.weight(0.95f)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NeonProgressRing(
                            percent = stats.completionSummary.ratePercent ?: 0,
                            subtitle = "COMPLETION",
                            size = 104.dp,
                            strokeDp = 10.dp,
                            hasData = stats.completionSummary.scheduledCount > 0
                        )
                    }
                }

                NeonGlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.55f), palette.magenta.copy(alpha = 0.55f))),
                    modifier = Modifier.weight(1.15f),
                    onClick = { showScoreInfoDialog = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_execution_score),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp,
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.a11y_how_execution_score_works),
                                tint = palette.cyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val score = if (hasHistory) stats.periodScore.totalScore else null
                            Text(
                                text = score?.toString() ?: "—",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "/ 100",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 12.sp,
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                            if (deltaPct != null) {
                                Text(
                                    text = when {
                                        deltaPct > 0 -> "▲ +$deltaPct%"
                                        deltaPct < 0 -> "▼ $deltaPct%"
                                        else -> "0%"
                                    },
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = when {
                                        deltaPct > 0 -> palette.lime
                                        deltaPct < 0 -> palette.danger
                                        else -> palette.inkSecondary
                                    },
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        // Genuine weighted breakdown bar
                        val scoreRatio = ((stats.periodScore.totalScore ?: 0) / 100f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.cardSoft)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (hasHistory) scoreRatio.coerceAtLeast(0.05f) else 0f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.cyan, palette.lime)))
                            )
                        }
                        Text(
                            text = if (hasHistory) {
                                "H ${stats.periodScore.habitScore ?: 0}% · P ${stats.periodScore.priorityScore ?: 0}% · R ${stats.periodScore.reflectionScore ?: 0}%"
                            } else {
                                "Collecting 4+ days of history"
                            },
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontSize = 9.5.sp,
                            color = palette.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3-Column KPI Strip (Current Streak | Best Streak | Completed)
        item(key = "neon_status_kpis") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonStatusKpiTile(
                    icon = Icons.Outlined.LocalFireDepartment,
                    accent = palette.flameOrange,
                    value = "${currentBestStreak}d",
                    label = "Current Streak",
                    modifier = Modifier.weight(1f)
                )
                NeonStatusKpiTile(
                    icon = Icons.Outlined.EmojiEvents,
                    accent = palette.lime,
                    value = "${allTimeBestStreak}d",
                    label = "Best Streak",
                    modifier = Modifier.weight(1f)
                )
                NeonStatusKpiTile(
                    icon = Icons.Outlined.Check,
                    accent = palette.cyan,
                    value = "$totalCompletedCount",
                    label = "Completed",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly / Period Progress Gradient Bar Chart
        item(key = "neon_status_bar_chart") {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonSectionHeader(
                        title = "${period.label.uppercase()} PROGRESS",
                        trailing = if (hasHistory) "${stats.completionSummary.ratePercent ?: 0}% AVG" else "BUILDING"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(118.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartBars.forEach { (label, frac) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(88.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.cardSoft),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (frac > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac.coerceAtLeast(0.08f))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(palette.magenta, palette.violet, palette.cyan)
                                                    )
                                                )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 9.5.sp,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Genuine Habit Consistency Highlights
        item(key = "neon_status_insights") {
            val qualifiedRates = activeHabits.mapNotNull { h ->
                val hLogs = allLogs.filter { it.habitId == h.id }
                if (!ExecutionStatsCalculator.hasSufficientHistory(h, hLogs, today)) return@mapNotNull null
                val summary = ExecutionStatsCalculator.summarizeRange(listOf(h), hLogs, startDate, today, today)
                val rate = summary.ratePercent ?: return@mapNotNull null
                if (summary.scheduledCount < 3) return@mapNotNull null
                h to rate
            }
            val topHabit = qualifiedRates.maxByOrNull { it.second }
            val lowHabit = qualifiedRates.filter { it.second < 85 }.minByOrNull { it.second }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonSectionHeader(title = "HABIT BREAKDOWN")
                if (topHabit == null) {
                    NeonInsightBanner(
                        icon = Icons.Outlined.AutoAwesome,
                        accent = palette.cyan,
                        title = "Collecting data",
                        subtitle = "Complete at least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days to unlock habit consistency signals."
                    )
                } else {
                    NeonInsightBanner(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.lime,
                        title = "Strongest consistency",
                        subtitle = "${topHabit.first.name} · ${topHabit.second}%"
                    )
                    if (lowHabit != null && lowHabit.first.id != topHabit.first.id) {
                        NeonInsightBanner(
                            icon = Icons.Outlined.TrendingUp,
                            accent = palette.magenta,
                            title = "Needs attention",
                            subtitle = "${lowHabit.first.name} · ${lowHabit.second}%"
                        )
                    }
                }
            }
        }

        item(key = "neon_vs_past_you") {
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
        item(key = "neon_at_risk_habits") {
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = settings.dismissedRiskHabitKeys,
                onOpenHabitDetail = { hid -> phase4?.openHabitDetailById?.invoke(hid) },
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        // Secondary stats & deep links collapsed under MORE INSIGHTS
        item(key = "neon_more_insights_toggle") {
            NeonGlassCard(
                cornerRadius = 16.dp,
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
                    Text(stringResource(R.string.ui_more_insights_2),
                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.cyan
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.cyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            item(key = "neon_status_heat_and_goals") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1.25f)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_streak_heat_30d),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.inkPrimary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (r in 0 until 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (c in 0 until 10) {
                                            val idx = r * 10 + c
                                            val v = heat30Days[idx]
                                            val cellColor = when {
                                                v >= 0.99f -> palette.lime
                                                v >= 0.50f -> palette.cyan
                                                v > 0f -> palette.violet.copy(alpha = 0.72f)
                                                else -> palette.cardSoft
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(12.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(cellColor)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "Focus time: ${focusMinutesInPeriod / 60}h ${focusMinutesInPeriod % 60}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    NeonGlassCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.weight(0.95f),
                        onClick = onOpenGoals
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ui_goals_2),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.inkPrimary
                            )
                            val doneGoals = goals.count { it.goal.isCompleted }
                            Text(
                                text = "$doneGoals / ${goals.size}",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = palette.cyan
                            )
                            Text(stringResource(R.string.a11y_completed),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = "${trackers.count { it.isEnabled }} trackers >",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 10.sp,
                                color = palette.magenta,
                                modifier = Modifier.clickable { onOpenTrackers() }
                            )
                        }
                    }
                }
            }

            item(key = "neon_status_deep_links") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenWeeklyReview) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.a11y_weekly_review), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenFocus) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = palette.lime, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.ui_focus_studio), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_how_execution_score_works), color = palette.inkPrimary) },
            text = {
                Text(
                    text = if (!hasHistory) {
                        "Your Execution Score (0–100) combines weighted habit completion, Top 3 priorities, and journal/tracker logs. Collecting data — at least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days are required."
                    } else {
                        stats.periodScore.explanation
                    },
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfoDialog = false }) {
                    Text(stringResource(R.string.ui_got_it), color = palette.cyan)
                }
            }
        )
    }
}

@Composable
internal fun NeonStatusKpiTile(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(cornerRadius = 16.dp, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun NeonInsightBanner(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(
        cornerRadius = 16.dp,
        borderBrush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.65f), palette.cardBorder))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CyberChamferShape(cutDp = 6.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// =============================================================================
// TAB 5: PROFILE — CYBERPUNK IDENTITY DASHBOARD
// =============================================================================
