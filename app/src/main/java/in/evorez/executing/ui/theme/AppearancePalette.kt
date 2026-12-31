package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance

@Immutable
data class ExecutingColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val background: Color,
    val surfaceRecessed: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceMuted: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val skipped: Color,
    val glassFill: Color,
    val glassBottomFill: Color,
    val glassLensFill: Color,
    val glassHighlight: Color,
    val glassRimBottom: Color,
    val scrim: Color
)

private data class AccentTones(
    val darkPrimary: Color,
    val lightPrimary: Color,
    val darkOnAccent: Color,
    val lightOnAccent: Color
)

private fun accentTonesFor(palette: AccentPalette): AccentTones = when (palette) {
    AccentPalette.SAPPHIRE -> AccentTones(
        // P3 default accent: iOS system blue. One identity in light and dark.
        darkPrimary = Color(0xFF007AFF),
        lightPrimary = Color(0xFF007AFF),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.OCEAN_BLUE -> AccentTones(
        darkPrimary = Color(0xFF0EA5E9),
        lightPrimary = Color(0xFF0284C7),
        darkOnAccent = Color(0xFF04141F),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.AMETHYST -> AccentTones(
        darkPrimary = Color(0xFF9456FF),
        lightPrimary = Color(0xFF6B32D6),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.ROSE_PINK -> AccentTones(
        darkPrimary = Color(0xFFEC4899),
        lightPrimary = Color(0xFFDB2777),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.CRIMSON -> AccentTones(
        darkPrimary = Color(0xFFFF2E3B),
        lightPrimary = Color(0xFFD91E2A),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.GOLDEN -> AccentTones(
        darkPrimary = Color(0xFFFFCA28),
        lightPrimary = Color(0xFFC28A00),
        darkOnAccent = Color(0xFF211700),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.LIME -> AccentTones(
        darkPrimary = Color(0xFF7CFF1B),
        lightPrimary = Color(0xFF4D9E00),
        darkOnAccent = Color(0xFF071204),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.EMERALD -> AccentTones(
        darkPrimary = Color(0xFF16A34A),
        lightPrimary = Color(0xFF15803D),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.SUNSET_ORANGE -> AccentTones(
        darkPrimary = Color(0xFFF97316),
        lightPrimary = Color(0xFFEA580C),
        darkOnAccent = Color(0xFF1F0D02),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.INDIGO -> AccentTones(
        darkPrimary = Color(0xFF6366F1),
        lightPrimary = Color(0xFF4F46E5),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
}

fun resolveAccentOnColor(accent: Color): Color =
    if (accent.luminance() > 0.50f) Color(0xFF0E1117) else Color.White

fun tuneAccentVibrancy(
    rawAccent: Color,
    isDark: Boolean,
    accentIntensity: Float
): Color = ColorVibrancyEngine.apply(rawAccent, isDark, accentIntensity)

fun resolveAccentColorForDarkMode(
    isDark: Boolean,
    accentPalette: AccentPalette,
    accentIntensity: Float
): Color {
    val tones = accentTonesFor(accentPalette)
    val rawAccent = if (isDark) tones.darkPrimary else tones.lightPrimary
    return tuneAccentVibrancy(rawAccent, isDark, accentIntensity)
}

fun resolveAccentColor(
    baseAppearance: BaseAppearance,
    accentPalette: AccentPalette,
    systemIsDark: Boolean,
    accentIntensity: Float
): Color {
    val resolvedDark = when (baseAppearance) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> systemIsDark
    }
    return resolveAccentColorForDarkMode(resolvedDark, accentPalette, accentIntensity)
}

fun buildExecutingColors(
    baseAppearance: BaseAppearance,
    accentPalette: AccentPalette,
    systemIsDark: Boolean,
    accentIntensity: Float = 1.0f,
    accentOverride: Color? = null
): ExecutingColors {
    val resolvedBase = when (baseAppearance) {
        BaseAppearance.SYSTEM -> if (systemIsDark) BaseAppearance.AMOLED else BaseAppearance.WHITE
        else -> baseAppearance
    }

    val tones = accentTonesFor(accentPalette)

    return when (resolvedBase) {
        BaseAppearance.AMOLED, BaseAppearance.SYSTEM -> {
            val accent = accentOverride ?: tuneAccentVibrancy(tones.darkPrimary, isDark = true, accentIntensity = accentIntensity)
            ExecutingColors(
                isDark = true,
                isAmoled = true,
                // Base Appearance dark: a four-step neutral stack on pure black chrome, each step
                // carrying a measurable delta (1.18:1 canvas→card, 1.16:1 card→raised) so depth is
                // legible without a border doing the work. The ramp is a hair cool rather than
                // dead-grey, which keeps white cards from reading as dirty.
                background = Color(0xFF000000),
                surfaceRecessed = Color(0xFF0B0C0F),
                surface = Color(0xFF17181C),
                surfaceElevated = Color(0xFF232529),
                surfaceMuted = Color(0xFF2F3238),
                border = Color(0xFF3A3D44),
                borderSubtle = Color(0xFF26282D),
                // Three text tiers, all clearing WCAG AA on every surface they sit on:
                // 21.0 / 8.4 / 5.9:1 on a card. The old tertiary sat at 4.3:1 and failed.
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFAEB3BE),
                textTertiary = Color(0xFF8F959F),
                accent = accent,
                onAccent = resolveAccentOnColor(accent),
                accentSoft = accent.copy(alpha = 0.14f),
                accentBorder = accent.copy(alpha = 0.36f),
                // Semantic colours lifted just enough to clear 4.5:1 as text on a card while staying
                // recognisably the same green / amber / red family.
                success = Color(0xFF3ED37F),
                successSoft = Color(0xFF3ED37F).copy(alpha = 0.16f),
                warning = Color(0xFFF2C14E),
                warningSoft = Color(0xFFF2C14E).copy(alpha = 0.16f),
                danger = Color(0xFFFF6B6B),
                dangerSoft = Color(0xFFFF6B6B).copy(alpha = 0.16f),
                skipped = Color(0xFF8E8E93),
                glassFill = Color(0xE60C0E12),
                glassBottomFill = Color(0xF0090B0E),
                glassLensFill = Color(0x12FFFFFF),
                glassHighlight = Color(0x1FFFFFFF),
                glassRimBottom = Color(0x14FFFFFF),
                scrim = Color(0xCC000000)
            )
        }

        BaseAppearance.WHITE -> {
            val accent = accentOverride ?: tuneAccentVibrancy(tones.lightPrimary, isDark = false, accentIntensity = accentIntensity)
            ExecutingColors(
                isDark = false,
                isAmoled = false,
                // Base Appearance light: white cells on a canvas with a real 1.12:1 step, a sunken
                // step below it for grouped wells, and a muted fill that separates from the card
                // (1.18:1) instead of blending into it. Raised cards stay white and take depth from
                // the shadow, which is the correct answer in light mode.
                background = Color(0xFFF1F2F5),
                surfaceRecessed = Color(0xFFE9EBF0),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFE2E5EC),
                border = Color(0xFFD2D6DE),
                borderSubtle = Color(0xFFE6E8EE),
                // 19.0 / 7.75 / 5.21:1 on a card. Tertiary used to sit at 3.2:1 — below AA, which is
                // where a habit app hides its dates, counts and captions.
                textPrimary = Color(0xFF0D1016),
                textSecondary = Color(0xFF4C535F),
                textTertiary = Color(0xFF666D7A),
                accent = accent,
                onAccent = resolveAccentOnColor(accent),
                accentSoft = accent.copy(alpha = 0.10f),
                accentBorder = accent.copy(alpha = 0.32f),
                // Semantic colours deepened for a white card: 5.4 / 6.2 / 6.1:1, so a warning can be
                // set as text and not just as a dot.
                success = Color(0xFF1B7A3E),
                successSoft = Color(0xFF34C759).copy(alpha = 0.14f),
                warning = Color(0xFF8A5500),
                warningSoft = Color(0xFFFFB020).copy(alpha = 0.14f),
                danger = Color(0xFFC01B29),
                dangerSoft = Color(0xFFFF3B30).copy(alpha = 0.12f),
                skipped = Color(0xFF8E8E93),
                glassFill = Color(0x8CFFFFFF),
                glassBottomFill = Color(0x8CFFFFFF),
                glassLensFill = Color(0x66FFFFFF),
                glassHighlight = Color(0xE0FFFFFF),
                glassRimBottom = Color(0x2411141B),
                scrim = Color(0x80101319)
            )
        }
    }
}

fun buildVertexExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFF7CFF1B) else Color(0xFF16A34A)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else if (darkMode) Color(0xFF061204) else Color.White
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFEFF3EF),
            surfaceRecessed = Color(0xFFE6EFE6),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFDFEBDF),
            border = Color(0xFFC8DCC8),
            borderSubtle = Color(0xFFDFEBDF),
            textPrimary = Color(0xFF0C1A0E),
            textSecondary = Color(0xFF425945),
            textTertiary = Color(0xFF5C7260),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF12873E),
            successSoft = Color(0xFF16A34A).copy(alpha = 0.13f),
            warning = Color(0xFFB06105),
            warningSoft = Color(0xFFD97706).copy(alpha = 0.13f),
            danger = Color(0xFFDC2626),
            dangerSoft = Color(0xFFDC2626).copy(alpha = 0.12f),
            skipped = Color(0xFF6B846F),
            glassFill = Color(0xCCFFFFFF),
            glassBottomFill = Color(0xD9FFFFFF),
            glassLensFill = accent.copy(alpha = 0.16f),
            glassHighlight = Color(0xEBFFFFFF),
            glassRimBottom = accent.copy(alpha = 0.22f),
            scrim = Color(0x660C1A0E)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = true,
            background = Color(0xFF000000),
            surfaceRecessed = Color(0xFF060906),
            surface = Color(0xFF0D140D),
            surfaceElevated = Color(0xFF111811),
            surfaceMuted = Color(0xFF172017),
            border = Color(0xFF213621),
            borderSubtle = Color(0xFF162416),
            textPrimary = Color(0xFFF1F8F1),
            textSecondary = Color(0xFFAEC7AE),
            textTertiary = Color(0xFF6F8F70),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.16f),
            accentBorder = accent.copy(alpha = 0.44f),
            success = accent,
            successSoft = accent.copy(alpha = 0.16f),
            warning = Color(0xFFFBBF24),
            warningSoft = Color(0xFFFBBF24).copy(alpha = 0.16f),
            danger = Color(0xFFFB7185),
            dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
            skipped = Color(0xFF6F8F70),
            glassFill = Color(0xE00B100B),
            glassBottomFill = Color(0xEC080C08),
            glassLensFill = accent.copy(alpha = 0.18f),
            glassHighlight = Color(0x1EFFFFFF),
            glassRimBottom = Color(0x14FFFFFF),
            scrim = Color(0xCC000000)
        )
    }
}

fun buildNeonExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFF00F0FF) else Color(0xFF00A6C4)
    val onAccent = resolveAccentOnColor(accent)
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFEEF2FC),
            surfaceRecessed = Color(0xFFE5ECFA),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFDDE7FA),
            border = Color(0xFFC5D5F2),
            borderSubtle = Color(0xFFE3ECFC),
            textPrimary = Color(0xFF0A1228),
            textSecondary = Color(0xFF435375),
            textTertiary = Color(0xFF5F6D8C),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.38f),
            success = Color(0xFF418400),
            successSoft = Color(0xFF4D9E00).copy(alpha = 0.12f),
            warning = Color(0xFFB06105),
            warningSoft = Color(0xFFD97706).copy(alpha = 0.12f),
            danger = Color(0xFFE11D48),
            dangerSoft = Color(0xFFE11D48).copy(alpha = 0.12f),
            skipped = Color(0xFF7182A6),
            glassFill = Color(0xD9FFFFFF),
            glassBottomFill = Color(0xE0FFFFFF),
            glassLensFill = accent.copy(alpha = 0.16f),
            glassHighlight = Color(0xEBFFFFFF),
            glassRimBottom = Color(0xFFC8008F).copy(alpha = 0.22f),
            scrim = Color(0x660A1228)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = true,
            background = Color(0xFF000000),
            surfaceRecessed = Color(0xFF060810),
            surface = Color(0xFF0B0F1D),
            surfaceElevated = Color(0xFF11172B),
            surfaceMuted = Color(0xFF171F38),
            border = Color(0xFF25325C),
            borderSubtle = Color(0xFF182244),
            textPrimary = Color(0xFFF6F9FF),
            textSecondary = Color(0xFFA2B4D8),
            textTertiary = Color(0xFF6F82AC),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.18f),
            accentBorder = accent.copy(alpha = 0.48f),
            success = Color(0xFFB5FF00),
            successSoft = Color(0xFFB5FF00).copy(alpha = 0.16f),
            warning = Color(0xFFFFB800),
            warningSoft = Color(0xFFFFB800).copy(alpha = 0.16f),
            danger = Color(0xFFFF3B6B),
            dangerSoft = Color(0xFFFF3B6B).copy(alpha = 0.16f),
            skipped = Color(0xFF66779E),
            glassFill = Color(0xE00B0F1D),
            glassBottomFill = Color(0xEC060810),
            glassLensFill = accent.copy(alpha = 0.20f),
            glassHighlight = Color(0x2800F5D4),
            glassRimBottom = Color(0x26FF00B8),
            scrim = Color(0xCC000000)
        )
    }
}

fun buildLuminaExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFF8B5CF6) else Color(0xFF7C3AED)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color.White
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF5F1FF),
            surfaceRecessed = Color(0xFFECE4FA),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFEBE2FB),
            border = Color(0xFFDFD1F9),
            borderSubtle = Color(0xFFF0E9FE),
            textPrimary = Color(0xFF1F1638),
            textSecondary = Color(0xFF5E5380),
            textTertiary = Color(0xFF9085B2),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.34f),
            success = Color(0xFF10B981),
            successSoft = Color(0xFF10B981).copy(alpha = 0.13f),
            warning = Color(0xFFF59E0B),
            warningSoft = Color(0xFFF59E0B).copy(alpha = 0.13f),
            danger = Color(0xFFEF4444),
            dangerSoft = Color(0xFFEF4444).copy(alpha = 0.12f),
            skipped = Color(0xFF9085B2),
            glassFill = Color(0xC9FFFFFF),
            glassBottomFill = Color(0xD6FFFFFF),
            glassLensFill = accent.copy(alpha = 0.15f),
            glassHighlight = Color(0xF0FFFFFF),
            glassRimBottom = accent.copy(alpha = 0.18f),
            scrim = Color(0x661F1638)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF120E24),
            surfaceRecessed = Color(0xFF181330),
            surface = Color(0xFF1F183B),
            surfaceElevated = Color(0xFF271F4A),
            surfaceMuted = Color(0xFF302659),
            border = Color(0xFF423573),
            borderSubtle = Color(0xFF2E2454),
            textPrimary = Color(0xFFF6F2FF),
            textSecondary = Color(0xFFC9BFE8),
            textTertiary = Color(0xFF9285B8),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.18f),
            accentBorder = accent.copy(alpha = 0.42f),
            success = Color(0xFF34D399),
            successSoft = Color(0xFF34D399).copy(alpha = 0.16f),
            warning = Color(0xFFFBBF24),
            warningSoft = Color(0xFFFBBF24).copy(alpha = 0.16f),
            danger = Color(0xFFFB7185),
            dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
            skipped = Color(0xFF9285B8),
            glassFill = Color(0xCC1F183B),
            glassBottomFill = Color(0xDC181330),
            glassLensFill = accent.copy(alpha = 0.18f),
            glassHighlight = Color(0x1EFFFFFF),
            glassRimBottom = Color(0x14FFFFFF),
            scrim = Color(0xAA0A0716)
        )
    }
}

fun buildMochiExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFF9B7BFF) else Color(0xFF7B5BF2)
    val onAccent = resolveAccentOnColor(accent)
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF3EEFC),
            surfaceRecessed = Color(0xFFE7DFF8),
            surface = Color(0xFFFAF8FF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFECE4FA),
            border = Color(0xFFDCD0F5),
            borderSubtle = Color(0xFFEBE4FA),
            textPrimary = Color(0xFF231B3E),
            textSecondary = Color(0xFF625884),
            textTertiary = Color(0xFF9287B4),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.13f),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF34C77B),
            successSoft = Color(0xFF34C77B).copy(alpha = 0.14f),
            warning = Color(0xFFFF8B3D),
            warningSoft = Color(0xFFFF8B3D).copy(alpha = 0.14f),
            danger = Color(0xFFF05270),
            dangerSoft = Color(0xFFF05270).copy(alpha = 0.13f),
            skipped = Color(0xFF9287B4),
            glassFill = Color(0xE0FAF8FF),
            glassBottomFill = Color(0xEBFFFFFF),
            glassLensFill = accent.copy(alpha = 0.15f),
            glassHighlight = Color(0xFAFFFFFF),
            glassRimBottom = accent.copy(alpha = 0.18f),
            scrim = Color(0x66231B3E)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF141024),
            surfaceRecessed = Color(0xFF1A1430),
            surface = Color(0xFF231C3E),
            surfaceElevated = Color(0xFF2C234D),
            surfaceMuted = Color(0xFF342A59),
            border = Color(0xFF473B75),
            borderSubtle = Color(0xFF332956),
            textPrimary = Color(0xFFF7F4FF),
            textSecondary = Color(0xFFC7BCE6),
            textTertiary = Color(0xFF9084B5),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.20f),
            accentBorder = accent.copy(alpha = 0.44f),
            success = Color(0xFF45D98B),
            successSoft = Color(0xFF45D98B).copy(alpha = 0.17f),
            warning = Color(0xFFFFA057),
            warningSoft = Color(0xFFFFA057).copy(alpha = 0.17f),
            danger = Color(0xFFFF6B86),
            dangerSoft = Color(0xFFFF6B86).copy(alpha = 0.16f),
            skipped = Color(0xFF9084B5),
            glassFill = Color(0xDC231C3E),
            glassBottomFill = Color(0xEB201A38),
            glassLensFill = accent.copy(alpha = 0.22f),
            glassHighlight = Color(0x1EFFFFFF),
            glassRimBottom = Color(0x14FFFFFF),
            scrim = Color(0xAA0C0916)
        )
    }
}

fun buildAuraExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFF8E80FA) else Color(0xFF7364F0)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color.White
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF2F1F7),
            surfaceRecessed = Color(0xFFEEECF7),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFAF9FE),
            surfaceMuted = Color(0xFFEBE7F8),
            border = Color(0xFFE6E1F6),
            borderSubtle = Color(0xFFF1EEFB),
            textPrimary = Color(0xFF161524),
            textSecondary = Color(0xFF6B697D),
            textTertiary = Color(0xFF6D6B7C),
            accent = accent,
            onAccent = onAccent,
            accentSoft = Color(0xFFEAE6FD),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF0C855D),
            successSoft = Color(0xFFDCF7EA),
            warning = Color(0xFFBD5711),
            warningSoft = Color(0xFFFBF0E6),
            danger = Color(0xFFD53D3D),
            dangerSoft = Color(0xFFFEE2E2),
            skipped = Color(0xFF9895AD),
            glassFill = Color(0xCCFFFFFF),
            glassBottomFill = Color(0xDEFAF9FE),
            glassLensFill = accent.copy(alpha = 0.14f),
            glassHighlight = Color(0xF5FFFFFF),
            glassRimBottom = accent.copy(alpha = 0.16f),
            scrim = Color(0x55161524)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF0B0A14),
            surfaceRecessed = Color(0xFF110F1E),
            surface = Color(0xFF19172B),
            surfaceElevated = Color(0xFF1D1A32),
            surfaceMuted = Color(0xFF25213E),
            border = Color(0xFF332D54),
            borderSubtle = Color(0xFF241F3B),
            textPrimary = Color(0xFFF5F3FF),
            textSecondary = Color(0xFFC0BAE0),
            textTertiary = Color(0xFF8B84AD),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.20f),
            accentBorder = accent.copy(alpha = 0.44f),
            success = Color(0xFF34D399),
            successSoft = Color(0xFF34D399).copy(alpha = 0.16f),
            warning = Color(0xFFFB923C),
            warningSoft = Color(0xFFFB923C).copy(alpha = 0.16f),
            danger = Color(0xFFFB7185),
            dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
            skipped = Color(0xFF8B84AD),
            glassFill = Color(0xD8161426),
            glassBottomFill = Color(0xE8110F1E),
            glassLensFill = accent.copy(alpha = 0.20f),
            glassHighlight = Color(0x1EFFFFFF),
            glassRimBottom = Color(0x14FFFFFF),
            scrim = Color(0xB307060D)
        )
    }
}

fun applyResolvedAppearanceToColors(
    base: ExecutingColors,
    resolved: ResolvedAppearance
): ExecutingColors {
    val isBaseClassic = resolved.edition == AppEdition.CLASSIC
    val tunedAccent = if (isBaseClassic) {
        ThemeAccentCatalog.resolveColor(
            edition = AppEdition.CLASSIC,
            isDark = base.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity,
            legacyClassicPalette = resolved.accentPalette
        )
    } else {
        base.accent
    }
    val tunedOnAccent = if (isBaseClassic) resolveAccentOnColor(tunedAccent) else base.onAccent
    if (resolved.liteMode) {
        return base.copy(
            accent = tunedAccent,
            onAccent = tunedOnAccent,
            accentSoft = if (isBaseClassic) tunedAccent.copy(alpha = if (base.isDark) 0.16f else 0.11f) else base.accentSoft,
            accentBorder = if (isBaseClassic) tunedAccent.copy(alpha = 0.32f) else base.accentBorder,
            surface = base.surface.copy(alpha = 1f),
            surfaceElevated = base.surfaceElevated.copy(alpha = 1f),
            glassFill = base.surface.copy(alpha = 1f),
            glassBottomFill = base.surfaceElevated.copy(alpha = 1f),
            glassLensFill = if (isBaseClassic) tunedAccent.copy(alpha = if (base.isDark) 0.18f else 0.12f) else base.glassLensFill,
            glassHighlight = base.border,
            glassRimBottom = base.borderSubtle
        )
    }
    return base.copy(
        accent = tunedAccent,
        onAccent = tunedOnAccent,
        accentSoft = if (isBaseClassic) tunedAccent.copy(alpha = if (base.isDark) 0.16f else 0.11f) else base.accentSoft,
        accentBorder = if (isBaseClassic) tunedAccent.copy(alpha = 0.36f) else base.accentBorder,
        surface = base.surface.copy(alpha = 1f),
        surfaceElevated = base.surfaceElevated.copy(alpha = 1f),
        glassFill = base.glassFill.copy(
            alpha = if (resolved.glassEnabled) resolved.effectiveTransparency.coerceIn(0.35f, 0.98f) else 1f
        ),
        glassBottomFill = base.glassBottomFill.copy(
            alpha = if (resolved.glassEnabled) (resolved.effectiveTransparency + 0.04f).coerceIn(0.40f, 0.98f) else 1f
        )
    )
}
