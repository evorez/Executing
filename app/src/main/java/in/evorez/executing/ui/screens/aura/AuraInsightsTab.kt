package `in`.evorez.executing.ui.screens.aura

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executePlannerBlockSave
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal fun auraFmtTime(minutes: Int): String {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    return String.format(Locale.US, "%02d:%02d", h, m)
}

@Composable
internal fun AuraPlannerBlockSheet(
    date: LocalDate,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Deep Work") }
    var startMin by rememberSaveable { mutableIntStateOf(9 * 60) }
    var endMin by rememberSaveable { mutableIntStateOf(10 * 60) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardBg,
        title = { Text(stringResource(R.string.ui_schedule_time_block), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                saveError?.let { err ->
                    Text(err, color = Color(0xFFDC2626), fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.ui_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Deep Work", "Health", "Admin", "Study").forEach { cat ->
                        val active = category == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.accent else palette.chipInactiveBg)
                                .clickable { category = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(cat, fontSize = 11.5.sp, color = if (active) Color.White else palette.inkSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = true },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(stringResource(R.string.ui_start), fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(startMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = false },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(stringResource(R.string.ui_end), fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(endMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isSubmitting) return@Button
                    isSubmitting = true
                    val clean = title.trim().ifBlank { "Focused Session" }
                    val candidate = PlannerBlockEntity(
                        title = clean,
                        category = category,
                        dateIso = date.toString(),
                        startMinutes = startMin,
                        endMinutes = endMin.coerceAtLeast(startMin + 15)
                    )
                    scope.launch {
                        executePlannerBlockSave(
                            savePlannerBlockGuarded = phase4Actions?.savePlannerBlockGuarded,
                            candidate = candidate,
                            onSuccessHaptic = { haptics.saveSuccess() },
                            onFallbackSyncSave = onSave,
                            onPersistedClose = { onDismiss() },
                            onSubmittingChanged = { isSubmitting = it },
                            onError = { saveError = it }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text(if (isSubmitting) "Saving..." else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
            }
        }
    )

    pickingStart?.let { isStart ->
        val cur = if (isStart) startMin else endMin
        ExecutingTimePickerDialog(
            initialMinutes = cur,
            title = if (isStart) "Start Time" else "End Time",
            onDismiss = { pickingStart = null },
            onConfirm = { h, m ->
                val total = h * 60 + m
                if (isStart) {
                    startMin = total
                    if (endMin <= startMin) endMin = (startMin + 45).coerceAtMost(1439)
                } else {
                    endMin = total.coerceAtLeast(startMin + 15)
                }
                pickingStart = null
            }
        )
    }
}

// =========================================================================
// SCREEN 4 — INSIGHTS (Copy-paste of Image 2 Screen 4: Sparkline + Heatmap)
// =========================================================================
@Composable
internal fun AuraInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onShowScoreInfo: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalAuraColors.current
    val today = rememberCurrentLocalDate()
    val insightsListState = rememberLazyListState()
    var range by rememberSaveable { mutableStateOf(AuraInsightsRange.D30) }

    val periodStart = remember(today, range) { today.minusDays(range.days - 1) }
    val prevStart = remember(periodStart, range) { periodStart.minusDays(range.days) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val currentSummary = remember(allHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, periodStart, today, today)
    }
    val prevSummary = remember(allHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate: Int? = if (hasHistory) currentSummary.ratePercent else null
    val delta: Int? = if (hasHistory && currentRate != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4) {
        currentRate - prevSummary.ratePercent
    } else null

    val score: Int? = remember(
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        periodStart,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = allHabits,
            logs = allLogs,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val appSettings = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, logsByHabit, today, appSettings) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, appSettings).currentStreak
        } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, logsByHabit, today, appSettings) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, appSettings).longestStreak
        } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val sparkPoints = remember(allHabits, allLogs, periodStart, today, range) {
        val buckets = 7
        val step = (range.days / buckets).coerceAtLeast(1L)
        (0 until buckets).map { idx ->
            val bStart = periodStart.plusDays(idx * step)
            val bEnd = if (idx == buckets - 1) today else bStart.plusDays(step - 1)
            (ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, bStart, bEnd, today).ratePercent ?: 0) / 100f
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "Life" } }
            .map { (cat, list) ->
                val pct = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent ?: 0
                Triple(cat, list.first(), pct)
            }
            .sortedByDescending { it.third }
            .take(5)
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val heatmapGrid = remember(allHabits, allLogs, today, firstDayOfWeek) {
        val monday = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)).minusWeeks(4)
        val logsByIso = allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
        (0 until 7).map { row ->
            (0 until 5).map { col ->
                val d = monday.plusWeeks(col.toLong()).plusDays(row.toLong())
                if (d.isAfter(today)) {
                    -1f
                } else {
                    val dLogs = logsByIso[d.toString()].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    if (sched.isEmpty()) 0f
                    else {
                        val done = sched.count {
                            HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                        }
                        done.toFloat() / sched.size.toFloat()
                    }
                }
            }
        }
    }

    LazyColumn(
        state = insightsListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(stringResource(R.string.ui_insights),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(stringResource(R.string.ui_your_progress_in_perspective),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        item(key = "aura_insights_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = insightsListState,
                showHeaderWhenEmpty = false
            )
        }

        // Range chips: 7D, 14D, 30D, 12W, 52W
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuraInsightsRange.entries.forEach { r ->
                    val active = r == range
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accent else palette.chipInactiveBg)
                            .clickable { range = r }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = r.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else palette.inkSecondary
                        )
                    }
                }
            }
        }

        // Execution Score + Sparkline Card
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { onShowScoreInfo() }
                    ) {
                        Text(stringResource(R.string.a11y_execution_score),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.a11y_score_info),
                            tint = palette.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = score?.toString() ?: "—",
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = " / 100",
                                fontSize = 15.5.sp,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Text(
                            text = when {
                                !hasHistory -> "Collecting data"
                                delta == null -> "No prior period data"
                                delta >= 0 -> "▲ +$delta from last ${range.label}"
                                else -> "▼ $delta from last ${range.label}"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                delta == null -> palette.inkSecondary
                                delta >= 0 -> palette.mintInk
                                else -> palette.peachInk
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smooth cubic bezier sparkline + glowing endpoint
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val pts = if (sparkPoints.size >= 2) sparkPoints else listOf(0f, 0f)
                        val w = size.width
                        val h = size.height
                        val padY = 10.dp.toPx()
                        val usableH = (h - padY * 2f).coerceAtLeast(10f)
                        val coords = pts.mapIndexed { idx, v ->
                            val x = w * (idx.toFloat() / (pts.size - 1))
                            val y = h - padY - v.coerceIn(0f, 1f) * usableH
                            Offset(x, y)
                        }
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val cur = coords[i]
                                val midX = (prev.x + cur.x) * 0.5f
                                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, h)
                            lineTo(coords.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.24f), palette.accent.copy(alpha = 0f)),
                                startY = 0f,
                                endY = h
                            )
                        )
                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep)),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val last = coords.last()
                        drawCircle(palette.accent.copy(alpha = 0.22f), radius = 8.dp.toPx(), center = last)
                        drawCircle(palette.accent, radius = 4.dp.toPx(), center = last)
                    }
                }
            }
        }

        // 3 Stat Chips (Current Streak | Best Streak | Consistency)
        item {
            val phase4Actions = LocalPhase4Actions.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuraStatPillCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = Color(0xFFF97316),
                    value = "${bestStreak}d",
                    label = "Current Streak",
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.mintInk,
                    value = "${bestAllTimeStreak}d",
                    label = "Best Streak",
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.accent,
                    value = currentRate?.let { "${it}%" } ?: "—",
                    label = "Consistency",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Concise Habit Breakdown
        if (activeHabits.isNotEmpty()) {
            item(key = "aura_habit_breakdown") {
                AuraCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.ui_habit_breakdown),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary
                        )
                        activeHabits.take(6).forEach { habit ->
                            val hLogs = logsByHabit[habit.id].orEmpty()
                            val hasEnough = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
                            val pct = if (hasEnough) {
                                ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, periodStart, today, today).ratePercent
                            } else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHabitDetail(habit.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = habit.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.chipInactiveBg)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(((pct ?: 0) / 100f).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep)))
                                    )
                                }
                                Text(
                                    text = pct?.let { "$it%" } ?: "—",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pct != null) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.width(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "aura_vs_past_you") {
            `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                allHabits = allHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                routines = emptyList(),
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                firstDayOfWeek = settings.resolvedFirstDayOfWeek()
            )
        }
        item(key = "aura_at_risk_habits") {
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = settings.dismissedRiskHabitKeys,
                onOpenHabitDetail = onOpenHabitDetail,
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        // Secondary Insights collapsed under More Insights
        item(key = "aura_more_insights_toggle") {
            AuraCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { moreInsightsExpanded = !moreInsightsExpanded }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_more_insights),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            // Habit Heatmap · Last 30 Days
            item {
                val dayLabels = remember(firstDayOfWeek) {
                    (0 until 7).map { offset ->
                        firstDayOfWeek.plus(offset.toLong())
                            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
                    }
                }
                AuraCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_habit_heatmap_last_30_days),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            heatmapGrid.forEachIndexed { rowIdx, rowVals ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = dayLabels[rowIdx],
                                        fontSize = 11.sp,
                                        color = palette.inkMuted,
                                        modifier = Modifier.width(30.dp)
                                    )
                                    rowVals.forEach { frac ->
                                        val cellColor = when {
                                            frac < 0f -> palette.chipInactiveBg.copy(alpha = 0.45f)
                                            frac == 0f -> palette.chipInactiveBg
                                            frac < 0.4f -> palette.accent.copy(alpha = 0.28f)
                                            frac < 0.75f -> palette.accent.copy(alpha = 0.56f)
                                            else -> palette.accent
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(cellColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Performance
            item {
                AuraCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_category_performance),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                        }

                        if (categoryRates.isEmpty()) {
                            Text(stringResource(R.string.ui_create_habits_to_see_category_trends), color = palette.inkSecondary, fontSize = 13.sp)
                        } else {
                            categoryRates.forEach { (cat, sampleHabit, pct) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenHabitDetail(sampleHabit.id) },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = auraIconForHabit(sampleHabit),
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = cat,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.width(72.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.chipInactiveBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep))
                                                )
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.width(38.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuraStatPillCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalAuraColors.current
    AuraCard(
        cornerRadius = 18.dp,
        modifier = if (onClick != null) {
            modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
        } else {
            modifier
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
