package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.domain.model.ScheduleType

internal enum class LuminaScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.SELECTED_WEEKDAYS),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

internal enum class LuminaGoalType(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

internal val LuminaIconChoices = listOf(
    "laptop", "water", "fitness", "reading", "sleep", "mindfulness", "coding", "journal"
)

internal val LuminaCategories = listOf(
    "Work & Productivity", "Health", "Fitness", "Learning", "Wellness", "Hydration", "Sleep", "Discipline"
)

internal val LuminaSwatches = listOf(
    "violet" to Color(0xFF7C3AED),
    "sky" to Color(0xFF3B82F6),
    "rose" to Color(0xFFEC4899),
    "emerald" to Color(0xFF34D399),
    "amber" to Color(0xFFFB923C)
)
