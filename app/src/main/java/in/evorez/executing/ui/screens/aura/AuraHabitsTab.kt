package `in`.evorez.executing.ui.screens.aura

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

// =========================================================================
// SCREEN 1 — TODAY (Aura Glass + Universal All-Widget Board)
// =========================================================================
@Composable
internal fun AuraHomeTab(
    settings: AppSettings,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onQuickAdd: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val today = rememberCurrentLocalDate()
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
        widgetCtx.data,
        today,
        nowMinutes
    ) {
        if (!settings.showSmartNextAction) null
        else SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = nowMinutes,
            habits = widgetCtx.data.activeHabits,
            habitLogs = widgetCtx.data.allLogs,
            tasks = widgetCtx.data.allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    val trimmedName = settings.userName.trim()
    val greetingHeader = remember(trimmedName) {
        val period = when (LocalTime.now().hour) {
            in 4..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            else -> "GOOD EVENING"
        }
        if (trimmedName.isNotEmpty()) "$period," else period
    }
    val headlineText = if (trimmedName.isNotEmpty()) "$trimmedName." else "Today."

    val densityTokens = ExecutingTheme.density
    val todayLogsMap = remember(widgetCtx.data.allLogs, today) {
        val todayIso = today.toString()
        widgetCtx.data.allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val scheduledToday = remember(widgetCtx.data.activeHabits, todayLogsMap, today) {
        HabitScheduleEngine.habitsForDate(widgetCtx.data.activeHabits, todayLogsMap, today)
    }
    val completedToday = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday.count {
            HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) == HabitDayState.COMPLETED
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "aura_home_top_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        if (settings.showGreetings) {
            item(key = "aura_greeting") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greetingHeader,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.6.sp
                            ),
                            color = palette.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 31.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = palette.inkPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = if (scheduledToday.isEmpty()) "0 scheduled" else "$completedToday / ${scheduledToday.size} done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "aura_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = widgetCtx.data.activeHabits,
                    logs = widgetCtx.data.allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "aura_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "aura_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        item(key = "aura_home_middle_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = settings)
        }

        item(key = "aura_universal_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "Aura Widgets",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "aura_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// =========================================================================
// SCREEN 2 — HABITS (365-Day Complete Year Timeline + All Habits Matrix)
// =========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AuraHabitsTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onQuickAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val today = rememberCurrentLocalDate()
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val habitsListState = rememberLazyListState()

    val categories = remember(activeHabits) {
        val extras = activeHabits.map { it.category.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        listOf("All") + extras
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val matrixDays = remember(selectedDate) { (4 downTo 0).map { selectedDate.minusDays(it.toLong()) } }

    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) {
        allTasks.groupBy { it.dateIso }
    }
    val auraMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val auraMoodByDate = remember(trackerLogs, auraMoodTrackerId) {
        if (auraMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == auraMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val auraJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }

    val selectedLogsMap = remember(logsByDateAndHabit, selectedDate) {
        logsByDateAndHabit[selectedDate.toString()].orEmpty()
    }
    val topPriorityResolution = remember(allHabits, selectedLogsMap, allTasks, widgetCtx.data.settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = allTasks,
            skippedTaskKeys = widgetCtx.data.settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val filteredHabits = remember(activeHabits, selectedCategory, topPriorityHabitIds) {
        val base = if (selectedCategory == "All") activeHabits
        else activeHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        base.sortedWith(
            compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )
    }
    val timelineHabits = remember(allHabits, selectedCategory) {
        if (selectedCategory == "All") allHabits
        else allHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val timelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.accent,
            onAccent = Color.White,
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.chipInactiveBg,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val timelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = habitsListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_tasks_habits),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = palette.inkPrimary
                )
                UniversalJournalPillChip(style = timelineStyle, onClick = onOpenJournal)
            }

            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = timelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )

            if (categories.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(auraGlassChipFill(selected))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.accent.copy(alpha = 0.5f) else palette.cardBorder.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = if (selected) Color.White else palette.inkSecondary
                            )
                        }
                    }
                }
            }

            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = timelineState,
                    style = timelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()
        var auraCompletedExpanded by rememberSaveable { mutableStateOf(false) }
        var auraSkippedExpanded by rememberSaveable { mutableStateOf(false) }

        LazyColumn(
            state = habitsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "aura_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 6.dp else 0.dp)) {
                    AuraWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Habits Widgets",
                        lazyListState = habitsListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
                universalCompactTimelineItems(
                state = timelineState,
                style = timelineStyle,
                habits = timelineHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = onToggleHabitOnDate,
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onQuickAddForDate,
                keyPrefix = "aura_tl",
                moodByDate = auraMoodByDate,
                journalsByDate = auraJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {
            // 7-day strip with < ... > and compact Today toggle on the right
            item {
                val isTodaySelected = selectedDate == today
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onSelectDate(selectedDate.minusWeeks(1)) },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(R.string.a11y_previous_week), tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                    }

                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> palette.accent
                                        isToday -> palette.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(day) }
                                .padding(horizontal = 2.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = DateLabels.weekdayShort(day.dayOfWeek),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White.copy(alpha = 0.88f) else palette.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> palette.accent
                                    else -> palette.inkPrimary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusWeeks(1)) },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(R.string.a11y_next_week), tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isTodaySelected) SolidColor(palette.accent) else auraGlassChipFill(false))
                            .border(
                                width = 1.dp,
                                color = if (isTodaySelected) palette.accent else palette.accent.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectDate(today) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.a11y_today),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTodaySelected) Color.White else palette.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (filteredHabits.isEmpty()) {
                item {
                    AuraCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No habits in $selectedCategory yet",
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(R.string.ui_tap_below_to_create_a_new_habit),
                                color = palette.inkSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                val selectedIso = selectedDate.toString()
                val selDayLogs = logsByDateAndHabit[selectedIso].orEmpty()
                val pendingAuraHabits = filteredHabits.filter { h ->
                    val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today)
                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                }
                val completedAuraHabits = filteredHabits.filter { h ->
                    HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today) == HabitDayState.COMPLETED
                }
                val skippedAuraHabits = filteredHabits.filter { h ->
                    HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
                }

                items(pendingAuraHabits, key = { "aura_pending_${it.id}" }) { habit ->
                    AuraHabitMatrixCard(
                        habit = habit,
                        selectedDate = selectedDate,
                        today = today,
                        matrixDays = matrixDays,
                        logsByDateAndHabit = logsByDateAndHabit,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onLongPressHabit = onLongPressHabit,
                        onToggleHabitOnDate = onToggleHabitOnDate
                    )
                }

                if (completedAuraHabits.isNotEmpty()) {
                    item(key = "aura_completed_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { auraCompletedExpanded = !auraCompletedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed (${completedAuraHabits.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (auraCompletedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (auraCompletedExpanded) {
                        items(completedAuraHabits, key = { "aura_done_${it.id}" }) { habit ->
                            AuraHabitMatrixCard(
                                habit = habit,
                                selectedDate = selectedDate,
                                today = today,
                                matrixDays = matrixDays,
                                logsByDateAndHabit = logsByDateAndHabit,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = onLongPressHabit,
                                onToggleHabitOnDate = onToggleHabitOnDate
                            )
                        }
                    }
                }

                if (skippedAuraHabits.isNotEmpty()) {
                    item(key = "aura_skipped_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { auraSkippedExpanded = !auraSkippedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skipped (${skippedAuraHabits.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (auraSkippedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (auraSkippedExpanded) {
                        items(skippedAuraHabits, key = { "aura_skipped_${it.id}" }) { habit ->
                            AuraHabitMatrixCard(
                                habit = habit,
                                selectedDate = selectedDate,
                                today = today,
                                matrixDays = matrixDays,
                                logsByDateAndHabit = logsByDateAndHabit,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = onLongPressHabit,
                                onToggleHabitOnDate = onToggleHabitOnDate
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
