package `in`.evorez.executing.ui.screens.neon

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.unskipTask
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NeonPlanTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    goals: List<GoalWithMilestones>,
    routines: List<RoutineWithHabits>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleTopThree: (HabitEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenAddForDate: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val palette = LocalNeonColors.current
    val settings = ExecutingTheme.settings
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val planListState = rememberLazyListState()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val neonCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    LaunchedEffect(selectedDate) {
        if (neonCalController.selectedDate != selectedDate) {
            neonCalController.selectDate(selectedDate)
        }
    }

    var dayDetailsExpanded by rememberSaveable { mutableStateOf(true) }
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateMap, selectedDateIso) { logsByDateMap[selectedDateIso].orEmpty() }
    val selectedDayHabits = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
            .sortedWith(compareBy<HabitEntity> { it.startTimeMinutes ?: it.reminderTimeMinutes ?: Int.MAX_VALUE }.thenBy { it.sortOrder })
    }
    val selectedDayTasks = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }
    val topPriorityResolution = remember(selectedDate, allHabits, selectedLogsMap, selectedDayTasks, settings.skippedTaskKeys, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = selectedDayTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topThreeHabits = topPriorityResolution.topPriorityHabits
    val selectedDayBlocks = remember(allBlocks, selectedDateIso) {
        allBlocks.filter { it.dateIso == selectedDateIso }.sortedBy { it.startMinutes }
    }

    LazyColumn(
        state = planListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "neon_plan_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "PLANNER WIDGETS",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "neon_plan_header") {
            val planJournalStyle = remember(palette) {
                UniversalTimelineStyle(
                    accent = palette.cyan,
                    onAccent = resolveAccentOnColor(palette.cyan),
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.cardBg,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.cardSoft,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = false
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_plan),
                        fontFamily = ExecutingFonts.ManropeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = palette.inkPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UniversalJournalPillChip(style = planJournalStyle, onClick = onOpenJournal)
                    Surface(
                        shape = CyberChamferShape(cutDp = 7.dp),
                        color = palette.cyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.cyan),
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            onOpenAddForDate()
                        }
                    ) {
                        Text(stringResource(R.string.ui_add),
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = palette.cyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Universal Expandable Calendar (Compact Weekly -> Full Monthly)
        item(key = "neon_plan_calendar") {
            val neonCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerBorderBrush = Brush.verticalGradient(listOf(palette.cyan.copy(alpha = 0.55f), palette.magenta.copy(alpha = 0.35f))),
                containerCornerRadius = 20.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardSoft,
                navButtonIcon = palette.inkPrimary,
                accent = palette.cyan,
                onAccent = resolveAccentOnColor(palette.cyan),
                selectedBg = palette.violet.copy(alpha = 0.50f),
                selectedBorder = palette.cyan,
                selectedText = Color.White,
                todayBorder = palette.magenta.copy(alpha = 0.75f),
                todayText = palette.cyan,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkSecondary,
                futureMutedText = palette.inkMuted,
                allDoneBg = palette.lime,
                allDoneText = Color(0xFF050814),
                partialBg = palette.cyan.copy(alpha = 0.25f),
                missedBg = Color.Transparent,
                plannedBg = palette.violet.copy(alpha = 0.18f),
                primaryDotColor = palette.cyan,
                secondaryDotColor = palette.magenta,
                tertiaryDotColor = palette.lime,
                cellCornerRadius = 11.dp,
                cellAspectSquare = false,
                cellHeight = 36.dp,
                useShortWeekdayLabels = true
            )
            val neonJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
            UniversalExpandableCalendar(
                controller = neonCalController,
                style = neonCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logByHabitAndDate, neonJournalsByDate),
                onDateSelected = { d -> onSelectDateIso(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { d ->
                    val iso = d.toString()
                    val dayLogMap = logsByDateMap[iso].orEmpty()
                    val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dayLogMap, d)
                    val doneCount = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        d.isAfter(today) && scheduled.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        scheduled.isNotEmpty() && doneCount == scheduled.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = doneCount > 0,
                        hasSecondaryDot = neonJournalsByDate.containsKey(iso)
                    )
                }
            )
        }

        val selDayJournals = journalEntries.filter { it.dateIso == selectedDateIso }
        if (selDayJournals.isNotEmpty()) {
            item(key = "neon_plan_day_journals") {
                NeonGlassCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeonSectionHeader(title = "JOURNAL (${selDayJournals.size})")
                            Text(stringResource(R.string.ui_open),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.cyan,
                                modifier = Modifier.clickable { onOpenJournal() }
                            )
                        }
                        if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (appLockEnabled) {
                                        "${selDayJournals.size} private reflection(s)"
                                    } else {
                                        "${selDayJournals.size} journal ${if (selDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            selDayJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .clickable { onOpenJournal() }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.style.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.cyan
                                        )
                                        entry.moodLevel?.let { lvl ->
                                            Text(text = MoodEmojis.emojiFor(lvl), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top 3 Priorities Banner
        if (topThreeHabits.isNotEmpty()) {
            item(key = "neon_plan_top3") {
                NeonGlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.magenta.copy(alpha = 0.65f), palette.violet.copy(alpha = 0.65f)))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSectionHeader(title = "TOP PRIORITIES", trailing = "${topThreeHabits.size}/3")
                        val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                        val phase4Actions = LocalPhase4Actions.current
                        val appSettings = ExecutingTheme.settings
                        val reduceMotion = ExecutingTheme.reduceMotion
                        topThreeHabits.forEach { habit ->
                            val log = logByHabitAndDate[habit.id to selectedDateIso]
                            val dayState = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                            val done = dayState == HabitDayState.COMPLETED
                            val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                            `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                enabled = canCompleteSel && phase4Actions != null,
                                isCompleted = done,
                                isSkipped = skipped,
                                shape = RoundedCornerShape(10.dp),
                                liteMode = appSettings.liteMode,
                                reduceMotion = reduceMotion,
                                onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedDateIso) },
                                onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .clickable { onOpenHabitDetail(habit.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (skipped) "${habit.name} · Skipped" else habit.name,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (done || skipped) TextDecoration.LineThrough else null
                                        ),
                                        color = if (done || skipped) palette.inkSecondary else palette.inkPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { onToggleTopThree(habit) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Outlined.Star, contentDescription = stringResource(R.string.a11y_unpin_priority), tint = palette.magenta, modifier = Modifier.size(16.dp))
                                    }
                                    NeonMissionCheckbox(done = done, enabled = canCompleteSel, onToggle = {
                                        if (!canCompleteSel) return@NeonMissionCheckbox
                                        haptics.habitCheck(!done)
                                        onToggleHabitOnDate(habit, selectedDateIso)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Timeline & Scheduled Missions (flat pending list + single collapsed completed expansion)
        item(key = "neon_plan_timeline") {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate, today),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} missions · ${selectedDayTasks.size} tasks · ${selectedDayBlocks.size} blocks",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (manageTaskActions) palette.cyan.copy(alpha = 0.16f) else palette.cardSoft,
                            border = BorderStroke(1.dp, if (manageTaskActions) palette.cyan else palette.cardBorder),
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    manageTaskActions = !manageTaskActions
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.a11y_manage),
                                    tint = if (manageTaskActions) palette.cyan else palette.inkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedDayBlocks.isNotEmpty()) {
                                selectedDayBlocks.forEach { block ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.violet.copy(alpha = 0.14f))
                                            .border(1.dp, palette.violet.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${formatTime12Hour(block.startMinutes)} – ${formatTime12Hour(block.endMinutes)}",
                                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                            fontSize = 10.sp,
                                            color = palette.cyan
                                        )
                                        Text(
                                            text = block.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (selectedDayHabits.isEmpty() && selectedDayTasks.isEmpty()) {
                                Text(stringResource(R.string.ui_no_habits_or_tasks_scheduled_for_this_date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            } else {
                                val remaining = selectedDayHabits.filter {
                                    val st = HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today)
                                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                                }
                                val completed = selectedDayHabits.filter {
                                    HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
                                }

                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                val phase4Actions = LocalPhase4Actions.current
                                val appSettings = ExecutingTheme.settings
                                val reduceMotion = ExecutingTheme.reduceMotion
                                remaining.forEach { habit ->
                                    val timeMin = habit.startTimeMinutes ?: habit.reminderTimeMinutes
                                    val habitSkipped = logByHabitAndDate[habit.id to selectedDateIso]?.state == HabitDayState.INTENTIONALLY_SKIPPED
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSel && phase4Actions != null,
                                        isCompleted = false,
                                        isSkipped = habitSkipped,
                                        shape = RoundedCornerShape(12.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedDateIso) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft)
                                                .combinedClickable(
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    }
                                                )
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (habitSkipped) "${habit.name} · Skipped" else habit.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (habitSkipped) TextDecoration.LineThrough else null
                                                    ),
                                                    color = if (habitSkipped) palette.inkSecondary else palette.inkPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (timeMin != null) {
                                                    Text(
                                                        text = formatTime12Hour(timeMin),
                                                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                                        fontSize = 10.sp,
                                                        color = palette.cyan
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onToggleTopThree(habit) },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (habit.isTopThree) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                                    contentDescription = stringResource(R.string.a11y_pin_priority),
                                                    tint = if (habit.isTopThree) palette.magenta else palette.inkMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            if (manageTaskActions) {
                                                IconButton(onClick = { onEditHabit(habit) }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit), tint = palette.cyan, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete), tint = palette.danger, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            NeonMissionCheckbox(done = false, enabled = canCompleteSel, onToggle = {
                                                if (!canCompleteSel) return@NeonMissionCheckbox
                                                haptics.habitCheck(true)
                                                onToggleHabitOnDate(habit, selectedDateIso)
                                            })
                                        }
                                    }
                                }

                                selectedDayTasks.forEach { task ->
                                    val isSkipped = !task.isCompleted &&
                                        "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSel && phase4Actions != null,
                                        isCompleted = task.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(12.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                        onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft)
                                                .clickable(enabled = canCompleteSel) { onToggleTask(task) }
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSkipped && canCompleteSel && phase4Actions != null) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.cyan,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            haptics.buttonPress()
                                                            phase4Actions.unskipTask(task)
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            NeonMissionCheckbox(done = task.isCompleted, enabled = canCompleteSel, onToggle = { onToggleTask(task) })
                                        }
                                    }
                                }

                                if (completed.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { completedExpanded = !completedExpanded }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Completed (${completed.size})", style = MaterialTheme.typography.labelSmall, color = palette.lime)
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            completed.forEach { habit ->
                                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                                    enabled = canCompleteSel && phase4Actions != null,
                                                    isCompleted = true,
                                                    isSkipped = false,
                                                    shape = RoundedCornerShape(12.dp),
                                                    liteMode = appSettings.liteMode,
                                                    reduceMotion = reduceMotion,
                                                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(palette.cardSoft)
                                                            .combinedClickable(
                                                                onClick = { onOpenHabitDetail(habit.id) },
                                                                onLongClick = {
                                                                    haptics.buttonPress()
                                                                    longPressedHabit = habit
                                                                }
                                                            )
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = habit.name,
                                                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                                            color = palette.inkSecondary,
                                                            modifier = Modifier.weight(1f),
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        NeonMissionCheckbox(done = true, enabled = canCompleteSel, onToggle = {
                                                            if (!canCompleteSel) return@NeonMissionCheckbox
                                                            haptics.habitCheck(false)
                                                            onToggleHabitOnDate(habit, selectedDateIso)
                                                        })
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
        }

        // Goals, Routines, Journal, Templates Quick Access Grid
        item(key = "neon_plan_hubs") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonSectionHeader(title = "COMMAND MODULES")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenGoals) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_goals), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${goals.count { !it.goal.isCompleted }} active", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenRoutines) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.Repeat, contentDescription = null, tint = palette.magenta)
                            Text(stringResource(R.string.ui_routines), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${routines.size} stacks", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenJournal) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.Book, contentDescription = null, tint = palette.lime)
                            Text(stringResource(R.string.ui_journal), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_daily_debrief), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenTemplates) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.a11y_templates), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_starter_packs), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
                val neonLibraryAction = LocalPhase4Actions.current?.openLibrary
                NeonGlassCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { neonLibraryAction?.invoke() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Book, contentDescription = null, tint = palette.cyan)
                        Column {
                            Text(stringResource(R.string.ui_executing_library), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_books_applied_learning), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = { Text(formatFriendlyDateWithDay(targetDate), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            onSelectDateIso(targetDate.toString())
                            onOpenAddForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_create_habit_for_this_date), color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        NeonGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                onSelectDateIso(today.toString())
                                longPressedDate = null
                            }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.magenta)
                                Text(stringResource(R.string.a11y_jump_to_today), color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text(stringResource(R.string.a11y_close), color = palette.cyan)
                }
            }
        )
    }
}

// =============================================================================
// TAB 4: STATUS — CYBERPUNK PERFORMANCE TELEMETRY (100% GENUINE METRICS)
// =============================================================================
