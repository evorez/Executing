package `in`.evorez.executing.data.templates

import `in`.evorez.executing.domain.model.HabitType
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
    val scheduleDaysMask: Int = 0b1111111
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
            name = "Minimal Discipline",
            category = "Core",
            description = "Three high-leverage anchors to build daily momentum without clutter.",
            habits = listOf(
                TemplateHabitItem("Morning Sunlight & Hydration", "10 min outdoors + 500ml water", "Health", "sun", HabitType.BOOLEAN),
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
            id = "deep_work",
            name = "Deep Work",
            category = "Productivity",
            description = "Protect long cognitive blocks and minimize context switching.",
            habits = listOf(
                TemplateHabitItem("90-Min Deep Work Block", "Zero notifications, single objective", "Focus", "bolt", HabitType.DURATION, 90.0, "min"),
                TemplateHabitItem("Avoid Reactive Social Scrolling", "No feeds before 12:00", "Discipline", "shield", HabitType.AVOIDANCE),
                TemplateHabitItem("Shutdown Ritual", "Log progress and close open loops", "Planning", "check", HabitType.BOOLEAN)
            ),
            timeBlocks = listOf(
                TemplateTimeBlockItem("Deep Work I (Peak Cognitive)", "Deep Work", 8 * 60, 9 * 60 + 30),
                TemplateTimeBlockItem("Comms & Admin Batch", "Admin", 11 * 60 + 30, 12 * 60 + 15),
                TemplateTimeBlockItem("Deep Work II", "Deep Work", 13 * 60 + 30, 15 * 60)
            )
        ),
        StarterTemplate(
            id = "morning_routine",
            name = "Morning Routine",
            category = "Routine",
            description = "Calm, repeatable sequence to start every day intentionally.",
            habits = listOf(
                TemplateHabitItem("Drink 500ml Water", "Rehydrate immediately", "Health", "water", HabitType.NUMERICAL, 500.0, "ml"),
                TemplateHabitItem("10-Min Mobility or Walk", "Wake up body and joints", "Fitness", "run", HabitType.DURATION, 10.0, "min"),
                TemplateHabitItem("Mindfulness / Breathing", "Quiet mental reset", "Mindfulness", "lotus", HabitType.DURATION, 10.0, "min"),
                TemplateHabitItem("Confirm Top 3 Priorities", "Decide what matters before opening feeds", "Planning", "target", HabitType.BOOLEAN)
            ),
            createRoutineName = "Morning Routine"
        ),
        StarterTemplate(
            id = "evening_routine",
            name = "Evening Routine",
            category = "Routine",
            description = "Wind down deliberately and prepare tomorrow's execution.",
            habits = listOf(
                TemplateHabitItem("Dim Screens 45 Min Before Sleep", "Lower cognitive stimulation", "Health", "moon", HabitType.AVOIDANCE),
                TemplateHabitItem("Daily Debrief & Journal", "Capture lessons and clear mental clutter", "Reflection", "edit", HabitType.BOOLEAN),
                TemplateHabitItem("Set Tomorrow's Top 3", "Lock priorities tonight", "Planning", "target", HabitType.BOOLEAN),
                TemplateHabitItem("Read 15 Pages", "Screen-free wind-down", "Growth", "book", HabitType.NUMERICAL, 15.0, "pages")
            ),
            createRoutineName = "Evening Routine"
        ),
        StarterTemplate(
            id = "fitness",
            name = "Fitness",
            category = "Physical",
            description = "Sustainable strength, daily steps, hydration, and recovery.",
            habits = listOf(
                TemplateHabitItem("Strength or Conditioning", "Scheduled training session", "Fitness", "dumbbell", HabitType.DURATION, 45.0, "min", ScheduleType.SELECTED_WEEKDAYS, 0b0101010),
                TemplateHabitItem("Daily Steps", "Consistent baseline movement", "Fitness", "run", HabitType.NUMERICAL, 8000.0, "steps"),
                TemplateHabitItem("Hydration Target", "Track water intake", "Health", "water", HabitType.NUMERICAL, 2.5, "L"),
                TemplateHabitItem("Post-Workout Stretching", "Mobility & recovery", "Fitness", "lotus", HabitType.DURATION, 10.0, "min")
            ),
            createRoutineName = "Fitness Baseline"
        ),
        StarterTemplate(
            id = "learning_to_code",
            name = "Learning to Code",
            category = "Skill",
            description = "Daily deliberate practice, building projects, and documenting concepts.",
            habits = listOf(
                TemplateHabitItem("Code Practice", "Write real code, not just tutorials", "Engineering", "code", HabitType.DURATION, 45.0, "min"),
                TemplateHabitItem("Solve 1 Problem / Refactor", "Sharpen algorithmic or architecture thinking", "Engineering", "bolt", HabitType.BOOLEAN),
                TemplateHabitItem("Write Learning Note", "Summarize what broke and why it works", "Learning", "edit", HabitType.BOOLEAN)
            ),
            timeBlocks = listOf(
                TemplateTimeBlockItem("Coding Practice Block", "Engineering", 18 * 60, 19 * 60)
            ),
            createRoutineName = "Developer Practice"
        ),
        StarterTemplate(
            id = "digital_detox",
            name = "Digital Detox",
            category = "Clarity",
            description = "Reclaim attention from passive scrolling and fragmented focus.",
            habits = listOf(
                TemplateHabitItem("No Phone First 30 Min", "Start day without notifications", "Clarity", "shield", HabitType.AVOIDANCE),
                TemplateHabitItem("Avoid Unplanned Social Feeds", "Intentional usage only", "Clarity", "shield", HabitType.AVOIDANCE),
                TemplateHabitItem("Analog Reading or Walk", "Replace passive scroll with deliberate rest", "Mindfulness", "book", HabitType.DURATION, 20.0, "min")
            )
        ),
        StarterTemplate(
            id = "personal_growth",
            name = "Personal Growth",
            category = "Mastery",
            description = "Balanced daily habits across mind, skill, reading, and reflection.",
            habits = listOf(
                TemplateHabitItem("Read 20 Pages", "Compound knowledge daily", "Growth", "book", HabitType.NUMERICAL, 20.0, "pages"),
                TemplateHabitItem("Skill Deliberate Practice", "Invest 30 min in a core craft", "Mastery", "target", HabitType.DURATION, 30.0, "min"),
                TemplateHabitItem("Gratitude & Reflection", "Evening notebook entry", "Mindfulness", "edit", HabitType.BOOLEAN),
                TemplateHabitItem("Physical Movement", "20+ min brisk walk or training", "Health", "run", HabitType.DURATION, 20.0, "min")
            )
        )
    )
}
