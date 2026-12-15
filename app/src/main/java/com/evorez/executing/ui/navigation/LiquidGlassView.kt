package com.evorez.executing.ui.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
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
import kotlin.math.abs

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
        shadowPaint.color = if (isDark) {
            Color.argb(115, 0, 0, 0)
        } else {
            Color.argb(38, 22, 26, 36)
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

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    @RequiresApi(Build.VERSION_CODES.S)
    private class Api31Renderer {
        val blurNode = RenderNode("LiquidGlassSurface")
        var isRecording = false

        private var cachedBlurSatEffect: RenderEffect? = null
        private var lastBlurRadiusPx = -1f
        private var lastSaturation = -1f

        private var cachedFullEffect: RenderEffect? = null
        private var cachedUsedShader = false
        private var lastEffW = -1f
        private var lastEffH = -1f
        private var lastEffPad = -1f
        private var lastEffCorner = -1f
        private var lastEffBezel = -1f
        private var lastEffRefract = -1f
        private var lastEffDispersion = -1f
        private var lastEffIsDark = true
        private var lastEffRadius = -1f

        private var liquidShader: RuntimeShader? = null
        private var shaderFailed = false

        var lastRecordedOx = Float.NaN
        var lastRecordedOy = Float.NaN
        var lastRecordedW = -1
        var lastRecordedH = -1
        var lastRecordedPad = -1

        private fun ensureBlurSatEffect(radiusPx: Float, saturation: Float): RenderEffect {
            val existing = cachedBlurSatEffect
            if (existing != null && radiusPx == lastBlurRadiusPx && saturation == lastSaturation) {
                return existing
            }
            val cm = ColorMatrix().apply { setSaturation(saturation) }
            val satFx = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
            val combined = if (radiusPx > 0.5f) {
                val blurFx = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                RenderEffect.createChainEffect(blurFx, satFx)
            } else {
                satFx
            }
            return combined.also {
                cachedBlurSatEffect = it
                lastBlurRadiusPx = radiusPx
                lastSaturation = saturation
            }
        }

        fun ensureEffect(
            radiusPx: Float,
            saturation: Float,
            w: Float,
            h: Float,
            padPx: Float,
            cornerPx: Float,
            bezelPx: Float,
            refractPx: Float,
            dispersionPx: Float,
            isDark: Boolean
        ): Pair<RenderEffect, Boolean> {
            val existing = cachedFullEffect
            if (existing != null &&
                radiusPx == lastEffRadius &&
                saturation == lastSaturation &&
                w == lastEffW &&
                h == lastEffH &&
                padPx == lastEffPad &&
                cornerPx == lastEffCorner &&
                bezelPx == lastEffBezel &&
                refractPx == lastEffRefract &&
                dispersionPx == lastEffDispersion &&
                isDark == lastEffIsDark
            ) {
                return existing to cachedUsedShader
            }

            val blurSatFx = ensureBlurSatEffect(radiusPx, saturation)
            val (resultFx, usedShader) = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shaderFailed) {
                blurSatFx to false
            } else {
                try {
                    val shader = liquidShader ?: RuntimeShader(LIQUID_GLASS_AGSL).also { liquidShader = it }
                    val paddedW = w + padPx * 2f
                    val paddedH = h + padPx * 2f
                    val maxW = (paddedW - 1f).coerceAtLeast(1f)
                    val maxH = (paddedH - 1f).coerceAtLeast(1f)
                    shader.setFloatUniform("uRect", padPx, padPx, padPx + w, padPx + h)
                    shader.setFloatUniform("uMaxBounds", maxW, maxH)
                    shader.setFloatUniform("uCornerRadius", cornerPx)
                    shader.setFloatUniform("uBezelWidth", bezelPx)
                    shader.setFloatUniform("uRefractStrength", refractPx)
                    shader.setFloatUniform("uDispersion", dispersionPx)
                    shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
                    shader.setFloatUniform("uRimSpecAlpha", if (isDark) 0.16f else 0.22f)
                    shader.setFloatUniform("uCoreSoftenPx", if (radiusPx > 0.5f) radiusPx * 0.24f else 0f)
                    val liquidFx = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
                    RenderEffect.createChainEffect(liquidFx, blurSatFx) to true
                } catch (_: Throwable) {
                    shaderFailed = true
                    blurSatFx to false
                }
            }

            cachedFullEffect = resultFx
            cachedUsedShader = usedShader
            lastEffRadius = radiusPx
            lastEffW = w
            lastEffH = h
            lastEffPad = padPx
            lastEffCorner = cornerPx
            lastEffBezel = bezelPx
            lastEffRefract = refractPx
            lastEffDispersion = dispersionPx
            lastEffIsDark = isDark
            return resultFx to usedShader
        }

        companion object {
            // Pure optical glass refraction & dispersion with premultiplied SDF capsule alpha
            private const val LIQUID_GLASS_AGSL = """
                uniform shader backdrop;
                uniform float4 uRect;
                uniform float2 uMaxBounds;
                uniform float uCornerRadius;
                uniform float uBezelWidth;
                uniform float uRefractStrength;
                uniform float uDispersion;
                uniform float uIsDark;
                uniform float uRimSpecAlpha;
                uniform float uCoreSoftenPx;

                float sdRoundedBox(float2 p, float2 halfSize, float r) {
                    r = min(r, min(halfSize.x, halfSize.y));
                    float2 q = abs(p) - (halfSize - float2(r));
                    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
                }

                half4 main(float2 fragCoord) {
                    float2 rectSize = max(uRect.zw - uRect.xy, float2(2.0));
                    float2 center = 0.5 * (uRect.xy + uRect.zw);
                    float2 halfSize = 0.5 * rectSize;
                    float2 p = fragCoord - center;

                    float sd = sdRoundedBox(p, halfSize, uCornerRadius);
                    float alphaMask = 1.0 - smoothstep(-0.75, 0.75, sd);
                    if (alphaMask <= 0.001) {
                        return half4(0.0);
                    }

                    float depth = max(-sd, 0.0);
                    float eps = 1.5;
                    float dx = sdRoundedBox(p + float2(eps, 0.0), halfSize, uCornerRadius)
                             - sdRoundedBox(p - float2(eps, 0.0), halfSize, uCornerRadius);
                    float dy = sdRoundedBox(p + float2(0.0, eps), halfSize, uCornerRadius)
                             - sdRoundedBox(p - float2(0.0, eps), halfSize, uCornerRadius);
                    float2 grad = float2(dx, dy);
                    float gLen = length(grad);
                    float2 n = (gLen > 0.0001) ? (grad / gLen) : float2(0.0, -1.0);

                    float bezel = min(max(uBezelWidth, 1.0), min(halfSize.x, halfSize.y) * 0.72);
                    float t = clamp(1.0 - depth / bezel, 0.0, 1.0);
                    float lensSlope = sin(t * 1.5707963);

                    float2 normP = p / max(halfSize, float2(1.0));
                    float2 edgeBend = -n * (uRefractStrength * lensSlope * 0.85);
                    float2 domeMagnify = -normP * (uRefractStrength * 0.24 * (1.0 - t * 0.35));
                    float2 dispOffset = -n * (uDispersion * pow(t, 2.2));

                    float2 baseCoord = clamp(fragCoord + edgeBend + domeMagnify, float2(0.0), uMaxBounds);
                    float2 rCoord = clamp(baseCoord + dispOffset, float2(0.0), uMaxBounds);
                    float2 bCoord = clamp(baseCoord - dispOffset, float2(0.0), uMaxBounds);

                    half3 refracted = half3(
                        backdrop.eval(rCoord).r,
                        backdrop.eval(baseCoord).g,
                        backdrop.eval(bCoord).b
                    );

                    float coreMask = smoothstep(0.65, 0.08, t);
                    if (uCoreSoftenPx > 0.5 && coreMask > 0.02) {
                        float s = uCoreSoftenPx * coreMask;
                        half3 avgCore = (
                            backdrop.eval(clamp(baseCoord + float2(s, s), float2(0.0), uMaxBounds)).rgb +
                            backdrop.eval(clamp(baseCoord + float2(-s, s), float2(0.0), uMaxBounds)).rgb +
                            backdrop.eval(clamp(baseCoord + float2(s, -s), float2(0.0), uMaxBounds)).rgb +
                            backdrop.eval(clamp(baseCoord + float2(-s, -s), float2(0.0), uMaxBounds)).rgb
                        ) * half(0.25);
                        refracted = mix(refracted, avgCore, half(0.36 * coreMask));
                    }

                    // Pure optical edge refraction sheen & specular highlight (no grey fill)
                    float innerBounce = pow(t, 2.6) * (1.0 - pow(t, 4.0));
                    half3 glassColor = refracted + half3(innerBounce * (uIsDark > 0.5 ? 0.018 : 0.025));

                    float diagTopLeft = clamp(-n.x * 0.52 - n.y * 0.85, 0.0, 1.0);
                    float diagBotRight = clamp(n.x * 0.52 + n.y * 0.85, 0.0, 1.0);
                    float rimMask = pow(t, 3.6);
                    float specular = rimMask * (pow(diagTopLeft, 1.6) + pow(diagBotRight, 2.0) * 0.50) * uRimSpecAlpha;
                    glassColor += half3(specular);

                    return half4(clamp(glassColor, half3(0.0), half3(1.0)) * alphaMask, half(alphaMask));
                }
            """
        }
    }

    /**
     * Pre-allocated 1/8-scale software stack-blur fallback for Android 8.0–11 (API 26–30),
     * providing a real plain-blur backdrop with zero per-frame heap allocations.
     */
    private class LegacyBlurRenderer {
        private var smallBitmap: Bitmap? = null
        private var smallCanvas: Canvas? = null
        private var pix = IntArray(0)
        private var rBuf = IntArray(0)
        private var gBuf = IntArray(0)
        private var bBuf = IntArray(0)
        private var vMin = IntArray(0)
        private var dv = IntArray(0)
        private var lastDvRadius = -1
        private var smallW = 0
        private var smallH = 0
        var lastOx = Float.NaN
        var lastOy = Float.NaN
        var isCapturing = false

        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        fun ensureBlurredBitmap(
            src: BackdropSourceLayout,
            w: Int,
            h: Int,
            ox: Float,
            oy: Float,
            clearColor: Int,
            dirty: Boolean
        ): Bitmap? {
            val targetW = (w / DOWNSAMPLE).coerceAtLeast(8)
            val targetH = (h / DOWNSAMPLE).coerceAtLeast(4)
            val sizeChanged = targetW != smallW || targetH != smallH || smallBitmap == null
            if (sizeChanged) {
                smallBitmap?.recycle()
                smallBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                smallCanvas = Canvas(smallBitmap!!)
                smallW = targetW
                smallH = targetH
                val len = targetW * targetH
                pix = IntArray(len)
                rBuf = IntArray(len)
                gBuf = IntArray(len)
                bBuf = IntArray(len)
                vMin = IntArray(maxOf(targetW, targetH))
            }

            val bmp = smallBitmap ?: return null
            val sc = smallCanvas ?: return null
            if (!dirty && !sizeChanged && ox == lastOx && oy == lastOy) {
                return bmp
            }

            isCapturing = true
            try {
                sc.save()
                sc.drawColor(clearColor)
                sc.scale(1f / DOWNSAMPLE, 1f / DOWNSAMPLE)
                sc.translate(-ox, -oy)
                src.draw(sc)
                sc.restore()
            } finally {
                isCapturing = false
            }

            stackBlurInPlace(bmp, BLUR_RADIUS)
            lastOx = ox
            lastOy = oy
            return bmp
        }

        private fun stackBlurInPlace(bitmap: Bitmap, radius: Int) {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 2 || h <= 2 || radius < 1) return
            bitmap.getPixels(pix, 0, w, 0, 0, w, h)

            val wm = w - 1
            val hm = h - 1
            val div = radius + radius + 1
            val divSum = ((div + 1) shr 1) * ((div + 1) shr 1)
            val dvLen = 256 * divSum
            if (lastDvRadius != radius || dv.size != dvLen) {
                dv = IntArray(dvLen)
                for (i in 0 until dvLen) dv[i] = i / divSum
                lastDvRadius = radius
            }

            val stack = Array(div) { IntArray(3) }
            val r1 = radius + 1
            var yw = 0
            var yi = 0

            for (y in 0 until h) {
                var rsum = 0; var gsum = 0; var bsum = 0
                var routsum = 0; var goutsum = 0; var boutsum = 0
                var rinsum = 0; var ginsum = 0; var binsum = 0

                for (i in -radius..radius) {
                    val p = pix[yi + i.coerceIn(0, wm)]
                    val sir = stack[i + radius]
                    sir[0] = (p and 0xff0000) shr 16
                    sir[1] = (p and 0x00ff00) shr 8
                    sir[2] = p and 0x0000ff
                    val rbs = r1 - abs(i)
                    rsum += sir[0] * rbs
                    gsum += sir[1] * rbs
                    bsum += sir[2] * rbs
                    if (i > 0) {
                        rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                    } else {
                        routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                    }
                }
                var stackPointer = radius
                for (x in 0 until w) {
                    rBuf[yi] = dv[rsum]
                    gBuf[yi] = dv[gsum]
                    bBuf[yi] = dv[bsum]

                    rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                    val stackStart = (stackPointer - radius + div) % div
                    val sir = stack[stackStart]
                    routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                    if (y == 0) vMin[x] = minOf(x + radius + 1, wm)
                    val p = pix[yw + vMin[x]]
                    sir[0] = (p and 0xff0000) shr 16
                    sir[1] = (p and 0x00ff00) shr 8
                    sir[2] = p and 0x0000ff

                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                    rsum += rinsum; gsum += ginsum; bsum += binsum

                    stackPointer = (stackPointer + 1) % div
                    val sirNext = stack[stackPointer]
                    routsum += sirNext[0]; goutsum += sirNext[1]; boutsum += sirNext[2]
                    rinsum -= sirNext[0]; ginsum -= sirNext[1]; binsum -= sirNext[2]
                    yi++
                }
                yw += w
            }

            for (x in 0 until w) {
                var rsum = 0; var gsum = 0; var bsum = 0
                var routsum = 0; var goutsum = 0; var boutsum = 0
                var rinsum = 0; var ginsum = 0; var binsum = 0
                var yp = -radius * w

                for (i in -radius..radius) {
                    yi = maxOf(0, yp) + x
                    val sir = stack[i + radius]
                    sir[0] = rBuf[yi]; sir[1] = gBuf[yi]; sir[2] = bBuf[yi]
                    val rbs = r1 - abs(i)
                    rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs
                    if (i > 0) {
                        rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                    } else {
                        routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                    }
                    if (i < hm) yp += w
                }
                yi = x
                var stackPointer = radius
                for (y in 0 until h) {
                    pix[yi] = (0xff000000.toInt()) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                    rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                    val stackStart = (stackPointer - radius + div) % div
                    val sir = stack[stackStart]
                    routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                    if (x == 0) vMin[y] = minOf(y + r1, hm) * w
                    val p = x + vMin[y]
                    sir[0] = rBuf[p]; sir[1] = gBuf[p]; sir[2] = bBuf[p]

                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                    rsum += rinsum; gsum += ginsum; bsum += binsum

                    stackPointer = (stackPointer + 1) % div
                    val sirNext = stack[stackPointer]
                    routsum += sirNext[0]; goutsum += sirNext[1]; boutsum += sirNext[2]
                    rinsum -= sirNext[0]; ginsum -= sirNext[1]; binsum -= sirNext[2]
                    yi += w
                }
            }
            bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        }

        fun release() {
            smallBitmap?.recycle()
            smallBitmap = null
            smallCanvas = null
        }

        companion object {
            private const val DOWNSAMPLE = 8
            private const val BLUR_RADIUS = 4
        }
    }

    private val api31Renderer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Api31Renderer() else null
    private val legacyBlurRenderer = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) LegacyBlurRenderer() else null

    private var sourceLayout: BackdropSourceLayout? = null
    private var blurRadiusDp = 22f
    private var saturationBoost = 1.58f
    private var glassAlphaScale = 1.0f
    private var cornerDp = 999f
    private var isDark = true
    private var isOpaqueBypass = false
    private var opaqueFillColor = Color.TRANSPARENT
    private var opaqueBorderColor = Color.TRANSPARENT
    private var glassTintColor = Color.TRANSPARENT
    private var windowClearColor = Color.BLACK
    private var rimColor = Color.argb(0x38, 255, 255, 255)
    private var specTopColor = Color.argb(140, 255, 255, 255)
    private var specBotColor = Color.argb(74, 255, 255, 255)

    private val srcLoc = IntArray(2)
    private val selfLoc = IntArray(2)
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
    private var backdropDirty = true

    private val opaqueFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val glassTintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shapePath = Path()
    private val rectF = RectF()
    private val borderRectF = RectF()
    private var cachedBorderR = 0f
    private var cachedWidth = 0
    private var cachedHeight = 0

    private val preDrawListener = ViewTreeObserver.OnPreDrawListener {
        val src = sourceLayout
        if (isActiveBlur() && isShown && alpha > 0.01f && src != null) {
            src.getLocationInWindow(srcLoc)
            getLocationInWindow(selfLoc)
            val dx = selfLoc[0] - srcLoc[0]
            val dy = selfLoc[1] - srcLoc[1]
            if (dx != lastX || dy != lastY) {
                lastX = dx
                lastY = dy
                backdropDirty = true
                invalidate()
            }
        }
        true
    }

    init {
        setWillNotDraw(false)
    }

    fun isActiveBlur(): Boolean = !isOpaqueBypass && sourceLayout != null

    internal fun onBackdropInvalidated() {
        if (isOpaqueBypass) return
        backdropDirty = true
        invalidate()
    }

    internal fun markBackdropDirty() {
        if (!isOpaqueBypass) {
            backdropDirty = true
        }
    }

    fun attachOpaquePill(
        fillColor: Int,
        borderColor: Int,
        cornerRadiusDp: Float = 999f
    ) {
        sourceLayout?.unregisterObserver(this)
        sourceLayout = null
        legacyBlurRenderer?.release()
        isOpaqueBypass = true
        opaqueFillColor = fillColor
        opaqueBorderColor = borderColor
        cornerDp = cornerRadiusDp
        opaqueFillPaint.color = fillColor

        val density = resources.displayMetrics.density
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                if (view.width > 0 && view.height > 0) {
                    val maxR = minOf(view.width, view.height) * 0.5f
                    val r = if (cornerDp >= 900f) maxR else (cornerDp * density).coerceAtMost(maxR)
                    outline.setRoundRect(0, 0, view.width, view.height, r)
                }
            }
        }
        clipToOutline = true
        rebuildCachedGeometry(width, height)
        invalidate()
    }

    fun attachGlass(
        source: BackdropSourceLayout,
        isDarkTheme: Boolean = true,
        cornerRadiusDp: Float = 999f,
        blurDp: Float = 22f,
        glassIntensity: Float = 1.0f,
        tintColor: Int = Color.TRANSPARENT
    ) {
        sourceLayout?.unregisterObserver(this)
        isOpaqueBypass = false
        sourceLayout = source
        isDark = isDarkTheme
        cornerDp = cornerRadiusDp
        blurRadiusDp = blurDp.coerceAtLeast(0f)
        glassAlphaScale = glassIntensity.coerceIn(0f, 1.0f)
        glassTintColor = tintColor
        glassTintPaint.color = tintColor
        saturationBoost = 1.08f + 0.48f * glassAlphaScale
        backdropDirty = true

        if (isDarkTheme) {
            windowClearColor = Color.BLACK
            rimColor = Color.argb((0x3A * glassAlphaScale).toInt().coerceIn(22, 84), 255, 255, 255)
            specTopColor = Color.argb((150 * glassAlphaScale).toInt().coerceIn(58, 185), 255, 255, 255)
            specBotColor = Color.argb((82 * glassAlphaScale).toInt().coerceIn(28, 115), 255, 255, 255)
        } else {
            windowClearColor = Color.parseColor("#F5F6F7")
            rimColor = Color.argb((0xCC * glassAlphaScale).toInt().coerceIn(110, 225), 255, 255, 255)
            specTopColor = Color.argb((252 * glassAlphaScale).toInt().coerceIn(180, 255), 255, 255, 255)
            specBotColor = Color.argb((232 * glassAlphaScale).toInt().coerceIn(150, 245), 255, 255, 255)
        }
        if (Color.alpha(glassTintColor) == 0) {
            // Sleek milky frosted porcelain sheen matching 1792.png
            glassTintColor = if (isDarkTheme) {
                Color.argb((124 * glassAlphaScale).toInt().coerceIn(60, 155), 20, 24, 36)
            } else {
                Color.argb((168 * glassAlphaScale).toInt().coerceIn(95, 192), 250, 251, 253)
            }
            glassTintPaint.color = glassTintColor
        }

        source.registerObserver(this)

        val density = resources.displayMetrics.density
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                if (view.width > 0 && view.height > 0) {
                    val maxR = minOf(view.width, view.height) * 0.5f
                    val r = if (cornerDp >= 900f) maxR else (cornerDp * density).coerceAtMost(maxR)
                    outline.setRoundRect(0, 0, view.width, view.height, r)
                }
            }
        }
        clipToOutline = true
        rebuildCachedGeometry(width, height)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        backdropDirty = true
        rebuildCachedGeometry(w, h)
    }

    private fun rebuildCachedGeometry(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        cachedWidth = w
        cachedHeight = h
        val wf = w.toFloat()
        val hf = h.toFloat()
        val density = resources.displayMetrics.density
        val maxR = minOf(wf, hf) * 0.5f
        val rPx = if (cornerDp >= 900f) maxR else (cornerDp * density).coerceAtMost(maxR)
        rectF.set(0f, 0f, wf, hf)
        shapePath.reset()
        shapePath.addRoundRect(rectF, rPx, rPx, Path.Direction.CW)

        val strokePx = (1.05f * density).coerceAtLeast(1f)
        val half = strokePx * 0.5f
        borderRectF.set(half, half, wf - half, hf - half)
        val bMaxR = minOf(borderRectF.width(), borderRectF.height()) * 0.5f
        cachedBorderR = if (cornerDp >= 900f) bMaxR else ((cornerDp * density) - half).coerceAtMost(bMaxR)
        borderPaint.strokeWidth = strokePx
        if (isOpaqueBypass) {
            borderPaint.shader = null
            borderPaint.color = opaqueBorderColor
        } else {
            borderPaint.shader = LinearGradient(
                0f, 0f, 0f, hf,
                intArrayOf(specTopColor, rimColor, specBotColor),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        if (!isOpaqueBypass && Color.alpha(glassTintColor) > 0) {
            val baseA = Color.alpha(glassTintColor)
            val baseR = Color.red(glassTintColor)
            val baseG = Color.green(glassTintColor)
            val baseB = Color.blue(glassTintColor)
            val topTint = if (isDark) {
                Color.argb((baseA * 1.06f).toInt().coerceIn(0, 220), (baseR + 10).coerceAtMost(255), (baseG + 10).coerceAtMost(255), (baseB + 14).coerceAtMost(255))
            } else {
                Color.argb((baseA * 1.08f).toInt().coerceIn(0, 232), 255, 255, 255)
            }
            val botTint = if (isDark) {
                Color.argb((baseA * 0.96f).toInt().coerceIn(0, 210), baseR, baseG, baseB)
            } else {
                Color.argb((baseA * 0.94f).toInt().coerceIn(0, 220), 236, 240, 244)
            }
            glassTintPaint.shader = LinearGradient(
                0f, 0f, 0f, hf,
                intArrayOf(topTint, glassTintColor, botTint),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            glassTintPaint.shader = null
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isActiveBlur()) sourceLayout?.registerObserver(this)
        viewTreeObserver.addOnPreDrawListener(preDrawListener)
    }

    override fun onDetachedFromWindow() {
        if (viewTreeObserver.isAlive) viewTreeObserver.removeOnPreDrawListener(preDrawListener)
        sourceLayout?.unregisterObserver(this)
        legacyBlurRenderer?.release()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (cachedWidth != width || cachedHeight != height) {
            rebuildCachedGeometry(width, height)
        }

        if (isOpaqueBypass) {
            canvas.drawPath(shapePath, opaqueFillPaint)
            return
        }

        val density = resources.displayMetrics.density
        val maxR = minOf(w, h) * 0.5f
        val rPx = if (cornerDp >= 900f) maxR else (cornerDp * density).coerceAtMost(maxR)

        val src = sourceLayout
        if (src == null || !src.isShown) return

        src.getLocationInWindow(srcLoc)
        getLocationInWindow(selfLoc)
        val ox = (selfLoc[0] - srcLoc[0]).toFloat()
        val oy = (selfLoc[1] - srcLoc[1]).toFloat()

        val renderer = api31Renderer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            renderer != null && canvas.isHardwareAccelerated
        ) {
            val srcNode = src.getRenderNode()
            if (srcNode != null && src.width > 0 && src.height > 0 && srcNode.hasDisplayList()) {
                val blurPx = (blurRadiusDp * density).coerceIn(0f, 160f)
                val padPx = if (blurPx > 0.5f) kotlin.math.ceil(blurPx).toInt().coerceIn(2, 64) else 0
                val (effect, _) = renderer.ensureEffect(
                    radiusPx = blurPx,
                    saturation = saturationBoost,
                    w = w,
                    h = h,
                    padPx = padPx.toFloat(),
                    cornerPx = rPx,
                    bezelPx = 15f * density,
                    refractPx = (4.6f * density) * glassAlphaScale.coerceAtLeast(0.45f),
                    dispersionPx = (0.65f * density) * glassAlphaScale.coerceAtLeast(0.45f),
                    isDark = isDark
                )

                val bNode = renderer.blurNode
                val needsRecord = backdropDirty ||
                    !bNode.hasDisplayList() ||
                    renderer.lastRecordedOx != ox ||
                    renderer.lastRecordedOy != oy ||
                    renderer.lastRecordedW != width ||
                    renderer.lastRecordedH != height ||
                    renderer.lastRecordedPad != padPx

                if (needsRecord && !renderer.isRecording) {
                    // Record with bleed padding so RenderEffect blur samples real backdrop outside pill edges
                    bNode.setPosition(0, 0, width + padPx * 2, height + padPx * 2)
                    val rec = bNode.beginRecording()
                    renderer.isRecording = true
                    try {
                        rec.drawColor(windowClearColor)
                        rec.save()
                        rec.translate(-ox + padPx.toFloat(), -oy + padPx.toFloat())
                        rec.drawRenderNode(srcNode)
                        rec.restore()
                    } finally {
                        renderer.isRecording = false
                        bNode.endRecording()
                    }
                    renderer.lastRecordedOx = ox
                    renderer.lastRecordedOy = oy
                    renderer.lastRecordedW = width
                    renderer.lastRecordedH = height
                    renderer.lastRecordedPad = padPx
                }

                bNode.setRenderEffect(effect)
                backdropDirty = false
                if (bNode.hasDisplayList()) {
                    val save = canvas.save()
                    canvas.clipPath(shapePath)
                    canvas.save()
                    canvas.translate(-padPx.toFloat(), -padPx.toFloat())
                    canvas.drawRenderNode(bNode)
                    canvas.restore()
                    if (Color.alpha(glassTintColor) > 0) {
                        canvas.drawPath(shapePath, glassTintPaint)
                    }
                    canvas.restoreToCount(save)
                    return
                }
            }
        }

        // Plain-blur fallback for older Android (API 26–30) with zero grey fill
        val legacy = legacyBlurRenderer
        if (legacy != null && !legacy.isCapturing && src.width > 0 && src.height > 0) {
            val blurred = legacy.ensureBlurredBitmap(
                src = src,
                w = width,
                h = height,
                ox = ox,
                oy = oy,
                clearColor = windowClearColor,
                dirty = backdropDirty
            )
            backdropDirty = false
            if (blurred != null) {
                val save = canvas.save()
                canvas.clipPath(shapePath)
                canvas.drawBitmap(blurred, null, rectF, legacy.drawPaint)
                if (Color.alpha(glassTintColor) > 0) {
                    canvas.drawPath(shapePath, glassTintPaint)
                }
                canvas.restoreToCount(save)
                return
            }
        }
    }

    override fun onDrawForeground(canvas: Canvas) {
        super.onDrawForeground(canvas)
        if (width <= 0 || height <= 0) return
        if (cachedWidth != width || cachedHeight != height) {
            rebuildCachedGeometry(width, height)
        }
        canvas.drawRoundRect(borderRectF, cachedBorderR, cachedBorderR, borderPaint)
    }
}
