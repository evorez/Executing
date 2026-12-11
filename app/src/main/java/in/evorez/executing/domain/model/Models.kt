package `in`.evorez.executing.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate

@Serializable
enum class HabitType {
    BOOLEAN,
    NUMERICAL,
    DURATION,
    AVOIDANCE
}

@Serializable
enum class ScheduleType {
    DAILY,
    SELECTED_WEEKDAYS,
    WEEKLY_FREQUENCY,
    MONTHLY_FREQUENCY,
    EVERY_N_DAYS,
    CUSTOM
}

@Serializable
enum class HabitDayState {
    PENDING,
    COMPLETED,
    MISSED,
    PARTIALLY_COMPLETED,
    INTENTIONALLY_SKIPPED,
    NOT_SCHEDULED
}

@Serializable
enum class GoalHorizon {
    SHORT_TERM,
    MONTHLY,
    LONG_TERM,
    CUSTOM_MEASURABLE
}

@Serializable
enum class FocusModeType {
    STOPWATCH,
    COUNTDOWN,
    POMODORO
}

@Serializable
enum class FocusSessionPhase {
    WORK,
    SHORT_BREAK,
    LONG_BREAK
}

@Serializable
enum class JournalStyle(val displayName: String, val defaultPrompt: String) {
    FREE_WRITING("Free Writing", "What is on your mind right now?"),
    GRATITUDE("Gratitude", "Three concrete things you appreciate today:"),
    DAILY_REFLECTION("Daily Reflection", "How did your actions match your intentions today?"),
    LEARNING_NOTES("Learning Notes", "What concept or insight clicked today?"),
    PERSONAL_THOUGHTS("Personal Thoughts", "Capture an unfiltered thought worth revisiting:"),
    WEEKLY_REVIEW("Weekly Review", "What defined this week, and what deserves focus next?")
}

@Serializable
enum class BaseAppearance(val label: String, val subtitle: String) {
    OBSIDIAN_AMOLED("Obsidian AMOLED", "Pure black surface with razor-thin borders"),
    EVOREZ_DARK("Evorez Dark", "Balanced deep charcoal studio dark"),
    PAPER_LEDGER("Paper Ledger", "Warm editorial notebook paper"),
    PORCELAIN_WHITE("Porcelain White", "Minimal crisp light canvas"),
    SYSTEM("System", "Follow Android system dark or light mode")
}

@Serializable
enum class AccentPalette(val label: String, val hexPreview: String) {
    CRIMSON("Crimson", "#F34C55"),
    SAPPHIRE("Sapphire", "#659BFF"),
    AMETHYST("Amethyst", "#B292FF"),
    EMERALD("Emerald", "#42D6A0"),
    GOLDEN("Golden", "#E8C16D")
}

@Serializable
enum class FontChoice(val label: String, val tagline: String) {
    DEFAULT("Default · Inter", "Clean modern technical sans-serif"),
    NOTEBOOK("Notebook · Patrick Hand", "Warm handwritten notebook character"),
    EDITORIAL("Editorial · Source Serif 4", "Refined literary serif"),
    TERMINAL("Terminal · IBM Plex Mono", "Crisp monospace engineering grid"),
    NEO("Neo · Manrope", "Contemporary geometric minimalism")
}

@Serializable
enum class NavStyle(val label: String, val description: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent capsule with interactive optical lens"),
    MINIMAL_FLOATING("Minimal Floating", "Light crisp floating pill with spring indicator"),
    CLASSIC("Classic", "Grounded edge-to-edge navigation bar")
}

@Serializable
enum class CardDensity(val label: String) {
    COMPACT("Compact"),
    COMFORTABLE("Comfortable")
}

@Serializable
enum class GraphicsQuality(val label: String) {
    AUTO("Adaptive"),
    HIGH("Full Effects"),
    BALANCED("Balanced"),
    REDUCED("Lightweight")
}

@Serializable
data class HabitScheduleSpec(
    val type: ScheduleType = ScheduleType.DAILY,
    val weekdays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val targetPerPeriod: Int = 1,
    val intervalDays: Int = 2,
    val customDatesIso: Set<String> = emptySet(),
    val restWeekdays: Set<DayOfWeek> = emptySet()
)

@Serializable
data class ExecutionScoreWeights(
    val habitWeight: Int = 50,
    val priorityWeight: Int = 30,
    val reflectionWeight: Int = 20
) {
    val total: Int get() = habitWeight + priorityWeight + reflectionWeight
    fun normalized(): ExecutionScoreWeights {
        val sum = total.coerceAtLeast(1)
        val h = (habitWeight * 100) / sum
        val p = (priorityWeight * 100) / sum
        val r = 100 - h - p
        return ExecutionScoreWeights(h, p, r)
    }
}

@Serializable
data class ExecutionScoreBreakdown(
    val dateIso: String,
    val totalScore: Int?,
    val habitScore: Int?,
    val priorityScore: Int?,
    val reflectionScore: Int?,
    val scheduledHabitsCount: Int,
    val completedHabitsCount: Int,
    val prioritiesCount: Int,
    val completedPrioritiesCount: Int,
    val hasReflectionOrLog: Boolean,
    val explanation: String
)

data class ComebackSuggestion(
    val missedDaysCount: Int,
    val stalledHabitIds: List<Long>,
    val suggestedFocusHabitNames: List<String>,
    val suggestedTargetReductionPercent: Int,
    val headline: String,
    val rationale: String
)

data class TimeBlockOverlap(
    val firstBlockId: Long,
    val secondBlockId: Long,
    val firstTitle: String,
    val secondTitle: String,
    val overlapMinutes: Int
)

fun todayIso(): String = LocalDate.now().toString()
