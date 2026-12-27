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
                    Text(stringResource(R.string.ui_execution_streak),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(stringResource(R.string.ui_genuine_consistency_calendar_breakdown),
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
                    Text(stringResource(R.string.ui_ranks),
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
                                Text(stringResource(R.string.ui_how_streaks_ranks_are_verified),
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
internal fun StreakHeroOverviewCard(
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
                        Text(stringResource(R.string.ui_current_execution_streak),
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
                            Text(stringResource(R.string.ui_all_discipline_milestones_unlocked),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_365_genuine_execution_days_verified_the_executor_status_a),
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
internal fun StreakMetricCell(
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
internal fun LastSevenDaysCard(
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
                Text(stringResource(R.string.ui_last_7_days),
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
