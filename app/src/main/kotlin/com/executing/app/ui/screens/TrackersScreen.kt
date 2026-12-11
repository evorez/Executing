@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.executing.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.MoodLabelSet
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.GridHairlines
import com.executing.app.ui.components.InfoTooltip
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.Chip
import com.executing.app.ui.components.EvoButton
import com.executing.app.ui.components.EvoMonthNavigator
import com.executing.app.ui.components.EvoSectionCard
import com.executing.app.ui.components.EvoEmptyTrend
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.StatTile
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.components.WaterDroplet
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.theme.LedgerPalette
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun TrackersScreen(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit = {},
    /** -1 = all; 2 = Mood, 3 = Body (sleep + water). */
    visibleSection: Int = -1,
    /**
     * True when these sections live inside the Insights scroll view: the caller owns the month
     * navigator, the padding and the scrolling.
     */
    embedded: Boolean = false,
) {
    val dao = container.database.dao()
    val tokens = LocalExecutingTokens.current
    val settingsState = container.settings.settings.collectAsLoadState()
    val bounds = DateLedger.monthBounds(month)
    val notesState = remember(bounds.first, bounds.last) {
        dao.observeNotesInRange(bounds.first, bounds.last)
    }.collectAsLoadState()
    val settingsReady = settingsState.readyState()
    val notesReady = notesState.readyState()
    if (settingsReady == null || notesReady == null) {
        Column(
            modifier = if (embedded) {
                modifier.fillMaxWidth()
            } else {
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
            },
        ) {
            if (!embedded) {
                EvoMonthNavigator(month, onMonthChange, onOpenCalendar = onOpenCalendar)
                Spacer(Modifier.height(EvoTokens.Space8))
            }
            BlankLoadingCard()
        }
        return
    }
    val settings = settingsReady.value
    val notes = notesReady.value
    val labels = MoodLabels.decode(settings.moodLabelsJson)
    val moodLevels = MoodScale.levels(settings.moodScale, labels)
    val moodMax = MoodScale.max(settings.moodScale)
    val scope = rememberCoroutineScope()
    var moodDay by remember { mutableStateOf<Long?>(null) }
    var sleepDay by remember { mutableStateOf<Long?>(null) }
    var waterDay by remember { mutableStateOf<Long?>(null) }
    var showMoodLabels by remember { mutableStateOf(false) }
    val noteByDay = notes.associateBy { it.epochDay }
    val moodValues = notes.mapNotNull { it.moodScore?.toDouble() }
    val sleepValues = notes.mapNotNull { it.sleepHours }
    val moodAverage = averageOrNull(moodValues)?.let { "%.1f".format(it) } ?: "–"
    val averageMoodLevel = averageOrNull(moodValues)?.let { average ->
        MoodScale.levelForAverage(settings.moodScale, average, labels)
    }
    val sleepAverage = averageOrNull(sleepValues)?.let { "%.1f h".format(it) } ?: "–"
    val waterDaysAtGoal = waterGoalDays(notes, settings.waterGoal)

    Column(
        modifier = if (embedded) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
        },
    ) {
        if (!embedded) {
            EvoMonthNavigator(month, onMonthChange, onOpenCalendar = onOpenCalendar)
            Spacer(Modifier.height(EvoTokens.Space8))
        }
        val sectionsModifier = if (embedded) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        }
        Column(modifier = sectionsModifier) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(value = moodAverage, caption = "avg mood", modifier = Modifier.weight(1f))
                StatTile(value = sleepAverage, caption = "avg sleep", modifier = Modifier.weight(1f))
                StatTile(value = "$waterDaysAtGoal d", caption = "water goal", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            if (notes.isEmpty()) {
                EmptyState(
                    title = "No check-ins this month",
                    body = "Tap a day column or droplet to log mood, sleep and water. Charts stay interactive while empty.",
                    icon = com.executing.app.ui.icons.LucideIcons.ChartSpline,
                    actions = {
                        EvoButton(
                            "Log today",
                            { moodDay = LocalDate.now().toEpochDay() },
                            primary = true,
                        )
                    },
                )
                Spacer(Modifier.height(12.dp))
            }

            if (visibleSection == -1 || visibleSection == 2) {
            EvoSectionCard(
                title = "Mood",
                subtitle = "Monthly average: ${averageMoodLevel?.let { "${it.emoji} " } ?: ""}$moodAverage / $moodMax",
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(
                        text = "Clean 5-Level",
                        selected = settings.moodScale == MoodScale.CLEAN_5,
                        onClick = { scope.launch { container.settings.setMoodScale(MoodScale.CLEAN_5) } },
                        modifier = Modifier.weight(1f),
                    )
                    Chip(
                        text = "Raw 6-Level",
                        selected = settings.moodScale == MoodScale.RAW_6,
                        onClick = { scope.launch { container.settings.setMoodScale(MoodScale.RAW_6) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    EvoButton("Edit raw labels", { showMoodLabels = true })
                }
                Spacer(Modifier.height(EvoTokens.Space8))
                MoodChart(
                    month = month,
                    levels = moodLevels,
                    notes = notes,
                    onDayTap = { moodDay = it },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap a day column to plot or change its dot. Dots connect in day order.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            }
            if (visibleSection == -1 || visibleSection == 3) {
            Spacer(Modifier.height(12.dp))

            EvoSectionCard(
                title = "Sleep",
                subtitle = "Monthly average: $sleepAverage · target ${formatSleep(settings.sleepTarget)}",
            ) {
                SleepChart(
                    month = month,
                    notes = notes,
                    targetHours = settings.sleepTarget.toFloat(),
                    onDayTap = { sleepDay = it },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap a bar to log sleep in 0.5-hour steps (0–14h). Dashed line is your target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))

            EvoSectionCard(
                title = "Water",
                subtitle = "Goal ${settings.waterGoal} glasses · tap +1 · long-press exact",
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Auto-mark Drink Water habit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary,
                        )
                        Text(
                            "Marks the habit when the daily goal is reached.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                        )
                    }
                    Switch(
                        checked = settings.autoMarkWaterHabit,
                        onCheckedChange = { scope.launch { container.settings.setAutoMarkWaterHabit(it) } },
                    )
                }
                Spacer(Modifier.height(12.dp))
                DateLedger.splitMonth(month.year, month.monthValue).forEach { range ->
                    Text(
                        "Days ${range.first}–${range.last}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = NumericFont,
                        color = tokens.textSecondary,
                    )
                    Spacer(Modifier.height(5.dp))
                    WaterHalfGrid(
                        range = range,
                        month = month,
                        noteByDay = noteByDay,
                        goal = settings.waterGoal,
                        onTap = { day -> scope.launch { container.repository.incrementWater(day) } },
                        onLongPress = { waterDay = it },
                    )
                    Spacer(Modifier.height(EvoTokens.Space8))
                }
            }
            }
            if (!embedded) {
                Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("stats-end"))
            }
        }
    }

    moodDay?.let { day ->
        val current = noteByDay[day]?.moodScore
        MoodEntryDialog(
            day = DateLedger.fromEpochDay(day),
            levels = moodLevels,
            current = current,
            onDismiss = { moodDay = null },
            onSave = { score ->
                scope.launch { container.repository.setMood(day, score) }
                moodDay = null
            },
        )
    }
    sleepDay?.let { day ->
        SleepEntryDialog(
            day = DateLedger.fromEpochDay(day),
            current = noteByDay[day]?.sleepHours,
            onDismiss = { sleepDay = null },
            onSave = { hours ->
                scope.launch { container.repository.setSleepHours(day, hours) }
                sleepDay = null
            },
        )
    }
    waterDay?.let { day ->
        WaterEntryDialog(
            day = DateLedger.fromEpochDay(day),
            current = noteByDay[day]?.waterGlasses ?: 0,
            goal = settings.waterGoal,
            onDismiss = { waterDay = null },
            onSave = { count ->
                scope.launch { container.repository.setWaterGlasses(day, count) }
                waterDay = null
            },
        )
    }
    if (showMoodLabels) {
        MoodLabelsDialog(
            initial = labels,
            onDismiss = { showMoodLabels = false },
            onSave = { updated ->
                scope.launch {
                    container.settings.setMoodLabelsJson(MoodLabels.encode(updated))
                    container.settings.setMoodScale(MoodScale.RAW_6)
                }
                showMoodLabels = false
            },
        )
    }
}

internal fun averageOrNull(values: List<Double>): Double? =
    if (values.isEmpty()) null else values.average()

internal fun waterGoalDays(notes: List<DailyNoteEntity>, goal: Int): Int =
    notes.count { it.waterGlasses >= goal }

internal fun moodPointsForMonth(
    month: YearMonth,
    notes: List<DailyNoteEntity>,
    maxScore: Int,
): List<Pair<Int, Int>> {
    val max = maxScore.coerceAtLeast(1)
    return notes.mapNotNull { note ->
        val score = note.moodScore ?: return@mapNotNull null
        val day = DateLedger.fromEpochDay(note.epochDay)
        if (day.year != month.year || day.monthValue != month.monthValue) return@mapNotNull null
        day.dayOfMonth to score.coerceIn(1, max)
    }.sortedBy { it.first }
}

@Composable
private fun MoodChart(
    month: YearMonth,
    levels: List<MoodScale.Level>,
    notes: List<DailyNoteEntity>,
    onDayTap: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val days = month.lengthOfMonth()
    val cellWidth = 24.dp
    val chartHeight = 264.dp
    val chartWidth = cellWidth * days
    val axisWidth = 96.dp
    val max = levels.size
    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    val currentMonth = YearMonth.from(today) == month
    var highlightedDay by remember(month) {
        mutableStateOf(if (YearMonth.from(today) == month) todayEpoch else null)
    }
    val moodPoints = moodPointsForMonth(month, notes, max)
    if (moodPoints.isEmpty()) {
        EmptyChartDays(month = month, geometryId = "mood-empty", onDayTap = onDayTap)
        return
    }
    val scrollState = rememberChartScroll(month, cellWidth)
    Row(Modifier.fillMaxWidth().evoGeometry("mood-chart")) {
        Column(Modifier.width(axisWidth).height(chartHeight)) {
            levels.forEach { level ->
                MoodAxisLabel(level = level, modifier = Modifier.weight(1f))
            }
        }
        Column(Modifier.weight(1f).horizontalScroll(scrollState)) {
            Canvas(
                Modifier
                    .width(chartWidth)
                    .height(chartHeight)
                    .pointerInput(month, days) {
                        detectTapGestures { offset ->
                            val cell = cellWidth.toPx()
                            val day = (offset.x / cell).toInt() + 1
                            val epochDay = month.atDay(day.coerceIn(1, days)).toEpochDay()
                            highlightedDay = epochDay
                            onDayTap(epochDay)
                        }
                    }
                    .chartInteraction(
                        label = "Mood chart for ${DateLedger.formatMonth(month)}. Tap a day to log mood.",
                        onActivate = {
                            val day = if (YearMonth.from(today) == month) today else month.atDay(1)
                            highlightedDay = day.toEpochDay()
                            onDayTap(day.toEpochDay())
                        },
                    ),
            ) {
                val bandHeight = size.height / max
                val cell = cellWidth.toPx()
                if (currentMonth) {
                    val todayLeft = (today.dayOfMonth - 1) * cell
                    drawRect(
                        color = tokens.accent.copy(alpha = 0.06f),
                        topLeft = Offset(todayLeft, 0f),
                        size = Size(cell, size.height),
                    )
                    if (highlightedDay == todayEpoch) {
                        drawRect(
                            color = tokens.accent.copy(alpha = 0.14f),
                            topLeft = Offset(todayLeft, 0f),
                            size = Size(cell, size.height),
                        )
                    }
                }
                levels.forEachIndexed { row, level ->
                    drawRect(
                        color = moodBandColor(level.band, tokens).copy(
                            alpha = if (tokens.isDark) 0.22f else 0.20f,
                        ),
                        topLeft = Offset(0f, row * bandHeight),
                        size = Size(size.width, bandHeight),
                    )
                    drawLine(
                        palette.grid,
                        Offset(0f, row * bandHeight),
                        Offset(size.width, row * bandHeight),
                        1.dp.toPx(),
                    )
                }
                drawLine(
                    palette.grid,
                    Offset(0f, size.height),
                    Offset(size.width, size.height),
                    1.dp.toPx(),
                )
                for (column in 0..days) {
                    drawLine(
                        palette.grid,
                        Offset(column * cell, 0f),
                        Offset(column * cell, size.height),
                        1.dp.toPx(),
                    )
                }
                val points = moodPoints.map { (day, score) ->
                    val y = size.height - ((score - 1 + 0.5f) / max) * size.height
                    Offset((day - 0.5f) * cell, y)
                }
                if (points.size > 1) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (index in 1 until points.size) {
                            val previous = points[index - 1]
                            val current = points[index]
                            val midX = (previous.x + current.x) / 2f
                            cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                        }
                    }
                    val area = Path().apply {
                        addPath(path)
                        lineTo(points.last().x, size.height)
                        lineTo(points.first().x, size.height)
                        close()
                    }
                    drawPath(
                        area,
                        brush = Brush.verticalGradient(
                            listOf(tokens.accent.copy(alpha = 0.28f), tokens.accent.copy(alpha = 0.02f)),
                        ),
                    )
                    drawPath(
                        path,
                        color = tokens.accentText,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                points.forEach { point ->
                    drawCircle(tokens.cardElevated, radius = 4.2.dp.toPx(), center = point)
                    drawCircle(tokens.accentText, radius = 2.8.dp.toPx(), center = point)
                }
            }
            ChartDayLabels(days = days, cellWidth = cellWidth, chartWidth = chartWidth)
        }
    }
}


/** Empty charts show no axes/grid, but retain accessible day targets for logging. */
@Composable
private fun EmptyChartDays(
    month: YearMonth,
    geometryId: String,
    onDayTap: (Long) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(Modifier.fillMaxWidth()) {
        EvoEmptyTrend(geometryId = geometryId)
        Spacer(Modifier.height(EvoTokens.Space8))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            for (day in 1..month.lengthOfMonth()) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(EvoTokens.ControlRadius))
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                            onDayTap(month.atDay(day).toEpochDay())
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.toString(),
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodAxisLabel(level: MoodScale.Level, modifier: Modifier = Modifier) {
    val palette = LocalLedgerPalette.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val fits = remember(level.label, constraints.maxWidth, labelStyle) {
            val measured = textMeasurer.measure(
                text = AnnotatedString(level.label),
                style = labelStyle,
                constraints = Constraints(maxWidth = constraints.maxWidth),
                maxLines = 1,
            )
            !measured.hasVisualOverflow
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            InfoTooltip(text = level.label, showOnTap = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(level.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(3.dp))
                    Text(level.score.toString(), fontFamily = NumericFont, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (fits) {
                Text(
                    level.label,
                    style = labelStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    color = palette.muted,
                )
            }
        }
    }
}

private fun moodBandColor(band: MoodScale.Band, tokens: com.executing.app.ui.theme.ExecutingTokens): Color = when (band) {
    MoodScale.Band.MINT -> tokens.accent.copy(alpha = 0.30f)
    MoodScale.Band.CYAN -> tokens.accent.copy(alpha = 0.24f)
    MoodScale.Band.SKY -> tokens.accent.copy(alpha = 0.18f)
    MoodScale.Band.PEACH -> tokens.accent.copy(alpha = 0.12f)
    MoodScale.Band.PINK -> tokens.accent.copy(alpha = 0.07f)
    MoodScale.Band.LAVENDER -> tokens.accent.copy(alpha = 0.04f)
}

@Composable
private fun rememberChartScroll(month: YearMonth, cellWidth: Dp): ScrollState {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val viewport = scrollState.viewportSize
    LaunchedEffect(month, cellWidth, viewport) {
        if (viewport <= 0) return@LaunchedEffect
        // Wait one frame so maxValue reflects the new month's content width.
        withFrameNanos { }
        val today = LocalDate.now()
        val target = chartScrollTargetForToday(
            month = month,
            today = today,
            cellWidthPx = with(density) { cellWidth.toPx() },
            viewport = viewport,
        )
        scrollState.scrollTo(target.coerceIn(0, scrollState.maxValue))
    }
    return scrollState
}

/** Centers today when the chart opens; non-current months start at day 1. */
internal fun chartScrollTargetForToday(
    month: YearMonth,
    today: LocalDate,
    cellWidthPx: Float,
    viewport: Int,
): Int {
    if (viewport <= 0 || YearMonth.from(today) != month) return 0
    return ((today.dayOfMonth - 1) * cellWidthPx - (viewport - cellWidthPx) / 2f)
        .roundToInt()
        .coerceAtLeast(0)
}

@Composable
private fun ChartDayLabels(days: Int, cellWidth: Dp, chartWidth: Dp) {
    Row(Modifier.width(chartWidth).height(24.dp)) {
        repeat(days) { index ->
            Text(
                "${index + 1}",
                modifier = Modifier.width(cellWidth),
                fontFamily = NumericFont,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                color = LocalExecutingTokens.current.textSecondary,
            )
        }
    }
}

@Composable
private fun SleepChart(
    month: YearMonth,
    notes: List<DailyNoteEntity>,
    targetHours: Float,
    onDayTap: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val days = month.lengthOfMonth()
    val cellWidth = 24.dp
    val chartHeight = 210.dp
    val chartWidth = cellWidth * days
    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    val currentMonth = YearMonth.from(today) == month
    var highlightedDay by remember(month) {
        mutableStateOf(if (YearMonth.from(today) == month) todayEpoch else null)
    }
    if (notes.none { it.sleepHours != null }) {
        EmptyChartDays(month = month, geometryId = "sleep-empty", onDayTap = onDayTap)
        return
    }
    val scrollState = rememberChartScroll(month, cellWidth)
    Row(Modifier.fillMaxWidth().evoGeometry("sleep-chart")) {
        Column(
            Modifier.width(36.dp).height(chartHeight),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            listOf(12, 10, 8, 6, 4, 2, 0).forEach { label ->
                Text(label.toString(), fontFamily = NumericFont, style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
        }
        Column(Modifier.weight(1f).horizontalScroll(scrollState)) {
            Canvas(
                Modifier
                    .width(chartWidth)
                    .height(chartHeight)
                    .pointerInput(month, days) {
                        detectTapGestures { offset ->
                            val cell = cellWidth.toPx()
                            val day = (offset.x / cell).toInt() + 1
                            val epochDay = month.atDay(day.coerceIn(1, days)).toEpochDay()
                            highlightedDay = epochDay
                            onDayTap(epochDay)
                        }
                    }
                    .chartInteraction(
                        label = "Sleep chart for ${DateLedger.formatMonth(month)}. Tap a day to log sleep.",
                        onActivate = {
                            val day = if (YearMonth.from(today) == month) today else month.atDay(1)
                            highlightedDay = day.toEpochDay()
                            onDayTap(day.toEpochDay())
                        },
                    ),
            ) {
                val cell = cellWidth.toPx()
                val barWidth = cell * 0.60f
                if (currentMonth) {
                    val todayLeft = (today.dayOfMonth - 1) * cell
                    drawRect(
                        color = tokens.accent.copy(alpha = 0.06f),
                        topLeft = Offset(todayLeft, 0f),
                        size = Size(cell, size.height),
                    )
                    if (highlightedDay == todayEpoch) {
                        drawRect(
                            color = tokens.accent.copy(alpha = 0.14f),
                            topLeft = Offset(todayLeft, 0f),
                            size = Size(cell, size.height),
                        )
                    }
                }
                for (hour in 0..12 step 2) {
                    val y = size.height - (hour / 12f) * size.height
                    drawLine(palette.grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                for (column in 0..days) {
                    drawLine(
                        palette.grid.copy(alpha = 0.55f),
                        Offset(column * cell, 0f),
                        Offset(column * cell, size.height),
                        1.dp.toPx(),
                    )
                }
                val targetY = size.height - (targetHours.coerceIn(0f, 12f) / 12f) * size.height
                drawLine(
                    palette.targetLine,
                    Offset(0f, targetY),
                    Offset(size.width, targetY),
                    1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(8.dp.toPx(), 7.dp.toPx()),
                        0f,
                    ),
                )
                notes.forEach { note ->
                    val hours = note.sleepHours ?: return@forEach
                    val day = DateLedger.fromEpochDay(note.epochDay).dayOfMonth
                    val clamped = hours.coerceIn(0.0, 12.0).toFloat()
                    val barHeight = (clamped / 12f) * size.height
                    val topLeft = Offset(
                        (day - 1) * cell + (cell - barWidth) / 2f,
                        size.height - barHeight,
                    )
                    drawRoundRect(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(tokens.accent.copy(alpha = 0.92f), tokens.accentText),
                            startY = topLeft.y,
                            endY = size.height,
                        ),
                        topLeft = topLeft,
                        size = Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
            ChartDayLabels(days = days, cellWidth = cellWidth, chartWidth = chartWidth)
        }
    }
}

@Composable
private fun WaterHalfGrid(
    range: IntRange,
    month: YearMonth,
    noteByDay: Map<Long, DailyNoteEntity>,
    goal: Int,
    onTap: (Long) -> Unit,
    onLongPress: (Long) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val days = range.toList()
    val cellWidth = 36.dp
    val rowHeight = 80.dp
    val today = LocalDate.now().toEpochDay()
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            Box(Modifier.width(cellWidth * days.size).height(rowHeight)) {
                GridHairlines(columns = days.size, rows = 1, cellWidth = cellWidth, rowHeight = rowHeight)
                Row(Modifier.width(cellWidth * days.size).height(rowHeight)) {
                    days.forEach { day ->
                        val epochDay = month.atDay(day).toEpochDay()
                        val glasses = noteByDay[epochDay]?.waterGlasses ?: 0
                        val isToday = epochDay == today
                        Column(
                            Modifier
                                .width(cellWidth)
                                .height(rowHeight)
                                .then(if (isToday) Modifier.background(tokens.accent.copy(alpha = 0.14f)) else Modifier)
                                .combinedClickable(
                                    onClick = { onTap(epochDay) },
                                    onLongClick = { onLongPress(epochDay) },
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("$day", style = MaterialTheme.typography.labelSmall, fontFamily = NumericFont, color = palette.muted)
                            WaterDroplet(fill = glasses / goal.coerceAtLeast(1).toFloat())
                            Text("$glasses", style = MaterialTheme.typography.labelSmall, fontFamily = NumericFont)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodEntryDialog(
    day: LocalDate,
    levels: List<MoodScale.Level>,
    current: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mood · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                levels.forEach { level ->
                    FilterChip(
                        selected = current == level.score,
                        onClick = { onSave(level.score) },
                        label = { Text("${level.score}  ${level.emoji}  ${level.label}") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(null) }) { Text("Clear day") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MoodLabelsDialog(
    initial: MoodLabelSet,
    onDismiss: () -> Unit,
    onSave: (MoodLabelSet) -> Unit,
) {
    var labels by remember { mutableStateOf(initial) }
    fun update(index: Int, value: String) {
        val raw = labels.raw.toMutableList()
        while (raw.size < 6) raw.add("")
        raw[index] = value
        labels = labels.copy(raw = raw.take(6))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize raw 6 mood labels") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                (6 downTo 1).forEachIndexed { index, score ->
                    OutlinedTextField(
                        value = labels.raw.getOrNull(index) ?: "",
                        onValueChange = { update(index, it) },
                        label = { Text("Level $score") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(5.dp))
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(labels) }) { Text("Save labels") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SleepEntryDialog(
    day: LocalDate,
    current: Double?,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit,
) {
    var hours by rememberSaveable(day.toEpochDay()) { mutableStateOf(current ?: 8.0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(formatSleep(hours), fontFamily = NumericFont, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { hours = (it * 2.0).roundToInt() / 2.0 },
                    valueRange = 0f..14f,
                    steps = 27,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("-0.5h", { hours = (hours - 0.5).coerceIn(0.0, 14.0) }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
                    SmallAction("+0.5h", { hours = (hours + 0.5).coerceIn(0.0, 14.0) }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(hours) }) { Text("Save sleep") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null) }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun WaterEntryDialog(
    day: LocalDate,
    current: Int,
    goal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var count by rememberSaveable(day.toEpochDay()) { mutableStateOf(current.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Water · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = count,
                    onValueChange = { count = it.filter(Char::isDigit) },
                    label = { Text("Exact glasses") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction("Goal $goal", { count = goal.toString() }, tone = PillTone.CYAN, modifier = Modifier.weight(1f))
                    SmallAction("0", { count = "0" }, tone = PillTone.LAVENDER, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { Button(onClick = { onSave((count.toIntOrNull() ?: 0).coerceIn(0, 99)) }) { Text("Save water") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatSleep(hours: Double): String {
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}

private fun Modifier.chartInteraction(
    label: String,
    onActivate: () -> Unit,
): Modifier = this
    .focusable()
    .onKeyEvent { event ->
        if (
            event.type == KeyEventType.KeyUp &&
            (event.key == Key.Enter || event.key == Key.Spacebar)
        ) {
            onActivate()
            true
        } else {
            false
        }
    }
    .semantics {
        contentDescription = label
        onClick(label = "Open day editor") {
            onActivate()
            true
        }
    }
