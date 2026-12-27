package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LuminaTodayTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    selectedDateIso: String,
    widgetCtx: LuminaWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenCreateHabit: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekDays = remember(selectedDate, firstDayOfWeek) {
        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }

    val topPriorityResolution = remember(allHabits, selectedLogsMap, allTasks, settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val scheduledHabits = remember(allHabits, selectedLogsMap, selectedDate, topPriorityHabitIds) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val completedCount = remember(scheduledHabits, selectedLogsMap, selectedDate, today) {
        scheduledHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val completionFraction = if (scheduledHabits.isEmpty()) 0f else completedCount.toFloat() / scheduledHabits.size.toFloat()
    val completionPercent = (completionFraction * 100).toInt()

    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).currentStreak } ?: 0
    }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val energyScore: Int? = remember(
        allHabits,
        selectedLogsMap,
        allTasks,
        journalEntries,
        trackerLogs,
        selectedDate,
        selectedDateIso,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForDate(
            date = selectedDate,
            habits = allHabits,
            logsForDate = selectedLogsMap.values.toList(),
            tasksForDate = allTasks.filter { it.dateIso == selectedDateIso },
            journalEntriesForDate = journalEntries.filter { it.dateIso == selectedDateIso },
            trackerLogsForDate = trackerLogs.filter { it.dateIso == selectedDateIso },
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val weekCurve = remember(allHabits, logsByDate, weekDays, today) {
        weekDays.map { day ->
            val iso = day.toString()
            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekDelta: Int? = if (hasHistory && thisWeekSummary.ratePercent != null && prevWeekSummary.ratePercent != null && prevWeekSummary.scheduledCount >= 4) {
        thisWeekSummary.ratePercent - prevWeekSummary.ratePercent
    } else null

    val bestTimeLabel: String? = remember(allHabits, allLogs, focusSessions) {
        ExecutionStatsCalculator.computeBestTimeWindow(allHabits, allLogs, focusSessions)
    }

    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val nowMinutes = remember(today) { LocalTime.now().let { it.hour * 60 + it.minute } }
    val smartNextRecommendation = remember(
        settings.showSmartNextAction,
        settings.showDayClosingPrompt,
        settings.dismissedNextActionDateIso,
        settings.dismissedNextActionKeys,
        settings.dayClosingCompletedDateIso,
        settings.waterCupSizeMl,
        settings.activeFocusRunning,
        settings.activeFocusAccumulatedMs,
        settings.activeFocusLinkedHabitId,
        settings.activeFocusLinkedTaskId,
        settings.activeFocusLinkedGoalId,
        settings.activeFocusLabel,
        activeHabits,
        allLogs,
        allTasks,
        widgetCtx.data.allBlocks,
        widgetCtx.data.trackers,
        today,
        nowMinutes
    ) {
        if (!settings.showSmartNextAction) null
        else SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = nowMinutes,
            habits = activeHabits,
            habitLogs = allLogs,
            tasks = allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    val densityTokens = ExecutingTheme.density
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "lumina_home_top_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "lumina_week_strip") {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
                    if (selectedDate != today) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violet.copy(alpha = 0.14f),
                                modifier = Modifier.clickable {
                                    haptics.calendarSelect()
                                    onSelectDate(today.toString())
                                }
                            ) {
                                Text(stringResource(R.string.a11y_today),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.violet,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val iso = day.toString()
                            val isSelected = iso == selectedDateIso
                            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                            val allDone = dSched.isNotEmpty() && dSched.all { h ->
                                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(palette.violet, palette.indigo))
                                        else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDate(iso)
                                    }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = DateLabels.weekdayShort(day.dayOfWeek),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.inkSecondary
                                )
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else palette.inkPrimary
                                )
                                if (allDone) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else palette.emerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (isSelected) palette.violet else Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 7.dp else 14.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 0.dp else 1.5.dp,
                                                color = if (isSelected) Color.Transparent else palette.inkMuted.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "lumina_hero_bento") {
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(0.95f).height(168.dp),
                        cornerRadius = 22.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LuminaProgressRing(
                                progress = completionFraction,
                                percentText = if (scheduledHabits.isEmpty()) "No Data" else "$completionPercent%",
                                subtitleText = if (scheduledHabits.isEmpty()) "No tasks" else "Complete",
                                ringSize = 122.dp,
                                strokeWidth = 12.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.25f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminaGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp),
                                cornerRadius = 18.dp,
                                onClick = { phase4Actions?.openStreakDetails?.invoke() }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(palette.peachSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "$bestStreak days",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(stringResource(R.string.ui_current_streak),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            LuminaGlassCard(modifier = Modifier.weight(1f).height(76.dp), cornerRadius = 18.dp) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.sky, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = energyScore?.let { "$it/100" } ?: "—",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(stringResource(R.string.ui_energy_focus),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.fillMaxWidth().height(82.dp),
                            cornerRadius = 18.dp,
                            onClick = onOpenInsights
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.ui_weekly_trend),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = when {
                                            weekDelta == null -> "—"
                                            weekDelta > 0 -> "↑ +$weekDelta%"
                                            weekDelta < 0 -> "↓ $weekDelta%"
                                            else -> "0%"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            weekDelta == null -> palette.inkMuted
                                            weekDelta > 0 -> palette.emerald
                                            weekDelta < 0 -> palette.orange
                                            else -> palette.inkSecondary
                                        }
                                    )
                                }
                                LuminaMiniSparkline(
                                    points = weekCurve,
                                    lineColor = palette.violet,
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                )
                            }
                        }
                    }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "lumina_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = activeHabits,
                    logs = allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "lumina_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "lumina_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        item(key = "lumina_home_middle_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "lumina_today_habits") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (selectedDate == today) "Today" else formatFriendlyDateWithDay(selectedDate),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "$completedCount of ${scheduledHabits.size} completed",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violet,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onOpenCreateHabit()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.ui_new), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }

                    if (scheduledHabits.isEmpty()) {
                        LuminaGlassCard(cornerRadius = 20.dp, onClick = onOpenCreateHabit) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(28.dp))
                                Text(stringResource(R.string.ui_make_today_count), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_create_a_habit_or_import_a_list_to_begin), style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                                if (phase4Actions != null) {
                                    TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                                        Text(stringResource(R.string.ui_paste_multiple), color = palette.violet)
                                    }
                                }
                            }
                        }
                        } else {
                            val remainingHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            val completedHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            val skippedHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            var completedExpanded by rememberSaveable { mutableStateOf(false) }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingHabits.isNotEmpty()) {
                                    LuminaGlassCard(cornerRadius = 18.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.7f))
                                        ) {
                                            remainingHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                                    StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                                }
                                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                val curRecVal = selectedLogsMap[habit.id]?.recordedValue ?: 0.0
                                                LuminaCompactHabitRow(
                                                    habit = habit,
                                                    isDone = false,
                                                    isSkipped = selectedLogsMap[habit.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    trailingExtra = if (canCompleteSel && phase4Actions != null &&
                                                        (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                                    ) {
                                                        {
                                                            HabitSmartQuickActionPill(
                                                                habit = habit,
                                                                log = selectedLogsMap[habit.id],
                                                                linkedTracker = null,
                                                                waterCupSizeMl = settings.waterCupSizeMl,
                                                                onToggleBoolean = { onToggleHabit(habit, selectedDateIso) },
                                                                onQuickIncrement = { delta ->
                                                                    phase4Actions.incrementHabitQuickly(habit, selectedDateIso, delta)
                                                                },
                                                                onOpenQuickLog = {
                                                                    phase4Actions.openQuickLogForHabit(habit, selectedDateIso)
                                                                },
                                                                onLaunchFocus = {
                                                                    phase4Actions.launchFocusForHabit(habit, curRecVal)
                                                                }
                                                            )
                                                        }
                                                    } else null,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaCompactHabitRow
                                                        haptics.habitCheck(true)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    }
                                                )
                                                if (idx < remainingHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LuminaGlassCard(cornerRadius = 18.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.emerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(stringResource(R.string.ui_today_s_done_well_executed),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.emerald
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (phase4Actions != null) {
                                                    OutlinedButton(
                                                        onClick = { phase4Actions.openDayClosing() },
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(stringResource(R.string.ui_review_day))
                                                    }
                                                }
                                                Button(
                                                    onClick = onOpenCreateHabit,
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(999.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White)
                                                ) {
                                                    Text(stringResource(R.string.ui_plan_tomorrow))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (completedHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedHabits.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = completedExpanded) {
                                        LuminaGlassCard(cornerRadius = 18.dp) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoft.copy(alpha = 0.7f))
                                            ) {
                                                completedHabits.forEachIndexed { idx, habit ->
                                                    val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                                        StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                                    }
                                                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                    LuminaCompactHabitRow(
                                                        habit = habit,
                                                        isDone = true,
                                                        dateIso = selectedDateIso,
                                                        streakDays = hStreak,
                                                        canComplete = canCompleteSel,
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onCheck = {
                                                            if (!canCompleteSel) return@LuminaCompactHabitRow
                                                            haptics.habitCheck(false)
                                                            onToggleHabit(habit, selectedDateIso)
                                                        }
                                                    )
                                                    if (idx < completedHabits.lastIndex) {
                                                        HorizontalDivider(
                                                            color = palette.divider,
                                                            modifier = Modifier.padding(horizontal = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (skippedHabits.isNotEmpty()) {
                                    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptics.buttonPress()
                                                    skippedExpanded = !skippedExpanded
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Skipped (${skippedHabits.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.inkSecondary
                                            )
                                            Icon(
                                                imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = null,
                                                tint = palette.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = skippedExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoft.copy(alpha = 0.7f))
                                            ) {
                                                skippedHabits.forEachIndexed { idx, habit ->
                                                    val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                                        StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                                    }
                                                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                    LuminaCompactHabitRow(
                                                        habit = habit,
                                                        isDone = false,
                                                        isSkipped = true,
                                                        dateIso = selectedDateIso,
                                                        streakDays = hStreak,
                                                        canComplete = canCompleteSel,
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onCheck = {
                                                            if (!canCompleteSel) return@LuminaCompactHabitRow
                                                            phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                                                ?: onToggleHabit(habit, selectedDateIso)
                                                        }
                                                    )
                                                    if (idx < skippedHabits.lastIndex) {
                                                        HorizontalDivider(
                                                            color = palette.divider,
                                                            modifier = Modifier.padding(horizontal = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
            }
        }

        item(key = "lumina_insights") {
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        onClick = onOpenInsights
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Color(0xFFEAB308), modifier = Modifier.size(17.dp))
                                Text(
                                    text = bestTimeLabel?.let { "Best time: ${it.lowercase()}" } ?: "Building pattern",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = bestTimeLabel?.let {
                                    "Your completed logs and focus sessions peak in the ${it.lowercase()}."
                                } ?: "Complete a few habits or focus sessions to uncover your peak time of day.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        tint = palette.emeraldSoft,
                        borderColor = palette.emerald.copy(alpha = 0.28f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(17.dp))
                                Text(
                                    text = if (completionPercent >= 70) "On track!" else "Keep going!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = "You've completed $completionPercent% of today's habits.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.emerald.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(completionFraction.coerceAtLeast(0.04f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.emerald)
                                    )
                                }
                                Text(
                                    text = "$completionPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                        }
                    }
            }
        }

        item(key = "lumina_universal_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "Widgets",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = ExecutingTheme.settings)
        }

        item(key = "lumina_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
