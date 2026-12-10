package com.executing.app.core

/** User-selectable typography families. Stored as stable keys in DataStore and backups. */
object AppFontStyle {
    const val MODERN = "MODERN"
    const val SYSTEM = "SYSTEM"
    const val SERIF = "SERIF"
    const val NOTEBOOK = "NOTEBOOK"
    const val SCRIPT = "SCRIPT"
    const val TECH_MONO = "MONO"

    // Legacy constants remain for backup compatibility, but the redesign uses
    // one bundled typography system rather than platform/default serif faces.
    val choices = listOf(MODERN)

    fun label(value: String): String = when (value) {
        SYSTEM -> "Android default"
        SERIF -> "Serif"
        NOTEBOOK -> "Notebook"
        SCRIPT -> "Script"
        TECH_MONO -> "Tech Mono"
        else -> "Modern · Inter"
    }
}

/** Reading-size presets applied to the app typography scale. */
object AppTextSize {
    const val COMPACT = "COMPACT"
    const val DEFAULT = "DEFAULT"
    const val LARGE = "LARGE"

    val choices = listOf(COMPACT, DEFAULT, LARGE)

    fun factor(value: String): Float = when (value) {
        COMPACT -> 0.92f
        LARGE -> 1.10f
        else -> 1.0f
    }

    fun label(value: String): String = when (value) {
        COMPACT -> "Compact"
        LARGE -> "Large"
        else -> "Default"
    }

    const val MIN_SCALE = 0.50f
    const val MAX_SCALE = 2.00f

    fun clampScale(scale: Float): Float =
        scale.coerceIn(MIN_SCALE, MAX_SCALE)

    fun percent(scale: Float): Int = (clampScale(scale) * 100f).toInt()
}
