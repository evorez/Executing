package com.executing.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.components.EvoBrandTopBar
import com.executing.app.ui.components.EvoCalendarTopBar
import com.executing.app.ui.components.EvoChromeInsets
import com.executing.app.ui.components.LocalEvoChromeInsets
import com.executing.app.ui.components.EvoSegmentedControl
import com.executing.app.ui.glass.AmbientBackground
import com.executing.app.ui.glass.GlassBackdropHost
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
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
    var headerScrollPx by remember { mutableStateOf(0f) }
    val headerConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                headerScrollPx = (headerScrollPx - available.y).coerceIn(0f, 160f)
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(tab, customizeOpen, calendarOpen) { headerScrollPx = 0f }
    val headerScrolled = headerScrollPx > 6f
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(tab, customizeOpen) {
        if (customizeOpen) return@LaunchedEffect
        when (tab) {
            2 -> spreadRightTab = 0
            3 -> spreadRightTab = 1
        }
    }
    val showBottomNav = !customizeOpen && !calendarOpen && !keyboardVisible

    androidx.compose.runtime.CompositionLocalProvider(
        LocalEvoChromeInsets provides EvoChromeInsets(
            // Header top is 4dp below the status bar and 56dp tall. Reserve the
            // complete band plus a calm gap so the greeting never sits under EXECUTING.
            top = statusTop + 72.dp,
            bottom = navigationBottom + 96.dp,
        ),
    ) {
        GlassBackdropHost(
            captureEnabled = quality == GlassQuality.FULL,
            modifier = modifier,
            content = {
                Box(Modifier.fillMaxSize()) {
                    AmbientBackground(glowEnabled = visual.ambientBackground)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .nestedScroll(headerConnection),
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
                    }
                    }
                    if (showBottomNav) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(navigationBottom + 140.dp)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to Color.Transparent,
                                            0.42f to tokens.background.copy(alpha = 0.14f),
                                            0.78f to tokens.background.copy(alpha = 0.52f),
                                            1f to tokens.background.copy(alpha = 0.82f),
                                        ),
                                    ),
                                ),
                        )
                    }
                }
                },
            floating = {
                val barModifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(top = 4.dp)
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                ) {
                    if (calendarOpen) {
                        EvoCalendarTopBar(
                            onBack = { calendarOpen = false },
                            onSettings = {
                                calendarOpen = false
                                customizeOpen = true
                            },
                            settingsOpen = customizeOpen,
                            scrolled = headerScrolled,
                            modifier = barModifier,
                        )
                    } else {
                        EvoBrandTopBar(
                            onSettings = { customizeOpen = !customizeOpen },
                            settingsOpen = customizeOpen,
                            scrolled = headerScrolled,
                            modifier = barModifier,
                        )
                    }
                }
                if (showBottomNav) {
                    Box(Modifier.align(Alignment.BottomCenter)) {
                        EvoBottomNavigation(
                            destinations = destinations,
                            selected = tab,
                            onSelect = { tab = it },
                        )
                    }
                }
            },
        )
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
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection.coerceIn(0, 1)) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = LocalEvoChromeInsets.current.top),
    ) {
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
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val count = destinations.size.coerceAtLeast(1)
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selected)
    val sliderPosition = remember { Animatable(selected.toFloat()) }
    var settleTarget by remember { mutableStateOf(selected) }
    var dragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableStateOf(0) }

    LaunchedEffect(selected) { settleTarget = selected }
    LaunchedEffect(settleTarget, dragging, reducedMotion) {
        if (!dragging) {
            if (reducedMotion) {
                sliderPosition.snapTo(settleTarget.toFloat())
            } else {
                // A soft spring gives the thumb a jelly-like settle without moving the
                // touch targets themselves.
                sliderPosition.animateTo(
                    targetValue = settleTarget.toFloat(),
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                )
            }
        }
    }

    val motion = when {
        reducedMotion -> 0f
        dragging -> 0.65f
        else -> (abs(sliderPosition.velocity) / 7f).coerceIn(0f, 1f)
    }
    val bend by animateFloatAsState(
        targetValue = motion,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "nav-thumb-bend",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // The dock is fully transparent; only the floating pill is painted.
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(64.dp)
                .l3Glass(CircleShape, lens = false)
                .onSizeChanged { trackWidthPx = it.width },
        ) {
            val tabWidth = maxWidth / count
            // P1 keeps the thumb as a quiet neutral lens seat. P2 adds the real
            // displacement lens here; red stays on the active icon and label.
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (sliderPosition.value * tabWidth.toPx()).roundToInt(),
                            y = 0,
                        )
                    }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val amount = bend.coerceIn(0f, 1f)
                        scaleX = 1f + 0.20f * amount
                        scaleY = 1f - 0.10f * amount
                        rotationZ = (sliderPosition.velocity / 10f).coerceIn(-1f, 1f) * 2.5f
                        shadowElevation = 10.dp.toPx()
                        shape = CircleShape
                        ambientShadowColor = Color.Black.copy(alpha = 0.34f)
                        spotShadowColor = Color.Black.copy(alpha = 0.34f)
                    }
                    .padding(5.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.52f),
                                Color.White.copy(alpha = if (tokens.isDark) 0.035f else 0.22f),
                            ),
                        ),
                        CircleShape,
                    )
                    .border(
                        1.dp,
                        (if (tokens.isDark) Color.White else Color.Black).copy(alpha = 0.13f),
                        CircleShape,
                    ),
            )
            Row(
                Modifier
                    .fillMaxSize()
                    .pointerInput(count) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (trackWidthPx > 0) {
                                    dragging = true
                                    val start = navigationPositionForX(
                                        x = offset.x,
                                        tabWidthPx = trackWidthPx / count.toFloat(),
                                        count = count,
                                    )
                                    scope.launch { sliderPosition.snapTo(start) }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (trackWidthPx > 0) {
                                    change.consume()
                                    val tabWidthPx = trackWidthPx / count.toFloat()
                                    val next = (sliderPosition.value + dragAmount / tabWidthPx)
                                        .coerceIn(0f, (count - 1).toFloat())
                                    scope.launch { sliderPosition.snapTo(next) }
                                }
                            },
                            onDragEnd = {
                                val targetIndex = navigationTargetForPosition(
                                    sliderPosition.value,
                                    count,
                                )
                                settleTarget = targetIndex
                                dragging = false
                                onSelect(targetIndex)
                            },
                            onDragCancel = {
                                settleTarget = currentSelected
                                dragging = false
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val highlighted = if (dragging) {
                    navigationTargetForPosition(sliderPosition.value, count)
                } else {
                    selected
                }
                destinations.forEachIndexed { index, destination ->
                    val active = index == selected
                    val lit = index == highlighted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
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
                            tint = if (lit) tokens.accentText else tokens.textSecondary,
                            modifier = Modifier.size(23.dp),
                        )
                        Text(
                            destination.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (lit) tokens.accentText else tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
