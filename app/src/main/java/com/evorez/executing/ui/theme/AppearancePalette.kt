package com.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance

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
): Color {
    val neutralAnchor = if (isDark) Color(0xFFB8BDC8) else Color(0xFF5B616E)
    val clamped = accentIntensity.coerceIn(0.6f, 1.15f)
    return when {
        clamped < 1f -> lerp(neutralAnchor, rawAccent, clamped)
        clamped > 1f -> {
            val boostT = ((clamped - 1f) / 0.15f).coerceIn(0f, 1f) * 0.25f
            val boostTarget = if (isDark) Color.White else Color.Black
            lerp(rawAccent, boostTarget, boostT)
        }
        else -> rawAccent
    }
}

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
    accentIntensity: Float = 1.0f
): ExecutingColors {
    val resolvedBase = when (baseAppearance) {
        BaseAppearance.SYSTEM -> if (systemIsDark) BaseAppearance.AMOLED else BaseAppearance.WHITE
        else -> baseAppearance
    }

    val tones = accentTonesFor(accentPalette)

    return when (resolvedBase) {
        BaseAppearance.AMOLED, BaseAppearance.SYSTEM -> {
            val accent = tuneAccentVibrancy(tones.darkPrimary, isDark = true, accentIntensity = accentIntensity)
            ExecutingColors(
                isDark = true,
                isAmoled = true,
                background = Color(0xFF000000),
                surfaceRecessed = Color(0xFF08090C),
                surface = Color(0xFF0F1116),
                surfaceElevated = Color(0xFF171A22),
                surfaceMuted = Color(0xFF1E222C),
                border = Color(0xFF262C37),
                borderSubtle = Color(0xFF171B23),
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
                glassFill = Color(0x8016161C),
                glassBottomFill = Color(0x8016161C),
                glassLensFill = Color(0x16FFFFFF),
                glassHighlight = Color(0x4AFFFFFF),
                glassRimBottom = Color(0x18FFFFFF),
                scrim = Color(0xCC000000)
            )
        }

        BaseAppearance.WHITE -> {
            val accent = tuneAccentVibrancy(tones.lightPrimary, isDark = false, accentIntensity = accentIntensity)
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
    darkMode: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFF7CFF1B) else Color(0xFF16A34A)
    val onAccent = if (darkMode) Color(0xFF061204) else Color.White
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
            isAmoled = false,
            background = Color(0xFF070C07),
            surfaceRecessed = Color(0xFF0C140C),
            surface = Color(0xFF111D11),
            surfaceElevated = Color(0xFF162616),
            surfaceMuted = Color(0xFF1C301C),
            border = Color(0xFF284628),
            borderSubtle = Color(0xFF1D331D),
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
            glassFill = Color(0xB3111D11),
            glassBottomFill = Color(0xCC111D11),
            glassLensFill = accent.copy(alpha = 0.18f),
            glassHighlight = Color(0x30FFFFFF),
            glassRimBottom = Color(0x20FFFFFF),
            scrim = Color(0xAA040804)
        )
    }
}

fun buildObsidianExecutingColors(
    darkMode: Boolean,
    amoledBlack: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFFA78BFA) else Color(0xFF6D28D9)
    val onAccent = if (darkMode) Color(0xFF0C0914) else Color.White
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF7F5FA),
            surfaceRecessed = Color(0xFFEEEAF6),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFEBE5F5),
            border = Color(0xFFDAD2EC),
            borderSubtle = Color(0xFFEEEAF7),
            textPrimary = Color(0xFF15121F),
            textSecondary = Color(0xFF5A5270),
            textTertiary = Color(0xFF8A81A1),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF059669),
            successSoft = Color(0xFF059669).copy(alpha = 0.12f),
            warning = Color(0xFFC58917),
            warningSoft = Color(0xFFC58917).copy(alpha = 0.12f),
            danger = Color(0xFFE11D48),
            dangerSoft = Color(0xFFE11D48).copy(alpha = 0.12f),
            skipped = Color(0xFF8A81A1),
            glassFill = Color(0xD4FFFFFF),
            glassBottomFill = Color(0xDEFFFFFF),
            glassLensFill = accent.copy(alpha = 0.14f),
            glassHighlight = Color(0xF0FFFFFF),
            glassRimBottom = Color(0xFFC58917).copy(alpha = 0.24f),
            scrim = Color(0x6615121F)
        )
    } else {
        val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF06060B)
        ExecutingColors(
            isDark = true,
            isAmoled = amoledBlack,
            background = bg,
            surfaceRecessed = Color(0xFF0B0A12),
            surface = Color(0xFF11101C),
            surfaceElevated = Color(0xFF191727),
            surfaceMuted = Color(0xFF221F33),
            border = Color(0xFF312C48),
            borderSubtle = Color(0xFF211E32),
            textPrimary = Color(0xFFF7F5FC),
            textSecondary = Color(0xFFB5ADC9),
            textTertiary = Color(0xFF7D7494),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.18f),
            accentBorder = Color(0xFFF5C451).copy(alpha = 0.42f),
            success = Color(0xFF34D399),
            successSoft = Color(0xFF34D399).copy(alpha = 0.16f),
            warning = Color(0xFFF5C451),
            warningSoft = Color(0xFFF5C451).copy(alpha = 0.16f),
            danger = Color(0xFFFB7185),
            dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
            skipped = Color(0xFF897AAD),
            glassFill = Color(0xB3150E26),
            glassBottomFill = Color(0xCC150E26),
            glassLensFill = accent.copy(alpha = 0.22f),
            glassHighlight = Color(0x36FFFFFF),
            glassRimBottom = Color(0x22FFFFFF),
            scrim = Color(0xCC000000)
        )
    }
}

fun buildNeonExecutingColors(
    darkMode: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFF00F0FF) else Color(0xFF00A6C4)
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
            background = Color(0xFF05060A),
            surfaceRecessed = Color(0xFF080B14),
            surface = Color(0xFF0D1224),
            surfaceElevated = Color(0xFF131A33),
            surfaceMuted = Color(0xFF1A2342),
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
            glassFill = Color(0xBA0D1224),
            glassBottomFill = Color(0xD4080B14),
            glassLensFill = accent.copy(alpha = 0.20f),
            glassHighlight = Color(0x3800F5D4),
            glassRimBottom = Color(0x33FF00B8),
            scrim = Color(0xCC05060A)
        )
    }
}

fun buildLuminaExecutingColors(
    darkMode: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFF8B5CF6) else Color(0xFF7C3AED)
    val onAccent = Color.White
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
            glassFill = Color(0xB31F183B),
            glassBottomFill = Color(0xCC1F183B),
            glassLensFill = accent.copy(alpha = 0.18f),
            glassHighlight = Color(0x36FFFFFF),
            glassRimBottom = Color(0x22FFFFFF),
            scrim = Color(0xAA0A0716)
        )
    }
}

fun buildMochiExecutingColors(
    darkMode: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFF9B7BFF) else Color(0xFF7B5BF2)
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
            glassFill = Color(0xCC231C3E),
            glassBottomFill = Color(0xDD2C234D),
            glassLensFill = accent.copy(alpha = 0.22f),
            glassHighlight = Color(0x30FFFFFF),
            glassRimBottom = Color(0x1EFFFFFF),
            scrim = Color(0xAA0C0916)
        )
    }
}

fun buildAuraExecutingColors(
    darkMode: Boolean
): ExecutingColors {
    val accent = if (darkMode) Color(0xFF8E80FA) else Color(0xFF7364F0)
    val onAccent = Color.White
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
            glassFill = Color(0xBA161426),
            glassBottomFill = Color(0xD4110F1E),
            glassLensFill = accent.copy(alpha = 0.20f),
            glassHighlight = Color(0x2EFFFFFF),
            glassRimBottom = Color(0x1EFFFFFF),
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
        resolveAccentColorForDarkMode(base.isDark, resolved.accentPalette, resolved.accentIntensity)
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
