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

object LauncherWidgetVisualRenderer {

    private const val BITMAP_CACHE_MAX_BYTES = 4 * 1024 * 1024 // 4 MB strict memory budget

    private val bitmapCache = object : LruCache<String, Bitmap>(BITMAP_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount.coerceAtLeast(1024)
    }

    fun cacheEntryCount(): Int = bitmapCache.snapshot().size
    fun cacheByteSize(): Int = bitmapCache.size()
    fun cacheMaxBytes(): Int = BITMAP_CACHE_MAX_BYTES

    fun clearBitmapCache() {
        bitmapCache.evictAll()
    }

    fun resolveDarkMode(
        context: Context,
        config: LauncherWidgetConfig,
        settings: AppSettings
    ): Boolean {
        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return when (LauncherWidgetAppearanceMode.fromKey(config.appearanceMode)) {
            LauncherWidgetAppearanceMode.LIGHT -> false
            LauncherWidgetAppearanceMode.DARK -> true
            LauncherWidgetAppearanceMode.SYSTEM -> systemNight
            LauncherWidgetAppearanceMode.FOLLOW_APP -> when (settings.baseAppearance) {
                BaseAppearance.WHITE -> false
                BaseAppearance.AMOLED -> true
                BaseAppearance.SYSTEM -> systemNight
            }
        }
    }

    fun resolvePalette(
        edition: AppEdition,
        isDark: Boolean,
        config: LauncherWidgetConfig,
        settings: AppSettings
    ): LauncherWidgetPalette {
        val defaultRadius = when (edition) {
            AppEdition.CLASSIC -> 16
            AppEdition.VERTEX -> 10
            AppEdition.NEON -> 18
            AppEdition.LUMINA -> 24
            AppEdition.MOCHI -> 26
            AppEdition.AURA -> 22
        }
        val radius = if (config.cornerRadiusDp >= 0) config.cornerRadiusDp.coerceIn(8, 28) else defaultRadius
        val innerRadius = (radius - 6).coerceIn(6, 20)
        val opacity = config.backgroundOpacity.coerceIn(0.0f, 1.0f)
        val fullyTransparent = opacity <= 0.02f

        val accentOverrideId = config.accentKey
            .takeIf { it != LauncherWidgetConfig.ACCENT_EDITION_DEFAULT && it.isNotBlank() }
        val resolvedAccent = if (accentOverrideId != null) {
            ThemeAccentCatalog.resolveColor(
                edition = edition,
                isDark = isDark,
                selectedId = accentOverrideId,
                accentIntensity = settings.accentIntensity
            )
        } else {
            ThemeAccentCatalog.resolveColor(
                edition = edition,
                isDark = isDark,
                selectedId = settings.editionAccentIds[edition.name],
                accentIntensity = settings.accentIntensity,
                legacyClassicPalette = settings.accentPalette
            )
        }

        val onAccent = if (luminance(resolvedAccent) > 0.56f) Color(0xFF0E131D) else Color.White
        val accentSoftAlpha = if (fullyTransparent) 0.22f else if (isDark) 0.20f else 0.13f

        val basePalette = when (edition) {
            AppEdition.CLASSIC -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF141821).copy(alpha = opacity),
                    surfaceColor = Color(0xFF1B2230).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF232C3D),
                    borderColor = Color(0xFF2C364A),
                    textPrimary = Color(0xFFF3F6FA),
                    textSecondary = Color(0xFF97A4B8),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF34D399),
                    warning = Color(0xFFFBBF24),
                    danger = Color(0xFFF87171),
                    trackBg = Color(0xFF2B3548),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFFFFFFF).copy(alpha = opacity),
                    surfaceColor = Color(0xFFF4F6FA).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFEAEEF5),
                    borderColor = Color(0xFFD7DFEC),
                    textPrimary = Color(0xFF18202C),
                    textSecondary = Color(0xFF606E82),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF059669),
                    warning = Color(0xFFD97706),
                    danger = Color(0xFFDC2626),
                    trackBg = Color(0xFFE0E6F0),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }

            AppEdition.VERTEX -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF0C0F14).copy(alpha = opacity),
                    surfaceColor = Color(0xFF141A23).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF1D2634),
                    borderColor = Color(0xFF283344),
                    textPrimary = Color(0xFFF4F7FB),
                    textSecondary = Color(0xFF8B97AA),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF22C55E),
                    warning = Color(0xFFF59E0B),
                    danger = Color(0xFFEF4444),
                    trackBg = Color(0xFF242E3E),
                    cornerRadiusDp = radius,
                    innerRadiusDp = (radius - 4).coerceAtLeast(4),
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFF7F8FB).copy(alpha = opacity),
                    surfaceColor = Color(0xFFECEFF5).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFE1E6F0),
                    borderColor = Color(0xFFC8D1E0),
                    textPrimary = Color(0xFF12161E),
                    textSecondary = Color(0xFF5A6577),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF16A34A),
                    warning = Color(0xFFD97706),
                    danger = Color(0xFFDC2626),
                    trackBg = Color(0xFFD6DDE9),
                    cornerRadiusDp = radius,
                    innerRadiusDp = (radius - 4).coerceAtLeast(4),
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }

            AppEdition.NEON -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF090C15).copy(alpha = opacity),
                    surfaceColor = Color(0xFF12182B).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF1A223D),
                    borderColor = resolvedAccent.copy(alpha = 0.42f),
                    textPrimary = Color(0xFFF4F8FF),
                    textSecondary = Color(0xFF91A7D2),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = 0.24f),
                    success = Color(0xFF2EFFB2),
                    warning = Color(0xFFFFD166),
                    danger = Color(0xFFFF5C8A),
                    trackBg = Color(0xFF1E2744),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFF0F4FF).copy(alpha = opacity),
                    surfaceColor = Color(0xFFE4ECFF).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFD8E3FF),
                    borderColor = resolvedAccent.copy(alpha = 0.36f),
                    textPrimary = Color(0xFF0D1326),
                    textSecondary = Color(0xFF4B5B82),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = 0.16f),
                    success = Color(0xFF059669),
                    warning = Color(0xFFD97706),
                    danger = Color(0xFFE11D48),
                    trackBg = Color(0xFFD0DCFA),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }

            AppEdition.LUMINA -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF1E1713).copy(alpha = opacity),
                    surfaceColor = Color(0xFF2B211B).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF362A22),
                    borderColor = Color(0xFF4A3A2E),
                    textPrimary = Color(0xFFFFF5EB),
                    textSecondary = Color(0xFFC2AB97),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF4ADE80),
                    warning = Color(0xFFFBBF24),
                    danger = Color(0xFFFB7185),
                    trackBg = Color(0xFF3E3026),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFFFF8F0).copy(alpha = opacity),
                    surfaceColor = Color(0xFFF7ECE0).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFEFE0CF),
                    borderColor = Color(0xFFE8D5C1),
                    textPrimary = Color(0xFF2C2118),
                    textSecondary = Color(0xFF7D6959),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF16A34A),
                    warning = Color(0xFFD97706),
                    danger = Color(0xFFDC2626),
                    trackBg = Color(0xFFEADACB),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }

            AppEdition.MOCHI -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF1B1725).copy(alpha = opacity),
                    surfaceColor = Color(0xFF272135).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF332B45),
                    borderColor = Color(0xFF413757),
                    textPrimary = Color(0xFFF8F4FD),
                    textSecondary = Color(0xFFB3A6CA),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF4ADE80),
                    warning = Color(0xFFFBBF24),
                    danger = Color(0xFFFB7185),
                    trackBg = Color(0xFF39304E),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFFAF7FD).copy(alpha = opacity),
                    surfaceColor = Color(0xFFF0EBF8).copy(alpha = (opacity * 0.96f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFE6DEF4),
                    borderColor = Color(0xFFD9CEF0),
                    textPrimary = Color(0xFF251E31),
                    textSecondary = Color(0xFF726685),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF10B981),
                    warning = Color(0xFFF59E0B),
                    danger = Color(0xFFE11D48),
                    trackBg = Color(0xFFE2DAF0),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }

            AppEdition.AURA -> if (isDark) {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = true,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFF101622).copy(alpha = opacity),
                    surfaceColor = Color(0xFF1A2234).copy(alpha = (opacity * 0.94f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFF222D44),
                    borderColor = Color(0xFF33415F),
                    textPrimary = Color(0xFFF2F6FC),
                    textSecondary = Color(0xFF93A3BF),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF34D399),
                    warning = Color(0xFFFBBF24),
                    danger = Color(0xFFF87171),
                    trackBg = Color(0xFF27334C),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            } else {
                LauncherWidgetPalette(
                    edition = edition,
                    isDark = false,
                    liteMode = settings.liteMode,
                    bgColor = Color(0xFFF3F6FC).copy(alpha = opacity),
                    surfaceColor = Color(0xFFE8EEF8).copy(alpha = (opacity * 0.94f).coerceIn(0f, 1f)),
                    chipBgColor = Color(0xFFDDE6F5),
                    borderColor = Color(0xFFC8D4EA),
                    textPrimary = Color(0xFF141D2D),
                    textSecondary = Color(0xFF5D6C84),
                    accent = resolvedAccent,
                    onAccent = onAccent,
                    accentSoft = resolvedAccent.copy(alpha = accentSoftAlpha),
                    success = Color(0xFF059669),
                    warning = Color(0xFFD97706),
                    danger = Color(0xFFDC2626),
                    trackBg = Color(0xFFD5E0F2),
                    cornerRadiusDp = radius,
                    innerRadiusDp = innerRadius,
                    showBorder = config.showBorder && !fullyTransparent,
                    backgroundOpacity = opacity,
                    isFullyTransparent = fullyTransparent
                )
            }
        }

        // Apply True Transparency (0% removes background surfaces & fills)
        val transparentAdjusted = if (fullyTransparent) {
            basePalette.copy(
                bgColor = Color.Transparent,
                surfaceColor = Color.Transparent,
                chipBgColor = Color.Transparent,
                trackBg = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.14f)
            )
        } else {
            basePalette
        }

        // Apply optional Wallpaper Foreground Contrast & Foreground Color overrides (6L-A & 6L-F)
        val contrastMode = LauncherWidgetForegroundContrast.fromKey(config.foregroundContrast)
        val contrasted = when (contrastMode) {
            LauncherWidgetForegroundContrast.LIGHT_TEXT -> transparentAdjusted.copy(
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFDDE5F4),
                trackBg = if (fullyTransparent) Color.White.copy(alpha = 0.24f) else transparentAdjusted.trackBg
            )
            LauncherWidgetForegroundContrast.DARK_TEXT -> transparentAdjusted.copy(
                textPrimary = Color(0xFF0F141E),
                textSecondary = Color(0xFF334155),
                trackBg = if (fullyTransparent) Color.Black.copy(alpha = 0.16f) else transparentAdjusted.trackBg
            )
            LauncherWidgetForegroundContrast.AUTO -> transparentAdjusted
        }

        val fgOption = LauncherWidgetForegroundColorOption.fromKey(config.foregroundColorKey)
        return when {
            fgOption == LauncherWidgetForegroundColorOption.ACCENT -> contrasted.copy(
                textPrimary = contrasted.accent,
                textSecondary = contrasted.accent.copy(alpha = 0.78f)
            )
            fgOption.colorArgb != null -> {
                val c = Color(fgOption.colorArgb)
                contrasted.copy(
                    textPrimary = c,
                    textSecondary = c.copy(alpha = 0.78f)
                )
            }
            else -> contrasted
        }
    }

    /**
     * Renders an aspect-matched rounded background + optional hairline border bitmap for translucent
     * widgets (1%..99% opacity) so Glance never bleeds an opaque border backing behind translucent interiors.
     */
    fun renderTranslucentSurfaceBitmap(
        palette: LauncherWidgetPalette,
        sizeTier: LauncherWidgetSizeTier
    ): Bitmap {
        val heightPx = 140
        val widthPx = (sizeTier.aspectRatio * heightPx).roundToInt().coerceIn(120, 420)
        val radiusPx = (palette.cornerRadiusDp * (heightPx / 120f)).coerceIn(8f, 44f)
        val key = "surface_${widthPx}x${heightPx}_${palette.bgColor.toArgb()}_${palette.borderColor.toArgb()}_${palette.showBorder}_${radiusPx.roundToInt()}"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val strokePx = if (palette.showBorder) 2.2f else 0f
        val halfStroke = strokePx / 2f
        val rect = RectF(halfStroke, halfStroke, widthPx - halfStroke, heightPx - halfStroke)

        if (palette.bgColor.alpha > 0.005f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = palette.bgColor.toArgb()
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, fillPaint)
        }
        if (palette.showBorder && strokePx > 0f) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = palette.borderColor.toArgb()
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, borderPaint)
        }
        bitmapCache.put(key, bmp)
        return bmp
    }

    fun renderProgressRingBitmap(
        fraction: Float,
        palette: LauncherWidgetPalette,
        sizePx: Int = 148,
        centerText: String = "${(fraction.coerceIn(0f, 1f) * 100).roundToInt()}%"
    ): Bitmap {
        val clamped = fraction.coerceIn(0f, 1f)
        val pct = (clamped * 100).roundToInt()
        val key = "ring_${palette.edition.name}_${palette.isDark}_${palette.liteMode}_${palette.accent.toArgb()}_${palette.textPrimary.toArgb()}_${palette.trackBg.toArgb()}_${sizePx}_${pct}_${centerText}"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = when (palette.edition) {
            AppEdition.MOCHI -> sizePx * 0.135f
            AppEdition.VERTEX -> sizePx * 0.105f
            else -> sizePx * 0.115f
        }
        val pad = stroke * 0.85f
        val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = if (palette.edition == AppEdition.VERTEX) Paint.Cap.BUTT else Paint.Cap.ROUND
            color = palette.trackBg.toArgb()
        }
        if (palette.edition == AppEdition.LUMINA) {
            canvas.drawArc(rect, 150f, 240f, false, trackPaint)
        } else {
            canvas.drawArc(rect, 0f, 360f, false, trackPaint)
        }

        if (palette.edition == AppEdition.VERTEX) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.borderColor.toArgb()
                strokeWidth = 2f
            }
            val rOuter = (sizePx / 2f) - stroke * 0.15f
            val rInner = rOuter - stroke * 0.45f
            for (step in 0 until 12) {
                val angle = (step * 30.0) * PI / 180.0
                canvas.drawLine(
                    (cx + rInner * cos(angle)).toFloat(),
                    (cy + rInner * sin(angle)).toFloat(),
                    (cx + rOuter * cos(angle)).toFloat(),
                    (cy + rOuter * sin(angle)).toFloat(),
                    tickPaint
                )
            }
        }

        if (!palette.liteMode && (palette.edition == AppEdition.NEON || palette.edition == AppEdition.AURA) && clamped > 0f) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke * 1.65f
                strokeCap = Paint.Cap.ROUND
                color = palette.accent.copy(alpha = if (palette.edition == AppEdition.NEON) 0.25f else 0.14f).toArgb()
            }
            canvas.drawArc(rect, -90f, 360f * clamped, false, haloPaint)
        }

        if (clamped > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = if (palette.edition == AppEdition.VERTEX) Paint.Cap.BUTT else Paint.Cap.ROUND
                color = palette.accent.toArgb()
                if (palette.edition == AppEdition.LUMINA || palette.edition == AppEdition.AURA) {
                    shader = LinearGradient(
                        0f,
                        sizePx.toFloat(),
                        sizePx.toFloat(),
                        0f,
                        palette.accent.toArgb(),
                        blendColor(palette.accent, palette.success, 0.35f).toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
            }
            if (palette.edition == AppEdition.LUMINA) {
                canvas.drawArc(rect, 150f, 240f * clamped, false, arcPaint)
            } else {
                canvas.drawArc(rect, -90f, 360f * clamped, false, arcPaint)
            }
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = sizePx * (if (centerText.length >= 4) 0.21f else 0.25f)
            isFakeBoldText = true
        }
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(centerText, cx, textY, textPaint)

        bitmapCache.put(key, bmp)
        return bmp
    }

    fun renderHydrationVesselBitmap(
        fraction: Float,
        palette: LauncherWidgetPalette,
        widthPx: Int = 92,
        heightPx: Int = 116
    ): Bitmap {
        val clamped = fraction.coerceIn(0f, 1f)
        val pct = (clamped * 100).roundToInt()
        val key = "water_${palette.edition.name}_${palette.isDark}_${palette.accent.toArgb()}_${palette.trackBg.toArgb()}_${widthPx}_${heightPx}_$pct"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padX = widthPx * 0.14f
        val topNeck = heightPx * 0.16f
        val bodyRect = RectF(padX, topNeck, widthPx - padX, heightPx - heightPx * 0.08f)
        val corner = min(widthPx, heightPx) * if (palette.edition == AppEdition.VERTEX) 0.10f else 0.22f

        val capRect = RectF(
            widthPx * 0.33f,
            heightPx * 0.05f,
            widthPx * 0.67f,
            topNeck + 2f
        )
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.borderColor.toArgb()
        }
        canvas.drawRoundRect(capRect, 6f, 6f, capPaint)

        val vesselPath = Path().apply {
            addRoundRect(bodyRect, corner, corner, Path.Direction.CW)
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.trackBg.toArgb()
        }
        canvas.drawPath(vesselPath, bgPaint)

        if (clamped > 0f) {
            canvas.save()
            canvas.clipPath(vesselPath)
            val fillTop = bodyRect.bottom - (bodyRect.height() * clamped)
            val liquidColor = blendColor(palette.accent, Color(0xFF0EA5E9), 0.45f)
            val liquidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    fillTop,
                    0f,
                    bodyRect.bottom,
                    liquidColor.copy(alpha = 0.85f).toArgb(),
                    liquidColor.toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bodyRect.left, fillTop, bodyRect.right, bodyRect.bottom, liquidPaint)
            val meniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.copy(alpha = 0.42f).toArgb()
                strokeWidth = 3f
            }
            canvas.drawLine(bodyRect.left, fillTop + 1.5f, bodyRect.right, fillTop + 1.5f, meniscusPaint)
            canvas.restore()
        }

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = palette.borderColor.toArgb()
        }
        canvas.drawPath(vesselPath, outlinePaint)

        bitmapCache.put(key, bmp)
        return bmp
    }

    fun renderWeeklyBarsBitmap(
        fractions: List<Float>,
        todayIndex: Int,
        palette: LauncherWidgetPalette,
        widthPx: Int = 260,
        heightPx: Int = 92
    ): Bitmap {
        val normalized = (0 until 7).map { idx -> fractions.getOrElse(idx) { 0f }.coerceIn(0f, 1f) }
        val encoded = normalized.joinToString(",") { (it * 100).roundToInt().toString() }
        val key = "bars_${palette.edition.name}_${palette.isDark}_${palette.accent.toArgb()}_${palette.trackBg.toArgb()}_${todayIndex}_${widthPx}_${heightPx}_$encoded"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val count = 7
        val slotW = widthPx.toFloat() / count
        val barW = slotW * 0.46f
        val maxBarH = heightPx * 0.80f
        val bottomY = heightPx * 0.90f

        normalized.forEachIndexed { idx, frac ->
            val left = idx * slotW + (slotW - barW) / 2f
            val right = left + barW
            val trackTop = bottomY - maxBarH
            val barCorner = if (palette.edition == AppEdition.VERTEX) 4f else barW / 2f

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.trackBg.toArgb()
            }
            canvas.drawRoundRect(RectF(left, trackTop, right, bottomY), barCorner, barCorner, trackPaint)

            val h = (maxBarH * frac).coerceAtLeast(if (frac > 0f) barW else 0f)
            if (h > 0f) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        idx == todayIndex -> palette.accent.toArgb()
                        frac >= 0.8f -> palette.success.toArgb()
                        else -> palette.accent.copy(alpha = 0.62f).toArgb()
                    }
                }
                canvas.drawRoundRect(RectF(left, bottomY - h, right, bottomY), barCorner, barCorner, fillPaint)
            }
        }

        if (palette.edition == AppEdition.LUMINA) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                strokeCap = Paint.Cap.ROUND
                color = palette.textPrimary.copy(alpha = 0.72f).toArgb()
            }
            val path = Path()
            normalized.forEachIndexed { idx, frac ->
                val x = idx * slotW + slotW / 2f
                val y = bottomY - (maxBarH * frac)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, linePaint)
        }

        bitmapCache.put(key, bmp)
        return bmp
    }

    /**
     * Draws a GitHub-style contribution grid: 7 weekday rows (Mon → Sun) × [weeks] columns, with the
     * last column belonging to the current week.
     *
     * [fractions] is column-major (index = column * 7 + row) and already normalised 0..1; days in the
     * future of the current week carry 0 and render as an empty track cell.
     */
    fun renderHeatmapBitmap(
        fractions: List<Float>,
        palette: LauncherWidgetPalette,
        widthPx: Int = 280,
        heightPx: Int = 92,
        weeks: Int = 12,
        paletteKey: String = "accent",
        todayColumnFutureRows: Int = 0
    ): Bitmap {
        val safeWeeks = weeks.coerceIn(4, 53)
        val cellCount = safeWeeks * 7
        val normalized = (0 until cellCount).map { idx -> fractions.getOrElse(idx) { 0f }.coerceIn(0f, 1f) }
        val encoded = normalized.joinToString(",") { (it * 100).roundToInt().toString() }
        val key = "heatmap_${palette.edition.name}_${palette.isDark}_${palette.accent.toArgb()}_" +
            "${palette.trackBg.toArgb()}_${widthPx}_${heightPx}_${safeWeeks}_${paletteKey}_$encoded"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val gap = if (safeWeeks >= 26) 2f else 4f
        val rows = 7
        val cellByHeight = (heightPx - gap * (rows + 1)) / rows.toFloat()
        val cellByWidth = (widthPx - gap * (safeWeeks + 1)) / safeWeeks.toFloat()
        val cell = min(cellByHeight, cellByWidth)
        val usedWidth = cell * safeWeeks + gap * (safeWeeks + 1)
        val leftInset = (widthPx - usedWidth) / 2f
        val topInset = (heightPx - (cell * rows + gap * (rows + 1))) / 2f
        val corner = min(cell * 0.28f, cell / 2f)

        val baseColor = when (paletteKey) {
            "green" -> Color(0xFF2EA043)
            "mono" -> palette.textPrimary
            else -> palette.accent
        }

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (c in 0 until safeWeeks) {
            for (r in 0 until rows) {
                val idx = c * rows + r
                val frac = normalized[idx]
                val isFuture = c == safeWeeks - 1 && (7 - todayColumnFutureRows) <= r && todayColumnFutureRows > 0
                cellPaint.color = when {
                    isFuture || frac <= 0.01f -> palette.trackBg.toArgb()
                    frac < 0.34f -> baseColor.copy(alpha = 0.28f).toArgb()
                    frac < 0.67f -> baseColor.copy(alpha = 0.55f).toArgb()
                    frac < 0.99f -> baseColor.copy(alpha = 0.80f).toArgb()
                    else -> baseColor.toArgb()
                }
                val left = leftInset + gap + c * (cell + gap)
                val top = topInset + gap + r * (cell + gap)
                canvas.drawRoundRect(RectF(left, top, left + cell, top + cell), corner, corner, cellPaint)
            }
        }

        bitmapCache.put(key, bmp)
        return bmp
    }

    fun renderRankEmblemBitmap(
        rank: DisciplineRank,
        showMaxAura: Boolean,
        sizePx: Int = 128,
        context: Context? = null
    ): Bitmap {
        val key = "emblem_${rank.name}_${showMaxAura}_${sizePx}_${context != null}"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        DisciplineEmblemCanvasRenderer.drawEmblem(
            canvas = canvas,
            rank = rank,
            centerX = sizePx / 2f,
            centerY = sizePx / 2f,
            sizePx = sizePx * 0.92f,
            showMaxAura = showMaxAura,
            context = context
        )
        bitmapCache.put(key, bmp)
        return bmp
    }

    private fun luminance(c: Color): Float =
        0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

    private fun blendColor(a: Color, b: Color, ratio: Float): Color {
        val r = ratio.coerceIn(0f, 1f)
        return Color(
            red = a.red * (1f - r) + b.red * r,
            green = a.green * (1f - r) + b.green * r,
            blue = a.blue * (1f - r) + b.blue * r,
            alpha = 1f
        )
    }
}
