package `in`.evorez.executing.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector

enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("tab_home", "Home", ExecutingNavbarIcons.Home, ExecutingNavbarIcons.Home),
    TASKS("tab_tasks", "Tasks", ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits),
    STATS("tab_stats", "Insights", ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights)
}

object Routes {
    const val ONBOARDING = "onboarding"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    fun habitDetail(habitId: Long) = "habit_detail/$habitId"

    const val ROUTINES = "routines"
    const val GOALS = "goals"
    const val GOAL_DETAIL = "goal_detail/{goalId}"
    fun goalDetail(goalId: Long) = "goal_detail/$goalId"

    const val CALENDAR = "calendar"
    const val FOCUS = "focus"
    const val JOURNAL = "journal"
    const val DAILY_DEBRIEF = "daily_debrief"
    const val TRACKERS = "trackers"
    const val TEMPLATES = "templates"
    const val WEEKLY_REVIEW = "weekly_review"
    const val WIDGET_INSIGHTS = "widget_insights"
    const val WIDGET_TASKS = "widget_tasks"

    const val SETTINGS = "settings"
    const val RANKS_REWARDS = "ranks_rewards"
    const val STREAK_DETAILS = "streak_details"
    const val PREMIUM_PLANS = "premium_plans"
    const val APPEARANCE_STUDIO = "appearance_studio"
    const val HOMESCREEN_WIDGETS = "homescreen_widgets"
    const val FONT_STUDIO = "font_studio"
    const val NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val BACKUP_RESTORE = "backup_restore"
    const val PRIVACY_SECURITY = "privacy_security"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
}
