package com.executing.app.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.ui.theme.ExecutingTokens
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlin.math.roundToInt
import kotlin.random.Random

/** Backdrop recorded from the non-floating content. Glass siblings sample it without feedback. */
private data class BackdropSource(
    val slot: LayerSlot,
    val enabled: Boolean,
)

private val LocalBackdropSource = staticCompositionLocalOf<BackdropSource?> { null }
private class LayerSlot {
    var layer: GraphicsLayer? = null
    var originInRoot: Offset = Offset.Zero
}

@Composable
fun rememberEffectiveGlassQuality(
    settings: UiSettings?,
    onMeasured: (String) -> Unit,
): String {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val requested = settings?.glassQuality ?: GlassQuality.AUTO
    val effectsEnabled = settings?.glassEffectsEnabled ?: true
    var resumed by remember { mutableStateOf(true) }
    var detected by remember { mutableStateOf(settings?.autoResolvedQuality ?: GlassQuality.FULL) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            resumed = event != Lifecycle.Event.ON_PAUSE && event != Lifecycle.Event.ON_STOP
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        settings?.glassQuality,
        settings?.glassEffectsEnabled,
        settings?.autoQualityMeasured,
        settings?.autoResolvedQuality,
    ) {
        val current = settings ?: return@LaunchedEffect
        if (!current.glassEffectsEnabled) {
            detected = GlassQuality.OFF
            return@LaunchedEffect
        }
        if (current.glassQuality != GlassQuality.AUTO) {
            detected = current.glassQuality
            return@LaunchedEffect
        }
        val capability = GlassQuality.automaticCapability(Build.VERSION.SDK_INT)
        if (capability == GlassQuality.LITE) {
            detected = GlassQuality.LITE
            if (!current.autoQualityMeasured || current.autoResolvedQuality != GlassQuality.LITE) {
                onMeasured(GlassQuality.LITE)
            }
            return@LaunchedEffect
        }
        if (current.autoQualityMeasured) {
            detected = current.autoResolvedQuality
            return@LaunchedEffect
        }
        detected = GlassQuality.FULL
        // Warm composition, font and bitmap caches before sampling real frame pacing.
        repeat(24) { withFrameNanos { } }
        var previous = 0L
        var samples = 0
        var slowFrames = 0
        repeat(45) {
            withFrameNanos { now ->
                if (resumed) {
                    if (previous != 0L) {
                        val frameMillis = (now - previous) / 1_000_000f
                        if (frameMillis > 20.5f) slowFrames++
                        samples++
                    }
                    previous = now
                } else {
                    previous = 0L
                }
            }
        }
        val result = if (samples >= 20 && slowFrames * 100 >= samples * 30) {
            GlassQuality.LITE
        } else {
            GlassQuality.FULL
        }
        detected = result
        onMeasured(result)
        if (result == GlassQuality.LITE) {
            Toast.makeText(
                context,
                "Lite glass enabled for smoother performance. You can override it in Customize.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    return when {
        settings == null -> GlassQuality.FULL
        !effectsEnabled -> GlassQuality.OFF
        requested == GlassQuality.OFF -> GlassQuality.OFF
        requested != GlassQuality.AUTO -> requested
        settings.autoQualityMeasured -> settings.autoResolvedQuality
        else -> detected
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/** Static radial ambient glow. No large animated blur filters are used. */
@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
    glowEnabled: Boolean = true,
) {
    val accent = tokens.accent
    val evorez = tokens.theme == com.executing.app.core.UiTheme.EVOREZ_DARK ||
        (tokens.theme == com.executing.app.core.UiTheme.AUTO && tokens.isDark)
    val secondary = if (tokens.isDark) EvoTokens.AmbientDarkSecondary else EvoTokens.AmbientLightSecondary
    val tertiary = if (tokens.isDark) EvoTokens.AmbientDarkTertiary else EvoTokens.AmbientLightTertiary
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
            .drawWithCache {
                val glowAlpha = if (tokens.isDark) 0.16f else 0.20f
                onDrawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(tokens.backgroundTop, tokens.background),
                            startY = 0f,
                            endY = size.height,
                        ),
                    )
                    if (!glowEnabled) return@onDrawBehind
                    if (evorez) {
                        // Neutral, near-black ambience: red belongs to actions and active
                        // labels, not a brown/red wash across every graphite card.
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.035f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.92f, 0f),
                                radius = size.maxDimension * 0.58f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    EvoTokens.AmbientNeutralGlow.copy(alpha = 0.20f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.08f, size.height * 0.82f),
                                radius = size.maxDimension * 0.52f,
                            ),
                        )
                    } else if (tokens.isDark) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.06f),
                                radius = size.maxDimension * 0.62f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.11f), Color.Transparent),
                                center = Offset(size.width * 0.05f, size.height * 0.46f),
                                radius = size.maxDimension * 0.58f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(tertiary.copy(alpha = 0.09f), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.92f),
                                radius = size.maxDimension * 0.52f,
                            ),
                        )
                    } else {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.12f), Color.Transparent),
                                center = Offset(size.width * 0.95f, 0f),
                                radius = size.maxDimension * 0.70f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(0f, size.height * 0.72f),
                                radius = size.maxDimension * 0.72f,
                            ),
                        )
                    }
                }
            }
            .fineNoise(if (evorez) 0f else tokens.glass.noise),
    )
}

/**
 * Records normal content once so floating glass siblings can sample a cropped copy.
 * This is a real backdrop blur on API 31+, not a blur of each card.
 */
@Composable
fun GlassBackdropHost(
    captureEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
    floating: @Composable BoxScope.() -> Unit,
) {
    val slot = remember { LayerSlot() }
    val backdrop = remember(slot, captureEnabled) { BackdropSource(slot, captureEnabled) }
    Box(modifier = modifier.fillMaxSize()) {
        // FIX PASS 2 / Step 0A: this recorder must wrap the actual content. The previous
        // implementation recorded an empty sibling, so every pill sampled transparency and
        // the sharp, unblurred screen remained visible through the tint.
        Box(
            Modifier
                .drawWithCache {
                    val layer = slot.layer ?: obtainGraphicsLayer().also { slot.layer = it }
                    onDrawWithContent {
                        val hardwareAccelerated = drawContext.canvas.nativeCanvas.isHardwareAccelerated
                        if (captureEnabled && hardwareAccelerated && size.width > 0f && size.height > 0f) {
                            val recorded = runCatching {
                                layer.record(
                                    density = this,
                                    layoutDirection = layoutDirection,
                                    size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                ) { this@onDrawWithContent.drawContent() }
                            }
                            if (recorded.isSuccess) drawLayer(layer) else drawContent()
                        } else {
                            drawContent()
                        }
                    }
                }
                .onGloballyPositioned { coordinates ->
                    slot.originInRoot = coordinates.positionInRoot()
                },
        ) {
            // Content must not sample the very layer that contains it. Floating siblings
            // receive the source below; in-content cards keep their cheap non-backdrop glass.
            androidx.compose.runtime.CompositionLocalProvider(
                LocalBackdropSource provides null,
            ) {
                content()
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalBackdropSource provides backdrop,
        ) {
            Box(Modifier.fillMaxSize()) { floating() }
        }
    }
}

/** Real backdrop glass for the small set of floating layers allowed by the design budget. */
@Composable
fun Modifier.floatingGlass(
    shape: Shape,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
    lens: Boolean = true,
): Modifier {
    val slot = remember { LayerSlot() }
    val source = LocalBackdropSource.current
    val bounds = remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val radiusPx = with(density) { tokens.glass.blurRadiusDp.dp.toPx() }.coerceAtLeast(0.1f)
    val borderColor = if (tokens.isDark) Color.White else Color.Black
    val rim = tokens.glass.rimBrightness.coerceIn(0f, 1f)
    val tintAmount = tokens.glass.tintAlpha.coerceIn(0f, 1f)
    val tint = when {
        tintAmount <= 0.001f -> Color.Transparent
        tokens.isDark -> EvoTokens.GlassDarkTint.copy(
            alpha = (tintAmount * 0.55f).coerceIn(0.16f, 0.50f),
        )
        else -> Color.White.copy(
            alpha = (0.62f + tintAmount * 0.25f).coerceIn(0.65f, 0.86f),
        )
    }
    val shadowAlpha = if (tokens.isDark) 0.46f else 0.24f
    return this
        .graphicsLayer {
            if (tokens.glass.isTranslucent) {
                shadowElevation = if (tokens.isDark) 14.dp.toPx() else 8.dp.toPx()
                this.shape = shape
                ambientShadowColor = Color.Black.copy(alpha = shadowAlpha)
                spotShadowColor = Color.Black.copy(alpha = shadowAlpha)
            }
            clip = false
        }
        .clip(shape)
        .onGloballyPositioned { coordinates ->
            bounds.value = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
        }
        .drawWithCache {
            val layer = slot.layer ?: obtainGraphicsLayer().also { slot.layer = it }
            val grain = buildGrainPaint(tokens.glass.noise)
            val canBlur = tokens.glass.realBlur && source?.enabled == true && Build.VERSION.SDK_INT >= 31
            val effect = if (canBlur) {
                buildGlassRenderEffect(
                    radiusPx = radiusPx,
                    saturation = tokens.glass.saturation,
                    refraction = if (lens) tokens.glass.refraction else 0f,
                    width = size.width,
                    height = size.height,
                )
            } else {
                null
            }
            onDrawWithContent {
                val hardwareAccelerated = drawContext.canvas.nativeCanvas.isHardwareAccelerated
                if (!tokens.glass.isTranslucent) {
                    drawRect(color = tokens.surface)
                    drawContent()
                    drawRect(
                        color = tokens.hairline,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    return@onDrawWithContent
                }
                val rect = bounds.value
                val backdrop = source?.slot?.layer
                val origin = source?.slot?.originInRoot ?: Offset.Zero
                if (hardwareAccelerated && effect != null && source?.enabled == true && backdrop != null &&
                    rect != null && rect.width > 0f && rect.height > 0f
                ) {
                    val localRect = rect.translate(-origin.x, -origin.y)
                    layer.renderEffect = effect
                    val recorded = runCatching {
                        layer.record(
                            density = this,
                            layoutDirection = layoutDirection,
                            size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        ) {
                            drawContext.canvas.save()
                            drawContext.canvas.translate(-localRect.left, -localRect.top)
                            drawLayer(backdrop)
                            drawContext.canvas.restore()
                        }
                    }
                    if (recorded.isSuccess) drawLayer(layer) else drawFallbackGlass(tokens)
                } else {
                    drawFallbackGlass(tokens)
                }
                if (tint.alpha > 0f) drawRect(color = tint)
                if (grain != null) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, grain)
                    }
                }
                if (rim > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f * rim),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f,
                        ),
                    )
                }
                drawContent()
                if (rim > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                borderColor.copy(alpha = 0.56f * rim),
                                borderColor.copy(alpha = 0.08f * rim),
                                borderColor.copy(alpha = 0.16f * rim),
                            ),
                        ),
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                }
            }
        }
}

private fun buildGrainPaint(alpha: Float): Paint? {
    if (alpha <= 0.001f) return null
    val random = Random(73_119)
    val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(64 * 64) { index ->
        val value = 110 + random.nextInt(55)
        android.graphics.Color.argb(255, value, value, value)
    }
    bitmap.setPixels(pixels, 0, 64, 0, 0, 64, 64)
    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        this.alpha = (alpha.coerceIn(0f, 0.08f) * 255).roundToInt()
    }
}

private fun ContentDrawScope.drawFallbackGlass(tokens: ExecutingTokens) {
    drawRect(
        brush = Brush.linearGradient(
            colors = if (tokens.isDark) {
                listOf(Color.White.copy(alpha = 0.095f), Color.White.copy(alpha = 0.035f))
            } else {
                listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.70f))
            },
        ),
    )
}

/** L1: quiet inline/chip surface. */
@Composable
fun Modifier.l1Glass(
    shape: Shape,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
): Modifier = fakeGlass(shape, tokens, intensity = 0.62f)

/** L2: card surface; cheap fake glass, never per-card backdrop blur. */
@Composable
fun Modifier.l2Glass(
    shape: Shape,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
): Modifier = fakeGlass(shape, tokens, intensity = 1f)

/** L3: floating navigation/header/sheet surface; real backdrop blur within the layer budget. */
@Composable
fun Modifier.l3Glass(
    shape: Shape,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
    lens: Boolean = true,
): Modifier = floatingGlass(shape, tokens, lens)

/** Inexpensive card treatment: gradient, hairline and top highlight, never a backdrop blur. */
@Composable
fun Modifier.fakeGlass(
    shape: Shape,
    tokens: ExecutingTokens = LocalExecutingTokens.current,
    intensity: Float = 1f,
): Modifier {
    if (!tokens.glass.isTranslucent) {
        return this
            .background(tokens.surface, shape)
            .border(1.dp, tokens.hairline, shape)
    }
    val amount = intensity.coerceIn(0.35f, 1f)
    val top = if (tokens.isDark) {
        Color.White.copy(alpha = 0.11f * amount)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    return this
        .background(
            Brush.linearGradient(
                tokens.surfaceGradient.map { it.copy(alpha = it.alpha * amount) },
            ),
            shape,
        )
        .border(1.dp, tokens.hairline.copy(alpha = tokens.hairline.alpha * amount), shape)
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(top, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.22f,
                ),
            )
        }
}

/** Deterministic fine noise to suppress gradient banding without bitmap assets. */
fun Modifier.fineNoise(alpha: Float): Modifier = drawWithCache {
    val paint = buildGrainPaint(alpha)
    if (paint == null) {
        onDrawWithContent { drawContent() }
    } else {
        onDrawWithContent {
            drawContent()
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
            }
        }
    }
}

/** A non-consuming press observer: callers keep their normal clickable/toggle semantics. */
@Composable
fun Modifier.pressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    var pressed by remember { mutableStateOf(false) }
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = tween(if (reduced) 0 else 120),
        label = "press-scale",
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pressed = false
                }
            }
        }
}

private fun buildGlassRenderEffect(
    radiusPx: Float,
    saturation: Float,
    refraction: Float,
    width: Float,
    height: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val blur = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
    val saturated = if (saturation == 1f) {
        blur
    } else {
        val matrix = ColorMatrix().apply { setSaturation(saturation) }
        RenderEffect.createChainEffect(
            RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)),
            blur,
        )
    }
    val refracted = if (
        Build.VERSION.SDK_INT >= 33 && refraction > 0.01f && width > 0f && height > 0f
    ) {
        val shader = RuntimeShader(LENS_SHADER)
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("strength", refraction)
        val lens = RenderEffect.createRuntimeShaderEffect(shader, "content")
        RenderEffect.createChainEffect(lens, saturated)
    } else {
        saturated
    }
    refracted.asComposeRenderEffect()
}.getOrNull()

private const val LENS_SHADER = """
uniform float2 size;
uniform float strength;
uniform shader content;
half4 main(float2 coord) {
    float2 center = size * 0.5;
    float2 delta = coord - center;
    float radius = max(length(center), 1.0);
    float edge = smoothstep(0.56, 1.0, length(delta) / radius);
    float2 direction = delta / max(length(delta), 0.001);
    float2 refracted = coord + direction * edge * strength * 14.0;
    return content.eval(refracted);
}
"""
