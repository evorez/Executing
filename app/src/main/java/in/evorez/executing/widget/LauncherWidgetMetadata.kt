package `in`.evorez.executing.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSize
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import kotlinx.serialization.Serializable

object LauncherWidgetMetadata {

    private val specsByKind: Map<UniversalWidgetKind, LauncherWidgetSpec> = mapOf(
        UniversalWidgetKind.AURA_EXECUTION_SCORE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_EXECUTION_SCORE,
            displayTitle = "Execution Score",
            shortSummary = "0–100 score, delta & weekly momentum",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true
        ),
        UniversalWidgetKind.AURA_STAT_TRIO to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_STAT_TRIO,
            displayTitle = "Today Summary",
            shortSummary = "Streak, 30-day rate & done count",
            categories = setOf(LauncherGalleryCategory.TODAY, LauncherGalleryCategory.PROGRESS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            )
        ),
        UniversalWidgetKind.AURA_TOP_PRIORITIES to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_TOP_PRIORITIES,
            displayTitle = "Top Priorities",
            shortSummary = "Starred Top 3 priorities & completion",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.TODAY, LauncherGalleryCategory.HABITS),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true,
            supportsDataSource = true,
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
            displayTitle = "Focus",
            shortSummary = "Live Focus timer with Start, Pause & Resume",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.FOCUS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
            displayTitle = "Daily Agenda",
            shortSummary = "Today & upcoming days schedule",
            categories = setOf(LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
            displayTitle = "Upcoming Schedule",
            shortSummary = "Time-aware blocks & next scheduled event",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true,
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
            displayTitle = "Today's Progress",
            shortSummary = "Completion ring, done vs scheduled & next action",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
            displayTitle = "Weekly Activity",
            shortSummary = "7-day momentum aligned to week start",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.PROGRESS),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true
        ),
        UniversalWidgetKind.MOCHI_STREAK_FLAME to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_STREAK_FLAME,
            displayTitle = "Current Streak",
            shortSummary = "Active streak, personal best & consistency",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.STREAKS_REWARDS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true
        ),
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
            displayTitle = "Habit Checklist",
            shortSummary = "Interactive pending-first habits & checkoff",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.HABITS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true,
            supportsDataSource = true,
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_QUICK_FOCUS to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_QUICK_FOCUS,
            displayTitle = "Focus Timer",
            shortSummary = "Session countdown, active label & controls",
            categories = setOf(LauncherGalleryCategory.FOCUS, LauncherGalleryCategory.QUICK_ACTIONS),
            defaultSize = LauncherWidgetSizeTier.COMPACT_2X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
            displayTitle = "Progress Meter",
            shortSummary = "Completed vs scheduled count & progress bar",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
            displayTitle = "Hydration & Trackers",
            shortSummary = "Water vessel or mood, sleep & energy logging",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.PERSONAL_TRACKERS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true,
            supportsTrackerPicker = true,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS to LauncherWidgetSpec(
            kind = UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS,
            displayTitle = "Upcoming Reminders",
            shortSummary = "Next pending habits with reminder times",
            categories = setOf(LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.HABITS),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4
            ),
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
            displayTitle = "Score Telemetry",
            shortSummary = "Execution score with 7-day cadence bars",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            )
        ),
        UniversalWidgetKind.VERTEX_HERO_RING to LauncherWidgetSpec(
            kind = UniversalWidgetKind.VERTEX_HERO_RING,
            displayTitle = "Completion Target",
            shortSummary = "Precision completion ring & remaining count",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.VERTEX_WEEK_STRIP to LauncherWidgetSpec(
            kind = UniversalWidgetKind.VERTEX_WEEK_STRIP,
            displayTitle = "Week Strip",
            shortSummary = "7-day aligned capsules with today state",
            categories = setOf(LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.HABITS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            )
        ),
        UniversalWidgetKind.NEON_PROGRESS_BENTO to LauncherWidgetSpec(
            kind = UniversalWidgetKind.NEON_PROGRESS_BENTO,
            displayTitle = "Daily Completion",
            shortSummary = "Focused percentage ring & remaining tasks",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.NEON_TELEMETRY_STACK to LauncherWidgetSpec(
            kind = UniversalWidgetKind.NEON_TELEMETRY_STACK,
            displayTitle = "Discipline Metrics",
            shortSummary = "Score, streak & daily completion counters",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.STREAKS_REWARDS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            )
        ),
        UniversalWidgetKind.NEON_WEEK_MATRIX to LauncherWidgetSpec(
            kind = UniversalWidgetKind.NEON_WEEK_MATRIX,
            displayTitle = "Week Matrix",
            shortSummary = "7-day completion matrix aligned to week start",
            categories = setOf(LauncherGalleryCategory.CALENDAR, LauncherGalleryCategory.PROGRESS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            )
        ),
        UniversalWidgetKind.LUMINA_ENERGY_CURVE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.LUMINA_ENERGY_CURVE,
            displayTitle = "Weekly Momentum",
            shortSummary = "7-day progress visualization & weekly rate",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.CALENDAR),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            )
        ),
        UniversalWidgetKind.LUMINA_BEST_TIME to LauncherWidgetSpec(
            kind = UniversalWidgetKind.LUMINA_BEST_TIME,
            displayTitle = "Peak Window",
            shortSummary = "Highest-output window from your real logs",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.FOCUS),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1
            )
        ),
        UniversalWidgetKind.LUMINA_SUNRISE_RING to LauncherWidgetSpec(
            kind = UniversalWidgetKind.LUMINA_SUNRISE_RING,
            displayTitle = "Daylight Progress",
            shortSummary = "Today's completion ring & remaining count",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.SQUARE_2X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS to LauncherWidgetSpec(
            kind = UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
            displayTitle = "Quick Actions",
            shortSummary = "One-tap Add Task, Focus, Water, Journal & Calendar",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.QUICK_ACTIONS, LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true,
            supportsQuickActionsPicker = true,
            supportsAlignment = false
        ),
        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY to LauncherWidgetSpec(
            kind = UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
            displayTitle = "Monthly Consistency",
            shortSummary = "30-day consistency, streak & total completions",
            categories = setOf(LauncherGalleryCategory.PROGRESS, LauncherGalleryCategory.STREAKS_REWARDS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            )
        ),
        UniversalWidgetKind.CLASSIC_TODAY_INTENTION to LauncherWidgetSpec(
            kind = UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
            displayTitle = "Today's Intention",
            shortSummary = "Privacy-safe daily intention & quick debrief",
            categories = setOf(LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.GOALS_PROGRESS to LauncherWidgetSpec(
            kind = UniversalWidgetKind.GOALS_PROGRESS,
            displayTitle = "Goals",
            shortSummary = "Selected goal progress & upcoming milestone",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.GOALS),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.TALL_2X4,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true,
            supportsGoalPicker = true,
            supportsAlignment = false,
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.JOURNAL_REFLECTION to LauncherWidgetSpec(
            kind = UniversalWidgetKind.JOURNAL_REFLECTION,
            displayTitle = "Journal",
            shortSummary = "Private by default with quick reflection shortcut",
            categories = setOf(LauncherGalleryCategory.TODAY, LauncherGalleryCategory.QUICK_ACTIONS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            supportsPrivacyOverride = true
        ),
        UniversalWidgetKind.STREAK_REWARDS_BADGE to LauncherWidgetSpec(
            kind = UniversalWidgetKind.STREAK_REWARDS_BADGE,
            displayTitle = "Rank & Rewards",
            shortSummary = "Earned emblem, current rank & milestone countdown",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.STREAKS_REWARDS),
            defaultSize = LauncherWidgetSizeTier.STANDARD_4X2,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.COMPACT_2X1,
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = true
        ),
        UniversalWidgetKind.DISCIPLINE_HEATMAP to LauncherWidgetSpec(
            kind = UniversalWidgetKind.DISCIPLINE_HEATMAP,
            displayTitle = "Discipline Heatmap",
            shortSummary = "28-day execution intensity grid & daily consistency pulse",
            categories = setOf(LauncherGalleryCategory.RECOMMENDED, LauncherGalleryCategory.PROGRESS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2,
                LauncherWidgetSizeTier.EXPANDED_4X4
            ),
            isRecommended = true
        ),
        UniversalWidgetKind.VS_PAST_YOU to LauncherWidgetSpec(
            kind = UniversalWidgetKind.VS_PAST_YOU,
            displayTitle = "Vs Past You",
            shortSummary = "7-day personal trajectory against your prior 7 days",
            categories = setOf(LauncherGalleryCategory.PROGRESS),
            defaultSize = LauncherWidgetSizeTier.WIDE_4X1,
            supportedSizes = listOf(
                LauncherWidgetSizeTier.SQUARE_2X2,
                LauncherWidgetSizeTier.WIDE_4X1,
                LauncherWidgetSizeTier.STANDARD_4X2
            ),
            isRecommended = false
        )
    )

    fun specFor(kind: UniversalWidgetKind): LauncherWidgetSpec =
        specsByKind[kind] ?: LauncherWidgetSpec(
            kind = kind,
            displayTitle = kind.title,
            shortSummary = kind.description,
            categories = setOf(LauncherGalleryCategory.TODAY),
            defaultSize = LauncherWidgetSizeTier.fromUniversalSize(kind.defaultSize),
            supportedSizes = kind.supportedSizes.map { LauncherWidgetSizeTier.fromUniversalSize(it) }
        )

    fun displayTitleFor(kind: UniversalWidgetKind): String = specFor(kind).displayTitle

    fun allSpecs(): List<LauncherWidgetSpec> = UniversalWidgetKind.entries.map { specFor(it) }
}

/**
 * Strictly isolated synthetic preview data for the Widget Gallery & Customization UI.
 * Never written to Room or PreferencesDataStore.
 */
object LauncherWidgetPreviewSamples {
    data class SyntheticPreviewState(
        val completionPct: Int = 75,
        val completedCount: Int = 6,
        val scheduledCount: Int = 8,
        val remainingCount: Int = 2,
        val executionScore: Int = 84,
        val scoreDelta: Int = 9,
        val currentStreak: Int = 24,
        val bestStreak: Int = 38,
        val weeklyRatePct: Int = 82,
        val consistency30Pct: Int = 79,
        val hydrationCount: Int = 5,
        val hydrationTarget: Int = 8,
        val cupSizeMl: Int = 250,
        val moodScore: Int = 4,
        val sleepHours: Double = 7.5,
        val energyScore: Int = 4,
        val focusRunning: Boolean = false,
        val focusTimeFormatted: String = "25:00",
        val focusProgress: Float = 0.62f,
        val focusLabel: String = "Deep Work Sprint",
        val rank: DisciplineRank = DisciplineRank.DISCIPLINED,
        val nextRank: DisciplineRank? = DisciplineRank.VANGUARD,
        val genuineQualifyingDays: Int = 44,
        val remainingDaysToNextRank: Int = 16,
        val goalTitle: String = "Ship Executing v2",
        val goalProgressPct: Int = 68,
        val goalNextMilestone: String = "Widget verification pass",
        val nextActionLabel: String = "Evening Run · 5 km",
        val bestTimeLabel: String = "6 AM – 9 AM",
        val samplePriorities: List<Triple<String, Boolean, String>> = listOf(
            Triple("Deep Work Block", true, "90m"),
            Triple("Evening Run", false, "3/5 km"),
            Triple("Read 20 Pages", false, "0/20 p")
        ),
        val sampleSchedule: List<Triple<String, String, Boolean>> = listOf(
            Triple("07:30 AM", "Morning Mobility", true),
            Triple("09:00 AM", "Deep Work Sprint", false),
            Triple("06:00 PM", "Strength Session", false)
        ),
        val weekFractions: List<Float> = listOf(1.0f, 0.85f, 1.0f, 0.65f, 1.0f, 0.75f, 0f)
    )

    val DEFAULT = SyntheticPreviewState()
}
