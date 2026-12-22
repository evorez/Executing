package `in`.evorez.executing.domain.model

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
    CLASSIC("Basic", "Clean minimal focus · Adaptive dark, light & system surfaces"),
    VERTEX("Vertex", "Special Edition · Emerald glass UI, execution score & discipline suite"),
    NEON("Neon", "Special Edition · Electric cyan-violet glass, summit art & streak calendar"),
    LUMINA("Lumina", "Special Edition · Pastel sunrise horizon, streak calendar & smart insights"),
    MOCHI("Mochi", "Special Edition · Soft 3D claymorphism, pastel lavender & tactile surfaces"),
    AURA("Aura", "Special Edition · Alabaster lavender frost, execution score & 5-day habit matrix")
}

fun migrateAppEdition(raw: String?): AppEdition = when (raw?.uppercase()) {
    "VERTEX" -> AppEdition.VERTEX
    "NEON" -> AppEdition.NEON
    "LUMINA" -> AppEdition.LUMINA
    "MOCHI" -> AppEdition.MOCHI
    "AURA" -> AppEdition.AURA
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
    "AMOLED", "OBSIDIAN_AMOLED", "EVOREZ_DARK", "PURPLE_TWILIGHT" -> BaseAppearance.AMOLED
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
    SAPPHIRE("Blue", "#2E7BFF"),
    OCEAN_BLUE("Ocean Blue", "#0EA5E9"),
    AMETHYST("Purple", "#9456FF"),
    ROSE_PINK("Pink", "#EC4899"),
    CRIMSON("Red", "#FF2E3B"),
    GOLDEN("Yellow", "#FFCA28"),
    LIME("Lime", "#7CFF1B"),
    EMERALD("Dark Green", "#15803D"),
    SUNSET_ORANGE("Orange", "#F97316"),
    INDIGO("Indigo", "#6366F1")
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
    COMFORTABLE("Comfortable"),
    SPACIOUS("Spacious")
}

@Serializable
enum class BossDifficulty(val label: String, val multiplier: Float, val subtitle: String) {
    CASUAL("Casual", 0.8f, "Relaxed weekly target"),
    STANDARD("Standard", 1.0f, "Balanced weekly opportunity"),
    HEROIC("Heroic", 1.25f, "Ambitious full-consistency push")
}

@Serializable
enum class MarkdownExportScope(val label: String) {
    SINGLE_ENTRY("Current Journal Entry"),
    DAILY_JOURNAL("Daily Journal"),
    DAILY_EXECUTION("Daily Execution Summary"),
    WEEKLY_REVIEW("Weekly Review"),
    MONTHLY_REVIEW("Monthly Review"),
    CUSTOM_RANGE("Custom Date Range"),
    ALL_JOURNALS("All Journal Entries"),
    HABIT_HISTORY("Habit History"),
    FOCUS_SUMMARY("Focus Summaries")
}

@Serializable
enum class GraphicsQuality(val label: String) {
    AUTO("Adaptive"),
    HIGH("Full Effects"),
    BALANCED("Balanced"),
    REDUCED("Lightweight")
}

@Serializable
enum class AnimationIntensity(val label: String, val storedFloat: Float, val subtitle: String) {
    OFF("Off", 0.0f, "Instant state updates, touch feedback preserved"),
    SUBTLE("Subtle", 0.5f, "Short fades, minimal movement, no decorative particles"),
    BALANCED("Balanced", 1.0f, "Refined natural transitions and edition personality"),
    EXPRESSIVE("Expressive", 1.5f, "Richer edition effects and enhanced milestone reactions");

    companion object {
        fun fromFloat(value: Float): AnimationIntensity = when {
            !value.isFinite() -> BALANCED
            value < 0f || value > 2.0f -> BALANCED
            value <= 0.1f -> OFF
            value < 0.75f -> SUBTLE
            value <= 1.25f -> BALANCED
            else -> EXPRESSIVE
        }
    }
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

@Serializable
enum class RewardType {
    BADGE,
    TEMPORARY_PREMIUM,
    PERMANENT_COSMETIC,
    TEMPORARY_EDITION,
    TEMPORARY_COSMETIC
}

@Serializable
enum class CosmeticCategory(val label: String) {
    PROFILE_FRAME("Profile Frame"),
    COMPLETION_EFFECT("Completion Effect"),
    BOSS_ENVIRONMENT("Boss Environment"),
    ACCENT_PALETTE("Accent Palette"),
    AURA("Signature Aura")
}

@Serializable
enum class RewardLifecycleStatus {
    LOCKED,
    EARNED,
    CLAIMABLE,
    PENDING_VERIFICATION,
    ACTIVE,
    EXPIRED,
    COMPLETED
}

@Serializable
enum class AccessTier(
    val rankOrder: Int,
    val displayName: String,
    val defaultAdsEnabled: Boolean
) {
    FREE(
        rankOrder = 0,
        displayName = "Free",
        defaultAdsEnabled = true
    ),
    PREMIUM_LITE(
        rankOrder = 1,
        displayName = "Premium Lite",
        defaultAdsEnabled = true
    ),
    FULL_PREMIUM(
        rankOrder = 2,
        displayName = "Full Premium",
        defaultAdsEnabled = false
    );

    fun isAtLeast(other: AccessTier): Boolean = this.rankOrder >= other.rankOrder
}

@Serializable
enum class RewardVerificationStatus {
    UNVERIFIED,
    LOCAL_MILESTONE_VERIFIED,
    PENDING_SERVER_VERIFICATION,
    TRUSTED_VERIFIED,
    REJECTED
}

@Serializable
enum class LuminaGlowStyle(val label: String) {
    WHITE("White"),
    ACCENT("Accent"),
    OFF("Off")
}

object MoodEmojis {
    val entries: List<Pair<Int, String>> = listOf(
        1 to "😞",
        2 to "🙁",
        3 to "😐",
        4 to "🙂",
        5 to "😁"
    )

    val descendingEntries: List<Pair<Int, String>> = entries.reversed()

    fun emojiFor(level: Int): String = when (level.coerceIn(1, 5)) {
        5 -> "😁"
        4 -> "🙂"
        3 -> "😐"
        2 -> "🙁"
        else -> "😞"
    }

    fun labelFor(level: Int): String = when (level.coerceIn(1, 5)) {
        5 -> "Great"
        4 -> "Good"
        3 -> "Neutral"
        2 -> "Low"
        else -> "Very low"
    }
}

@Serializable
enum class InboxSourceType(val label: String) {
    MANUAL("Typed"),
    SHARE("Shared"),
    QUICK_TILE("Quick Tile"),
    WIDGET("Widget"),
    SMART_PASTE("Smart Paste"),
    SHORTCUT("Shortcut")
}

@Serializable
enum class InboxItemKind(val label: String) {
    THOUGHT("Thought"),
    TASK_DRAFT("Task Draft"),
    READ_LATER("Read Later"),
    LINK("Link")
}

@Serializable
enum class QuickCaptureDestination(val label: String) {
    INBOX("Inbox"),
    TASK("Task"),
    JOURNAL("Journal"),
    READ_LATER("Read Later")
}

@Serializable
enum class ShareDefaultDestination(val label: String) {
    ASK("Always Ask"),
    INBOX("Save to Inbox"),
    TASK("Create Task"),
    JOURNAL("Save to Journal"),
    READ_LATER("Read Later")
}

@Serializable
enum class TimetableInputSource(val label: String) {
    IMAGE_GALLERY("Photo / Screenshot"),
    IMAGE_CAMERA("Camera"),
    TEXT_PASTE("Pasted Schedule"),
    MANUAL("Manual Grid")
}

