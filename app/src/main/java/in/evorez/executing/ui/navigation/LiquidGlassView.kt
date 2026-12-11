package `in`.evorez.executing.ui.navigation

import android.content.Context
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

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    @RequiresApi(Build.VERSION_CODES.S)
    private class Api31Renderer {
        val blurNode = RenderNode("LiquidGlassSurface")
        var isRecording = false
        var cachedBlurSatEffect: RenderEffect? = null
        var lastRadiusPx = -1f
        var lastSaturation = -1f
        private var liquidShader: RuntimeShader? = null
        private var shaderFailed = false

        fun ensureBlurSatEffect(radiusPx: Float, saturation: Float): RenderEffect {
            val existing = cachedBlurSatEffect
            if (existing != null && radiusPx == lastRadiusPx && saturation == lastSaturation) {
                return existing
            }
            val blurFx = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            val cm = ColorMatrix().apply { setSaturation(saturation) }
            val satFx = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
            return RenderEffect.createChainEffect(blurFx, satFx).also {
                cachedBlurSatEffect = it
                lastRadiusPx = radiusPx
                lastSaturation = saturation
            }
        }

        fun ensureEffect(
            radiusPx: Float,
            saturation: Float,
            rectL: Float,
            rectT: Float,
            rectR: Float,
            rectB: Float,
            cornerPx: Float,
            maxW: Float,
            maxH: Float,
            bezelPx: Float,
            refractPx: Float,
            dispersionPx: Float,
            tintColor: Int,
            isDark: Boolean
        ): Pair<RenderEffect, Boolean> {
            val blurSatFx = ensureBlurSatEffect(radiusPx, saturation)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shaderFailed) {
                return blurSatFx to false
            }
            return try {
                val shader = liquidShader ?: RuntimeShader(LIQUID_GLASS_AGSL).also { liquidShader = it }
                shader.setFloatUniform("uRect", rectL, rectT, rectR, rectB)
                shader.setFloatUniform("uMaxBounds", maxW.coerceAtLeast(1f), maxH.coerceAtLeast(1f))
                shader.setFloatUniform("uCornerRadius", cornerPx)
                shader.setFloatUniform("uBezelWidth", bezelPx)
                shader.setFloatUniform("uRefractStrength", refractPx)
                shader.setFloatUniform("uDispersion", dispersionPx)
                shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
                shader.setFloatUniform(
                    "uTint",
                    Color.red(tintColor) / 255f,
                    Color.green(tintColor) / 255f,
                    Color.blue(tintColor) / 255f,
                    Color.alpha(tintColor) / 255f
                )
                shader.setFloatUniform("uRimSpecAlpha", if (isDark) 0.28f else 0.42f)
                shader.setFloatUniform("uCoreSoftenPx", radiusPx * 0.36f)
                val liquidFx = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
                RenderEffect.createChainEffect(liquidFx, blurSatFx) to true
            } catch (_: Throwable) {
                shaderFailed = true
                blurSatFx to false
            }
        }

        companion object {
            private const val LIQUID_GLASS_AGSL = """
                uniform shader backdrop;
                uniform float4 uRect;
                uniform float2 uMaxBounds;
                uniform float uCornerRadius;
                uniform float uBezelWidth;
                uniform float uRefractStrength;
                uniform float uDispersion;
                uniform float uIsDark;
                uniform float4 uTint;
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
                    if (sd > 2.0) {
                        return half4(backdrop.eval(clamp(fragCoord, float2(0.0), uMaxBounds)));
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
                        refracted = mix(refracted, avgCore, half(0.45 * coreMask));
                    }

                    half3 glassColor = mix(refracted, half3(uTint.rgb), half(uTint.a));

                    float innerBounce = pow(t, 1.45) * (1.0 - pow(t, 3.2));
                    glassColor += half3(innerBounce * (uIsDark > 0.5 ? 0.055 : 0.085));

                    float diagTopLeft = clamp(-n.x * 0.52 - n.y * 0.85, 0.0, 1.0);
                    float diagBotRight = clamp(n.x * 0.52 + n.y * 0.85, 0.0, 1.0);
                    float rimMask = pow(t, 3.0);
                    float specular = rimMask * (pow(diagTopLeft, 1.45) + pow(diagBotRight, 1.8) * 0.62) * uRimSpecAlpha;
                    glassColor += half3(specular);

                    return half4(clamp(glassColor, half3(0.0), half3(1.0)), half(1.0));
                }
            """
        }
    }

    private val api31Renderer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Api31Renderer() else null
    private var sourceLayout: BackdropSourceLayout? = null
    private var blurRadiusDp = 22f
    private var saturationBoost = 1.62f
    private var cornerDp = 999f // full capsule pill
    private var isDark = true
    private var liveTintColor = Color.argb(128, 0x16, 0x16, 0x1C)
    private var fallbackFillColor = Color.argb(236, 0x1C, 0x1C, 0x1E)
    private var windowClearColor = Color.BLACK
    private var rimColor = Color.argb(0x38, 255, 255, 255)
    private var specTopColor = Color.argb(140, 255, 255, 255)
    private var specBotColor = Color.argb(74, 255, 255, 255)

    private val srcLoc = IntArray(2)
    private val selfLoc = IntArray(2)
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shapePath = Path()
    private val rectF = RectF()

    private val preDrawListener = ViewTreeObserver.OnPreDrawListener {
        val src = sourceLayout
        if (isActiveBlur() && isShown && src != null) {
            src.getLocationInWindow(srcLoc)
            getLocationInWindow(selfLoc)
            val dx = selfLoc[0] - srcLoc[0]
            val dy = selfLoc[1] - srcLoc[1]
            if (dx != lastX || dy != lastY) {
                lastX = dx
                lastY = dy
                invalidate()
            }
        }
        true
    }

    init {
        setWillNotDraw(false)
    }

    fun isActiveBlur() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && sourceLayout != null

    fun attachGlass(
        source: BackdropSourceLayout,
        isDarkTheme: Boolean = true,
        cornerRadiusDp: Float = 999f,
        blurDp: Float = 22f
    ) {
        sourceLayout?.unregisterObserver(this)
        sourceLayout = source
        isDark = isDarkTheme
        cornerDp = cornerRadiusDp
        blurRadiusDp = blurDp

        if (isDarkTheme) {
            liveTintColor = Color.argb(128, 0x16, 0x16, 0x1C)
            fallbackFillColor = Color.argb(236, 0x1C, 0x1C, 0x1E)
            windowClearColor = Color.BLACK
            rimColor = Color.argb(0x38, 255, 255, 255)
            specTopColor = Color.argb(140, 255, 255, 255)
            specBotColor = Color.argb(74, 255, 255, 255)
        } else {
            liveTintColor = Color.argb(140, 0xFF, 0xFF, 0xFF)
            fallbackFillColor = Color.argb(236, 0xFF, 0xFF, 0xFF)
            windowClearColor = Color.parseColor("#F2F2F7")
            rimColor = Color.argb(0x6E, 255, 255, 255)
            specTopColor = Color.argb(245, 255, 255, 255)
            specBotColor = Color.argb(190, 255, 255, 255)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            source.registerObserver(this)
        }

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
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isActiveBlur()) sourceLayout?.registerObserver(this)
        viewTreeObserver.addOnPreDrawListener(preDrawListener)
    }

    override fun onDetachedFromWindow() {
        if (viewTreeObserver.isAlive) viewTreeObserver.removeOnPreDrawListener(preDrawListener)
        sourceLayout?.unregisterObserver(this)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val density = resources.displayMetrics.density
        val maxR = minOf(w, h) * 0.5f
        val rPx = if (cornerDp >= 900f) maxR else (cornerDp * density).coerceAtMost(maxR)
        rectF.set(0f, 0f, w, h)

        val src = sourceLayout
        val renderer = api31Renderer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            renderer != null && src != null && src.isShown && canvas.isHardwareAccelerated
        ) {
            val srcNode = src.getRenderNode()
            if (srcNode != null && src.width > 0 && src.height > 0 && srcNode.hasDisplayList()) {
                src.getLocationInWindow(srcLoc)
                getLocationInWindow(selfLoc)
                val ox = (selfLoc[0] - srcLoc[0]).toFloat()
                val oy = (selfLoc[1] - srcLoc[1]).toFloat()

                val (effect, usedShaderTint) = renderer.ensureEffect(
                    radiusPx = (blurRadiusDp * density).coerceIn(1f, 160f),
                    saturation = saturationBoost,
                    rectL = ox, rectT = oy, rectR = ox + w, rectB = oy + h,
                    cornerPx = rPx,
                    maxW = (src.width - 1).toFloat(),
                    maxH = (src.height - 1).toFloat(),
                    bezelPx = 12f * density,
                    refractPx = 11.5f * density,
                    dispersionPx = 1.65f * density,
                    tintColor = liveTintColor,
                    isDark = isDark
                )

                val bNode = renderer.blurNode
                if (!renderer.isRecording) {
                    bNode.setPosition(0, 0, src.width, src.height)
                    bNode.translationX = -ox
                    bNode.translationY = -oy
                    val rec = bNode.beginRecording()
                    renderer.isRecording = true
                    try {
                        rec.drawColor(windowClearColor)
                        rec.drawRenderNode(srcNode)
                    } finally {
                        renderer.isRecording = false
                        bNode.endRecording()
                    }
                    bNode.setRenderEffect(effect)
                    if (bNode.hasDisplayList()) {
                        val save = canvas.save()
                        shapePath.reset()
                        shapePath.addRoundRect(rectF, rPx, rPx, Path.Direction.CW)
                        canvas.clipPath(shapePath)
                        canvas.drawRenderNode(bNode)
                        if (!usedShaderTint) {
                            fillPaint.color = liveTintColor
                            canvas.drawRect(rectF, fillPaint)
                        }
                        canvas.restoreToCount(save)
                        return
                    }
                }
            }
        }

        fillPaint.color = fallbackFillColor
        canvas.drawRoundRect(rectF, rPx, rPx, fillPaint)
    }

    override fun onDrawForeground(canvas: Canvas) {
        super.onDrawForeground(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val density = resources.displayMetrics.density
        val strokePx = (0.85f * density).coerceAtLeast(1f)
        val half = strokePx * 0.5f
        rectF.set(half, half, w - half, h - half)
        val maxR = minOf(rectF.width(), rectF.height()) * 0.5f
        val rPx = if (cornerDp >= 900f) maxR else ((cornerDp * density) - half).coerceAtMost(maxR)
        borderPaint.strokeWidth = strokePx
        borderPaint.shader = LinearGradient(
            0f, 0f, w * 0.35f, h,
            intArrayOf(specTopColor, rimColor, specBotColor),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rectF, rPx, rPx, borderPaint)
    }
}
