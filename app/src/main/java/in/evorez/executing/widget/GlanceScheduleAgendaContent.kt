package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
internal fun GlanceWeeklyContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isDetailed: Boolean,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
        fractions = s.weekDayFractions,
        todayIndex = s.weekTodayIndex,
        palette = palette,
        widthPx = 300,
        heightPx = if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 128 else 80
    )
    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${s.weeklyRatePct}% weekly momentum",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            if (showSecondary) {
                Text(stringResource(R.string.a11y_today),
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Image(
            provider = ImageProvider(barsBmp),
            contentDescription = stringResource(R.string.a11y_weekly_chart),
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentScale = ContentScale.FillBounds
        )
        if ((isDetailed || sizeTier != LauncherWidgetSizeTier.WIDE_4X1) && showSecondary) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                s.weekDayLabels.forEachIndexed { idx, lbl ->
                    Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Text(
                            text = lbl,
                            style = TextStyle(
                                color = ColorProvider(if (idx == s.weekTodayIndex) palette.accent else palette.textSecondary),
                                fontSize = 10.sp,
                                fontWeight = if (idx == s.weekTodayIndex) FontWeight.Bold else FontWeight.Normal
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlanceStreakContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "streak_details")
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = "${s.currentStreak} days",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 20.sp else 25.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                Text(
                    text = "Best ${s.bestStreak}d • ${s.consistency30Pct}% 30d",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accentSoft))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${s.consistency30Pct}%",
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
internal fun GlanceRankRewardsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "ranks_rewards")
    val rState = s.rankingState
    val rank = rState.highestEarnedRank
    val nextRank = rState.nextRank
    val emblemBmp = LauncherWidgetVisualRenderer.renderRankEmblemBitmap(
        rank = rank,
        showMaxAura = s.prefs.maxAuraEnabled && !palette.liteMode,
        sizePx = 128,
        context = context
    )

    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(emblemBmp),
            contentDescription = rank.title,
            modifier = GlanceModifier.size(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 42.dp else 56.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = rank.title,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 14.sp else 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                if (nextRank != null && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                    Text(
                        text = "${rState.daysRemainingToNextRank}d to ${nextRank.title}",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(rState.progressToNextRank, palette)
                } else {
                    Text(
                        text = "${rState.totalGenuineQualifyingDays} qualifying days",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlanceDisciplineHeatmapContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    showSecondary: Boolean,
    openRoute: String,
    context: Context,
    weeks: Int = 12,
    paletteKey: String = "accent",
    habitId: Long? = null
) {
    val openIntent = deepLinkIntent(context, openRoute)
    // Same calendar grid the Insights heatmap uses: ISO weeks (Mon → Sun), last column = this week.
    val dates = DisciplineHeatmapGrid.datesFor(s.today, weeks)
    val habit = habitId?.let { id -> s.activeHabits.firstOrNull { it.id == id } }
    val fractions = dates.map { d ->
        if (d.isAfter(s.today)) {
            0f
        } else {
            val dLogs = s.allLogsByDate[d.toString()].orEmpty()
            if (habit != null) {
                if (!HabitScheduleEngine.isScheduledOn(habit, d)) 0f
                else if (HabitScheduleEngine.resolveDayState(habit, d, dLogs[habit.id], s.today) == HabitDayState.COMPLETED) 1f
                else 0f
            } else {
                val scheduled = s.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                if (scheduled.isEmpty()) 0f
                else {
                    val done = scheduled.count { h ->
                        HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], s.today) == HabitDayState.COMPLETED
                    }
                    done.toFloat() / scheduled.size.toFloat()
                }
            }
        }
    }
    val futureRowsInLastColumn = dates.count { it.isAfter(s.today) }
    val heatmapBmp = LauncherWidgetVisualRenderer.renderHeatmapBitmap(
        fractions = fractions,
        palette = palette,
        weeks = weeks,
        paletteKey = paletteKey,
        todayColumnFutureRows = futureRowsInLastColumn
    )
    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
        if (showSecondary) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (habit != null) habit.name else "Discipline Heatmap",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = "${weeks}W",
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
        }
        Image(
            provider = ImageProvider(heatmapBmp),
            contentDescription = "Discipline heatmap, $weeks weeks",
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentScale = ContentScale.FillBounds
        )
    }
}

@Composable
internal fun GlanceGoalsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    selectedGoalId: Long?,
    hideDetails: Boolean,
    showSecondary: Boolean,
    context: Context
) {
    val goals = s.allGoals
    val selectedGoal = goals.firstOrNull { it.id == selectedGoalId } ?: goals.firstOrNull()
    val openGoalsIntent = if (selectedGoal != null) {
        deepLinkIntent(context, "goal_detail/${selectedGoal.id}")
    } else {
        deepLinkIntent(context, "goals")
    }

    if (selectedGoal == null) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(deepLinkIntent(context, "goals"))),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_no_active_goals), style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold))
            Text(stringResource(R.string.ui_tap_to_create_a_goal), style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp))
        }
        return
    }

    val milestones = s.milestonesByGoal[selectedGoal.id].orEmpty()
    val progressFrac = when {
        milestones.isNotEmpty() -> milestones.count { it.isCompleted }.toFloat() / milestones.size.toFloat()
        selectedGoal.targetValue != null && selectedGoal.targetValue > 0.0 ->
            (selectedGoal.currentValue / selectedGoal.targetValue).toFloat().coerceIn(0f, 1f)
        selectedGoal.isCompleted -> 1f
        else -> 0f
    }
    val pct = (progressFrac * 100f).roundToInt()
    val nextMilestone = milestones.firstOrNull { !it.isCompleted }?.title

    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openGoalsIntent))) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (hideDetails) "Active Goal" else selectedGoal.title,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$pct%",
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        GlanceLinearProgress(progressFrac, palette)
        if (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = when {
                    hideDetails -> "Details hidden for privacy"
                    nextMilestone != null -> "Next: $nextMilestone"
                    selectedGoal.targetDateIso != null -> "Target ${selectedGoal.targetDateIso}"
                    else -> "${milestones.count { it.isCompleted }}/${milestones.size} milestones"
                },
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                maxLines = 1
            )
        }
        if ((sizeTier == LauncherWidgetSizeTier.TALL_2X4 || sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) && !hideDetails && showSecondary) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(milestones.take(6)) { m ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (m.isCompleted) "✓" else "○",
                            style = TextStyle(color = ColorProvider(if (m.isCompleted) palette.success else palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = GlanceModifier.width(7.dp))
                        Text(
                            text = m.title,
                            style = TextStyle(color = ColorProvider(if (m.isCompleted) palette.textSecondary else palette.textPrimary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlanceScheduleAgendaContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isMultiDay: Boolean,
    remindersOnly: Boolean,
    hideDetails: Boolean,
    context: Context
) {
    val openCalendarIntent = deepLinkIntent(context, "calendar/${s.todayIso}")
    val tomorrowIso = s.today.plusDays(1).toString()
    val nowMin = LocalTime.now().hour * 60 + LocalTime.now().minute

    if (hideDetails) {
        val activeCount = s.todayBlocks.size +
            s.scheduledToday.count { it.startTimeMinutes != null && it.id !in s.skippedHabitIds } +
            s.todayTasks.count { "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openCalendarIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "$activeCount scheduled items today • Tap to view",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
        return
    }

    data class AgendaRow(val timeLabel: String, val title: String, val done: Boolean, val sortMin: Int, val targetDateIso: String)
    val rows = buildList {
        if (remindersOnly) {
            s.scheduledToday
                .filter { it.reminderEnabled && it.reminderTimeMinutes != null && it.id !in s.completedIds && it.id !in s.skippedHabitIds }
                .sortedBy { it.reminderTimeMinutes }
                .forEach { h ->
                    val rm = h.reminderTimeMinutes ?: 0
                    add(AgendaRow(formatTime12Hour(rm), h.name, false, rm, s.todayIso))
                }
        } else {
            s.todayBlocks.forEach { b ->
                add(AgendaRow(formatTime12Hour(b.startMinutes), b.title, b.isCompleted, b.startMinutes, s.todayIso))
            }
            s.scheduledToday.filter { it.startTimeMinutes != null && it.id !in s.skippedHabitIds }.forEach { h ->
                val sm = h.startTimeMinutes ?: 0
                add(AgendaRow(formatTime12Hour(sm), h.name, h.id in s.completedIds, sm, s.todayIso))
            }
            if (isMultiDay) {
                val tomorrow = s.today.plusDays(1)
                val tomorrowLogs = s.allLogsByDate[tomorrowIso].orEmpty()
                val tomorrowHabits = HabitScheduleEngine.habitsForDate(s.activeHabits, tomorrowLogs, tomorrow)
                tomorrowHabits.take(2).forEach { th ->
                    add(AgendaRow("Tomorrow", th.name, false, 2000 + (th.startTimeMinutes ?: 0), tomorrowIso))
                }
            }
        }
    }.sortedWith(compareBy<AgendaRow> { it.done }.thenBy { if (it.sortMin < nowMin) 1 else 0 }.thenBy { it.sortMin })

    if (rows.isEmpty()) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openCalendarIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(stringResource(R.string.ui_clear_schedule_ahead_tap_to_plan),
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 12.sp),
                maxLines = 1
            )
        }
        return
    }

    val limit = when (sizeTier) {
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.SQUARE_2X2 -> 2
        else -> 8
    }

    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items(rows.take(limit)) { row ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .clickable(actionStartActivity(deepLinkIntent(context, "calendar/${row.targetDateIso}"))),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.timeLabel,
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = row.title,
                    style = TextStyle(
                        color = ColorProvider(if (row.done) palette.textSecondary else palette.textPrimary),
                        fontSize = 12.sp,
                        textDecoration = if (row.done) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

@Composable
internal fun GlanceQuickActionsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    actionIds: List<String>,
    context: Context
) {
    val options = actionIds.mapNotNull { LauncherQuickActionOption.fromId(it) }
        .ifEmpty { LauncherQuickActionOption.DEFAULT_IDS.mapNotNull { LauncherQuickActionOption.fromId(it) } }
        .take(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 2 else 4)

    @Composable
    fun ActionTile(opt: LauncherQuickActionOption, modifier: GlanceModifier) {
        val mod = if (opt == LauncherQuickActionOption.LOG_WATER && s.waterTrackerId != null) {
            modifier.clickable(
                actionRunCallback<LogHydrationWidgetAction>(
                    actionParametersOf(KEY_TRACKER_ID to s.waterTrackerId)
                )
            )
        } else {
            modifier.clickable(actionStartActivity(deepLinkIntent(context, opt.route)))
        }
        Column(
            modifier = mod
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (opt) {
                    LauncherQuickActionOption.ADD_TASK -> "+"
                    LauncherQuickActionOption.START_FOCUS -> "●"
                    LauncherQuickActionOption.LOG_WATER -> "💧"
                    LauncherQuickActionOption.OPEN_JOURNAL -> "✎"
                    LauncherQuickActionOption.OPEN_CALENDAR -> "📅"
                },
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = opt.shortLabel,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2 && options.size >= 3) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            val rows = options.chunked(2)
            rows.forEachIndexed { rIdx, pair ->
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    pair.forEachIndexed { cIdx, opt ->
                        ActionTile(opt, GlanceModifier.defaultWeight().fillMaxHeight())
                        if (cIdx == 0 && pair.size > 1) Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                }
                if (rIdx == 0 && rows.size > 1) Spacer(modifier = GlanceModifier.height(6.dp))
            }
        }
    } else {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, opt ->
                ActionTile(opt, GlanceModifier.defaultWeight().fillMaxHeight())
                if (idx < options.lastIndex) Spacer(modifier = GlanceModifier.width(6.dp))
            }
        }
    }
}

@Composable
internal fun GlanceMonthlyConsistencyContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = s.consistency30Pct / 100f,
        palette = palette,
        sizePx = 140,
        centerText = "${s.consistency30Pct}%"
    )
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = "${s.consistency30Pct}%",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 20.sp else 26.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                Text(
                    text = "30-day rate • ${s.currentStreak}d streak",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
            Image(
                provider = ImageProvider(ringBmp),
                contentDescription = stringResource(R.string.a11y_monthly_consistency),
                modifier = GlanceModifier.size(52.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
internal fun GlanceJournalIntentionContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    hideDetails: Boolean,
    isIntention: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openJournalIntent = deepLinkIntent(context, if (isIntention) "daily_debrief" else "journal")
    val latest = s.todayJournals.lastOrNull()
    val headline = when {
        hideDetails -> "Private Reflection"
        latest != null && latest.title.isNotBlank() -> latest.title
        latest != null -> latest.content.take(72)
        isIntention -> "Set today's intention"
        else -> "Capture today's debrief"
    }
    val subline = when {
        hideDetails -> "Protected by privacy settings"
        latest != null -> "${s.todayJournals.size} ${if (s.todayJournals.size == 1) "entry" else "entries"} today"
        else -> "Tap to write"
    }
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(palette.surfaceColor))
            .cornerRadius(palette.innerRadiusDp.dp)
            .padding(11.dp)
            .clickable(actionStartActivity(openJournalIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = headline,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 1 else 2
        )
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = subline,
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun GlancePeakWindowContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = s.bestTimeLabel,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 15.sp else 18.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(stringResource(R.string.ui_highest_completion_window),
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

open class ThemedGalleryGlanceWidget(
    private val defaultKind: UniversalWidgetKind,
    private val defaultThemeKey: String = LauncherWidgetBindingStore.THEME_ORIGIN
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 56.dp),
            DpSize(110.dp, 110.dp),
            DpSize(220.dp, 56.dp),
            DpSize(220.dp, 110.dp),
            DpSize(110.dp, 200.dp),
            DpSize(220.dp, 200.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val defaultConfig = LauncherWidgetConfig.defaultFor(defaultKind, defaultThemeKey)
        val config = resolveWidgetConfigForGlance(context, id, defaultConfig)
        val edition = LauncherWidgetBindingStore.resolveEditionForBinding(config.themeKey, config.kind, prefs)
        val isDark = LauncherWidgetVisualRenderer.resolveDarkMode(context, config, prefs)
        val palette = LauncherWidgetVisualRenderer.resolvePalette(edition, isDark, config, prefs)
        val snapshot = loadUniversalGlanceSnapshot(context, prefs, config.kind)
        provideContent {
            UniversalGlanceWidgetContent(
                config = config,
                palette = palette,
                s = snapshot,
                context = context
            )
        }
    }
}

abstract class BaseGalleryWidgetReceiver(
    private val widget: GlanceAppWidget
) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = widget

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}

class AuraGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.AURA_EXECUTION_SCORE)
class AuraGalleryWidgetReceiver : BaseGalleryWidgetReceiver(AuraGalleryWidget())

class MochiGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.MOCHI_CONSISTENCY_RING)
class MochiGalleryWidgetReceiver : BaseGalleryWidgetReceiver(MochiGalleryWidget())

class VertexGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.VERTEX_EXECUTION_SCORE)
class VertexGalleryWidgetReceiver : BaseGalleryWidgetReceiver(VertexGalleryWidget())

class NeonGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.NEON_PROGRESS_BENTO)
class NeonGalleryWidgetReceiver : BaseGalleryWidgetReceiver(NeonGalleryWidget())

class LuminaGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.LUMINA_SUNRISE_RING)
class LuminaGalleryWidgetReceiver : BaseGalleryWidgetReceiver(LuminaGalleryWidget())

class ClassicGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY)
class ClassicGalleryWidgetReceiver : BaseGalleryWidgetReceiver(ClassicGalleryWidget())

class HabitChecklistWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class HabitChecklistWidgetReceiver : BaseGalleryWidgetReceiver(HabitChecklistWidget())

class DailyProgressWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class DailyProgressWidgetReceiver : BaseGalleryWidgetReceiver(DailyProgressWidget())

class TopPrioritiesWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.AURA_TOP_PRIORITIES,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class TopPrioritiesWidgetReceiver : BaseGalleryWidgetReceiver(TopPrioritiesWidget())

class QuickFocusWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class QuickFocusWidgetReceiver : BaseGalleryWidgetReceiver(QuickFocusWidget())
