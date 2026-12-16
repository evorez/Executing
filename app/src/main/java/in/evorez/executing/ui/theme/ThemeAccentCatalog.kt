package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition

const val THEME_DEFAULT_ACCENT_ID = "THEME_DEFAULT"

@Immutable
data class ThemeAccentOption(
    val id: String,
    val label: String,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val isDefault: Boolean = false
) {
    fun colorFor(isDark: Boolean): Color = if (isDark) darkPrimary else lightPrimary
}

object ThemeAccentCatalog {

    private val classicOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFFFF2E3B),
            lightPrimary = Color(0xFFD91E2A),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "classic_cobalt",
            label = "Cobalt Ink",
            darkPrimary = Color(0xFF3B82F6),
            lightPrimary = Color(0xFF1D4ED8)
        ),
        ThemeAccentOption(
            id = "classic_gold",
            label = "Imperial Gold",
            darkPrimary = Color(0xFFF5B82E),
            lightPrimary = Color(0xFFB45309)
        ),
        ThemeAccentOption(
            id = "classic_pine",
            label = "Verdant Pine",
            darkPrimary = Color(0xFF18C964),
            lightPrimary = Color(0xFF15803D)
        ),
        ThemeAccentOption(
            id = "classic_graphite",
            label = "Graphite",
            darkPrimary = Color(0xFFA1A8B8),
            lightPrimary = Color(0xFF334155)
        ),
        ThemeAccentOption(
            id = "classic_vermilion",
            label = "Vermilion",
            darkPrimary = Color(0xFFFF6B2C),
            lightPrimary = Color(0xFFC2410C)
        ),
        ThemeAccentOption(
            id = "classic_plum",
            label = "Royal Plum",
            darkPrimary = Color(0xFF9B6BFF),
            lightPrimary = Color(0xFF6D28D9)
        )
    )

    private val vertexOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFF7CFF1B),
            lightPrimary = Color(0xFF16A34A),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "vertex_cyan",
            label = "Tactical Cyan",
            darkPrimary = Color(0xFF00E5A3),
            lightPrimary = Color(0xFF0D9488)
        ),
        ThemeAccentOption(
            id = "vertex_amber",
            label = "Solar Amber",
            darkPrimary = Color(0xFFFFB020),
            lightPrimary = Color(0xFFD97706)
        ),
        ThemeAccentOption(
            id = "vertex_cobalt",
            label = "Apex Cobalt",
            darkPrimary = Color(0xFF38BDF8),
            lightPrimary = Color(0xFF0284C7)
        ),
        ThemeAccentOption(
            id = "vertex_crimson",
            label = "Redline",
            darkPrimary = Color(0xFFFF4757),
            lightPrimary = Color(0xFFDC2626)
        ),
        ThemeAccentOption(
            id = "vertex_violet",
            label = "Stealth UV",
            darkPrimary = Color(0xFFA855F7),
            lightPrimary = Color(0xFF7E22CE)
        ),
        ThemeAccentOption(
            id = "vertex_mint",
            label = "Carbon Mint",
            darkPrimary = Color(0xFF4ADE80),
            lightPrimary = Color(0xFF15803D)
        )
    )

    private val neonOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFF00F0FF),
            lightPrimary = Color(0xFF00A6C4),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "neon_magenta",
            label = "Hyper Pink",
            darkPrimary = Color(0xFFFF1EC8),
            lightPrimary = Color(0xFFC8008F)
        ),
        ThemeAccentOption(
            id = "neon_acid",
            label = "Acid Volt",
            darkPrimary = Color(0xFFB5FF00),
            lightPrimary = Color(0xFF4D9E00)
        ),
        ThemeAccentOption(
            id = "neon_plasma",
            label = "Plasma UV",
            darkPrimary = Color(0xFFA855F7),
            lightPrimary = Color(0xFF6D28D9)
        ),
        ThemeAccentOption(
            id = "neon_laser",
            label = "Laser Ember",
            darkPrimary = Color(0xFFFF6B00),
            lightPrimary = Color(0xFFEA580C)
        ),
        ThemeAccentOption(
            id = "neon_arc",
            label = "Arc Surge",
            darkPrimary = Color(0xFF2979FF),
            lightPrimary = Color(0xFF1D4ED8)
        ),
        ThemeAccentOption(
            id = "neon_photon",
            label = "Photon Rose",
            darkPrimary = Color(0xFFFF2A6D),
            lightPrimary = Color(0xFFE11D48)
        )
    )

    private val luminaOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFF8B5CF6),
            lightPrimary = Color(0xFF7C3AED),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "lumina_apricot",
            label = "Apricot Dawn",
            darkPrimary = Color(0xFFFB923C),
            lightPrimary = Color(0xFFEA580C)
        ),
        ThemeAccentOption(
            id = "lumina_rose",
            label = "Rose Blush",
            darkPrimary = Color(0xFFF472B6),
            lightPrimary = Color(0xFFDB2777)
        ),
        ThemeAccentOption(
            id = "lumina_sky",
            label = "Zenith Sky",
            darkPrimary = Color(0xFF60A5FA),
            lightPrimary = Color(0xFF2563EB)
        ),
        ThemeAccentOption(
            id = "lumina_mint",
            label = "Meadow Mint",
            darkPrimary = Color(0xFF34D399),
            lightPrimary = Color(0xFF059669)
        ),
        ThemeAccentOption(
            id = "lumina_amber",
            label = "Sunlit Gold",
            darkPrimary = Color(0xFFFBBF24),
            lightPrimary = Color(0xFFD97706)
        ),
        ThemeAccentOption(
            id = "lumina_periwinkle",
            label = "Periwinkle",
            darkPrimary = Color(0xFF818CF8),
            lightPrimary = Color(0xFF4F46E5)
        )
    )

    private val mochiOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFF9E7EFF),
            lightPrimary = Color(0xFF8B68DF),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "mochi_strawberry",
            label = "Strawberry",
            darkPrimary = Color(0xFFFF7DA8),
            lightPrimary = Color(0xFFE85B8B)
        ),
        ThemeAccentOption(
            id = "mochi_matcha",
            label = "Matcha",
            darkPrimary = Color(0xFF45D98B),
            lightPrimary = Color(0xFF2DB86F)
        ),
        ThemeAccentOption(
            id = "mochi_peach",
            label = "Peach Clay",
            darkPrimary = Color(0xFFFF9B54),
            lightPrimary = Color(0xFFF27A4B)
        ),
        ThemeAccentOption(
            id = "mochi_ramune",
            label = "Ramune Sky",
            darkPrimary = Color(0xFF6AB4FF),
            lightPrimary = Color(0xFF4C96F0)
        ),
        ThemeAccentOption(
            id = "mochi_mango",
            label = "Mango Cream",
            darkPrimary = Color(0xFFFFCE54),
            lightPrimary = Color(0xFFE89B1E)
        ),
        ThemeAccentOption(
            id = "mochi_taro",
            label = "Taro Orchid",
            darkPrimary = Color(0xFFD984F5),
            lightPrimary = Color(0xFFB85CD6)
        )
    )

    private val auraOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFF8E80FA),
            lightPrimary = Color(0xFF7364F0),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "aura_sage",
            label = "Sage Mist",
            darkPrimary = Color(0xFF34D399),
            lightPrimary = Color(0xFF0E8F63)
        ),
        ThemeAccentOption(
            id = "aura_rose",
            label = "Dusty Rose",
            darkPrimary = Color(0xFFF48FB1),
            lightPrimary = Color(0xFFC9567D)
        ),
        ThemeAccentOption(
            id = "aura_glacier",
            label = "Glacier",
            darkPrimary = Color(0xFF60A5FA),
            lightPrimary = Color(0xFF3B74D6)
        ),
        ThemeAccentOption(
            id = "aura_sand",
            label = "Sandstone",
            darkPrimary = Color(0xFFFBBF24),
            lightPrimary = Color(0xFFB7791F)
        ),
        ThemeAccentOption(
            id = "aura_orchid",
            label = "Orchid Haze",
            darkPrimary = Color(0xFFC084FC),
            lightPrimary = Color(0xFF8E54D1)
        ),
        ThemeAccentOption(
            id = "aura_seafoam",
            label = "Seafoam",
            darkPrimary = Color(0xFF2DD4BF),
            lightPrimary = Color(0xFF0F8B8D)
        )
    )

    private val vanguardOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFFFF3644),
            lightPrimary = Color(0xFFC81D2A),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "vanguard_crimson",
            label = "Crimson",
            darkPrimary = Color(0xFFE11D2E),
            lightPrimary = Color(0xFFB91C1C)
        ),
        ThemeAccentOption(
            id = "vanguard_royal_blue",
            label = "Royal Blue",
            darkPrimary = Color(0xFF3B82F6),
            lightPrimary = Color(0xFF1D4ED8)
        ),
        ThemeAccentOption(
            id = "vanguard_golden",
            label = "Golden",
            darkPrimary = Color(0xFFFFCA28),
            lightPrimary = Color(0xFFB45309)
        ),
        ThemeAccentOption(
            id = "vanguard_emerald",
            label = "Emerald",
            darkPrimary = Color(0xFF22C55E),
            lightPrimary = Color(0xFF15803D)
        ),
        ThemeAccentOption(
            id = "vanguard_amethyst",
            label = "Amethyst",
            darkPrimary = Color(0xFFA855F7),
            lightPrimary = Color(0xFF7E22CE)
        ),
        ThemeAccentOption(
            id = "vanguard_graphite",
            label = "Graphite",
            darkPrimary = Color(0xFF94A3B8),
            lightPrimary = Color(0xFF334155)
        )
    )

    private val ironRealmOptions = listOf(
        ThemeAccentOption(
            id = THEME_DEFAULT_ACCENT_ID,
            label = "Theme Default",
            darkPrimary = Color(0xFFD4A74A),
            lightPrimary = Color(0xFF9A6B16),
            isDefault = true
        ),
        ThemeAccentOption(
            id = "iron_realm_amber_gold",
            label = "Burnished Gold",
            darkPrimary = Color(0xFFF0B429),
            lightPrimary = Color(0xFFB45309)
        ),
        ThemeAccentOption(
            id = "iron_realm_blood_crimson",
            label = "Blood Crimson",
            darkPrimary = Color(0xFFD9383E),
            lightPrimary = Color(0xFF9E1C22)
        ),
        ThemeAccentOption(
            id = "iron_realm_royal_sapphire",
            label = "Royal Sapphire",
            darkPrimary = Color(0xFF4F8FF7),
            lightPrimary = Color(0xFF1D4ED8)
        ),
        ThemeAccentOption(
            id = "iron_realm_forest_emerald",
            label = "Forest Emerald",
            darkPrimary = Color(0xFF34D399),
            lightPrimary = Color(0xFF15803D)
        ),
        ThemeAccentOption(
            id = "iron_realm_imperial_amethyst",
            label = "Imperial Amethyst",
            darkPrimary = Color(0xFFB47EFF),
            lightPrimary = Color(0xFF7E22CE)
        ),
        ThemeAccentOption(
            id = "iron_realm_forged_silver",
            label = "Forged Silver",
            darkPrimary = Color(0xFFCBD5E1),
            lightPrimary = Color(0xFF475569)
        )
    )

    fun optionsFor(edition: AppEdition): List<ThemeAccentOption> = when (edition) {
        AppEdition.CLASSIC -> classicOptions
        AppEdition.VERTEX -> vertexOptions
        AppEdition.NEON -> neonOptions
        AppEdition.LUMINA -> luminaOptions
        AppEdition.MOCHI -> mochiOptions
        AppEdition.AURA -> auraOptions
        AppEdition.VANGUARD -> vanguardOptions
        AppEdition.IRON_REALM -> ironRealmOptions
    }

    fun defaultOptionFor(edition: AppEdition): ThemeAccentOption =
        optionsFor(edition).first()

    fun defaultSignatureName(edition: AppEdition): String = when (edition) {
        AppEdition.CLASSIC -> "Crimson Red"
        AppEdition.VERTEX -> "Volt Lime"
        AppEdition.NEON -> "Cyber Cyan"
        AppEdition.LUMINA -> "Aura Violet"
        AppEdition.MOCHI -> "Ube Lavender"
        AppEdition.AURA -> "Amethyst"
        AppEdition.VANGUARD -> "Crimson"
        AppEdition.IRON_REALM -> "Antique Gold"
    }

    fun resolveOption(edition: AppEdition, selectedId: String?): ThemeAccentOption {
        val options = optionsFor(edition)
        if (selectedId.isNullOrBlank() || selectedId == THEME_DEFAULT_ACCENT_ID) {
            return options.first()
        }
        return options.firstOrNull { it.id == selectedId } ?: options.first()
    }

    fun resolveColor(
        edition: AppEdition,
        isDark: Boolean,
        selectedId: String?,
        accentIntensity: Float = 1.0f,
        legacyClassicPalette: AccentPalette = AccentPalette.CRIMSON
    ): Color {
        if (edition == AppEdition.CLASSIC &&
            (selectedId.isNullOrBlank() || selectedId == THEME_DEFAULT_ACCENT_ID) &&
            legacyClassicPalette != AccentPalette.CRIMSON
        ) {
            return resolveAccentColorForDarkMode(isDark, legacyClassicPalette, accentIntensity)
        }
        val option = resolveOption(edition, selectedId)
        val raw = option.colorFor(isDark)
        // Preserve exact pixel-identical original colors when Theme Default & 100% vibrancy are active
        if (option.isDefault && kotlin.math.abs(accentIntensity - 1.0f) < 0.005f) {
            return raw
        }
        return tuneAccentVibrancy(raw, isDark, accentIntensity)
    }

    fun resolveAccentOverrideOrNull(
        edition: AppEdition,
        isDark: Boolean,
        selectedId: String?,
        accentIntensity: Float = 1.0f
    ): Color? {
        val hasCustomId = !selectedId.isNullOrBlank() && selectedId != THEME_DEFAULT_ACCENT_ID
        val hasCustomVibrancy = kotlin.math.abs(accentIntensity - 1.0f) >= 0.005f
        if (!hasCustomId && !hasCustomVibrancy) return null
        return resolveColor(
            edition = edition,
            isDark = isDark,
            selectedId = selectedId,
            accentIntensity = accentIntensity
        )
    }
}

fun AppSettings.selectedAccentIdFor(edition: AppEdition): String? {
    val raw = editionAccentIds[edition.name]?.trim()
    return raw?.takeIf { it.isNotEmpty() && it != THEME_DEFAULT_ACCENT_ID }
}

fun AppSettings.isThemeDefaultAccent(edition: AppEdition): Boolean {
    if (edition == AppEdition.CLASSIC) {
        return selectedAccentIdFor(edition) == null && accentPalette == AccentPalette.CRIMSON
    }
    return selectedAccentIdFor(edition) == null
}

fun AppSettings.withEditionAccent(edition: AppEdition, accentId: String?): AppSettings {
    val cleaned = accentId?.trim()?.takeIf { it.isNotEmpty() && it != THEME_DEFAULT_ACCENT_ID }
    val updatedMap = editionAccentIds.toMutableMap().apply {
        if (cleaned == null) {
            remove(edition.name)
        } else {
            put(edition.name, cleaned)
        }
    }
    return if (edition == AppEdition.CLASSIC) {
        val mappedLegacy = when (cleaned) {
            null -> AccentPalette.CRIMSON
            "classic_cobalt" -> AccentPalette.SAPPHIRE
            "classic_gold" -> AccentPalette.GOLDEN
            "classic_pine" -> AccentPalette.EMERALD
            "classic_vermilion" -> AccentPalette.SUNSET_ORANGE
            "classic_plum" -> AccentPalette.AMETHYST
            else -> AccentPalette.CRIMSON
        }
        copy(editionAccentIds = updatedMap, accentPalette = mappedLegacy)
    } else {
        copy(editionAccentIds = updatedMap)
    }
}

fun AppSettings.vibrancyFor(edition: AppEdition): Float {
    val stored = editionVibrancies[edition.name]
    if (stored != null && stored.isFinite()) {
        return stored.coerceIn(ColorVibrancyEngine.MIN_VIBRANCY, ColorVibrancyEngine.MAX_VIBRANCY)
    }
    if (edition == AppEdition.CLASSIC && editionVibrancies.isEmpty()) {
        return accentIntensity.coerceIn(ColorVibrancyEngine.MIN_VIBRANCY, ColorVibrancyEngine.MAX_VIBRANCY)
    }
    return ColorVibrancyEngine.DEFAULT_VIBRANCY
}

fun AppSettings.isDefaultVibrancy(edition: AppEdition): Boolean =
    kotlin.math.abs(vibrancyFor(edition) - ColorVibrancyEngine.DEFAULT_VIBRANCY) < 0.005f

fun AppSettings.withEditionVibrancy(edition: AppEdition, vibrancy: Float?): AppSettings {
    val cleaned = vibrancy
        ?.takeIf { it.isFinite() }
        ?.coerceIn(ColorVibrancyEngine.MIN_VIBRANCY, ColorVibrancyEngine.MAX_VIBRANCY)
        ?.takeIf { kotlin.math.abs(it - ColorVibrancyEngine.DEFAULT_VIBRANCY) >= 0.005f }

    val updatedMap = editionVibrancies.toMutableMap().apply {
        if (cleaned == null) {
            remove(edition.name)
        } else {
            put(edition.name, cleaned)
        }
    }
    return if (edition == AppEdition.CLASSIC) {
        copy(
            editionVibrancies = updatedMap,
            accentIntensity = cleaned ?: ColorVibrancyEngine.DEFAULT_VIBRANCY
        )
    } else {
        copy(editionVibrancies = updatedMap)
    }
}

fun AppSettings.withResetEditionCustomization(edition: AppEdition): AppSettings =
    withEditionAccent(edition, null).withEditionVibrancy(edition, null)
