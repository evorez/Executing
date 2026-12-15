package com.evorez.executing.ui.screens.aura

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.ExecutionScoreCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.ui.components.CalendarCompletionStatus
import com.evorez.executing.ui.components.CalendarDayCellVisual
import com.evorez.executing.ui.components.ExecutingTimePickerDialog
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.TaskLongPressOptionsDialog
import com.evorez.executing.ui.components.UniversalExpandableCalendar
import com.evorez.executing.ui.components.defaultBasicCalendarStyle
import com.evorez.executing.ui.components.rememberUniversalCalendarController
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.navigation.EditionNavbarLayout
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.theme.LocalExecutingHaptics
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class AuraInsightsRange(val label: String, val days: Long) {
    D7("7D", 7L),
    D14("14D", 14L),
    D30("30D", 30L),
    W12("12W", 84L),
    W52("52W", 364L)
}

private enum class AuraPlannerMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

@Composable
fun AuraEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onOpenNumericLog: (HabitEntity, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSavePlannerBlock: (PlannerBlockEntity) -> Unit,
    onDeletePlannerBlock: (Long) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val isDark = when (settings.baseAppearance) {
        BaseAppearance.DARK, BaseAppearance.AMOLED -> true
        BaseAppearance.LIGHT -> false
        BaseAppearance.SYSTEM -> colors.isDark
    }
    val palette = remember(isDark) { buildAuraPalette(isDark) }

    var currentTab by rememberSaveable { mutableStateOf(AuraTab.TODAY) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) { LocalDate.parse(selectedDateIso) }

    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var editorDefaultTopThree by remember { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    var showPlannerCreator by remember { mutableStateOf(false) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = searchOpen || currentTab != AuraTab.TODAY) {
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else {
            currentTab = AuraTab.TODAY
        }
    }

    val userInitials = remember(settings.userName) {
        settings.userName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "E" }
    }

    CompositionLocalProvider(LocalAuraColors provides palette) {
        EditionFloatingPillShell(
            backdropIsDark = palette.isDark,
            blurEnabled = resolved.blurEnabled,
            glassEnabled = resolved.glassEnabled,
            blurRadiusDp = resolved.effectiveBlurDp,
            glassTintColor = Color.Transparent,
            liteMode = resolved.liteMode,
            navBarContent = { pillModifier, hostedInExternalPill, onInteractionChanged ->
                Box(modifier = pillModifier) {
                    AuraBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            haptics.navSwitch()
                            currentTab = tab
                        },
                        useExternalGlassSurface = hostedInExternalPill,
                        onInteractionChanged = onInteractionChanged
                    )
                }
            }
        ) {
            AuraWaveBackdrop {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AuraTopBrandBar(
                            showAvatar = currentTab == AuraTab.TODAY,
                            userInitials = userInitials,
                            onSearchClick = {
                                haptics.buttonPress()
                                searchOpen = !searchOpen
                            },
                            onAvatarOrProfileClick = onOpenSettings,
                            onOpenSettings = onOpenSettings,
                            onOpenAppearanceStudio = onOpenAppearanceStudio,
                            onOpenFocus = onOpenFocus,
                            onOpenGoals = onOpenGoals,
                            onOpenRoutines = onOpenRoutines,
                            onOpenBackup = onOpenBackup
                        )

                        if (searchOpen) {
                            AuraSearchPanel(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                activeHabits = activeHabits,
                                onClose = {
                                    searchOpen = false
                                    searchQuery = ""
                                },
                                onSelectHabit = { habit ->
                                    searchOpen = false
                                    searchQuery = ""
                                    onOpenHabitDetail(habit.id)
                                }
                            )
                        } else {
                            when (currentTab) {
                                AuraTab.TODAY -> AuraHomeTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    onToggleHabit = { h ->
                                        val today = LocalDate.now()
                                        if (h.targetType.name == "NUMERIC") {
                                            onOpenNumericLog(h, today)
                                        } else {
                                            haptics.habitCheck()
                                            onToggleHabitOnDate(h, today)
                                        }
                                    },
                                    onToggleTask = { t ->
                                        haptics.habitCheck()
                                        onToggleTask(t)
                                    },
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onLongPressHabit = { longPressedHabit = it },
                                    onAddPriority = {
                                        editingHabit = null
                                        editorDefaultTopThree = true
                                        showHabitEditor = true
                                    },
                                    onShowScoreInfo = { showScoreInfoDialog = true },
                                    onOpenFocus = onOpenFocus,
                                    onToggleDiscipline = {
                                        haptics.buttonPress()
                                        onUpdateSettings { it.copy(strictLockIn = !it.strictLockIn) }
                                    }
                                )

                                AuraTab.HABITS -> AuraHabitsTab(
                                    selectedDate = selectedDate,
                                    onSelectDate = { selectedDateIso = it.toString() },
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    onToggleHabitOnDate = { h, d ->
                                        if (h.targetType.name == "NUMERIC") {
                                            onOpenNumericLog(h, d)
                                        } else {
                                            haptics.habitCheck()
                                            onToggleHabitOnDate(h, d)
                                        }
                                    },
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onLongPressHabit = { longPressedHabit = it }
                                )

                                AuraTab.PLANNER -> AuraPlannerTab(
                                    selectedDate = selectedDate,
                                    onSelectDate = { selectedDateIso = it.toString() },
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    allBlocks = allBlocks,
                                    onToggleHabitOnDate = { h, d ->
                                        if (h.targetType.name == "NUMERIC") {
                                            onOpenNumericLog(h, d)
                                        } else {
                                            haptics.habitCheck()
                                            onToggleHabitOnDate(h, d)
                                        }
                                    },
                                    onToggleTask = onToggleTask,
                                    onToggleBlockCompleted = { block ->
                                        haptics.habitCheck()
                                        onSavePlannerBlock(block.copy(isCompleted = !block.isCompleted))
                                    },
                                    onDeleteBlock = { onDeletePlannerBlock(it.id) },
                                    onOpenFocus = onOpenFocus,
                                    onOpenHabitDetail = onOpenHabitDetail
                                )

                                AuraTab.INSIGHTS -> AuraInsightsTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    focusSessions = focusSessions,
                                    onShowScoreInfo = { showScoreInfoDialog = true },
                                    onOpenHabitDetail = onOpenHabitDetail
                                )
                            }
                        }
                    }

                    // Gradient FAB anchored above frosted pill navbar on Habits & Planner tabs (matching Image 2)
                    if (!searchOpen && (currentTab == AuraTab.HABITS || currentTab == AuraTab.PLANNER)) {
                        val navInsetDp = with(LocalDensity.current) {
                            WindowInsets.navigationBars.getBottom(this).toDp()
                        }
                        val fabBottomPadding = EditionNavbarLayout.pillHeightDp(settings.showNavLabels).dp +
                            EditionNavbarLayout.PillBottomMarginDp + navInsetDp + 16.dp
                        AuraGradientFab(
                            onClick = {
                                haptics.buttonPress()
                                if (currentTab == AuraTab.HABITS) {
                                    editingHabit = null
                                    editorDefaultTopThree = false
                                    showHabitEditor = true
                                } else {
                                    showPlannerCreator = true
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 22.dp, bottom = fabBottomPadding)
                        )
                    }
                }
            }
        }
    }

    if (showHabitEditor) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            defaultDateIso = selectedDateIso,
            defaultScheduleType = ScheduleType.DAILY,
            defaultTopThree = editorDefaultTopThree,
            onDismiss = {
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveHabit(saved)
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            }
        )
    }

    if (showPlannerCreator) {
        AuraPlannerBlockSheet(
            date = selectedDate,
            onDismiss = { showPlannerCreator = false },
            onSave = { block ->
                onSavePlannerBlock(block)
                showPlannerCreator = false
            }
        )
    }

    longPressedHabit?.let { habit ->
        TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { longPressedHabit = null },
            onEdit = {
                longPressedHabit = null
                editingHabit = habit
                editorDefaultTopThree = habit.isTopThree
                showHabitEditor = true
            },
            onDetails = {
                longPressedHabit = null
                onOpenHabitDetail(habit.id)
            },
            onDelete = {
                longPressedHabit = null
                habitPendingDelete = habit
            }
        )
    }

    habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            containerColor = palette.cardBg,
            title = { Text("Delete \"${habit.name}\"?", color = palette.inkPrimary) },
            text = {
                Text(
                    "This removes the habit and its logged history.",
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(habit)
                    habitPendingDelete = null
                }) {
                    Text("Delete", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            containerColor = palette.cardBg,
            title = { Text("Execution Score", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your Execution Score (0–100) combines habit completion rate, priority task follow-through, and momentum consistency over your active window.",
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfoDialog = false }) {
                    Text("Got it", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun auraBottomClearance(showLabels: Boolean): androidx.compose.ui.unit.Dp {
    val navInsetDp = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return EditionNavbarLayout.pillHeightDp(showLabels).dp +
        EditionNavbarLayout.PillBottomMarginDp + navInsetDp + 34.dp
}

@Composable
private fun AuraSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeHabits: List<HabitEntity>,
    onClose: () -> Unit,
    onSelectHabit: (HabitEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val filtered = remember(query, activeHabits) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) activeHabits
        else activeHabits.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search habits & priorities...", color = palette.inkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close search", tint = palette.inkSecondary)
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            items(filtered, key = { it.id }) { habit ->
                AuraCard(onClick = { onSelectHabit(habit) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = auraIconForHabit(habit),
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(habit.name, color = palette.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(habit.category.ifBlank { "General" }, color = palette.inkSecondary, fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                }
            }
        }
    }
}

// =========================================================================
// SCREEN 1 — TODAY (Copy-paste of Image 2 Screen 1)
// =========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AuraHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onAddPriority: () -> Unit,
    onShowScoreInfo: () -> Unit,
    onOpenFocus: () -> Unit,
    onToggleDiscipline: () -> Unit
) {
    val palette = LocalAuraColors.current
    val today = remember { LocalDate.now() }
    val todayIso = remember(today) { today.toString() }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val todayLogsMap = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val scheduledToday = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedTodayCount = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday.count { h ->
            HabitScheduleEngine.resolveDayState(h, today, todayLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val totalTodayCount = scheduledToday.size.coerceAtLeast(0)
    val completionPct = if (totalTodayCount == 0) 0 else (completedTodayCount * 100 / totalTodayCount)

    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val consistencyPct = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }
    val todayTasks = remember(allTasks, todayIso) {
        allTasks.filter { it.dateIso == todayIso }
    }
    val executionScore = remember(activeHabits, todayLogsMap, todayTasks, today, settings.scoreWeights, completionPct) {
        ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = activeHabits,
            logsForDate = todayLogsMap.values.toList(),
            tasksForDate = todayTasks,
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = settings.scoreWeights,
            today = today
        ).totalScore ?: completionPct
    }
    val thisWeekScore = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(6), today, today).ratePercent ?: 0
    }
    val prevWeekScore = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(13), today.minusDays(7), today).ratePercent ?: 0
    }
    val scoreDelta = thisWeekScore - prevWeekScore

    val greetingLabel = remember {
        when (LocalTime.now().hour) {
            in 4..11 -> "GOOD MORNING,"
            in 12..16 -> "GOOD AFTERNOON,"
            else -> "GOOD EVENING,"
        }
    }
    val displayName = settings.userName.trim().ifBlank { "Evorez" }

    val priorityHabits = remember(scheduledToday, activeHabits) {
        val explicit = scheduledToday.filter { it.isTopThree }
        val pool = if (explicit.size >= 3) explicit else (explicit + scheduledToday.filterNot { it.isTopThree } + activeHabits.filterNot { it.isTopThree }).distinctBy { it.id }
        pool.take(3)
    }

    val bottomClearance = auraBottomClearance(settings.showNavLabels)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting block
        item {
            Column(modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                Text(
                    text = greetingLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = palette.inkSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$displayName.",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 31.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Less intention. More execution.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        // Execution Score Card
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { onShowScoreInfo() }
                        ) {
                            Text(
                                text = "Execution Score",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = palette.inkPrimary
                            )
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Score info",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        val positive = scoreDelta >= 0
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (positive) palette.mintBg else palette.peachBg)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${if (positive) "▲ +" else "▼ "}$scoreDelta",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = if (positive) palette.mintInk else palette.peachInk
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$executionScore",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = " / 100",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            ),
                            color = palette.inkMuted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.chipInactiveBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((executionScore / 100f).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.accentMid, palette.accentDeep)
                                    )
                                )
                        )
                    }
                }
            }
        }

        // 3 Stat Tiles Row (Streak · Consistency · Today)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuraStatPillCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = Color(0xFFF97316),
                    value = "${bestStreak}d",
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.accent,
                    value = "${consistencyPct}%",
                    label = "Consistency",
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.mintInk,
                    value = "$completedTodayCount / $totalTodayCount",
                    label = "Today",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top 3 Priorities Card
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Top 3 Priorities",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = palette.inkPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .clickable { onAddPriority() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+",
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (priorityHabits.isEmpty() && todayTasks.isEmpty()) {
                        Text(
                            text = "Tap + to pin your top 3 priorities for today.",
                            color = palette.inkSecondary,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        priorityHabits.forEachIndexed { index, habit ->
                            val isDone = HabitScheduleEngine.resolveDayState(
                                habit, today, todayLogsMap[habit.id], today
                            ) == HabitDayState.COMPLETED
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onToggleHabit(habit) },
                                        onLongClick = { onLongPressHabit(habit) }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (isDone) palette.accent else Color.Transparent)
                                            .border(
                                                width = 1.6.dp,
                                                color = if (isDone) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                                                shape = RoundedCornerShape(7.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isDone) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.5.sp,
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (isDone) palette.inkMuted else palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Outlined.DragHandle,
                                    contentDescription = "Details",
                                    tint = palette.inkMuted.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onOpenHabitDetail(habit.id) }
                                )
                            }
                            if (index < priorityHabits.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.8.dp)
                                        .background(palette.cardBorder.copy(alpha = 0.7f))
                                )
                            }
                        }

                        if (priorityHabits.size < 3) {
                            todayTasks.take(3 - priorityHabits.size).forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleTask(task) }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (task.isCompleted) palette.accent else Color.Transparent)
                                                .border(
                                                    width = 1.6.dp,
                                                    color = if (task.isCompleted) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(7.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (task.isCompleted) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = task.title,
                                            color = if (task.isCompleted) palette.inkMuted else palette.inkPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.DragHandle,
                                        contentDescription = null,
                                        tint = palette.inkMuted.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Focus + Discipline Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuraCard(
                    cornerRadius = 20.dp,
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Focus",
                                color = palette.inkSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${settings.defaultPomodoroWorkMin}:00",
                                color = palette.inkPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(palette.accentMid, palette.accentDeep))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "Start Focus",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                AuraCard(
                    cornerRadius = 20.dp,
                    onClick = onToggleDiscipline,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Discipline",
                                color = palette.inkSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (settings.strictLockIn) "Strict" else "On",
                                color = palette.inkPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Discipline mode",
                                tint = palette.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraStatPillCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAuraColors.current
    AuraCard(cornerRadius = 18.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    ),
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = palette.inkSecondary,
                maxLines = 1
            )
        }
    }
}

// =========================================================================
// SCREEN 2 — HABITS (Copy-paste of Image 2 Screen 2: 5-day mini check matrix)
// =========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AuraHabitsTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val today = remember { LocalDate.now() }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    val categories = remember(activeHabits) {
        val base = listOf("All", "Life", "Health", "Work", "Study")
        val extras = activeHabits.map { it.category.trim() }.filter { it.isNotBlank() && it !in base }
        base + extras.distinct()
    }

    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val matrixDays = remember(selectedDate) { (4 downTo 0).map { selectedDate.minusDays(it.toLong()) } }

    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }

    val filteredHabits = remember(activeHabits, selectedCategory) {
        if (selectedCategory == "All") activeHabits
        else activeHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val bottomClearance = auraBottomClearance(ExecutingTheme.settings.showNavLabels) + 72.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Habits",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Build systems that last.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        // Category pills
        item {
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
                            .background(if (selected) palette.accent else palette.chipInactiveBg)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = if (selected) Color.White else palette.inkSecondary
                        )
                    }
                }
            }
        }

        // 7-day strip with < ... >
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onSelectDate(selectedDate.minusWeeks(1)) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous week", tint = palette.inkSecondary)
                }

                weekDays.forEach { day ->
                    val isSelected = day == selectedDate
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) palette.accent else Color.Transparent)
                            .clickable { onSelectDate(day) }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) Color.White.copy(alpha = 0.88f) else palette.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = day.dayOfMonth.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else palette.inkPrimary
                        )
                    }
                }

                IconButton(
                    onClick = { onSelectDate(selectedDate.plusWeeks(1)) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next week", tint = palette.inkSecondary)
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
                        Text(
                            text = "Tap + below to create a new habit.",
                            color = palette.inkSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(filteredHabits, key = { it.id }) { habit ->
                val selectedIso = selectedDate.toString()
                val selectedLog = logsByDateAndHabit[selectedIso]?.get(habit.id)
                val subtitle = remember(habit, selectedLog) {
                    val sched = when (habit.scheduleType) {
                        ScheduleType.DAILY -> "Daily"
                        ScheduleType.WEEKDAYS -> "Weekdays"
                        ScheduleType.CUSTOM_DAYS -> "Custom"
                        else -> "Scheduled"
                    }
                    if (habit.targetType.name == "NUMERIC" && habit.targetValue > 0) {
                        val valStr = (selectedLog?.recordedValue ?: 0.0).let {
                            if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
                        }
                        val targetStr = if (habit.targetValue % 1.0 == 0.0) habit.targetValue.toInt().toString() else habit.targetValue.toString()
                        "$sched · $valStr / $targetStr ${habit.unit.ifBlank { "" }}".trim()
                    } else {
                        "$sched · ${habit.category.ifBlank { "Focus" }}"
                    }
                }

                AuraCard(cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpenHabitDetail(habit.id) },
                                onLongClick = { onLongPressHabit(habit) }
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = auraIconForHabit(habit),
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // 5-day mini check matrix
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            matrixDays.forEach { d ->
                                val dLog = logsByDateAndHabit[d.toString()]?.get(habit.id)
                                val state = HabitScheduleEngine.resolveDayState(habit, d, dLog, today)
                                val scheduled = HabitScheduleEngine.isScheduledOn(habit, d)
                                val isTargetDay = d == selectedDate
                                val boxBg = when {
                                    state == HabitDayState.COMPLETED -> if (isTargetDay) palette.accent else palette.accentSoft
                                    state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> Color.Transparent
                                    else -> palette.chipInactiveBg
                                }
                                val borderColor = when {
                                    state == HabitDayState.COMPLETED -> Color.Transparent
                                    state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> palette.cardBorder
                                    isTargetDay -> palette.accent.copy(alpha = 0.45f)
                                    else -> Color.Transparent
                                }

                                Box(
                                    modifier = Modifier
                                        .size(21.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(boxBg)
                                        .then(
                                            if (borderColor != Color.Transparent) {
                                                Modifier.border(1.1.dp, borderColor, RoundedCornerShape(6.dp))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onToggleHabitOnDate(habit, d) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        state == HabitDayState.COMPLETED -> Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (isTargetDay) Color.White else palette.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        state == HabitDayState.MISSED || (scheduled && d.isBefore(today)) -> Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = palette.inkMuted.copy(alpha = 0.7f),
                                            modifier = Modifier.size(11.dp)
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

// =========================================================================
// SCREEN 3 — PLANNER (Copy-paste of Image 2 Screen 3: Timeline + Switcher)
// =========================================================================
private data class AuraTimelineItem(
    val id: String,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val isCompleted: Boolean,
    val tintKind: Int,
    val onToggle: () -> Unit,
    val onOpenDetail: () -> Unit
)

@Composable
private fun AuraPlannerTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleBlockCompleted: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (PlannerBlockEntity) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalAuraColors.current
    val today = remember { LocalDate.now() }
    var mode by rememberSaveable { mutableStateOf(AuraPlannerMode.DAY) }

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()) }

    val timelineItems = remember(selectedDate, selectedIso, activeHabits, allLogs, allTasks, allBlocks, today) {
        val dayLogs = allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
        val blocksForDay = allBlocks.filter { b ->
            b.dateIso == selectedIso || (b.recurrenceMask != 0 && (b.recurrenceMask and (1 shl (selectedDate.dayOfWeek.value - 1))) != 0)
        }.mapIndexed { idx, block ->
            AuraTimelineItem(
                id = "blk_${block.id}",
                title = block.title,
                startMinutes = block.startMinutes,
                endMinutes = block.endMinutes,
                isCompleted = block.isCompleted,
                tintKind = idx % 4,
                onToggle = { onToggleBlockCompleted(block) },
                onOpenDetail = onOpenFocus
            )
        }
        val habitBlocks = activeHabits
            .filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
            .mapIndexedNotNull { idx, h ->
                val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapIndexedNotNull null
                val done = HabitScheduleEngine.resolveDayState(h, selectedDate, dayLogs[h.id], today) == HabitDayState.COMPLETED
                AuraTimelineItem(
                    id = "hab_${h.id}",
                    title = h.name,
                    startMinutes = start,
                    endMinutes = (start + 45).coerceAtMost(1439),
                    isCompleted = done,
                    tintKind = (idx + 1) % 4,
                    onToggle = { onToggleHabitOnDate(h, selectedDate) },
                    onOpenDetail = { onOpenHabitDetail(h.id) }
                )
            }
        (blocksForDay + habitBlocks).sortedBy { it.startMinutes }
    }

    val dayTasks = remember(allTasks, selectedIso) {
        allTasks.filter { it.dateIso == selectedIso }
    }

    val bottomClearance = auraBottomClearance(ExecutingTheme.settings.showNavLabels) + 72.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Planner",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Plan. Execute. Review.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        // Day / Week / Month Segmented Switcher
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.chipInactiveBg)
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    AuraPlannerMode.entries.forEach { m ->
                        val active = mode == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.cardBg else Color.Transparent)
                                .clickable { mode = m }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = m.label,
                                fontSize = 13.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) palette.inkPrimary else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Date Bar: <  [Calendar] Sat, 13 Dec 2026  >
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSelectDate(selectedDate.minusDays(1)) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day", tint = palette.inkSecondary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectDate(today) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = selectedDate.format(dateFormatter),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = palette.inkPrimary
                    )
                }
                IconButton(onClick = { onSelectDate(selectedDate.plusDays(1)) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day", tint = palette.inkSecondary)
                }
            }
        }

        when (mode) {
            AuraPlannerMode.DAY -> {
                val hours = (7..19).toList()
                items(hours) { hour ->
                    val hourItems = timelineItems.filter { (it.startMinutes / 60) == hour }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d:00", hour),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkMuted,
                            modifier = Modifier
                                .width(48.dp)
                                .padding(top = 6.dp)
                        )

                        // Vertical timeline rail + dot
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (hourItems.isNotEmpty()) palette.accent else palette.cardBorder)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.4.dp)
                                    .height(if (hourItems.isNotEmpty()) 58.dp else 32.dp)
                                    .background(palette.cardBorder.copy(alpha = 0.7f))
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hourItems.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp)
                                        .height(0.8.dp)
                                        .background(palette.cardBorder.copy(alpha = 0.45f))
                                )
                            } else {
                                hourItems.forEach { item ->
                                    val blockColors = when (item.tintKind) {
                                        0 -> palette.mintBg to palette.mintInk
                                        1 -> palette.accentSoft to palette.accent
                                        2 -> palette.peachBg to palette.peachInk
                                        else -> palette.skyBg to palette.skyInk
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { item.onToggle() },
                                        shape = RoundedCornerShape(16.dp),
                                        color = blockColors.first,
                                        border = BorderStroke(1.dp, blockColors.second.copy(alpha = 0.18f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${auraFmtTime(item.startMinutes)} – ${auraFmtTime(item.endMinutes)}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = blockColors.second
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = item.title,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.inkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (item.isCompleted) palette.mintInk.copy(alpha = 0.16f)
                                                        else palette.cardBg.copy(alpha = 0.72f)
                                                    )
                                                    .clickable {
                                                        if (item.isCompleted) item.onToggle() else item.onOpenDetail()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (item.isCompleted) Icons.Outlined.Check else Icons.Outlined.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (item.isCompleted) palette.mintInk else palette.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (dayTasks.isNotEmpty()) {
                    item {
                        AuraCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Unscheduled Tasks", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.inkPrimary)
                                dayTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleTask(task) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = if (task.isCompleted) palette.mintInk else palette.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = task.title,
                                            color = if (task.isCompleted) palette.inkMuted else palette.inkPrimary,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AuraPlannerMode.WEEK -> {
                val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
                items(weekDays) { day ->
                    val iso = day.toString()
                    val scheduledCount = activeHabits.count { HabitScheduleEngine.isScheduledOn(it, day) } +
                        allBlocks.count { it.dateIso == iso }
                    AuraCard(
                        cornerRadius = 18.dp,
                        onClick = {
                            onSelectDate(day)
                            mode = AuraPlannerMode.DAY
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = day.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (day == selectedDate) palette.accent else palette.inkPrimary
                                )
                                Text(
                                    text = day.format(DateTimeFormatter.ofPattern("d MMM")),
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary
                                )
                            }
                            Text(
                                text = "$scheduledCount scheduled",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent
                            )
                        }
                    }
                }
            }

            AuraPlannerMode.MONTH -> {
                item {
                    val calController = rememberUniversalCalendarController(
                        initialSelectedDate = selectedDate,
                        initialExpanded = true
                    )
                    val baseCalStyle = defaultBasicCalendarStyle()
                    val auraCalStyle = baseCalStyle.copy(
                        containerBg = palette.cardBg,
                        containerBorder = palette.cardBorder,
                        titleColor = palette.inkPrimary,
                        weekdayColor = palette.inkSecondary,
                        navButtonBg = palette.chipInactiveBg,
                        navButtonIcon = palette.inkPrimary,
                        accent = palette.accent,
                        onAccent = Color.White,
                        selectedBg = palette.accent,
                        selectedBorder = palette.accent,
                        selectedText = Color.White,
                        todayBorder = palette.accent,
                        todayText = palette.accent,
                        defaultCellBg = palette.cardSoftBg,
                        defaultCellBorder = palette.cardBorder,
                        defaultCellText = palette.inkPrimary,
                        futureMutedText = palette.inkMuted,
                        allDoneBg = palette.mintBg,
                        allDoneText = palette.mintInk,
                        partialBg = palette.accentSoft,
                        missedBg = palette.peachBg,
                        plannedBg = palette.skyBg,
                        primaryDotColor = palette.accent,
                        secondaryDotColor = palette.mintInk,
                        tertiaryDotColor = palette.peachInk,
                        showContainerCard = false
                    )
                    AuraCard(cornerRadius = 22.dp) {
                        UniversalExpandableCalendar(
                            controller = calController,
                            style = auraCalStyle,
                            dayVisualFor = { d ->
                                val dIso = d.toString()
                                val hasBlock = allBlocks.any { it.dateIso == dIso }
                                CalendarDayCellVisual(
                                    status = if (hasBlock) CalendarCompletionStatus.PLANNED else CalendarCompletionStatus.NONE,
                                    hasPrimaryDot = hasBlock
                                )
                            },
                            today = today,
                            onDateSelected = {
                                onSelectDate(it)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun auraFmtTime(minutes: Int): String {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    return String.format(Locale.US, "%02d:%02d", h, m)
}

@Composable
private fun AuraPlannerBlockSheet(
    date: LocalDate,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Deep Work") }
    var startMin by remember { mutableIntStateOf(9 * 60) }
    var endMin by remember { mutableIntStateOf(10 * 60) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("Schedule Time Block", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Deep Work", "Health", "Admin", "Study").forEach { cat ->
                        val active = category == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.accent else palette.chipInactiveBg)
                                .clickable { category = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(cat, fontSize = 11.5.sp, color = if (active) Color.White else palette.inkSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = true },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Start", fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(startMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = false },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("End", fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(endMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim().ifBlank { "Focused Session" }
                    onSave(
                        PlannerBlockEntity(
                            title = clean,
                            category = category,
                            dateIso = date.toString(),
                            startMinutes = startMin,
                            endMinutes = endMin.coerceAtLeast(startMin + 15)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkSecondary)
            }
        }
    )

    pickingStart?.let { isStart ->
        val cur = if (isStart) startMin else endMin
        ExecutingTimePickerDialog(
            initialMinutes = cur,
            title = if (isStart) "Start Time" else "End Time",
            onDismiss = { pickingStart = null },
            onConfirm = { h, m ->
                val total = h * 60 + m
                if (isStart) {
                    startMin = total
                    if (endMin <= startMin) endMin = (startMin + 45).coerceAtMost(1439)
                } else {
                    endMin = total.coerceAtLeast(startMin + 15)
                }
                pickingStart = null
            }
        )
    }
}

// =========================================================================
// SCREEN 4 — INSIGHTS (Copy-paste of Image 2 Screen 4: Sparkline + Heatmap)
// =========================================================================
@Composable
private fun AuraInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    onShowScoreInfo: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalAuraColors.current
    val today = remember { LocalDate.now() }
    var range by rememberSaveable { mutableStateOf(AuraInsightsRange.D30) }

    val periodStart = remember(today, range) { today.minusDays(range.days - 1) }
    val prevStart = remember(periodStart, range) { periodStart.minusDays(range.days) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val currentSummary = remember(activeHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, periodStart, today, today)
    }
    val prevSummary = remember(activeHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate = currentSummary.ratePercent ?: 0
    val delta = currentRate - (prevSummary.ratePercent ?: 0)

    val score = remember(activeHabits, allLogs, periodStart, today, settings.scoreWeights, currentRate) {
        ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = activeHabits,
            logs = allLogs,
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = settings.scoreWeights,
            today = today
        ).totalScore ?: currentRate
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }

    val sparkPoints = remember(activeHabits, allLogs, periodStart, today, range) {
        val buckets = 7
        val step = (range.days / buckets).coerceAtLeast(1L)
        (0 until buckets).map { idx ->
            val bStart = periodStart.plusDays(idx * step)
            val bEnd = if (idx == buckets - 1) today else bStart.plusDays(step - 1)
            (ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, bStart, bEnd, today).ratePercent ?: 0) / 100f
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "Life" } }
            .map { (cat, list) ->
                val pct = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent ?: 0
                Triple(cat, list.first(), pct)
            }
            .sortedByDescending { it.third }
            .take(5)
    }

    val heatmapGrid = remember(activeHabits, allLogs, today) {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(4)
        val logsByIso = allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
        (0 until 7).map { row ->
            (0 until 5).map { col ->
                val d = monday.plusWeeks(col.toLong()).plusDays(row.toLong())
                if (d.isAfter(today)) {
                    -1f
                } else {
                    val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                    if (sched.isEmpty()) 0f
                    else {
                        val dLogs = logsByIso[d.toString()].orEmpty()
                        val done = sched.count {
                            HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                        }
                        done.toFloat() / sched.size.toFloat()
                    }
                }
            }
        }
    }

    val bottomClearance = auraBottomClearance(ExecutingTheme.settings.showNavLabels)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Your progress, in perspective.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        // Range chips: 7D, 14D, 30D, 12W, 52W
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuraInsightsRange.entries.forEach { r ->
                    val active = r == range
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accent else palette.chipInactiveBg)
                            .clickable { range = r }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = r.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else palette.inkSecondary
                        )
                    }
                }
            }
        }

        // Execution Score + Sparkline Card
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { onShowScoreInfo() }
                    ) {
                        Text(
                            text = "Execution Score",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Score info",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$score",
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = " / 100",
                                fontSize = 15.5.sp,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Text(
                            text = "${if (delta >= 0) "▲ +" else "▼ "}$delta from last ${range.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (delta >= 0) palette.mintInk else palette.peachInk
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smooth cubic bezier sparkline + glowing endpoint
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val pts = if (sparkPoints.size >= 2) sparkPoints else listOf(0.4f, 0.6f)
                        val w = size.width
                        val h = size.height
                        val padY = 10.dp.toPx()
                        val usableH = (h - padY * 2f).coerceAtLeast(10f)
                        val coords = pts.mapIndexed { idx, v ->
                            val x = w * (idx.toFloat() / (pts.size - 1))
                            val y = h - padY - v.coerceIn(0f, 1f) * usableH
                            Offset(x, y)
                        }
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val cur = coords[i]
                                val midX = (prev.x + cur.x) * 0.5f
                                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, h)
                            lineTo(coords.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.24f), Color.Transparent),
                                startY = 0f,
                                endY = h
                            )
                        )
                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep)),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val last = coords.last()
                        drawCircle(palette.accent.copy(alpha = 0.22f), radius = 8.dp.toPx(), center = last)
                        drawCircle(palette.accent, radius = 4.dp.toPx(), center = last)
                    }
                }
            }
        }

        // 3 Stat Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuraStatPillCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = Color(0xFFF97316),
                    value = "${bestStreak}d",
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.accent,
                    value = "${currentRate}%",
                    label = "Consistency",
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.mintInk,
                    value = "${currentSummary.completedCount} / ${currentSummary.scheduledCount}",
                    label = "Completion",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Habit Heatmap · Last 30 Days
        item {
            val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Habit Heatmap · Last 30 Days",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary
                        )
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        heatmapGrid.forEachIndexed { rowIdx, rowVals ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dayLabels[rowIdx],
                                    fontSize = 11.sp,
                                    color = palette.inkMuted,
                                    modifier = Modifier.width(30.dp)
                                )
                                rowVals.forEach { frac ->
                                    val cellColor = when {
                                        frac < 0f -> palette.chipInactiveBg.copy(alpha = 0.45f)
                                        frac == 0f -> palette.chipInactiveBg
                                        frac < 0.4f -> palette.accent.copy(alpha = 0.28f)
                                        frac < 0.75f -> palette.accent.copy(alpha = 0.56f)
                                        else -> palette.accent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cellColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Performance
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category Performance",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary
                        )
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                    }

                    if (categoryRates.isEmpty()) {
                        Text("Create habits to see category trends.", color = palette.inkSecondary, fontSize = 13.sp)
                    } else {
                        categoryRates.forEach { (cat, sampleHabit, pct) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHabitDetail(sampleHabit.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(palette.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = auraIconForHabit(sampleHabit),
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = cat,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.width(72.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.chipInactiveBg)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep))
                                            )
                                    )
                                }
                                Text(
                                    text = "$pct%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.width(38.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun auraIconForHabit(habit: HabitEntity): ImageVector {
    val k = "${habit.iconKey.lowercase()} ${habit.name.lowercase()} ${habit.category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "fit" in k || "gym" in k || "run" in k || "walk" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "medit" in k || "mind" in k || "breath" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "work" in k || "code" in k || "deep" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}
