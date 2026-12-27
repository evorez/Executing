package `in`.evorez.executing.ui.screens.vertex

import `in`.evorez.executing.ui.dismissSmartNextAction
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal fun VertexHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int?, String, List<Float>>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    widgetCtx: VertexWidgetHostContext,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: (ScheduleType) -> Unit,
    onOpenScoreStats: () -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val todayIso = remember(today) { today.toString() }
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val todayLogs = logsByDate[selectedDateIso].orEmpty()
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
        widgetCtx.data.allLogs,
        widgetCtx.data.allTasks,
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
            habitLogs = widgetCtx.data.allLogs,
            tasks = widgetCtx.data.allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }

    val topPriorityResolution = remember(allHabits, todayLogs, widgetCtx.data.allTasks, settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = todayLogs,
            allTasks = widgetCtx.data.allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val todayItems = remember(allHabits, todayLogs, selectedDate, topPriorityHabitIds) {
        HabitScheduleEngine.habitsForDate(allHabits, todayLogs, selectedDate)
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val completedItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today) == HabitDayState.COMPLETED
        }
    }
    val skippedItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
        }
    }
    val remainingItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            val st = HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today)
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }

    val totalCount = todayItems.size
    val doneCount = completedItems.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "vertexHomeProgress")
    val pct = (progress * 100).toInt()
    val topStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekDays = remember(today, firstDayOfWeek) {
        val start = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(firstDayOfWeek))
        (0..6).map { start.plusDays(it.toLong()) }
    }
    val listState = rememberLazyListState()

    val densityTokens = ExecutingTheme.density
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "vertex_home_top_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "vertex_score") {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third,
                onClick = onOpenScoreStats
            )
        }

        item(key = "vertex_progress_ring") {
            VertexGlassCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        VertexHeroRing(
                            progress = animatedProgress,
                            centerLabel = if (totalCount == 0) "No Data" else "$doneCount/$totalCount",
                            subLabel = if (totalCount == 0) "No tasks" else "$pct%",
                            size = 86.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when {
                                    totalCount == 0 -> "Ready to build?"
                                    doneCount == totalCount -> "Target Locked & Complete"
                                    else -> "Today's Execution"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = when {
                                    totalCount == 0 -> "Tap + to add a task or habit."
                                    doneCount == totalCount -> "All $totalCount scheduled items finished."
                                    else -> "${totalCount - doneCount} remaining for today."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.flameSoft,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            phase4Actions?.openStreakDetails?.invoke()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = palette.flameOrange,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "$topStreak day streak",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.flameOrange
                                        )
                                    }
                                }
                        }
                    }
                }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "vertex_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = activeHabits,
                    logs = widgetCtx.data.allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "vertex_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "vertex_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        item(key = "vertex_home_middle_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "vertex_weekly_pulse") {
            VertexGlassCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_weekly_pulse),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            if (selectedDate != today) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.accentSoft,
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            selectedDateIso = todayIso
                                        }
                                ) {
                                    Text(stringResource(R.string.a11y_today),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekDays.forEach { d ->
                                val iso = d.toString()
                                val isToday = d == today
                                val isSelected = iso == selectedDateIso
                                val dLogs = logsByDate[iso].orEmpty()
                                val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                                val completed = scheduled.count {
                                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                                }
                                val allDone = scheduled.isNotEmpty() && completed == scheduled.size
                                val partial = completed > 0 && !allDone

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            selectedDateIso = iso
                                        }
                                        .padding(vertical = 3.dp)
                                ) {
                                    Text(
                                        text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected || isToday) palette.accent else palette.inkSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    allDone -> palette.accent
                                                    isSelected -> palette.accentSoft
                                                    partial -> palette.accentSoft
                                                    isToday -> palette.accentSoft
                                                    else -> palette.cardSoft
                                                }
                                            )
                                            .then(
                                                if (isSelected || (isToday && !allDone)) {
                                                    Modifier.border(
                                                        if (isSelected) 2.dp else 1.5.dp,
                                                        palette.accent,
                                                        CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            allDone -> Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = stringResource(R.string.a11y_completed),
                                                tint = palette.onAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            partial -> Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.accent)
                                            )
                                            else -> Text(
                                                text = "${d.dayOfMonth}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (isSelected || isToday) palette.accent else palette.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }

        item(key = "vertex_today_execution") {
            val canToggleSelectedDate = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
            if (todayItems.isEmpty()) {
                    VertexGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(stringResource(R.string.ui_make_today_count),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_create_a_habit_add_a_task_or_paste_a_list_to_lock_in_toda),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onCreateNew(ScheduleType.DAILY) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(stringResource(R.string.ui_create_habit), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onCreateNew(ScheduleType.ONCE) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.cardBorder)
                                ) {
                                    Text(stringResource(R.string.ui_add_task_2), color = palette.accent)
                                }
                            }
                            if (phase4Actions != null) {
                                TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                                    Text(stringResource(R.string.ui_paste_multiple), color = palette.accent)
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedDate == today) "Today's Execution" else "${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))} Execution",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${remainingItems.size} remaining",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkSecondary
                            )
                        }

                        if (remainingItems.isNotEmpty()) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    remainingItems.forEachIndexed { idx, habit ->
                                        VertexHabitRow(
                                            habit = habit,
                                            log = todayLogs[habit.id],
                                            streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                            isCompleted = false,
                                            onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, false) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            showDetails = false,
                                            canComplete = canToggleSelectedDate,
                                            dateIso = selectedDateIso
                                        )
                                        if (idx < remainingItems.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.55f),
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            VertexGlassCard {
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
                                            tint = palette.accent,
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
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, palette.cardBorder)
                                            ) {
                                                Text(stringResource(R.string.ui_review_day), color = palette.inkPrimary)
                                            }
                                        }
                                        Button(
                                            onClick = { onCreateNew(ScheduleType.ONCE) },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(stringResource(R.string.ui_plan_tomorrow), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (completedItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        completedExpanded = !completedExpanded
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Completed (${completedItems.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                                VertexGlassCard {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        completedItems.forEachIndexed { idx, habit ->
                                            VertexHabitRow(
                                                habit = habit,
                                                log = todayLogs[habit.id],
                                                streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                                isCompleted = true,
                                                onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, true) },
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onEdit = { onEditHabit(habit) },
                                                showDetails = false,
                                                canComplete = canToggleSelectedDate,
                                                dateIso = selectedDateIso
                                            )
                                            if (idx < completedItems.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.cardBorder.copy(alpha = 0.55f),
                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (skippedItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        skippedExpanded = !skippedExpanded
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Skipped (${skippedItems.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                                VertexGlassCard {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        skippedItems.forEachIndexed { idx, habit ->
                                            VertexHabitRow(
                                                habit = habit,
                                                log = todayLogs[habit.id],
                                                streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                                isCompleted = false,
                                                onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, false) },
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onEdit = { onEditHabit(habit) },
                                                showDetails = false,
                                                canComplete = canToggleSelectedDate,
                                                dateIso = selectedDateIso
                                            )
                                            if (idx < skippedItems.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.cardBorder.copy(alpha = 0.55f),
                                                    modifier = Modifier.padding(horizontal = 16.dp)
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

        item(key = "vertex_universal_widgets") {
            VertexWidgetSlot(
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

        item(key = "vertex_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/*                               2. TASKS TAB                                 */
/* -------------------------------------------------------------------------- */

internal enum class VertexTaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    RECURRING("Recurring")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
