package `in`.evorez.executing.data.templates

import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.serialization.Serializable

@Serializable
data class TemplateHabitItem(
    val name: String,
    val description: String = "",
    val category: String = "Discipline",
    val iconKey: String = "check",
    val type: HabitType = HabitType.BOOLEAN,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val scheduleDaysMask: Int = 0b1111111,
    val startTimeMinutes: Int? = null,
    val durationMinutes: Int = 30,
    val reminderMode: ReminderMode = ReminderMode.NONE,
    val reminderTimeMinutes: Int? = null,
    val isTopThree: Boolean = false
)

@Serializable
data class TemplateTimeBlockItem(
    val title: String,
    val category: String,
    val startMinutes: Int,
    val endMinutes: Int
)

@Serializable
data class StarterTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val habits: List<TemplateHabitItem>,
    val timeBlocks: List<TemplateTimeBlockItem> = emptyList(),
    val createRoutineName: String? = null
)

object BuiltInTemplates {
    val ALL: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "minimal_discipline",
            name = "Discipline",
            category = "Core",
            description = "High-leverage daily anchors to build consistency and momentum without clutter.",
            habits = listOf(
                TemplateHabitItem("Morning Sunlight & Hydration", "10 min outdoors + 500ml water", "Health", "water", HabitType.BOOLEAN),
                TemplateHabitItem("Deep Focus Block", "Uninterrupted primary work", "Focus", "bolt", HabitType.DURATION, 60.0, "min"),
                TemplateHabitItem("Evening Reset", "Review day and prep top 3 for tomorrow", "Planning", "moon", HabitType.BOOLEAN)
            ),
            timeBlocks = listOf(
                TemplateTimeBlockItem("Primary Deep Focus", "Deep Work", 9 * 60, 10 * 60),
                TemplateTimeBlockItem("Evening Reset", "Planning", 20 * 60 + 30, 21 * 60)
            )
        ),
        StarterTemplate(
            id = "student",
            name = "Student",
            category = "Academic",
            description = "Structured study cadence, active recall, and balanced rest.",
            habits = listOf(
                TemplateHabitItem("Active Recall Session", "Practice problems or flashcards", "Study", "book", HabitType.DURATION, 45.0, "min"),
                TemplateHabitItem("Review Lecture Notes", "Summarize key takeaways", "Study", "edit", HabitType.BOOLEAN),
                TemplateHabitItem("Read Non-Fiction / Textbooks", "Focused reading without phone", "Study", "book", HabitType.NUMERICAL, 20.0, "pages"),
                TemplateHabitItem("Sleep Before Midnight", "Consistent recovery window", "Health", "moon", HabitType.BOOLEAN)
            ),
            timeBlocks = listOf(
                TemplateTimeBlockItem("Morning Study Sprint", "Study", 8 * 60 + 30, 10 * 60),
                TemplateTimeBlockItem("Afternoon Problem Sets", "Study", 14 * 60, 15 * 60 + 30),
                TemplateTimeBlockItem("Evening Revision", "Review", 19 * 60, 19 * 60 + 45)
            ),
            createRoutineName = "Student Study Loop"
        ),
        StarterTemplate(
            id = "personal_growth",
            name = "Personal Growth",
            category = "Mastery",
            description = "Balanced daily tasks across mind, skill, reading, and reflection.",
            habits = listOf(
                TemplateHabitItem("Read 20 Pages", "Compound knowledge daily", "Growth", "book", HabitType.NUMERICAL, 20.0, "pages"),
                TemplateHabitItem("Skill Deliberate Practice", "Invest 30 min in a core craft", "Mastery", "target", HabitType.DURATION, 30.0, "min"),
                TemplateHabitItem("Gratitude & Reflection", "Evening notebook entry", "Mindfulness", "edit", HabitType.BOOLEAN),
                TemplateHabitItem("Physical Movement", "20+ min brisk walk or training", "Health", "run", HabitType.DURATION, 20.0, "min")
            )
        )
    )
}
