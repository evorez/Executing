package `in`.evorez.executing.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.DisciplineEmblemCanvasRenderer
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
