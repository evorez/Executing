@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.ScriptFont
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ExecutingRoot(
    container: AppContainer,
    settings: Settings,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp > 720
    var tab by rememberSaveable { mutableStateOf(0) }
    var spreadRightTab by rememberSaveable { mutableStateOf(0) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var week by remember { mutableStateOf(DateLedger.isoWeek(LocalDate.now())) }
    val useSpread = isWide && settings.spreadMode && tab != 3
    LaunchedEffect(tab) {
        if (tab == 0) spreadRightTab = 0
        if (tab == 2) spreadRightTab = 1
    }
    val tabs = listOf(
        "Today" to Icons.Default.Today,
        "Habits" to Icons.Default.Checklist,
        "Trackers" to Icons.Default.ShowChart,
        "Review" to Icons.Default.RateReview,
    )
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("EXECUTING", fontFamily = ScriptFont, style = MaterialTheme.typography.displaySmall) },
                actions = {
                    if (isWide) {
                        SmallAction(
                            if (settings.spreadMode) "2-page spread: ON" else "2-page spread: OFF",
                            { scope.launch { container.settings.setSpreadMode(!settings.spreadMode) } },
                            tone = if (settings.spreadMode) PillTone.MINT else PillTone.LAVENDER,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tabInfo ->
                    val label = tabInfo.first
                    val icon = tabInfo.second
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (useSpread) {
                TwoPageSpread(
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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
            } else {
                when (tab) {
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
                    else -> ReviewScreen(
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
                }
            }
        }
    }
}

@Composable
private fun TwoPageSpread(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    val palette = LocalLedgerPalette.current
    Row(Modifier.fillMaxSize().background(palette.background)) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .border(1.dp, palette.spine, RoundedCornerShape(6.dp))
                .background(palette.surface, RoundedCornerShape(6.dp)),
        ) { left() }
        Box(Modifier.width(2.dp).fillMaxHeight().background(palette.spine.copy(alpha = 0.7f)))
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp)
                .border(1.dp, palette.spine, RoundedCornerShape(6.dp))
                .background(palette.surface, RoundedCornerShape(6.dp)),
        ) { right() }
    }
}
