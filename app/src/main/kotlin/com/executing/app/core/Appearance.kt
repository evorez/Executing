package com.executing.app.core

/** User-selectable typography families. Stored as stable keys in DataStore and backups. */
object AppFontStyle {
    const val MODERN = "MODERN"
    const val NOTEBOOK = "NOTEBOOK"
    const val EDITORIAL = "EDITORIAL"
    const val TERMINAL = "TERMINAL"
    const val NEO = "NEO"

    // Legacy keys from older backups; each maps onto one of the five 2.0 styles.
    const val SYSTEM = "SYSTEM"
    const val SERIF = "SERIF"
    const val SCRIPT = "SCRIPT"
    const val TECH_MONO = "MONO"

    val choices = listOf(MODERN, NOTEBOOK, EDITORIAL, TERMINAL, NEO)

    /** Old backups keep working: every legacy key resolves to a shipped style. */
    fun normalize(value: String): String = when (value) {
        NOTEBOOK, SCRIPT -> NOTEBOOK
        EDITORIAL, SERIF -> EDITORIAL
        TERMINAL, TECH_MONO -> TERMINAL
        NEO -> NEO
        else -> MODERN
    }

    fun label(value: String): String = when (normalize(value)) {
        NOTEBOOK -> "Notebook · Patrick Hand"
        EDITORIAL -> "Editorial · Source Serif 4"
        TERMINAL -> "Terminal · IBM Plex Mono"
        NEO -> "Neo · Manrope"
        else -> "Modern · Space Grotesk"
    }

    /** Short name for chips and the settings row subtitle. */
    fun shortLabel(value: String): String = when (normalize(value)) {
        NOTEBOOK -> "Notebook"
        EDITORIAL -> "Editorial"
        TERMINAL -> "Terminal"
        NEO -> "Neo"
        else -> "Modern"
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
