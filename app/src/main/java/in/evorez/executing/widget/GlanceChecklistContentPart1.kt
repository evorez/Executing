package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import java.util.Locale
import kotlin.math.roundToInt

internal fun GlanceChecklistContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    dataSource: LauncherWidgetDataSource,
    hideDetails: Boolean,
    isDetailed: Boolean,
    showSecondary: Boolean,
    context: Context
) {
    val openTasksIntent = deepLinkIntent(context, "tasks")
    val addTaskIntent = deepLinkIntent(context, "add_task")
    val activeWidgetHabits = s.scheduledToday.filter { it.id !in s.skippedHabitIds }
    val activeWidgetTasks = s.todayTasks.filter { "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }
    val topResolution = if (dataSource == LauncherWidgetDataSource.TOP_THREE) {
        TopPriorityEngine.resolveForDate(
            targetDate = s.today,
            allHabits = s.activeHabits,
            logsForTargetDate = s.allLogsByDate[s.todayIso].orEmpty(),
            allTasks = s.todayTasks,
            skippedTaskKeys = s.skippedTaskKeys,
            today = s.today,
            maxSlots = TopPriorityEngine.DEFAULT_MAX_SLOTS
        )
    } else null
    val orderedHabits = when (dataSource) {
        LauncherWidgetDataSource.TOP_THREE -> topResolution?.topPriorityHabits ?: emptyList()
        LauncherWidgetDataSource.TIMED ->
            activeWidgetHabits.filter { it.startTimeMinutes != null }.sortedBy { it.startTimeMinutes }
        LauncherWidgetDataSource.PENDING_FIRST ->
            activeWidgetHabits.sortedWith(compareBy<HabitEntity> { it.id in s.completedIds }.thenByDescending { it.isTopThree })
        LauncherWidgetDataSource.ALL ->
            activeWidgetHabits.sortedWith(compareBy<HabitEntity> { it.id in s.completedIds }.thenByDescending { it.isTopThree }.thenBy { it.sortOrder })
    }
    val orderedTasks = if (dataSource == LauncherWidgetDataSource.TOP_THREE) {
        topResolution?.topPriorityTasks ?: emptyList()
    } else {
        activeWidgetTasks.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenByDescending { it.isTopThree })
    }

    if (hideDetails) {
        val pendingCount = (activeWidgetHabits.size - s.completedIds.size).coerceAtLeast(0) +
            activeWidgetTasks.count { !it.isCompleted }
        val statusSuffix = if (s.prefs.appLockEnabled) " • Tap to unlock" else ""
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openTasksIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = "$pendingCount pending today",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "${s.completedIds.size}/${s.scheduledToday.size} habits done$statusSuffix",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        return
    }

    if (orderedHabits.isEmpty() && orderedTasks.isEmpty()) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(addTaskIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_nothing_scheduled_yet),
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(stringResource(R.string.ui_tap_to_add_a_habit_or_task),
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
        return
    }

    val maxPreviewCount = when (sizeTier) {
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.SQUARE_2X2 -> 3
        else -> 14
    }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            items(orderedHabits.take(maxPreviewCount)) { habit ->
                val done = habit.id in s.completedIds
                val recorded = s.logsByHabitToday[habit.id] ?: 0.0
                val isNumeric = habit.type != HabitType.BOOLEAN
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .clickable(
                                actionRunCallback<ToggleHabitWidgetAction>(
                                    actionParametersOf(KEY_HABIT_ID to habit.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(17.dp)
                                .background(ColorProvider(if (done) palette.accent else palette.trackBg))
                                .cornerRadius(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Text(
                                    text = "✓",
                                    style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = habit.name,
                            style = TextStyle(
                                color = ColorProvider(if (done) palette.textSecondary else palette.textPrimary),
                                fontSize = 12.sp,
                                fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        if (isNumeric && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = "${recorded.roundToInt()}/${habit.targetValue.roundToInt()}",
                                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                                maxLines = 1
                            )
                        }
                    }
                    if (isNumeric && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(palette.accentSoft))
                                .cornerRadius(palette.innerRadiusDp.dp)
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                                .clickable(
                                    actionRunCallback<IncrementHabitWidgetAction>(
                                        actionParametersOf(KEY_HABIT_ID to habit.id)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+1",
                                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            val remainingTaskSlots = (maxPreviewCount - orderedHabits.take(maxPreviewCount).size).coerceAtLeast(0)
            val taskLimit = if (dataSource == LauncherWidgetDataSource.TOP_THREE) remainingTaskSlots else 6
            if ((dataSource == LauncherWidgetDataSource.TOP_THREE && remainingTaskSlots > 0) ||
                (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2)
            ) {
                items(orderedTasks.take(taskLimit)) { task ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .clickable(
                                actionRunCallback<ToggleTaskWidgetAction>(
                                    actionParametersOf(KEY_TASK_ID to task.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(17.dp)
                                .background(ColorProvider(if (task.isCompleted) palette.success else palette.trackBg))
                                .cornerRadius(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.isCompleted) {
                                Text("✓", style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = task.title,
                            style = TextStyle(
                                color = ColorProvider(if (task.isCompleted) palette.textSecondary else palette.textPrimary),
                                fontSize = 12.sp,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
        val overflowCount = (orderedHabits.size - maxPreviewCount).coerceAtLeast(0)
        if (isDetailed && showSecondary && sizeTier != LauncherWidgetSizeTier.WIDE_4X1) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openTasksIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (overflowCount > 0) "+$overflowCount more • ${s.completedIds.size}/${s.scheduledToday.size} done"
                    else "${s.completedIds.size}/${s.scheduledToday.size} habits done",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(stringResource(R.string.ui_task_2),
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.clickable(actionStartActivity(addTaskIntent))
                )
            }
        }
    }
}

@Composable
internal fun GlanceFocusContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    hideDetails: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openFocusIntent = deepLinkIntent(context, "focus")
    val p = s.prefs
    val mode = runCatching { FocusModeType.valueOf(p.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
    val planned = p.activeFocusPlannedSeconds.takeIf { it > 0 } ?: (25 * 60)
    val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
        isRunning = p.activeFocusRunning,
        startEpochMs = p.activeFocusStartEpochMs,
        startElapsedRealtimeMs = p.activeFocusElapsedRealtimeMs,
        accumulatedMs = p.activeFocusAccumulatedMs,
        nowEpochMs = System.currentTimeMillis(),
        nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
    )
    val displaySec = FocusTimerEngine.computeRemainingSeconds(mode, planned, elapsedMs)
    val formatted = FocusTimerEngine.formatMmSs(displaySec)
    val genericLabel = if (p.activeFocusRunning) "Focus Active" else if (p.activeFocusAccumulatedMs > 0L) "Paused" else "25m Focus Sprint"
    val label = if (hideDetails) genericLabel else p.activeFocusLabel.ifBlank { genericLabel }
    val statusText = when {
        p.activeFocusRunning -> "Running"
        p.activeFocusAccumulatedMs > 0L -> "Paused"
        else -> "Ready"
    }
    val actionText = when {
        p.activeFocusRunning -> "Pause"
        p.activeFocusAccumulatedMs > 0L -> "Resume"
        else -> "Start"
    }

    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = formatted,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(color = ColorProvider(if (p.activeFocusRunning) palette.success else palette.textSecondary), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(99.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatted,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 25.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = label,
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(palette.innerRadiusDp.dp)
                        .padding(vertical = 8.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(
                                color = ColorProvider(if (p.activeFocusRunning) palette.success else palette.accent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatted,
                        style = TextStyle(
                            color = ColorProvider(palette.textPrimary),
                            fontSize = if (isCompact) 22.sp else 28.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = label,
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.width(10.dp))
                // Active/paused Focus session is protected against accidental one-tap resets on the home screen;
                // tapping the timer opens Focus Studio for Finish/Discard controls.
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(99.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlanceDailyProgressContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    hideDetails: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "tasks")
    val done = s.completedIds.size
    val total = s.scheduledToday.size
    val remaining = (total - done).coerceAtLeast(0)
    val frac = s.completionPct / 100f
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = frac,
        palette = palette,
        sizePx = 152,
        centerText = "${s.completionPct}%"
    )
    val nextAction = s.scheduledToday.firstOrNull { it.id !in s.completedIds && it.id !in s.skippedHabitIds }?.name
        ?: s.todayTasks.firstOrNull { !it.isCompleted && "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }?.title
        ?: "All scheduled items complete"

    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = "$done/$total",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "$remaining left",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(44.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(64.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "$done/$total done",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (showSecondary) {
                    Text(
                        text = "$remaining remaining",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(if (isCompact) 50.dp else 66.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = "$done of $total completed",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                    if (showSecondary) {
                        Spacer(modifier = GlanceModifier.height(5.dp))
                        Text(
                            text = if (hideDetails) "$remaining items remaining" else "Next: $nextAction",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlanceTrackerContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    trackerOption: LauncherTrackerOption,
    hideDetails: Boolean,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openTrackersIntent = deepLinkIntent(context, openRoute)
    val tracker = s.trackersByKey[trackerOption.key]
    val rawValue = tracker?.let { s.trackerValuesToday[it.id] } ?: 0.0

    if (trackerOption == LauncherTrackerOption.WATER) {
        val frac = (s.hydrationCount.toFloat() / s.hydrationTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
        val vesselBmp = LauncherWidgetVisualRenderer.renderHydrationVesselBitmap(
            fraction = frac,
            palette = palette
        )
        val cupMl = s.prefs.waterCupSizeMl
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                Image(
                    provider = ImageProvider(vesselBmp),
                    contentDescription = stringResource(R.string.a11y_hydration_progress),
                    modifier = GlanceModifier.size(width = 36.dp, height = 50.dp).clickable(actionStartActivity(openTrackersIntent)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openTrackersIntent))) {
                Text(
                    text = "${s.hydrationCount * cupMl} ml",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 17.sp else 20.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (showSecondary) {
                    Text(
                        text = "${s.hydrationCount}/${s.hydrationTarget} cups (${cupMl}ml)",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
                if (sizeTier == LauncherWidgetSizeTier.STANDARD_4X2) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            val tid = s.waterTrackerId
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accent))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .then(
                        if (tid != null) {
                            GlanceModifier.clickable(
                                actionRunCallback<LogHydrationWidgetAction>(
                                    actionParametersOf(KEY_TRACKER_ID to tid)
                                )
                            )
                        } else {
                            GlanceModifier.clickable(actionStartActivity(openTrackersIntent))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ui_cup), style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold))
            }
        }
    } else {
        if (hideDetails) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity(openTrackersIntent)),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text(
                        text = trackerOption.label,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Text(stringResource(R.string.ui_details_masked_tap_to_view),
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
            return
        }
        val target = tracker?.dailyTarget ?: when (trackerOption) {
            LauncherTrackerOption.SLEEP -> 8.0
            else -> 5.0
        }
        val stepDelta = when (trackerOption) {
            LauncherTrackerOption.SLEEP -> 0.5
            else -> 1.0
        }
        val formattedVal = when (trackerOption) {
            LauncherTrackerOption.SLEEP -> String.format(Locale.US, "%.1f hrs", rawValue)
            LauncherTrackerOption.MOOD -> if (rawValue > 0) "${MoodEmojis.emojiFor(rawValue.roundToInt())} ${MoodEmojis.labelFor(rawValue.roundToInt())}" else "Not logged"
            else -> "${rawValue.roundToInt()}/${target.roundToInt()}"
        }
        val frac = (rawValue / target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openTrackersIntent))) {
                if (showSecondary) {
                    Text(
                        text = trackerOption.label,
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Text(
                    text = formattedVal,
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accent))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .then(
                        if (tracker != null) {
                            GlanceModifier.clickable(
                                actionRunCallback<LogTrackerStepWidgetAction>(
                                    actionParametersOf(
                                        KEY_TRACKER_ID to tracker.id,
                                        KEY_TRACKER_DELTA to stepDelta
                                    )
                                )
                            )
                        } else {
                            GlanceModifier.clickable(actionStartActivity(openTrackersIntent))
                        }
                    )
            ) {
                Text(
                    text = if (trackerOption == LauncherTrackerOption.SLEEP) "+0.5h" else "+1",
                    style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
