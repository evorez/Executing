package `in`.evorez.executing.widget

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.domain.model.AppEdition

data class LauncherWidgetPalette(
    val edition: AppEdition,
    val isDark: Boolean,
    val liteMode: Boolean,
    val bgColor: Color,
    val surfaceColor: Color,
    val chipBgColor: Color,
    val borderColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val trackBg: Color,
    val cornerRadiusDp: Int,
    val innerRadiusDp: Int,
    val showBorder: Boolean,
    val backgroundOpacity: Float,
    val isFullyTransparent: Boolean
)
