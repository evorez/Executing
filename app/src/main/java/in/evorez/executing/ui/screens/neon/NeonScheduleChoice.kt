package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.domain.model.ScheduleType

internal enum class NeonScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

internal enum class NeonGoalType(val label: String) {
    DURATION("Duration"),
    COUNT("Count"),
    NONE("None")
}

internal val NeonIconChoices = listOf(
    "laptop", "reading", "fitness", "mindfulness", "water", "sleep", "coding", "journal"
)

internal val NeonCategories = listOf(
    "Productivity", "Fitness", "Learning", "Mindfulness", "Hydration", "Sleep", "Work", "Discipline"
)

internal val NeonSwatches = listOf(
    "cyan" to Color(0xFF00F5D4),
    "magenta" to Color(0xFFFF00B8),
    "lime" to Color(0xFFB5FF00),
    "violet" to Color(0xFF8B35FF),
    "sapphire" to Color(0xFF00E5FF)
)
