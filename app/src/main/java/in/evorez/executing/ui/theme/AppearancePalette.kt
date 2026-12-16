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
        darkPrimary = Color(0xFF2E7BFF),
        lightPrimary = Color(0xFF195CE0),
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
                background = Color(0xFF000000),
                surfaceRecessed = Color(0xFF060709),
                surface = Color(0xFF0C0E12),
                surfaceElevated = Color(0xFF12151C),
                surfaceMuted = Color(0xFF181C24),
                border = Color(0xFF232833),
                borderSubtle = Color(0xFF161A22),
                textPrimary = Color(0xFFF3F5F8),
                textSecondary = Color(0xFFB4BAC6),
                textTertiary = Color(0xFF8C94A3),
                accent = accent,
                onAccent = resolveAccentOnColor(accent),
                accentSoft = accent.copy(alpha = 0.14f),
                accentBorder = accent.copy(alpha = 0.36f),
                success = Color(0xFF18D46B),
                successSoft = Color(0xFF18D46B).copy(alpha = 0.14f),
                warning = Color(0xFFFFCA28),
                warningSoft = Color(0xFFFFCA28).copy(alpha = 0.14f),
                danger = Color(0xFFFF404E),
                dangerSoft = Color(0xFFFF404E).copy(alpha = 0.14f),
                skipped = Color(0xFF9198A6),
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
                background = Color(0xFFF7F8FA),
                surfaceRecessed = Color(0xFFEDF0F5),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFE6E9F0),
                border = Color(0xFFD6DCE6),
                borderSubtle = Color(0xFFE7EAF1),
                textPrimary = Color(0xFF11141B),
                textSecondary = Color(0xFF4A5262),
                textTertiary = Color(0xFF687080),
                accent = accent,
                onAccent = resolveAccentOnColor(accent),
                accentSoft = accent.copy(alpha = 0.10f),
                accentBorder = accent.copy(alpha = 0.32f),
                success = Color(0xFF158A5E),
                successSoft = Color(0xFF158A5E).copy(alpha = 0.11f),
                warning = Color(0xFFBB7C10),
                warningSoft = Color(0xFFBB7C10).copy(alpha = 0.11f),
                danger = Color(0xFFCC333F),
                dangerSoft = Color(0xFFCC333F).copy(alpha = 0.11f),
                skipped = Color(0xFF687080),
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
            background = Color(0xFFF2F7F2),
            surfaceRecessed = Color(0xFFE6EFE6),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFDFEBDF),
            border = Color(0xFFC8DCC8),
            borderSubtle = Color(0xFFDFEBDF),
            textPrimary = Color(0xFF0C1A0E),
            textSecondary = Color(0xFF425945),
            textTertiary = Color(0xFF6B846F),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF16A34A),
            successSoft = Color(0xFF16A34A).copy(alpha = 0.13f),
            warning = Color(0xFFD97706),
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
            surface = Color(0xFF0B100B),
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
            background = Color(0xFFF1F5FF),
            surfaceRecessed = Color(0xFFE5ECFA),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFDDE7FA),
            border = Color(0xFFC5D5F2),
            borderSubtle = Color(0xFFE3ECFC),
            textPrimary = Color(0xFF0A1228),
            textSecondary = Color(0xFF435375),
            textTertiary = Color(0xFF7182A6),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.38f),
            success = Color(0xFF4D9E00),
            successSoft = Color(0xFF4D9E00).copy(alpha = 0.12f),
            warning = Color(0xFFD97706),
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
            textTertiary = Color(0xFF66779E),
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
            background = Color(0xFFF7F6FC),
            surfaceRecessed = Color(0xFFF0EDF9),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFAF9FE),
            surfaceMuted = Color(0xFFEBE7F8),
            border = Color(0xFFE6E1F6),
            borderSubtle = Color(0xFFF1EEFB),
            textPrimary = Color(0xFF161524),
            textSecondary = Color(0xFF6B697D),
            textTertiary = Color(0xFF9895AD),
            accent = accent,
            onAccent = onAccent,
            accentSoft = Color(0xFFEAE6FD),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF10B981),
            successSoft = Color(0xFFDCF7EA),
            warning = Color(0xFFF97316),
            warningSoft = Color(0xFFFBF0E6),
            danger = Color(0xFFEF4444),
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
            surface = Color(0xFF161426),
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

fun buildVanguardExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFFFF3644) else Color(0xFFC81D2A)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color.White
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF6EFE0),
            surfaceRecessed = Color(0xFFECE1CB),
            surface = Color(0xFFFCF8EE),
            surfaceElevated = Color(0xFFFFFCF5),
            surfaceMuted = Color(0xFFE4D8BF),
            border = Color(0xFF121A2C),
            borderSubtle = Color(0xFF283553),
            textPrimary = Color(0xFF0E1629),
            textSecondary = Color(0xFF2B3856),
            textTertiary = Color(0xFF566380),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.13f),
            accentBorder = Color(0xFF121A2C),
            success = Color(0xFF15803D),
            successSoft = Color(0xFFDCFCE7),
            warning = Color(0xFFD97706),
            warningSoft = Color(0xFFFEF3C7),
            danger = Color(0xFFB91C1C),
            dangerSoft = Color(0xFFFEE2E2),
            skipped = Color(0xFF566380),
            glassFill = Color(0xDEFCF8EE),
            glassBottomFill = Color(0xEBFCF8EE),
            glassLensFill = accent.copy(alpha = 0.16f),
            glassHighlight = Color(0xF5FFFDF7),
            glassRimBottom = Color(0xFF0E1629).copy(alpha = 0.28f),
            scrim = Color(0x880B1222)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF091020),
            surfaceRecessed = Color(0xFF0E172D),
            surface = Color(0xFF131E38),
            surfaceElevated = Color(0xFF192748),
            surfaceMuted = Color(0xFF213159),
            border = Color(0xFF3C4F7E),
            borderSubtle = Color(0xFF2A3A61),
            textPrimary = Color(0xFFFAF3E3),
            textSecondary = Color(0xFFD5CCB7),
            textTertiary = Color(0xFF9AA5BE),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.20f),
            accentBorder = accent.copy(alpha = 0.60f),
            success = Color(0xFF22C55E),
            successSoft = Color(0xFF22C55E).copy(alpha = 0.18f),
            warning = Color(0xFFFBBF24),
            warningSoft = Color(0xFFFBBF24).copy(alpha = 0.18f),
            danger = Color(0xFFFF4D5E),
            dangerSoft = Color(0xFFFF4D5E).copy(alpha = 0.18f),
            skipped = Color(0xFF9AA5BE),
            glassFill = Color(0xDC131E38),
            glassBottomFill = Color(0xEA0E172D),
            glassLensFill = accent.copy(alpha = 0.22f),
            glassHighlight = Color(0x28FAF3E3),
            glassRimBottom = Color(0x22040710),
            scrim = Color(0xC4050914)
        )
    }
}

fun buildIronRealmExecutingColors(
    darkMode: Boolean,
    accentOverride: Color? = null
): ExecutingColors {
    val accent = accentOverride ?: if (darkMode) Color(0xFFD4A74A) else Color(0xFF9A6B16)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color(0xFF14110B)
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF3EBD6),
            surfaceRecessed = Color(0xFFE7DBC0),
            surface = Color(0xFFFAF4E6),
            surfaceElevated = Color(0xFFFFFDF7),
            surfaceMuted = Color(0xFFDFD1B4),
            border = Color(0xFF8C7245),
            borderSubtle = Color(0xFFBBA882),
            textPrimary = Color(0xFF1E1A15),
            textSecondary = Color(0xFF4A3F30),
            textTertiary = Color(0xFF766650),
            accent = accent,
            onAccent = if (accentOverride == null) Color.White else onAccent,
            accentSoft = accent.copy(alpha = 0.14f),
            accentBorder = accent.copy(alpha = 0.55f),
            success = Color(0xFF15803D),
            successSoft = Color(0xFFDCFCE7),
            warning = Color(0xFFB45309),
            warningSoft = Color(0xFFFEF3C7),
            danger = Color(0xFF9E1C22),
            dangerSoft = Color(0xFFFEE2E2),
            skipped = Color(0xFF766650),
            glassFill = Color(0xDEFAF4E6),
            glassBottomFill = Color(0xEBFAF4E6),
            glassLensFill = accent.copy(alpha = 0.15f),
            glassHighlight = Color(0xF5FFFDF7),
            glassRimBottom = Color(0xFF4A3F30).copy(alpha = 0.22f),
            scrim = Color(0x8816120D)
        )
    } else {
        ExecutingColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF0B0C10),
            surfaceRecessed = Color(0xFF101218),
            surface = Color(0xFF151821),
            surfaceElevated = Color(0xFF1C202B),
            surfaceMuted = Color(0xFF232836),
            border = Color(0xFF5A4929),
            borderSubtle = Color(0xFF342E22),
            textPrimary = Color(0xFFEFE7D6),
            textSecondary = Color(0xFFC7B99D),
            textTertiary = Color(0xFF8F836C),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.18f),
            accentBorder = accent.copy(alpha = 0.52f),
            success = Color(0xFF22C55E),
            successSoft = Color(0xFF22C55E).copy(alpha = 0.18f),
            warning = Color(0xFFF59E0B),
            warningSoft = Color(0xFFF59E0B).copy(alpha = 0.18f),
            danger = Color(0xFFD9383E),
            dangerSoft = Color(0xFFD9383E).copy(alpha = 0.20f),
            skipped = Color(0xFF8F836C),
            glassFill = Color(0xDC151821),
            glassBottomFill = Color(0xEA0E1016),
            glassLensFill = accent.copy(alpha = 0.20f),
            glassHighlight = Color(0x24F3DFB4),
            glassRimBottom = Color(0x28040507),
            scrim = Color(0xC8050608)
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
