package com.executing.app.core

import kotlinx.serialization.Serializable

/** Single versioned source of truth for visual preferences; habit data stays in Room/legacy settings. */
@Serializable
data class UiSettings(
    val schemaVersion: Int = SCHEMA_VERSION,
    val theme: String = UiTheme.EVOREZ_DARK,
    val accentArgb: Long = 0xFFE5252A,
    val glassQuality: String = GlassQuality.AUTO,
    /** Master Glass/Blur switch. Off always resolves to opaque surfaces, including legacy themes. */
    val glassEnabled: Boolean = true,
    /** Backward-compatible name for the same master switch. Either false value disables effects. */
    val glassEffectsEnabled: Boolean = true,
    /** EVOREZ is the current backdrop-lens treatment; CLASSIC restores the old translucent glass. */
    val glassStyle: String = GlassStyle.EVOREZ,
    val blurRadiusDp: Float = 20f,
    val glassTint: Float = 0.58f,
    val rimBrightness: Float = 0.50f,
    val refraction: Float = 0.45f,
    val saturation: Float = 1.65f,
    val noise: Float = 0.03f,
    val fontFamily: String = AppFontStyle.MODERN,
    val fontScale: Float = 1.0f,
    val ambientBackground: Boolean = true,
    /** Home layout is visual preference only; order/hide keys never touch habit data. */
    val homeWidgetOrder: String = HomeWidgets.DEFAULT_ORDER.joinToString(","),
    val homeHiddenWidgets: String = "",
    /** Result of the one-time Auto-quality probe; user overrides remain in glassQuality. */
    val autoResolvedQuality: String = GlassQuality.FULL,
    val autoQualityMeasured: Boolean = false,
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

object GlassStyle {
    const val EVOREZ = "EVOREZ"
    const val CLASSIC = "CLASSIC"

    val choices = listOf(EVOREZ, CLASSIC)

    fun label(value: String): String = when (value) {
        CLASSIC -> "Old glass"
        else -> "Evorez glass"
    }
}

object GlassQuality {
    const val AUTO = "AUTO"
    const val FULL = "FULL"
    const val LITE = "LITE"
    const val OFF = "OFF"

    val choices = listOf(AUTO, FULL, LITE, OFF)

    fun label(value: String): String = when (value) {
        FULL -> "Full"
        LITE -> "Lite"
        OFF -> "Off"
        else -> "Auto"
    }

    /** API 31 is the floor for RenderEffect; older devices use the Lite fallback. */
    fun automaticCapability(sdkInt: Int): String = if (sdkInt < 31) LITE else FULL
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
