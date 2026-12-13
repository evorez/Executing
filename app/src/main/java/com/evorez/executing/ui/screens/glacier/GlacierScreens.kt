package com.evorez.executing.ui.screens.glacier

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.navigation.BackdropSourceLayout
import com.evorez.executing.ui.navigation.LiquidGlassView
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@Composable
fun GlacierEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenExecutionScore: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = remember(settings.glacierDarkMode) { buildGlacierPalette(settings.glacierDarkMode) }
    var currentTab by rememberSaveable { mutableStateOf(GlacierTab.HOME) }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val allHabitsForEdit = remember(activeHabits, archivedHabits) { activeHabits + archivedHabits }
    val editingHabit = remember(editingHabitId, allHabitsForEdit) {
        editingHabitId?.let { id -> allHabitsForEdit.firstOrNull { it.id == id } }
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
    val bottomClearance = navBarBottomInsetDp + 100.dp
    val showBottomNav = !showCreateHabit

    val paletteState = rememberUpdatedState(palette)
    val settingsState = rememberUpdatedState(settings)
    val activeHabitsState = rememberUpdatedState(activeHabits)
    val archivedHabitsState = rememberUpdatedState(archivedHabits)
    val allLogsState = rememberUpdatedState(allLogs)
    val goalsState = rememberUpdatedState(goals)
    val focusSessionsState = rememberUpdatedState(focusSessions)
    val currentTabState = rememberUpdatedState(currentTab)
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
            val navBarH = (64f * viewDensity).roundToInt() + navBarBottomInsetPx
            val fabMarginEndPx = (18f * viewDensity).roundToInt()
            val fabMarginBottomPx = navBarH + (14f * viewDensity).roundToInt()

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
                    val liveArchived = archivedHabitsState.value
                    val liveLogs = allLogsState.value
                    val liveGoals = goalsState.value
                    val liveTab = currentTabState.value
                    val liveShowCreate = showCreateHabitState.value
                    val liveEditHabit = editingHabitState.value
                    val livePending = hasPendingRemindersState.value
                    val liveClearance = bottomClearanceState.value

                    CompositionLocalProvider(
                        LocalGlacierColors provides livePalette,
                        LocalGlacierBottomClearance provides liveClearance
                    ) {
                        if (liveShowCreate) {
                            GlacierCreateHabitScreen(
                                existingHabit = liveEditHabit,
                                goals = liveGoals,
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
                            GlacierFrostBackdrop {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    GlacierBrandHeader(
                                        hasPendingReminders = livePending,
                                        onBellClick = { currentTab = GlacierTab.MORE },
                                        onProfileClick = onOpenAppearanceStudio
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        when (liveTab) {
                                            GlacierTab.HOME -> GlacierHomeTab(
                                                activeHabits = liveHabits,
                                                allLogs = liveLogs,
                                                onToggleHabit = onToggleHabitOnDate,
                                                onOpenNumericLog = onOpenNumericLog,
                                                onOpenHabitDetail = onOpenHabitDetail,
                                                onViewAllHabits = { currentTab = GlacierTab.HABITS }
                                            )

                                            GlacierTab.HABITS -> GlacierHabitsTab(
                                                activeHabits = liveHabits,
                                                archivedHabits = liveArchived,
                                                allLogs = liveLogs,
                                                onToggleHabit = onToggleHabitOnDate,
                                                onOpenNumericLog = onOpenNumericLog,
                                                onOpenHabitDetail = onOpenHabitDetail,
                                                onEditHabit = { h ->
                                                    editingHabitId = h.id
                                                    showCreateHabit = true
                                                },
                                                onToggleArchive = { h ->
                                                    onSaveHabit(h.copy(isArchived = !h.isArchived))
                                                },
                                                onDeleteHabit = onDeleteHabit
                                            )

                                            GlacierTab.INSIGHTS -> GlacierInsightsTab(
                                                activeHabits = liveHabits,
                                                allLogs = liveLogs,
                                                onOpenHabitDetail = onOpenHabitDetail,
                                                onOpenExecutionScore = onOpenExecutionScore
                                            )

                                            GlacierTab.CALENDAR -> GlacierCalendarTab(
                                                activeHabits = liveHabits,
                                                allLogs = liveLogs,
                                                onToggleHabit = onToggleHabitOnDate,
                                                onOpenNumericLog = onOpenNumericLog,
                                                onOpenHabitDetail = onOpenHabitDetail
                                            )

                                            GlacierTab.MORE -> GlacierMoreTab(
                                                settings = liveSettings,
                                                activeHabits = liveHabits,
                                                onSaveHabit = onSaveHabit,
                                                onUpdateSettings = onUpdateSettings,
                                                onOpenGoals = onOpenGoals,
                                                onOpenFocus = onOpenFocus,
                                                onOpenRoutines = onOpenRoutines,
                                                onOpenJournal = onOpenJournal,
                                                onOpenDailyDebrief = onOpenDailyDebrief,
                                                onOpenWeeklyReview = onOpenWeeklyReview,
                                                onOpenTrackers = onOpenTrackers,
                                                onOpenExecutionScore = onOpenExecutionScore,
                                                onOpenTemplates = onOpenTemplates,
                                                onOpenNotifications = onOpenNotifications,
                                                onOpenAppearanceStudio = onOpenAppearanceStudio,
                                                onOpenFontStudio = onOpenFontStudio,
                                                onOpenPrivacySecurity = onOpenPrivacySecurity,
                                                onOpenBackup = onOpenBackup,
                                                onOpenSettings = onOpenSettings
                                            )
                                        }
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
                cornerRadiusDp = 0f
                setBackdropSource(backdropSource)
                setDarkMode(palette.isDark)
                setBackgroundTint(
                    if (palette.isDark) android.graphics.Color.argb(145, 13, 24, 51)
                    else android.graphics.Color.argb(190, 255, 255, 255)
                )
            }

            val navComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setPadding(0, 0, 0, navBarBottomInsetPx)
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    val livePalette = paletteState.value
                    val liveTab = currentTabState.value
                    CompositionLocalProvider(LocalGlacierColors provides livePalette) {
                        GlacierBottomNavBar(
                            currentTab = liveTab,
                            onSelectTab = { currentTab = it },
                            useExternalGlassSurface = true
                        )
                    }
                }
            }
            liquidGlass.addView(navComposeView)
            rootFrame.addView(liquidGlass)

            val fabCompose = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.END
                ).apply {
                    rightMargin = fabMarginEndPx
                    bottomMargin = fabMarginBottomPx
                }
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    val livePalette = paletteState.value
                    CompositionLocalProvider(LocalGlacierColors provides livePalette) {
                        GlacierFloatingAddButton(
                            onClick = {
                                editingHabitId = null
                                showCreateHabit = true
                            }
                        )
                    }
                }
            }
            rootFrame.addView(fabCompose)

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.fabCompose = fabCompose
            viewRefs.lastIsDark = palette.isDark
            viewRefs.lastShowBottomNav = showBottomNav
            viewRefs.lastBottomInsetPx = navBarBottomInsetPx
            rootFrame
        },
        update = { rootFrame ->
            val lg = viewRefs.liquidGlass ?: return@AndroidView
            val fab = viewRefs.fabCompose ?: return@AndroidView
            if (viewRefs.lastIsDark != palette.isDark) {
                viewRefs.lastIsDark = palette.isDark
                lg.setDarkMode(palette.isDark)
                lg.setBackgroundTint(
                    if (palette.isDark) android.graphics.Color.argb(145, 13, 24, 51)
                    else android.graphics.Color.argb(190, 255, 255, 255)
                )
            }
            if (viewRefs.lastBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastBottomInsetPx = navBarBottomInsetPx
                val viewDensity = rootFrame.resources.displayMetrics.density
                val navBarH = (64f * viewDensity).roundToInt() + navBarBottomInsetPx
                (lg.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                    lp.height = navBarH
                    lg.layoutParams = lp
                }
                (lg.getChildAt(0) as? ComposeView)?.setPadding(0, 0, 0, navBarBottomInsetPx)
                (fab.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                    lp.bottomMargin = navBarH + (14f * viewDensity).roundToInt()
                    fab.layoutParams = lp
                }
            }
            if (viewRefs.lastShowBottomNav != showBottomNav) {
                viewRefs.lastShowBottomNav = showBottomNav
                val vis = if (showBottomNav) View.VISIBLE else View.GONE
                lg.visibility = vis
                fab.visibility = vis
            }
            viewRefs.backdropSource?.invalidate()
        }
    )
}

@Composable
private fun GlacierHomeTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onViewAllHabits: () -> Unit
) {
    val palette = LocalGlacierColors.current
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalGlacierBottomClearance.current
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }

    val logsByHabit = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val todayHabits = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedToday = remember(todayHabits, logsByHabit, today) {
        todayHabits.count {
            HabitScheduleEngine.resolveDayState(it, today, logsByHabit[it.id], today) == HabitDayState.COMPLETED
        }
    }

    val streaksById = remember(activeHabits, allLogs, today) {
        activeHabits.associate { h ->
            h.id to StreakCalculator.calculate(h, allLogs.filter { it.habitId == h.id }, today)
        }
    }
    val currentStreak = streaksById.values.maxOfOrNull { it.currentStreak } ?: 0
    val bestStreak = streaksById.values.maxOfOrNull { it.bestStreak } ?: 0

    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weeklySummary = remember(activeHabits, allLogs, weekStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, weekStart, today, today)
    }
    val weeklyRate = weeklySummary.ratePercent ?: 0

    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good Morning!"
            in 12..16 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Keep your streak alive, you're doing great!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
            }
        }

        // Combined Streak Banner Card matching Ref Image 3
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.orange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(21.dp))
                        }
                        Column {
                            Text(
                                text = "$currentStreak",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.inkPrimary
                            )
                            Text("Day Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(palette.divider)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.gold.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = palette.gold, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                text = "$bestStreak Days",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.inkPrimary
                            )
                            Text("Best Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
            }
        }

        // Weekly Progress Card matching Ref Image 3
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Weekly Progress",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$weeklyRate%",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "${weeklySummary.completedCount} of ${weeklySummary.scheduledCount} habits",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.iceSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.BarChart, contentDescription = null, tint = palette.blue, modifier = Modifier.size(21.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.iceSoft)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((weeklyRate / 100f).coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(palette.blue, palette.blueBright)))
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Today's Habits ($completedToday/${todayHabits.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.blue,
                    modifier = Modifier.clickable(onClick = onViewAllHabits)
                )
            }
        }

        if (todayHabits.isEmpty()) {
            item {
                GlacierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.blue, modifier = Modifier.size(28.dp))
                        Text("No habits scheduled today", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Tap + to add a new routine", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            items(todayHabits, key = { it.id }) { habit ->
                val log = logsByHabit[habit.id]
                val done = HabitScheduleEngine.resolveDayState(habit, today, log, today) == HabitDayState.COMPLETED
                val vis = glacierHabitVisual(habit.iconKey, habit.colorKey)
                val subtitleText = buildString {
                    if (habit.description.isNotBlank()) {
                        append(habit.description)
                    } else {
                        if (habit.type == HabitType.DURATION) append("${habit.targetValue.toInt()} min • ")
                        else if (habit.type == HabitType.NUMERICAL) append("${habit.targetValue.toInt()} ${habit.unit} • ")
                        append(habit.category)
                    }
                }
                GlacierCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    onClick = { onOpenHabitDetail(habit.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(vis.tileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(22.dp))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (done) palette.inkSecondary else palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (done) palette.blue else Color.Transparent)
                                .border(2.dp, if (done) palette.blue else palette.cardBorder, CircleShape)
                                .clickable {
                                    haptics.habitCheck(!done)
                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        onOpenNumericLog(habit)
                                    } else {
                                        onToggleHabit(habit, todayIso)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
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
private fun GlacierHabitsTab(
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onToggleArchive: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit
) {
    val palette = LocalGlacierColors.current
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalGlacierBottomClearance.current
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val logsByHabit = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }

    val filtered = remember(activeHabits, archivedHabits, searchQuery, filter) {
        val base = if (filter == "ARCHIVED") archivedHabits else activeHabits
        base.filter { h ->
            val matchesQuery = searchQuery.isBlank() ||
                h.name.contains(searchQuery, ignoreCase = true) ||
                h.category.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filter) {
                "DAILY" -> h.scheduleType == ScheduleType.DAILY || h.scheduleType == ScheduleType.HOURLY
                "WEEKLY" -> h.scheduleType == ScheduleType.SELECTED_WEEKDAYS
                "MONTHLY" -> h.scheduleType == ScheduleType.MONTHLY_FREQUENCY
                "YEARLY" -> h.scheduleType == ScheduleType.YEARLY_FREQUENCY
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "All Habits",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
        }

        item {
            GlacierCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.blue),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text("Search habits or categories…", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                            }
                            inner()
                        }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All (${activeHabits.size})",
                    "DAILY" to "Daily",
                    "WEEKLY" to "Weekly",
                    "MONTHLY" to "Monthly",
                    "YEARLY" to "Yearly",
                    "ARCHIVED" to "Archived (${archivedHabits.size})"
                ).forEach { (key, label) ->
                    val sel = filter == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) palette.blue else palette.cardBg)
                            .border(1.dp, if (sel) palette.blue else palette.cardBorder, RoundedCornerShape(999.dp))
                            .clickable { filter = key }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (sel) Color.White else palette.inkPrimary
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { habit ->
            val log = logsByHabit[habit.id]
            val done = HabitScheduleEngine.resolveDayState(habit, today, log, today) == HabitDayState.COMPLETED
            val streak = remember(habit.id, allLogs) {
                StreakCalculator.calculate(habit, allLogs.filter { it.habitId == habit.id }, today).currentStreak
            }
            val vis = glacierHabitVisual(habit.iconKey, habit.colorKey)
            GlacierCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                onClick = { onOpenHabitDetail(habit.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(vis.tileBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${habit.category} • ${streak}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(19.dp).clickable { onEditHabit(habit) }
                    )
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(19.dp).clickable { onDeleteHabit(habit.id) }
                    )
                    if (!habit.isArchived) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (done) palette.blue else Color.Transparent)
                                .border(2.dp, if (done) palette.blue else palette.cardBorder, CircleShape)
                                .clickable {
                                    haptics.habitCheck(!done)
                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        onOpenNumericLog(habit)
                                    } else {
                                        onToggleHabit(habit, todayIso)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    } else {
                        Text(
                            text = "Restore",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.blue,
                            modifier = Modifier.clickable { onToggleArchive(habit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlacierInsightsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenExecutionScore: () -> Unit
) {
    val palette = LocalGlacierColors.current
    val bottomClearance = LocalGlacierBottomClearance.current
    val today = remember { LocalDate.now() }
    var range by rememberSaveable { mutableStateOf("WEEKLY") }

    val rangeDays = when (range) {
        "WEEKLY" -> 7L
        "MONTHLY" -> 30L
        else -> 365L
    }
    val startDate = remember(range, today) { today.minusDays(rangeDays - 1) }
    val prevStart = remember(startDate, rangeDays) { startDate.minusDays(rangeDays) }
    val prevEnd = remember(startDate) { startDate.minusDays(1) }

    val summary = remember(activeHabits, allLogs, startDate, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, startDate, today, today)
    }
    val prevSummary = remember(activeHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, prevStart, prevEnd, today)
    }
    val rate = summary.ratePercent ?: 0
    val delta = rate - (prevSummary.ratePercent ?: 0)

    val chartPoints = remember(activeHabits, allLogs, range, today) {
        val buckets = 7
        val step = (rangeDays / buckets).coerceAtLeast(1L)
        (0 until buckets).map { idx ->
            val bStart = today.minusDays((buckets - 1 - idx) * step + (step - 1))
            val bEnd = today.minusDays((buckets - 1 - idx) * step)
            val s = ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, bStart, bEnd, today)
            (s.ratePercent ?: 0) / 100f
        }
    }

    val streaks = remember(activeHabits, allLogs, today) {
        activeHabits.map { h ->
            h to StreakCalculator.calculate(h, allLogs.filter { it.habitId == h.id }, today)
        }
    }
    val maxCurrent = streaks.maxOfOrNull { it.second.currentStreak } ?: 0
    val maxBest = streaks.maxOfOrNull { it.second.bestStreak } ?: 0
    val totalCompletions = remember(allLogs) { allLogs.count { it.isCompleted } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Execution Score →",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.blue,
                    modifier = Modifier.clickable(onClick = onOpenExecutionScore)
                )
            }
        }

        // Weekly | Monthly | Yearly Pill Switcher matching Ref Image 3
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.iceSoft)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly").forEach { (key, label) ->
                        val sel = range == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (sel) palette.blue else Color.Transparent)
                                .clickable { range = key }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) Color.White else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Completion Rate Hero Curve Card
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Completion Rate", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.inkSecondary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$rate%",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (delta >= 0) palette.emeraldSoft else palette.orange.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            val sign = if (delta >= 0) "↑ +" else "↓ "
                            Text(
                                text = "$sign$delta% vs prior",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (delta >= 0) palette.emerald else palette.orange
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .padding(top = 8.dp)
                    ) {
                        if (chartPoints.size >= 2) {
                            val w = size.width
                            val h = size.height
                            val stepX = w / (chartPoints.size - 1)
                            val linePath = Path()
                            val fillPath = Path()
                            chartPoints.forEachIndexed { i, v ->
                                val x = i * stepX
                                val y = h - (v.coerceIn(0f, 1f) * (h * 0.82f) + h * 0.09f)
                                if (i == 0) {
                                    linePath.moveTo(x, y)
                                    fillPath.moveTo(x, h)
                                    fillPath.lineTo(x, y)
                                } else {
                                    val prevX = (i - 1) * stepX
                                    val prevY = h - (chartPoints[i - 1].coerceIn(0f, 1f) * (h * 0.82f) + h * 0.09f)
                                    val cx = (prevX + x) / 2f
                                    linePath.cubicTo(cx, prevY, cx, y, x, y)
                                    fillPath.cubicTo(cx, prevY, cx, y, x, y)
                                }
                                if (i == chartPoints.lastIndex) {
                                    fillPath.lineTo(x, h)
                                    fillPath.close()
                                }
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(listOf(palette.blue.copy(alpha = 0.28f), Color.Transparent))
                            )
                            drawPath(
                                path = linePath,
                                color = palette.blue,
                                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        }

        // 3 Mini Stat Row matching Ref Image 3
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlacierMiniStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.LocalFireDepartment,
                    tint = palette.orange,
                    value = "$maxCurrent",
                    label = "Current Streak"
                )
                GlacierMiniStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.EmojiEvents,
                    tint = palette.gold,
                    value = "$maxBest",
                    label = "Best Streak"
                )
                GlacierMiniStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.TrackChanges,
                    tint = palette.blue,
                    value = "$totalCompletions",
                    label = "Completions"
                )
            }
        }

        item {
            Text(
                text = "Top Habits",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
        }

        val ranked = activeHabits.map { h ->
            val s = ExecutionStatsCalculator.summarizeRange(listOf(h), allLogs, startDate, today, today)
            Triple(h, s.ratePercent ?: 0, s.completedCount)
        }.sortedByDescending { it.second }

        items(ranked, key = { it.first.id }) { (habit, pct, doneCount) ->
            val vis = glacierHabitVisual(habit.iconKey, habit.colorKey)
            GlacierCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                onClick = { onOpenHabitDetail(habit.id) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(vis.tileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$pct% ($doneCount)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.blue
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(palette.iceSoft)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(palette.blue, palette.blueBright)))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlacierMiniStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String
) {
    val palette = LocalGlacierColors.current
    GlacierCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GlacierCalendarTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalGlacierColors.current
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalGlacierBottomClearance.current
    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDateIso by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = remember(selectedDateIso) { runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today) }

    val completedDatesInMonth = remember(activeHabits, allLogs, visibleMonth, today) {
        (1..visibleMonth.lengthOfMonth()).mapNotNull { day ->
            val d = visibleMonth.atDay(day)
            val dIso = d.toString()
            val logsMap = allLogs.filter { it.dateIso == dIso }.associateBy { it.habitId }
            val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (scheduled.isNotEmpty() && scheduled.any {
                    HabitScheduleEngine.resolveDayState(it, d, logsMap[it.id], today) == HabitDayState.COMPLETED
                }
            ) d else null
        }.toSet()
    }

    val selectedDayLogs = remember(allLogs, selectedDateIso) {
        allLogs.filter { it.dateIso == selectedDateIso }.associateBy { it.habitId }
    }
    val selectedDayHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }

    val monthCompletionPct = ((completedDatesInMonth.size.toFloat() / visibleMonth.lengthOfMonth()) * 100f).roundToInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.iceSoft).clickable {
                                visibleMonth = visibleMonth.minusMonths(1)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous", tint = palette.inkPrimary)
                        }
                        Text(
                            text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.iceSoft).clickable {
                                visibleMonth = visibleMonth.plusMonths(1)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next", tint = palette.inkPrimary)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkMuted,
                                modifier = Modifier.width(36.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    val firstDayOffset = (visibleMonth.atDay(1).dayOfWeek.value - 1)
                    val totalCells = firstDayOffset + visibleMonth.lengthOfMonth()
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..visibleMonth.lengthOfMonth()) {
                                    val date = visibleMonth.atDay(dayNum)
                                    val isCompleted = date in completedDatesInMonth
                                    val isSelected = date == selectedDate
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (isCompleted) palette.blue else if (isSelected) palette.iceSoft else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 2.dp else 0.dp,
                                                color = if (isSelected) palette.blueBright else Color.Transparent,
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .clickable { selectedDateIso = date.toString() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isCompleted) Color.White else palette.inkPrimary
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Streak Progress Card matching Ref Image 3
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(20.dp))
                            Text(
                                text = "${completedDatesInMonth.size} / ${visibleMonth.lengthOfMonth()} active days",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = "$monthCompletionPct%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.blue
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(palette.iceSoft)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((monthCompletionPct / 100f).coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(palette.blue, palette.blueBright)))
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Habits on ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
        }

        items(selectedDayHabits, key = { it.id }) { habit ->
            val log = selectedDayLogs[habit.id]
            val done = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
            val vis = glacierHabitVisual(habit.iconKey, habit.colorKey)
            GlacierCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                onClick = { onOpenHabitDetail(habit.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(vis.tileBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(19.dp))
                    }
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (done) palette.blue else Color.Transparent)
                            .border(2.dp, if (done) palette.blue else palette.cardBorder, CircleShape)
                            .clickable {
                                haptics.habitCheck(!done)
                                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                    onOpenNumericLog(habit)
                                } else {
                                    onToggleHabit(habit, selectedDateIso)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GlacierMoreTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    onSaveHabit: (HabitEntity) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDailyDebrief: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenExecutionScore: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalGlacierColors.current
    val bottomClearance = LocalGlacierBottomClearance.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Reminders & Studios",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
        }

        // Reminders Card matching Ref Image 3
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(palette.iceSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.blue, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Habit Reminders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Daily notification schedule", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.blue)
                        )
                    }

                    if (activeHabits.isNotEmpty()) {
                        HorizontalDivider(color = palette.divider)
                        activeHabits.take(4).forEach { habit ->
                            val timeLabel = formatTime12Hour(habit.reminderTimeMinutes ?: (8 * 60))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeLabel, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                                }
                                Switch(
                                    checked = habit.reminderEnabled,
                                    onCheckedChange = { en ->
                                        onSaveHabit(
                                            habit.copy(
                                                reminderEnabled = en,
                                                reminderTimeMinutes = habit.reminderTimeMinutes ?: (8 * 60),
                                                reminderMode = if (en) ReminderMode.NOTIFICATION else ReminderMode.NONE
                                            )
                                        )
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.blue)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNotifications),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Smart Reminders & Timing", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("Configure quiet hours & defaults", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.blue)
                    }
                }
            }
        }

        // Glacier Light / Dark mode toggle
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (settings.glacierDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = palette.blue
                        )
                        Column {
                            Text("Glacier Dark Frost", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("Switch between ice-white & deep frost", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Switch(
                        checked = settings.glacierDarkMode,
                        onCheckedChange = { dark -> onUpdateSettings { it.copy(glacierDarkMode = dark) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.blue)
                    )
                }
            }
        }

        // Full App Studios & Tools Grid
        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    GlacierMoreRow(Icons.Outlined.Spa, "Focus Studio", "Deep work timer & sessions", onOpenFocus)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.Flag, "Goals & Milestones", "Long-term execution targets", onOpenGoals)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.AutoAwesome, "Routines & Stacks", "Morning, evening & custom stacks", onOpenRoutines)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.Book, "Journal", "Daily entries & reflections", onOpenJournal)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.CalendarToday, "Daily Debrief & Weekly Review", "Reflect & recalibrate", onOpenDailyDebrief)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.BarChart, "Weekly Review", "7-day wins & lessons", onOpenWeeklyReview)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.TrackChanges, "Personal Tracker", "Weight, mood, energy & metrics", onOpenTrackers)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.EmojiEvents, "Execution Score", "Live consistency breakdown", onOpenExecutionScore)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.AutoAwesome, "Habit Templates", "Curated starter packs", onOpenTemplates)
                }
            }
        }

        item {
            GlacierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    GlacierMoreRow(Icons.Outlined.Palette, "Appearance Studio", "Switch editions, themes & icons", onOpenAppearanceStudio)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.FormatSize, "Font Studio", "Typography & scale", onOpenFontStudio)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.Lock, "Privacy & App Lock", "Biometric / PIN protection", onOpenPrivacySecurity)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.Backup, "Backup & Restore", "JSON export & import", onOpenBackup)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    GlacierMoreRow(Icons.Outlined.Settings, "All Settings", "Preferences, widgets & about", onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun GlacierMoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalGlacierColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(palette.iceSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.blue, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
    }
}
