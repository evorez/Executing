package com.executing.app.core

import kotlinx.serialization.Serializable

/** Single versioned source of truth for visual preferences; habit data stays in Room/legacy settings. */
@Serializable
data class UiSettings(
    val schemaVersion: Int = SCHEMA_VERSION,
    val theme: String = UiTheme.EVOREZ_DARK,
    /** Crimson is the 2.0 default accent for new installs; saved values are never rewritten. */
    val accentArgb: Long = AccentPresets.DEFAULT,
    val fontFamily: String = AppFontStyle.MODERN,
    val fontScale: Float = 1.0f,
    /** Home layout is visual preference only; order/hide keys never touch habit data. */
    val homeWidgetOrder: String = HomeWidgets.DEFAULT_ORDER.joinToString(","),
    val homeHiddenWidgets: String = "",
    /** Navigation & Effects (NAV-01): how strongly the glass samples the page behind it. */
    val glassIntensity: String = GlassIntensity.FULL,
    /** Navigation & Effects: a light haptic tick when a tab selection commits. */
    val navHaptics: Boolean = true,
    /** Navigation & Effects: app-level reduced motion, on top of the system setting. */
    val reduceMotion: Boolean = false,
    /** Performance (PERF-01): request the display's highest mode only while the lens moves. */
    val highRefreshRate: Boolean = true,
) {
    companion object {
        const val SCHEMA_VERSION = 2
    }
}

object UiTheme {
    const val EVOREZ_DARK = "EVOREZ_DARK"
    /** Obsidian AMOLED: true black surfaces for OLED panels. Legacy key kept for saved prefs. */
    const val OBSIDIAN = "AMOLED"
    const val AMOLED = "AMOLED"
    const val MIDNIGHT = "MIDNIGHT"
    const val GRAPHITE = "GRAPHITE"
    const val LIGHT = "LIGHT"
    const val PAPER_LEDGER = LIGHT
    const val AUTO = "AUTO"

    /** The four 2.0 themes; saved legacy themes still render and stay selectable. */
    val choices = listOf(EVOREZ_DARK, OBSIDIAN, PAPER_LEDGER, AUTO)
    val legacyChoices = listOf(MIDNIGHT, GRAPHITE)

    fun choicesFor(current: String): List<String> =
        if (current in choices) choices else choices + current

    fun label(value: String): String = when (value) {
        EVOREZ_DARK -> "Evorez Dark"
        AMOLED -> "Obsidian AMOLED"
        MIDNIGHT -> "Midnight"
        GRAPHITE -> "Graphite"
        LIGHT -> "Paper Ledger"
        AUTO -> "System"
        else -> "AMOLED Black"
    }
}

/** How strongly the floating navigation samples and blurs the page behind it. */
object GlassIntensity {
    const val OFF = "OFF"
    const val SUBTLE = "SUBTLE"
    const val FULL = "FULL"

    val choices = listOf(OFF, SUBTLE, FULL)

    fun label(value: String): String = when (value) {
        OFF -> "Off"
        SUBTLE -> "Subtle"
        FULL -> "Full"
        else -> "Full"
    }
}

object AccentPresets {
    /** The five 2.0 accents from the product spec. Crimson is the new-install default. */
    val featured = listOf(
        "Sapphire" to 0xFF659BFF,
        "Amethyst" to 0xFFB292FF,
        "Crimson" to 0xFFF34C55,
        "Emerald" to 0xFF42D6A0,
        "Golden" to 0xFFE8C16D,
    )

    /** Classic accents kept so an existing user's saved colour still has a name and a swatch. */
    val classic = listOf(
        "Evorez Red" to 0xFFE5252A,
        "Emerald Classic" to 0xFF34D399,
        "Crimson Classic" to 0xFFF04452,
        "Coral" to 0xFFFF7A66,
        "Amber" to 0xFFF6B73C,
        "Lime" to 0xFFA3D635,
        "Mint" to 0xFF64D9A4,
        "Cyan" to 0xFF38CDE5,
        "Ocean" to 0xFF4C8DFF,
        "Indigo" to 0xFF7C83FF,
        "Violet" to 0xFFA978FF,
        "Sakura" to 0xFFF28BB4,
        "Mono" to 0xFFE7EAEE,
    )

    const val DEFAULT: Long = 0xFFF34C55

    val all = featured + classic

    fun nameFor(argb: Long): String? =
        (featured + classic).firstOrNull { it.second == argb }?.first
}
