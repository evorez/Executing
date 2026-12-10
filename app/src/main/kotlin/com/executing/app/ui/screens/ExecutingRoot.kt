package com.executing.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.core.DateLedger
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.glass.AmbientBackground
import com.executing.app.ui.glass.GlassBackdropHost
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.pressScale
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private data class LedgerTab(val label: String, val icon: ImageVector)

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
    var tab by rememberSaveable(initialTab) { mutableStateOf(initialTab.coerceIn(0, 4)) }
    var customizeOpen by rememberSaveable { mutableStateOf(false) }
    var spreadRightTab by rememberSaveable { mutableStateOf(0) }
    var quickAddOpen by rememberSaveable { mutableStateOf(false) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var week by remember { mutableStateOf(DateLedger.isoWeek(LocalDate.now())) }
    val useSpread = isWide && settings.spreadMode && tab in 0..2 && !customizeOpen
    val scrollOffset = remember { mutableFloatStateOf(0f) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val collapsed by remember { derivedStateOf { scrollOffset.floatValue > 30f } }
    val tabs = remember {
        listOf(
            LedgerTab("Today", LucideIcons.CalendarDays),
            LedgerTab("Habits", LucideIcons.ListChecks),
            LedgerTab("Trackers", LucideIcons.ChartSpline),
            LedgerTab("Review", LucideIcons.NotebookTabs),
            LedgerTab("Home", LucideIcons.House),
        )
    }

    LaunchedEffect(tab, customizeOpen) {
        scrollOffset.floatValue = 0f
        if (customizeOpen) quickAddOpen = false
        if (tab == 0) spreadRightTab = 0
        if (tab == 2) spreadRightTab = 1
    }
    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                scrollOffset.floatValue = (scrollOffset.floatValue - available.y).coerceIn(0f, 120f)
                return Offset.Zero
            }
        }
    }

    GlassBackdropHost(
        captureEnabled = quality == GlassQuality.FULL,
        modifier = modifier,
        content = {
        AmbientBackground(glowEnabled = visual.ambientBackground)
        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(nestedScroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 80.dp, bottom = 156.dp),
        ) {
            when {
                customizeOpen -> CustomizeScreen(
                    settings = visual,
                    effectiveGlassQuality = quality,
                    onUpdate = { transform ->
                        scope.launch { container.uiSettings.update(transform) }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                useSpread -> TwoPageSpread(
                    left = {
                        HabitsScreen(
                            month = month,
                            onMonthChange = { month = it },
                            compact = true,
                            container = container,
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                    right = {
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                FilterChip(
                                    selected = spreadRightTab == 0,
                                    onClick = { spreadRightTab = 0 },
                                    label = { Text("Today page") },
                                    modifier = Modifier.weight(1f),
                                )
                                FilterChip(
                                    selected = spreadRightTab == 1,
                                    onClick = { spreadRightTab = 1 },
                                    label = { Text("Trackers page") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.weight(1f)) {
                                if (spreadRightTab == 0) {
                                    TodayScreen(
                                        date = date,
                                        onDateChange = { date = it },
                                        compact = true,
                                        container = container,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    TrackersScreen(
                                        month = month,
                                        onMonthChange = { month = it },
                                        compact = true,
                                        container = container,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    },
                )
                else -> when (tab) {
                    0 -> TodayScreen(
                        date = date,
                        onDateChange = { date = it },
                        container = container,
                        modifier = Modifier.fillMaxSize(),
                    )
                    1 -> HabitsScreen(
                        month = month,
                        onMonthChange = { month = it },
                        container = container,
                        modifier = Modifier.fillMaxSize(),
                    )
                    2 -> TrackersScreen(
                        month = month,
                        onMonthChange = { month = it },
                        container = container,
                        modifier = Modifier.fillMaxSize(),
                    )
                    3 -> ReviewScreen(
                        isoYear = week.first,
                        isoWeek = week.second,
                        onWeekChange = { year, weekNumber -> week = year to weekNumber },
                        month = month,
                        onMonthChange = { month = it },
                        settings = settings,
                        onExport = onExport,
                        onImport = onImport,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        container = container,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> HomeScreen(
                        container = container,
                        settings = settings,
                        uiSettings = visual,
                        onUpdateUiSettings = { transform ->
                            scope.launch { container.uiSettings.update(transform) }
                        },
                        onOpenReview = { tab = 3 },
                        onOpenToday = { tab = 0 },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        },
        floating = {
        GlassHeader(
            title = if (customizeOpen) "CUSTOMIZE" else "EXECUTING",
            subtitle = if (customizeOpen) "Appearance & glass" else tabs[tab].label,
            collapsed = collapsed,
            customizeOpen = customizeOpen,
            onToggleCustomize = { customizeOpen = !customizeOpen },
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(176.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, LocalExecutingTokens.current.background),
                    ),
                ),
        )
        if (!customizeOpen && !keyboardVisible) {
            GlassBottomNavigation(
                tabs = tabs,
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            QuickAddFab(
                onClick = { quickAddOpen = true },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
        if (quickAddOpen) {
            QuickAddSheet(
                container = container,
                date = date,
                onDismiss = { quickAddOpen = false },
            )
        }
        },
    )
}

@Composable
private fun GlassHeader(
    title: String,
    subtitle: String,
    collapsed: Boolean,
    customizeOpen: Boolean,
    onToggleCustomize: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(tokens.radii.large)
    val base = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
    Box(
        modifier = base
            .height(if (collapsed || customizeOpen) 56.dp else 68.dp)
            .then(
                if (collapsed || customizeOpen) {
                    Modifier.l3Glass(shape, lens = false)
                } else {
                    Modifier.l1Glass(shape)
                }
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontFamily = LocalDisplayFontFamily.current,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (title == "EXECUTING") 2.4.sp else 1.2.sp,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        val scale = if (collapsed) 0.94f else 1f
                        scaleX = scale
                        scaleY = scale
                    },
                )
                if (!collapsed && !customizeOpen) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onToggleCustomize,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    if (customizeOpen) LucideIcons.Check else LucideIcons.SlidersHorizontal,
                    contentDescription = if (customizeOpen) "Close Customize" else "Open Customize",
                    tint = if (customizeOpen) tokens.accent else tokens.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun GlassBottomNavigation(
    tabs: List<LedgerTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val compactLabels = LocalDensity.current.fontScale > 1.25f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .height(64.dp)
                .l3Glass(CircleShape)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = index == selected
                if (active) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        tokens.accent.copy(alpha = 0.30f),
                                        tokens.accent.copy(alpha = 0.12f),
                                    ),
                                ),
                                CircleShape,
                            )
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.16f * tokens.glass.rimBrightness),
                                        Color.Transparent,
                                    ),
                                ),
                                CircleShape,
                            )
                            .border(1.dp, tokens.accent.copy(alpha = 0.30f), CircleShape)
                            .selectable(
                                selected = true,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .semantics { contentDescription = tab.label },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!compactLabels) {
                            Icon(
                                tab.icon,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(
                                selected = false,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .semantics { contentDescription = tab.label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = null,
                            tint = tokens.textMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 20.dp, bottom = 92.dp)
            .size(56.dp)
            .l3Glass(CircleShape, lens = false)
            .pressScale()
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Quick add" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            LucideIcons.Plus,
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun TwoPageSpread(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Row(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .l1Glass(RoundedCornerShape(tokens.radii.medium)),
        ) { left() }
        Box(
            Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(tokens.hairline.copy(alpha = 0.7f)),
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .l1Glass(RoundedCornerShape(tokens.radii.medium)),
        ) { right() }
    }
}
