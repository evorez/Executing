package `in`.evorez.executing.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import `in`.evorez.executing.data.db.HabitEntity

data class HabitEmojiCategory(
    val id: String,
    val title: String,
    val emojis: List<Pair<String, String>> // emoji to search keywords
)

data class HabitIconOption(
    val key: String,
    val label: String
)

data class HabitColorSwatch(
    val key: String,
    val argb: Long,
    val accessibilityLabel: String
)

/**
 * Shared visual customization catalog for individual habits.
 * Keeps swatch UI free of visible color names while preserving accessibility labels,
 * reuses existing bundled icon drawables, and guarantees readable foreground contrast.
 */
object HabitCustomizationCatalog {

    val ICON_OPTIONS: List<HabitIconOption> = listOf(
        HabitIconOption("check", "Checkmark"),
        HabitIconOption("focus", "Focus Bolt"),
        HabitIconOption("book", "Study & Reading"),
        HabitIconOption("workout", "Fitness & Training"),
        HabitIconOption("water", "Hydration"),
        HabitIconOption("medit", "Mindfulness"),
        HabitIconOption("code", "Coding & Tech"),
        HabitIconOption("work", "Career & Work"),
        HabitIconOption("sleep", "Sleep & Rest"),
        HabitIconOption("journal", "Writing & Notes"),
        HabitIconOption("nutrition", "Nutrition"),
        HabitIconOption("target", "Goal & Target"),
        HabitIconOption("calendar", "Planning"),
        HabitIconOption("fire", "Streak Fire"),
        HabitIconOption("block", "Avoidance")
    )

    val COLOR_SWATCHES: List<HabitColorSwatch> = listOf(
        HabitColorSwatch("CRIMSON", 0xFFEF4444, "Red habit accent"),
        HabitColorSwatch("CORAL", 0xFFF97316, "Orange habit accent"),
        HabitColorSwatch("AMBER", 0xFFF59E0B, "Amber habit accent"),
        HabitColorSwatch("EMERALD", 0xFF10B981, "Green habit accent"),
        HabitColorSwatch("TEAL", 0xFF14B8A6, "Teal habit accent"),
        HabitColorSwatch("SKY", 0xFF0EA5E9, "Sky blue habit accent"),
        HabitColorSwatch("BLUE", 0xFF3B82F6, "Blue habit accent"),
        HabitColorSwatch("INDIGO", 0xFF6366F1, "Indigo habit accent"),
        HabitColorSwatch("VIOLET", 0xFF8B5CF6, "Violet habit accent"),
        HabitColorSwatch("PINK", 0xFFEC4899, "Pink habit accent"),
        HabitColorSwatch("ROSE", 0xFFF43F5E, "Rose habit accent"),
        HabitColorSwatch("SLATE", 0xFF64748B, "Slate habit accent")
    )

    val EMOJI_CATEGORIES: List<HabitEmojiCategory> = listOf(
        HabitEmojiCategory(
            id = "health",
            title = "Health",
            emojis = listOf(
                "💧" to "water hydration drink",
                "🥗" to "nutrition salad meal eat",
                "🍎" to "fruit apple healthy diet",
                "💊" to "vitamins medicine supplement",
                "😴" to "sleep rest night bed",
                "🌞" to "sunlight morning wake",
                "🦷" to "brush teeth dental",
                "🚿" to "shower cold hygiene"
            )
        ),
        HabitEmojiCategory(
            id = "fitness",
            title = "Fitness",
            emojis = listOf(
                "🏃" to "run jogging cardio movement",
                "🏋️" to "gym workout weights strength",
                "🧘" to "yoga stretch mobility calm",
                "🚴" to "cycling bike ride",
                "🚶" to "walk steps outdoor",
                "🥊" to "boxing combat training",
                "🏊" to "swim pool",
                "🔥" to "burn streak energy"
            )
        ),
        HabitEmojiCategory(
            id = "study",
            title = "Study & Work",
            emojis = listOf(
                "📚" to "read book study textbook",
                "💻" to "code dev laptop work program",
                "✍️" to "write journal draft notes",
                "🎯" to "target goal focus priority",
                "🧠" to "learn recall memory brain",
                "⚡" to "deep work sprint focus",
                "📝" to "assignment review task plan",
                "🎨" to "create art design content"
            )
        ),
        HabitEmojiCategory(
            id = "mind",
            title = "Mind & Life",
            emojis = listOf(
                "🌿" to "calm nature breath mind",
                "🕯️" to "meditate quiet reflect",
                "📵" to "no phone detox focus limit",
                "🧹" to "clean tidy organize reset",
                "💰" to "finance save budget",
                "🎵" to "music practice guitar piano",
                "☕" to "morning routine coffee",
                "🌙" to "evening reset night"
            )
        )
    )

    fun filterEmojis(query: String): List<String> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) {
            return EMOJI_CATEGORIES.flatMap { it.emojis.map { p -> p.first } }.distinct()
        }
        return EMOJI_CATEGORIES
            .flatMap { it.emojis }
            .filter { (emoji, kw) -> emoji.contains(clean) || kw.contains(clean) }
            .map { it.first }
            .distinct()
    }

    fun isThemeDefault(colorKey: String, customColorHex: Long?): Boolean {
        return customColorHex == null && (colorKey.isBlank() || colorKey.equals("ACCENT", ignoreCase = true))
    }

    fun resolveHabitColor(
        colorKey: String,
        customColorHex: Long?,
        iconKey: String,
        category: String,
        isDark: Boolean,
        themeAccent: Color,
        habitName: String = ""
    ): Color {
        if (customColorHex != null) {
            return adjustForContrast(Color(customColorHex.toInt()), isDark)
        }
        val swatch = COLOR_SWATCHES.firstOrNull { it.key.equals(colorKey, ignoreCase = true) }
        if (swatch != null) {
            return adjustForContrast(Color(swatch.argb.toInt()), isDark)
        }
        return resolveSemanticCategoryColor(iconKey, category, isDark, themeAccent, habitName)
    }

    fun resolveHabitColor(
        colorKey: String,
        customColorHex: Long?,
        isDark: Boolean
    ): Color? {
        if (customColorHex != null) {
            return adjustForContrast(Color(customColorHex.toInt()), isDark)
        }
        val swatch = COLOR_SWATCHES.firstOrNull { it.key.equals(colorKey, ignoreCase = true) }
        return swatch?.let { adjustForContrast(Color(it.argb.toInt()), isDark) }
    }

    fun resolveHabitColor(habit: HabitEntity, isDark: Boolean, themeAccent: Color): Color {
        return resolveHabitColor(
            colorKey = habit.colorKey,
            customColorHex = habit.customColorHex,
            iconKey = habit.iconKey,
            category = habit.category,
            isDark = isDark,
            themeAccent = themeAccent,
            habitName = habit.name
        )
    }

    /**
     * Ensures readable contrast without losing hue:
     * lifts overly dark custom colors in dark/AMOLED themes and deepens overly bright ones in light themes.
     */
    fun adjustForContrast(color: Color, isDark: Boolean): Color {
        val lum = color.luminance()
        return when {
            isDark && lum < 0.12f -> Color(
                red = (color.red + 0.35f).coerceIn(0f, 1f),
                green = (color.green + 0.35f).coerceIn(0f, 1f),
                blue = (color.blue + 0.35f).coerceIn(0f, 1f),
                alpha = 1f
            )
            !isDark && lum > 0.78f -> Color(
                red = (color.red * 0.62f).coerceIn(0f, 1f),
                green = (color.green * 0.62f).coerceIn(0f, 1f),
                blue = (color.blue * 0.62f).coerceIn(0f, 1f),
                alpha = 1f
            )
            else -> color.copy(alpha = 1f)
        }
    }

    fun readableOnColor(bg: Color): Color =
        if (bg.luminance() > 0.48f) Color(0xFF0A0B0E) else Color.White

    fun firstGraphemeOrEmpty(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val it = java.text.BreakIterator.getCharacterInstance()
        it.setText(trimmed)
        val start = it.first()
        val end = it.next()
        return if (end != java.text.BreakIterator.DONE) trimmed.substring(start, end) else trimmed.take(2)
    }
}
