package `in`.evorez.executing.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.theme.ExecutingTheme

internal data class ClockThemePalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val iconTileBg: Color,
    val wheelBgTop: Color,
    val wheelBgBottom: Color
)

@Composable
internal fun rememberClockThemePalette(): ClockThemePalette {
    val colors = ExecutingTheme.colors
    val edition = ExecutingTheme.settings.appEdition
    val isDark = colors.isDark
    return remember(edition, isDark, colors.accent, colors.onAccent, colors.background, colors.surface) {
        val dynamicAccent = colors.accent
        val dynamicOnAccent = colors.onAccent
        val dynamicAccentBright = lerp(dynamicAccent, Color.White, if (isDark) 0.25f else 0.14f)
        when (edition) {
            AppEdition.NEON -> ClockThemePalette(
                isDark = isDark,
                bgTop = if (isDark) Color(0xFF050816) else colors.background,
                bgBottom = if (isDark) Color(0xFF03040C) else colors.surface,
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFE879F9),
                cardBg = if (isDark) Color(0xFF0E1428) else colors.surfaceElevated,
                cardSoft = if (isDark) Color(0xFF17203C) else colors.surfaceMuted,
                cardBorder = if (isDark) Color(0xFF273763) else colors.border,
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                inkMuted = colors.textTertiary,
                iconTileBg = if (isDark) Color(0xFF162447) else colors.accentSoft,
                wheelBgTop = if (isDark) Color(0xFF101933) else colors.surfaceElevated,
                wheelBgBottom = if (isDark) Color(0xFF090E1E) else colors.surface
            )

            AppEdition.MOCHI -> ClockThemePalette(
                isDark = false,
                bgTop = Color(0xFFF6F2FF),
                bgBottom = Color(0xFFECE4FB),
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFEC4899),
                cardBg = Color(0xFFFFFFFF),
                cardSoft = Color(0xFFF3EEFD),
                cardBorder = Color(0xFFE2D8F7),
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = Color(0xFF241B3A),
                inkSecondary = Color(0xFF645982),
                inkMuted = Color(0xFF978DB3),
                iconTileBg = dynamicAccent.copy(alpha = 0.14f),
                wheelBgTop = Color(0xFFFFFFFF),
                wheelBgBottom = Color(0xFFF4EFFD)
            )

            AppEdition.LUMINA, AppEdition.AURA -> ClockThemePalette(
                isDark = isDark,
                bgTop = if (isDark) Color(0xFF0C0E1A) else Color(0xFFF8F7FD),
                bgBottom = if (isDark) Color(0xFF070811) else Color(0xFFF0EDF9),
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFA78BFA),
                cardBg = if (isDark) Color(0xFF15182B) else Color(0xFFFFFFFF),
                cardSoft = if (isDark) Color(0xFF1D223A) else Color(0xFFF2EFFA),
                cardBorder = if (isDark) Color(0xFF2E3559) else Color(0xFFE6E1F6),
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                inkMuted = colors.textTertiary,
                iconTileBg = if (isDark) dynamicAccent.copy(alpha = 0.20f) else dynamicAccent.copy(alpha = 0.12f),
                wheelBgTop = if (isDark) Color(0xFF191D33) else Color(0xFFFFFFFF),
                wheelBgBottom = if (isDark) Color(0xFF101324) else Color(0xFFF4F1FC)
            )

            else -> {
                val baseAccent = colors.accent
                val bright = lerp(baseAccent, Color.White, if (isDark) 0.25f else 0.12f)
                ClockThemePalette(
                    isDark = isDark,
                    bgTop = if (isDark) lerp(Color(0xFF0A0812), baseAccent, 0.08f) else colors.background,
                    bgBottom = if (isDark) Color(0xFF05040A) else colors.surface,
                    glowPrimary = baseAccent,
                    glowSecondary = bright,
                    cardBg = if (isDark) Color(0xFF14111E) else colors.surfaceElevated,
                    cardSoft = if (isDark) Color(0xFF1D182B) else colors.surfaceMuted,
                    cardBorder = if (isDark) lerp(Color(0xFF2A233E), baseAccent, 0.28f) else colors.border,
                    accent = bright,
                    accentBright = lerp(bright, Color.White, 0.22f),
                    onAccent = if (isDark) Color(0xFF110A22) else colors.onAccent,
                    inkPrimary = colors.textPrimary,
                    inkSecondary = colors.textSecondary,
                    inkMuted = colors.textTertiary,
                    iconTileBg = if (isDark) lerp(Color(0xFF1F1933), baseAccent, 0.22f) else colors.accentSoft,
                    wheelBgTop = if (isDark) Color(0xFF181427) else colors.surfaceElevated,
                    wheelBgBottom = if (isDark) Color(0xFF0D0A16) else colors.surface
                )
            }
        }
    }
}
