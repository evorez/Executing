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
        // Compose children (the navigation pill) are allowed to draw outside this view's bounds:
        // CLASSIC's pill lifts above the bar's top edge while it travels, exactly like
        // BitChord's GlassSelectionPill. Everything this view draws itself still clips to its own
        // bounds, so the glass capsule keeps its shape.
        clipChildren = false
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

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    @RequiresApi(Build.VERSION_CODES.S)
    private class Api31Renderer {
        val blurNode = RenderNode("LiquidGlassSurface")
        val bubbleNode = RenderNode("LiquidGlassBubble")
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

        private var bubbleShader: RuntimeShader? = null
        private var bubbleShaderFailed = false
        private var cachedBubbleEffect: RenderEffect? = null
        private var lastBubMaxW = -1f
        private var lastBubMaxH = -1f
        private var lastBubCx = Float.NaN
        private var lastBubCy = Float.NaN
        private var lastBubHw = -1f
        private var lastBubHh = -1f
        private var lastBubCorner = -1f
        private var lastBubSkew = Float.NaN
        private var lastBubMag = -1f
        private var lastBubRefract = -1f
        private var lastBubDisp = -1f
        private var lastBubTilt = Float.NaN
        private var lastBubRimSpec = -1f

        var lastRecordedOx = Float.NaN
        var lastRecordedOy = Float.NaN
        var lastRecordedW = -1
        var lastRecordedH = -1
        var lastRecordedPad = -1

        var lastBubbleRecordedOx = Float.NaN
        var lastBubbleRecordedOy = Float.NaN
        var lastBubbleRecordedW = -1
        var lastBubbleRecordedH = -1
        var lastBubbleRecordedPad = -1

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
                    shader.setFloatUniform("uCoreSoftenPx", if (radiusPx > 0.5f) radiusPx * 0.18f else 0f)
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

        fun ensureBubbleEffect(
            paddedW: Float,
            paddedH: Float,
            centerX: Float,
            centerY: Float,
            halfW: Float,
            halfH: Float,
            cornerPx: Float,
            skewX: Float,
            magnification: Float,
            refractPx: Float,
            dispersionPx: Float,
            velocityTilt: Float,
            rimSpecAlpha: Float
        ): RenderEffect? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || bubbleShaderFailed) {
                return null
            }
            val maxW = (paddedW - 1f).coerceAtLeast(1f)
            val maxH = (paddedH - 1f).coerceAtLeast(1f)
            val existing = cachedBubbleEffect
            if (existing != null &&
                maxW == lastBubMaxW &&
                maxH == lastBubMaxH &&
                abs(centerX - lastBubCx) < 0.02f &&
                abs(centerY - lastBubCy) < 0.02f &&
                abs(halfW - lastBubHw) < 0.02f &&
                abs(halfH - lastBubHh) < 0.02f &&
                abs(cornerPx - lastBubCorner) < 0.02f &&
                abs(skewX - lastBubSkew) < 0.0005f &&
                abs(magnification - lastBubMag) < 0.001f &&
                abs(refractPx - lastBubRefract) < 0.02f &&
                abs(dispersionPx - lastBubDisp) < 0.01f &&
                abs(velocityTilt - lastBubTilt) < 0.001f &&
                abs(rimSpecAlpha - lastBubRimSpec) < 0.002f
            ) {
                return existing
            }

            return try {
                val shader = bubbleShader ?: RuntimeShader(BUBBLE_OPTICS_AGSL).also { bubbleShader = it }
                shader.setFloatUniform("uMaxBounds", maxW, maxH)
                shader.setFloatUniform("uBubbleCenter", centerX, centerY)
                shader.setFloatUniform("uBubbleHalfSize", halfW.coerceAtLeast(2f), halfH.coerceAtLeast(2f))
                shader.setFloatUniform("uCornerRadius", cornerPx.coerceAtLeast(1f))
                shader.setFloatUniform("uSkewX", skewX)
                shader.setFloatUniform("uMagnification", magnification)
                shader.setFloatUniform("uRefractPx", refractPx)
                shader.setFloatUniform("uDispersionPx", dispersionPx)
                shader.setFloatUniform("uVelocityTilt", velocityTilt)
                shader.setFloatUniform("uRimSpecAlpha", rimSpecAlpha)

                val fx = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
                cachedBubbleEffect = fx
                lastBubMaxW = maxW
                lastBubMaxH = maxH
                lastBubCx = centerX
                lastBubCy = centerY
                lastBubHw = halfW
                lastBubHh = halfH
                lastBubCorner = cornerPx
                lastBubSkew = skewX
                lastBubMag = magnification
                lastBubRefract = refractPx
                lastBubDisp = dispersionPx
                lastBubTilt = velocityTilt
                lastBubRimSpec = rimSpecAlpha
                fx
            } catch (_: Throwable) {
                bubbleShaderFailed = true
                null
            }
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

            // Localized moving bubble lens: samples crisp live backdrop strictly inside the pill,
            // applying true convex dome magnification, curved bezel refraction, subtle rim chromatic
            // dispersion, velocity-aware optical distortion, and completely transparent interior.
            private const val BUBBLE_OPTICS_AGSL = """
                uniform shader backdrop;
                uniform float2 uMaxBounds;
                uniform float2 uBubbleCenter;
                uniform float2 uBubbleHalfSize;
                uniform float uCornerRadius;
                uniform float uSkewX;
                uniform float uMagnification;
                uniform float uRefractPx;
                uniform float uDispersionPx;
                uniform float uVelocityTilt;
                uniform float uRimSpecAlpha;

                float sdRoundedBox(float2 p, float2 halfSize, float r) {
                    r = min(r, min(halfSize.x, halfSize.y));
                    float2 q = abs(p) - (halfSize - float2(r));
                    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
                }

                half4 main(float2 fragCoord) {
                    float2 relRaw = fragCoord - uBubbleCenter;
                    float2 rel = float2(relRaw.x - relRaw.y * uSkewX, relRaw.y);
                    float2 halfSize = max(uBubbleHalfSize, float2(2.0));
                    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));

                    float2 q = abs(rel) - (halfSize - float2(r));
                    float dist = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
                    float alphaMask = 1.0 - smoothstep(-0.75, 0.75, dist);
                    if (alphaMask <= 0.001) {
                        return half4(0.0);
                    }

                    float inset = max(-dist, 0.0);
                    float maxInset = max(min(halfSize.x, halfSize.y), 2.0);
                    float rimBand = min(maxInset * 0.42, max(8.0, maxInset * 0.36));
                    float t = clamp(1.0 - (inset / max(rimBand, 1.0)), 0.0, 1.0);

                    float2 qPos = max(q, float2(0.0));
                    float2 nCanon;
                    if (length(qPos) > 0.0001) {
                        float2 sx = float2(rel.x >= 0.0 ? 1.0 : -1.0, rel.y >= 0.0 ? 1.0 : -1.0);
                        nCanon = normalize(qPos) * sx;
                    } else if (q.x > q.y) {
                        nCanon = float2(rel.x >= 0.0 ? 1.0 : -1.0, 0.0);
                    } else {
                        nCanon = float2(0.0, rel.y >= 0.0 ? 1.0 : -1.0);
                    }
                    float2 n = normalize(float2(nCanon.x, nCanon.y - uSkewX * nCanon.x));

                    // Convex magnifying-glass dome across interior + smooth edge wrap at bezel
                    float domeProfile = 1.0 - 0.14 * (t * t);
                    float magScale = 1.0 + max(uMagnification, 0.0) * domeProfile;
                    float2 magnifiedRel = relRaw / magScale;

                    float lensSlope = pow(t, 1.75);
                    float2 edgeBend = -n * (uRefractPx * lensSlope);
                    float2 tiltOffset = float2(relRaw.y * uVelocityTilt * 0.22 * (1.0 - 0.45 * t), 0.0);

                    float2 baseCoord = clamp(uBubbleCenter + magnifiedRel + edgeBend + tiltOffset, float2(0.0), uMaxBounds);

                    half4 centerSample = backdrop.eval(baseCoord);
                    half3 glassColor;
                    if (uDispersionPx > 0.05 && t > 0.45) {
                        float2 dispOffset = -n * (uDispersionPx * 0.42 * pow(t, 3.0));
                        float2 rCoord = clamp(baseCoord + dispOffset, float2(0.0), uMaxBounds);
                        float2 bCoord = clamp(baseCoord - dispOffset, float2(0.0), uMaxBounds);
                        glassColor = half3(
                            backdrop.eval(rCoord).r,
                            centerSample.g,
                            backdrop.eval(bCoord).b
                        );
                    } else {
                        glassColor = centerSample.rgb;
                    }

                    // Optically neutral transparent interior: only ultra-subtle Fresnel glass edge catchlight
                    float edgeCatch = pow(t, 4.2) * (0.45 + 0.55 * clamp(-n.y, 0.0, 1.0));
                    glassColor += half3(edgeCatch * uRimSpecAlpha);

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

    /**
     * Lightweight 1/2-scale unblurred backdrop capture fallback for Android 8.0–11 (API 26–30)
     * so the moving bubble magnifies real scrolling app content cleanly inside the pill.
     */
    private class LegacyBubbleRenderer {
        private var bubbleBitmap: Bitmap? = null
        private var bubbleCanvas: Canvas? = null
        private var bmpW = 0
        private var bmpH = 0
        private var lastPad = 0
        var lastOx = Float.NaN
        var lastOy = Float.NaN
        var isCapturing = false

        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val dstRect = RectF()

        fun ensureCrispBitmap(
            src: BackdropSourceLayout,
            w: Int,
            h: Int,
            padPx: Int,
            ox: Float,
            oy: Float,
            clearColor: Int,
            dirty: Boolean
        ): Bitmap? {
            val totalW = w + padPx * 2
            val totalH = h + padPx * 2
            val targetW = (totalW / DOWNSAMPLE).coerceAtLeast(16)
            val targetH = (totalH / DOWNSAMPLE).coerceAtLeast(8)
            val sizeChanged = targetW != bmpW || targetH != bmpH || padPx != lastPad || bubbleBitmap == null
            if (sizeChanged) {
                bubbleBitmap?.recycle()
                bubbleBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bubbleCanvas = Canvas(bubbleBitmap!!)
                bmpW = targetW
                bmpH = targetH
                lastPad = padPx
            }

            val bmp = bubbleBitmap ?: return null
            val sc = bubbleCanvas ?: return null
            if (!dirty && !sizeChanged && ox == lastOx && oy == lastOy) {
                return bmp
            }

            isCapturing = true
            try {
                sc.save()
                sc.drawColor(clearColor)
                sc.scale(targetW.toFloat() / totalW.toFloat(), targetH.toFloat() / totalH.toFloat())
                sc.translate(-ox + padPx.toFloat(), -oy + padPx.toFloat())
                src.draw(sc)
                sc.restore()
            } finally {
                isCapturing = false
            }

            lastOx = ox
            lastOy = oy
            return bmp
        }

        fun release() {
            bubbleBitmap?.recycle()
            bubbleBitmap = null
            bubbleCanvas = null
        }

        companion object {
            private const val DOWNSAMPLE = 2
        }
    }

    private val api31Renderer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Api31Renderer() else null
    private val legacyBlurRenderer = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) LegacyBlurRenderer() else null
    private val legacyBubbleRenderer = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) LegacyBubbleRenderer() else null

    private var sourceLayout: BackdropSourceLayout? = null
    private var blurRadiusDp = 22f
    private var saturationBoost = 1.28f
    private var bubbleIntensity = 0.85f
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

    private var bubbleLensReader: (() -> BubbleLensState)? = null
    private val bubbleClipPath = Path()
    private val bubbleClipRect = RectF()
    private val bubbleSkewMatrix = Matrix()
    private val bubbleEdgeSpecPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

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

    internal fun setBubbleLensReader(reader: (() -> BubbleLensState)?) {
        bubbleLensReader = reader
        if (!isOpaqueBypass && isShown) {
            invalidate()
        }
    }

    internal fun notifyBubbleLensChanged() {
        if (!isOpaqueBypass && isShown) {
            invalidate()
        }
    }

    fun updateBubbleIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (abs(clamped - bubbleIntensity) > 0.001f) {
            bubbleIntensity = clamped
            if (!isOpaqueBypass && isShown) {
                invalidate()
            }
        }
    }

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
        legacyBubbleRenderer?.release()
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
        bubbleIntensity = glassIntensity.coerceIn(0f, 1.0f)
        glassTintColor = tintColor
        glassTintPaint.color = tintColor
        val containerBlurFactor = if (blurRadiusDp > 0.5f) 1f else 0.35f
        saturationBoost = if (blurRadiusDp > 0.5f) 1.28f else 1.08f
        backdropDirty = true

        if (isDarkTheme) {
            windowClearColor = Color.BLACK
            rimColor = Color.argb(0x38, 255, 255, 255)
            specTopColor = Color.argb(136, 255, 255, 255)
            specBotColor = Color.argb(72, 255, 255, 255)
        } else {
            windowClearColor = Color.parseColor("#F5F6F7")
            rimColor = Color.argb(0xBD, 255, 255, 255)
            specTopColor = Color.argb(240, 255, 255, 255)
            specBotColor = Color.argb(214, 255, 255, 255)
        }
        if (Color.alpha(glassTintColor) == 0) {
            // Subtle frosted container veil (drawn on Layer 2 only — never over Layer 3 bubble interior)
            glassTintColor = if (isDarkTheme) {
                Color.argb((96 * containerBlurFactor).toInt().coerceIn(28, 108), 18, 22, 34)
            } else {
                Color.argb((148 * containerBlurFactor).toInt().coerceIn(48, 158), 249, 250, 253)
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
        legacyBubbleRenderer?.release()
        super.onDetachedFromWindow()
    }

    private fun buildBubbleClipPath(lens: BubbleLensState) {
        bubbleClipRect.set(
            lens.centerX - lens.halfWidth,
            lens.centerY - lens.halfHeight,
            lens.centerX + lens.halfWidth,
            lens.centerY + lens.halfHeight
        )
        bubbleClipPath.reset()
        bubbleClipPath.addRoundRect(
            bubbleClipRect,
            lens.cornerRadiusPx,
            lens.cornerRadiusPx,
            Path.Direction.CW
        )
        if (abs(lens.skewX) > 0.002f) {
            bubbleSkewMatrix.setSkew(lens.skewX, 0f, 0f, lens.centerY)
            bubbleClipPath.transform(bubbleSkewMatrix)
        }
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

        // Pull live lens coordinates directly before drawing Layer 2 & Layer 3 for 0-frame lag
        val lens = bubbleLensReader?.invoke() ?: BubbleLensState()
        val intensity = bubbleIntensity.coerceIn(0f, 1f)
        val baseMag = 0.28f * intensity + 0.16f * intensity * intensity
        val baseRefractDp = 11.5f * intensity + 5.0f * intensity * intensity
        val baseDispersionDp = 1.25f * intensity * intensity
        val dragBoost = if (lens.reduceMotion) {
            0f
        } else {
            (0.22f * lens.expansion + 1.45f * lens.stretch).coerceIn(0f, 0.55f)
        }
        val effectiveMag = (baseMag + dragBoost * 0.28f * (0.20f + 0.80f * intensity)).coerceIn(0f, 0.58f)
        val effectiveRefractPx = (
            baseRefractDp * density * (1f + dragBoost * 0.85f) +
                dragBoost * 3.5f * density * (0.20f + 0.80f * intensity)
            ).coerceIn(0f, 26f * density)
        val effectiveDispersionPx = (baseDispersionDp * density * (1f + dragBoost * 0.9f))
            .coerceIn(0f, 2.5f * density)
        val velocityTilt = if (lens.reduceMotion) {
            0f
        } else {
            (-lens.velocityBend * 1.15f * (0.25f + 0.75f * intensity)).coerceIn(-0.28f, 0.28f)
        }
        val hasActiveBubble = lens.active && lens.halfWidth > 2f && lens.halfHeight > 2f

        val renderer = api31Renderer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            renderer != null && canvas.isHardwareAccelerated
        ) {
            val srcNode = src.getRenderNode()
            if (srcNode != null && src.width > 0 && src.height > 0 && srcNode.hasDisplayList()) {
                val blurPx = (blurRadiusDp * density).coerceIn(0f, 160f)
                val padPx = if (blurPx > 0.5f) kotlin.math.ceil(blurPx).toInt().coerceIn(2, 64) else 0
                val containerRefractPx = if (blurPx > 0.5f) 3.2f * density else 1.2f * density
                val containerDispersionPx = if (blurPx > 0.5f) 0.45f * density else 0.15f * density
                val (effect, _) = renderer.ensureEffect(
                    radiusPx = blurPx,
                    saturation = saturationBoost,
                    w = w,
                    h = h,
                    padPx = padPx.toFloat(),
                    cornerPx = rPx,
                    bezelPx = 15f * density,
                    refractPx = containerRefractPx,
                    dispersionPx = containerDispersionPx,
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

                // Layer 3 preparation: crisp unblurred backdrop node for localized bubble lens
                val bubblePadPx = (40f * density).roundToInt().coerceIn(24, 140)
                val bubNode = renderer.bubbleNode
                if (hasActiveBubble) {
                    val needsBubbleRecord = backdropDirty ||
                        !bubNode.hasDisplayList() ||
                        renderer.lastBubbleRecordedOx != ox ||
                        renderer.lastBubbleRecordedOy != oy ||
                        renderer.lastBubbleRecordedW != width ||
                        renderer.lastBubbleRecordedH != height ||
                        renderer.lastBubbleRecordedPad != bubblePadPx

                    if (needsBubbleRecord && !renderer.isRecording) {
                        bubNode.setPosition(0, 0, width + bubblePadPx * 2, height + bubblePadPx * 2)
                        val rec = bubNode.beginRecording()
                        renderer.isRecording = true
                        try {
                            rec.drawColor(windowClearColor)
                            rec.save()
                            rec.translate(-ox + bubblePadPx.toFloat(), -oy + bubblePadPx.toFloat())
                            rec.drawRenderNode(srcNode)
                            rec.restore()
                        } finally {
                            renderer.isRecording = false
                            bubNode.endRecording()
                        }
                        renderer.lastBubbleRecordedOx = ox
                        renderer.lastBubbleRecordedOy = oy
                        renderer.lastBubbleRecordedW = width
                        renderer.lastBubbleRecordedH = height
                        renderer.lastBubbleRecordedPad = bubblePadPx
                    }
                }

                backdropDirty = false

                if (bNode.hasDisplayList()) {
                    val save = canvas.save()
                    canvas.clipPath(shapePath)

                    // Layer 2: Navbar glass container
                    canvas.save()
                    canvas.translate(-padPx.toFloat(), -padPx.toFloat())
                    canvas.drawRenderNode(bNode)
                    canvas.restore()
                    if (Color.alpha(glassTintColor) > 0) {
                        canvas.drawPath(shapePath, glassTintPaint)
                    }

                    // Layer 3: Localized bubble backdrop magnification & refraction
                    if (hasActiveBubble && bubNode.hasDisplayList()) {
                        val bubbleEffect = renderer.ensureBubbleEffect(
                            paddedW = w + bubblePadPx * 2f,
                            paddedH = h + bubblePadPx * 2f,
                            centerX = bubblePadPx + lens.centerX,
                            centerY = bubblePadPx + lens.centerY,
                            halfW = lens.halfWidth,
                            halfH = lens.halfHeight,
                            cornerPx = lens.cornerRadiusPx,
                            skewX = lens.skewX,
                            magnification = effectiveMag,
                            refractPx = effectiveRefractPx,
                            dispersionPx = effectiveDispersionPx,
                            velocityTilt = velocityTilt,
                            rimSpecAlpha = if (isDark) 0.16f else 0.24f
                        )
                        if (bubbleEffect != null) {
                            bubNode.setRenderEffect(bubbleEffect)
                            canvas.save()
                            canvas.translate(-bubblePadPx.toFloat(), -bubblePadPx.toFloat())
                            canvas.drawRenderNode(bubNode)
                            canvas.restore()
                        } else {
                            // API 31–32 fallback: crisp localized optical magnification without RuntimeShader
                            bubNode.setRenderEffect(null)
                            buildBubbleClipPath(lens)
                            val zoomScale = 1f + effectiveMag * 0.88f
                            canvas.save()
                            canvas.clipPath(bubbleClipPath)
                            if (zoomScale > 1.001f) {
                                canvas.scale(zoomScale, zoomScale, lens.centerX, lens.centerY)
                            }
                            canvas.translate(-bubblePadPx.toFloat(), -bubblePadPx.toFloat())
                            canvas.drawRenderNode(bubNode)
                            canvas.restore()

                            bubbleEdgeSpecPaint.strokeWidth = 1.0f * density
                            bubbleEdgeSpecPaint.color = if (isDark) {
                                Color.argb(46, 255, 255, 255)
                            } else {
                                Color.argb(120, 255, 255, 255)
                            }
                            canvas.drawPath(bubbleClipPath, bubbleEdgeSpecPaint)
                        }
                    }

                    canvas.restoreToCount(save)
                    return
                }
            }
        }

        // Plain-blur + lightweight localized magnification fallback for API 26–30
        val legacy = legacyBlurRenderer
        if (legacy != null && !legacy.isCapturing && src.width > 0 && src.height > 0) {
            val wasDirty = backdropDirty
            val blurred = legacy.ensureBlurredBitmap(
                src = src,
                w = width,
                h = height,
                ox = ox,
                oy = oy,
                clearColor = windowClearColor,
                dirty = wasDirty
            )
            val legacyBub = legacyBubbleRenderer
            val bubblePadPx = (24f * density).roundToInt().coerceIn(12, 64)
            val crispBubbleBmp = if (hasActiveBubble && legacyBub != null && !legacyBub.isCapturing) {
                legacyBub.ensureCrispBitmap(
                    src = src,
                    w = width,
                    h = height,
                    padPx = bubblePadPx,
                    ox = ox,
                    oy = oy,
                    clearColor = windowClearColor,
                    dirty = wasDirty
                )
            } else {
                null
            }
            backdropDirty = false
            if (blurred != null) {
                val save = canvas.save()
                canvas.clipPath(shapePath)

                // Layer 2: Blurred container glass
                canvas.drawBitmap(blurred, null, rectF, legacy.drawPaint)
                if (Color.alpha(glassTintColor) > 0) {
                    canvas.drawPath(shapePath, glassTintPaint)
                }

                // Layer 3: Localized magnified backdrop inside moving bubble
                if (hasActiveBubble && crispBubbleBmp != null && legacyBub != null) {
                    buildBubbleClipPath(lens)
                    val zoomScale = 1f + effectiveMag * 0.88f
                    canvas.save()
                    canvas.clipPath(bubbleClipPath)
                    if (zoomScale > 1.001f) {
                        canvas.scale(zoomScale, zoomScale, lens.centerX, lens.centerY)
                    }
                    legacyBub.dstRect.set(
                        -bubblePadPx.toFloat(),
                        -bubblePadPx.toFloat(),
                        w + bubblePadPx.toFloat(),
                        h + bubblePadPx.toFloat()
                    )
                    canvas.drawBitmap(crispBubbleBmp, null, legacyBub.dstRect, legacyBub.drawPaint)
                    canvas.restore()

                    bubbleEdgeSpecPaint.strokeWidth = 1.0f * density
                    bubbleEdgeSpecPaint.color = if (isDark) {
                        Color.argb(46, 255, 255, 255)
                    } else {
                        Color.argb(120, 255, 255, 255)
                    }
                    canvas.drawPath(bubbleClipPath, bubbleEdgeSpecPaint)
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
