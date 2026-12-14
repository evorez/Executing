package com.evorez.executing.ui.screens.neon

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.CalendarCompletionStatus
import com.evorez.executing.ui.components.CalendarDayCellVisual
import com.evorez.executing.ui.components.HabitRhythmPulsePill
import com.evorez.executing.ui.components.UniversalCalendarStyle
import com.evorez.executing.ui.components.UniversalExpandableCalendar
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.rememberUniversalCalendarController
import com.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.widgets.HomeNativeSection
import com.evorez.executing.ui.widgets.UniversalHomeFeedLazyColumn
import com.evorez.executing.ui.widgets.UniversalWidgetSectionSlot
import com.evorez.executing.widget.DailyProgressWidgetReceiver
import com.evorez.executing.widget.HabitChecklistWidgetReceiver
import com.evorez.executing.widget.QuickFocusWidgetReceiver
import com.evorez.executing.widget.TopPrioritiesWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private enum class NeonProgressSubTab(val label: String) {
    CALENDAR("Calendar & Streaks"),
    INSIGHTS("Stats & Insights")
}

private enum class NeonInsightPeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Composable
fun NeonEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark) { neonColorsFor(isDark = resolved.isDark) }
    var selectedTab by rememberSaveable { mutableStateOf(NeonTab.HOME) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    BackHandler(enabled = selectedTab != NeonTab.HOME) {
        editingHabit = null
        selectedTab = NeonTab.HOME
    }

    CompositionLocalProvider(LocalNeonColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = true,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.44f else 0.52f),
            resetKey = selectedTab,
            navBarContent = { onInteractionChanged ->
                NeonBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        if (tab != NeonTab.ADD) editingHabit = null
                    },
                    hostedInExternalPill = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.canvasBg)
            ) {
                NeonBackdropCanvas()

                Column(modifier = Modifier.fillMaxSize()) {
                    NeonTopBrandBar(
                        isDark = palette.isDark,
                        onToggleTheme = { onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) } },
                        onLongPressThemeToggle = onOpenAppearanceStudio,
                        onOpenNotifications = onOpenNotifications,
                        onOpenSettings = onOpenSettings
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (selectedTab) {
                            NeonTab.HOME -> NeonHomeTab(
                                settings = settings,
                                activeHabits = activeHabits,
                                allLogs = allLogs,
                                selectedDateIso = selectedDateIso,
                                bottomClearance = bottomClearance,
                                onSelectDateIso = { selectedDateIso = it },
                                onToggleHabitOnDate = onToggleHabitOnDate,
                                onOpenNumericLog = onOpenNumericLog,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onEditHabit = { habit ->
                                    editingHabit = habit
                                    selectedTab = NeonTab.ADD
                                },
                                onOpenAdd = {
                                    editingHabit = null
                                    selectedTab = NeonTab.ADD
                                }
                            )

                            NeonTab.PROGRESS -> NeonProgressTab(
                                activeHabits = activeHabits,
                                allLogs = allLogs,
                                selectedDateIso = selectedDateIso,
                                bottomClearance = bottomClearance,
                                onSelectDateIso = { selectedDateIso = it },
                                onToggleHabitOnDate = onToggleHabitOnDate,
                                onOpenNumericLog = onOpenNumericLog,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onEditHabit = { habit ->
                                    editingHabit = habit
                                    selectedTab = NeonTab.ADD
                                },
                                onOpenAddForDate = {
                                    editingHabit = null
                                    selectedTab = NeonTab.ADD
                                }
                            )

                            NeonTab.ADD -> NeonCreateHabitScreen(
                                initial = editingHabit,
                                defaultDateIso = selectedDateIso,
                                bottomClearance = bottomClearance,
                                onCancelEdit = if (editingHabit != null) {
                                    {
                                        editingHabit = null
                                        selectedTab = NeonTab.HOME
                                    }
                                } else null,
                                onSave = { habit ->
                                    onSaveHabit(habit)
                                    if (habit.reminderEnabled) onEnsureRemindersEnabled()
                                    editingHabit = null
                                    selectedTab = NeonTab.HOME
                                }
                            )

                            NeonTab.GOALS -> NeonGoalsTab(
                                goals = goals,
                                bottomClearance = bottomClearance,
                                onOpenGoals = onOpenGoals,
                                onOpenJournal = onOpenJournal,
                                onOpenTemplates = onOpenTemplates
                            )

                            NeonTab.PROFILE -> NeonProfileTab(
                                settings = settings,
                                bottomClearance = bottomClearance,
                                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                onOpenAppearanceStudio = onOpenAppearanceStudio,
                                onOpenBackup = onOpenBackup,
                                onOpenSettings = onOpenSettings,
                                onUpdateSettings = onUpdateSettings
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// TAB 1: HOME (1126.png — Greeting + Streak Pill, Week Strip, Hero Card, Habits)
// =============================================================================

@Composable
private fun NeonHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onOpenAdd: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logByHabitAndDate = remember(allLogs) {
        allLogs.associateBy { it.habitId to it.dateIso }
    }

    val scheduledForDate = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }

    val completedForDate = remember(scheduledForDate, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        scheduledForDate.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }

    val pct = if (scheduledForDate.isNotEmpty()) ((completedForDate * 100f) / scheduledForDate.size).toInt() else 0

    val bestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today).currentStreak } ?: 0
    }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }

    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val neonHomeSections = buildList<HomeNativeSection> {
        add(
            HomeNativeSection(id = "neon_greeting", label = "Greeting & Streak") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val suffix = settings.userName.trim().takeIf { it.isNotEmpty() }?.let { ", $it" }.orEmpty()
                        Text(
                            text = "$greeting$suffix",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Keep the momentum going!",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        HabitRhythmPulsePill(
                            completed = completedForDate,
                            total = scheduledForDate.size,
                            accent = palette.cyan,
                            surfaceColor = palette.cardBg,
                            borderColor = palette.cardBorder,
                            textColor = palette.inkPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.cardBg,
                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(palette.violet, palette.cyan)))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange, modifier = Modifier.size(18.dp))
                            Column {
                                Text("$bestStreak-day", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("streak", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.inkSecondary)
                            }
                        }
                    }
                }
            }
        )

        add(
            HomeNativeSection(id = "neon_week_strip", label = "Weekly Strip") {
                NeonGlassCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayFmt = DateTimeFormatter.ofPattern("EEE")
                        weekDays.forEach { d ->
                            val iso = d.toString()
                            val selected = iso == selectedDateIso
                            val dayScheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                            val dayDone = dayScheduled.isNotEmpty() && dayScheduled.all {
                                HabitScheduleEngine.resolveDayState(it, d, logByHabitAndDate[it.id to iso], today) == HabitDayState.COMPLETED
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.72f), palette.violet.copy(alpha = 0.35f))))
                                                .border(1.2.dp, palette.cyan.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDateIso(iso)
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = d.format(dayFmt).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color.White else palette.inkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (dayDone) Modifier.background(palette.cyan)
                                            else if (!d.isAfter(today)) Modifier.border(1.5.dp, palette.violet.copy(alpha = 0.7f), CircleShape)
                                            else Modifier.border(1.2.dp, palette.inkMuted.copy(alpha = 0.5f), CircleShape)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayDone) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF061020), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )

        add(
            HomeNativeSection(id = "neon_hero_progress", label = "Progress Card") {
                NeonGlassCard(
                    cornerRadius = 22.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.5f), palette.violet.copy(alpha = 0.65f)))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        NeonSummitMountainArt(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(width = 165.dp, height = 108.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            NeonProgressRing(
                                percent = pct,
                                subtitle = "Progress",
                                size = 114.dp,
                                strokeDp = 11.dp,
                                hasData = scheduledForDate.isNotEmpty()
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "$completedForDate of ${scheduledForDate.size}\nhabits done",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, lineHeight = 26.sp),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "You're building a stronger version of you.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        )

        add(
            HomeNativeSection(id = "neon_today_habits", label = "Today's Habits") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val heading = if (selectedDate == today) "Today's Habits"
                        else selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "$completedForDate of ${scheduledForDate.size} completed",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkSecondary
                        )
                    }

                    if (scheduledForDate.isEmpty()) {
                        NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenAdd) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No habits scheduled for this day", style = MaterialTheme.typography.titleSmall, color = palette.inkPrimary)
                                Text("Tap Add below to create a Neon habit", style = MaterialTheme.typography.bodySmall, color = palette.cyan)
                            }
                        }
                    } else {
                        val remainingForDate = scheduledForDate.filter { habit ->
                            val log = logByHabitAndDate[habit.id to selectedDateIso]
                            HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                        }
                        val completedListForDate = scheduledForDate.filter { habit ->
                            val log = logByHabitAndDate[habit.id to selectedDateIso]
                            HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                        }

                        if (remainingForDate.isNotEmpty()) {
                            NeonGlassCard(cornerRadius = 18.dp) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    remainingForDate.forEachIndexed { idx, habit ->
                                        val log = logByHabitAndDate[habit.id to selectedDateIso]
                                        val frac = HabitScheduleEngine.progressFraction(habit, log)
                                        val hStreak = remember(habit, allLogs, today) {
                                            StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                        }
                                        NeonHabitProgressRow(
                                            habit = habit,
                                            log = log,
                                            done = false,
                                            progressFraction = frac,
                                            streakDays = hStreak,
                                            showCard = false,
                                            onToggle = {
                                                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                    haptics.buttonPress()
                                                    onOpenNumericLog(habit)
                                                } else {
                                                    haptics.habitCheck(true)
                                                    onToggleHabitOnDate(habit, selectedDateIso)
                                                }
                                            },
                                            onOpenDetail = {
                                                haptics.buttonPress()
                                                onOpenHabitDetail(habit.id)
                                            },
                                            onEdit = {
                                                haptics.buttonPress()
                                                onEditHabit(habit)
                                            }
                                        )
                                        if (idx < remainingForDate.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (completedListForDate.isNotEmpty()) {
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
                                    text = "Completed (${completedListForDate.size})",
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
                                NeonGlassCard(cornerRadius = 18.dp) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        completedListForDate.forEachIndexed { idx, habit ->
                                            val log = logByHabitAndDate[habit.id to selectedDateIso]
                                            val hStreak = remember(habit, allLogs, today) {
                                                StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                            }
                                            NeonHabitProgressRow(
                                                habit = habit,
                                                log = log,
                                                done = true,
                                                progressFraction = 1f,
                                                streakDays = hStreak,
                                                showCard = false,
                                                onToggle = {
                                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                        haptics.buttonPress()
                                                        onOpenNumericLog(habit)
                                                    } else {
                                                        haptics.habitCheck(false)
                                                        onToggleHabitOnDate(habit, selectedDateIso)
                                                    }
                                                },
                                                onOpenDetail = {
                                                    haptics.buttonPress()
                                                    onOpenHabitDetail(habit.id)
                                                },
                                                onEdit = {
                                                    haptics.buttonPress()
                                                    onEditHabit(habit)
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
            }
        )
    }

    UniversalHomeFeedLazyColumn(
        nativeSections = neonHomeSections,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomClearance),
        verticalSpacing = 14.dp,
        sectionTitle = "Custom Ui/Widgets"
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NeonHabitProgressRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    done: Boolean,
    progressFraction: Float,
    streakDays: Int = 0,
    showCard: Boolean = true,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit = {}
) {
    if (showCard) {
        NeonGlassCard(cornerRadius = 18.dp) {
            NeonHabitProgressRowContent(
                habit = habit,
                log = log,
                done = done,
                progressFraction = progressFraction,
                streakDays = streakDays,
                onToggle = onToggle,
                onOpenDetail = onOpenDetail,
                onEdit = onEdit
            )
        }
    } else {
        NeonHabitProgressRowContent(
            habit = habit,
            log = log,
            done = done,
            progressFraction = progressFraction,
            streakDays = streakDays,
            onToggle = onToggle,
            onOpenDetail = onOpenDetail,
            onEdit = onEdit
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NeonHabitProgressRowContent(
    habit: HabitEntity,
    log: HabitLogEntity?,
    done: Boolean,
    progressFraction: Float,
    streakDays: Int = 0,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val leadColor = if (habit.colorKey == "violet" || habit.colorKey == "amethyst") palette.violet else palette.cyan

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = onEdit
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(leadColor.copy(alpha = 0.14f))
                .border(1.dp, leadColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = neonIconForKey(habit.iconKey, habit.category),
                contentDescription = null,
                tint = leadColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (done) palette.inkSecondary else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val curVal = (log?.recordedValue ?: 0.0).toInt()
            val target = habit.targetValue.toInt().coerceAtLeast(1)
            val sub = when (habit.type) {
                HabitType.DURATION -> "${if (done) target else curVal} of $target min"
                HabitType.NUMERICAL -> "${if (done) target else curVal} of $target ${habit.unit}".trim()
                else -> if (habit.reminderTimeMinutes != null) formatTime12Hour(habit.reminderTimeMinutes) else habit.category
            }
            Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1)
        }

            // Streak badge + Center glowing progress bar
            if (streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange, modifier = Modifier.size(11.dp))
                        Text("${streakDays}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.inkPrimary)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.cardSoft)
            ) {
            val barFrac = progressFraction.coerceIn(if (done) 1f else 0.12f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFrac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (done) palette.cyan else palette.violet)
            )
        }

        // Right glowing check circle
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .then(
                    if (done) Modifier.background(palette.cyan)
                    else Modifier.border(1.6.dp, palette.inkMuted, CircleShape)
                )
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color(0xFF061020), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// =============================================================================
// TAB 2: PROGRESS (1123.png Calendar & Streaks + 1124.png Stats & Insights)
// =============================================================================

@Composable
private fun NeonProgressTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onOpenAddForDate: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    var subTab by rememberSaveable { mutableStateOf(NeonProgressSubTab.CALENDAR) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tab pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeonProgressSubTab.entries.forEach { tab ->
                val selected = subTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            if (selected) Modifier.background(Brush.horizontalGradient(listOf(palette.violet, palette.cyan)))
                            else Modifier.background(palette.cardSoft).border(1.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                        )
                        .clickable {
                            haptics.segmentSwitch()
                            subTab = tab
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        color = if (selected) Color.White else palette.inkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        when (subTab) {
            NeonProgressSubTab.CALENDAR -> NeonCalendarAndStreaksView(
                activeHabits = activeHabits,
                allLogs = allLogs,
                selectedDateIso = selectedDateIso,
                bottomClearance = bottomClearance,
                onSelectDateIso = onSelectDateIso,
                onToggleHabitOnDate = onToggleHabitOnDate,
                onOpenNumericLog = onOpenNumericLog,
                onOpenHabitDetail = onOpenHabitDetail,
                onEditHabit = onEditHabit,
                onOpenAddForDate = onOpenAddForDate
            )
            NeonProgressSubTab.INSIGHTS -> NeonStatsAndInsightsView(
                activeHabits = activeHabits,
                allLogs = allLogs,
                bottomClearance = bottomClearance
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NeonCalendarAndStreaksView(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onOpenAddForDate: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val neonCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    var dayDetailsExpanded by remember(selectedDateIso) { mutableStateOf(true) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(selectedDate) {
        if (neonCalController.selectedDate != selectedDate) {
            neonCalController.selectDate(selectedDate)
        }
    }
    val visibleMonth = neonCalController.visibleMonth

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }

    val currentBestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today).currentStreak } ?: 0
    }
    val allTimeBestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today).longestStreak } ?: 0
    }
    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }
    val consistencyRate = remember(activeHabits, allLogs, visibleMonth, today, hasHistory) {
        if (!hasHistory) null
        else {
            ExecutionStatsCalculator.summarizeRange(
                habits = activeHabits,
                logs = allLogs,
                startDate = visibleMonth.atDay(1),
                endDate = minOf(visibleMonth.atEndOfMonth(), today),
                today = today
            ).ratePercent
        }
    }

    val selectedDayHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Calendar & Streaks", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                Text("Track consistency. Protect your streaks.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
            }
        }

        // Compact weekly calendar by default; expands smoothly into Neon Monthly Calendar
        item {
            val neonCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerBorderBrush = Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.6f), palette.cardBorder)),
                containerCornerRadius = 22.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardSoft,
                navButtonIcon = palette.inkPrimary,
                accent = palette.cyan,
                onAccent = Color(0xFF061020),
                selectedBg = palette.violet.copy(alpha = 0.48f),
                selectedBorder = palette.cyan,
                selectedText = Color.White,
                todayBorder = palette.cyan.copy(alpha = 0.65f),
                todayText = palette.cyan,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkSecondary,
                futureMutedText = palette.inkMuted,
                allDoneBg = palette.cyan,
                allDoneText = Color(0xFF061020),
                partialBg = palette.cyan.copy(alpha = 0.25f),
                missedBg = Color.Transparent,
                plannedBg = palette.violet.copy(alpha = 0.18f),
                primaryDotColor = palette.cyan,
                secondaryDotColor = palette.violet,
                tertiaryDotColor = Color.White,
                cellCornerRadius = 11.dp,
                cellAspectSquare = false,
                cellHeight = 36.dp,
                useShortWeekdayLabels = true
            )
            UniversalExpandableCalendar(
                controller = neonCalController,
                style = neonCalStyle,
                today = today,
                visualCacheKey = activeHabits to logByHabitAndDate,
                onDateSelected = { d -> onSelectDateIso(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { d ->
                    val iso = d.toString()
                    val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                    val doneCount = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, logByHabitAndDate[it.id to iso], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        scheduled.isNotEmpty() && doneCount == scheduled.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(status = status, hasPrimaryDot = doneCount > 0)
                }
            )
        }

        // Inline Selected Date Details Card (collapsible + unified divider list)
        item {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                dayDetailsExpanded = !dayDetailsExpanded
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.cyan.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable { onOpenAddForDate() }
                            ) {
                                Text(
                                    text = "+ Add",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.cyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Icon(
                                imageVector = if (dayDetailsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    AnimatedVisibility(visible = dayDetailsExpanded) {
                        if (selectedDayHabits.isEmpty()) {
                            Text(
                                text = "No habits scheduled on this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        } else {
                            val remainingDayHabits = selectedDayHabits.filter { habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                            }
                            val completedDayHabits = selectedDayHabits.filter { habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingDayHabits.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.cardSoft)
                                    ) {
                                        remainingDayHabits.forEachIndexed { idx, habit ->
                                            val hStreak = remember(habit, allLogs, today) {
                                                StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onLongClick = {
                                                            haptics.buttonPress()
                                                            onEditHabit(habit)
                                                        }
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = habit.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.inkPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (hStreak > 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = palette.cardBg,
                                                        border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.4f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange, modifier = Modifier.size(11.dp))
                                                            Text("${hStreak}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.inkPrimary)
                                                        }
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .border(1.4.dp, palette.inkMuted, CircleShape)
                                                        .clickable {
                                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                                haptics.buttonPress()
                                                                onOpenNumericLog(habit)
                                                            } else {
                                                                haptics.habitCheck(true)
                                                                onToggleHabitOnDate(habit, selectedDateIso)
                                                            }
                                                        }
                                                )
                                            }
                                            if (idx < remainingDayHabits.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.cardBorder.copy(alpha = 0.4f),
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (completedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedDayHabits.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft)
                                        ) {
                                            completedDayHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, allLogs, today) {
                                                    StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .combinedClickable(
                                                            onClick = { onOpenHabitDetail(habit.id) },
                                                            onLongClick = {
                                                                haptics.buttonPress()
                                                                onEditHabit(habit)
                                                            }
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = habit.name,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = TextDecoration.LineThrough
                                                        ),
                                                        color = palette.inkSecondary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (hStreak > 0) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = palette.cardBg,
                                                            border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.4f))
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange, modifier = Modifier.size(11.dp))
                                                                Text("${hStreak}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.inkPrimary)
                                                            }
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.cyan)
                                                            .clickable {
                                                                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                                    haptics.buttonPress()
                                                                    onOpenNumericLog(habit)
                                                                } else {
                                                                    haptics.habitCheck(false)
                                                                    onToggleHabitOnDate(habit, selectedDateIso)
                                                                }
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF061020), modifier = Modifier.size(13.dp))
                                                    }
                                                }
                                                if (idx < completedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.cardBorder.copy(alpha = 0.4f),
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
        }

        // 3-Column Summary Banner (Current streak | Best streak | Consistency)
        item {
            NeonGlassCard(
                cornerRadius = 18.dp,
                borderBrush = Brush.horizontalGradient(listOf(palette.violet, palette.cyan))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonBannerStat(Icons.Outlined.LocalFireDepartment, palette.flameOrange, "Current streak", "$currentBestStreak days", Modifier.weight(1f))
                    NeonBannerStat(Icons.Outlined.EmojiEvents, palette.violet, "Best streak", "$allTimeBestStreak days", Modifier.weight(1f))
                    NeonBannerStat(Icons.Outlined.TrackChanges, palette.cyan, "Consistency", consistencyRate?.let { "$it%" } ?: "—", Modifier.weight(1f))
                }
            }
        }

        item(key = "neon_widgets_plan") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.PLAN,
                sectionTitle = "Custom Ui/Widgets"
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = formatFriendlyDateWithDay(targetDate),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick actions for this date",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    NeonGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            haptics.buttonPress()
                            onSelectDateIso(targetDate.toString())
                            onOpenAddForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.cyan)
                            Text("Create Task / Habit for this date", color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        NeonGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                haptics.buttonPress()
                                onSelectDateIso(today.toString())
                                longPressedDate = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.inkSecondary)
                                Text("Jump to Today", color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text("Close", color = palette.cyan)
                }
            }
        )
    }
}

@Composable
private fun NeonBannerStat(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.inkSecondary, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun NeonStatsAndInsightsView(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    bottomClearance: Dp = 104.dp
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    var period by rememberSaveable { mutableStateOf(NeonInsightPeriod.WEEKLY) }

    val lookbackDays = if (period == NeonInsightPeriod.WEEKLY) 7L else 30L
    val startDate = remember(today, lookbackDays) { today.minusDays(lookbackDays - 1) }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }
    val summary = remember(activeHabits, allLogs, startDate, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, startDate, today, today)
    }
    val bestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today).longestStreak } ?: 0
    }
    val totalFocusMinutes = remember(activeHabits, allLogs, startDate, today) {
        activeHabits.filter { it.type == HabitType.DURATION }.sumOf { h ->
            val count = allLogs.count { l ->
                l.habitId == h.id && l.state == HabitDayState.COMPLETED &&
                    runCatching { !LocalDate.parse(l.dateIso).isBefore(startDate) }.getOrDefault(false)
            }
            count * h.targetValue.toInt()
        }
    }

    val monday = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDays = remember(monday) { (0..6).map { monday.plusDays(it.toLong()) } }
    val trendRates = remember(activeHabits, allLogs, weekDays, today) {
        weekDays.map { d ->
            if (d.isAfter(today)) 0f
            else {
                val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                if (scheduled.isEmpty()) 0f
                else {
                    val done = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, logByHabitAndDate[it.id to d.toString()], today) == HabitDayState.COMPLETED
                    }
                    (done.toFloat() / scheduled.size.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }

    val todayScheduled = remember(activeHabits, today) { activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) } }
    val todayDone = remember(todayScheduled, logByHabitAndDate, today) {
        todayScheduled.count { HabitScheduleEngine.resolveDayState(it, today, logByHabitAndDate[it.id to today.toString()], today) == HabitDayState.COMPLETED }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                NeonSummitMountainArt(
                    modifier = Modifier.align(Alignment.TopEnd).size(width = 135.dp, height = 74.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Stats & Insights", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Text("See patterns. Improve daily.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                }
            }
        }

        // Weekly | Monthly switcher
        item {
            NeonGlassCard(cornerRadius = 999.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeonInsightPeriod.entries.forEach { p ->
                        val selected = period == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) Modifier.background(Brush.horizontalGradient(listOf(palette.violet, palette.cyan)))
                                    else Modifier
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    period = p
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (selected) Color.White else palette.inkSecondary)
                        }
                    }
                }
            }
        }

        // 2x2 Bento KPI Grid (1124.png)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonProgressRing(
                                percent = if (hasHistory) (summary.ratePercent ?: 0) else 0,
                                subtitle = "",
                                size = 64.dp,
                                strokeDp = 7.dp,
                                hasData = hasHistory && summary.scheduledCount > 0
                            )
                            Column {
                                Text("Completion\nRate", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(if (hasHistory) "Last ${lookbackDays}d" else "< 4 days", style = MaterialTheme.typography.labelSmall, color = palette.cyan)
                            }
                        }
                    }
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(palette.violet.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange)
                            }
                            Column {
                                Text("$bestStreak-day", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Best Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(palette.cyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.cyan)
                            }
                            Column {
                                Text("$todayDone of ${todayScheduled.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Habits Done", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                    }
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(palette.violet.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.violet)
                            }
                            Column {
                                val hrs = totalFocusMinutes / 60
                                val remMin = totalFocusMinutes % 60
                                Text("${hrs}h ${remMin}m", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Logged Time", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Smooth Completion Trend Chart (1124.png)
        item {
            NeonGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Completion Trend", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Surface(shape = RoundedCornerShape(999.dp), color = palette.cyan.copy(alpha = 0.15f), border = BorderStroke(1.dp, palette.cyan.copy(alpha = 0.5f))) {
                            Text(
                                text = if (hasHistory) "${summary.ratePercent ?: 0}% avg." else "Collecting",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.cyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                        val w = size.width
                        val h = size.height - 16.dp.toPx()
                        val stepX = w / (trendRates.size - 1).coerceAtLeast(1)
                        val pts = trendRates.mapIndexed { idx, r ->
                            Offset(idx * stepX, h - r * (h - 14.dp.toPx()) - 4.dp.toPx())
                        }
                        val strokePath = Path()
                        val fillPath = Path()
                        pts.forEachIndexed { idx, p ->
                            if (idx == 0) {
                                strokePath.moveTo(p.x, p.y)
                                fillPath.moveTo(p.x, h)
                                fillPath.lineTo(p.x, p.y)
                            } else {
                                val prev = pts[idx - 1]
                                val cx = (prev.x + p.x) / 2f
                                strokePath.cubicTo(cx, prev.y, cx, p.y, p.x, p.y)
                                fillPath.cubicTo(cx, prev.y, cx, p.y, p.x, p.y)
                            }
                        }
                        fillPath.lineTo(pts.last().x, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.35f), Color.Transparent))
                        )
                        drawPath(
                            path = strokePath,
                            brush = Brush.horizontalGradient(listOf(palette.cyan, palette.violet, palette.magenta)),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        pts.forEach { p ->
                            drawCircle(color = palette.cyan, radius = 4.5.dp.toPx(), center = p)
                            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = p)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val fmt = DateTimeFormatter.ofPattern("EEE")
                        weekDays.forEach { d ->
                            Text(
                                text = d.format(fmt),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (d == today) palette.violet else palette.inkMuted
                            )
                        }
                    }
                }
            }
        }

        // Insights cards (1124.png)
        item {
            val topHabit = activeHabits.maxByOrNull { h ->
                ExecutionStatsCalculator.summarizeRange(listOf(h), allLogs, startDate, today, today).ratePercent ?: 0
            }
            val needsAttention = activeHabits.minByOrNull { h ->
                ExecutionStatsCalculator.summarizeRange(listOf(h), allLogs, startDate, today, today).ratePercent ?: 100
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Insights", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                if (topHabit != null) {
                    val topRate = ExecutionStatsCalculator.summarizeRange(listOf(topHabit), allLogs, startDate, today, today).ratePercent
                    NeonInsightCard(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.cyan,
                        title = "Most consistent habit",
                        subtitle = "${topHabit.name} — ${topRate?.let { "$it%" } ?: "Building history"}"
                    )
                }
                NeonInsightCard(
                    icon = Icons.Outlined.WbSunny,
                    accent = palette.violet,
                    title = "Best rhythm",
                    subtitle = "Stay consistent across morning & evening blocks"
                )
                if (needsAttention != null && needsAttention.id != topHabit?.id) {
                    val lowRate = ExecutionStatsCalculator.summarizeRange(listOf(needsAttention), allLogs, startDate, today, today).ratePercent
                    NeonInsightCard(
                        icon = Icons.Outlined.TrackChanges,
                        accent = palette.magenta,
                        title = "Needs attention",
                        subtitle = "${needsAttention.name} — ${lowRate?.let { "$it% completion" } ?: "Just started"}"
                    )
                }
            }
        }

        item(key = "neon_widgets_insights") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.INSIGHTS,
                sectionTitle = "Custom Ui/Widgets"
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun NeonInsightCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(
        cornerRadius = 16.dp,
        borderBrush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), palette.cardBorder))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// =============================================================================
// TAB 4: GOALS & TAB 5: PROFILE
// =============================================================================

@Composable
private fun NeonGoalsTab(
    goals: List<GoalWithMilestones>,
    bottomClearance: Dp = 104.dp,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Goals", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Text("Long-horizon targets & milestones", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                }
                Button(
                    onClick = {
                        haptics.buttonPress()
                        onOpenGoals()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White)
                ) {
                    Text("Manage")
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenGoals) {
                    Column(modifier = Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(28.dp))
                        Text("No active goals yet", style = MaterialTheme.typography.titleSmall, color = palette.inkPrimary)
                        Text("Tap to create a goal with milestones", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(goals, key = { it.goal.id }) { gwm ->
                val totalM = gwm.milestones.size.coerceAtLeast(1)
                val doneM = gwm.milestones.count { it.isCompleted }
                val ratio = (doneM.toFloat() / totalM.toFloat()).coerceIn(0f, 1f)
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenGoals) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(gwm.goal.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.cyan)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(palette.cardSoft)) {
                            Box(modifier = Modifier.fillMaxWidth(ratio.coerceAtLeast(0.06f)).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(Brush.horizontalGradient(listOf(palette.cyan, palette.violet))))
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenJournal) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Book, contentDescription = null, tint = palette.cyan)
                        Text("Journal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Daily notes", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
                NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenTemplates) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet)
                        Text("Templates", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Starter packs", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        item(key = "neon_widgets_tasks") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.TASKS,
                sectionTitle = "Custom Ui/Widgets"
            )
        }
    }
}

@Composable
private fun NeonProfileTab(
    settings: AppSettings,
    bottomClearance: Dp = 104.dp,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val neonPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { saved ->
            onUpdateSettings { it.copy(profilePhotoPath = saved) }
        }
    )

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSettings { it.copy(notificationsEnabled = true) }
            onEnsureRemindersEnabled()
        } else {
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    var showEditName by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
        }

        item {
            NeonGlassCard(cornerRadius = 20.dp, onClick = { showEditName = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(palette.cardSoft)
                            .border(1.5.dp, palette.cyan, CircleShape)
                            .clickable { neonPhotoController.openActionMenu() },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = avatarBitmap
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Profile photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            val init = settings.userName.trim().takeIf { it.isNotEmpty() }?.take(1)?.uppercase() ?: "E"
                            Text(init, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.cyan)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(settings.userName.ifBlank { "EXECUTING Member" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Tap to edit name · Tap avatar for photo", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(18.dp))
                }
            }
        }

        item {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, contentDescription = null, tint = palette.cyan)
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text("Toggle Neon Dark or Light canvas", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.withUnifiedDarkMode(v) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.cyan)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Notifications", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text("Habit & schedule reminders", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationChannels.hasPostNotificationsPermission(context)
                                ) {
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                                    if (enabled) onEnsureRemindersEnabled()
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.cyan)
                            Column {
                                Text("Sound Effects", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text("UI clicks, check-offs & celebration cues", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.cyan)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Widgets, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Custom Ui/Widgets", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text("Customizable in-app widgets on every tab", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.universalWidgetsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(universalWidgetsEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth().clickable { onOpenAppearanceStudio() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = palette.cyan)
                            Text("Appearance Studio & Editions", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth().clickable { onOpenBackup() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, tint = palette.violet)
                            Text("Backup & Restore", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth().clickable { onOpenSettings() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.cyan)
                            Text("Full Settings", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                }
            }
        }

        item {
            val launcherThemeChoices = remember {
                listOf(
                    "FOLLOW_APP" to "Follow App",
                    "CLASSIC" to "Classic",
                    "VERTEX" to "Vertex",
                    "OBSIDIAN" to "Obsidian",
                    "NEON" to "Neon",
                    "LUMINA" to "Lumina"
                )
            }
            val launcherWidgets = remember {
                listOf(
                    "Habit Checklist" to HabitChecklistWidgetReceiver::class.java,
                    "Daily Progress" to DailyProgressWidgetReceiver::class.java,
                    "Top Priorities" to TopPrioritiesWidgetReceiver::class.java,
                    "Quick Focus" to QuickFocusWidgetReceiver::class.java
                )
            }
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Launcher Home Screen Widgets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        launcherThemeChoices.forEach { (key, label) ->
                            val selected = settings.launcherWidgetTheme.equals(key, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) palette.cyan else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.cyan else palette.cardBorder),
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.copy(launcherWidgetTheme = key) }
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) Color(0xFF061020) else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    launcherWidgets.forEach { (title, receiverCls) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(title, style = MaterialTheme.typography.bodySmall, color = palette.inkPrimary)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    val mgr = AppWidgetManager.getInstance(context)
                                    val pinned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(ComponentName(context, receiverCls), null, null)
                                    } else false
                                    if (!pinned) {
                                        Toast.makeText(context, "Long-press home screen -> Widgets -> Executing", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.cyan, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Profile Name") },
            text = {
                OutlinedTextField(value = draftName, onValueChange = { draftName = it }, label = { Text("Display Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = draftName.trim()) }
                    showEditName = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text("Cancel") }
            }
        )
    }
}
