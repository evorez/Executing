package com.evorez.executing.ui.screens.nova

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import com.evorez.executing.ui.navigation.BackdropSourceLayout
import com.evorez.executing.ui.navigation.LiquidGlassView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private enum class NovaHomeSegment(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    INSIGHTS("Insights"),
    GOALS("Goals")
}

@Composable
fun NovaEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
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
    val palette = remember(settings.novaDarkMode) { buildNovaPalette(settings.novaDarkMode) }
    var currentTab by rememberSaveable { mutableStateOf(NovaTab.HOME) }
    var homeSegment by rememberSaveable { mutableStateOf(NovaHomeSegment.TODAY) }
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
    val bottomClearance = navBarBottomInsetDp + 108.dp
    val showBottomNav = !showCreateHabit

    val paletteState = rememberUpdatedState(palette)
    val settingsState = rememberUpdatedState(settings)
    val activeHabitsState = rememberUpdatedState(activeHabits)
    val allLogsState = rememberUpdatedState(allLogs)
    val goalsState = rememberUpdatedState(goals)
    val focusSessionsState = rememberUpdatedState(focusSessions)
    val currentTabState = rememberUpdatedState(currentTab)
    val homeSegmentState = rememberUpdatedState(homeSegment)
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
            var fabCompose: ComposeView? = null
            var lastIsDark: Boolean? = null
            var lastShowBottomNav: Boolean? = null
            var lastBottomInsetPx: Int = -1
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val viewDensity = ctx.resources.displayMetrics.density
            val horizMarginPx = (16f * viewDensity).roundToInt()
            val bottomMarginPx = navBarBottomInsetPx + (10f * viewDensity).roundToInt()
            val navBarH = (62f * viewDensity).roundToInt()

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
                    val liveSeg = homeSegmentState.value
                    val liveDateIso = selectedDateIsoState.value
                    val liveShowSearch = showSearchState.value
                    val liveQuery = searchQueryState.value
                    val liveShowCreate = showCreateHabitState.value
                    val liveEditing = editingHabitState.value
                    val livePending = hasPendingRemindersState.value
                    val liveClearance = bottomClearanceState.value

                    CompositionLocalProvider(
                        LocalNovaColors provides livePalette,
                        LocalNovaBottomClearance provides liveClearance
                    ) {
                        NovaAuraBackdrop {
                            Column(modifier = Modifier.fillMaxSize()) {
                                NovaBrandHeader(
                                    profilePhotoPath = liveSettings.profilePhotoPath,
                                    hasPendingReminders = livePending,
                                    onSearchClick = {
                                        showCreateHabit = false
                                        currentTab = NovaTab.HOME
                                        showSearch = !showSearch
                                        if (!showSearch) searchQuery = ""
                                    },
                                    onBellClick = onOpenNotifications,
                                    onAvatarClick = {
                                        showCreateHabit = false
                                        currentTab = NovaTab.MORE
                                    }
                                )

                                if (liveShowCreate) {
                                    NovaCreateHabitScreen(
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
                                        NovaTab.HOME -> NovaHomeTab(
                                            settings = liveSettings,
                                            activeHabits = liveHabits,
                                            allLogs = liveLogs,
                                            selectedSegment = liveSeg,
                                            onSelectSegment = { seg ->
                                                when (seg) {
                                                    NovaHomeSegment.TODAY, NovaHomeSegment.THIS_WEEK -> homeSegment = seg
                                                    NovaHomeSegment.INSIGHTS -> currentTab = NovaTab.PROGRESS
                                                    NovaHomeSegment.GOALS -> currentTab = NovaTab.GOALS
                                                }
                                            },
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
                                            onOpenProgress = { currentTab = NovaTab.PROGRESS },
                                            onOpenCreateHabit = {
                                                editingHabitId = null
                                                showCreateHabit = true
                                            }
                                        )

                                        NovaTab.PROGRESS -> NovaProgressTab(
                                            settings = liveSettings,
                                            activeHabits = liveHabits,
                                            allLogs = liveLogs,
                                            focusSessions = liveFocus,
                                            onOpenHabitDetail = onOpenHabitDetail,
                                            onOpenWeeklyReview = onOpenWeeklyReview,
                                            onOpenDailyDebrief = onOpenDailyDebrief,
                                            onOpenCalendar = onOpenCalendar
                                        )

                                        NovaTab.GOALS -> NovaGoalsTab(
                                            goals = liveGoals,
                                            onOpenGoalDetail = onOpenGoalDetail,
                                            onOpenGoalsStudio = onOpenGoals,
                                            onOpenRoutines = onOpenRoutines,
                                            onOpenTrackers = onOpenTrackers
                                        )

                                        NovaTab.MORE -> NovaMoreTab(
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
                ).apply {
                    leftMargin = horizMarginPx
                    rightMargin = horizMarginPx
                    bottomMargin = bottomMarginPx
                }
                visibility = if (!showCreateHabitState.value) View.VISIBLE else View.GONE
            }

            val navComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    CompositionLocalProvider(LocalNovaColors provides paletteState.value) {
                        NovaBottomNavBar(
                            currentTab = currentTabState.value,
                            onSelectTab = {
                                if (it == NovaTab.HOME) homeSegment = NovaHomeSegment.TODAY
                                currentTab = it
                            },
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
                cornerRadiusDp = 28f,
                blurDp = 24f
            )
            liquidGlass.elevation = (if (paletteState.value.isDark) 14f else 10f) * viewDensity

            // Floating '+' rounded-square FAB on bottom-right matching Reference Image 2
            val fabSizePx = (56f * viewDensity).roundToInt()
            val fabBottomMargin = bottomMarginPx + navBarH + (12f * viewDensity).roundToInt()
            val fabCompose = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    fabSizePx,
                    fabSizePx,
                    Gravity.BOTTOM or Gravity.END
                ).apply {
                    rightMargin = (20f * viewDensity).roundToInt()
                    bottomMargin = fabBottomMargin
                }
                visibility = if (!showCreateHabitState.value) View.VISIBLE else View.GONE
                elevation = 16f * viewDensity
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    CompositionLocalProvider(LocalNovaColors provides paletteState.value) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            NovaFloatingAddButton(
                                onClick = {
                                    editingHabitId = null
                                    showCreateHabit = true
                                }
                            )
                        }
                    }
                }
            }
            rootFrame.addView(fabCompose)

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.fabCompose = fabCompose
            viewRefs.lastIsDark = paletteState.value.isDark
            viewRefs.lastShowBottomNav = !showCreateHabitState.value
            viewRefs.lastBottomInsetPx = navBarBottomInsetPx

            rootFrame
        },
        update = { rootFrame ->
            val backdropSource = viewRefs.backdropSource ?: return@AndroidView
            val liquidGlass = viewRefs.liquidGlass ?: return@AndroidView
            val fabCompose = viewRefs.fabCompose ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density

            if (viewRefs.lastIsDark != palette.isDark) {
                viewRefs.lastIsDark = palette.isDark
                liquidGlass.attachGlass(
                    source = backdropSource,
                    isDarkTheme = palette.isDark,
                    cornerRadiusDp = 28f,
                    blurDp = 24f
                )
                liquidGlass.elevation = (if (palette.isDark) 14f else 10f) * viewDensity
            }

            if (viewRefs.lastShowBottomNav != showBottomNav) {
                viewRefs.lastShowBottomNav = showBottomNav
                val vis = if (showBottomNav) View.VISIBLE else View.GONE
                liquidGlass.visibility = vis
                fabCompose.visibility = vis
            }

            if (viewRefs.lastBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastBottomInsetPx = navBarBottomInsetPx
                val bottomMarginPx = navBarBottomInsetPx + (10f * viewDensity).roundToInt()
                val navBarH = (62f * viewDensity).roundToInt()
                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                if (lp.bottomMargin != bottomMarginPx) {
                    lp.bottomMargin = bottomMarginPx
                    liquidGlass.layoutParams = lp
                }
                val flp = fabCompose.layoutParams as FrameLayout.LayoutParams
                val targetFabBottom = bottomMarginPx + navBarH + (12f * viewDensity).roundToInt()
                if (flp.bottomMargin != targetFabBottom) {
                    flp.bottomMargin = targetFabBottom
                    fabCompose.layoutParams = flp
                }
            }
        }
    )
}

@Composable
private fun NovaHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedSegment: NovaHomeSegment,
    onSelectSegment: (NovaHomeSegment) -> Unit,
    selectedDateIso: String,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenProgress: () -> Unit,
    onOpenCreateHabit: () -> Unit
) {
    val palette = LocalNovaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) { runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today) }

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

    val currentStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val longestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    val weekDays = remember(today) {
        val mon = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (0..6).map { mon.plusDays(it.toLong()) }
    }
    val weekBars = remember(activeHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = (logsByDate[d.toString()] ?: emptyList()).associateBy { it.habitId }
            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (sched.isEmpty()) 0f
            else sched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / sched.size.toFloat()
        }
    }
    val activeDaysThisWeek = remember(weekBars) { weekBars.count { it > 0.45f } }
    val overallSummary = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(6), today, today)
    }
    val overallPercent = overallSummary.ratePercent ?: 0

    val greeting = remember {
        when (LocalTime.now().hour) {
            in 4..11 -> "Good Morning!"
            in 12..16 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalNovaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bold White Greeting
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (settings.userName.isNotBlank()) "$greeting ${settings.userName.trim()}" else greeting,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Keep the momentum going.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        item {
            AnimatedVisibility(visible = showSearch) {
                NovaGlassCard(cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) Text("Search habits...", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary),
                                cursorBrush = SolidColor(palette.purple),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.inkSecondary, modifier = Modifier.size(18.dp).clickable(onClick = onCloseSearch))
                    }
                }
            }
        }

        // Bento Row 1: Vibrant Orange Streak Card + Longest Streak Glass Card (matches Reference Image 2)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val orangeShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(86.dp)
                        .shadow(12.dp, orangeShape, ambientColor = palette.orange.copy(alpha = 0.42f))
                        .clip(orangeShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFF592B), Color(0xFFFF8633), Color(0xFFFFA959))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.48f), orangeShape)
                        .clickable(onClick = onOpenProgress)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFFEB8A), modifier = Modifier.size(34.dp))
                            Column {
                                Text("$currentStreak Days", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp), color = Color.White)
                                Text("Current Streak", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.90f))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                NovaGlassCard(
                    modifier = Modifier.weight(1f).height(86.dp),
                    cornerRadius = 22.dp,
                    onClick = onOpenProgress
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(20.dp))
                            Text("$longestStreak Days", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary, maxLines = 1)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("Longest Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1)
                    }
                }
            }
        }

        // Bento Row 2: This Week Green Capsules + Overall Progress Emerald Ring
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NovaGlassCard(
                    modifier = Modifier.weight(1.25f).height(142.dp),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("This Week", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("$activeDaysThisWeek / 7 Days", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(64.dp),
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
                                            .fillMaxHeight(0.75f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.glassSoft),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        if (frac > 0.05f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(frac.coerceIn(0.22f, 1f))
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        Brush.verticalGradient(listOf(Color(0xFF1AD462), Color(0xFF0E9F48)))
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(labels[idx], style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.inkSecondary)
                                }
                            }
                        }
                    }
                }

                NovaGlassCard(
                    modifier = Modifier.weight(1f).height(142.dp),
                    cornerRadius = 22.dp,
                    onClick = onOpenProgress
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NovaProgressRing(
                            progress = overallPercent / 100f,
                            percentText = "$overallPercent%",
                            subtitle = "Overall\nProgress",
                            ringSize = 108.dp,
                            strokeWidth = 10.dp
                        )
                    }
                }
            }
        }

        // Translucent Pill-Shaped Segmented Switcher: Today | This Week | Insights | Goals
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (palette.isDark) Color(0xFF2C2454).copy(alpha = 0.72f)
                        else Color.White.copy(alpha = 0.36f)
                    )
                    .border(1.dp, Color.White.copy(alpha = if (palette.isDark) 0.20f else 0.55f), RoundedCornerShape(999.dp))
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    NovaHomeSegment.entries.forEach { seg ->
                        val sel = selectedSegment == seg
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (sel) Modifier.background(if (palette.isDark) palette.purple else Color.White)
                                    else Modifier
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onSelectSegment(seg)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = seg.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = when {
                                    sel && !palette.isDark -> palette.inkPrimary
                                    sel && palette.isDark -> Color.White
                                    else -> if (palette.isDark) Color.White.copy(alpha = 0.85f) else palette.inkPrimary.copy(alpha = 0.80f)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (selectedSegment == NovaHomeSegment.THIS_WEEK) {
            item {
                NovaGlassCard(cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { d ->
                            val iso = d.toString()
                            val sel = d == selectedDate
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.purple else Color.Transparent)
                                    .clickable { onSelectDate(iso) }
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(d.dayOfWeek.name.take(3), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = if (sel) Color.White else palette.inkSecondary)
                                    Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else palette.inkPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Header: Today's Habits + 4 of 6 completed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedDate == today) "Today's Habits" else "${selectedDate.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}'s Habits",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "$completedCount of ${scheduledHabits.size} completed",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary
                )
            }
        }

        if (scheduledHabits.isEmpty()) {
            item {
                NovaGlassCard(cornerRadius = 20.dp, onClick = onOpenCreateHabit) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.purple, modifier = Modifier.size(26.dp))
                        Text("No habits scheduled", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Tap + to build your momentum", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(scheduledHabits, key = { it.id }) { habit ->
                val log = selectedLogsMap[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                val completed = state == HabitDayState.COMPLETED
                val vis = novaHabitVisual(habit.iconKey, habit.colorKey)
                val subtitle = when (habit.type) {
                    HabitType.DURATION -> "${habit.durationMinutes} min • ${habit.category.ifBlank { "Daily" }}"
                    HabitType.NUMERICAL -> "${log?.recordedValue?.toInt() ?: 0}/${habit.targetValue.toInt()} ${habit.unit.ifBlank { "units" }} • Daily"
                    HabitType.AVOIDANCE -> "Avoidance • Daily"
                    HabitType.BOOLEAN -> "${habit.category.ifBlank { "Daily" }}"
                }

                // Color-coded glass habit row with vivid left accent stripe (matches Reference Image 2)
                NovaGlassCard(
                    cornerRadius = 18.dp,
                    onClick = { onOpenHabitDetail(habit.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 13.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(vis.tint)
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(vis.tileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(20.dp))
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
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .then(
                                    if (completed) Modifier.background(palette.emerald)
                                    else Modifier.border(1.5.dp, palette.inkMuted.copy(alpha = 0.55f), CircleShape)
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
    }
}

@Composable
private fun NovaProgressTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val palette = LocalNovaColors.current
    val today = remember { LocalDate.now() }
    var periodDays by rememberSaveable { mutableIntStateOf(7) }
    val periodStart = remember(periodDays, today) { today.minusDays((periodDays - 1).toLong()) }
    val summary = remember(activeHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, periodStart, today, today)
    }
    val rate = summary.ratePercent ?: 0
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
    val trendPoints = remember(activeHabits, allLogs, today) {
        (0 until 7).map { i ->
            val d = today.minusDays((6 - i).toLong())
            (ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, d, d, today).ratePercent ?: 0) / 100f
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalNovaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Progress & Velocity", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
        }
        item {
            NovaGlassCard(cornerRadius = 999.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                    listOf(7 to "7 Days", 30 to "30 Days", 365 to "Year").forEach { (d, lbl) ->
                        val sel = periodDays == d
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .then(if (sel) Modifier.background(palette.purple) else Modifier)
                                .clickable { periodDays = d }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else palette.inkSecondary)
                        }
                    }
                }
            }
        }
        item {
            NovaGlassCard(cornerRadius = 22.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    NovaProgressRing(rate / 100f, "$rate%", "Completion", ringSize = 92.dp, strokeWidth = 9.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Execution Score: $execScore/100", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Focus Logged: $focusMin min", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(999.dp), color = palette.violetSoft, modifier = Modifier.clickable(onClick = onOpenCalendar)) {
                                Text("Calendar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.purple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = palette.emeraldSoft, modifier = Modifier.clickable(onClick = onOpenWeeklyReview)) {
                                Text("Review", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.emerald, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("7-Day Trend", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Daily Debrief →", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.purple, modifier = Modifier.clickable(onClick = onOpenDailyDebrief))
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                        val stepX = size.width / (trendPoints.size - 1).coerceAtLeast(1)
                        val pts = trendPoints.mapIndexed { idx, v -> Offset(idx * stepX, size.height - v.coerceIn(0.05f, 1f) * (size.height - 14f) - 7f) }
                        val fill = Path().apply {
                            moveTo(pts.first().x, size.height)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(pts.last().x, size.height)
                            close()
                        }
                        drawPath(fill, Brush.verticalGradient(listOf(palette.emerald.copy(alpha = 0.28f), Color.Transparent)))
                        val line = Path().apply { moveTo(pts.first().x, pts.first().y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                        drawPath(line, palette.emerald, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
        items(activeHabits, key = { it.id }) { habit ->
            val hRate = remember(habit, allLogs, periodStart, today) {
                ExecutionStatsCalculator.summarizeRange(listOf(habit), allLogs, periodStart, today, today).ratePercent ?: 0
            }
            val vis = novaHabitVisual(habit.iconKey, habit.colorKey)
            NovaGlassCard(cornerRadius = 18.dp, onClick = { onOpenHabitDetail(habit.id) }) {
                Row(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(vis.tileBg), contentAlignment = Alignment.Center) {
                        Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(habit.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, maxLines = 1)
                            Text("$hRate%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.emerald)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(palette.glassSoft)) {
                            Box(modifier = Modifier.fillMaxWidth((hRate / 100f).coerceAtLeast(0.05f)).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(palette.emerald))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaGoalsTab(
    goals: List<GoalWithMilestones>,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenGoalsStudio: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenTrackers: () -> Unit
) {
    val palette = LocalNovaColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalNovaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Goals", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.24f), modifier = Modifier.clickable(onClick = onOpenGoalsStudio)) {
                    Text("+ Manage", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NovaGlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, onClick = onOpenRoutines) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Outlined.Spa, contentDescription = null, tint = palette.purple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Routines", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    }
                }
                NovaGlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, onClick = onOpenTrackers) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.orange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trackers", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    }
                }
            }
        }
        if (goals.isEmpty()) {
            item {
                NovaGlassCard(cornerRadius = 22.dp, onClick = onOpenGoalsStudio) {
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = palette.purple, modifier = Modifier.size(28.dp))
                        Text("No goals yet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Tap to create a milestone goal", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(goals, key = { it.goal.id }) { gwm ->
                val done = gwm.milestones.count { it.isCompleted }
                val total = gwm.milestones.size.coerceAtLeast(1)
                val frac = if (gwm.milestones.isEmpty()) 0f else done.toFloat() / total.toFloat()
                NovaGlassCard(cornerRadius = 20.dp, onClick = { onOpenGoalDetail(gwm.goal.id) }) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(gwm.goal.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("$done/${gwm.milestones.size}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.emerald)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(palette.glassSoft)) {
                            Box(modifier = Modifier.fillMaxWidth(frac.coerceAtLeast(0.05f)).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(palette.emerald))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaMoreTab(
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
    val palette = LocalNovaColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalNovaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NovaGlassCard(cornerRadius = 22.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(settings.userName.ifBlank { "Nova Workspace" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                        Text("${activeHabits.size} habits • ${goals.size} goals • ${focusSessions.size} sessions", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                    Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.purple, modifier = Modifier.size(34.dp))
                }
            }
        }
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, contentDescription = null, tint = palette.orange)
                        Column {
                            Text("Nova Dark Aura", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("Switch between bright sunrise & midnight aurora", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Switch(
                        checked = settings.novaDarkMode,
                        onCheckedChange = { dark -> onUpdateSettings { it.copy(novaDarkMode = dark) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.purple)
                    )
                }
            }
        }
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column {
                    NovaNavRow(Icons.Outlined.Schedule, "Focus Studio", onOpenFocus)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.CalendarToday, "Full Calendar", onOpenCalendar)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.Spa, "Routines", onOpenRoutines)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.Book, "Journal & Daily Debrief", onOpenJournal)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.BarChart, "Weekly Review", onOpenWeeklyReview)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.TrackChanges, "Personal Trackers", onOpenTrackers)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.AutoAwesome, "Habit Templates", onOpenTemplates)
                }
            }
        }
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column {
                    NovaNavRow(Icons.Outlined.Palette, "Appearance Studio", onOpenAppearanceStudio)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.FormatSize, "Font Studio", onOpenFontStudio)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.NotificationsActive, "Notifications", onOpenNotifications)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.Lock, "Privacy & App Lock", onOpenPrivacySecurity)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.Backup, "Backup & Restore", onOpenBackup)
                    HorizontalDivider(color = palette.divider)
                    NovaNavRow(Icons.Outlined.Settings, "All Settings", onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun NovaNavRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    val palette = LocalNovaColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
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
