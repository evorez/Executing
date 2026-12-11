package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import `in`.evorez.executing.domain.model.AccentPalette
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
    AccentPalette.CRIMSON -> AccentTones(
        darkPrimary = Color(0xFFE94E58),
        lightPrimary = Color(0xFFC82E38),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.SAPPHIRE -> AccentTones(
        darkPrimary = Color(0xFF6B9EFF),
        lightPrimary = Color(0xFF2864D6),
        darkOnAccent = Color(0xFF061226),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.AMETHYST -> AccentTones(
        darkPrimary = Color(0xFFB596FF),
        lightPrimary = Color(0xFF6E47D9),
        darkOnAccent = Color(0xFF14092E),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.EMERALD -> AccentTones(
        darkPrimary = Color(0xFF3FD59F),
        lightPrimary = Color(0xFF148F63),
        darkOnAccent = Color(0xFF041F15),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.GOLDEN -> AccentTones(
        darkPrimary = Color(0xFFE6BE6A),
        lightPrimary = Color(0xFFA87918),
        darkOnAccent = Color(0xFF221704),
        lightOnAccent = Color(0xFFFFFFFF)
    )
}

fun buildExecutingColors(
    baseAppearance: BaseAppearance,
    accentPalette: AccentPalette,
    systemIsDark: Boolean,
    accentIntensity: Float = 1.0f
): ExecutingColors {
    val resolvedBase = when (baseAppearance) {
        BaseAppearance.SYSTEM -> if (systemIsDark) BaseAppearance.EVOREZ_DARK else BaseAppearance.PORCELAIN_WHITE
        else -> baseAppearance
    }

    val tones = accentTonesFor(accentPalette)
    val clampedIntensity = accentIntensity.coerceIn(0.6f, 1.15f)

    return when (resolvedBase) {
        BaseAppearance.OBSIDIAN_AMOLED -> {
            val rawAccent = tones.darkPrimary
            val neutralAnchor = Color(0xFFB8BDC8)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
            ExecutingColors(
                isDark = true,
                isAmoled = true,
                background = Color(0xFF000000),
                surfaceRecessed = Color(0xFF060709),
                surface = Color(0xFF0B0D10),
                surfaceElevated = Color(0xFF13161B),
                surfaceMuted = Color(0xFF1A1E25),
                border = Color(0xFF282D37),
                borderSubtle = Color(0xFF171A20),
                textPrimary = Color(0xFFF4F5F7),
                textSecondary = Color(0xFF9EA4B0),
                textTertiary = Color(0xFF616774),
                accent = accent,
                onAccent = tones.darkOnAccent,
                accentSoft = accent.copy(alpha = 0.13f),
                accentBorder = accent.copy(alpha = 0.36f),
                success = Color(0xFF42CF97),
                successSoft = Color(0xFF42CF97).copy(alpha = 0.13f),
                warning = Color(0xFFE8B95B),
                warningSoft = Color(0xFFE8B95B).copy(alpha = 0.14f),
                danger = Color(0xFFED5E68),
                dangerSoft = Color(0xFFED5E68).copy(alpha = 0.14f),
                skipped = Color(0xFF7B8290),
                glassFill = Color(0xBF12151B),
                glassBottomFill = Color(0xD80A0C10),
                glassLensFill = Color(0x30FFFFFF),
                glassHighlight = Color(0x4AFFFFFF),
                glassRimBottom = Color(0x18FFFFFF),
                scrim = Color(0xCC000000)
            )
        }

        BaseAppearance.EVOREZ_DARK, BaseAppearance.SYSTEM -> {
            val rawAccent = tones.darkPrimary
            val neutralAnchor = Color(0xFFB8BDC8)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
            ExecutingColors(
                isDark = true,
                isAmoled = false,
                background = Color(0xFF0E1014),
                surfaceRecessed = Color(0xFF12151B),
                surface = Color(0xFF161920),
                surfaceElevated = Color(0xFF1E222B),
                surfaceMuted = Color(0xFF262B36),
                border = Color(0xFF313846),
                borderSubtle = Color(0xFF222731),
                textPrimary = Color(0xFFF3F5F8),
                textSecondary = Color(0xFFA4ACB9),
                textTertiary = Color(0xFF6C7382),
                accent = accent,
                onAccent = tones.darkOnAccent,
                accentSoft = accent.copy(alpha = 0.14f),
                accentBorder = accent.copy(alpha = 0.38f),
                success = Color(0xFF45D49D),
                successSoft = Color(0xFF45D49D).copy(alpha = 0.14f),
                warning = Color(0xFFEABC61),
                warningSoft = Color(0xFFEABC61).copy(alpha = 0.15f),
                danger = Color(0xFFEF626C),
                dangerSoft = Color(0xFFEF626C).copy(alpha = 0.15f),
                skipped = Color(0xFF868E9E),
                glassFill = Color(0xC21A1E27),
                glassBottomFill = Color(0xDB12151C),
                glassLensFill = Color(0x2EFFFFFF),
                glassHighlight = Color(0x4DFFFFFF),
                glassRimBottom = Color(0x1CFFFFFF),
                scrim = Color(0xB8090B0E)
            )
        }

        BaseAppearance.PAPER_LEDGER -> {
            val rawAccent = tones.lightPrimary
            val neutralAnchor = Color(0xFF5D574C)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
            ExecutingColors(
                isDark = false,
                isAmoled = false,
                background = Color(0xFFF4EFE4),
                surfaceRecessed = Color(0xFFECE5D7),
                surface = Color(0xFFFCF8F0),
                surfaceElevated = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFE6DEC9),
                border = Color(0xFFD5CBB8),
                borderSubtle = Color(0xFFE4DDD0),
                textPrimary = Color(0xFF1D1B17),
                textSecondary = Color(0xFF5E584E),
                textTertiary = Color(0xFF8B8375),
                accent = accent,
                onAccent = tones.lightOnAccent,
                accentSoft = accent.copy(alpha = 0.11f),
                accentBorder = accent.copy(alpha = 0.32f),
                success = Color(0xFF16855A),
                successSoft = Color(0xFF16855A).copy(alpha = 0.11f),
                warning = Color(0xFFB37914),
                warningSoft = Color(0xFFB37914).copy(alpha = 0.12f),
                danger = Color(0xFFC5323D),
                dangerSoft = Color(0xFFC5323D).copy(alpha = 0.11f),
                skipped = Color(0xFF8A8378),
                glassFill = Color(0xD4FDF9F2),
                glassBottomFill = Color(0xE8F1EADA),
                glassLensFill = Color(0x88FFFFFF),
                glassHighlight = Color(0xCCFFFFFF),
                glassRimBottom = Color(0x331D1B17),
                scrim = Color(0x881C1914)
            )
        }

        BaseAppearance.PORCELAIN_WHITE -> {
            val rawAccent = tones.lightPrimary
            val neutralAnchor = Color(0xFF5B616E)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
            ExecutingColors(
                isDark = false,
                isAmoled = false,
                background = Color(0xFFF5F6F8),
                surfaceRecessed = Color(0xFFECEEF3),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFE8EBF2),
                border = Color(0xFFD6DCE6),
                borderSubtle = Color(0xFFE7EAF1),
                textPrimary = Color(0xFF11141B),
                textSecondary = Color(0xFF586070),
                textTertiary = Color(0xFF8A92A2),
                accent = accent,
                onAccent = tones.lightOnAccent,
                accentSoft = accent.copy(alpha = 0.10f),
                accentBorder = accent.copy(alpha = 0.32f),
                success = Color(0xFF158A5E),
                successSoft = Color(0xFF158A5E).copy(alpha = 0.11f),
                warning = Color(0xFFBB7C10),
                warningSoft = Color(0xFFBB7C10).copy(alpha = 0.11f),
                danger = Color(0xFFCC333F),
                dangerSoft = Color(0xFFCC333F).copy(alpha = 0.11f),
                skipped = Color(0xFF878FA0),
                glassFill = Color(0xD9FFFFFF),
                glassBottomFill = Color(0xEBEEF0F5),
                glassLensFill = Color(0x96FFFFFF),
                glassHighlight = Color(0xE0FFFFFF),
                glassRimBottom = Color(0x2411141B),
                scrim = Color(0x80101319)
            )
        }
    }
}
