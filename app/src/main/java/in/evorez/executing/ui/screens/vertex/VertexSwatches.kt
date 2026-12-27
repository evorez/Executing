package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.domain.model.ScheduleType

internal enum class VertexGoalKind(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

internal enum class VertexScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

internal data class VertexCategoryPreset(
    val name: String,
    val iconKey: String
)

internal val VertexCategories = listOf(
    VertexCategoryPreset("Discipline", "energy"),
    VertexCategoryPreset("Fitness", "training"),
    VertexCategoryPreset("Work", "work"),
    VertexCategoryPreset("Mindfulness", "meditation"),
    VertexCategoryPreset("Health", "water"),
    VertexCategoryPreset("Learning", "reading")
)

internal data class VertexSwatch(val key: String, val color: Color)

internal val VertexSwatches = listOf(
    VertexSwatch("ACCENT", Color(0xFF7CFF1B)),
    VertexSwatch("BLUE", Color(0xFF3B82F6)),
    VertexSwatch("RED", Color(0xFFEF4444)),
    VertexSwatch("GREEN", Color(0xFF10B981)),
    VertexSwatch("PINK", Color(0xFFEC4899)),
    VertexSwatch("AMBER", Color(0xFFF59E0B)),
    VertexSwatch("PURPLE", Color(0xFF8B5CF6)),
    VertexSwatch("CYAN", Color(0xFF06B6D4))
)
