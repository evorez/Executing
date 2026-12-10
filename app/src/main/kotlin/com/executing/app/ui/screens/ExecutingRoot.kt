package com.executing.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.components.EvoBrandTopBar
import com.executing.app.ui.components.EvoCalendarTopBar
import com.executing.app.ui.components.EvoSegmentedControl
import com.executing.app.ui.glass.AmbientBackground
import com.executing.app.ui.glass.GlassBackdropHost
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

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
) {
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp > 720
    val visual = uiSettings ?: UiSettings()
    val quality = effectiveGlassQuality ?: when {
        visual.glassQuality == GlassQuality.AUTO && visual.autoQualityMeasured -> visual.autoResolvedQuality
        visual.glassQuality == GlassQuality.AUTO -> GlassQuality.FULL
        else -> visual.glassQuality
    }
    var tab by rememberSaveable(initialTab) { mutableStateOf(initialTab.coerceIn(0, 3)) }
    var customizeOpen by rememberSaveable { mutableStateOf(false) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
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
    val evorezDark = visual.theme == UiTheme.EVOREZ_DARK ||
        (visual.theme == UiTheme.AUTO && tokens.isDark)

    LaunchedEffect(tab, customizeOpen) {
        if (customizeOpen) return@LaunchedEffect
        when (tab) {
            2 -> spreadRightTab = 0
            3 -> spreadRightTab = 1
        }
    }

    GlassBackdropHost(
        captureEnabled = !evorezDark && quality == GlassQuality.FULL,
        modifier = modifier,
        content = {
            AmbientBackground(glowEnabled = visual.ambientBackground)
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    val barModifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp)
                    if (calendarOpen) {
                        EvoCalendarTopBar(
                            onBack = { calendarOpen = false },
                            modifier = barModifier,
                        )
                    } else {
                        EvoBrandTopBar(
                            onSettings = { customizeOpen = !customizeOpen },
                            settingsOpen = customizeOpen,
                            modifier = barModifier,
                        )
                    }
                },
                bottomBar = {
                    if (!customizeOpen && !calendarOpen && !keyboardVisible) {
                        EvoBottomNavigation(
                            destinations = destinations,
                            selected = tab,
                            onSelect = { tab = it },
                            evorezDark = evorezDark,
                        )
                    }
                },
            ) { padding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (customizeOpen) {
                        CustomizeScreen(
                            settings = visual,
                            effectiveGlassQuality = quality,
                            onUpdate = { transform ->
                                scope.launch { container.uiSettings.update(transform) }
                            },
                            modifier = Modifier.fillMaxSize(),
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
                        Crossfade(
                            targetState = tab,
                            animationSpec = tween(if (rememberReducedMotion()) 0 else EvoTokens.TabCrossfadeMillis),
                            label = "main-tab",
                        ) { destination ->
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
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        floating = {},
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
) {
    var section by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        EvoSegmentedControl(
            options = listOf("Review", "Trackers"),
            selectedIndex = section,
            onSelect = { section = it },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Box(Modifier.weight(1f)) {
            if (section == 0) {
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
                )
            } else {
                TrackersScreen(
                    month = month,
                    onMonthChange = onMonthChange,
                    container = container,
                    modifier = Modifier.fillMaxSize(),
                    onOpenCalendar = onOpenCalendar,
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
    evorezDark: Boolean,
) {
    val tokens = LocalExecutingTokens.current
    val barColor = if (evorezDark) EvoTokens.NavBar else tokens.surface
    Column(
        Modifier
            .fillMaxWidth()
            .background(barColor)
            .navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        destinations.forEachIndexed { index, destination ->
            val active = index == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .semantics { contentDescription = destination.label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    destination.icon,
                    contentDescription = null,
                    tint = if (active) tokens.accentText else tokens.textSecondary,
                    modifier = Modifier.size(23.dp),
                )
                Text(
                    destination.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) tokens.accentText else tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        }
    }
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
