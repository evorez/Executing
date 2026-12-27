package `in`.evorez.executing.ui.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared live-preview state for Appearance Studio sliders so dragging the Bubble
 * Magnification & Refraction slider updates the active floating navbar at 60-120fps
 * before DataStore persistence completes on release.
 */
object LiquidGlassLiveState {
    var liveBubbleIntensityOverride: Float? by mutableStateOf(null)
}

internal data class BubbleLensState(
    val active: Boolean = false,
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val halfWidth: Float = 0f,
    val halfHeight: Float = 0f,
    val cornerRadiusPx: Float = 0f,
    val skewX: Float = 0f,
    val expansion: Float = 0f,
    val stretch: Float = 0f,
    val velocityBend: Float = 0f,
    val reduceMotion: Boolean = false
)

/**
 * Unclipped sibling shadow & accent-tinted exterior glow behind [LiquidGlassView] so the
 * floating glass capsule lifts cleanly off scrolling content with zero interior washout.
 */
class NavOuterGlowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isDark = true
    private var accentColor = Color.TRANSPARENT
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rimAmbientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val accentGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowRect = RectF()
    private var lastBlurPx = -1f

    init {
        setWillNotDraw(false)
    }

    fun updateStyle(isDarkTheme: Boolean, accentArgb: Int) {
        isDark = isDarkTheme
        accentColor = accentArgb
        lastBlurPx = -1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val density = resources.displayMetrics.density
        val pad = 12f * density
        if (w <= pad * 2f || h <= pad * 2f) return

        val blurPx = 11f * density
        if (blurPx != lastBlurPx) {
            lastBlurPx = blurPx
            shadowPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            rimAmbientPaint.maskFilter = BlurMaskFilter(blurPx * 0.45f, BlurMaskFilter.Blur.OUTER)
            accentGlowPaint.maskFilter = BlurMaskFilter(blurPx * 0.90f, BlurMaskFilter.Blur.OUTER)
        }

        // Soft offset ambient drop shadow beneath the floating capsule (matching 1792.png)
        val shadowOffY = 2.6f * density
        glowRect.set(pad, pad + shadowOffY, w - pad, h - pad + shadowOffY)
        val r = minOf(glowRect.width(), glowRect.height()) * 0.5f

        shadowPaint.style = Paint.Style.FILL
        // P3: one soft, wide ambient shadow. Lower alpha than before so the pill never shows a
        // second grey/dark band underneath it, in light or dark mode.
        shadowPaint.color = if (isDark) {
            Color.argb(92, 0, 0, 0)
        } else {
            Color.argb(26, 22, 26, 36)
        }
        canvas.drawRoundRect(glowRect, r, r, shadowPaint)

        glowRect.set(pad, pad, w - pad, h - pad)
        if (isDark && Color.alpha(accentColor) > 0) {
            accentGlowPaint.strokeWidth = 2.4f * density
            accentGlowPaint.color = Color.argb(
                24,
                Color.red(accentColor),
                Color.green(accentColor),
                Color.blue(accentColor)
            )
            canvas.drawRoundRect(glowRect, r, r, accentGlowPaint)
        }

        rimAmbientPaint.strokeWidth = 1.6f * density
        rimAmbientPaint.color = if (isDark) {
            Color.argb(24, 255, 255, 255)
        } else {
            Color.argb(20, 18, 22, 32)
        }
        canvas.drawRoundRect(glowRect, r, r, rimAmbientPaint)
    }
}
