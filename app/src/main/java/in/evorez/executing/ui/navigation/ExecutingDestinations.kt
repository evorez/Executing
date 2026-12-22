package `in`.evorez.executing.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate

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
    const val AUTH_GATE = "auth_gate"
    const val ONBOARDING = "onboarding"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    fun habitDetail(habitId: Long) = "habit_detail/$habitId"

    const val ROUTINES = "routines"
    const val GOALS = "goals"
    const val GOAL_DETAIL = "goal_detail/{goalId}"
    fun goalDetail(goalId: Long) = "goal_detail/$goalId"

    const val CALENDAR = "calendar"
    const val FOCUS = "focus"
    const val INBOX = "inbox"
    const val INBOX_REVIEW = "inbox_review"
    const val TIMETABLE_IMPORT = "timetable_import"
    const val JOURNAL = "journal"
    const val DAILY_DEBRIEF = "daily_debrief"
    const val TRACKERS = "trackers"
    const val TEMPLATES = "templates"
    const val WEEKLY_REVIEW = "weekly_review"
    const val WIDGET_INSIGHTS = "widget_insights"
    const val WIDGET_TASKS = "widget_tasks"

    const val LIBRARY = "library"
    const val LIBRARY_BOOK_DETAIL = "library_book/{bookId}"
    fun libraryBookDetail(bookId: String) = "library_book/$bookId"
    const val LIBRARY_READER = "library_reader/{bookId}?section={sectionId}&para={para}&offset={offset}"
    fun libraryReader(
        bookId: String,
        sectionId: String? = null,
        para: Int = 0,
        offset: Int = 0
    ): String {
        val sec = sectionId?.trim().orEmpty()
        return "library_reader/$bookId?section=$sec&para=${para.coerceAtLeast(0)}&offset=${offset.coerceAtLeast(0)}"
    }

    const val SETTINGS = "settings"
    const val RANKS_REWARDS = "ranks_rewards"
    const val STREAK_DETAILS = "streak_details"
    const val PREMIUM_PLANS = "premium_plans"
    const val APPEARANCE_STUDIO = "appearance_studio"
    const val HOMESCREEN_WIDGETS = "homescreen_widgets"
    const val FONT_STUDIO = "font_studio"
    const val NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val BACKUP_RESTORE = "backup_restore"
    const val ACCOUNT_CLOUD_BACKUP = "account_cloud_backup"
    const val PRIVACY_SECURITY = "privacy_security"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
}

sealed interface ValidatedDeepLink {
    data class Static(val route: String) : ValidatedDeepLink
    data class Calendar(val dateIso: String?) : ValidatedDeepLink
    data class Trackers(val trackerKey: String?) : ValidatedDeepLink
    data class GoalDetail(val goalId: Long) : ValidatedDeepLink
}

object DeepLinkValidator {
    private val TRACKER_KEY_REGEX = Regex("^[a-z0-9_]{1,48}$")
    private val MIN_CALENDAR_DATE = LocalDate.of(2000, 1, 1)
    private val MAX_CALENDAR_DATE = LocalDate.of(2100, 12, 31)

    private val ALLOWED_STATIC_ROUTES = setOf(
        "insights/score",
        "insights/week",
        "insights/month",
        "tasks",
        "focus",
        "add_task",
        "quick_capture",
        "inbox",
        "inbox_review",
        "smart_paste",
        "timetable_import",
        "journal",
        "daily_debrief",
        "goals",
        "ranks_rewards",
        "streak_details",
        "library"
    )

    fun sanitizeCalendarDateIso(rawDate: String?): String? {
        val trimmed = rawDate?.trim()?.takeIf { it.length in 8..10 } ?: return null
        val parsed = runCatching { LocalDate.parse(trimmed) }.getOrNull() ?: return null
        if (parsed.isBefore(MIN_CALENDAR_DATE) || parsed.isAfter(MAX_CALENDAR_DATE)) return null
        return parsed.toString()
    }

    fun sanitizeTrackerKey(rawKey: String?): String? {
        val trimmed = rawKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return trimmed.takeIf { TRACKER_KEY_REGEX.matches(it) }
    }

    fun sanitizeGoalId(rawId: String?): Long? {
        val id = rawId?.trim()?.toLongOrNull() ?: return null
        return id.takeIf { it > 0L }
    }

    fun parseRoute(rawRoute: String?): ValidatedDeepLink? {
        val route = rawRoute?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            route in ALLOWED_STATIC_ROUTES -> ValidatedDeepLink.Static(route)
            route == "calendar" -> ValidatedDeepLink.Calendar(null)
            route.startsWith("calendar/") ->
                ValidatedDeepLink.Calendar(sanitizeCalendarDateIso(route.removePrefix("calendar/")))
            route == "trackers" -> ValidatedDeepLink.Trackers(null)
            route.startsWith("trackers/") ->
                ValidatedDeepLink.Trackers(sanitizeTrackerKey(route.removePrefix("trackers/")))
            route.startsWith("goal_detail/") -> {
                val goalId = sanitizeGoalId(route.removePrefix("goal_detail/"))
                if (goalId != null) ValidatedDeepLink.GoalDetail(goalId) else ValidatedDeepLink.Static("goals")
            }
            else -> null
        }
    }
}
