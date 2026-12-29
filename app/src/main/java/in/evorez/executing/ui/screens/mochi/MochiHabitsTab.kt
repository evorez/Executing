package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MochiHabitsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    widgetCtx: MochiWidgetHostContext,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenCreateHabit: () -> Unit,
    onOpenAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateAndHabit, selectedDateIso) {
        logsByDateAndHabit[selectedDateIso].orEmpty()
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
    val canCompleteSelectedDate = remember(selectedDateIso, today) {
        HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso, today)
    }

    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).currentStreak
        } ?: 0
    }
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val weekFractions = remember(allHabits, logsByDateAndHabit, weekDays, today) {
        weekDays.map { d ->
            val dIso = d.toString()
            val dLogs = logsByDateAndHabit[dIso].orEmpty()
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekDelta: Int? = if (thisWeekSummary.ratePercent != null && prevWeekSummary.ratePercent != null) {
        thisWeekSummary.ratePercent - prevWeekSummary.ratePercent
    } else null

    val todayLogsMap = remember(logsByDateAndHabit, todayIso) {
        logsByDateAndHabit[todayIso].orEmpty()
    }
    val todaySched = remember(allHabits, todayLogsMap, today) {
        HabitScheduleEngine.habitsForDate(allHabits, todayLogsMap, today)
    }
    val todayDone = remember(todaySched, todayLogsMap, today) {
        todaySched.count { h ->
            HabitScheduleEngine.resolveDayState(h, today, todayLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val nowMinutes = remember(today) { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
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
    val mochiTimelineStyle = remember(palette) {
        UniversalTimelineStyle(
            accent = palette.purpleBottom,
            onAccent = resolveAccentOnColor(palette.purpleBottom),
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.clayElevated,
            cardBorder = palette.cardBorder,
            chipBg = palette.clayWell,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = settings.liteMode
        )
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val mochiMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val mochiMoodByDate = remember(trackerLogs, mochiMoodTrackerId) {
        if (mochiMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == mochiMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val mochiJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val showMochiTopWidgets = settings.showClayWidgets ||
        settings.widgetCustomizationEnabled ||
        UniversalWidgetLayoutStore.hasUserSetWidgetsForEdition(settings, AppEdition.MOCHI)
    val mochiTimelineStartIndex = if (showMochiTopWidgets) 1 else 0
    val mochiTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = listState,
        timelineStartIndex = mochiTimelineStartIndex,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = mochiTimelineStyle,
                onSelectTimeline = { showTimelineView = it },
                trailingContent = {
                    UniversalJournalPillChip(style = mochiTimelineStyle, onClick = onOpenJournal)
                }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = mochiTimelineState,
                    style = mochiTimelineStyle
                )
            }
        }

        val densityTokens = ExecutingTheme.density
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 2.dp, bottom = LocalMochiBottomClearance.current),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(densityTokens.listSpacing)
        ) {
            if (showMochiTopWidgets) {
                item(key = "mochi_home_top_widgets") {
                    Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                        MochiWidgetSlot(
                            ctx = widgetCtx,
                            placement = UniversalWidgetPlacement.HOME_TOP,
                            sectionTitle = "Pinned Top",
                            lazyListState = listState,
                            showHeaderWhenEmpty = false
                        )
                    }
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = mochiTimelineState,
                style = mochiTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    haptics.habitCheck(true)
                    onToggleHabit(h, d.toString())
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onOpenAddForDate,
                keyPrefix = "mochi_tl",
                moodByDate = mochiMoodByDate,
                journalsByDate = mochiJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = settings.appLockEnabled,
                showJournalPreviews = settings.canShowJournalPreviews()
            )
        } else {

        // 1. Clean Borderless 7-Day Clay Pill Strip matching 1576.png
        item(key = "mochi_calendar_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedDate != today) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatFriendlyDateWithDay(selectedDate, today),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.purpleBottom.copy(alpha = 0.14f),
                            modifier = Modifier.clickable {
                                haptics.calendarSelect()
                                onSelectDate(today.toString())
                            }
                        ) {
                            Text(stringResource(R.string.a11y_today),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.purpleBottom,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                MochiClayWeekStrip(
                    selectedDate = selectedDate,
                    today = today,
                    dayCompletionRatio = { day ->
                        val iso = day.toString()
                        val dLogs = logsByDateAndHabit[iso].orEmpty()
                        val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                        if (dSched.isEmpty()) null
                        else dSched.count { h ->
                            HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                        }.toFloat() / dSched.size.toFloat()
                    },
                    onSelectDate = { day ->
                        onSelectDate(day.toString())
                    }
                )
            }
        }

        // 2. Today's Progress Airy Clay Section matching 1576.png
        item(key = "mochi_today_progress") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDate == today) "Today's Progress" else "${formatFriendlyDateWithDay(selectedDate, today)} Progress",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$completedCount / ${scheduledHabits.size}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.clayElevated,
                            shadowElevation = 0.dp,
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                onOpenFocus()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Adjust, contentDescription = stringResource(R.string.a11y_open_focus), tint = palette.purpleBottom, modifier = Modifier.size(14.dp))
                                Text(stringResource(R.string.shortcut_focus_short), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.purpleBottom,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable {
                                    haptics.buttonPress()
                                    onOpenCreateHabit()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_add_habit), tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                MochiClayProgressBar(progress = completionFraction, height = 14.dp)
            }
        }

        if (showMochiTopWidgets) {
            item(key = "mochi_home_middle_widgets") {
                MochiWidgetSlot(
                    ctx = widgetCtx,
                    placement = UniversalWidgetPlacement.HOME_MIDDLE,
                    sectionTitle = "Inside Feed",
                    lazyListState = listState,
                    showHeaderWhenEmpty = false
                )
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "mochi_at_risk_banner") {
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
            item(key = "mochi_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "mochi_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        // 3. Habit Rows OR Floating Clay Empty State (matches 1576.png bottom-right)
        if (scheduledHabits.isEmpty()) {
            item(key = "mochi_empty_state") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MochiClayClipboard3D(size = 124.dp)
                    Text(stringResource(R.string.ui_make_today_count),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = if (activeHabits.isEmpty()) {
                            "Create your first habit and start building consistency."
                        } else {
                            "Nothing scheduled for this day. Add a habit or import a list."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MochiClayButton(
                        text = "+ Create Habit",
                        onClick = onOpenCreateHabit,
                        modifier = Modifier.fillMaxWidth(0.70f)
                    )
                    if (phase4Actions != null) {
                        TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                            Text(stringResource(R.string.ui_paste_multiple), color = palette.purpleBottom)
                        }
                    }
                }
            }
        } else {
            val pendingHabits = scheduledHabits.filter { h ->
                val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedHabits = scheduledHabits.filter { h ->
                HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
            }
            val skippedHabits = scheduledHabits.filter { h ->
                HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            if (pendingHabits.isEmpty()) {
                item(key = "mochi_all_done_state") {
                    MochiClayCard(
                        cornerRadius = 20.dp,
                        padding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.mint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(stringResource(R.string.ui_today_s_done_well_executed),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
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
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.purpleBottom, contentColor = Color.White)
                                ) {
                                    Text(stringResource(R.string.ui_plan_tomorrow))
                                }
                            }
                        }
                    }
                }
            } else {
                items(pendingHabits, key = { "mochi_pending_${it.id}" }) { habit ->
                    MochiHabitRowCard(
                        habit = habit,
                        log = selectedLogsMap[habit.id],
                        isCompleted = false,
                        canComplete = canCompleteSelectedDate,
                        dateIso = selectedDateIso,
                        allLogs = allLogs,
                        onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                        onOpenDetail = { onOpenHabitDetail(habit.id) },
                        onEdit = { onEditHabit(habit) },
                        onDelete = { onDeleteHabit(habit.id) },
                        showDetails = false
                    )
                }
            }

            if (completedHabits.isNotEmpty()) {
                item(key = "mochi_completed_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            completedExpanded = !completedExpanded
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Completed (${completedHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (completedExpanded) {
                    items(completedHabits, key = { "mochi_done_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = true,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = {
                                // Direct uncheck for completed items across all habit types
                                onToggleHabit(habit, selectedDateIso)
                            },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = false
                        )
                    }
                }
            }

            if (skippedHabits.isNotEmpty()) {
                item(key = "mochi_skipped_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            skippedExpanded = !skippedExpanded
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Skipped (${skippedHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (skippedExpanded) {
                    items(skippedHabits, key = { "mochi_skipped_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = false,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = {
                                phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                    ?: onToggleHabit(habit, selectedDateIso)
                            },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = false
                        )
                    }
                }
            }
        }

        // 4. Universal Modular Widget Board (shows full board when enabled, or compact Gallery launcher when customization is on)
        if (showMochiTopWidgets) {
            item(key = "mochi_widget_board") {
                Spacer(modifier = Modifier.height(2.dp))
                MochiWidgetSlot(
                    ctx = widgetCtx,
                    placement = UniversalWidgetPlacement.HOME_BOTTOM,
                    sectionTitle = "Widgets",
                    lazyListState = listState,
                    showHeaderWhenEmpty = true
                )
            }
        } else if (settings.widgetCustomizationEnabled) {
            item(key = "mochi_widget_board") {
                Spacer(modifier = Modifier.height(2.dp))
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = { widgetCtx.onOpenGalleryForPlacement(UniversalWidgetPlacement.HOME_BOTTOM) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.ui_widget_gallery),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_pin_drag_widgets_from_any_theme_here),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.purpleBottom,
                            shadowElevation = 0.dp
                        ) {
                            Text(stringResource(R.string.ui_gallery),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
        }
        item(key = "home_personal_growth_strip") {
            Box(modifier = Modifier.padding(top = if (showTimelineView) 8.dp else 0.dp)) {
                `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = ExecutingTheme.settings)
            }
        }
        item(key = "mochi_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
    }
}
