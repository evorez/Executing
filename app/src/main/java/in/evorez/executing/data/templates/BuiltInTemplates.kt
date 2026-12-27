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
    val isTopThree: Boolean = false,
    val colorKey: String = "ACCENT"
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

    val ENTREPRENEUR_PACK = StarterTemplate(
        id = "entrepreneur",
        name = "Entrepreneur",
        category = "Persona Pack",
        description = "High-leverage product building, customer outreach, cash-flow review, and strategic reading.",
        habits = listOf(
            TemplateHabitItem("Deep Build & Leverage Block", "Advance core product or client deliverable first", "Focus", "bolt", HabitType.DURATION, 60.0, "min", isTopThree = true, colorKey = "AMBER"),
            TemplateHabitItem("Customer Discovery & Outreach", "Connect with prospects, users, or partners", "Growth", "target", HabitType.NUMERICAL, 3.0, "outreaches", colorKey = "CORAL"),
            TemplateHabitItem("Metrics & Cash-Flow Check", "Review runway, sales, and top bottleneck", "Planning", "edit", HabitType.BOOLEAN, colorKey = "EMERALD"),
            TemplateHabitItem("Strategic Book Reading", "Read foundational business or craft insights", "Learning", "book", HabitType.DURATION, 20.0, "min", colorKey = "INDIGO")
        ),
        timeBlocks = listOf(
            TemplateTimeBlockItem("Founder Deep Build", "Deep Work", 8 * 60 + 30, 10 * 60)
        ),
        createRoutineName = "Founder Operating Loop"
    )

    val PROFESSIONAL_PACK = StarterTemplate(
        id = "professional",
        name = "Professional",
        category = "Persona Pack",
        description = "Protected priority execution, clean inbox batching, team alignment, and evening shutdown.",
        habits = listOf(
            TemplateHabitItem("Top Priority Deliverable First", "Finish highest-value work before reactive chat", "Work", "target", HabitType.DURATION, 45.0, "min", isTopThree = true, colorKey = "INDIGO"),
            TemplateHabitItem("Batched Inbox & Messages", "Clear email and Slack in two calm windows", "Work", "check", HabitType.DURATION, 20.0, "min", colorKey = "SKY"),
            TemplateHabitItem("Team Follow-Ups & Clarity", "Unblock peers and close open loops", "Communication", "edit", HabitType.BOOLEAN, colorKey = "EMERALD"),
            TemplateHabitItem("Workday Shutdown & Prep", "Write tomorrow's top 3 and close tabs cleanly", "Planning", "moon", HabitType.BOOLEAN, colorKey = "VIOLET")
        ),
        timeBlocks = listOf(
            TemplateTimeBlockItem("Priority Focus Window", "Focus", 9 * 60, 10 * 60)
        ),
        createRoutineName = "Pro Workday Rhythm"
    )

    val MINDFULNESS_PACK = StarterTemplate(
        id = "mindfulness",
        name = "Mindfulness",
        category = "Persona Pack",
        description = "Quiet morning stillness, screen-free movement, unhurried meals, and evening gratitude.",
        habits = listOf(
            TemplateHabitItem("Morning Breath & Stillness", "Sit quietly observing breath before checking feeds", "Mindfulness", "medit", HabitType.DURATION, 10.0, "min", isTopThree = true, colorKey = "EMERALD"),
            TemplateHabitItem("Screen-Free Outdoor Walk", "Walk attentively without podcasts or alerts", "Health", "run", HabitType.DURATION, 20.0, "min", colorKey = "SKY"),
            TemplateHabitItem("Unhurried Screen-Free Meal", "Eat slowly noticing taste and fullness cues", "Mindfulness", "water", HabitType.BOOLEAN, colorKey = "AMBER"),
            TemplateHabitItem("Evening Gratitude & Unwind", "Journal three quiet moments from today", "Mindfulness", "journal", HabitType.BOOLEAN, colorKey = "VIOLET")
        ),
        createRoutineName = "Calm Presence Loop"
    )

    val SELF_IMPROVEMENT_PACK = StarterTemplate(
        id = "self_improvement",
        name = "Self-Improvement",
        category = "Persona Pack",
        description = "Deliberate craft practice, daily book reading, physical vitality, and honest evening review.",
        habits = listOf(
            TemplateHabitItem("Deliberate Skill Practice", "Focused reps on a core personal craft", "Mastery", "bolt", HabitType.DURATION, 30.0, "min", isTopThree = true, colorKey = "VIOLET"),
            TemplateHabitItem("Read 20 Pages Nonfiction", "Compound mental models and practical wisdom", "Learning", "book", HabitType.NUMERICAL, 20.0, "pages", colorKey = "AMBER"),
            TemplateHabitItem("Daily Physical Vitality", "Strength, stretch, or brisk cardio session", "Fitness", "workout", HabitType.DURATION, 25.0, "min", colorKey = "CORAL"),
            TemplateHabitItem("Evening Integrity Journal", "Audit wins, slip-ups, and tomorrow's 1% fix", "Discipline", "journal", HabitType.BOOLEAN, colorKey = "EMERALD")
        ),
        timeBlocks = listOf(
            TemplateTimeBlockItem("Evening Growth & Reading", "Growth", 20 * 60, 20 * 60 + 45)
        ),
        createRoutineName = "Compounding Growth Stack"
    )

    val PERSONA_PACKS: List<StarterTemplate> = listOf(
        STUDENT_PACK,
        DEVELOPER_PACK,
        FITNESS_PACK,
        CREATOR_PACK,
        MINIMALIST_PACK,
        ENTREPRENEUR_PACK,
        PROFESSIONAL_PACK,
        MINDFULNESS_PACK,
        SELF_IMPROVEMENT_PACK
    )

    val ALL: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "minimal_discipline",
            name = "Discipline",
            category = "Core",
            description = "High-leverage daily anchors to build consistency and momentum without clutter.",
            habits = listOf(
                TemplateHabitItem("Morning Sunlight & Hydration", "10 min outdoors + 500ml water", "Health", "water", type = HabitType.BOOLEAN),
                TemplateHabitItem("Deep Focus Block", "Uninterrupted primary work", "Focus", "bolt", type = HabitType.DURATION, targetValue = 60.0, unit = "min"),
                TemplateHabitItem("Evening Reset", "Review day and prep top 3 for tomorrow", "Planning", "moon", type = HabitType.BOOLEAN)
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
        ENTREPRENEUR_PACK,
        PROFESSIONAL_PACK,
        MINDFULNESS_PACK,
        SELF_IMPROVEMENT_PACK,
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
