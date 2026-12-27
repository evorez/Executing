package `in`.evorez.executing.ui.screens.neon

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.dismissSmartNextAction
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
internal fun NeonHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackerLogs: List<TrackerLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    widgetCtx: NeonWidgetHostContext,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalNeonColors.current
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

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateMap, selectedDateIso) { logsByDateMap[selectedDateIso].orEmpty() }

    val scheduledForDate = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
    }
    val completedForDate = remember(scheduledForDate, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        scheduledForDate.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }
    val pct = if (scheduledForDate.isNotEmpty() && !selectedDate.isAfter(today)) ((completedForDate * 100f) / scheduledForDate.size).toInt() else 0

    val tasksForDate = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }

    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val todayScore = remember(
        selectedDate,
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights,
        today,
        hasHistory
    ) {
        if (!hasHistory) null
        else {
            ExecutionScoreCalculator.calculateForDate(
                date = selectedDate,
                habits = allHabits,
                logsForDate = allLogs.filter { it.dateIso == selectedDateIso },
                tasksForDate = allTasks.filter { it.dateIso == selectedDateIso },
                journalEntriesForDate = journalEntries.filter { it.dateIso == selectedDateIso },
                trackerLogsForDate = trackerLogs.filter { it.dateIso == selectedDateIso },
                weights = settings.scoreWeights,
                today = today
            ).totalScore
        }
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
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
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "neon_home_top_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "PINNED TOP",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        // Asymmetric Progress Bento (Large Ring + 3 Stacked Telemetry Cards)
        item(key = "neon_progress_bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonGlassCard(
                    cornerRadius = 20.dp,
                    borderBrush = Brush.linearGradient(
                        listOf(palette.cyan.copy(alpha = 0.65f), palette.violet.copy(alpha = 0.65f), palette.magenta.copy(alpha = 0.65f))
                    ),
                    modifier = Modifier.weight(1.05f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NeonProgressRing(
                            percent = pct,
                            subtitle = "DAILY COMPLETE",
                            size = 132.dp,
                            strokeDp = 12.dp,
                            hasData = scheduledForDate.isNotEmpty()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonBentoStatCard(
                        icon = Icons.Outlined.LocalFireDepartment,
                        accent = palette.flameOrange,
                        value = "$bestStreak Day",
                        label = "STREAK",
                        onClick = { phase4Actions?.openStreakDetails?.invoke() }
                    )
                    NeonBentoStatCard(
                        icon = Icons.Outlined.Bolt,
                        accent = palette.magenta,
                        value = todayScore?.let { "$it / 100" } ?: "—",
                        label = "EXECUTION SCORE"
                    )
                    NeonBentoStatCard(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.lime,
                        value = "$completedForDate / ${scheduledForDate.size}",
                        label = "MISSIONS DONE"
                    )
                }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "neon_at_risk_banner") {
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
            item(key = "neon_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "neon_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        // 3) Compact 7-Day Cyber Strip
        item(key = "neon_week_strip") {
            NeonGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatFriendlyDateWithDay(selectedDate, today).uppercase(),
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.7.sp,
                            color = palette.cyan
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedDate != today) {
                                Text(stringResource(R.string.ui_today),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = palette.lime,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            onSelectDateIso(today.toString())
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(stringResource(R.string.ui_full_plan),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.magenta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        onOpenPlan()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayFmt = DateTimeFormatter.ofPattern("EEE")
                        weekDays.forEach { d ->
                            val iso = d.toString()
                            val selected = iso == selectedDateIso
                            val dayLogMap = logsByDateMap[iso].orEmpty()
                            val dayScheduled = HabitScheduleEngine.habitsForDate(allHabits, dayLogMap, d)
                            val dayDone = dayScheduled.isNotEmpty() && dayScheduled.all {
                                HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                            }
                            val dayPartial = !dayDone && dayScheduled.any {
                                HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(palette.violet.copy(alpha = 0.55f), palette.cyan.copy(alpha = 0.24f))
                                                    )
                                                )
                                                .border(1.1.dp, palette.cyan, RoundedCornerShape(12.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDateIso(iso)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = d.format(dayFmt).uppercase(),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else palette.inkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .then(
                                            when {
                                                dayDone -> Modifier.background(palette.lime)
                                                dayPartial -> Modifier
                                                    .background(palette.cyan.copy(alpha = 0.22f))
                                                    .border(1.4.dp, palette.cyan, CircleShape)
                                                !d.isAfter(today) -> Modifier.border(1.2.dp, palette.violet.copy(alpha = 0.65f), CircleShape)
                                                else -> Modifier.border(1.dp, palette.inkMuted.copy(alpha = 0.45f), CircleShape)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayDone) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF050814), modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "neon_home_middle_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        // 4) TODAY'S MISSIONS
        item(key = "neon_missions_header") {
            val heading = if (selectedDate == today) {
                "TODAY'S MISSIONS ($completedForDate/${scheduledForDate.size})"
            } else {
                "MISSIONS · ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d")).uppercase()} ($completedForDate/${scheduledForDate.size})"
            }
            NeonSectionHeader(
                title = heading,
                trailing = "+ ADD",
                modifier = Modifier.clickable {
                    haptics.buttonPress()
                    onOpenAdd()
                }
            )
        }

        if (scheduledForDate.isEmpty() && tasksForDate.isEmpty()) {
            item(key = "neon_missions_empty") {
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenAdd) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.ui_make_today_count), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text(stringResource(R.string.ui_deploy_a_habit_add_a_task_or_paste_a_list), style = MaterialTheme.typography.bodySmall, color = palette.cyan)
                        if (phase4Actions != null) {
                            Text(stringResource(R.string.ui_paste_multiple_2),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.magenta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        phase4Actions.openSmartPaste(selectedDateIso)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        } else {
            val remainingForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedListForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
            }
            val skippedListForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            if (remainingForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_active") {
                    NeonGlassCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingForDate.forEachIndexed { idx, habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                val frac = HabitScheduleEngine.progressFraction(habit, log)
                                val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                    StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                }
                                NeonMissionRow(
                                    habit = habit,
                                    log = log,
                                    done = false,
                                    progressFraction = frac,
                                    streakDays = hStreak,
                                    canComplete = canCompleteSel,
                                    onToggle = {
                                        if (!canCompleteSel) return@NeonMissionRow
                                        haptics.habitCheck(true)
                                        onToggleHabitOnDate(habit, selectedDateIso)
                                    },
                                    onOpenDetail = {
                                        haptics.buttonPress()
                                        onOpenHabitDetail(habit.id)
                                    }
                                )
                                if (idx < remainingForDate.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (scheduledForDate.isNotEmpty()) {
                item(key = "neon_missions_all_done") {
                    NeonGlassCard(cornerRadius = 16.dp) {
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
                                    tint = palette.lime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(stringResource(R.string.ui_today_s_done_well_executed),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.lime
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (phase4Actions != null) {
                                    Text(stringResource(R.string.ui_review_day_2),
                                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = palette.cyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                phase4Actions.openDayClosing()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                Text(stringResource(R.string.ui_plan_tomorrow_2),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = palette.magenta,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.buttonPress()
                                            onOpenPlan()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (tasksForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_scheduled_tasks") {
                    NeonGlassCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tasksForDate.forEachIndexed { idx, task ->
                                val isSkipped = !task.isCompleted &&
                                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = canCompleteSel && phase4Actions != null,
                                    isCompleted = task.isCompleted,
                                    isSkipped = isSkipped,
                                    shape = RoundedCornerShape(14.dp),
                                    liteMode = settings.liteMode,
                                    reduceMotion = ExecutingTheme.reduceMotion,
                                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.cardBg)
                                            .clickable(enabled = canCompleteSel) {
                                                haptics.habitCheck(!task.isCompleted)
                                                onToggleTask(task)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        NeonMissionCheckbox(
                                            done = task.isCompleted,
                                            enabled = canCompleteSel,
                                            onToggle = {
                                                haptics.habitCheck(!task.isCompleted)
                                                onToggleTask(task)
                                            }
                                        )
                                    }
                                }
                                if (idx < tasksForDate.lastIndex) {
                                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (completedListForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_completed") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    completedExpanded = !completedExpanded
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "COMPLETED (${completedListForDate.size})",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = palette.lime
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = completedExpanded) {
                            NeonGlassCard(cornerRadius = 18.dp) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    completedListForDate.forEachIndexed { idx, habit ->
                                        val log = logByHabitAndDate[habit.id to selectedDateIso]
                                        val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                            StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                        }
                                        NeonMissionRow(
                                            habit = habit,
                                            log = log,
                                            done = true,
                                            progressFraction = 1f,
                                            streakDays = hStreak,
                                            canComplete = canCompleteSel,
                                            onToggle = {
                                                if (!canCompleteSel) return@NeonMissionRow
                                                haptics.habitCheck(false)
                                                onToggleHabitOnDate(habit, selectedDateIso)
                                            },
                                            onOpenDetail = {
                                                haptics.buttonPress()
                                                onOpenHabitDetail(habit.id)
                                            }
                                        )
                                        if (idx < completedListForDate.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (skippedListForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_skipped") {
                    var skippedExpanded by rememberSaveable(selectedDateIso) { mutableStateOf(false) }
                    NeonGlassCard(cornerRadius = 16.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.buttonPress()
                                        skippedExpanded = !skippedExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SKIPPED (${skippedListForDate.size})",
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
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
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    skippedListForDate.forEachIndexed { idx, habit ->
                                        val log = logByHabitAndDate[habit.id to selectedDateIso]
                                        val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                            StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                        }
                                        NeonMissionRow(
                                            habit = habit,
                                            log = log,
                                            done = false,
                                            progressFraction = 0f,
                                            streakDays = hStreak,
                                            canComplete = canCompleteSel,
                                            onToggle = {
                                                if (!canCompleteSel) return@NeonMissionRow
                                                phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                                    ?: onToggleHabitOnDate(habit, selectedDateIso)
                                            },
                                            onOpenDetail = {
                                                haptics.buttonPress()
                                                onOpenHabitDetail(habit.id)
                                            }
                                        )
                                        if (idx < skippedListForDate.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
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

        // 5) Functional EXECUTE NOW >> Quick Action -> Focus Studio
        item(key = "neon_execute_now") {
            NeonChamferButton(
                label = "EXECUTE NOW",
                leadingIcon = Icons.Outlined.FlashOn,
                trailingText = ">>",
                brush = Brush.horizontalGradient(
                    listOf(palette.lime, palette.cyan, palette.magenta)
                ),
                onClick = {
                    haptics.buttonPress()
                    onOpenFocus()
                }
            )
        }

        item(key = "neon_universal_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "NEON WIDGETS",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = ExecutingTheme.settings)
        }

        item(key = "neon_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
