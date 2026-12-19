package `in`.evorez.executing.ui.components.smartpaste

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.LocalResolvedAppearance
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor

@Immutable
data class SmartPasteVisualTokens(
    val edition: AppEdition,
    val isDark: Boolean,
    val isLiteMode: Boolean,
    val reduceMotion: Boolean,
    val sheetBg: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val border: Color,
    val borderSubtle: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val warning: Color,
    val danger: Color,
    val success: Color,
    val sheetCorner: Dp,
    val cardCorner: Dp
)

@Composable
fun rememberSmartPasteTokens(): SmartPasteVisualTokens {
    val colors = ExecutingTheme.colors
    val settings = LocalAppSettings.current
    val resolved = LocalResolvedAppearance.current
    val reduceMotion = ExecutingTheme.reduceMotion

    return remember(
        settings.appEdition,
        colors.isDark,
        colors.background,
        colors.surface,
        colors.surfaceElevated,
        colors.accent,
        resolved.editionAccentId,
        resolved.accentIntensity,
        resolved.liteMode,
        reduceMotion
    ) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = settings.appEdition,
            isDark = colors.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        when (settings.appEdition) {
            AppEdition.VERTEX -> {
                val p = vertexColorsFor(
                    isDark = colors.isDark,
                    glassIntensity = if (resolved.liteMode) 1f else 0.85f,
                    accentOverride = accentOverride
                )
                SmartPasteVisualTokens(
                    edition = AppEdition.VERTEX,
                    isDark = p.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = p.cardBg,
                    cardBg = p.cardSoft,
                    cardElevated = p.canvasBg,
                    border = p.cardBorder,
                    borderSubtle = p.cardBorder.copy(alpha = 0.6f),
                    inkPrimary = p.inkPrimary,
                    inkSecondary = p.inkSecondary,
                    inkMuted = p.inkMuted,
                    accent = p.accent,
                    onAccent = p.onAccent,
                    accentSoft = p.accentSoft,
                    warning = p.flameOrange,
                    danger = colors.danger,
                    success = p.accent,
                    sheetCorner = 28.dp,
                    cardCorner = 18.dp
                )
            }

            AppEdition.NEON -> {
                val p = neonColorsFor(isDark = colors.isDark, accentOverride = accentOverride)
                SmartPasteVisualTokens(
                    edition = AppEdition.NEON,
                    isDark = p.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = p.surfaceMidnight,
                    cardBg = p.cardBg,
                    cardElevated = p.cardSoft,
                    border = p.cardBorder,
                    borderSubtle = p.cyan.copy(alpha = 0.28f),
                    inkPrimary = p.inkPrimary,
                    inkSecondary = p.inkSecondary,
                    inkMuted = p.inkMuted,
                    accent = p.cyan,
                    onAccent = resolveAccentOnColor(p.cyan),
                    accentSoft = p.cyan.copy(alpha = 0.16f),
                    warning = p.amber,
                    danger = p.danger,
                    success = p.lime,
                    sheetCorner = 26.dp,
                    cardCorner = 18.dp
                )
            }

            AppEdition.LUMINA -> {
                val p = buildLuminaPalette(darkMode = colors.isDark, accentOverride = accentOverride)
                SmartPasteVisualTokens(
                    edition = AppEdition.LUMINA,
                    isDark = p.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = if (p.isDark) p.bgTop else p.cardBg,
                    cardBg = p.cardSoft,
                    cardElevated = p.cardBg,
                    border = p.cardBorder,
                    borderSubtle = p.divider,
                    inkPrimary = p.inkPrimary,
                    inkSecondary = p.inkSecondary,
                    inkMuted = p.inkMuted,
                    accent = p.violet,
                    onAccent = resolveAccentOnColor(p.violet),
                    accentSoft = p.violetSoft,
                    warning = p.orange,
                    danger = colors.danger,
                    success = p.emerald,
                    sheetCorner = 28.dp,
                    cardCorner = 18.dp
                )
            }

            AppEdition.MOCHI -> {
                val p = buildMochiPalette(darkMode = colors.isDark, accentOverride = accentOverride)
                SmartPasteVisualTokens(
                    edition = AppEdition.MOCHI,
                    isDark = p.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = p.claySurface,
                    cardBg = p.clayElevated,
                    cardElevated = p.clayWell,
                    border = p.cardBorder,
                    borderSubtle = p.divider,
                    inkPrimary = p.inkPrimary,
                    inkSecondary = p.inkSecondary,
                    inkMuted = p.inkMuted,
                    accent = p.purpleBottom,
                    onAccent = resolveAccentOnColor(p.purpleBottom),
                    accentSoft = p.claySoftLavender,
                    warning = colors.warning,
                    danger = colors.danger,
                    success = colors.success,
                    sheetCorner = 30.dp,
                    cardCorner = 22.dp
                )
            }

            AppEdition.AURA -> {
                val p = buildAuraPalette(isDark = colors.isDark, accentOverride = accentOverride)
                SmartPasteVisualTokens(
                    edition = AppEdition.AURA,
                    isDark = p.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = p.cardBg,
                    cardBg = p.cardSoftBg,
                    cardElevated = p.bgTop,
                    border = p.cardBorder,
                    borderSubtle = p.cardBorder.copy(alpha = 0.7f),
                    inkPrimary = p.inkPrimary,
                    inkSecondary = p.inkSecondary,
                    inkMuted = p.inkMuted,
                    accent = p.accent,
                    onAccent = resolveAccentOnColor(p.accent),
                    accentSoft = p.accentSoft,
                    warning = p.peachInk,
                    danger = p.danger,
                    success = p.mintInk,
                    sheetCorner = 28.dp,
                    cardCorner = 18.dp
                )
            }

            AppEdition.CLASSIC -> {
                SmartPasteVisualTokens(
                    edition = AppEdition.CLASSIC,
                    isDark = colors.isDark,
                    isLiteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    sheetBg = colors.surfaceElevated,
                    cardBg = colors.surface,
                    cardElevated = colors.background,
                    border = colors.border,
                    borderSubtle = colors.borderSubtle,
                    inkPrimary = colors.textPrimary,
                    inkSecondary = colors.textSecondary,
                    inkMuted = colors.textTertiary,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    accentSoft = colors.accentSoft,
                    warning = colors.warning,
                    danger = colors.danger,
                    success = colors.success,
                    sheetCorner = ExecutingRadii.lg,
                    cardCorner = ExecutingRadii.md
                )
            }
        }
    }
}
