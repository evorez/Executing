package com.evorez.executing.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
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
    ONCE,
    HOURLY,
    DAILY,
    SELECTED_WEEKDAYS,
    WEEKLY_FREQUENCY,
    MONTHLY_FREQUENCY,
    YEARLY,
    EVERY_N_DAYS,
    CUSTOM
}

@Serializable
enum class ReminderMode {
    NONE,
    NOTIFICATION,
    ALARM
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

@Serializable(with = AppEditionSerializer::class)
enum class AppEdition(val label: String, val subtitle: String) {
    CLASSIC("EXECUTING Classic", "Clean distraction-free execution workspace"),
    AURORA("Aurora", "Special Edition · Sunrise horizon UI, streak crests & trend analytics"),
    VERTEX("Vertex", "Special Edition · Obsidian-emerald glass UI, execution score & discipline suite"),
    OBSIDIAN("Obsidian", "Special Edition · Pure black AMOLED, royal purple & moonlit mountain visuals"),
    NEON("Neon", "Special Edition · Electric cyan-violet glass, summit art & streak calendar"),
    LUMINA("Lumina", "Special Edition · Pastel sunrise horizon, streak calendar & smart insights"),
    HALO("Halo", "Special Edition · Pearl-white & soft lavender, blue-purple gradients & mountain sunrise"),
    NOVA("Nova", "Special Edition · Bold purple-orange aurora, bento streaks & vivid glass pills"),
    GLACIER("Glacier", "Special Edition · Ice-blue & crisp periwinkle surfaces, structured analytics")
}

fun migrateAppEdition(raw: String?): AppEdition = when (raw?.uppercase()) {
    "AURORA", "STRIDE" -> AppEdition.AURORA
    "VERTEX" -> AppEdition.VERTEX
    "OBSIDIAN" -> AppEdition.OBSIDIAN
    "NEON" -> AppEdition.NEON
    "LUMINA" -> AppEdition.LUMINA
    "HALO" -> AppEdition.HALO
    "NOVA" -> AppEdition.NOVA
    "GLACIER" -> AppEdition.GLACIER
    else -> AppEdition.CLASSIC
}

object AppEditionSerializer : KSerializer<AppEdition> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("AppEdition", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: AppEdition) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): AppEdition =
        migrateAppEdition(decoder.decodeString())
}

@Serializable(with = BaseAppearanceSerializer::class)
enum class BaseAppearance(val label: String, val subtitle: String) {
    AMOLED("AMOLED", "True black background with refined charcoal surfaces"),
    WHITE("White", "Clean white canvas with crisp high-contrast ink"),
    SYSTEM("System", "Automatically follow Android light or dark mode")
}

fun migrateBaseAppearance(raw: String?): BaseAppearance = when (raw?.uppercase()) {
    "AMOLED", "OBSIDIAN_AMOLED", "EVOREZ_DARK", "STRIDE_PURPLE", "PURPLE_TWILIGHT" -> BaseAppearance.AMOLED
    "WHITE", "PORCELAIN_WHITE", "PAPER_LEDGER" -> BaseAppearance.WHITE
    "SYSTEM" -> BaseAppearance.SYSTEM
    else -> BaseAppearance.AMOLED
}

object BaseAppearanceSerializer : KSerializer<BaseAppearance> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("BaseAppearance", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: BaseAppearance) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): BaseAppearance {
        return migrateBaseAppearance(decoder.decodeString())
    }
}

@Serializable
enum class AccentPalette(val label: String, val hexPreview: String) {
    CRIMSON("Red", "#FF2E3B"),
    SAPPHIRE("Blue", "#2E7BFF"),
    AMETHYST("Purple", "#9456FF"),
    EMERALD("Green", "#18D46B"),
    GOLDEN("Yellow", "#FFCA28")
}

@Serializable
enum class FontChoice(val label: String, val tagline: String) {
    DEFAULT("Default", "Inter"),
    NOTEBOOK("Notebook", "Handwritten"),
    EDITORIAL("Serif", "Editorial"),
    TERMINAL("Mono", "Monospace"),
    NEO("Neo", "Geometric")
}

@Serializable
enum class JournalFontStyle(val label: String) {
    DEFAULT("Default"),
    SERIF("Serif"),
    MONO("Mono"),
    HANDWRITING("Handwriting")
}

@Serializable
enum class HapticIntensity(val label: String) {
    OFF("Off"),
    SUBTLE("Subtle"),
    STANDARD("Standard")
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
