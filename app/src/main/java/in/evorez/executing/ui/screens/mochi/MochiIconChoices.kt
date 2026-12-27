package `in`.evorez.executing.ui.screens.mochi


internal val MochiIconChoices = listOf(
    "book" to "Reading",
    "workout" to "Fitness",
    "water" to "Hydration",
    "medit" to "Mindfulness",
    "code" to "Deep Work",
    "sleep" to "Sleep",
    "journal" to "Journal",
    "focus" to "Focus"
)

internal enum class MochiFreqTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    CUSTOM("Custom")
}
