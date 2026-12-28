package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.temporal.TemporalAdjusters

@Composable
internal fun MochiStatusTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: MochiWidgetHostContext,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val statusListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(MochiStatusPeriod.WEEK) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val summary = remember(allHabits, allLogs, period, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(period.days - 1), today, today)
    }
    val prevSummary = remember(allHabits, allLogs, period, today) {
        ExecutionStatsCalculator.summarizeRange(
            allHabits,
            allLogs,
            today.minusDays(period.days * 2 - 1),
            today.minusDays(period.days),
            today
        )
    }
    val ratePercent: Int? = if (hasHistory) summary.ratePercent else null
    val delta: Int? = if (hasHistory && ratePercent != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4) {
        ratePercent - prevSummary.ratePercent
    } else null
    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).currentStreak
        } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).longestStreak
        } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val weekFractions = remember(allHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = (logsByDate[d.toString()] ?: emptyList()).associateBy { it.habitId }
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }

    LazyColumn(
        state = statusListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "mochi_status_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.ui_status),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(stringResource(R.string.ui_your_progress_overview),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
                MochiClayCard(
                    cornerRadius = 14.dp,
                    padding = PaddingValues(0.dp),
                    onClick = {
                        haptics.buttonPress()
                        onOpenWeeklyReview()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Assessment,
                            contentDescription = stringResource(R.string.a11y_weekly_review),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item(key = "mochi_status_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = statusListState,
                showHeaderWhenEmpty = false
            )
        }

        // Hero Consistency Clay Card (#DCCBF7 with glossy Fluent Emoji 3D Bullseye)
        item(key = "mochi_consistency_hero") {
            val deltaLabel = when {
                !hasHistory || ratePercent == null -> "Collecting data (${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days needed)"
                delta == null -> "No prior period comparison yet"
                delta > 0 -> "↑ +$delta% vs prior period"
                delta < 0 -> "↓ $delta% vs prior period"
                else -> "Steady vs prior period"
            }
            val deltaColor = when {
                delta == null -> palette.inkSecondary
                delta > 0 -> Color(0xFF1EA861)
                delta < 0 -> palette.flameOrange
                else -> palette.inkSecondary
            }
            MochiClayCard(
                cornerRadius = 26.dp,
                tinted = if (palette.isDark) null else palette.claySoftLavender,
                padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.ui_consistency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = ratePercent?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = deltaColor
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.mochi_fluent_bullseye_3d),
                        contentDescription = stringResource(R.string.a11y_consistency_target),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                }
            }
        }

        // 3 Compact Centred Clay Stat Tiles with Fluent Emoji 3D Icons
        item(key = "mochi_stat_trio") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_fire_3d),
                            contentDescription = stringResource(R.string.a11y_day_streak),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${bestStreak}d / ${bestAllTimeStreak}d",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.ui_streak_best),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_check_3d),
                            contentDescription = stringResource(R.string.a11y_done),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${summary.completedCount}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.a11y_done),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_calendar_3d),
                            contentDescription = stringResource(R.string.a11y_total),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${summary.scheduledCount}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.a11y_total),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Weekly Activity Rounded Purple Pill Bar Chart Card
        item(key = "mochi_weekly_activity") {
            MochiClayCard(
                cornerRadius = 26.dp,
                padding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_weekly_activity),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.segmentSwitch()
                                val entries = MochiStatusPeriod.entries
                                period = entries[(entries.indexOf(period) + 1) % entries.size]
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkSecondary
                        )
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = stringResource(R.string.a11y_change_period),
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                MochiClayWeeklyChart(dayValues = weekFractions, chartHeight = 136.dp)
            }
        }

        items(activeHabits, key = { "mochi_stat_habit_${it.id}" }) { habit ->
            val hLogs = allLogs.filter { it.habitId == habit.id }
            val hStreak = StreakCalculator.calculate(habit, hLogs, today, rescuedDates).currentStreak
            val hSummary = ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, today.minusDays(29), today, today)
            val hasHabitHistory = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
            MochiClayCard(
                cornerRadius = 20.dp,
                padding = PaddingValues(14.dp),
                onClick = { onOpenHabitDetail(habit.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MochiClayIcon3D(
                        iconKey = habit.iconKey,
                        category = habit.category,
                        size = 38.dp,
                        habitName = habit.name,
                        emoji = habit.emoji,
                        colorKey = habit.colorKey,
                        customColorHex = habit.customColorHex
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(habit.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text(
                            text = if (hasHabitHistory) {
                                hSummary.ratePercent?.let { "$it% · 30-day rate" } ?: "No scheduled days"
                            } else {
                                "Collecting history"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayWell,
                        border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.25f)),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MochiClayFlame3D(size = 15.dp, animate = hStreak > 0 && !ExecutingTheme.reduceMotion)
                            Text(
                                text = "${hStreak}d",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        item(key = "mochi_vs_past_you") {
            val curSettings = ExecutingTheme.settings
            `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                allHabits = allHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                routines = emptyList(),
                weights = curSettings.scoreWeights,
                firstDayOfWeek = curSettings.resolvedFirstDayOfWeek()
            )
        }
        item(key = "mochi_at_risk_habits") {
            val curSettings = ExecutingTheme.settings
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = curSettings.dismissedRiskHabitKeys,
                onOpenHabitDetail = onOpenHabitDetail,
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        item(key = "mochi_more_insights_toggle") {
            MochiClayCard(
                cornerRadius = 20.dp,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = {
                    haptics.buttonPress()
                    moreInsightsExpanded = !moreInsightsExpanded
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            item(key = "mochi_insights_shortcuts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MochiClayButton(
                        text = "Weekly Review",
                        onClick = onOpenWeeklyReview,
                        secondary = true,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                    MochiClayButton(
                        text = "Trackers",
                        onClick = onOpenTrackers,
                        secondary = true,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
