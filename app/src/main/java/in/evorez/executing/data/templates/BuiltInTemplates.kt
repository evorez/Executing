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
    val frequencyTarget: Int = 1,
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
    val STUDENT_PACK = StarterTemplate(
        id = "student",
        name = "Student",
        category = "Persona Pack",
        description = "Structured study cadence, active recall, reading, and sleep recovery.",
        habits = listOf(
            TemplateHabitItem("Active Recall Session", "Practice problems or flashcards", "Study", "book", HabitType.DURATION, 45.0, "min", isTopThree = true),
            TemplateHabitItem("Review Lecture Notes", "Summarize key takeaways", "Study", "edit", HabitType.BOOLEAN),
            TemplateHabitItem("Read Textbooks", "Focused reading without phone", "Study", "book", HabitType.NUMERICAL, 20.0, "pages"),
            TemplateHabitItem("Sleep Before Midnight", "Consistent recovery window", "Health", "moon", HabitType.BOOLEAN)
        ),
        timeBlocks = listOf(
            TemplateTimeBlockItem("Morning Study Sprint", "Study", 8 * 60 + 30, 10 * 60),
            TemplateTimeBlockItem("Evening Revision", "Review", 19 * 60, 19 * 60 + 45)
        ),
        createRoutineName = "Student Study Loop"
    )

    val DEVELOPER_PACK = StarterTemplate(
        id = "developer",
        name = "Developer",
        category = "Persona Pack",
        description = "Deep engineering blocks, code review, technical reading, and posture breaks.",
        habits = listOf(
            TemplateHabitItem("Deep Coding Sprint", "Uninterrupted build session", "Work", "laptop", HabitType.DURATION, 60.0, "min", isTopThree = true),
            TemplateHabitItem("Code Review & Ship", "Clean PRs and issue triage", "Work", "code", HabitType.BOOLEAN),
            TemplateHabitItem("Read Docs or Papers", "Keep engineering fundamentals sharp", "Learning", "book", HabitType.DURATION, 20.0, "min"),
            TemplateHabitItem("Posture & Mobility Reset", "Stretch wrists, neck, and back", "Health", "workout", HabitType.BOOLEAN)
        ),
        timeBlocks = listOf(
            TemplateTimeBlockItem("Deep Coding Block", "Deep Work", 9 * 60, 10 * 60 + 30)
        ),
        createRoutineName = "Dev Deep Work Stack"
    )

    val FITNESS_PACK = StarterTemplate(
        id = "fitness",
        name = "Fitness",
        category = "Persona Pack",
        description = "Training consistency, hydration targets, nutrition, and recovery sleep.",
        habits = listOf(
            TemplateHabitItem("Strength or Cardio Session", "Planned daily training", "Fitness", "workout", HabitType.DURATION, 40.0, "min", isTopThree = true),
            TemplateHabitItem("Daily Hydration", "Drink 8 glasses of water", "Health", "water", HabitType.NUMERICAL, 8.0, "cups"),
            TemplateHabitItem("Hit Protein Target", "Intentional whole-food meals", "Health", "target", HabitType.BOOLEAN),
            TemplateHabitItem("Evening Stretch & Wind-Down", "Mobility and 8h sleep prep", "Health", "moon", HabitType.BOOLEAN)
        ),
        createRoutineName = "Training & Recovery"
    )

    val CREATOR_PACK = StarterTemplate(
        id = "creator",
        name = "Creator",
        category = "Persona Pack",
        description = "Daily creation block, idea capture, publishing rhythm, and creative walk.",
        habits = listOf(
            TemplateHabitItem("Daily Create Block", "Write, design, or record before scrolling", "Creation", "edit", HabitType.DURATION, 45.0, "min", isTopThree = true),
            TemplateHabitItem("Capture 3 Ideas", "Log raw concepts in your notebook", "Creation", "bolt", HabitType.NUMERICAL, 3.0, "ideas"),
            TemplateHabitItem("Publish or Share Progress", "Ship one visible slice of work", "Growth", "target", HabitType.BOOLEAN),
            TemplateHabitItem("Phone-Free Walk", "Reset attention outdoors", "Mindfulness", "run", HabitType.DURATION, 20.0, "min")
        ),
        createRoutineName = "Creator Morning Flow"
    )

    val MINIMALIST_PACK = StarterTemplate(
        id = "minimalist",
        name = "Minimalist",
        category = "Persona Pack",
        description = "Three calm, high-leverage daily anchors with zero bloat.",
        habits = listOf(
            TemplateHabitItem("One Priority Win", "Finish the single thing that matters most", "Focus", "target", HabitType.BOOLEAN, isTopThree = true),
            TemplateHabitItem("10-Minute Tidy Reset", "Clear desk and digital clutter", "Discipline", "check", HabitType.DURATION, 10.0, "min"),
            TemplateHabitItem("Evening Read", "Wind down away from feeds", "Mindfulness", "book", HabitType.DURATION, 15.0, "min")
        )
    )

    val PERSONA_PACKS: List<StarterTemplate> = listOf(
        STUDENT_PACK,
        DEVELOPER_PACK,
        FITNESS_PACK,
        CREATOR_PACK,
        MINIMALIST_PACK
    )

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
        STUDENT_PACK,
        DEVELOPER_PACK,
        FITNESS_PACK,
        CREATOR_PACK,
        MINIMALIST_PACK,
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
