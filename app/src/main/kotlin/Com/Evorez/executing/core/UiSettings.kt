package Com.Evorez.executing.core

import kotlinx.serialization.Serializable

/** Single versioned source of truth for visual preferences; habit data stays in Room/legacy settings. */
@Serializable
data class UiSettings(
    val schemaVersion: Int = SCHEMA_VERSION,
    /** AMOLED is the dark theme, Paper Ledger the light one, System follows the OS. */
    val theme: String = UiTheme.AMOLED,
    /** Crimson is the default accent; saved values are never rewritten unless they were removed. */
    val accentArgb: Long = AccentPresets.DEFAULT,
    val fontFamily: String = AppFontStyle.MODERN,
    val fontScale: Float = 1.0f,
    /** Home layout is visual preference only; order/hide keys never touch habit data. */
    val homeWidgetOrder: String = HomeWidgets.DEFAULT_ORDER.joinToString(","),
    val homeHiddenWidgets: String = "",
    /** Navigation material, glass strength, motion strength, labels, haptics and quality. */
    val navStyle: String = NavStyle.LIQUID_GLASS,
    val navGlassIntensity: Float = 1.0f,
    val navAnimationIntensity: Float = 1.0f,
    val navLabels: Boolean = true,
    val navHaptics: Boolean = true,
    /** Navigation-specific reduced motion: shorter springs and no lens expansion. */
    val navReducedMotion: Boolean = false,
    val navQuality: String = NavQuality.AUTO,
) {
    companion object {
        const val SCHEMA_VERSION = 3
    }
}

/** The three navigation materials: liquid glass, a light floating capsule and a classic bar. */
object NavStyle {
    const val LIQUID_GLASS = "LIQUID_GLASS"
    const val MINIMAL = "MINIMAL"
    const val CLASSIC = "CLASSIC"

    val choices = listOf(LIQUID_GLASS, MINIMAL, CLASSIC)

    fun normalize(value: String): String = when (value) {
        MINIMAL, CLASSIC -> value
        else -> LIQUID_GLASS
    }

    fun label(value: String): String = when (normalize(value)) {
        MINIMAL -> "Minimal Floating"
        CLASSIC -> "Classic"
        else -> "Liquid Glass"
    }
}

/** Adaptive graphics quality for the navigation material. */
object NavQuality {
    const val AUTO = "AUTO"
    const val HIGH = "HIGH"
    const val LOW = "LOW"

    val choices = listOf(AUTO, HIGH, LOW)

    fun normalize(value: String): String = when (value) {
        HIGH, LOW -> value
        else -> AUTO
    }

    fun label(value: String): String = when (normalize(value)) {
        HIGH -> "High"
        LOW -> "Low"
        else -> "Adaptive"
    }
}

/** The three themes: AMOLED (dark), Paper Ledger (light) and System. */
object UiTheme {
    const val AMOLED = "AMOLED"
    const val PAPER_LEDGER = "LIGHT"
    const val AUTO = "AUTO"

    /** Older name for the light theme; the stored key is still "LIGHT". */
    const val LIGHT = PAPER_LEDGER

    // Keys older installs may still have stored. They are never offered, but they keep decoding.
    const val EVOREZ_DARK = "EVOREZ_DARK"
    const val MIDNIGHT = "MIDNIGHT"
    const val GRAPHITE = "GRAPHITE"

    val choices = listOf(AMOLED, PAPER_LEDGER, AUTO)

    fun choicesFor(current: String): List<String> = choices

    fun label(value: String): String = when (normalize(value)) {
        AMOLED -> "AMOLED · Dark"
        PAPER_LEDGER -> "Paper · Light"
        else -> "System"
    }

    /**
     * Themes that are no longer offered (Evorez Dark, Midnight, Graphite) were all dark, so a
     * saved value resolves to AMOLED instead of failing to render. Nothing stored is rewritten
     * until the user next saves a setting.
     */
    fun normalize(value: String): String = when (value) {
        PAPER_LEDGER, AUTO -> value
        else -> AMOLED
    }
}

/** The five accents: bright red, green, blue, golden and purple. Crimson is the default. */
object AccentPresets {
    val featured = listOf(
        "Crimson" to 0xFFF34C55,
        "Emerald" to 0xFF42D6A0,
        "Sapphire" to 0xFF659BFF,
        "Golden" to 0xFFF5C518,
        "Amethyst" to 0xFFB292FF,
    )

    const val DEFAULT: Long = 0xFFF34C55

    val all = featured

    fun nameFor(argb: Long): String? = featured.firstOrNull { it.second == argb }?.first

    /** A saved accent that is no longer offered snaps to the nearest of the five. */
    fun nearest(argb: Long): Long = featured.minByOrNull { (_, value) -> distance(value, argb) }!!.second

    private fun distance(first: Long, second: Long): Long {
        fun channel(value: Long, shift: Int) = (value shr shift) and 0xFF
        var total = 0L
        for (shift in intArrayOf(16, 8, 0)) {
            val delta = channel(first, shift) - channel(second, shift)
            total += delta * delta
        }
        return total
    }
}
