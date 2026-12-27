package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.time.DateLabels
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

internal fun GlanceWidgetShell(
    palette: LauncherWidgetPalette,
    config: LauncherWidgetConfig,
    sizeTier: LauncherWidgetSizeTier,
    openRoute: String,
    context: Context,
    headerActionText: String? = null,
    headerActionIntent: Intent? = null,
    content: @Composable () -> Unit
) {
    val spec = LauncherWidgetMetadata.specFor(config.kind)
    val openIntent = deepLinkIntent(context, openRoute)
    val centered = spec.supportsAlignment &&
        LauncherWidgetContentAlignment.fromKey(config.contentAlignment) == LauncherWidgetContentAlignment.CENTER
    val contentPad = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 9.dp else 12.dp
    val showTitleRow = config.showTitle && !config.minimalMode && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1

    @Composable
    fun PaddedContent(modifier: GlanceModifier) {
        Column(modifier = modifier.padding(contentPad)) {
            if (showTitleRow) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (palette.edition == AppEdition.VERTEX || palette.edition == AppEdition.NEON) {
                        Box(
                            modifier = GlanceModifier
                                .size(6.dp)
                                .background(ColorProvider(palette.accent))
                                .cornerRadius(3.dp)
                        ) {}
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    Text(
                        text = spec.displayTitle,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = if (centered && headerActionText == null) GlanceModifier else GlanceModifier.defaultWeight()
                    )
                    if (headerActionText != null) {
                        Text(
                            text = headerActionText,
                            style = TextStyle(
                                color = ColorProvider(palette.accent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = if (headerActionIntent != null) {
                                GlanceModifier.clickable(actionStartActivity(headerActionIntent))
                            } else {
                                GlanceModifier
                            }
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(5.dp))
            }
            Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                content()
            }
        }
    }

    when {
        // 0% Fully Transparent: no container surface, fill, or border
        palette.isFullyTransparent -> {
            PaddedContent(GlanceModifier.fillMaxSize())
        }
        // Solid (>= 96%) with border: crisp 1dp native Glance border box
        palette.showBorder && palette.backgroundOpacity >= 0.96f -> {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.borderColor))
                    .cornerRadius(palette.cornerRadiusDp.dp)
                    .padding(1.dp)
            ) {
                PaddedContent(
                    GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.bgColor))
                        .cornerRadius((palette.cornerRadiusDp - 1).coerceAtLeast(6).dp)
                )
            }
        }
        // Translucent (1%..95%) with border: aspect-matched bitmap surface+hairline border avoids bleed-through
        palette.showBorder -> {
            val surfaceBmp = LauncherWidgetVisualRenderer.renderTranslucentSurfaceBitmap(palette, sizeTier)
            Box(modifier = GlanceModifier.fillMaxSize()) {
                Image(
                    provider = ImageProvider(surfaceBmp),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                PaddedContent(GlanceModifier.fillMaxSize())
            }
        }
        // Borderless (Solid or Translucent)
        else -> {
            PaddedContent(
                GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.bgColor))
                    .cornerRadius(palette.cornerRadiusDp.dp)
            )
        }
    }
}

/**
 * Clean 10-segment weighted progress bar for Glance (since Glance Row weights work cleanly per-child).
 */
@Composable
internal fun GlanceLinearProgress(
    fraction: Float,
    palette: LauncherWidgetPalette,
    heightDp: Int = 6
) {
    val pct = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
    val segCount = 10
    val filledSegs = ((pct + 4) / 10).coerceIn(0, segCount)
    val radius = if (palette.edition == AppEdition.VERTEX) 2.dp else 99.dp
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(ColorProvider(palette.trackBg))
            .cornerRadius(radius),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until segCount) {
            val active = i < filledSegs
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .background(ColorProvider(if (active) palette.accent else palette.trackBg))
            ) {}
        }
    }
}

@Composable
internal fun UniversalGlanceWidgetContent(
    config: LauncherWidgetConfig,
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    context: Context
) {
    val spec = LauncherWidgetMetadata.specFor(config.kind)
    val sizeTier = LauncherWidgetSizeTier.resolveFromDpSize(LocalSize.current, spec.supportedSizes)
    val density = LauncherWidgetContentDensity.fromKey(config.contentDensity)
    val isCompact = density == LauncherWidgetContentDensity.COMPACT ||
        (density == LauncherWidgetContentDensity.AUTO && sizeTier == LauncherWidgetSizeTier.COMPACT_2X1)
    val isDetailed = density == LauncherWidgetContentDensity.DETAILED ||
        sizeTier == LauncherWidgetSizeTier.TALL_2X4 ||
        sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4
    val hideDetails = LauncherWidgetPrivacyPolicy.resolveHideDetails(config, s.prefs)
    val showSecondary = config.showSecondaryInfo && !config.minimalMode
    val centered = spec.supportsAlignment &&
        LauncherWidgetContentAlignment.fromKey(config.contentAlignment) == LauncherWidgetContentAlignment.CENTER
    val trackerOpt = LauncherTrackerOption.fromKey(config.selectedTrackerKey)
    val selectedGoalForRoute = s.allGoals.firstOrNull { it.id == config.selectedGoalId } ?: s.allGoals.firstOrNull()

    val defaultRoute = when (config.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.LUMINA_BEST_TIME -> "insights/score"

        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.VERTEX_WEEK_STRIP,
        UniversalWidgetKind.NEON_WEEK_MATRIX,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE -> "insights/week"

        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU -> "insights/month"

        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> "focus"

        UniversalWidgetKind.GOALS_PROGRESS ->
            if (selectedGoalForRoute != null) "goal_detail/${selectedGoalForRoute.id}" else "goals"

        UniversalWidgetKind.JOURNAL_REFLECTION -> "journal"
        UniversalWidgetKind.CLASSIC_TODAY_INTENTION -> "daily_debrief"

        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> "calendar/${s.todayIso}"

        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> "trackers/${trackerOpt.key}"
        UniversalWidgetKind.STREAK_REWARDS_BADGE -> "ranks_rewards"
        UniversalWidgetKind.MOCHI_STREAK_FLAME -> "streak_details"

        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
        UniversalWidgetKind.VERTEX_HERO_RING,
        UniversalWidgetKind.NEON_PROGRESS_BENTO,
        UniversalWidgetKind.LUMINA_SUNRISE_RING,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> "tasks"
    }

    GlanceWidgetShell(
        palette = palette,
        config = config,
        sizeTier = sizeTier,
        openRoute = defaultRoute,
        context = context
    ) {
        when (config.kind) {
            UniversalWidgetKind.AURA_EXECUTION_SCORE,
            UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> GlanceExecutionScoreContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.AURA_STAT_TRIO,
            UniversalWidgetKind.NEON_TELEMETRY_STACK -> GlanceStatTrioContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.AURA_TOP_PRIORITIES,
            UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> GlanceChecklistContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                dataSource = LauncherWidgetDataSource.fromKey(config.dataSource),
                hideDetails = hideDetails,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
            UniversalWidgetKind.MOCHI_QUICK_FOCUS -> GlanceFocusContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
            UniversalWidgetKind.VERTEX_HERO_RING,
            UniversalWidgetKind.NEON_PROGRESS_BENTO,
            UniversalWidgetKind.LUMINA_SUNRISE_RING,
            UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> GlanceDailyProgressContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> GlanceTrackerContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                trackerOption = trackerOpt,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
            UniversalWidgetKind.VERTEX_WEEK_STRIP,
            UniversalWidgetKind.NEON_WEEK_MATRIX,
            UniversalWidgetKind.LUMINA_ENERGY_CURVE -> GlanceWeeklyContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.MOCHI_STREAK_FLAME -> GlanceStreakContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.STREAK_REWARDS_BADGE -> GlanceRankRewardsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.GOALS_PROGRESS -> GlanceGoalsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                selectedGoalId = config.selectedGoalId,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
            UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
            UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> GlanceScheduleAgendaContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isMultiDay = config.kind == UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
                remindersOnly = config.kind == UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS,
                hideDetails = hideDetails,
                context = context
            )

            UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> GlanceQuickActionsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                actionIds = config.selectedQuickActions,
                context = context
            )

            UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> GlanceMonthlyConsistencyContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.DISCIPLINE_HEATMAP,
            UniversalWidgetKind.VS_PAST_YOU -> GlanceDisciplineHeatmapContent(
                palette = palette,
                s = s,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context,
                weeks = LauncherHeatmapRange.resolveWeeks(
                    configuredWeeks = config.heatmapRangeWeeks,
                    availableWidthDp = sizeTier.previewDpSize.width.value.roundToInt()
                ),
                paletteKey = config.heatmapPaletteKey,
                habitId = config.heatmapHabitId
            )

            UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
            UniversalWidgetKind.JOURNAL_REFLECTION -> GlanceJournalIntentionContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                hideDetails = LauncherWidgetPrivacyPolicy.resolveJournalHideDetails(config, s.prefs),
                isIntention = config.kind == UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.LUMINA_BEST_TIME -> GlancePeakWindowContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )
        }
    }
}

@Composable
internal fun GlanceExecutionScoreContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    isDetailed: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val deltaText = if (s.scoreDelta >= 0) "+${s.scoreDelta}" else "${s.scoreDelta}"
    val deltaColor = if (s.scoreDelta >= 0) palette.success else palette.warning
    val openIntent = deepLinkIntent(context, openRoute)
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = s.executionScore / 100f,
        palette = palette,
        sizePx = 144,
        centerText = "${s.executionScore}"
    )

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
                        text = "${s.executionScore}",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "$deltaText vs last wk",
                            style = TextStyle(color = ColorProvider(deltaColor), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_execution_score),
                    modifier = GlanceModifier.size(44.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        LauncherWidgetSizeTier.WIDE_4X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.executionScore}",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    if (showSecondary) {
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            Text(
                                text = "${s.completedIds.size}/${s.scheduledToday.size} today",
                                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1
                            )
                            Text(
                                text = "$deltaText pts",
                                style = TextStyle(color = ColorProvider(deltaColor), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(5.dp))
                    }
                    GlanceLinearProgress(s.executionScore / 100f, palette)
                }
            }
        }

        else -> {
            Column(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${s.executionScore}",
                                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 30.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            if (showSecondary) {
                                Text(
                                    text = " /100",
                                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                                    maxLines = 1
                                )
                            }
                        }
                        if (!isCompact && showSecondary) {
                            Text(
                                text = "$deltaText vs last wk • ${s.currentStreak}d streak",
                                style = TextStyle(color = ColorProvider(deltaColor), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }
                    if (sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                        Image(
                            provider = ImageProvider(ringBmp),
                            contentDescription = stringResource(R.string.a11y_execution_score_ring),
                            modifier = GlanceModifier.size(56.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                if ((isDetailed || sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) && showSecondary) {
                    val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                        fractions = s.weekDayFractions,
                        todayIndex = s.weekTodayIndex,
                        palette = palette,
                        widthPx = 280,
                        heightPx = if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 116 else 72
                    )
                    Image(
                        provider = ImageProvider(barsBmp),
                        contentDescription = stringResource(R.string.a11y_7_day_cadence),
                        modifier = GlanceModifier.fillMaxWidth().height(if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 84.dp else 48.dp),
                        contentScale = ContentScale.FillBounds
                    )
                } else {
                    GlanceLinearProgress(s.executionScore / 100f, palette)
                }
            }
        }
    }
}

@Composable
internal fun GlanceStatTrioContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val stats = listOf(
        Triple("Score", "${s.executionScore}", palette.accent),
        Triple("Streak", "${s.currentStreak}d", palette.warning),
        Triple("Today", "${s.completedIds.size}/${s.scheduledToday.size}", palette.success)
    )
    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2) {
        Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
            stats.forEachIndexed { idx, (label, value, col) ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.surfaceColor))
                        .cornerRadius(palette.innerRadiusDp.dp)
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
                    Text(value, style = TextStyle(color = ColorProvider(col), fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
                if (idx < stats.lastIndex) Spacer(modifier = GlanceModifier.height(5.dp))
            }
        }
    } else {
        Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                stats.forEachIndexed { idx, (label, value, col) ->
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(value, style = TextStyle(color = ColorProvider(col), fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                        if (showSecondary) {
                            Text(label, style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp), maxLines = 1)
                        }
                    }
                    if (idx < stats.lastIndex) Spacer(modifier = GlanceModifier.width(6.dp))
                }
            }
            if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4 && showSecondary) {
                Spacer(modifier = GlanceModifier.height(10.dp))
                val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                    fractions = s.weekDayFractions,
                    todayIndex = s.weekTodayIndex,
                    palette = palette,
                    widthPx = 280,
                    heightPx = 110
                )
                Image(
                    provider = ImageProvider(barsBmp),
                    contentDescription = stringResource(R.string.a11y_weekly_chart),
                    modifier = GlanceModifier.fillMaxWidth().height(86.dp),
                    contentScale = ContentScale.FillBounds
                )
            }
        }
    }
}

@Composable
