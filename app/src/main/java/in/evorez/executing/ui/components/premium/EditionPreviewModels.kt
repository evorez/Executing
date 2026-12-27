package `in`.evorez.executing.ui.components.premium

import androidx.compose.runtime.Immutable
import `in`.evorez.executing.domain.model.AppEdition

@Immutable
data class EditionPreviewHabit(
    val id: String,
    val name: String,
    val category: String,
    val detail: String,
    val completedDetail: String,
    val iconKey: String,
    val completed: Boolean
)

@Immutable
data class EditionPreviewData(
    val edition: AppEdition,
    val isDark: Boolean,
    val dateLabel: String,
    val greeting: String,
    val executionScore: Int,
    val scoreDeltaLabel: String,
    val streakDays: Int,
    val bestStreakDays: Int,
    val completedCount: Int,
    val totalCount: Int,
    val focusMinutesToday: Int,
    val rankTitle: String,
    val highlights: List<String>,
    val weeklyTrend: List<Float>,
    val habits: List<EditionPreviewHabit>
) {
    val completionFraction: Float
        get() = if (totalCount <= 0) 0f else (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    val completionPercent: Int
        get() = (completionFraction * 100f).toInt()
}

/**
 * Isolated, deterministic sample dataset for Edition Home Previews.
 * Completely disconnected from Room, DataStore, Preferences, XP, Ranks,
 * Focus Timer, Launcher Widgets, or Notification schedulers.
 */
object EditionPreviewCatalog {

    val orderedEditions: List<AppEdition> = listOf(
        AppEdition.CLASSIC,
        AppEdition.VERTEX,
        AppEdition.NEON,
        AppEdition.LUMINA,
        AppEdition.MOCHI,
        AppEdition.AURA
    )

    fun defaultDarkFor(edition: AppEdition): Boolean = when (edition) {
        AppEdition.CLASSIC -> true
        AppEdition.VERTEX -> true
        AppEdition.NEON -> true
        AppEdition.LUMINA -> false
        AppEdition.MOCHI -> false
        AppEdition.AURA -> false
    }

    fun supportsLightDarkToggle(@Suppress("UNUSED_PARAMETER") edition: AppEdition): Boolean = true

    fun titleFor(edition: AppEdition): String = when (edition) {
        AppEdition.CLASSIC -> "Classic"
        AppEdition.VERTEX -> "Vertex"
        AppEdition.NEON -> "Neon"
        AppEdition.LUMINA -> "Lumina"
        AppEdition.MOCHI -> "Mochi"
        AppEdition.AURA -> "Aura"
    }

    fun tagFor(edition: AppEdition): String = when (edition) {
        AppEdition.CLASSIC -> "DEFAULT EDITION"
        AppEdition.VERTEX -> "EMERALD GLASS"
        AppEdition.NEON -> "CYBER HORIZON"
        AppEdition.LUMINA -> "SUNRISE FROST"
        AppEdition.MOCHI -> "SOFT 3D CLAY"
        AppEdition.AURA -> "ALABASTER FROST"
    }

    fun subtitleFor(edition: AppEdition): String = when (edition) {
        AppEdition.CLASSIC -> "Clean minimal focus · Crisp rings, structured cards & AMOLED contrast"
        AppEdition.VERTEX -> "Emerald glass cockpit · Execution Score bars, Top-3 focus & crisp telemetry"
        AppEdition.NEON -> "Cyber horizon HUD · Electric cyan-violet glow, summit artwork & streak grid"
        AppEdition.LUMINA -> "Pastel sunrise glass · Frosted refraction, soft horizon art & calm momentum"
        AppEdition.MOCHI -> "Tactile 3D clay · Pillow-soft lavender surfaces, mint badges & warm depth"
        AppEdition.AURA -> "Editorial alabaster frost · Modular dashboard widgets & 5-day habit matrix"
    }

    fun highlightsFor(edition: AppEdition): List<String> = when (edition) {
        AppEdition.CLASSIC -> listOf("Crisp Focus", "AMOLED Ready", "Clean Cards")
        AppEdition.VERTEX -> listOf("Execution Score", "Emerald Glass", "Top-3 Focus")
        AppEdition.NEON -> listOf("Cyber Glow", "Streak Matrix", "Summit HUD")
        AppEdition.LUMINA -> listOf("Sunrise Glass", "Pastel Frost", "Calm Flow")
        AppEdition.MOCHI -> listOf("3D Clay UI", "Mint Progress", "Soft Depth")
        AppEdition.AURA -> listOf("Widget Board", "5-Day Matrix", "Frost Silk")
    }

    private val baseHabits = listOf(
        EditionPreviewHabit(
            id = "preview_reading",
            name = "Morning Reading",
            category = "Reading",
            detail = "20 min · 14/20 pages",
            completedDetail = "20 min · Done",
            iconKey = "book",
            completed = true
        ),
        EditionPreviewHabit(
            id = "preview_hydration",
            name = "Hydration",
            category = "Health",
            detail = "1.5 / 2 L",
            completedDetail = "2.0 / 2 L · Done",
            iconKey = "water",
            completed = false
        ),
        EditionPreviewHabit(
            id = "preview_workout",
            name = "Strength Workout",
            category = "Fitness",
            detail = "30 min",
            completedDetail = "30 min · Done",
            iconKey = "workout",
            completed = true
        ),
        EditionPreviewHabit(
            id = "preview_study",
            name = "Deep Study",
            category = "Study",
            detail = "45 min · Block 2",
            completedDetail = "45 min · Done",
            iconKey = "code",
            completed = false
        ),
        EditionPreviewHabit(
            id = "preview_mindful",
            name = "Mindful Reset",
            category = "Mindfulness",
            detail = "15 min",
            completedDetail = "15 min · Done",
            iconKey = "medit",
            completed = true
        ),
        EditionPreviewHabit(
            id = "preview_review",
            name = "Evening Review",
            category = "Planning",
            detail = "10 min",
            completedDetail = "10 min · Done",
            iconKey = "journal",
            completed = true
        )
    )

    fun sampleData(
        edition: AppEdition,
        isDark: Boolean = defaultDarkFor(edition),
        toggledHabitIds: Set<String> = emptySet()
    ): EditionPreviewData {
        val resolvedHabits = baseHabits.map { item ->
            val flipped = item.id in toggledHabitIds
            val isCompleted = if (flipped) !item.completed else item.completed
            item.copy(completed = isCompleted)
        }
        val baseCompleted = baseHabits.count { it.completed }
        val completedCount = resolvedHabits.count { it.completed }
        val deltaDone = completedCount - baseCompleted
        val score = (84 + deltaDone * 4).coerceIn(48, 99)
        val deltaPoints = 6 + deltaDone * 4
        val deltaLabel = if (deltaPoints >= 0) "+$deltaPoints% vs last week" else "$deltaPoints% vs last week"

        return EditionPreviewData(
            edition = edition,
            isDark = isDark,
            dateLabel = "Friday · Today",
            greeting = when (edition) {
                AppEdition.CLASSIC -> "Today"
                AppEdition.VERTEX -> "Command"
                AppEdition.NEON -> "Protocol"
                AppEdition.LUMINA -> "Good morning"
                AppEdition.MOCHI -> "Today's flow"
                AppEdition.AURA -> "Studio"
            },
            executionScore = score,
            scoreDeltaLabel = deltaLabel,
            streakDays = 14,
            bestStreakDays = 21,
            completedCount = completedCount,
            totalCount = resolvedHabits.size,
            focusMinutesToday = 75 + (deltaDone.coerceAtLeast(0) * 15),
            rankTitle = "Vanguard",
            highlights = highlightsFor(edition),
            weeklyTrend = listOf(
                0.56f,
                0.68f,
                0.74f,
                0.62f,
                0.86f,
                0.78f,
                (0.84f + deltaDone * 0.05f).coerceIn(0.42f, 1f)
            ),
            habits = resolvedHabits
        )
    }
}
