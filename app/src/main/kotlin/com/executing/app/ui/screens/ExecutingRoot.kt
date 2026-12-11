package com.executing.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.UiSettings
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.components.EvoBrandTopBar
import com.executing.app.ui.components.EvoCalendarTopBar
import com.executing.app.ui.components.EvoMonthNavigator
import com.executing.app.ui.components.EvoSettingsTopBar
import com.executing.app.ui.components.EvoWeekNavigator
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.EvoSegmentedControl
import com.executing.app.ui.motion.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

internal data class EvoDestination(val label: String, val icon: ImageVector)

@Composable
fun ExecutingRoot(
    container: AppContainer,
    settings: Settings,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    uiSettings: UiSettings? = null,
    initialTab: Int = 0,
    initialStatsPeriod: Int = 0,
    initialCalendarOpen: Boolean = false,
    initialCustomizeOpen: Boolean = false,
    initialDebriefOpen: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp > 720
    val visual = uiSettings ?: UiSettings()
    var tab by rememberSaveable(initialTab) { mutableStateOf(initialTab.coerceIn(0, 3)) }
    var customizeOpen by rememberSaveable(initialCustomizeOpen) { mutableStateOf(initialCustomizeOpen) }
    // Settings owns one Back button, the one in the top bar: it leaves a sub-page before it
    // leaves Settings, and the panel reports its page up to here so the bar can label itself.
    var settingsPage by rememberSaveable { mutableStateOf(SettingsPage.ROOT.ordinal) }
    var calendarOpen by rememberSaveable(initialCalendarOpen) { mutableStateOf(initialCalendarOpen) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var spreadRightTab by rememberSaveable { mutableStateOf(0) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var week by remember { mutableStateOf(DateLedger.isoWeek(LocalDate.now())) }
    fun openCalendar() {
        calendarMonth = month
        calendarOpen = true
        customizeOpen = false
    }
    val useSpread = isWide && settings.spreadMode && tab in 1..3 && !customizeOpen
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val destinations = remember {
        listOf(
            EvoDestination("Today", LucideIcons.House),
            EvoDestination("Habits", LucideIcons.ListChecks),
            EvoDestination("Plan", LucideIcons.CalendarDays),
            EvoDestination("Insights", LucideIcons.ChartNoAxesColumnIncreasing),
        )
    }
    val tokens = LocalExecutingTokens.current
    // The capsule is permanent chrome: it keeps its place when Settings/Calendar
    // opens, and its composition survives Back to Home.
    val showBottomNav = !keyboardVisible
    com.executing.app.ui.components.EvoGeometry.flag("root-state", "tab$tab", true)

    LaunchedEffect(tab, customizeOpen, calendarOpen) {
        if (customizeOpen || calendarOpen) return@LaunchedEffect
        when (tab) {
            2 -> spreadRightTab = 0
            3 -> spreadRightTab = 1
        }
    }

    fun goHome() {
        customizeOpen = false
        calendarOpen = false
        settingsPage = SettingsPage.ROOT.ordinal
        tab = 0
    }

    // Any non-Home destination returns Home first. Only Home delegates Back to
    // the activity, so a single Back press can never skip the home ledger.
    BackHandler(enabled = customizeOpen || calendarOpen || tab != 0) {
        goHome()
    }

    Box(modifier = modifier.fillMaxSize().background(tokens.background)) {
        // The activity/root already supplies the full window constraints. Keep
        // the caller's modifier without forcing an extra fill pass here.
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = tokens.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                when {
                    customizeOpen -> EvoSettingsTopBar(
                        onBack = {
                            if (settingsPage == SettingsPage.ROOT.ordinal) {
                                goHome()
                            } else {
                                settingsPage = SettingsPage.ROOT.ordinal
                            }
                        },
                        title = SettingsPage.entries.getOrElse(settingsPage) { SettingsPage.ROOT }.title,
                    )
                    calendarOpen -> EvoCalendarTopBar(onBack = ::goHome)
                    else -> EvoBrandTopBar(
                        onSettings = {
                            settingsPage = SettingsPage.ROOT.ordinal
                            customizeOpen = true
                        },
                        settingsOpen = false,
                    )
                }
            },
            bottomBar = {
                // Reserve the capsule's footprint without painting a bar background, so
                // the pill stays visible and stable while navigating to and from Settings.
                if (showBottomNav) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(EvoTokens.FloatingNavReserve),
                    )
                } else {
                    Box(Modifier.fillMaxWidth().navigationBarsPadding())
                }
            },
        ) { innerPadding ->
            // L1: screen pixels start below the reserved top bar and end above
            // the docked nav. Scroll views add their own 16dp end clearance.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(tokens.background)
                    .padding(innerPadding)
                    .evoGeometry("evo-content"),
            ) {
                if (customizeOpen) {
                    SettingsPanel(
                        settings = settings,
                        container = container,
                        onExport = onExport,
                        onImport = onImport,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxSize(),
                        standalone = true,
                        initialPage = settingsPage,
                        onPageChange = { settingsPage = it },
                    )
                } else if (calendarOpen) {
                    CalendarScreen(
                        container = container,
                        month = calendarMonth,
                        onMonthChange = { calendarMonth = it },
                        onDaySelected = { selected ->
                            date = selected
                            month = YearMonth.from(selected)
                            week = DateLedger.isoWeek(selected)
                            tab = 2
                            calendarOpen = false
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val screenContent: @Composable (Int) -> Unit = { destination ->
                        // Each screen paints its own opaque background: during the cross-fade the
                        // outgoing screen is still composed, and without this it would show
                        // through the incoming one.
                        Box(Modifier.fillMaxSize().background(tokens.background)) {
                            if (useSpread) {
                                TwoPageSpread(
                                    left = {
                                        HabitsScreen(
                                            month = month,
                                            onMonthChange = { month = it },
                                            compact = true,
                                            container = container,
                                            modifier = Modifier.fillMaxSize(),
                                            onOpenCalendar = ::openCalendar,
                                        )
                                    },
                                    right = {
                                        Column(Modifier.fillMaxSize()) {
                                            EvoSegmentedControl(
                                                options = listOf("Plan", "Insights"),
                                                selectedIndex = spreadRightTab,
                                                onSelect = { spreadRightTab = it },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            )
                                            Box(Modifier.weight(1f)) {
                                                if (spreadRightTab == 0) {
                                                    PlannerDestination(
                                                        container = container,
                                                        date = date,
                                                        onDateChange = { date = it },
                                                        compact = true,
                                                    )
                                                } else {
                                                    StatsDestination(
                                                        container = container,
                                                        settings = settings,
                                                        week = week,
                                                        onWeekChange = { year, weekNumber ->
                                                            week = year to weekNumber
                                                        },
                                                        month = month,
                                                        onMonthChange = { month = it },
                                                        onOpenCalendar = ::openCalendar,
                                                        initialPeriod = initialStatsPeriod,
                                                    )
                                            }
                                        }
                                    }
                                },
                            )
                        } else {
                            when (destination) {
                                0 -> HomeScreen(
                                    container = container,
                                    settings = settings,
                                    uiSettings = visual,
                                    initialDebriefOpen = initialDebriefOpen,
                                    onUpdateUiSettings = { transform ->
                                        scope.launch { container.uiSettings.update(transform) }
                                    },
                                    onOpenReview = { tab = 3 },
                                    onOpenToday = { tab = 2 },
                                    modifier = Modifier.fillMaxSize(),
                                    onOpenHabits = { tab = 1 },
                                )
                                1 -> HabitsScreen(
                                    month = month,
                                    onMonthChange = { month = it },
                                    container = container,
                                    modifier = Modifier.fillMaxSize(),
                                    onOpenCalendar = ::openCalendar,
                                )
                                2 -> PlannerDestination(
                                    container = container,
                                    date = date,
                                    onDateChange = { date = it },
                                )
                                else -> StatsDestination(
                                    container = container,
                                    settings = settings,
                                    week = week,
                                    onWeekChange = { year, weekNumber -> week = year to weekNumber },
                                    month = month,
                                    onMonthChange = { month = it },
                                    onOpenCalendar = ::openCalendar,
                                    initialPeriod = initialStatsPeriod,
                                )
                            }
                        }
                    }
                }
                    if (rememberReducedMotion()) {
                        screenContent(tab)
                    } else {
                        Crossfade(
                            targetState = tab,
                            animationSpec = tween(EvoTokens.TabCrossfadeMillis),
                            label = "main-tab",
                        ) { destination ->
                            screenContent(destination)
                        }
                    }
                }
            }
        }
        // Drawn after the Scaffold so the capsule sits above page content.
        if (showBottomNav) {
            EvoBottomNavigation(
                destinations = destinations,
                // While Settings is open no tab is selected: Settings is reached from the
                // top bar gear, never from a tab.
                selected = if (customizeOpen) null else tab,
                onSelect = { destination ->
                    customizeOpen = false
                    calendarOpen = false
                    settingsPage = SettingsPage.ROOT.ordinal
                    tab = destination
                    com.executing.app.ui.components.EvoGeometry.flag("root-state", "selected$destination", true)
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun PlannerDestination(
    container: AppContainer,
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    compact: Boolean = false,
) {
    TodayScreen(
        date = date,
        onDateChange = onDateChange,
        compact = compact,
        container = container,
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * The Insights tab: one period selector, the date navigator for that period, and a single
 * scrollable view. There is no section row - habit management lives in the Habits tab, and
 * Settings lives behind the top bar gear.
 */
@Composable
private fun StatsDestination(
    container: AppContainer,
    settings: Settings,
    week: Pair<Int, Int>,
    onWeekChange: (Int, Int) -> Unit,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onOpenCalendar: () -> Unit,
    initialPeriod: Int = 0,
) {
    var period by rememberSaveable(initialPeriod) { mutableStateOf(initialPeriod.coerceIn(0, 2)) }
    val weekStart = DateLedger.startOfIsoWeek(week.first, week.second)
    Column(Modifier.fillMaxSize()) {
        // The only selector on this screen: the period. Everything below it is one scroll.
        Box(
            Modifier
                .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
                .evoGeometry("stats-top"),
        ) {
            EvoSegmentedControl(
                options = listOf("Week", "Month", "Year"),
                selectedIndex = period,
                onSelect = { period = it },
                modifier = Modifier.evoGeometry("stats-period"),
                geometryPrefix = "stats-period-option",
            )
        }
        Box(Modifier.padding(horizontal = EvoTokens.ScreenPadding)) {
            when (period) {
                0 -> EvoWeekNavigator(
                    weekStart = weekStart,
                    onWeekStartChange = { target ->
                        val iso = DateLedger.isoWeek(target)
                        onWeekChange(iso.first, iso.second)
                    },
                    today = LocalDate.now(),
                )
                1 -> EvoMonthNavigator(month = month, onMonthChange = onMonthChange, onOpenCalendar = onOpenCalendar)
                else -> EvoYearNavigator(month = month, onMonthChange = onMonthChange)
            }
        }
        Spacer(Modifier.height(EvoTokens.Space8))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8),
        ) {
            when (period) {
                0 -> ReviewScreen(
                    isoYear = week.first,
                    isoWeek = week.second,
                    onWeekChange = onWeekChange,
                    month = month,
                    onMonthChange = onMonthChange,
                    settings = settings,
                    container = container,
                    statsPage = 0,
                    embedded = true,
                )
                else -> StatsPeriodOverview(
                    period = period,
                    container = container,
                    month = month,
                    onMonthChange = onMonthChange,
                    onOpenCalendar = onOpenCalendar,
                    embedded = true,
                )
            }
            Spacer(Modifier.height(EvoTokens.Space12))
            TrackersScreen(
                month = month,
                onMonthChange = onMonthChange,
                container = container,
                onOpenCalendar = onOpenCalendar,
                embedded = true,
            )
            Spacer(Modifier.height(EvoTokens.Space12))
            ReviewScreen(
                isoYear = week.first,
                isoWeek = week.second,
                onWeekChange = onWeekChange,
                month = month,
                onMonthChange = onMonthChange,
                settings = settings,
                container = container,
                statsPage = 4,
                initialGoalScope = if (period == 2) {
                    com.executing.app.core.GoalScope.YEARLY
                } else {
                    com.executing.app.core.GoalScope.MONTHLY
                },
                embedded = true,
            )
            if (period == 0) {
                Spacer(Modifier.height(EvoTokens.Space12))
                ReviewScreen(
                    isoYear = week.first,
                    isoWeek = week.second,
                    onWeekChange = onWeekChange,
                    month = month,
                    onMonthChange = onMonthChange,
                    settings = settings,
                    container = container,
                    statsPage = 5,
                    embedded = true,
                )
            }
            Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("stats-end"))
        }
    }
}

/**
 * The dock-style capsule: an opaque, hairlined pill inset from both screen edges, with a
 * sliding highlight pill under the selected tab. A tap selects; a horizontal drag previews
 * the target and commits once, on release.
 */
@Composable
private fun EvoBottomNavigation(
    destinations: List<EvoDestination>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val count = destinations.size.coerceAtLeast(1)
    val safeSelected = selected?.coerceIn(0, count - 1)
    var trackWidthPx by remember { mutableStateOf(0) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    val target = dragPosition ?: safeSelected?.toFloat() ?: 0f
    val animatedPosition by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reducedMotion || dragPosition != null) {
            snap()
        } else {
            spring(dampingRatio = 0.72f, stiffness = 420f)
        },
        label = "navigation-slider",
    )
    val sliderPosition = (dragPosition ?: animatedPosition).coerceIn(0f, (count - 1).toFloat())
    // With no selected tab (Settings is open) the highlight steps aside until a tab returns.
    val showIndicator = safeSelected != null || dragPosition != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(EvoTokens.BottomNavHeight)
                .clip(CircleShape)
                .background(tokens.cardElevated, CircleShape)
                .border(1.dp, tokens.hairline, CircleShape)
                .evoGeometry("evo-bottom-nav")
                .onSizeChanged { trackWidthPx = it.width }
                .semantics { contentDescription = "Primary navigation" },
        ) {
            val tabWidth = maxWidth / count
            // The indicator is positioned from the same fractional value used
            // for drag release. It therefore cannot stick to a prior tab.
            if (showIndicator) {
                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                x = (sliderPosition * tabWidth.toPx()).roundToInt(),
                                y = 0,
                            )
                        }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(5.dp)
                        .background(tokens.surface, CircleShape)
                        .border(1.dp, tokens.accentText, CircleShape)
                        .evoGeometry("evo-nav-indicator"),
                )
            }
            Row(
                Modifier
                    .fillMaxSize()
                    .pointerInput(count) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (trackWidthPx > 0) {
                                    dragPosition = navigationPositionForX(
                                        x = offset.x,
                                        tabWidthPx = trackWidthPx / count.toFloat(),
                                        count = count,
                                    )
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (trackWidthPx > 0) {
                                    change.consume()
                                    val tabWidthPx = trackWidthPx / count.toFloat()
                                    dragPosition = ((dragPosition ?: safeSelected?.toFloat() ?: 0f) +
                                        dragAmount / tabWidthPx).coerceIn(0f, (count - 1).toFloat())
                                }
                            },
                            onDragEnd = {
                                val targetIndex = navigationTargetForPosition(
                                    dragPosition ?: safeSelected?.toFloat() ?: 0f,
                                    count,
                                )
                                dragPosition = null
                                onSelect(targetIndex)
                            },
                            onDragCancel = { dragPosition = null },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val highlighted = if (dragPosition != null) {
                    navigationTargetForPosition(sliderPosition, count)
                } else {
                    safeSelected
                }
                destinations.forEachIndexed { index, destination ->
                    val active = index == safeSelected
                    val lit = index == highlighted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = EvoTokens.TouchTarget)
                            .clip(CircleShape)
                            .selectable(
                                selected = active,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .evoGeometry("evo-nav-$index")
                            .semantics { contentDescription = destination.label },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            destination.icon,
                            contentDescription = null,
                            tint = if (lit) tokens.accentText else tokens.textSecondary,
                            modifier = Modifier.size(23.dp),
                        )
                        Text(
                            destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lit) tokens.accentText else tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                com.executing.app.ui.components.EvoGeometry.flag(
                                    "evo-nav-$index",
                                    "truncated",
                                    result.hasVisualOverflow,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Convert a horizontal touch position to a fractional tab position (tab centres). */
internal fun navigationPositionForX(
    x: Float,
    tabWidthPx: Float,
    count: Int,
): Float {
    if (count <= 1 || tabWidthPx <= 0f) return 0f
    return (x / tabWidthPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
}

/** Snap a dragged slider to the nearest real destination. */
internal fun navigationTargetForPosition(position: Float, count: Int): Int {
    if (count <= 0) return 0
    return position.roundToInt().coerceIn(0, count - 1)
}

@Composable
fun TwoPageSpread(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(tokens.radii.medium)
    Row(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .background(tokens.card, shape)
                .border(1.dp, tokens.hairline, shape),
        ) { left() }
        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(tokens.hairline),
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .background(tokens.card, shape)
                .border(1.dp, tokens.hairline, shape),
        ) { right() }
    }
}
