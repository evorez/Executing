package `in`.evorez.executing.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.ui.graphics.vector.ImageVector

enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("tab_home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    HABITS("tab_habits", "Habits", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    PLANNER("tab_planner", "Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS("tab_stats", "Stats", Icons.Rounded.Analytics, Icons.Outlined.Analytics)
}

object Routes {
    const val ONBOARDING = "onboarding"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    fun habitDetail(habitId: Long) = "habit_detail/$habitId"

    const val DAILY_GRID = "daily_grid"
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

    const val SETTINGS = "settings"
    const val APPEARANCE_STUDIO = "appearance_studio"
    const val FONT_STUDIO = "font_studio"
    const val NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val BACKUP_RESTORE = "backup_restore"
    const val PRIVACY_SECURITY = "privacy_security"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
}
