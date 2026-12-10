package com.executing.app.core

import kotlinx.serialization.Serializable

/** Single versioned source of truth for visual preferences; habit data stays in Room/legacy settings. */
@Serializable
data class UiSettings(
    val schemaVersion: Int = SCHEMA_VERSION,
    val theme: String = UiTheme.EVOREZ_DARK,
    val accentArgb: Long = 0xFFE5252A,
    val fontFamily: String = AppFontStyle.MODERN,
    val fontScale: Float = 1.0f,
    /** Home layout is visual preference only; order/hide keys never touch habit data. */
    val homeWidgetOrder: String = HomeWidgets.DEFAULT_ORDER.joinToString(","),
    val homeHiddenWidgets: String = "",
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}

object UiTheme {
    const val EVOREZ_DARK = "EVOREZ_DARK"
    const val AMOLED = "AMOLED"
    const val MIDNIGHT = "MIDNIGHT"
    const val GRAPHITE = "GRAPHITE"
    const val LIGHT = "LIGHT"
    const val PAPER_LEDGER = LIGHT
    const val AUTO = "AUTO"

    /** New users see the three-state redesign setting; saved legacy themes still render. */
    val choices = listOf(EVOREZ_DARK, PAPER_LEDGER, AUTO)
    val legacyChoices = listOf(AMOLED, MIDNIGHT, GRAPHITE)

    fun choicesFor(current: String): List<String> =
        if (current in choices) choices else choices + current

    fun label(value: String): String = when (value) {
        EVOREZ_DARK -> "Evorez Dark"
        MIDNIGHT -> "Midnight"
        GRAPHITE -> "Graphite"
        LIGHT -> "Paper Ledger"
        AUTO -> "System"
        else -> "AMOLED Black"
    }
}

object AccentPresets {
    val all = listOf(
        "Evorez Red" to 0xFFE5252A,
        "Emerald" to 0xFF34D399,
        "Crimson" to 0xFFF04452,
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
}
