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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.unit.div
import com.executing.app.core.DateLedger
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.components.EvoBrandTopBar
import com.executing.app.ui.components.EvoCalendarTopBar
import com.executing.app.ui.components.EvoSettingsTopBar
import com.executing.app.ui.components.EvoChipRow
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.EvoSegmentedControl
import com.executing.app.ui.glass.GlassBackdropHost
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private data class EvoDestination(val label: String, val icon: ImageVector)

@Composable
fun ExecutingRoot(
    container: AppContainer,
    settings: Settings,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    uiSettings: UiSettings? = null,
    effectiveGlassQuality: String? = null,
    initialTab: Int = 0,
    initialStatsSection: Int = 0,
    initialCalendarOpen: Boolean = false,
    initialCustomizeOpen: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp > 720
    val visual = uiSettings ?: UiSettings()
    val quality = effectiveGlassQuality ?: when {
        !visual.glassEnabled || !visual.glassEffectsEnabled -> GlassQuality.OFF
        visual.glassQuality == GlassQuality.AUTO && visual.autoQualityMeasured -> visual.autoResolvedQuality
        visual.glassQuality == GlassQuality.AUTO -> GlassQuality.FULL
        else -> visual.glassQuality
    }
    var tab by rememberSaveable(initialTab) { mutableStateOf(initialTab.coerceIn(0, 3)) }
    var customizeOpen by rememberSaveable(initialCustomizeOpen) { mutableStateOf(initialCustomizeOpen) }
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
            EvoDestination("Home", LucideIcons.House),
            EvoDestination("Habits", LucideIcons.ListChecks),
            EvoDestination("Planner", LucideIcons.CalendarDays),
            EvoDestination("Stats", LucideIcons.ChartNoAxesColumnIncreasing),
        )
    }
    val tokens = LocalExecutingTokens.current
    // The floating capsule is permanent chrome: it does not disappear or dock
    // when Settings/Calendar opens, and its composition survives Back to Home.
    val showBottomNav = !keyboardVisible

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
        tab = 0
    }

    // Any non-Home destination returns Home first. Only Home delegates Back to
    // the activity, so a single Back press can never skip the home ledger.
    BackHandler(enabled = customizeOpen || calendarOpen || tab != 0) {
        goHome()
    }

    GlassBackdropHost(
        captureEnabled = tokens.glass.realBlur,
        modifier = modifier,
        content = {
        // The activity/root already supplies the full window constraints. Keep
        // the caller's modifier without forcing an extra fill pass here.
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = tokens.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                when {
                    customizeOpen -> EvoSettingsTopBar(onBack = ::goHome)
                    calendarOpen -> EvoCalendarTopBar(
                        onBack = ::goHome,
                        onSettings = {
                            calendarOpen = false
                            customizeOpen = true
                        },
                        settingsOpen = false,
                    )
                    else -> EvoBrandTopBar(
                        onSettings = { customizeOpen = true },
                        settingsOpen = false,
                    )
                }
            },
            bottomBar = {
                // Reserve the floating capsule's footprint without painting a
                // docked background. This also keeps the pill visible/stable
                // while navigating to and from Settings.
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
                                            options = listOf("Planner", "Stats"),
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
                                                    onExport = onExport,
                                                    onImport = onImport,
                                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                                    onOpenCalendar = ::openCalendar,
                                                    initialSection = initialStatsSection,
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
                                    onExport = onExport,
                                    onImport = onImport,
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    onOpenCalendar = ::openCalendar,
                                    initialSection = initialStatsSection,
                                )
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
        },
        floating = {
            if (showBottomNav) {
                EvoBottomNavigation(
                    destinations = destinations,
                    selected = tab,
                    onSelect = { destination ->
                        customizeOpen = false
                        calendarOpen = false
                        tab = destination
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        },
    )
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

@Composable
private fun StatsDestination(
    container: AppContainer,
    settings: Settings,
    week: Pair<Int, Int>,
    onWeekChange: (Int, Int) -> Unit,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenCalendar: () -> Unit,
    initialSection: Int = 0,
) {
    var period by rememberSaveable { mutableStateOf(0) }
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection.coerceIn(0, 5)) }
    Column(Modifier.fillMaxSize()) {
        EvoSegmentedControl(
            options = listOf("Week", "Month", "Year"),
            selectedIndex = period,
            onSelect = { period = it },
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .evoGeometry("stats-period"),
            geometryPrefix = "stats-period-option",
        )
        EvoChipRow(
            options = listOf("Overview", "Habits", "Mood", "Body", "Goals", "Review"),
            selectedIndex = section,
            onSelect = { section = it },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .evoGeometry("stats-top"),
            geometryPrefix = "stats-section",
        )
        Spacer(Modifier.height(EvoTokens.Space8))
        Box(Modifier.weight(1f)) {
            when (section) {
                0 -> if (period == 0) {
                    ReviewScreen(
                        isoYear = week.first,
                        isoWeek = week.second,
                        onWeekChange = onWeekChange,
                        month = month,
                        onMonthChange = onMonthChange,
                        settings = settings,
                        onExport = onExport,
                        onImport = onImport,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        container = container,
                        modifier = Modifier.fillMaxSize(),
                        onOpenCalendar = onOpenCalendar,
                        statsPage = 0,
                    )
                } else {
                    StatsPeriodOverview(
                        period = period,
                        container = container,
                        month = month,
                        onMonthChange = onMonthChange,
                        onOpenCalendar = onOpenCalendar,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                1 -> HabitsScreen(
                    month = month,
                    onMonthChange = onMonthChange,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
                )
                2 -> TrackersScreen(
                    month = month,
                    onMonthChange = onMonthChange,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
                    visibleSection = 2,
                )
                3 -> TrackersScreen(
                    month = month,
                    onMonthChange = onMonthChange,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
                    visibleSection = 3,
                )
                4 -> ReviewScreen(
                    isoYear = week.first,
                    isoWeek = week.second,
                    onWeekChange = onWeekChange,
                    month = month,
                    onMonthChange = onMonthChange,
                    settings = settings,
                    onExport = onExport,
                    onImport = onImport,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
                    statsPage = 4,
                    initialGoalScope = if (period == 2) {
                        com.executing.app.core.GoalScope.YEARLY
                    } else {
                        com.executing.app.core.GoalScope.MONTHLY
                    },
                )
                else -> ReviewScreen(
                    isoYear = week.first,
                    isoWeek = week.second,
                    onWeekChange = onWeekChange,
                    month = month,
                    onMonthChange = onMonthChange,
                    settings = settings,
                    onExport = onExport,
                    onImport = onImport,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
                    statsPage = 5,
                )
            }
        }
    }
}

@Composable
private fun EvoBottomNavigation(
    destinations: List<EvoDestination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val count = destinations.size.coerceAtLeast(1)
    val safeSelected = selected.coerceIn(0, count - 1)
    var trackWidthPx by remember { mutableStateOf(0) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    val target = dragPosition ?: safeSelected.toFloat()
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
                .l3Glass(CircleShape, lens = false)
                .evoGeometry("evo-bottom-nav")
                .onSizeChanged { trackWidthPx = it.width }
                .semantics { contentDescription = "Primary navigation" },
        ) {
            val tabWidth = maxWidth / count
            // The indicator is positioned from the same fractional value used
            // for drag release. It therefore cannot stick to a prior tab.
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
                    .background(tokens.accent.copy(alpha = 0.20f), CircleShape)
                    .border(1.dp, tokens.accentText.copy(alpha = 0.82f), CircleShape)
                    .evoGeometry("evo-nav-indicator"),
            )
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
                                    dragPosition = ((dragPosition ?: safeSelected.toFloat()) +
                                        dragAmount / tabWidthPx).coerceIn(0f, (count - 1).toFloat())
                                }
                            },
                            onDragEnd = {
                                val targetIndex = navigationTargetForPosition(
                                    dragPosition ?: safeSelected.toFloat(),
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
