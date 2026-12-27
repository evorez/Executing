package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.MonthlyStreakCalendarData
import `in`.evorez.executing.domain.engine.StreakCalendarDay
import `in`.evorez.executing.domain.engine.StreakDateRange
import `in`.evorez.executing.domain.engine.StreakDayStatus
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEvaluationResult
import `in`.evorez.executing.domain.engine.StreakIntelligenceEngine
import `in`.evorez.executing.domain.engine.StreakIntelligenceSummary
import `in`.evorez.executing.domain.engine.StreakRecoveryChallenge
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.executingBottomSafePadding
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StreakDetailsScreen(
    intelligence: StreakIntelligenceSummary,
    rankingState: DisciplineRankingState,
    onBack: () -> Unit,
    onOpenRanksAndRewards: () -> Unit,
    modifier: Modifier = Modifier,
    streakFreezeEval: StreakFreezeEvaluationResult? = null,
    onToggleStreakFreezeEnabled: (Boolean) -> Unit = {},
    onToggleAutoFreeze: (Boolean) -> Unit = {},
    onApplyManualFreeze: (String) -> Unit = {},
    onApplyManualFreezeHabit: (String, Long?) -> Unit = { dateIso, _ -> onApplyManualFreeze(dateIso) },
    onStartRecoveryChallenge: (String) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings
    val liteMode = ExecutingTheme.resolved.liteMode
    val haptics = LocalExecutingHaptics.current
    val locale = Locale.getDefault()
    val firstDayOfWeek = remember(settings.weekStartDay, locale) {
        settings.resolvedFirstDayOfWeek(locale)
    }

    val currentMonth = remember(intelligence.currentMonthCalendar.yearMonth) {
        intelligence.currentMonthCalendar.yearMonth
    }
    var visibleMonthIso by rememberSaveable(currentMonth.toString()) {
        mutableStateOf(currentMonth.toString())
    }
    val visibleMonth = remember(visibleMonthIso, currentMonth) {
        runCatching { YearMonth.parse(visibleMonthIso) }.getOrDefault(currentMonth)
    }
    var selectedDateIso by rememberSaveable(intelligence.todayIso) {
        mutableStateOf(intelligence.todayIso)
    }
    var rulesExpanded by rememberSaveable { mutableStateOf(false) }

    val displayedMonthData = remember(intelligence, visibleMonth) {
        intelligence.monthsByKey[visibleMonth] ?: intelligence.currentMonthCalendar
    }
    val calendarCells = remember(displayedMonthData, firstDayOfWeek) {
        StreakIntelligenceEngine.buildMonthGrid(displayedMonthData, firstDayOfWeek)
    }

    val allKnownDays = remember(intelligence) {
        buildMap {
            intelligence.lastSevenDays.forEach { put(it.dateIso, it) }
            intelligence.monthsByKey.values.forEach { m ->
                m.days.forEach { put(it.dateIso, it) }
            }
        }
    }
    val selectedDay = allKnownDays[selectedDateIso]
        ?: displayedMonthData.days.firstOrNull { it.isToday }
        ?: displayedMonthData.days.lastOrNull()

    val sortedMonths = remember(intelligence.monthsByKey) {
        intelligence.monthsByKey.keys.sorted()
    }
    val canGoPrev = sortedMonths.firstOrNull()?.let { visibleMonth.isAfter(it) } == true
    val canGoNext = visibleMonth.isBefore(currentMonth)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .executingTopSafePadding()
            .executingBottomSafePadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    haptics.buttonPress()
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.a11y_back),
                        tint = colors.textPrimary
                    )
                }
                Column {
                    Text(
                        text = "Execution Streak",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Genuine consistency & calendar breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button) {
                        haptics.buttonPress()
                        onOpenRanksAndRewards()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Ranks",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Streak Overview Hero Card
            item {
                StreakHeroOverviewCard(
                    intelligence = intelligence,
                    rankingState = rankingState,
                    liteMode = liteMode
                )
            }

            // 2. Last 7 Days Quick Strip
            item {
                LastSevenDaysCard(
                    days = intelligence.lastSevenDays,
                    selectedDateIso = selectedDateIso,
                    onSelectDay = { day ->
                        haptics.buttonPress()
                        selectedDateIso = day.dateIso
                        val parsedMonth = runCatching { YearMonth.from(day.date) }.getOrNull()
                        if (parsedMonth != null && parsedMonth in intelligence.monthsByKey) {
                            visibleMonthIso = parsedMonth.toString()
                        }
                    },
                    liteMode = liteMode
                )
            }

            // 3. Interactive Monthly Calendar
            item {
                MonthlyStreakCalendarCard(
                    monthData = displayedMonthData,
                    cells = calendarCells,
                    firstDayOfWeek = firstDayOfWeek,
                    selectedDateIso = selectedDateIso,
                    selectedDay = selectedDay,
                    canGoPrev = canGoPrev,
                    canGoNext = canGoNext,
                    onPrevMonth = {
                        if (canGoPrev) {
                            haptics.buttonPress()
                            visibleMonthIso = visibleMonth.minusMonths(1).toString()
                        }
                    },
                    onNextMonth = {
                        if (canGoNext) {
                            haptics.buttonPress()
                            visibleMonthIso = visibleMonth.plusMonths(1).toString()
                        }
                    },
                    onSelectDay = { day ->
                        haptics.buttonPress()
                        selectedDateIso = day.dateIso
                    },
                    liteMode = liteMode
                )
            }

            // 3B. Earnable Streak Freeze & 48h Recovery
            if (streakFreezeEval != null) {
                item(key = "streak_freeze_card") {
                    val activeRecoveryChallenges = remember(settings.streakRecoveryChallengesJson) {
                        StreakRecoveryChallengeEngine.decodeChallenges(settings.streakRecoveryChallengesJson)
                    }
                    StreakFreezeRecoveryCard(
                        eval = streakFreezeEval,
                        freezeEnabled = settings.streakFreezeEnabled,
                        autoFreezeEnabled = settings.autoStreakFreezeEnabled,
                        maxTokens = settings.streakFreezeMaxTokens,
                        genuineTotalDays = rankingState.totalGenuineQualifyingDays,
                        liteMode = liteMode,
                        recoveryChallenges = activeRecoveryChallenges,
                        onToggleFreezeEnabled = onToggleStreakFreezeEnabled,
                        onToggleAutoFreeze = onToggleAutoFreeze,
                        onApplyManualFreeze = onApplyManualFreeze,
                        onApplyManualFreezeHabit = onApplyManualFreezeHabit,
                        onStartRecoveryChallenge = onStartRecoveryChallenge
                    )
                }
            }

            // 4. Plain-Language Streak & Anti-Fabrication Rules (Progressive Disclosure)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    shadowElevation = if (liteMode) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    rulesExpanded = !rulesExpanded
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "How streaks & ranks are verified",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                            }
                            Icon(
                                imageVector = if (rulesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (rulesExpanded) "Collapse rules" else "Expand rules",
                                tint = colors.textSecondary
                            )
                        }

                        AnimatedVisibility(visible = rulesExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                intelligence.rulesSummary.forEach { rule ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accent
                                        )
                                        Text(
                                            text = rule,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StreakHeroOverviewCard(
    intelligence: StreakIntelligenceSummary,
    rankingState: DisciplineRankingState,
    liteMode: Boolean
) {
    val colors = ExecutingTheme.colors
    val nextRank = intelligence.nextRank
    val highestRank = rankingState.highestEarnedRank
    val badgeColors = DisciplineBadgePalette.colorsFor(highestRank)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        shadowElevation = if (liteMode) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "CURRENT EXECUTION STREAK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${intelligence.currentExecutionStreak} days",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (intelligence.currentExecutionStreak == intelligence.currentGenuineStreak) {
                            "${intelligence.currentGenuineStreak} genuine qualifying days in current run"
                        } else {
                            "${intelligence.currentGenuineStreak} genuine · rest/skip bridges excluded from rank progress"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                DisciplineRankBadge(
                    rank = highestRank,
                    size = 72.dp,
                    unlocked = highestRank != DisciplineRank.UNRANKED,
                    liteMode = liteMode
                )
            }

            // 3 Core Metric Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StreakMetricCell(
                    label = "Personal Best",
                    value = "${intelligence.personalBestStreak}d",
                    subtext = formatDateRangeLabel(intelligence.longestStreakRange),
                    modifier = Modifier.weight(1f)
                )
                StreakMetricCell(
                    label = "Total Genuine",
                    value = "${intelligence.totalQualifyingDays}d",
                    subtext = "Verified days",
                    modifier = Modifier.weight(1f)
                )
                StreakMetricCell(
                    label = "This Month",
                    value = "${intelligence.currentMonthCalendar.consistencyPercent}%",
                    subtext = "${intelligence.currentMonthCalendar.qualifyingDaysInMonth}/${intelligence.currentMonthCalendar.scheduledDaysInMonth} days",
                    modifier = Modifier.weight(1f)
                )
            }

            // Next Rank Progress Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (nextRank != null) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Next Rank · ${nextRank.romanNumeral} ${nextRank.title}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${intelligence.daysRemainingToNextRank} genuine days remaining (${nextRank.requiredDays}d milestone)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeColors.secondary.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = "${intelligence.daysRemainingToNextRank}d left",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All Discipline Milestones Unlocked",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "365+ genuine execution days verified · The Executor status active",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMetricCell(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LastSevenDaysCard(
    days: List<StreakCalendarDay>,
    selectedDateIso: String,
    onSelectDay: (StreakCalendarDay) -> Unit,
    liteMode: Boolean
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        shadowElevation = if (liteMode) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last 7 Days",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                val genuineIn7 = days.count { it.status == StreakDayStatus.COMPLETED }
                Text(
                    text = "$genuineIn7/7 completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                days.forEach { day ->
                    val dayLetter = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    val isSelected = day.dateIso == selectedDateIso
                    val statusStyle = rememberDayVisual(day, colors.isDark, colors.accent)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = LocalIndication.current,
                                role = Role.Button
                            ) { onSelectDay(day) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = dayLetter,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = if (day.isToday) colors.accent else colors.textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .then(
                                    if (day.isToday) {
                                        Modifier.border(1.5.dp, colors.accent, CircleShape).padding(2.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(CircleShape)
                                .background(statusStyle.fill)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.textPrimary else statusStyle.border,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusStyle.content
                            )
                        }
                        Text(
                            text = if (day.isToday && statusStyle.shortCode != "Today") {
                                "${statusStyle.shortCode}·T"
                            } else {
                                statusStyle.shortCode
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                            color = if (day.isToday) colors.accent else colors.textTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyStreakCalendarCard(
    monthData: MonthlyStreakCalendarData,
    cells: List<StreakCalendarDay?>,
    firstDayOfWeek: DayOfWeek,
    selectedDateIso: String,
    selectedDay: StreakCalendarDay?,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (StreakCalendarDay) -> Unit,
    liteMode: Boolean
) {
    val colors = ExecutingTheme.colors
    val locale = Locale.getDefault()
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val monthTitle = remember(monthData.yearMonth) { monthData.yearMonth.format(monthFormatter) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        shadowElevation = if (liteMode) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month Header + Navigation + Monthly Consistency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    val habitRateSuffix = monthData.habitConsistencyPercent?.let { " · Habit rate: $it%" } ?: ""
                    Text(
                        text = "Monthly genuine days: ${monthData.consistencyPercent}% (${monthData.qualifyingDaysInMonth}/${monthData.scheduledDaysInMonth})$habitRateSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevMonth, enabled = canGoPrev) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = stringResource(R.string.a11y_previous_month),
                            tint = if (canGoPrev) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(onClick = onNextMonth, enabled = canGoNext) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.a11y_next_month),
                            tint = if (canGoNext) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            // Weekday Header Row respecting resolvedFirstDayOfWeek (Monday / Sunday / Auto)
            val weekdays = remember(firstDayOfWeek, locale) {
                (0..6).map { offset ->
                    firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, locale)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekdays.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-Column Calendar Grid
            val weeks = remember(cells) { cells.chunked(7) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val isSelected = day.dateIso == selectedDateIso
                                val style = rememberDayVisual(day, colors.isDark, colors.accent)

                                // Outer ring independently highlights TODAY while preserving the inner completion state fill/dot.
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .then(
                                            if (day.isToday) {
                                                Modifier
                                                    .border(1.8.dp, colors.accent, RoundedCornerShape(11.dp))
                                                    .padding(2.dp)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(style.fill)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) colors.textPrimary else style.border,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = LocalIndication.current,
                                            role = Role.Button
                                        ) { onSelectDay(day) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day.isToday) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = day.date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (day.isToday || isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            ),
                                            color = style.content
                                        )
                                        if (style.dotColor != Color.Transparent) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(style.dotColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Breakdown Strip
            if (selectedDay != null) {
                val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }
                val style = rememberDayVisual(selectedDay, colors.isDark, colors.accent)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, if (selectedDay.isToday) colors.accent.copy(alpha = 0.7f) else colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = selectedDay.date.format(dateFmt),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selectedDay.isToday) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, colors.accent)
                                    ) {
                                        Text(
                                            text = "TODAY",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = style.fill,
                                border = BorderStroke(1.dp, style.border)
                            ) {
                                Text(
                                    text = if (selectedDay.isBeforeUserHistory) "Before start" else statusLabel(selectedDay.status),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = style.content,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = selectedDayExplanation(selectedDay),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 8-State + Pre-Start + Today Ring Differentiated Legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StreakDayStatus.entries.forEach { st ->
                    val style = rememberStatusVisual(st, colors.isDark, colors.accent)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(style.fill)
                                .border(1.dp, style.border, CircleShape)
                        )
                        Text(
                            text = if (st == StreakDayStatus.TODAY) "Today (ring)" else statusLabel(st),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
                val preStyle = rememberPreHistoryVisual(colors.isDark)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(preStyle.fill)
                            .border(1.dp, preStyle.border, CircleShape)
                    )
                    Text(
                        text = "Before start",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

private data class StatusVisualStyle(
    val fill: Color,
    val border: Color,
    val content: Color,
    val dotColor: Color,
    val shortCode: String
)

@Composable
private fun rememberPreHistoryVisual(isDark: Boolean): StatusVisualStyle = remember(isDark) {
    StatusVisualStyle(
        fill = Color.Transparent,
        border = if (isDark) Color(0xFF232834) else Color(0xFFE2E8F0),
        content = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
        dotColor = Color.Transparent,
        shortCode = "Pre"
    )
}

@Composable
private fun rememberDayVisual(
    day: StreakCalendarDay,
    isDark: Boolean,
    accent: Color
): StatusVisualStyle = if (day.isBeforeUserHistory) {
    rememberPreHistoryVisual(isDark)
} else {
    rememberStatusVisual(day.status, isDark, accent)
}

@Composable
private fun rememberStatusVisual(
    status: StreakDayStatus,
    isDark: Boolean,
    accent: Color
): StatusVisualStyle = remember(status, isDark, accent) {
    when (status) {
        StreakDayStatus.COMPLETED -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF103B2A) else Color(0xFFD1FAE5),
            border = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
            content = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46),
            dotColor = Color(0xFF10B981),
            shortCode = "Done"
        )
        StreakDayStatus.PARTIAL -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF3F2B0D) else Color(0xFFFEF3C7),
            border = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706),
            content = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
            dotColor = Color(0xFFF59E0B),
            shortCode = "Part"
        )
        StreakDayStatus.MISSED -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF3A151B) else Color(0xFFFEE2E2),
            border = if (isDark) Color(0xFFEF4444).copy(alpha = 0.7f) else Color(0xFFDC2626).copy(alpha = 0.6f),
            content = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
            dotColor = Color(0xFFEF4444),
            shortCode = "Miss"
        )
        StreakDayStatus.REST_DAY -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF191D26) else Color(0xFFF1F5F9),
            border = if (isDark) Color(0xFF2D3545) else Color(0xFFCBD5E1),
            content = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            dotColor = Color.Transparent,
            shortCode = "Rest"
        )
        StreakDayStatus.INTENTIONALLY_SKIPPED -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF16273B) else Color(0xFFE0F2FE),
            border = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            content = if (isDark) Color(0xFFBAE6FD) else Color(0xFF075985),
            dotColor = Color(0xFF38BDF8),
            shortCode = "Skip"
        )
        StreakDayStatus.RESCUED -> StatusVisualStyle(
            fill = if (isDark) Color(0xFF2A1940) else Color(0xFFF3E8FF),
            border = if (isDark) Color(0xFFA855F7) else Color(0xFF7E22CE),
            content = if (isDark) Color(0xFFE9D5FF) else Color(0xFF581C87),
            dotColor = Color(0xFFA855F7),
            shortCode = "Rsc"
        )
        StreakDayStatus.TODAY -> StatusVisualStyle(
            fill = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
            border = accent,
            content = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
            dotColor = accent,
            shortCode = "Today"
        )
        StreakDayStatus.FUTURE -> StatusVisualStyle(
            fill = Color.Transparent,
            border = if (isDark) Color(0xFF1F2430) else Color(0xFFE2E8F0),
            content = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8),
            dotColor = Color.Transparent,
            shortCode = "—"
        )
    }
}

private fun statusLabel(status: StreakDayStatus): String = when (status) {
    StreakDayStatus.COMPLETED -> "Completed"
    StreakDayStatus.PARTIAL -> "Partial"
    StreakDayStatus.MISSED -> "Missed"
    StreakDayStatus.REST_DAY -> "Rest day"
    StreakDayStatus.INTENTIONALLY_SKIPPED -> "Skipped"
    StreakDayStatus.RESCUED -> "Rescued"
    StreakDayStatus.TODAY -> "Today"
    StreakDayStatus.FUTURE -> "Future"
}

private fun selectedDayExplanation(day: StreakCalendarDay): String {
    val summaryCounts = if (day.scheduledCount > 0) {
        "${day.completedCount}/${day.scheduledCount} scheduled completed"
    } else {
        "No scheduled habits or tasks"
    }
    return when (day.status) {
        StreakDayStatus.COMPLETED -> "$summaryCounts · Counts as a genuine qualifying day toward ranks."
        StreakDayStatus.PARTIAL -> "$summaryCounts · Partial progress recorded; at least one completion qualifies, or complete remaining items."
        StreakDayStatus.MISSED -> "$summaryCounts · Scheduled day with zero completions; resets active streak."
        StreakDayStatus.REST_DAY -> if (day.isBeforeUserHistory) {
            "Before tracked execution history · Not counted as missed or genuine."
        } else {
            "Scheduled rest day · Bridges streak continuity without inflating genuine rank days."
        }
        StreakDayStatus.INTENTIONALLY_SKIPPED -> "Intentionally skipped · Preserves streak continuity honestly without counting as genuine."
        StreakDayStatus.RESCUED -> "Rescued continuity day · Never counts toward genuine rank milestones."
        StreakDayStatus.TODAY -> "$summaryCounts · Complete at least one scheduled item today to lock in a genuine day."
        StreakDayStatus.FUTURE -> "Future date · Cannot be pre-logged or fabricated toward milestones."
    }
}

private fun formatDateRangeLabel(range: StreakDateRange?): String {
    if (range == null) return "No streak yet"
    val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val start = LocalDate.parse(range.startDateIso)
    val end = LocalDate.parse(range.endDateIso)
    return if (start == end) {
        start.format(fmt)
    } else {
        "${start.format(fmt)} – ${end.format(fmt)}"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreakFreezeRecoveryCard(
    eval: StreakFreezeEvaluationResult,
    freezeEnabled: Boolean,
    autoFreezeEnabled: Boolean,
    maxTokens: Int,
    genuineTotalDays: Int,
    liteMode: Boolean,
    recoveryChallenges: List<StreakRecoveryChallenge> = emptyList(),
    onToggleFreezeEnabled: (Boolean) -> Unit,
    onToggleAutoFreeze: (Boolean) -> Unit,
    onApplyManualFreeze: (String) -> Unit,
    onApplyManualFreezeHabit: (String, Long?) -> Unit = { dateIso, _ -> onApplyManualFreeze(dateIso) },
    onStartRecoveryChallenge: (String) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val tokenProgress = if (eval.earnIntervalDays <= 0) 0f
    else eval.daysTowardNextToken.toFloat() / eval.earnIntervalDays.toFloat()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        shadowElevation = if (liteMode) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STREAK FREEZE & 48H RECOVERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${eval.tokens} / ${maxTokens.coerceIn(1, 10)} Freeze Tokens",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                Switch(checked = freezeEnabled, onCheckedChange = onToggleFreezeEnabled)
            }

            Text(
                text = "Earn 1 token per ${eval.earnIntervalDays} genuine days (${eval.daysTowardNextToken}/${eval.earnIntervalDays} toward next). Protected days preserve streak continuity without inflating $genuineTotalDays genuine rank days.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            LinearProgressIndicator(
                progress = { tokenProgress.coerceIn(0f, 1f) },
                color = colors.accent,
                trackColor = colors.surfaceRecessed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            if (freezeEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-apply on missed scheduled day",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Automatically protects active streaks within 48h",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(checked = autoFreezeEnabled, onCheckedChange = onToggleAutoFreeze)
                }

                if ((eval.eligibleManualRecoveryItems.isNotEmpty() || eval.eligibleManualRecoveryDates.isNotEmpty()) && eval.tokens > 0) {
                    Text(
                        text = "RECOVER MISSED DATE (48H WINDOW)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (eval.eligibleManualRecoveryItems.isNotEmpty()) {
                            eval.eligibleManualRecoveryItems.forEach { item ->
                                OutlinedButton(
                                    onClick = { onApplyManualFreezeHabit(item.dateIso, item.habitId) },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Freeze ${item.habitName} · ${item.dateIso} (1 token)", color = colors.accent)
                                }
                            }
                        } else {
                            eval.eligibleManualRecoveryDates.forEach { dateIso ->
                                OutlinedButton(
                                    onClick = { onApplyManualFreezeHabit(dateIso, null) },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Freeze $dateIso (1 token)", color = colors.accent)
                                }
                            }
                        }
                    }
                }

                if (eval.eligibleManualRecoveryDates.isNotEmpty()) {
                    val activeDates = recoveryChallenges.map { it.missedDateIso }.toSet()
                    val availableChallengeDates = eval.eligibleManualRecoveryDates.filter { it !in activeDates }
                    if (recoveryChallenges.isNotEmpty() || availableChallengeDates.isNotEmpty()) {
                        Text(
                            text = "OPT-IN RECOVERY CHALLENGE (NO FAKE LOGS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                        Text(
                            text = "Recover streak continuity by completing genuine today/tomorrow actions instead of spending a token. Never generates fake habit logs or rank days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        recoveryChallenges.filter { it.status != StreakRecoveryChallenge.STATUS_COMPLETED && it.status != StreakRecoveryChallenge.STATUS_DISMISSED }.forEach { ch ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceRecessed,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recovering ${ch.missedDateIso} · ${ch.completedSteps}/${ch.targetSteps} genuine completions",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        if (availableChallengeDates.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableChallengeDates.forEach { dIso ->
                                    OutlinedButton(
                                        onClick = { onStartRecoveryChallenge(dIso) },
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text("Start Challenge for $dIso", color = colors.accent)
                                    }
                                }
                            }
                        }
                    }
                }

                if (eval.history.isNotEmpty()) {
                    Text(
                        text = "PROTECTION HISTORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    eval.history.takeLast(5).reversed().forEach { rec ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = rec.dateIso,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = when (rec.mode) {
                                        "AUTO" -> "Auto-Freeze"
                                        "CHALLENGE" -> "Recovery Challenge"
                                        else -> "Manual Recovery"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                            Text(
                                text = StreakFreezeEngine.explainProtectionRecord(rec),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
