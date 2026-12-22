package `in`.evorez.executing.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BookCategory(val label: String) {
    DISCIPLINE_AND_HABITS("Discipline & Habits"),
    PRODUCTIVITY_AND_FOCUS("Productivity & Focus"),
    PSYCHOLOGY_AND_MINDSET("Psychology & Mindset"),
    MONEY_AND_SUCCESS("Money & Success"),
    PHILOSOPHY_AND_RELATIONSHIPS("Philosophy & Relationships")
}

@Serializable
enum class ReadingDepth(val label: String, val subtitle: String) {
    QUICK("Quick Read", "Core argument & key takeaways"),
    STANDARD("Standard Read", "Summary, concepts & real-life application"),
    DEEPER("Deeper Learning", "Full commentary, exercises & 7-day plan")
}

@Serializable
enum class BookSectionType(val code: String, val displayLabel: String) {
    ABOUT_BOOK("01", "About the Book"),
    ABOUT_AUTHOR("02", "About the Author"),
    WHAT_YOU_WILL_LEARN("03", "What You Will Learn"),
    BOOK_SUMMARY("04", "Book Summary"),
    KEY_CONCEPTS("05", "Key Concepts"),
    THEMATIC_INSIGHTS("06", "Thematic Insights"),
    REAL_LIFE_APPLICATION("07", "Real-Life Application"),
    COMMON_MISTAKES("08", "Common Mistakes"),
    CRITICAL_PERSPECTIVE("09", "Critical Perspective"),
    PRACTICAL_EXERCISES("10", "Practical Exercises"),
    SEVEN_DAY_PLAN("11", "Seven-Day Action Plan"),
    APPLY_TO_EXECUTING("12", "Apply to Executing"),
    PERSONAL_REFLECTION("13", "Personal Reflection"),
    KEY_TAKEAWAYS("14", "Key Takeaways"),
    FURTHER_READING("15", "Further Reading")
}

@Serializable
enum class RightsReviewStatus(val label: String, val requiresOwnerReviewBeforeCommercial: Boolean) {
    PUBLIC_DOMAIN_VERIFIED("Public Domain Edition Verified", false),
    PUBLIC_DOMAIN_VERIFY_EDITION("Public Domain — Verify Edition Before Commercial Use", true),
    COPYRIGHTED_COMMENTARY_OWNER_REVIEW("Original Commentary — Owner Rights Review Required", true)
}

@Serializable
data class BookCoverSpec(
    val motifKey: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val inkHex: Long,
    val titleStyleKey: String = "SERIF"
)

@Serializable
data class BookCatalogItem(
    val id: String,
    val contentVersion: Int = 1,
    val title: String,
    val subtitle: String = "",
    val author: String,
    val category: BookCategory,
    val publicationYear: String,
    val overview: String,
    val learningOutcomes: List<String>,
    val quickWordCount: Int = 0,
    val standardWordCount: Int = 0,
    val deeperWordCount: Int = 0,
    val coverSpec: BookCoverSpec,
    val rightsStatus: RightsReviewStatus,
    val isIntroFreeTierCandidate: Boolean = false
)

@Serializable
data class BookSection(
    val id: String,
    val sectionType: BookSectionType,
    val title: String,
    val minDepth: ReadingDepth,
    val paragraphs: List<String>
)

@Serializable
data class BookExercise(
    val id: String,
    val title: String,
    val instructions: String,
    val durationMinutes: Int = 10
)

@Serializable
data class BookSevenDayStep(
    val day: Int,
    val phaseLabel: String,
    val title: String,
    val action: String,
    val suggestedHabitTitle: String = title,
    val suggestedMinutes: Int = 15
)

@Serializable
enum class BookApplyActionType(val label: String) {
    HABIT("Habit"),
    TASK("Task"),
    FOCUS("Focus Session"),
    ROUTINE("Routine"),
    JOURNAL("Journal Reflection"),
    GOAL("Personal Goal")
}

@Serializable
data class BookApplyActionTemplate(
    val lessonKey: String,
    val sectionId: String,
    val lessonSummary: String,
    val actionType: BookApplyActionType,
    val suggestedName: String,
    val category: String,
    val emoji: String,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val suggestedMinutes: Int = 20,
    val scheduleHint: String = "Daily"
)

@Serializable
data class BookContent(
    val id: String,
    val contentVersion: Int = 1,
    val title: String,
    val subtitle: String = "",
    val author: String,
    val category: BookCategory,
    val publicationYear: String,
    val overview: String,
    val learningOutcomes: List<String>,
    val sections: List<BookSection>,
    val exercises: List<BookExercise> = emptyList(),
    val sevenDayPlan: List<BookSevenDayStep> = emptyList(),
    val applyActions: List<BookApplyActionTemplate> = emptyList(),
    val reflectionPrompts: List<String> = emptyList(),
    val takeaways: List<String> = emptyList(),
    val furtherReading: List<String> = emptyList(),
    val coverSpec: BookCoverSpec,
    val rightsStatus: RightsReviewStatus,
    val provenanceSummary: String = ""
) {
    fun sectionsForDepth(depth: ReadingDepth): List<BookSection> = when (depth) {
        ReadingDepth.QUICK -> sections.filter { it.minDepth == ReadingDepth.QUICK }
        ReadingDepth.STANDARD -> sections.filter {
            it.minDepth == ReadingDepth.QUICK || it.minDepth == ReadingDepth.STANDARD
        }
        ReadingDepth.DEEPER -> sections
    }

    fun wordCountForDepth(depth: ReadingDepth): Int =
        sectionsForDepth(depth).sumOf { sec ->
            countWords(sec.title) + sec.paragraphs.sumOf { countWords(it) }
        }

    companion object {
        private val WORD_REGEX = Regex("\\S+")
        fun countWords(text: String): Int = WORD_REGEX.findAll(text).count()
    }
}

enum class ReaderThemeId(
    val label: String,
    val paperHex: Long,
    val textHex: Long,
    val headingHex: Long,
    val secondaryTextHex: Long,
    val accentHex: Long,
    val highlightDefaultHex: Long,
    val glowHex: Long = 0xFF93C5FD,
    val isDark: Boolean = false,
    val supportsGlow: Boolean = false
) {
    SNOW("Snow", 0xFFFFFFFF, 0xFF171717, 0xFF0A0A0A, 0xFF525252, 0xFF2563EB, 0xFFFEF08A),
    PAPER("Paper", 0xFFF8F3E8, 0xFF29251F, 0xFF1A1612, 0xFF6B6257, 0xFF9A5B25, 0xFFFDE68A),
    VINTAGE("Vintage", 0xFFEAD9B8, 0xFF382B20, 0xFF241A11, 0xFF6A5745, 0xFF8B4513, 0xFFFCD34D),
    SEPIA("Sepia", 0xFFF0DFC1, 0xFF443424, 0xFF2D2013, 0xFF705B47, 0xFF92400E, 0xFFFDE047),
    AMOLED("AMOLED", 0xFF000000, 0xFFF2F2F2, 0xFFFFFFFF, 0xFFA1A1AA, 0xFF60A5FA, 0xFF854D0E, isDark = true),
    OBSIDIAN("Obsidian", 0xFF111317, 0xFFE4E6EB, 0xFFF8FAFC, 0xFF94A3B8, 0xFF38BDF8, 0xFF713F12, isDark = true),
    MIDNIGHT("Midnight", 0xFF0B1324, 0xFFDCE6F5, 0xFFF1F5F9, 0xFF93A5C4, 0xFF60A5FA, 0xFF1E3A8A, isDark = true),
    FOREST("Forest", 0xFFE4EDDF, 0xFF203326, 0xFF122117, 0xFF4E6755, 0xFF15803D, 0xFFBBF7D0),
    PINE("Deep Pine", 0xFF0E1B16, 0xFFE4EDDF, 0xFFA7F3D0, 0xFF9CB3A4, 0xFF34D399, 0xFF065F46, isDark = true),
    GLOW("Glow", 0xFF000000, 0xFFF1F3FF, 0xFFFFFFFF, 0xFFA5B4FC, 0xFF818CF8, 0xFF312E81, glowHex = 0xFF93C5FD, isDark = true, supportsGlow = true),
    CUSTOM("Custom", 0xFFF8F3E8, 0xFF29251F, 0xFF1A1612, 0xFF6B6257, 0xFF9A5B25, 0xFFFDE68A);

    companion object {
        fun fromId(raw: String?): ReaderThemeId =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PAPER
    }
}

@Serializable
data class CustomReaderTheme(
    val paperBgHex: Long = 0xFFF8F3E8,
    val textHex: Long = 0xFF29251F,
    val headingHex: Long = 0xFF1A1612,
    val highlightHex: Long = 0xFFFDE68A,
    val accentHex: Long = 0xFF9A5B25,
    val glowHex: Long = 0xFF93C5FD,
    val glowIntensity: Float = 0f,
    val paperTextureIntensity: Float = 0.25f
)

enum class ReaderFontFamilyOption(val label: String) {
    DEFAULT("Default"),
    SERIF("Source Serif"),
    SANS("Inter Sans"),
    NOTEBOOK("Notebook"),
    MONO("IBM Mono");

    companion object {
        fun fromId(raw: String?): ReaderFontFamilyOption =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SERIF
    }
}

enum class ReaderPageAnimation(val label: String) {
    PAPER_TURN("Paper Turn"),
    SLIDE("Slide"),
    FADE("Fade"),
    NONE("None");

    companion object {
        fun fromId(raw: String?): ReaderPageAnimation =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PAPER_TURN
    }
}

enum class ReaderTextAlignOption(val label: String) {
    START("Left / Start"),
    JUSTIFY("Justified");

    companion object {
        fun fromId(raw: String?): ReaderTextAlignOption =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: START
    }
}

enum class HighlightColorOption(
    val label: String,
    val lightFillHex: Long,
    val darkFillHex: Long,
    val dotHex: Long
) {
    YELLOW("Yellow", 0x66FACC15, 0x55CA8A04, 0xFFEAB308),
    GREEN("Green", 0x554ADE80, 0x4D16A34A, 0xFF22C55E),
    BLUE("Blue", 0x5560A5FA, 0x4D2563EB, 0xFF3B82F6),
    PINK("Pink", 0x55F472B6, 0x4DDB2777, 0xFFEC4899),
    PURPLE("Purple", 0x55C084FC, 0x4D9333EA, 0xFFA855F7);

    companion object {
        fun fromKey(raw: String?): HighlightColorOption =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: YELLOW
    }
}

@Serializable
data class ReaderPreferencesState(
    val themeId: ReaderThemeId = ReaderThemeId.PAPER,
    val customTheme: CustomReaderTheme = CustomReaderTheme(),
    val fontFamily: ReaderFontFamilyOption = ReaderFontFamilyOption.SERIF,
    val fontSizeSp: Float = 18.5f,
    val fontWeight: Int = 400,
    val lineSpacingMultiplier: Float = 1.55f,
    val paragraphSpacingDp: Float = 14f,
    val horizontalMarginDp: Float = 24f,
    val textAlign: ReaderTextAlignOption = ReaderTextAlignOption.START,
    val pageAnimation: ReaderPageAnimation = ReaderPageAnimation.PAPER_TURN,
    val verticalScrollMode: Boolean = false,
    val directionRtl: Boolean = false,
    val brightnessOverride: Float = -1f,
    val keepScreenAwake: Boolean = false,
    val dailyGoalMinutes: Int = 10,
    val defaultDepth: ReadingDepth = ReadingDepth.STANDARD
)

enum class LibrarySortOrder(val label: String) {
    RECENTLY_OPENED("Recently Opened"),
    TITLE_ASC("Title A–Z"),
    PROGRESS_DESC("Reading Progress"),
    DURATION_ASC("Shortest Read")
}
