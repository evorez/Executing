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
