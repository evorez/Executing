package com.evorez.executing.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.WidgetInstanceOverrides
import com.evorez.executing.ui.theme.ExecutingTheme

data class UniversalWidgetThemeTokens(
    val edition: AppEdition,
    val isDark: Boolean,
    val liteMode: Boolean,
    val reducedMotion: Boolean,
    val surfaceColor: Color,
    val surfaceElevatedColor: Color,
    val surfaceRecessedColor: Color,
    val borderColor: Color,
    val accentColor: Color,
    val secondaryAccentColor: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val positiveColor: Color,
    val warningColor: Color,
    val cornerRadius: Dp,
    val glassAlpha: Float,
    val glowEnabled: Boolean,
    val useGradient: Boolean,
    val gradientStart: Color,
    val gradientEnd: Color
)

@Composable
fun rememberUniversalWidgetThemeTokens(
    settings: AppSettings,
    globalCornerRadiusOverrideDp: Int? = null,
    overrides: WidgetInstanceOverrides = WidgetInstanceOverrides()
): UniversalWidgetThemeTokens {
    val resolved = ExecutingTheme.resolved
    val basicColors = ExecutingTheme.colors

    val edition = settings.appEdition
    val liteMode = resolved.liteMode || settings.liteMode
    val reducedMotion = resolved.reducedMotion || settings.reducedMotion

    val isDark = when (edition) {
        AppEdition.CLASSIC, AppEdition.CUSTOM -> basicColors.isDark
        AppEdition.VERTEX -> settings.vertexDarkMode
        AppEdition.OBSIDIAN -> settings.obsidianDarkMode
        AppEdition.NEON -> settings.neonDarkMode
        AppEdition.LUMINA -> settings.luminaDarkMode
    }

    val defaultBase = when (edition) {
        AppEdition.CLASSIC -> UniversalWidgetThemeTokens(
            edition = edition,
            isDark = isDark,
            liteMode = liteMode,
            reducedMotion = reducedMotion,
            surfaceColor = basicColors.surfaceElevated,
            surfaceElevatedColor = basicColors.surface,
            surfaceRecessedColor = basicColors.surfaceRecessed,
            borderColor = basicColors.borderSubtle,
            accentColor = basicColors.accent,
            secondaryAccentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
            inkPrimary = basicColors.textPrimary,
            inkSecondary = basicColors.textSecondary,
            inkTertiary = basicColors.textTertiary,
            positiveColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            warningColor = Color(0xFFFF9F43),
            cornerRadius = 16.dp,
            glassAlpha = if (liteMode) 1f else 0.94f,
            glowEnabled = false,
            useGradient = false,
            gradientStart = basicColors.surfaceElevated,
            gradientEnd = basicColors.surface
        )
        AppEdition.CUSTOM -> {
            val customAccent = parseHexColorOrNull(settings.customAccentHex) ?: basicColors.accent
            val customSecondary = parseHexColorOrNull(settings.customSecondaryAccentHex)
                ?: if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
            val customSurface = parseHexColorOrNull(settings.customSurfaceHex) ?: basicColors.surfaceElevated
            val customBg = parseHexColorOrNull(settings.customBackgroundHex) ?: basicColors.background
            val customCorner = settings.customCardCornerRadiusDp.coerceIn(0, 36).dp
            val customGlass = if (liteMode) 1f else settings.customGlassOpacity.coerceIn(0.10f, 1f)
            UniversalWidgetThemeTokens(
                edition = edition,
                isDark = isDark,
                liteMode = liteMode,
                reducedMotion = reducedMotion,
                surfaceColor = customSurface,
                surfaceElevatedColor = basicColors.surface,
                surfaceRecessedColor = customBg,
                borderColor = customAccent.copy(alpha = if (isDark) 0.30f else 0.22f),
                accentColor = customAccent,
                secondaryAccentColor = customSecondary,
                inkPrimary = basicColors.textPrimary,
                inkSecondary = basicColors.textSecondary,
                inkTertiary = basicColors.textTertiary,
                positiveColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                warningColor = Color(0xFFFF9F43),
                cornerRadius = customCorner,
                glassAlpha = customGlass,
                glowEnabled = !liteMode,
                useGradient = false,
                gradientStart = customSurface,
                gradientEnd = customBg
            )
        }
        AppEdition.VERTEX -> UniversalWidgetThemeTokens(
            edition = edition,
            isDark = isDark,
            liteMode = liteMode,
            reducedMotion = reducedMotion,
            surfaceColor = if (isDark) Color(0xFF0D160D) else Color(0xFFF3F8F2),
            surfaceElevatedColor = if (isDark) Color(0xFF142114) else Color(0xFFFFFFFF),
            surfaceRecessedColor = if (isDark) Color(0xFF091009) else Color(0xFFE7F0E6),
            borderColor = if (isDark) Color(0xFF7CFF1B).copy(alpha = 0.24f) else Color(0xFF1F7A1F).copy(alpha = 0.22f),
            accentColor = if (isDark) Color(0xFF7CFF1B) else Color(0xFF289600),
            secondaryAccentColor = Color(0xFF10B981),
            inkPrimary = if (isDark) Color(0xFFF3FAEF) else Color(0xFF0F1D10),
            inkSecondary = if (isDark) Color(0xFFA7C1A4) else Color(0xFF425942),
            inkTertiary = if (isDark) Color(0xFF6B8469) else Color(0xFF6D826D),
            positiveColor = if (isDark) Color(0xFF7CFF1B) else Color(0xFF15803D),
            warningColor = Color(0xFFF59E0B),
            cornerRadius = 18.dp,
            glassAlpha = if (liteMode) 1f else 0.92f,
            glowEnabled = !liteMode,
            useGradient = !liteMode,
            gradientStart = if (isDark) Color(0xFF111D11) else Color(0xFFF7FBF6),
            gradientEnd = if (isDark) Color(0xFF0A110A) else Color(0xFFEAF3E8)
        )
        AppEdition.OBSIDIAN -> UniversalWidgetThemeTokens(
            edition = edition,
            isDark = isDark,
            liteMode = liteMode,
            reducedMotion = reducedMotion,
            surfaceColor = if (isDark) Color(0xFF0A0A0F) else Color(0xFFF7F5FC),
            surfaceElevatedColor = if (isDark) Color(0xFF13111C) else Color(0xFFFFFFFF),
            surfaceRecessedColor = if (isDark) Color(0xFF050508) else Color(0xFFECE8F6),
            borderColor = if (isDark) Color(0xFFA855F7).copy(alpha = 0.28f) else Color(0xFF7E22CE).copy(alpha = 0.20f),
            accentColor = if (isDark) Color(0xFFB47CFF) else Color(0xFF7E22CE),
            secondaryAccentColor = Color(0xFFE879F9),
            inkPrimary = if (isDark) Color(0xFFF6F2FF) else Color(0xFF161124),
            inkSecondary = if (isDark) Color(0xFFB3A9CC) else Color(0xFF534872),
            inkTertiary = if (isDark) Color(0xFF72688F) else Color(0xFF7B7099),
            positiveColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            warningColor = Color(0xFFF59E0B),
            cornerRadius = 20.dp,
            glassAlpha = if (liteMode) 1f else 0.88f,
            glowEnabled = !liteMode,
            useGradient = !liteMode,
            gradientStart = if (isDark) Color(0xFF120F1D) else Color(0xFFFAF8FF),
            gradientEnd = if (isDark) Color(0xFF08070D) else Color(0xFFEFEAFB)
        )
        AppEdition.NEON -> UniversalWidgetThemeTokens(
            edition = edition,
            isDark = isDark,
            liteMode = liteMode,
            reducedMotion = reducedMotion,
            surfaceColor = if (isDark) Color(0xFF0B142C) else Color(0xFFF1F7FF),
            surfaceElevatedColor = if (isDark) Color(0xFF101C3D) else Color(0xFFFFFFFF),
            surfaceRecessedColor = if (isDark) Color(0xFF070D1E) else Color(0xFFE2EEFF),
            borderColor = if (isDark) Color(0xFF00F0FF).copy(alpha = 0.34f) else Color(0xFF0284C7).copy(alpha = 0.26f),
            accentColor = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
            secondaryAccentColor = Color(0xFF8B5CF6),
            inkPrimary = if (isDark) Color(0xFFEAF6FF) else Color(0xFF0B1733),
            inkSecondary = if (isDark) Color(0xFF93B3D6) else Color(0xFF3E5980),
            inkTertiary = if (isDark) Color(0xFF5C7AA0) else Color(0xFF6B85AB),
            positiveColor = if (isDark) Color(0xFF2EE59D) else Color(0xFF059669),
            warningColor = Color(0xFFFFB020),
            cornerRadius = 18.dp,
            glassAlpha = if (liteMode) 1f else 0.90f,
            glowEnabled = !liteMode,
            useGradient = !liteMode,
            gradientStart = if (isDark) Color(0xFF0E1A3A) else Color(0xFFF5FAFF),
            gradientEnd = if (isDark) Color(0xFF0A1124) else Color(0xFFE7F0FF)
        )
        AppEdition.LUMINA -> UniversalWidgetThemeTokens(
            edition = edition,
            isDark = isDark,
            liteMode = liteMode,
            reducedMotion = reducedMotion,
            surfaceColor = if (isDark) Color(0xFF1B192B) else Color(0xFFFFFFFF),
            surfaceElevatedColor = if (isDark) Color(0xFF242138) else Color(0xFFFFFBF8),
            surfaceRecessedColor = if (isDark) Color(0xFF141222) else Color(0xFFF3EEFA),
            borderColor = if (isDark) Color(0xFF9E8CFF).copy(alpha = 0.28f) else Color(0xFF7B61FF).copy(alpha = 0.16f),
            accentColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7B61FF),
            secondaryAccentColor = Color(0xFFFF7A59),
            inkPrimary = if (isDark) Color(0xFFF5F3FF) else Color(0xFF1B1630),
            inkSecondary = if (isDark) Color(0xFFBDB4DE) else Color(0xFF5F567C),
            inkTertiary = if (isDark) Color(0xFF8078A3) else Color(0xFF8A81A8),
            positiveColor = if (isDark) Color(0xFF34D399) else Color(0xFF10B981),
            warningColor = Color(0xFFFF8A4C),
            cornerRadius = 22.dp,
            glassAlpha = if (liteMode) 1f else 0.93f,
            glowEnabled = false,
            useGradient = !liteMode,
            gradientStart = if (isDark) Color(0xFF211E35) else Color(0xFFFFFFFF),
            gradientEnd = if (isDark) Color(0xFF171426) else Color(0xFFF8F4FF)
        )
    }

    val customAccent = parseHexColorOrNull(overrides.customAccentHex) ?: defaultBase.accentColor
    val cornerDp = (overrides.cornerRadiusOverrideDp ?: globalCornerRadiusOverrideDp)
        ?.coerceIn(0, 36)?.dp ?: defaultBase.cornerRadius
    val glassAlpha = if (liteMode) 1f else (overrides.glassOpacityOverride ?: defaultBase.glassAlpha).coerceIn(0.10f, 1f)
    val gradStart = parseHexColorOrNull(overrides.gradientStartHex) ?: defaultBase.gradientStart
    val gradEnd = parseHexColorOrNull(overrides.gradientEndHex) ?: defaultBase.gradientEnd
    val useGrad = if (liteMode) false else (overrides.useGradientBackground || defaultBase.useGradient)

    return defaultBase.copy(
        accentColor = customAccent,
        cornerRadius = cornerDp,
        glassAlpha = glassAlpha,
        useGradient = useGrad,
        gradientStart = gradStart,
        gradientEnd = gradEnd
    )
}

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    val parsed = cleaned.toLongOrNull(16) ?: return null
    return when (cleaned.length) {
        6 -> Color(0xFF000000L or parsed)
        8 -> Color(parsed)
        else -> null
    }
}

fun Color.contrastOnAccent(): Color =
    if (this.luminance() > 0.55f) Color(0xFF0B0E11) else Color(0xFFFFFFFF)
