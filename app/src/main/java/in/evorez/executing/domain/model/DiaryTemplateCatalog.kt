package `in`.evorez.executing.domain.model

import `in`.evorez.executing.data.db.DiaryTemplateEntity

data class DiaryBuiltInTemplate(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val defaultStyle: JournalStyle,
    val prompts: List<String>,
    val bodyTemplate: String,
    val isPremium: Boolean = false
)

object DiaryTemplateCatalog {
    val BUILT_IN_TEMPLATES: List<DiaryBuiltInTemplate> = listOf(
        DiaryBuiltInTemplate(
            id = "free_writing",
            name = "Free Writing",
            subtitle = "Unstructured blank page",
            category = "Core",
            defaultStyle = JournalStyle.FREE_WRITING,
            prompts = listOf(
                "What is occupying your mind right now?",
                "Write without editing for five quiet minutes."
            ),
            bodyTemplate = "",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "daily_reflection",
            name = "Daily Reflection",
            subtitle = "Balanced check-in for any hour",
            category = "Daily",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf("What defined today?", "One small win worth keeping."),
            bodyTemplate = "## Today's Highlights\n\n\n## What Stood Out\n\n\n## One Thing to Carry Forward\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "morning_pages",
            name = "Morning Pages",
            subtitle = "Clear mental fog before the day begins",
            category = "Daily",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf(
                "What would make today feel peaceful and meaningful?",
                "What single priority deserves your best energy?"
            ),
            bodyTemplate = "## Morning Clarity\n\n\n## Today's One Priority\n- \n\n## Energy & Mindset\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "evening_reflection",
            name = "Evening Reflection",
            subtitle = "Unwind and close the day gently",
            category = "Daily",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf("What can you let go of tonight?", "Who or what brought warmth today?"),
            bodyTemplate = "## How Today Felt\n\n\n## Moments of Calm\n\n\n## Letting Go Before Sleep\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "gratitude_journal",
            name = "Gratitude Journal",
            subtitle = "Notice three real things to appreciate",
            category = "Emotional",
            defaultStyle = JournalStyle.GRATITUDE,
            prompts = listOf("Name something ordinary that quietly helped you today."),
            bodyTemplate = "## Three Things I'm Grateful For\n1. \n2. \n3. \n\n## Why One of Them Mattered\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "dream_journal",
            name = "Dream Journal",
            subtitle = "Capture symbols before they fade",
            category = "Creative",
            defaultStyle = JournalStyle.FREE_WRITING,
            prompts = listOf("What colors, places, or feelings lingered on waking?"),
            bodyTemplate = "## Dream Fragments\n\n\n## Symbols & Mood\n\n\n## Waking Echo\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "personal_thoughts",
            name = "Personal Thoughts",
            subtitle = "Honest private processing",
            category = "Emotional",
            defaultStyle = JournalStyle.FREE_WRITING,
            prompts = listOf("What are you hesitant to say out loud?"),
            bodyTemplate = "## What's Truly On My Mind\n\n\n## What I Need Right Now\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "study_journal",
            name = "Study Journal",
            subtitle = "Active recall & synthesis notes",
            category = "Learning",
            defaultStyle = JournalStyle.LEARNING_NOTES,
            prompts = listOf("Explain the core concept in your own words."),
            bodyTemplate = "## Topic & Source\n\n\n## Key Ideas in Plain Words\n- \n\n## Open Questions\n- \n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "fitness_journal",
            name = "Fitness Journal",
            subtitle = "Movement, stamina & recovery",
            category = "Health",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf("How did your body feel before and after movement?"),
            bodyTemplate = "## Session & Movement\n\n\n## Energy & Recovery\n\n\n## Next Session Note\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "travel_diary",
            name = "Travel Diary",
            subtitle = "Places, sounds, meals & conversations",
            category = "Memories",
            defaultStyle = JournalStyle.FREE_WRITING,
            prompts = listOf("Describe a street, scent, or conversation you never want to forget."),
            bodyTemplate = "## Place & Atmosphere\n\n\n## Small Details Worth Keeping\n\n\n## Favorite Moment\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "reading_journal",
            name = "Reading Journal",
            subtitle = "Quotes, reactions & takeaways",
            category = "Learning",
            defaultStyle = JournalStyle.LEARNING_NOTES,
            prompts = listOf("Which line challenged or changed your thinking?"),
            bodyTemplate = "## Book & Chapter\n\n\n## Quote That Stayed With Me\n> \n\n## How I Can Apply This\n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "weekly_review",
            name = "Weekly Review",
            subtitle = "Zoom out across the last 7 days",
            category = "Review",
            defaultStyle = JournalStyle.WEEKLY_REVIEW,
            prompts = listOf("Where did your time match your values this week?"),
            bodyTemplate = "## Wins This Week\n- \n\n## Friction & Lessons\n- \n\n## Next Week's Focus\n- \n",
            isPremium = false
        ),
        DiaryBuiltInTemplate(
            id = "monthly_review",
            name = "Monthly Review",
            subtitle = "Patterns, shifts & milestones",
            category = "Review",
            defaultStyle = JournalStyle.WEEKLY_REVIEW,
            prompts = listOf("How are you different than at the start of this month?"),
            bodyTemplate = "## Theme of the Month\n\n\n## Milestones & Memories\n\n\n## Next Month's Direction\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "productivity_reflection",
            name = "Productivity Reflection",
            subtitle = "Deep focus & execution audit",
            category = "Work",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf("What created real leverage vs busywork today?"),
            bodyTemplate = "## Deep Work Completed\n\n\n## Distractions Observed\n\n\n## Adjustment for Tomorrow\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "letter_to_future_self",
            name = "Letter to Future Self",
            subtitle = "A timeless note across months or years",
            category = "Memories",
            defaultStyle = JournalStyle.FREE_WRITING,
            prompts = listOf("What do you hope your future self remembers about today?"),
            bodyTemplate = "Dear Future Me,\n\n\nWith patience,\n",
            isPremium = true
        ),
        DiaryBuiltInTemplate(
            id = "self_improvement_journal",
            name = "Self-Improvement Journal",
            subtitle = "Character, habits & honest growth",
            category = "Growth",
            defaultStyle = JournalStyle.DAILY_REFLECTION,
            prompts = listOf("Which habit or reaction are you practicing right now?"),
            bodyTemplate = "## Pattern I'm Observing\n\n\n## Better Response to Practice\n\n\n## Small Concrete Step\n",
            isPremium = true
        )
    )

    fun findBuiltIn(id: String?): DiaryBuiltInTemplate =
        BUILT_IN_TEMPLATES.firstOrNull { it.id == id } ?: BUILT_IN_TEMPLATES.first()

    fun toEntities(): List<DiaryTemplateEntity> = BUILT_IN_TEMPLATES.map {
        DiaryTemplateEntity(
            id = it.id,
            name = it.name,
            subtitle = it.subtitle,
            category = it.category,
            promptsJson = kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.serializer<String>()),
                it.prompts
            ),
            bodyTemplate = it.bodyTemplate,
            defaultStyleName = it.defaultStyle.name,
            isBuiltIn = true,
            isPremium = it.isPremium
        )
    }
}
