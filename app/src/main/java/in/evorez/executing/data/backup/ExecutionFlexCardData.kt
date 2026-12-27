package `in`.evorez.executing.data.backup

import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.model.AppEdition
import java.time.LocalDate

enum class FlexCardFormat(
    val widthPx: Int,
    val heightPx: Int,
    val label: String,
    val dimensionsLabel: String
) {
    STORY(1080, 1920, "Story (9:16)", "1080 × 1920"),
    SQUARE(1080, 1080, "Square (1:1)", "1080 × 1080"),
    PORTRAIT(1080, 1350, "Portrait (4:5)", "1080 × 1350")
}

enum class FlexCardCategory(
    val label: String,
    val badge: String,
    val defaultHeadline: String
) {
    STREAK_MILESTONE("Streak Milestone", "STREAK MILESTONE", "Unbroken Momentum"),
    WEEKLY_RECAP("Weekly Recap", "WEEKLY EXECUTION", "7-Day Discipline Report"),
    MONTHLY_RECAP("Monthly Recap", "MONTHLY EXECUTION", "30-Day Consistency"),
    VS_PAST_YOU("Vs Past You", "PERSONAL BEST DELTA", "Outperforming Past Self"),
    FOCUS_MILESTONE("Focus Milestone", "DEEP FOCUS", "Locked-In Hours"),
    RANK_ACHIEVEMENT("Rank Milestone", "DISCIPLINE RANK", "Earned Progression"),
    PERFECT_DAY("Perfect Day", "100% EXECUTION", "Clean Sweep Today")
}

enum class FlexThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED")
}

/**
 * Privacy-first Execution Flex Card payload.
 * Intentionally excludes journal entries, notes, tracker private fields, and app-usage / distraction logs.
 * Habit names are hidden by default ([showHabitNames] = false).
 */
data class ExecutionFlexCardData(
    val category: FlexCardCategory = FlexCardCategory.WEEKLY_RECAP,
    val edition: AppEdition = AppEdition.CLASSIC,
    val themeMode: FlexThemeMode = FlexThemeMode.DARK,
    val customAccentArgb: Int? = null,
    val showHabitNames: Boolean = false,
    val showExactCounts: Boolean = true,
    val showRankAndXp: Boolean = true,
    val displayName: String = "",
    val showQuote: Boolean = false,
    val quoteText: String = "",
    val showBranding: Boolean = true,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklyRatePercent: Int = 0,
    val monthlyRatePercent: Int = 0,
    val vsPastYouDeltaLabel: String = "+0%",
    val vsPastYouPeriodLabel: String = "This Week vs Last Week",
    val totalFocusMinutes: Int = 0,
    val todayCompletedCount: Int = 0,
    val todayScheduledCount: Int = 0,
    val rank: DisciplineRank = DisciplineRank.UNRANKED,
    val totalXp: Int = 0,
    val level: Int = 1,
    val optionalHabitLabels: List<String> = emptyList(),
    val dateIso: String = LocalDate.now().toString()
)

internal data class FlexVisualPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val cardFill: Int,
    val cardStroke: Int,
    val chipFill: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int
)
