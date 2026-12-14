package com.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AccentPalette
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
    AccentPalette.CRIMSON -> AccentTones(
        darkPrimary = Color(0xFFFF2E3B),
        lightPrimary = Color(0xFFD91E2A),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.SAPPHIRE -> AccentTones(
        darkPrimary = Color(0xFF2E7BFF),
        lightPrimary = Color(0xFF195CE0),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.AMETHYST -> AccentTones(
        darkPrimary = Color(0xFF9456FF),
        lightPrimary = Color(0xFF6B32D6),
        darkOnAccent = Color(0xFFFFFFFF),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.EMERALD -> AccentTones(
        darkPrimary = Color(0xFF18D46B),
        lightPrimary = Color(0xFF0E9F50),
        darkOnAccent = Color(0xFF031F10),
        lightOnAccent = Color(0xFFFFFFFF)
    )
    AccentPalette.GOLDEN -> AccentTones(
        darkPrimary = Color(0xFFFFCA28),
        lightPrimary = Color(0xFFC28A00),
        darkOnAccent = Color(0xFF211700),
        lightOnAccent = Color(0xFFFFFFFF)
    )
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
    val tones = accentTonesFor(accentPalette)
    val rawAccent = if (resolvedDark) tones.darkPrimary else tones.lightPrimary
    val neutralAnchor = if (resolvedDark) Color(0xFFB8BDC8) else Color(0xFF5B616E)
    val clamped = accentIntensity.coerceIn(0.6f, 1.15f)
    return if (clamped < 1f) lerp(neutralAnchor, rawAccent, clamped) else rawAccent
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
    val clampedIntensity = accentIntensity.coerceIn(0.6f, 1.15f)

    return when (resolvedBase) {
        BaseAppearance.AMOLED, BaseAppearance.SYSTEM -> {
            val rawAccent = tones.darkPrimary
            val neutralAnchor = Color(0xFFB8BDC8)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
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
                onAccent = tones.darkOnAccent,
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
            val rawAccent = tones.lightPrimary
            val neutralAnchor = Color(0xFF5B616E)
            val accent = if (clampedIntensity < 1f) lerp(neutralAnchor, rawAccent, clampedIntensity) else rawAccent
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
                onAccent = tones.lightOnAccent,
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

fun buildVertexExecutingColors(darkMode: Boolean, accentHex: String): ExecutingColors {
    val parsed = runCatching { Color(android.graphics.Color.parseColor(accentHex)) }
        .getOrDefault(if (darkMode) Color(0xFF7CFF1B) else Color(0xFF15803D))
    val accent = if (!darkMode && parsed == Color(0xFF7CFF1B)) Color(0xFF16A34A) else parsed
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
            onAccent = Color.White,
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
            onAccent = Color(0xFF061204),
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

fun buildObsidianExecutingColors(darkMode: Boolean, amoledBlack: Boolean, accentHex: String): ExecutingColors {
    val accent = runCatching { Color(android.graphics.Color.parseColor(accentHex)) }
        .getOrDefault(if (darkMode) Color(0xFF9333EA) else Color(0xFF7E22CE))
    return if (!darkMode) {
        ExecutingColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF6F3FC),
            surfaceRecessed = Color(0xFFECE5F8),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFE7DDF7),
            border = Color(0xFFD9C9F5),
            borderSubtle = Color(0xFFEDE6FA),
            textPrimary = Color(0xFF191229),
            textSecondary = Color(0xFF5D5278),
            textTertiary = Color(0xFF8B7FAA),
            accent = accent,
            onAccent = Color.White,
            accentSoft = accent.copy(alpha = 0.12f),
            accentBorder = accent.copy(alpha = 0.36f),
            success = Color(0xFF16A34A),
            successSoft = Color(0xFF16A34A).copy(alpha = 0.12f),
            warning = Color(0xFFF59E0B),
            warningSoft = Color(0xFFF59E0B).copy(alpha = 0.12f),
            danger = Color(0xFFE11D48),
            dangerSoft = Color(0xFFE11D48).copy(alpha = 0.12f),
            skipped = Color(0xFF8B7FAA),
            glassFill = Color(0xCCFFFFFF),
            glassBottomFill = Color(0xD9FFFFFF),
            glassLensFill = accent.copy(alpha = 0.16f),
            glassHighlight = Color(0xEBFFFFFF),
            glassRimBottom = accent.copy(alpha = 0.22f),
            scrim = Color(0x66191229)
        )
    } else {
        val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF090612)
        ExecutingColors(
            isDark = true,
            isAmoled = amoledBlack,
            background = bg,
            surfaceRecessed = Color(0xFF0E091A),
            surface = Color(0xFF150E26),
            surfaceElevated = Color(0xFF1D1433),
            surfaceMuted = Color(0xFF261A42),
            border = Color(0xFF3A2766),
            borderSubtle = Color(0xFF261B42),
            textPrimary = Color(0xFFF6F2FF),
            textSecondary = Color(0xFFC5B8E6),
            textTertiary = Color(0xFF897AAD),
            accent = accent,
            onAccent = Color.White,
            accentSoft = accent.copy(alpha = 0.18f),
            accentBorder = accent.copy(alpha = 0.44f),
            success = Color(0xFF34D399),
            successSoft = Color(0xFF34D399).copy(alpha = 0.16f),
            warning = Color(0xFFFBBF24),
            warningSoft = Color(0xFFFBBF24).copy(alpha = 0.16f),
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

fun buildNeonExecutingColors(darkMode: Boolean): ExecutingColors = if (!darkMode) {
    ExecutingColors(
        isDark = false,
        isAmoled = false,
        background = Color(0xFFF0F7FF),
        surfaceRecessed = Color(0xFFE2EFFE),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceMuted = Color(0xFFDCEBFF),
        border = Color(0xFFC2DCFF),
        borderSubtle = Color(0xFFE3EFFF),
        textPrimary = Color(0xFF0C182E),
        textSecondary = Color(0xFF475C80),
        textTertiary = Color(0xFF7B8FB3),
        accent = Color(0xFF0284C7),
        onAccent = Color.White,
        accentSoft = Color(0xFF0284C7).copy(alpha = 0.12f),
        accentBorder = Color(0xFF0284C7).copy(alpha = 0.36f),
        success = Color(0xFF059669),
        successSoft = Color(0xFF059669).copy(alpha = 0.12f),
        warning = Color(0xFFD97706),
        warningSoft = Color(0xFFD97706).copy(alpha = 0.12f),
        danger = Color(0xFFE11D48),
        dangerSoft = Color(0xFFE11D48).copy(alpha = 0.12f),
        skipped = Color(0xFF7B8FB3),
        glassFill = Color(0xCCFFFFFF),
        glassBottomFill = Color(0xD9FFFFFF),
        glassLensFill = Color(0x200284C7),
        glassHighlight = Color(0xEBFFFFFF),
        glassRimBottom = Color(0x240284C7),
        scrim = Color(0x660C182E)
    )
} else {
    ExecutingColors(
        isDark = true,
        isAmoled = false,
        background = Color(0xFF080D1F),
        surfaceRecessed = Color(0xFF0D142E),
        surface = Color(0xFF121C3D),
        surfaceElevated = Color(0xFF18244D),
        surfaceMuted = Color(0xFF1F2D5E),
        border = Color(0xFF2D4285),
        borderSubtle = Color(0xFF1E2D5E),
        textPrimary = Color(0xFFF0F8FF),
        textSecondary = Color(0xFFB5CCEB),
        textTertiary = Color(0xFF758FBD),
        accent = Color(0xFF00E5FF),
        onAccent = Color(0xFF041220),
        accentSoft = Color(0xFF00E5FF).copy(alpha = 0.18f),
        accentBorder = Color(0xFF00E5FF).copy(alpha = 0.44f),
        success = Color(0xFF2CE68F),
        successSoft = Color(0xFF2CE68F).copy(alpha = 0.16f),
        warning = Color(0xFFFBBF24),
        warningSoft = Color(0xFFFBBF24).copy(alpha = 0.16f),
        danger = Color(0xFFFB7185),
        dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
        skipped = Color(0xFF758FBD),
        glassFill = Color(0xB3121C3D),
        glassBottomFill = Color(0xCC121C3D),
        glassLensFill = Color(0x2600E5FF),
        glassHighlight = Color(0x36FFFFFF),
        glassRimBottom = Color(0x22FFFFFF),
        scrim = Color(0xAA050914)
    )
}

fun buildLuminaExecutingColors(darkMode: Boolean): ExecutingColors = if (!darkMode) {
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
        accent = Color(0xFF7C3AED),
        onAccent = Color.White,
        accentSoft = Color(0xFF7C3AED).copy(alpha = 0.12f),
        accentBorder = Color(0xFF7C3AED).copy(alpha = 0.34f),
        success = Color(0xFF10B981),
        successSoft = Color(0xFF10B981).copy(alpha = 0.13f),
        warning = Color(0xFFF59E0B),
        warningSoft = Color(0xFFF59E0B).copy(alpha = 0.13f),
        danger = Color(0xFFEF4444),
        dangerSoft = Color(0xFFEF4444).copy(alpha = 0.12f),
        skipped = Color(0xFF9085B2),
        glassFill = Color(0xC9FFFFFF),
        glassBottomFill = Color(0xD6FFFFFF),
        glassLensFill = Color(0x247C3AED),
        glassHighlight = Color(0xF0FFFFFF),
        glassRimBottom = Color(0x247C3AED),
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
        accent = Color(0xFFA78BFA),
        onAccent = Color(0xFF120C24),
        accentSoft = Color(0xFFA78BFA).copy(alpha = 0.18f),
        accentBorder = Color(0xFFA78BFA).copy(alpha = 0.42f),
        success = Color(0xFF34D399),
        successSoft = Color(0xFF34D399).copy(alpha = 0.16f),
        warning = Color(0xFFFBBF24),
        warningSoft = Color(0xFFFBBF24).copy(alpha = 0.16f),
        danger = Color(0xFFFB7185),
        dangerSoft = Color(0xFFFB7185).copy(alpha = 0.16f),
        skipped = Color(0xFF9285B8),
        glassFill = Color(0xB31F183B),
        glassBottomFill = Color(0xCC1F183B),
        glassLensFill = Color(0x26A78BFA),
        glassHighlight = Color(0x36FFFFFF),
        glassRimBottom = Color(0x22FFFFFF),
        scrim = Color(0xAA0A0716)
    )
}

fun parseHexColorPure(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    val parsed = cleaned.toLongOrNull(16) ?: return null
    val argb = if (cleaned.length == 6) (0xFF000000L or parsed) else parsed
    return Color(argb.toInt())
}

fun buildCustomExecutingColors(
    settings: AppSettings,
    systemIsDark: Boolean,
    darkModeOverride: Boolean? = null
): ExecutingColors {
    val isDark = darkModeOverride ?: when (settings.baseAppearance) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> systemIsDark
    }
    val base = buildExecutingColors(
        baseAppearance = if (isDark) BaseAppearance.AMOLED else BaseAppearance.WHITE,
        accentPalette = settings.accentPalette,
        systemIsDark = isDark,
        accentIntensity = settings.accentIntensity
    )
    val customAccent = parseHexColorPure(settings.customAccentHex) ?: base.accent
    val customBg = parseHexColorPure(settings.customBackgroundHex) ?: base.background
    val customSurface = parseHexColorPure(settings.customSurfaceHex) ?: base.surface
    val customElevated = if (parseHexColorPure(settings.customSurfaceHex) != null) {
        lerp(customSurface, if (isDark) Color.White else Color.Black, if (isDark) 0.05f else 0.02f)
    } else {
        base.surfaceElevated
    }
    val customRecessed = if (parseHexColorPure(settings.customSurfaceHex) != null) {
        lerp(customSurface, customBg, 0.45f)
    } else {
        base.surfaceRecessed
    }
    val onAccent = if (customAccent.luminance() > 0.42f) Color(0xFF0E1014) else Color.White
    return base.copy(
        isDark = isDark,
        background = customBg,
        surface = customSurface.copy(alpha = 1f),
        surfaceElevated = customElevated.copy(alpha = 1f),
        surfaceRecessed = customRecessed.copy(alpha = 1f),
        accent = customAccent,
        onAccent = onAccent,
        accentSoft = customAccent.copy(alpha = if (isDark) 0.16f else 0.12f),
        accentBorder = customAccent.copy(alpha = 0.42f),
        glassLensFill = customAccent.copy(alpha = if (isDark) 0.18f else 0.14f),
        glassRimBottom = customAccent.copy(alpha = 0.24f)
    )
}

fun applyResolvedAppearanceToColors(
    base: ExecutingColors,
    resolved: ResolvedAppearance
): ExecutingColors {
    val neutralAnchor = if (base.isDark) Color(0xFFB8BDC8) else Color(0xFF5B616E)
    val tunedAccent = if (resolved.accentIntensity < 1f) {
        lerp(neutralAnchor, base.accent, resolved.accentIntensity)
    } else {
        base.accent
    }
    if (resolved.liteMode) {
        return base.copy(
            accent = tunedAccent,
            accentSoft = tunedAccent.copy(alpha = if (base.isDark) 0.16f else 0.11f),
            accentBorder = tunedAccent.copy(alpha = 0.32f),
            surface = base.surface.copy(alpha = 1f),
            surfaceElevated = base.surfaceElevated.copy(alpha = 1f),
            glassFill = base.surface.copy(alpha = 1f),
            glassBottomFill = base.surfaceElevated.copy(alpha = 1f),
            glassLensFill = tunedAccent.copy(alpha = if (base.isDark) 0.18f else 0.12f),
            glassHighlight = base.border,
            glassRimBottom = base.borderSubtle
        )
    }
    return base.copy(
        accent = tunedAccent,
        accentSoft = tunedAccent.copy(alpha = if (base.isDark) 0.16f else 0.11f),
        accentBorder = tunedAccent.copy(alpha = 0.36f),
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
