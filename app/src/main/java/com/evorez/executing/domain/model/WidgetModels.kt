package com.evorez.executing.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WidgetScreenScope(val label: String) {
    HOME("Home"),
    TASKS("Tasks"),
    PLAN("Plan"),
    INSIGHTS("Insights")
}

@Serializable
enum class WidgetSize(
    val widthUnits: Int,
    val heightUnits: Int,
    val label: String,
    val shortLabel: String
) {
    SIZE_1X1(1, 1, "Small (1×1)", "1×1"),
    SIZE_2X1(2, 1, "Compact Wide (2×1)", "2×1"),
    SIZE_1X2(1, 2, "Compact Tall (1×2)", "1×2"),
    SIZE_2X2(2, 2, "Standard Square (2×2)", "2×2"),
    SIZE_2X3(2, 3, "Tall Detailed (2×3)", "2×3"),
    SIZE_2X4(2, 4, "Extended Detailed (2×4)", "2×4");

    val isFullWidth: Boolean get() = widthUnits >= 2
    val isExpandedLayout: Boolean get() = heightUnits >= 3
}

@Serializable
enum class WidgetCategory(val label: String) {
    PROGRESS("Progress"),
    HABITS_TASKS("Habits & Tasks"),
    CALENDAR_FOCUS("Calendar & Focus"),
    TRACKERS_INSIGHTS("Trackers & Insights"),
    PERSONAL("Personal")
}

@Serializable
enum class WidgetType(
    val title: String,
    val description: String,
    val category: WidgetCategory,
    val defaultSize: WidgetSize,
    val supportedSizes: Set<WidgetSize>,
    val allowMultiple: Boolean = false,
    val supportsCompactExpandedToggle: Boolean = true,
    val recommendedOn: Set<WidgetScreenScope> = setOf(WidgetScreenScope.HOME)
) {
    DAILY_PROGRESS(
        title = "Daily Progress",
        description = "Live completion percentage, ring, and breakdown",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    TODAYS_HABITS(
        title = "Today's Habits",
        description = "Interactive habit checklist for today",
        category = WidgetCategory.HABITS_TASKS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3, WidgetSize.SIZE_2X4),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.TASKS)
    ),
    TODAYS_TASKS(
        title = "Today's Tasks",
        description = "Actionable tasks due today with checkoff",
        category = WidgetCategory.HABITS_TASKS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3, WidgetSize.SIZE_2X4),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.TASKS)
    ),
    EXECUTION_SCORE(
        title = "Execution Score",
        description = "Weighted score across habits, priorities & reflection",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    CURRENT_STREAK(
        title = "Current Streak",
        description = "Your active unbroken daily momentum",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_1X2, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    BEST_STREAK(
        title = "Best Streak",
        description = "All-time longest habit streak record",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    WEEKLY_PROGRESS(
        title = "Weekly Progress",
        description = "7-day execution rate and daily bars",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS, WidgetScreenScope.HOME)
    ),
    MONTHLY_PROGRESS(
        title = "Monthly Progress",
        description = "Month-to-date completion summary",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    ANNUAL_PROGRESS(
        title = "Annual Progress",
        description = "Year-to-date active days and consistency",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    MINI_CALENDAR(
        title = "Mini Calendar",
        description = "Compact weekly strip with expandable monthly grid",
        category = WidgetCategory.CALENDAR_FOCUS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3, WidgetSize.SIZE_2X4),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.PLAN)
    ),
    DAILY_GRID(
        title = "Daily Grid",
        description = "7-day consistency matrix across habits",
        category = WidgetCategory.HABITS_TASKS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3, WidgetSize.SIZE_2X4),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS, WidgetScreenScope.TASKS)
    ),
    HEATMAP(
        title = "Heatmap",
        description = "Multi-week activity intensity map",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS, WidgetScreenScope.PLAN)
    ),
    FOCUS_TIMER(
        title = "Focus Timer",
        description = "Live focus session status and quick start",
        category = WidgetCategory.CALENDAR_FOCUS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.PLAN)
    ),
    FOCUS_SUMMARY(
        title = "Focus Summary",
        description = "Deep-work minutes and completed blocks",
        category = WidgetCategory.CALENDAR_FOCUS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS, WidgetScreenScope.HOME)
    ),
    GOALS(
        title = "Goals",
        description = "Active goals and milestone progress",
        category = WidgetCategory.PROGRESS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.PLAN)
    ),
    ROUTINES(
        title = "Routines",
        description = "Morning & evening routine readiness",
        category = WidgetCategory.HABITS_TASKS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.TASKS, WidgetScreenScope.PLAN)
    ),
    UPCOMING_PLANS(
        title = "Upcoming Plans",
        description = "Today's scheduled time blocks & timed habits",
        category = WidgetCategory.CALENDAR_FOCUS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.PLAN, WidgetScreenScope.HOME)
    ),
    TOP_THREE_PRIORITIES(
        title = "Top 3 Priorities",
        description = "Starred non-negotiable focus items",
        category = WidgetCategory.HABITS_TASKS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.TASKS)
    ),
    QUICK_ACTIONS(
        title = "Quick Actions",
        description = "Instant shortcuts for habits, focus & journal",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        supportsCompactExpandedToggle = true,
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.TASKS)
    ),
    DAILY_QUOTE(
        title = "Daily Quote",
        description = "Disciplined daily perspective & mantra",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME)
    ),
    JOURNAL_SHORTCUT(
        title = "Journal Shortcut",
        description = "Latest entry preview and quick reflection",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.PLAN)
    ),
    DAILY_DEBRIEF(
        title = "Daily Debrief",
        description = "End-of-day shutdown check-in status",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    MOOD_TRACKER(
        title = "Mood Tracker",
        description = "Quick 1–5 mood log & current state",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    SLEEP_TRACKER(
        title = "Sleep Tracker",
        description = "Logged sleep hours vs target",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    WATER_TRACKER(
        title = "Water Tracker",
        description = "Daily hydration progress & +1 tap",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.HOME)
    ),
    ENERGY_TRACKER(
        title = "Energy Tracker",
        description = "Daily energy level & quick check-in",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    SCREEN_TIME_TRACKER(
        title = "Screen Time Tracker",
        description = "Tracked digital screen time & trend",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    CUSTOM_TRACKER(
        title = "Personal Tracker",
        description = "Pin any personal tracker with live chart",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3),
        allowMultiple = true,
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.INSIGHTS)
    ),
    HABIT_CONSISTENCY(
        title = "Habit Consistency",
        description = "Top habits ranked by 14-day reliability",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_2X2,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2, WidgetSize.SIZE_2X3, WidgetSize.SIZE_2X4),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS)
    ),
    WEEKLY_REVIEW(
        title = "Weekly Review",
        description = "Latest reflection summary & review launcher",
        category = WidgetCategory.TRACKERS_INSIGHTS,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.INSIGHTS, WidgetScreenScope.PLAN)
    ),
    DATE_AND_TIME(
        title = "Date & Time",
        description = "Clean live clock, weekday & day counter",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1),
        supportsCompactExpandedToggle = false,
        recommendedOn = setOf(WidgetScreenScope.HOME)
    ),
    PERSONALIZED_GREETING(
        title = "Personalized Greeting",
        description = "Adaptive greeting, name & focus intention",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_2X1, WidgetSize.SIZE_2X2),
        recommendedOn = setOf(WidgetScreenScope.HOME)
    ),
    CUSTOM_TEXT(
        title = "Custom Note",
        description = "Your own pinned motto, rule or reminder",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_1X2, WidgetSize.SIZE_2X2),
        allowMultiple = true,
        recommendedOn = setOf(WidgetScreenScope.HOME, WidgetScreenScope.PLAN)
    ),
    DECORATIVE_SPACER(
        title = "Spacer",
        description = "Clean breathing room between widget groups",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_2X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_1X2),
        allowMultiple = true,
        supportsCompactExpandedToggle = false,
        recommendedOn = setOf(WidgetScreenScope.HOME)
    ),
    CUSTOM_IMAGE(
        title = "Personal Visual",
        description = "Display your profile or chosen inspiration card",
        category = WidgetCategory.PERSONAL,
        defaultSize = WidgetSize.SIZE_1X1,
        supportedSizes = setOf(WidgetSize.SIZE_1X1, WidgetSize.SIZE_2X1, WidgetSize.SIZE_1X2, WidgetSize.SIZE_2X2),
        allowMultiple = true,
        recommendedOn = setOf(WidgetScreenScope.HOME)
    )
}

@Serializable
data class WidgetInstanceOverrides(
    val customAccentHex: String? = null,
    val useGradientBackground: Boolean = false,
    val gradientStartHex: String? = null,
    val gradientEndHex: String? = null,
    val glassOpacityOverride: Float? = null,
    val cornerRadiusOverrideDp: Int? = null,
    val headingScaleOverride: Float? = null,
    val customTitle: String? = null,
    val customBody: String? = null,
    val trackerId: Long? = null,
    val styleVariant: String = "DEFAULT"
)

@Serializable
data class WidgetInstance(
    val id: String,
    val type: WidgetType,
    val size: WidgetSize = type.defaultSize,
    val isExpanded: Boolean = false,
    val orderIndex: Int = 0,
    val overrides: WidgetInstanceOverrides = WidgetInstanceOverrides()
)

@Serializable
data class UniversalWidgetWorkspaceConfig(
    /**
     * Key format: "${edition.name}::${screen.name}".
     * Presence of a key with an empty list explicitly records an intentionally cleared dashboard,
     * distinct from an uninitialized dashboard (key absent).
     */
    val layouts: Map<String, List<WidgetInstance>> = emptyMap(),
    val homeFeedOrders: Map<String, List<String>> = emptyMap(),
    val sharedLayoutAcrossThemes: Boolean = false,
    val recentlyUsedTypes: List<WidgetType> = emptyList(),
    val globalCardCornerRadiusDp: Int? = null,
    val customWallpaperHex: String? = null
)
