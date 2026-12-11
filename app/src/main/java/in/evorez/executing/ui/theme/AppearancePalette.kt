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
    val glassLensFill: Color,
    val glassHighlight: Color,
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
        darkPrimary = Color(0xFFF34C55),
        lightPrimary = Color(0xFFD6323C),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.SAPPHIRE -> AccentTones(
        darkPrimary = Color(0xFF659BFF),
        lightPrimary = Color(0xFF2D6CE0),
        darkOnAccent = Color(0xFF071326),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.AMETHYST -> AccentTones(
        darkPrimary = Color(0xFFB292FF),
        lightPrimary = Color(0xFF724CE0),
        darkOnAccent = Color(0xFF160B30),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.EMERALD -> AccentTones(
        darkPrimary = Color(0xFF42D6A0),
        lightPrimary = Color(0xFF159B6B),
        darkOnAccent = Color(0xFF052017),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.GOLDEN -> AccentTones(
        darkPrimary = Color(0xFFE8C16D),
        lightPrimary = Color(0xFFB3831E),
        darkOnAccent = Color(0xFF241904),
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
            val neutralAnchor = Color(0xFFB8BCC6)
            val accent = if (clampedIntensity < 1f) {
                lerp(neutralAnchor, rawAccent, clampedIntensity)
            } else rawAccent
            ExecutingColors(
                isDark = true,
                isAmoled = true,
                background = Color(0xFF000000),
                surface = Color(0xFF0B0C0E),
                surfaceElevated = Color(0xFF14161A),
                surfaceMuted = Color(0xFF1A1D23),
                border = Color(0xFF262A32),
                borderSubtle = Color(0xFF181B20),
                textPrimary = Color(0xFFF5F6F8),
                textSecondary = Color(0xFFA0A6B2),
                textTertiary = Color(0xFF666C78),
                accent = accent,
                onAccent = tones.darkOnAccent,
                accentSoft = accent.copy(alpha = 0.14f),
                accentBorder = accent.copy(alpha = 0.42f),
                success = Color(0xFF3FD098),
                successSoft = Color(0xFF3FD098).copy(alpha = 0.14f),
                warning = Color(0xFFE9BA59),
                warningSoft = Color(0xFFE9BA59).copy(alpha = 0.15f),
                danger = Color(0xFFEF5A64),
                dangerSoft = Color(0xFFEF5A64).copy(alpha = 0.15f),
                skipped = Color(0xFF7B8291),
                glassFill = Color(0xD6121418),
                glassLensFill = accent.copy(alpha = 0.19f),
                glassHighlight = Color(0x38FFFFFF),
                scrim = Color(0xCC000000)
            )
        }

        BaseAppearance.EVOREZ_DARK, BaseAppearance.SYSTEM -> {
            val rawAccent = tones.darkPrimary
            val neutralAnchor = Color(0xFFB8BCC6)
            val accent = if (clampedIntensity < 1f) {
                lerp(neutralAnchor, rawAccent, clampedIntensity)
            } else rawAccent
            ExecutingColors(
                isDark = true,
                isAmoled = false,
                background = Color(0xFF111317),
                surface = Color(0xFF181B21),
                surfaceElevated = Color(0xFF20242C),
                surfaceMuted = Color(0xFF262B35),
                border = Color(0xFF313744),
                borderSubtle = Color(0xFF242933),
                textPrimary = Color(0xFFF2F4F8),
                textSecondary = Color(0xFFA8AFBC),
                textTertiary = Color(0xFF717886),
                accent = accent,
                onAccent = tones.darkOnAccent,
                accentSoft = accent.copy(alpha = 0.16f),
                accentBorder = accent.copy(alpha = 0.45f),
                success = Color(0xFF45D49D),
                successSoft = Color(0xFF45D49D).copy(alpha = 0.15f),
                warning = Color(0xFFEBBE61),
                warningSoft = Color(0xFFEBBE61).copy(alpha = 0.16f),
                danger = Color(0xFFF0606A),
                dangerSoft = Color(0xFFF0606A).copy(alpha = 0.16f),
                skipped = Color(0xFF8890A0),
                glassFill = Color(0xD91A1D24),
                glassLensFill = accent.copy(alpha = 0.21f),
                glassHighlight = Color(0x3DFFFFFF),
                scrim = Color(0xB8090B0E)
            )
        }

        BaseAppearance.PAPER_LEDGER -> {
            val rawAccent = tones.lightPrimary
            val neutralAnchor = Color(0xFF5D574C)
            val accent = if (clampedIntensity < 1f) {
                lerp(neutralAnchor, rawAccent, clampedIntensity)
            } else rawAccent
            ExecutingColors(
                isDark = false,
                isAmoled = false,
                background = Color(0xFFF6F1E7),
                surface = Color(0xFFFDF9F1),
                surfaceElevated = Color(0xFFF0E9DB),
                surfaceMuted = Color(0xFFE7DFCF),
                border = Color(0xFFD6CCBA),
                borderSubtle = Color(0xFFE5DDD0),
                textPrimary = Color(0xFF1F1D19),
                textSecondary = Color(0xFF5F594F),
                textTertiary = Color(0xFF8C8476),
                accent = accent,
                onAccent = tones.lightOnAccent,
                accentSoft = accent.copy(alpha = 0.13f),
                accentBorder = accent.copy(alpha = 0.36f),
                success = Color(0xFF17875B),
                successSoft = Color(0xFF17875B).copy(alpha = 0.12f),
                warning = Color(0xFFB57B14),
                warningSoft = Color(0xFFB57B14).copy(alpha = 0.13f),
                danger = Color(0xFFC9333E),
                dangerSoft = Color(0xFFC9333E).copy(alpha = 0.12f),
                skipped = Color(0xFF8C857A),
                glassFill = Color(0xE0FBF7EE),
                glassLensFill = accent.copy(alpha = 0.14f),
                glassHighlight = Color(0x8FFFFFFF),
                scrim = Color(0x881C1914)
            )
        }

        BaseAppearance.PORCELAIN_WHITE -> {
            val rawAccent = tones.lightPrimary
            val neutralAnchor = Color(0xFF5B616E)
            val accent = if (clampedIntensity < 1f) {
                lerp(neutralAnchor, rawAccent, clampedIntensity)
            } else rawAccent
            ExecutingColors(
                isDark = false,
                isAmoled = false,
                background = Color(0xFFF8F9FB),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF1F3F7),
                surfaceMuted = Color(0xFFE9ECF2),
                border = Color(0xFFD9DEE8),
                borderSubtle = Color(0xFFE7EBF2),
                textPrimary = Color(0xFF12151C),
                textSecondary = Color(0xFF586070),
                textTertiary = Color(0xFF8890A0),
                accent = accent,
                onAccent = tones.lightOnAccent,
                accentSoft = accent.copy(alpha = 0.12f),
                accentBorder = accent.copy(alpha = 0.36f),
                success = Color(0xFF168C5F),
                successSoft = Color(0xFF168C5F).copy(alpha = 0.12f),
                warning = Color(0xFFBD7E10),
                warningSoft = Color(0xFFBD7E10).copy(alpha = 0.12f),
                danger = Color(0xFFCF3440),
                dangerSoft = Color(0xFFCF3440).copy(alpha = 0.12f),
                skipped = Color(0xFF878FA0),
                glassFill = Color(0xE3FFFFFF),
                glassLensFill = accent.copy(alpha = 0.13f),
                glassHighlight = Color(0x99FFFFFF),
                scrim = Color(0x80101319)
            )
        }
    }
}
