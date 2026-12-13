package com.evorez.executing.ui.screens.halo

import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.ExecutionScoreCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.navigation.BackdropSourceLayout
import com.evorez.executing.ui.navigation.LiquidGlassView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@Composable
fun HaloEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = remember(settings.haloDarkMode) { buildHaloPalette(settings.haloDarkMode) }
    var currentTab by rememberSaveable { mutableStateOf(HaloTab.HOME) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingHabit = remember(editingHabitId, activeHabits) {
        editingHabitId?.let { id -> activeHabits.firstOrNull { it.id == id } }
    }

    val hasPendingReminders = remember(activeHabits, allLogs) {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val map = allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        activeHabits.any { h ->
            HabitScheduleEngine.isScheduledOn(h, today) &&
                HabitScheduleEngine.resolveDayState(h, today, map[h.id], today) != HabitDayState.COMPLETED
        }
    }

    val parentComposition = rememberCompositionContext()
    val composeDensity = LocalDensity.current
    val navBarBottomInsetPx = WindowInsets.navigationBars.getBottom(composeDensity)
    val navBarBottomInsetDp = with(composeDensity) { navBarBottomInsetPx.toDp() }
    val bottomClearance = navBarBottomInsetDp + 96.dp
    val showBottomNav = !showCreateHabit

    val paletteState = rememberUpdatedState(palette)
    val settingsState = rememberUpdatedState(settings)
    val activeHabitsState = rememberUpdatedState(activeHabits)
    val allLogsState = rememberUpdatedState(allLogs)
    val goalsState = rememberUpdatedState(goals)
    val focusSessionsState = rememberUpdatedState(focusSessions)
    val currentTabState = rememberUpdatedState(currentTab)
    val selectedDateIsoState = rememberUpdatedState(selectedDateIso)
    val showSearchState = rememberUpdatedState(showSearch)
    val searchQueryState = rememberUpdatedState(searchQuery)
    val showCreateHabitState = rememberUpdatedState(showCreateHabit)
    val editingHabitState = rememberUpdatedState(editingHabit)
    val hasPendingRemindersState = rememberUpdatedState(hasPendingReminders)
    val bottomClearanceState = rememberUpdatedState(bottomClearance)

    val viewRefs = remember {
        object {
            var backdropSource: BackdropSourceLayout? = null
            var liquidGlass: LiquidGlassView? = null
            var centerAddCompose: ComposeView? = null
            var lastIsDark: Boolean? = null
            var lastShowBottomNav: Boolean? = null
            var lastBottomInsetPx: Int = -1
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val viewDensity = ctx.resources.displayMetrics.density
            val navBarH = (64f * viewDensity).roundToInt() + navBarBottomInsetPx

            val rootFrame = FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                clipChildren = false
                clipToPadding = false
            }

            val backdropSource = BackdropSourceLayout(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val contentComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    val livePalette = paletteState.value
                    val liveSettings = settingsState.value
                    val liveHabits = activeHabitsState.value
                    val liveLogs = allLogsState.value
                    val liveGoals = goalsState.value
                    val liveFocus = focusSessionsState.value
                    val liveTab = currentTabState.value
                    val liveDateIso = selectedDateIsoState.value
                    val liveShowSearch = showSearchState.value
                    val liveQuery = searchQueryState.value
                    val liveShowCreate = showCreateHabitState.value
                    val liveEditing = editingHabitState.value
                    val livePending = hasPendingRemindersState.value
                    val liveClearance = bottomClearanceState.value

                    CompositionLocalProvider(
                        LocalHaloColors provides livePalette,
                        LocalHaloBottomClearance provides liveClearance
                    ) {
                        HaloAtmosphericBackdrop {
                            Column(modifier = Modifier.fillMaxSize()) {
                                HaloBrandHeader(
                                    hasPendingReminders = livePending,
                                    onSearchClick = {
                                        showCreateHabit = false
                                        currentTab = HaloTab.HOME
                                        showSearch = !showSearch
                                        if (!showSearch) searchQuery = ""
                                    },
                                    onBellClick = onOpenNotifications
                                )

                                if (liveShowCreate) {
                                    HaloCreateHabitScreen(
                                        initial = liveEditing,
                                        goals = liveGoals,
                                        defaultDateIso = liveDateIso,
                                        onBack = {
                                            showCreateHabit = false
                                            editingHabitId = null
                                        },
                                        onSave = { entity ->
                                            onSaveHabit(entity)
                                            showCreateHabit = false
                                            editingHabitId = null
                                        }
                                    )
                                } else {
                                    when (liveTab) {
                                        HaloTab.HOME -> HaloHomeTab(
                                            settings = liveSettings,
                                            activeHabits = liveHabits,
                                            allLogs = liveLogs,
                                            selectedDateIso = liveDateIso,
                                            showSearch = liveShowSearch,
                                            searchQuery = liveQuery,
                                            onSearchQueryChange = { searchQuery = it },
                                            onCloseSearch = {
                                                showSearch = false
                                                searchQuery = ""
                                            },
                                            onSelectDate = { selectedDateIso = it },
                                            onToggleHabit = onToggleHabitOnDate,
                                            onOpenNumericLog = onOpenNumericLog,
                                            onOpenHabitDetail = onOpenHabitDetail,
                                            onEditHabit = { h ->
                                                editingHabitId = h.id
                                                showCreateHabit = true
                                            },
                                            onDeleteHabit = onDeleteHabit,
                                            onOpenInsights = { currentTab = HaloTab.INSIGHTS },
                                            onOpenCreateHabit = {
                                                editingHabitId = null
                                                showCreateHabit = true
                                            }
                                        )

                                        HaloTab.INSIGHTS -> HaloInsightsTab(
                                            settings = liveSettings,
                                            activeHabits = liveHabits,
                                            allLogs = liveLogs,
                                            focusSessions = liveFocus,
                                            onOpenHabitDetail = onOpenHabitDetail,
                                            onOpenWeeklyReview = onOpenWeeklyReview,
                                            onOpenDailyDebrief = onOpenDailyDebrief,
                                            onOpenCalendar = onOpenCalendar
                                        )

                                        HaloTab.GOALS -> HaloGoalsTab(
                                            goals = liveGoals,
                                            activeHabits = liveHabits,
                                            allLogs = liveLogs,
                                            onOpenGoalDetail = onOpenGoalDetail,
                                            onOpenGoalsStudio = onOpenGoals,
                                            onOpenRoutines = onOpenRoutines,
                                            onOpenTrackers = onOpenTrackers,
                                            onOpenFocus = onOpenFocus
                                        )

                                        HaloTab.PROFILE -> HaloProfileTab(
                                            settings = liveSettings,
                                            activeHabits = liveHabits,
                                            goals = liveGoals,
                                            focusSessions = liveFocus,
                                            onOpenFocus = onOpenFocus,
                                            onOpenCalendar = onOpenCalendar,
                                            onOpenRoutines = onOpenRoutines,
                                            onOpenJournal = onOpenJournal,
                                            onOpenDailyDebrief = onOpenDailyDebrief,
                                            onOpenWeeklyReview = onOpenWeeklyReview,
                                            onOpenTrackers = onOpenTrackers,
                                            onOpenTemplates = onOpenTemplates,
                                            onOpenNotifications = onOpenNotifications,
                                            onOpenAppearanceStudio = onOpenAppearanceStudio,
                                            onOpenFontStudio = onOpenFontStudio,
                                            onOpenPrivacySecurity = onOpenPrivacySecurity,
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
            backdropSource.addView(contentComposeView)
            rootFrame.addView(backdropSource)

            val liquidGlass = LiquidGlassView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    navBarH,
                    Gravity.BOTTOM
                )
                visibility = if (!showCreateHabitState.value) View.VISIBLE else View.GONE
            }

            val navComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    CompositionLocalProvider(LocalHaloColors provides paletteState.value) {
                        HaloBottomNavBar(
                            currentTab = currentTabState.value,
                            onSelectTab = { currentTab = it },
                            useExternalGlassSurface = true
                        )
                    }
                }
            }
            liquidGlass.addView(navComposeView)
            rootFrame.addView(liquidGlass)

            liquidGlass.attachGlass(
                source = backdropSource,
                isDarkTheme = paletteState.value.isDark,
                cornerRadiusDp = 0f,
                blurDp = 24f
            )
            liquidGlass.elevation = (if (paletteState.value.isDark) 12f else 8f) * viewDensity

            // Center elevated '+' button sitting cleanly above LiquidGlassView without clipping
            val centerAddSizePx = (56f * viewDensity).roundToInt()
            val centerAddBottomMargin = navBarBottomInsetPx + (40f * viewDensity).roundToInt()
            val centerAddCompose = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    centerAddSizePx,
                    centerAddSizePx,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = centerAddBottomMargin
                }
                visibility = if (!showCreateHabitState.value) View.VISIBLE else View.GONE
                elevation = 16f * viewDensity
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    CompositionLocalProvider(LocalHaloColors provides paletteState.value) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            HaloCenterAddButton(
                                onClick = {
                                    editingHabitId = null
                                    showCreateHabit = true
                                }
                            )
                        }
                    }
                }
            }
            rootFrame.addView(centerAddCompose)

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.centerAddCompose = centerAddCompose
            viewRefs.lastIsDark = paletteState.value.isDark
            viewRefs.lastShowBottomNav = !showCreateHabitState.value
            viewRefs.lastBottomInsetPx = navBarBottomInsetPx

            rootFrame
        },
        update = { rootFrame ->
            val backdropSource = viewRefs.backdropSource ?: return@AndroidView
            val liquidGlass = viewRefs.liquidGlass ?: return@AndroidView
            val centerAdd = viewRefs.centerAddCompose ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density

            if (viewRefs.lastIsDark != palette.isDark) {
                viewRefs.lastIsDark = palette.isDark
                liquidGlass.attachGlass(
                    source = backdropSource,
                    isDarkTheme = palette.isDark,
                    cornerRadiusDp = 0f,
                    blurDp = 24f
                )
                liquidGlass.elevation = (if (palette.isDark) 12f else 8f) * viewDensity
            }

            if (viewRefs.lastShowBottomNav != showBottomNav) {
                viewRefs.lastShowBottomNav = showBottomNav
                val vis = if (showBottomNav) View.VISIBLE else View.GONE
                liquidGlass.visibility = vis
                centerAdd.visibility = vis
            }

            if (viewRefs.lastBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastBottomInsetPx = navBarBottomInsetPx
                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                val targetH = (64f * viewDensity).roundToInt() + navBarBottomInsetPx
                if (lp.height != targetH) {
                    lp.height = targetH
                    liquidGlass.layoutParams = lp
                }
                val clp = centerAdd.layoutParams as FrameLayout.LayoutParams
                val targetBottom = navBarBottomInsetPx + (40f * viewDensity).roundToInt()
                if (clp.bottomMargin != targetBottom) {
                    clp.bottomMargin = targetBottom
                    centerAdd.layoutParams = clp
                }
            }
        }
    )
}

@Composable
private fun HaloHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenInsights: () -> Unit,
    onOpenCreateHabit: () -> Unit
) {
    val palette = LocalHaloColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    var visibleMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }

    val scheduledHabits = remember(activeHabits, selectedDate, searchQuery) {
        activeHabits
            .filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
            .filter { searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val completedCount = remember(scheduledHabits, selectedLogsMap, selectedDate, today) {
        scheduledHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val completionFraction = if (scheduledHabits.isEmpty()) 0f else completedCount.toFloat() / scheduledHabits.size.toFloat()
    val completionPercent = (completionFraction * 100).toInt()

    val currentBestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val allTimeBestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    val thisMonthRate = remember(activeHabits, allLogs, today) {
        val monthStart = today.withDayOfMonth(1)
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, monthStart, today, today).ratePercent ?: 0
    }

    val weekDays = remember(today) {
        val mon = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (0..6).map { mon.plusDays(it.toLong()) }
    }
    val weekBars = remember(activeHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = (logsByDate[d.toString()] ?: emptyList()).associateBy { it.habitId }
            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (sched.isEmpty()) 0.15f
            else (sched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / sched.size.toFloat()).coerceIn(0.12f, 1f)
        }
    }
    val weekSummary = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekRate = weekSummary.ratePercent ?: 0
    val weekDelta = weekRate - (prevWeekSummary.ratePercent ?: 0)

    val greetingPrefix = remember {
        when (LocalTime.now().hour) {
            in 4..11 -> "Good Morning! 👋"
            in 12..16 -> "Good Afternoon! ☀️"
            else -> "Good Evening! 🌙"
        }
    }
    val greetingTitle = remember(settings.userName) {
        val trimmed = settings.userName.trim()
        if (trimmed.isNotEmpty()) "Keep Executing, $trimmed!" else "Keep Executing!"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalHaloBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Greeting over Mountain Sunrise
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = greetingPrefix,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary
                )
                Text(
                    text = greetingTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Small actions. Big results.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Optional Search Field
        item {
            AnimatedVisibility(visible = showSearch) {
                HaloCard(cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Filter habits...", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary),
                                cursorBrush = SolidColor(palette.purple),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close search",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(18.dp).clickable(onClick = onCloseSearch)
                        )
                    }
                }
            }
        }

        // Hero Statistical Dashboard Card (matches Reference Image 1)
        item {
            HaloCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HaloProgressRing(
                        progress = completionFraction,
                        percentText = "$completionPercent%",
                        countText = "$completedCount/${scheduledHabits.size}",
                        ringSize = 72.dp,
                        strokeWidth = 7.5.dp
                    )
                    HaloStatSeparator(palette.divider)
                    HaloCompactStatCol(
                        icon = Icons.Outlined.LocalFireDepartment,
                        iconTint = palette.coral,
                        value = "$currentBestStreak",
                        label = "Day Streak"
                    )
                    HaloStatSeparator(palette.divider)
                    HaloCompactStatCol(
                        icon = Icons.Outlined.EmojiEvents,
                        iconTint = palette.purple,
                        value = "$allTimeBestStreak",
                        label = "Best Streak"
                    )
                    HaloStatSeparator(palette.divider)
                    HaloCompactStatCol(
                        icon = Icons.Outlined.BarChart,
                        iconTint = palette.blue,
                        value = "$thisMonthRate%",
                        label = "This Month"
                    )
                }
            }
        }

        // Section Header: Today's Habits + 3 of 4 done pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedDate == today) "Today's Habits" else formatFriendlyDateWithDay(selectedDate),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    ),
                    color = palette.inkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.lavenderSoft
                ) {
                    Text(
                        text = "$completedCount of ${scheduledHabits.size} done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.purple,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Habit Rows
        if (scheduledHabits.isEmpty()) {
            item {
                HaloCard(cornerRadius = 20.dp, onClick = onOpenCreateHabit) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.purple, modifier = Modifier.size(26.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No habits matching \"$searchQuery\"" else "No habits scheduled",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text("Tap to create a habit", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(scheduledHabits, key = { it.id }) { habit ->
                val log = selectedLogsMap[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                val completed = state == HabitDayState.COMPLETED
                val visual = haloHabitVisual(habit.iconKey, habit.colorKey)
                var menuOpen by remember { mutableStateOf(false) }

                val subtitle = when (habit.type) {
                    HabitType.DURATION -> "${habit.durationMinutes} min • ${habit.category.ifBlank { "Focus" }}"
                    HabitType.NUMERICAL -> "${log?.recordedValue?.toInt() ?: 0}/${habit.targetValue.toInt()} ${habit.unit.ifBlank { "units" }} • ${habit.category.ifBlank { "Health" }}"
                    HabitType.AVOIDANCE -> "Avoidance • ${habit.category.ifBlank { "Discipline" }}"
                    HabitType.BOOLEAN -> habit.category.ifBlank { "Daily habit" }
                }

                HaloCard(
                    cornerRadius = 18.dp,
                    onClick = { onOpenHabitDetail(habit.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(visual.tileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(20.dp))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (completed) palette.inkSecondary else palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box {
                            Icon(
                                imageVector = Icons.Outlined.MoreHoriz,
                                contentDescription = "Habit options",
                                tint = palette.inkMuted,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { menuOpen = true }
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (completed) "Mark Incomplete" else "Mark Complete") },
                                    onClick = {
                                        menuOpen = false
                                        onToggleHabit(habit, selectedDateIso)
                                    }
                                )
                                if (habit.type == HabitType.NUMERICAL) {
                                    DropdownMenuItem(
                                        text = { Text("Log Progress") },
                                        onClick = {
                                            menuOpen = false
                                            onOpenNumericLog(habit)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Edit Habit") },
                                    onClick = {
                                        menuOpen = false
                                        onEditHabit(habit)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open Details") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenHabitDetail(habit.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = Color(0xFFEF4444)) },
                                    onClick = {
                                        menuOpen = false
                                        onDeleteHabit(habit.id)
                                    }
                                )
                            }
                        }

                        // Rounded square blue-purple gradient check button matching Reference Image 1
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .then(
                                    if (completed) {
                                        Modifier.background(Brush.linearGradient(listOf(palette.blue, palette.purple)))
                                    } else {
                                        Modifier
                                            .background(palette.cardSoft)
                                            .border(1.5.dp, palette.inkMuted.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                                    }
                                )
                                .clickable {
                                    haptics.habitCheck(!completed)
                                    if (habit.type == HabitType.NUMERICAL && !completed) {
                                        onOpenNumericLog(habit)
                                    } else {
                                        onToggleHabit(habit, selectedDateIso)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (completed) {
                                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Two-Column Bento: Mini Calendar + Weekly Insight (matches Reference Image 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mini Calendar Card
                HaloCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = "Previous month",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp).clickable { visibleMonth = visibleMonth.minusMonths(1) }
                            )
                            Text(
                                text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Next month",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp).clickable { visibleMonth = visibleMonth.plusMonths(1) }
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val firstDay = visibleMonth.atDay(1)
                        val offset = firstDay.dayOfWeek.value - 1
                        val daysInMonth = visibleMonth.lengthOfMonth()
                        val totalCells = offset + daysInMonth
                        val rows = (totalCells + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    for (c in 0..6) {
                                        val cell = r * 7 + c - offset + 1
                                        if (cell in 1..daysInMonth) {
                                            val date = visibleMonth.atDay(cell)
                                            val iso = date.toString()
                                            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                                            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, date) }
                                            val doneAll = sched.isNotEmpty() && sched.all { h ->
                                                HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                                            }
                                            val isSelected = date == selectedDate
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(21.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .then(
                                                        when {
                                                            doneAll -> Modifier.background(
                                                                Brush.linearGradient(listOf(palette.blue, palette.purple))
                                                            )
                                                            isSelected -> Modifier
                                                                .background(palette.lavenderSoft)
                                                                .border(1.5.dp, palette.purple, RoundedCornerShape(6.dp))
                                                            else -> Modifier
                                                        }
                                                    )
                                                    .clickable { onSelectDate(iso) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "$cell",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.5.sp,
                                                        fontWeight = if (doneAll || isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = when {
                                                        doneAll -> Color.White
                                                        isSelected -> palette.purple
                                                        else -> palette.inkPrimary
                                                    }
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).height(21.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Weekly Insight Card
                HaloCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    onClick = onOpenInsights
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Weekly Insight",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                        }

                        // 7 Rounded Purple-Blue Gradient Bars
                        Row(
                            modifier = Modifier.fillMaxWidth().height(78.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                            weekBars.forEachIndexed { idx, frac ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .fillMaxHeight(0.76f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.cardSoft),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.verticalGradient(listOf(palette.purple, palette.blue.copy(alpha = 0.55f)))
                                                )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(labels[idx], style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.inkMuted)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.purple, modifier = Modifier.size(16.dp))
                                Column {
                                    Text("$weekRate%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                                    Text("Weekly Completion", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = palette.inkSecondary)
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = palette.emeraldSoft) {
                                Text(
                                    text = if (weekDelta >= 0) "↑ +$weekDelta%" else "↓ $weekDelta%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = palette.emerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Streak Achievement Banner (matches Reference Image 1)
        item {
            HaloStreakBanner(
                streakDays = maxOf(currentBestStreak, allTimeBestStreak),
                onClick = onOpenInsights
            )
        }
    }
}

@Composable
private fun HaloStatSeparator(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(color)
    )
}

@Composable
private fun HaloCompactStatCol(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String
) {
    val palette = LocalHaloColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
            color = palette.inkPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.inkSecondary
        )
    }
}

@Composable
private fun HaloInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val palette = LocalHaloColors.current
    val today = remember { LocalDate.now() }
    var periodDays by rememberSaveable { mutableIntStateOf(7) }

    val periodStart = remember(periodDays, today) { today.minusDays((periodDays - 1).toLong()) }
    val summary = remember(activeHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, periodStart, today, today)
    }
    val rate = summary.ratePercent ?: 0
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    val focusMin = remember(focusSessions) { focusSessions.sumOf { it.durationSeconds } / 60 }
    val execScore = remember(activeHabits, allLogs, periodStart, today, settings.scoreWeights, rate) {
        ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = activeHabits,
            allLogs = allLogs,
            allTasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = settings.scoreWeights,
            today = today
        ).averageScore ?: rate
    }

    val trendPoints = remember(activeHabits, allLogs, periodDays, today) {
        (0 until 7).map { i ->
            val d = today.minusDays((6 - i).toLong())
            (ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, d, d, today).ratePercent ?: 0) / 100f
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalHaloBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Insights", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                Text("Execution analytics, consistency & focus momentum.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
            }
        }

        // Period Segmented Pills
        item {
            HaloCard(cornerRadius = 999.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(7 to "Weekly", 30 to "Monthly", 365 to "Yearly").forEach { (days, lbl) ->
                        val sel = periodDays == days
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (sel) Modifier.background(Brush.horizontalGradient(listOf(palette.blue, palette.purple)))
                                    else Modifier
                                )
                                .clickable { periodDays = days }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) Color.White else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Completion Rate + Execution Score
        item {
            HaloCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HaloProgressRing(
                        progress = rate / 100f,
                        percentText = "$rate%",
                        countText = "Rate",
                        ringSize = 90.dp,
                        strokeWidth = 9.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Execution Score: $execScore/100", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Best Streak: $bestStreak days • Focus: $focusMin min", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.lavenderSoft,
                                modifier = Modifier.clickable(onClick = onOpenCalendar)
                            ) {
                                Text("Calendar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.purple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.lavenderSoft,
                                modifier = Modifier.clickable(onClick = onOpenWeeklyReview)
                            ) {
                                Text("Weekly Review", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.purple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Trend Area Card
        item {
            HaloCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("7-Day Completion Curve", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardSoft,
                            modifier = Modifier.clickable(onClick = onOpenDailyDebrief)
                        ) {
                            Text("Daily Debrief", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.purple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                        val w = size.width
                        val h = size.height
                        val stepX = w / (trendPoints.size - 1).coerceAtLeast(1)
                        val pts = trendPoints.mapIndexed { idx, v ->
                            Offset(idx * stepX, h - (v.coerceIn(0.05f, 1f) * (h - 16f)) - 8f)
                        }
                        val fill = Path().apply {
                            moveTo(pts.first().x, h)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(pts.last().x, h)
                            close()
                        }
                        drawPath(fill, Brush.verticalGradient(listOf(palette.purple.copy(alpha = 0.30f), Color.Transparent)))
                        val line = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(line, Brush.horizontalGradient(listOf(palette.blue, palette.purple)), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        pts.forEach { pt ->
                            drawCircle(Color.White, radius = 9f, center = pt)
                            drawCircle(palette.purple, radius = 5.5f, center = pt)
                        }
                    }
                }
            }
        }

        // Top Habits Leaderboard
        item {
            Text("Habit Breakdown", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
        }
        items(activeHabits, key = { it.id }) { habit ->
            val hRate = remember(habit, allLogs, periodStart, today) {
                ExecutionStatsCalculator.summarizeRange(listOf(habit), allLogs, periodStart, today, today).ratePercent ?: 0
            }
            val vis = haloHabitVisual(habit.iconKey, habit.colorKey)
            HaloCard(cornerRadius = 18.dp, onClick = { onOpenHabitDetail(habit.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(vis.tileBg), contentAlignment = Alignment.Center) {
                        Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(habit.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$hRate%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.purple)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(palette.cardSoft)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((hRate / 100f).coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.blue, palette.purple)))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HaloGoalsTab(
    goals: List<GoalWithMilestones>,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenGoalsStudio: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenFocus: () -> Unit
) {
    val palette = LocalHaloColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalHaloBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Goals & Milestones", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text("Track long-term targets & linked habits.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.purple,
                    modifier = Modifier.clickable(onClick = onOpenGoalsStudio)
                ) {
                    Text("Manage", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }

        // Quick Studio Links
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HaloQuickToolPill(Icons.Outlined.Schedule, "Focus", Modifier.weight(1f), onOpenFocus)
                HaloQuickToolPill(Icons.Outlined.AutoAwesome, "Routines", Modifier.weight(1f), onOpenRoutines)
                HaloQuickToolPill(Icons.Outlined.TrackChanges, "Trackers", Modifier.weight(1f), onOpenTrackers)
            }
        }

        if (goals.isEmpty()) {
            item {
                HaloCard(cornerRadius = 22.dp, onClick = onOpenGoalsStudio) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = palette.purple, modifier = Modifier.size(30.dp))
                        Text("No goals yet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Tap to create your first milestone goal", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(goals, key = { it.goal.id }) { gwm ->
                val doneM = gwm.milestones.count { it.isCompleted }
                val totalM = gwm.milestones.size.coerceAtLeast(1)
                val frac = if (gwm.milestones.isEmpty()) 0f else doneM.toFloat() / totalM.toFloat()
                HaloCard(cornerRadius = 20.dp, onClick = { onOpenGoalDetail(gwm.goal.id) }) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(gwm.goal.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(999.dp), color = palette.lavenderSoft) {
                                Text("$doneM/${gwm.milestones.size} steps", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.purple, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                        }
                        if (gwm.goal.description.isNotBlank()) {
                            Text(gwm.goal.description, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(palette.cardSoft)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac.coerceAtLeast(0.05f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.blue, palette.purple)))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HaloQuickToolPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalHaloColors.current
    HaloCard(modifier = modifier, cornerRadius = 16.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.purple, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun HaloProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onOpenFocus: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalHaloColors.current
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath) }
        } else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalHaloBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HaloCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(palette.lavenderSoft)
                            .border(2.dp, palette.purple.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(bitmap = avatarBitmap!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.purple, modifier = Modifier.size(34.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(settings.userName.ifBlank { "Executing Member" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                        Text("${activeHabits.size} habits • ${goals.size} goals • ${focusSessions.size} focus sessions", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        item {
            HaloCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, contentDescription = null, tint = palette.purple)
                        Column {
                            Text("Halo Dark Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("Pearl-lavender day or twilight night", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Switch(
                        checked = settings.haloDarkMode,
                        onCheckedChange = { dark -> onUpdateSettings { it.copy(haloDarkMode = dark) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.purple)
                    )
                }
            }
        }

        item {
            HaloCard(cornerRadius = 20.dp) {
                Column {
                    HaloNavRow(Icons.Outlined.Schedule, "Focus Studio", onOpenFocus)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.CalendarToday, "Full Calendar", onOpenCalendar)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.Spa, "Routines & Trackers", onOpenRoutines)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.Book, "Journal & Daily Debrief", onOpenJournal)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.BarChart, "Weekly Review", onOpenWeeklyReview)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.TrackChanges, "Personal Trackers", onOpenTrackers)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.AutoAwesome, "Habit Templates", onOpenTemplates)
                }
            }
        }

        item {
            HaloCard(cornerRadius = 20.dp) {
                Column {
                    HaloNavRow(Icons.Outlined.Palette, "Appearance Studio", onOpenAppearanceStudio)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.FormatSize, "Font Studio", onOpenFontStudio)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.NotificationsActive, "Notifications & Reminders", onOpenNotifications)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.Lock, "Privacy & App Lock", onOpenPrivacySecurity)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.Backup, "Backup & Restore", onOpenBackup)
                    HorizontalDivider(color = palette.divider)
                    HaloNavRow(Icons.Outlined.Settings, "All Settings", onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun HaloNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val palette = LocalHaloColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = palette.purple, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}
