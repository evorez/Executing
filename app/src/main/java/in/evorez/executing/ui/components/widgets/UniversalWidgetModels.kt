package `in`.evorez.executing.ui.components.widgets

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetInstance
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetKind
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetLayoutStore
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetMode
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetSize
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicInteger

@Serializable
enum class WidgetOriginTheme(val label: String, val edition: AppEdition) {
    AURA("Aura", AppEdition.AURA),
    MOCHI("Mochi", AppEdition.MOCHI),
    VERTEX("Vertex", AppEdition.VERTEX),
    NEON("Neon", AppEdition.NEON),
    LUMINA("Lumina", AppEdition.LUMINA),
    CLASSIC("Classic", AppEdition.CLASSIC)
}

@Serializable
enum class WidgetCategory(val label: String) {
    PROGRESS("Progress"),
    HABITS("Habits"),
    FOCUS("Focus"),
    CALENDAR("Calendar"),
    GOALS("Goals"),
    PERSONAL_TRACKERS("Personal Trackers"),
    JOURNAL("Journal"),
    ANALYTICS("Analytics"),
    STREAKS_REWARDS("Streaks & Rewards"),
    QUICK_ACTIONS("Quick Actions")
}

@Serializable
enum class WidgetGraphStyle(val label: String) {
    BAR("Bars"),
    LINE("Curve"),
    RING("Ring")
}

@Serializable
enum class WidgetDataSource(val label: String) {
    ALL("All Active"),
    TOP_THREE("Top 3 Only"),
    TIMED("Scheduled Only"),
    HYDRATION("Hydration"),
    MOOD("Mood & Energy")
}

@Serializable
enum class UniversalWidgetSize(
    val label: String,
    val shortBadge: String,
    val columnSpan: Int,
    val minHeightDp: Int,
    val gridCols: Int,
    val gridRows: Int
) {
    SMALL("2×1 · Compact", "2×1", 1, 108, 2, 1),
    MEDIUM("2×2 · Standard", "2×2", 1, 146, 2, 2),
    WIDE("4×1 · Wide", "4×1", 2, 132, 4, 1),
    LARGE("4×2 · Large", "4×2", 2, 192, 4, 2),
    TALL("2×4 · Tall", "2×4", 1, 236, 2, 4),
    EXPANDED("4×4 · Expanded", "4×4", 2, 268, 4, 4);

    fun nextSize(allowed: List<UniversalWidgetSize> = entries): UniversalWidgetSize {
        val pool = if (allowed.isNotEmpty()) allowed else entries
        val idx = pool.indexOf(this)
        return if (idx < 0) pool.first() else pool[(idx + 1) % pool.size]
    }
}

@Serializable
enum class UniversalWidgetMode(val label: String) {
    COMPACT("Compact"),
    EXPANDED("Detailed");

    fun toggled(): UniversalWidgetMode = if (this == COMPACT) EXPANDED else COMPACT
}

@Serializable
enum class UniversalWidgetPlacement(
    val label: String,
    val shortLabel: String,
    val tabGroup: String,
    val description: String
) {
    HOME_TOP("Home · Above Schedule", "Above Schedule", "Home", "Pinned directly below the header on Home"),
    HOME_MIDDLE("Home · Inside Feed", "Inside Feed", "Home", "Blends cleanly inside the middle of Today"),
    HOME_BOTTOM("Home · Dashboard", "Home Dashboard", "Home", "Main customizable grid on Home"),
    HABITS_TOP("Tasks & Habits · Top", "Tasks & Habits", "Tasks", "Top widget board inside Tasks & Habits"),
    PLANNER_TOP("Planner & Calendar · Top", "Planner", "Planner", "Top widget board inside Planner & Calendar"),
    INSIGHTS_TOP("Insights & Status · Top", "Insights", "Insights", "Top widget board inside Insights & Status");

    fun nextPlacement(): UniversalWidgetPlacement {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Serializable
data class UniversalWidgetStyleConfig(
    val backgroundOpacity: Float = 1.0f,
    val glassIntensity: Float = 1.0f,
    val cornerRadiusDp: Int = 22,
    val showBorder: Boolean = true,
    val accentIntensity: Float = 1.0f,
    val showTitle: Boolean = true,
    val graphStyle: WidgetGraphStyle = WidgetGraphStyle.BAR,
    val dataSource: WidgetDataSource = WidgetDataSource.ALL
)

@Serializable
enum class UniversalWidgetKind(
    val title: String,
    val description: String,
    val origin: WidgetOriginTheme,
    val category: WidgetCategory,
    val defaultSize: UniversalWidgetSize = UniversalWidgetSize.WIDE,
    val supportedSizes: List<UniversalWidgetSize> = listOf(
        UniversalWidgetSize.SMALL,
        UniversalWidgetSize.MEDIUM,
        UniversalWidgetSize.WIDE,
        UniversalWidgetSize.LARGE
    )
) {
    // Aura widgets
    AURA_EXECUTION_SCORE(
        title = "Aura Execution Score",
        description = "0–100 score card with weekly delta pill & gradient meter",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.EXPANDED
        )
    ),
    AURA_STAT_TRIO(
        title = "Aura Stat Trio",
        description = "Streak, 30-day consistency & today completion pills",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(UniversalWidgetSize.WIDE, UniversalWidgetSize.LARGE)
    ),
    AURA_TOP_PRIORITIES(
        title = "Aura Priorities",
        description = "Top pinned habits & today tasks with live checkoff",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.HABITS,
        defaultSize = UniversalWidgetSize.LARGE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL,
            UniversalWidgetSize.EXPANDED
        )
    ),
    AURA_FOCUS_DISCIPLINE(
        title = "Focus & Discipline",
        description = "Quick Pomodoro launch & strict discipline mode toggle",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.FOCUS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    AURA_MULTI_DAY_TIMELINE(
        title = "Multi-Day Timeline",
        description = "Vertical multi-day spine with daily tasks & completion toggle",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.CALENDAR,
        defaultSize = UniversalWidgetSize.LARGE,
        supportedSizes = listOf(
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL,
            UniversalWidgetSize.EXPANDED
        )
    ),
    AURA_HOURLY_PLANNER_TIMELINE(
        title = "Hourly Capsule Timeline",
        description = "Time-blocked capsule spine with duration blocks & live time",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.CALENDAR,
        defaultSize = UniversalWidgetSize.LARGE,
        supportedSizes = listOf(
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL,
            UniversalWidgetSize.EXPANDED
        )
    ),

    // Mochi widgets
    MOCHI_CONSISTENCY_RING(
        title = "Consistency Target",
        description = "Daily & weekly consistency score with target ring",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    MOCHI_WEEKLY_ACTIVITY(
        title = "Weekly Activity",
        description = "7-day chart of daily completion momentum",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.EXPANDED
        )
    ),
    MOCHI_STREAK_FLAME(
        title = "Streak Flame",
        description = "Current active habit streak & best milestone",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.STREAKS_REWARDS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    MOCHI_TOP_PRIORITIES(
        title = "Mochi Priorities",
        description = "Starred high-leverage habits with quick checkmarks",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.HABITS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL
        )
    ),
    MOCHI_QUICK_FOCUS(
        title = "Quick Focus Timer",
        description = "Launch or monitor your Pomodoro focus sprint",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.FOCUS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    MOCHI_DAILY_PROGRESS(
        title = "Progress Meter",
        description = "Real-time daily completion count & progress bar",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    MOCHI_HYDRATION_PULSE(
        title = "Water & Trackers",
        description = "Quick daily hydration logging & wellness check",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.PERSONAL_TRACKERS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    MOCHI_UPCOMING_REMINDERS(
        title = "Upcoming Reminders",
        description = "Next scheduled habits with reminder times",
        origin = WidgetOriginTheme.MOCHI,
        category = WidgetCategory.CALENDAR,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL
        )
    ),

    // Vertex widgets
    VERTEX_EXECUTION_SCORE(
        title = "Vertex Score Pulse",
        description = "Execution score with 7-day sparkline bars",
        origin = WidgetOriginTheme.VERTEX,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    VERTEX_HERO_RING(
        title = "Target Lock Ring",
        description = "Precision completion ring with remaining count & streak",
        origin = WidgetOriginTheme.VERTEX,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    VERTEX_WEEK_STRIP(
        title = "Week Strip",
        description = "7-day completion status capsules at a glance",
        origin = WidgetOriginTheme.VERTEX,
        category = WidgetCategory.CALENDAR,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(UniversalWidgetSize.WIDE, UniversalWidgetSize.LARGE)
    ),

    // Neon widgets
    NEON_PROGRESS_BENTO(
        title = "Overdrive Ring",
        description = "Luminous completion ring & daily percentage",
        origin = WidgetOriginTheme.NEON,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    NEON_TELEMETRY_STACK(
        title = "Telemetry Summary",
        description = "Live Score, Streak & Done summary card",
        origin = WidgetOriginTheme.NEON,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    NEON_WEEK_MATRIX(
        title = "Week Matrix",
        description = "7-day completion matrix with status indicators",
        origin = WidgetOriginTheme.NEON,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(UniversalWidgetSize.WIDE, UniversalWidgetSize.LARGE)
    ),

    // Lumina widgets
    LUMINA_ENERGY_CURVE(
        title = "Energy Wave",
        description = "Smooth weekly momentum wave across 7 days",
        origin = WidgetOriginTheme.LUMINA,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.EXPANDED
        )
    ),
    LUMINA_BEST_TIME(
        title = "Peak Window",
        description = "Your optimal execution window across the day",
        origin = WidgetOriginTheme.LUMINA,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.MEDIUM,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE
        )
    ),
    LUMINA_SUNRISE_RING(
        title = "Sunrise Completion",
        description = "Warm completion ring & daily summary",
        origin = WidgetOriginTheme.LUMINA,
        category = WidgetCategory.PROGRESS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),

    // Classic widgets
    CLASSIC_QUICK_ACTIONS(
        title = "Quick Actions",
        description = "Fast-tap shortcuts for Focus, Habits, Goals & Water",
        origin = WidgetOriginTheme.CLASSIC,
        category = WidgetCategory.QUICK_ACTIONS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    CLASSIC_MONTHLY_CONSISTENCY(
        title = "Monthly Consistency",
        description = "30-day execution rate, streak & completion totals",
        origin = WidgetOriginTheme.CLASSIC,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    CLASSIC_TODAY_INTENTION(
        title = "Today's Intention",
        description = "Daily intention statement & grounding mantra",
        origin = WidgetOriginTheme.CLASSIC,
        category = WidgetCategory.JOURNAL,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),

    // Phase 3 dedicated category widgets
    GOALS_PROGRESS(
        title = "Active Goals",
        description = "Goal milestones, progress bars & target pace",
        origin = WidgetOriginTheme.AURA,
        category = WidgetCategory.GOALS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.TALL,
            UniversalWidgetSize.EXPANDED
        )
    ),
    JOURNAL_REFLECTION(
        title = "Journal & Reflection",
        description = "Privacy-safe reflection pulse & mood check-in",
        origin = WidgetOriginTheme.LUMINA,
        category = WidgetCategory.JOURNAL,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    STREAK_REWARDS_BADGE(
        title = "Rank & Milestones",
        description = "Current discipline rank, XP & next milestone progress",
        origin = WidgetOriginTheme.VERTEX,
        category = WidgetCategory.STREAKS_REWARDS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.SMALL,
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    ),
    DISCIPLINE_HEATMAP(
        title = "Discipline Heatmap",
        description = "28-day execution intensity grid & daily consistency pulse",
        origin = WidgetOriginTheme.CLASSIC,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE,
            UniversalWidgetSize.EXPANDED
        )
    ),
    VS_PAST_YOU(
        title = "Vs Past You",
        description = "7-day consistency, rate & focus trajectory against prior 7 days",
        origin = WidgetOriginTheme.CLASSIC,
        category = WidgetCategory.ANALYTICS,
        defaultSize = UniversalWidgetSize.WIDE,
        supportedSizes = listOf(
            UniversalWidgetSize.MEDIUM,
            UniversalWidgetSize.WIDE,
            UniversalWidgetSize.LARGE
        )
    )
}

@Serializable
data class UniversalWidgetInstance(
    val id: String,
    val kind: UniversalWidgetKind,
    val size: UniversalWidgetSize = kind.defaultSize,
    val mode: UniversalWidgetMode = UniversalWidgetMode.EXPANDED,
    val useOriginStyle: Boolean = true,
    val placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
    val style: UniversalWidgetStyleConfig = UniversalWidgetStyleConfig()
)

@Serializable
enum class WidgetLayoutPreset(val label: String, val subtitle: String) {
    MINIMAL("Minimal", "Clean essentials with breathing room"),
    BALANCED("Balanced", "Core score, priorities, focus & trackers"),
    PRODUCTIVITY("Productivity", "Priorities, timeline, focus & quick actions"),
    ANALYTICS("Analytics", "Scores, energy curve, activity & monthly consistency")
}

@Serializable
data class SavedWidgetLayoutPreset(
    val id: String,
    val name: String,
    val items: List<UniversalWidgetInstance>,
    val createdAtMs: Long = 0L
)

data class PackedWidgetRow(
    val widgets: List<UniversalWidgetInstance>,
    val startIndexInPlacement: Int
)

object UniversalWidgetLayoutStore {
    private val idCounter = AtomicInteger(100)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun generateWidgetId(kind: UniversalWidgetKind): String {
        val seq = idCounter.incrementAndGet()
        return "uw_${kind.name.lowercase()}_${System.currentTimeMillis() % 100000}_$seq"
    }

    fun defaultLayoutFor(edition: AppEdition): List<UniversalWidgetInstance> = when (edition) {
        AppEdition.AURA -> listOf(
            UniversalWidgetInstance("aura_score", UniversalWidgetKind.AURA_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_trio", UniversalWidgetKind.AURA_STAT_TRIO, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_priorities", UniversalWidgetKind.AURA_TOP_PRIORITIES, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_multi_timeline", UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_hourly_timeline", UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_focus_disc", UniversalWidgetKind.AURA_FOCUS_DISCIPLINE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_weekly", UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_progress", UniversalWidgetKind.MOCHI_DAILY_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_streak", UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_reminders", UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_energy", UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_week_strip", UniversalWidgetKind.VERTEX_WEEK_STRIP, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_monthly", UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.MOCHI -> MochiWidgetLayoutStore.defaultLayout().map { it.toUniversal() }
        AppEdition.VERTEX -> listOf(
            UniversalWidgetInstance("vtx_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("vtx_focus", UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.NEON -> listOf(
            UniversalWidgetInstance("neon_energy", UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("neon_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("neon_reminders", UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.LUMINA -> listOf(
            UniversalWidgetInstance("lum_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("lum_streak", UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.CLASSIC -> listOf(
            UniversalWidgetInstance("cls_weekly", UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_focus", UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
    }

    fun buildPreset(
        preset: WidgetLayoutPreset,
        edition: AppEdition
    ): List<UniversalWidgetInstance> {
        val followEdition = edition != AppEdition.MOCHI
        return when (preset) {
            WidgetLayoutPreset.MINIMAL -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_DAILY_PROGRESS), UniversalWidgetKind.MOCHI_DAILY_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_STREAK_FLAME), UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.SMALL, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_QUICK_FOCUS), UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.SMALL, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
            WidgetLayoutPreset.BALANCED -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_EXECUTION_SCORE), UniversalWidgetKind.AURA_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_TOP_PRIORITIES), UniversalWidgetKind.MOCHI_TOP_PRIORITIES, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_HYDRATION_PULSE), UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_QUICK_FOCUS), UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.GOALS_PROGRESS), UniversalWidgetKind.GOALS_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
            WidgetLayoutPreset.PRODUCTIVITY -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_TOP_PRIORITIES), UniversalWidgetKind.AURA_TOP_PRIORITIES, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_FOCUS_DISCIPLINE), UniversalWidgetKind.AURA_FOCUS_DISCIPLINE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.CLASSIC_QUICK_ACTIONS), UniversalWidgetKind.CLASSIC_QUICK_ACTIONS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE), UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.PLANNER_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS), UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HABITS_TOP)
            )
            WidgetLayoutPreset.ANALYTICS -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.VERTEX_EXECUTION_SCORE), UniversalWidgetKind.VERTEX_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY), UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.LUMINA_ENERGY_CURVE), UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.INSIGHTS_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY), UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.INSIGHTS_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.STREAK_REWARDS_BADGE), UniversalWidgetKind.STREAK_REWARDS_BADGE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
        }
    }

    fun decodeAllMap(raw: String?): Map<String, List<UniversalWidgetInstance>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<UniversalWidgetInstance>>>(raw)
        }.getOrElse { emptyMap() }
    }

    fun encodeAllMap(map: Map<String, List<UniversalWidgetInstance>>): String =
        runCatching { json.encodeToString(map) }.getOrDefault("")

    fun decodeSavedPresets(raw: String?): List<SavedWidgetLayoutPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SavedWidgetLayoutPreset>>(raw)
        }.getOrElse { emptyList() }
    }

    fun encodeSavedPresets(presets: List<SavedWidgetLayoutPreset>): String =
        runCatching { json.encodeToString(presets) }.getOrDefault("")

    fun decodeForEdition(settings: AppSettings, edition: AppEdition): List<UniversalWidgetInstance> {
        val map = decodeAllMap(settings.universalWidgetLayoutsJson)
        val stored = map[edition.name]
        if (stored != null) return ensureUniqueIds(stored)
        if (edition == AppEdition.MOCHI && settings.mochiWidgetLayoutJson.isNotBlank()) {
            return ensureUniqueIds(MochiWidgetLayoutStore.decode(settings.mochiWidgetLayoutJson).map { it.toUniversal() })
        }
        return defaultLayoutFor(edition)
    }

    fun hasUserSetWidgetsForEdition(settings: AppSettings, edition: AppEdition): Boolean {
        val map = decodeAllMap(settings.universalWidgetLayoutsJson)
        if (map.containsKey(edition.name)) {
            return map[edition.name].orEmpty().isNotEmpty()
        }
        if (edition == AppEdition.MOCHI && settings.mochiWidgetLayoutJson.isNotBlank()) {
            return MochiWidgetLayoutStore.decode(settings.mochiWidgetLayoutJson).isNotEmpty()
        }
        return false
    }

    fun encodeForEdition(
        settings: AppSettings,
        edition: AppEdition,
        items: List<UniversalWidgetInstance>
    ): AppSettings {
        val normalized = ensureUniqueIds(items)
        val nextMap = decodeAllMap(settings.universalWidgetLayoutsJson).toMutableMap()
        nextMap[edition.name] = normalized
        val nextUniversalJson = encodeAllMap(nextMap)
        val nextMochiJson = if (edition == AppEdition.MOCHI) {
            val mappedMochi = normalized.mapNotNull { it.toLegacyMochiOrNull() }
            if (mappedMochi.isNotEmpty()) MochiWidgetLayoutStore.encode(mappedMochi) else settings.mochiWidgetLayoutJson
        } else {
            settings.mochiWidgetLayoutJson
        }
        return settings.copy(
            universalWidgetLayoutsJson = nextUniversalJson,
            mochiWidgetLayoutJson = nextMochiJson
        )
    }

    fun ensureUniqueIds(items: List<UniversalWidgetInstance>): List<UniversalWidgetInstance> {
        val seen = HashSet<String>(items.size)
        return items.mapIndexed { idx, item ->
            if (item.id.isNotBlank() && seen.add(item.id)) {
                item
            } else {
                var candidate = "${item.id.ifBlank { "uw_${item.kind.name.lowercase()}" }}_$idx"
                while (!seen.add(candidate)) {
                    candidate = "${candidate}_x"
                }
                item.copy(id = candidate)
            }
        }
    }

    fun adaptResponsiveLayout(
        items: List<UniversalWidgetInstance>,
        availableColumns: Int = 2
    ): List<UniversalWidgetInstance> {
        val clampedCols = availableColumns.coerceAtLeast(1)
        return items.map { item ->
            if (item.size.columnSpan > clampedCols) {
                val fallback = item.kind.supportedSizes.firstOrNull { it.columnSpan <= clampedCols }
                    ?: UniversalWidgetSize.MEDIUM
                item.copy(size = fallback)
            } else {
                item
            }
        }
    }

    fun packWidgetGridRows(
        items: List<UniversalWidgetInstance>,
        maxColumns: Int = 2
    ): List<PackedWidgetRow> {
        val cols = maxColumns.coerceAtLeast(1)
        val rows = mutableListOf<PackedWidgetRow>()
        val pending = mutableListOf<UniversalWidgetInstance>()
        var spanAccum = 0
        var rowStart = 0
        items.forEachIndexed { idx, item ->
            val span = item.size.columnSpan.coerceIn(1, cols)
            if (spanAccum + span > cols && pending.isNotEmpty()) {
                rows += PackedWidgetRow(pending.toList(), rowStart)
                pending.clear()
                spanAccum = 0
                rowStart = idx
            }
            if (pending.isEmpty()) rowStart = idx
            pending += item
            spanAccum += span
            if (spanAccum >= cols) {
                rows += PackedWidgetRow(pending.toList(), rowStart)
                pending.clear()
                spanAccum = 0
            }
        }
        if (pending.isNotEmpty()) {
            rows += PackedWidgetRow(pending.toList(), rowStart)
        }
        return rows
    }

    fun forPlacement(
        items: List<UniversalWidgetInstance>,
        placement: UniversalWidgetPlacement
    ): List<UniversalWidgetInstance> = items.filter { it.placement == placement }

    fun reorder(
        items: List<UniversalWidgetInstance>,
        fromIndex: Int,
        toIndex: Int
    ): List<UniversalWidgetInstance> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return items
        }
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun reorderWithinPlacement(
        items: List<UniversalWidgetInstance>,
        placement: UniversalWidgetPlacement,
        fromSubIndex: Int,
        toSubIndex: Int
    ): List<UniversalWidgetInstance> {
        val indices = items.indices.filter { items[it].placement == placement }
        if (fromSubIndex !in indices.indices || toSubIndex !in indices.indices || fromSubIndex == toSubIndex) {
            return items
        }
        val fromGlobal = indices[fromSubIndex]
        val toGlobal = indices[toSubIndex]
        return reorder(items, fromGlobal, toGlobal)
    }

    fun moveWidgetById(
        items: List<UniversalWidgetInstance>,
        draggedId: String,
        targetId: String
    ): List<UniversalWidgetInstance> {
        if (draggedId == targetId) return items
        val fromIdx = items.indexOfFirst { it.id == draggedId }
        val toIdx = items.indexOfFirst { it.id == targetId }
        if (fromIdx < 0 || toIdx < 0) return items
        return reorder(items, fromIdx, toIdx)
    }

    fun resize(
        items: List<UniversalWidgetInstance>,
        id: String,
        targetSize: UniversalWidgetSize? = null
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) {
            val allowed = item.kind.supportedSizes
            val next = targetSize?.takeIf { it in allowed } ?: item.size.nextSize(allowed)
            item.copy(size = next)
        } else {
            item
        }
    }

    fun toggleMode(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(mode = item.mode.toggled()) else item
    }

    fun toggleOriginStyle(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(useOriginStyle = !item.useOriginStyle) else item
    }

    fun updateStyle(
        items: List<UniversalWidgetInstance>,
        id: String,
        transform: (UniversalWidgetStyleConfig) -> UniversalWidgetStyleConfig
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(style = transform(item.style)) else item
    }

    fun resetStyle(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(style = UniversalWidgetStyleConfig()) else item
    }

    fun setPlacement(
        items: List<UniversalWidgetInstance>,
        id: String,
        targetPlacement: UniversalWidgetPlacement
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(placement = targetPlacement) else item
    }

    fun replaceWidget(
        items: List<UniversalWidgetInstance>,
        id: String,
        newKind: UniversalWidgetKind,
        useOriginStyle: Boolean? = null
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) {
            val compatibleSize = if (item.size in newKind.supportedSizes) item.size else newKind.defaultSize
            item.copy(
                kind = newKind,
                size = compatibleSize,
                useOriginStyle = useOriginStyle ?: item.useOriginStyle
            )
        } else {
            item
        }
    }

    fun duplicateWidget(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> {
        val idx = items.indexOfFirst { it.id == id }
        if (idx < 0) return items
        val source = items[idx]
        val clone = source.copy(id = generateWidgetId(source.kind))
        val mutable = items.toMutableList()
        mutable.add(idx + 1, clone)
        return mutable
    }

    fun addWidget(
        items: List<UniversalWidgetInstance>,
        kind: UniversalWidgetKind,
        useOriginStyle: Boolean = true,
        placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
        size: UniversalWidgetSize = kind.defaultSize
    ): List<UniversalWidgetInstance> {
        val chosenSize = if (size in kind.supportedSizes) size else kind.defaultSize
        return items + UniversalWidgetInstance(
            id = generateWidgetId(kind),
            kind = kind,
            size = chosenSize,
            mode = UniversalWidgetMode.EXPANDED,
            useOriginStyle = useOriginStyle,
            placement = placement
        )
    }

    fun removeWidget(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.filterNot { it.id == id }
}

private fun MochiWidgetInstance.toUniversal(): UniversalWidgetInstance {
    val mappedKind = when (kind) {
        MochiWidgetKind.CONSISTENCY_RING -> UniversalWidgetKind.MOCHI_CONSISTENCY_RING
        MochiWidgetKind.WEEKLY_ACTIVITY -> UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY
        MochiWidgetKind.STREAK_FLAME -> UniversalWidgetKind.MOCHI_STREAK_FLAME
        MochiWidgetKind.TOP_PRIORITIES -> UniversalWidgetKind.MOCHI_TOP_PRIORITIES
        MochiWidgetKind.QUICK_FOCUS -> UniversalWidgetKind.MOCHI_QUICK_FOCUS
        MochiWidgetKind.DAILY_PROGRESS -> UniversalWidgetKind.MOCHI_DAILY_PROGRESS
        MochiWidgetKind.HYDRATION_PULSE -> UniversalWidgetKind.MOCHI_HYDRATION_PULSE
        MochiWidgetKind.UPCOMING_REMINDERS -> UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS
    }
    val mappedSize = when (size) {
        MochiWidgetSize.SMALL -> UniversalWidgetSize.SMALL
        MochiWidgetSize.MEDIUM -> UniversalWidgetSize.MEDIUM
        MochiWidgetSize.WIDE -> UniversalWidgetSize.WIDE
        MochiWidgetSize.LARGE -> UniversalWidgetSize.LARGE
    }
    val mappedMode = when (mode) {
        MochiWidgetMode.COMPACT -> UniversalWidgetMode.COMPACT
        MochiWidgetMode.EXPANDED -> UniversalWidgetMode.EXPANDED
    }
    return UniversalWidgetInstance(
        id = id,
        kind = mappedKind,
        size = mappedSize,
        mode = mappedMode,
        useOriginStyle = true
    )
}

private fun UniversalWidgetInstance.toLegacyMochiOrNull(): MochiWidgetInstance? {
    val mappedKind = when (kind) {
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING -> MochiWidgetKind.CONSISTENCY_RING
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY -> MochiWidgetKind.WEEKLY_ACTIVITY
        UniversalWidgetKind.MOCHI_STREAK_FLAME -> MochiWidgetKind.STREAK_FLAME
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> MochiWidgetKind.TOP_PRIORITIES
        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> MochiWidgetKind.QUICK_FOCUS
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> MochiWidgetKind.DAILY_PROGRESS
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> MochiWidgetKind.HYDRATION_PULSE
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> MochiWidgetKind.UPCOMING_REMINDERS
        else -> return null
    }
    val mappedSize = when (size) {
        UniversalWidgetSize.SMALL -> MochiWidgetSize.SMALL
        UniversalWidgetSize.MEDIUM, UniversalWidgetSize.TALL -> MochiWidgetSize.MEDIUM
        UniversalWidgetSize.WIDE -> MochiWidgetSize.WIDE
        UniversalWidgetSize.LARGE, UniversalWidgetSize.EXPANDED -> MochiWidgetSize.LARGE
    }
    val mappedMode = when (mode) {
        UniversalWidgetMode.COMPACT -> MochiWidgetMode.COMPACT
        UniversalWidgetMode.EXPANDED -> MochiWidgetMode.EXPANDED
    }
    return MochiWidgetInstance(
        id = id,
        kind = mappedKind,
        size = mappedSize,
        mode = mappedMode
    )
}
