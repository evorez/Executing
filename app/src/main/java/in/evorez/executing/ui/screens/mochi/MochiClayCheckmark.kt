package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor

@Immutable
data class MochiPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val claySurface: Color,
    val clayElevated: Color,
    val clayWell: Color,
    val claySoftLavender: Color,
    val clayHighlight: Color,
    val clayInnerShadow: Color,
    val clayDropShadow: Color,
    val cardBorder: Color,
    val navBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val purpleTop: Color,
    val purpleBottom: Color,
    val purpleSoft: Color,
    val mint: Color,
    val mintSoft: Color,
    val flameOrange: Color,
    val flameGold: Color,
    val sky: Color,
    val rose: Color,
    val gold: Color,
    val divider: Color
)

fun buildMochiPalette(
    darkMode: Boolean,
    accentOverride: Color? = null
): MochiPalette {
    val purpleBottom = accentOverride ?: if (darkMode) Color(0xFF9E7EFF) else Color(0xFF8B68DF)
    val purpleTop = if (accentOverride != null) {
        lerp(accentOverride, Color.White, if (darkMode) 0.22f else 0.26f)
    } else if (darkMode) {
        Color(0xFFB399FF)
    } else {
        Color(0xFFA484EB)
    }

    return if (!darkMode) {
        MochiPalette(
            isDark = false,
            bgTop = Color(0xFFEDE8F4),
            bgMid = Color(0xFFEDE8F4),
            bgBottom = Color(0xFFEDE8F4),
            claySurface = Color(0xFFF6F3FA),
            clayElevated = Color(0xFFF6F3FA),
            clayWell = Color(0xFFE5DEF0),
            claySoftLavender = Color(0xFFDCCBF7),
            clayHighlight = Color(0xFFFFFFFF),
            clayInnerShadow = Color(0xFFD0C3E6),
            clayDropShadow = Color(0xFF7B64AD).copy(alpha = 0.34f),
            cardBorder = Color(0xFFFFFFFF).copy(alpha = 0.96f),
            navBg = Color(0xFFF6F3FA),
            inkPrimary = Color(0xFF1D1B26),
            inkSecondary = Color(0xFF6B6580),
            inkMuted = Color(0xFF8C85A1),
            purpleTop = purpleTop,
            purpleBottom = purpleBottom,
            purpleSoft = purpleBottom.copy(alpha = 0.14f),
            mint = Color(0xFF34C77B),
            mintSoft = Color(0xFFDDF8EA),
            flameOrange = Color(0xFFFF8838),
            flameGold = Color(0xFFFFC247),
            sky = Color(0xFF56A8FF),
            rose = Color(0xFFF26B9A),
            gold = Color(0xFFFFC13B),
            divider = Color(0xFFE2DAEE)
        )
    } else {
        MochiPalette(
            isDark = true,
            bgTop = Color(0xFF141024),
            bgMid = Color(0xFF18132C),
            bgBottom = Color(0xFF1E1736),
            claySurface = Color(0xFF241D40),
            clayElevated = Color(0xFF2D244F),
            clayWell = Color(0xFF17122B),
            claySoftLavender = Color(0xFF2F2654),
            clayHighlight = Color(0xFFFFFFFF).copy(alpha = 0.14f),
            clayInnerShadow = Color(0xFF0A0716).copy(alpha = 0.55f),
            clayDropShadow = Color(0xFF06040D).copy(alpha = 0.55f),
            cardBorder = Color(0xFF473B75),
            navBg = Color(0xFF201A38),
            inkPrimary = Color(0xFFF7F4FF),
            inkSecondary = Color(0xFFC7BCE6),
            inkMuted = Color(0xFF9084B5),
            purpleTop = purpleTop,
            purpleBottom = purpleBottom,
            purpleSoft = purpleBottom.copy(alpha = 0.22f),
            mint = Color(0xFF45D98B),
            mintSoft = Color(0xFF173D2D),
            flameOrange = Color(0xFFFF9B54),
            flameGold = Color(0xFFFFCD5E),
            sky = Color(0xFF6AB4FF),
            rose = Color(0xFFFF7DA8),
            gold = Color(0xFFFFCE54),
            divider = Color(0xFF372D5C)
        )
    }
}

val LocalMochiColors = compositionLocalOf { buildMochiPalette(false) }
val LocalMochiBottomClearance = compositionLocalOf { 112.dp }

@Composable
fun MochiBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    if (resolved.liteMode || !resolved.illustrationsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgTop)
        ) {
            content()
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgTop)
    ) {
        if (!palette.isDark) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.20f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.20f, size.height * 0.08f)
                )
            }
        }
        content()
    }
}

/**
 * Core MOCHI 3D claymorphism surface:
 * - Soft ambient outer drop shadow
 * - Top-left pearl-white clay specular highlight
 * - Subtle bottom-right inner bevel shading
 * - Tactile squishy spring press feedback when clickable
 * - Clean flat fallback when Lite Mode is active
 */
@Composable
fun MochiClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = true,
    tinted: Color? = null,
    selectedBorder: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val reduced = resolved.reducedMotion
    val lite = resolved.liteMode
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val pressed = interactionSource?.collectIsPressedAsState()?.value == true
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.97f else 1f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = 0.62f,
            stiffness = 480f
        ),
        label = "mochiClayPress"
    )

    val fillColor = tinted ?: if (elevated) palette.clayElevated else palette.claySurface
    val glassActive = !lite && resolved.glassEnabled
    val alphaScale = if (glassActive) resolved.effectiveTransparency.coerceIn(0.62f, 0.98f) else 1f
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenStrength = if (glassActive) (0.60f + 0.40f * blurNorm) * resolved.effectiveGlassIntensity else 0.35f

    val fillBrush = if (lite || !palette.isDark) {
        Brush.verticalGradient(listOf(fillColor, fillColor))
    } else {
        Brush.linearGradient(
            colors = listOf(
                fillColor.copy(alpha = alphaScale),
                fillColor.copy(alpha = (0.90f * alphaScale).coerceIn(0.54f, 0.96f))
            )
        )
    }

    val borderStroke = when {
        selectedBorder -> BorderStroke(1.6.dp, palette.purpleBottom)
        lite -> BorderStroke(1.dp, palette.clayHighlight.copy(alpha = 0.85f))
        else -> BorderStroke(
            width = 1.5.dp,
            brush = Brush.verticalGradient(
                listOf(
                    palette.clayHighlight.copy(alpha = if (palette.isDark) 0.28f else 1f),
                    palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.16f else 0.28f)
                )
            )
        )
    }

    Column(
        modifier = modifier
            .then(
                if (pressScale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                        clip = false
                    }
                } else Modifier
            )
            .then(
                if (!lite && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = cornerRadius,
                        elevation = if (elevated) 10.dp else 7.dp,
                        shadowColor = palette.clayDropShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx()
                        if (!palette.isDark) {
                            // Crisp white top-edge highlight + soft pearl clay pillow dome sheen
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.clayHighlight.copy(alpha = 0.94f * sheenStrength),
                                        palette.clayHighlight.copy(alpha = 0f)
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.42f
                                ),
                                cornerRadius = CornerRadius(rPx, rPx)
                            )
                        }
                        // Bottom inner bevel shading inside clay rim
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.28f else 0.30f)
                                ),
                                startY = size.height * 0.66f,
                                endY = size.height
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(borderStroke, shape)
            .then(
                if (onClick != null && interactionSource != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(padding),
        content = content
    )
}

/**
 * Recessed pastel lavender clay well for inputs, progress tracks, and pill containers.
 */
@Composable
fun MochiClayWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalMochiColors.current
    val lite = ExecutingTheme.resolved.liteMode
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.clayWell)
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.35f else 0.40f),
                                    palette.clayInnerShadow.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = size.height * 0.42f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(
                width = 0.8.dp,
                color = if (lite) palette.divider else palette.clayHighlight.copy(alpha = if (palette.isDark) 0.08f else 0.70f),
                shape = shape
            )
            .padding(padding),
        content = content
    )
}

/**
 * Squishy purple gradient 3D clay CTA button with spring compression & elastic release.
 */
@Composable
fun MochiClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    secondary: Boolean = false,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val reduced = resolved.reducedMotion
    val lite = resolved.liteMode
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) 0.955f else 1f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = 0.56f,
            stiffness = 500f
        ),
        label = "mochiBtnSquish"
    )
    val shape = RoundedCornerShape(999.dp)

    val bgBrush = when {
        secondary -> Brush.verticalGradient(listOf(palette.clayElevated, palette.claySurface))
        lite -> Brush.verticalGradient(listOf(palette.purpleBottom, palette.purpleBottom))
        else -> Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))
    }
    val textColor = if (secondary) palette.inkPrimary else resolveAccentOnColor(palette.purpleBottom)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .then(
                if (!lite && resolved.shadowsEnabled && enabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = 999.dp,
                        elevation = if (secondary) 6.dp else 10.dp,
                        shadowColor = if (secondary) palette.clayDropShadow else palette.purpleBottom.copy(alpha = 0.36f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgBrush)
            .then(
                if (!lite && !secondary) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = size.height * 0.48f
                            ),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                } else Modifier
            )
            .border(
                width = 1.dp,
                color = if (secondary) palette.divider else Color.White.copy(alpha = 0.28f),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leadingContent?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = textColor
            )
        }
    }
}

/**
 * Tactile circular clay checkmark with bounce animation on completion.
 */
@Composable
fun MochiClayCheckmark(
    checked: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val policy = ExecutingTheme.motionPolicy
    val haptics = LocalExecutingHaptics.current
    val reduced = policy.isOff || resolved.reducedMotion
    val lite = resolved.liteMode

    var previousChecked by remember { mutableStateOf(checked) }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(checked, reduced) {
        val newlyCompleted = !previousChecked && checked
        previousChecked = checked
        if (newlyCompleted && !reduced) {
            val tokens = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.tokensFor(policy)
            popScale.snapTo(0.84f)
            popScale.animateTo(
                targetValue = tokens.completionPulseScale,
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.bounceSpring(policy)
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.pressSpring(policy)
            )
        } else {
            popScale.snapTo(1f)
        }
    }
    val checkDrawProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.componentSpec(policy),
        label = "mochiCheckDraw"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
                alpha = if (enabled) 1f else 0.42f
            }
            .then(
                if (!lite && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = 999.dp,
                        elevation = if (checked) 8.dp else 6.dp,
                        shadowColor = if (checked) palette.mint.copy(alpha = 0.42f) else palette.clayDropShadow
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(
                if (checked) {
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF66E493), palette.mint, Color(0xFF21A85B)),
                        center = Offset(30f, 24f),
                        radius = 120f
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(palette.clayElevated, palette.clayWell)
                    )
                }
            )
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        // Top white clay specular highlight arc on check circles
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (checked) 0.38f else 0.85f),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = this.size.height * 0.52f
                            ),
                            cornerRadius = CornerRadius(this.size.width / 2f, this.size.height / 2f)
                        )
                    }
                } else Modifier
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (checked) 0.65f else 0.95f),
                        if (checked) palette.mint.copy(alpha = 0.6f) else palette.clayInnerShadow.copy(alpha = 0.72f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(enabled = enabled) {
                if (checked) haptics.buttonPress() else haptics.habitComplete()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        if (checked || checkDrawProgress > 0.01f) {
            Canvas(modifier = Modifier.size(size * 0.56f)) {
                val path = Path().apply {
                    moveTo(this@Canvas.size.width * 0.16f, this@Canvas.size.height * 0.52f)
                    lineTo(this@Canvas.size.width * 0.42f, this@Canvas.size.height * 0.78f)
                    lineTo(this@Canvas.size.width * 0.86f, this@Canvas.size.height * 0.24f)
                }
                val measure = PathMeasure()
                measure.setPath(path, false)
                val outPath = Path()
                measure.getSegment(0f, measure.length * checkDrawProgress, outPath, true)
                drawPath(
                    path = outPath,
                    color = Color.White,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * Elastic animated claymorphism progress bar with glossy specular highlight.
 */
@Composable
fun MochiClayProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 13.dp
) {
    val palette = LocalMochiColors.current
    val policy = ExecutingTheme.motionPolicy
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.bounceSpring(policy),
        label = "mochiProgress"
    )
    val trackShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(palette.clayWell)
            .border(0.7.dp, palette.divider, trackShape)
            .padding(1.5.dp)
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.06f))
                    .fillMaxHeight()
                    .clip(trackShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.purpleTop, palette.purpleBottom)
                        )
                    )
                    .then(
                        if (!ExecutingTheme.resolved.liteMode) {
                            Modifier.drawBehind {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.34f),
                                    topLeft = Offset(size.width * 0.06f, size.height * 0.14f),
                                    size = Size(size.width * 0.88f, size.height * 0.28f),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                )
                            }
                        } else Modifier
                    )
            )
        }
    }
}

/**
 * Original 3D clay-style category icon tiles matching the reference aesthetic.
 */
@Composable
fun MochiClayIcon3D(
    iconKey: String,
    category: String = "",
    size: Dp = 44.dp,
    selected: Boolean = false,
    habitName: String = "",
    emoji: String = "",
    colorKey: String = "",
    customColorHex: Long? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val lite = resolved.liteMode
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    val kind = when {
        "calendar" in k || "total" in k -> "calendar"
        "target" in k || "goal" in k -> "target"
        "done_green" in k -> "done_green"
        "water" in k || "hydrat" in k || "drink" in k -> "water"
        "read" in k || "book" in k || "study" in k || "recall" in k -> "book"
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k || "movement" in k -> "workout"
        "medit" in k || "mind" in k || "breath" in k || "health" in k || "sun" in k -> "medit"
        "code" in k || "dev" in k || "build" in k || "deep" in k || "work" in k -> "code"
        "sleep" in k || "night" in k || "rest" in k || "moon" in k -> "sleep"
        "journal" in k || "write" in k || "note" in k || "edit" in k -> "journal"
        "focus" in k || "bolt" in k || "energy" in k -> "focus"
        "block" in k || "avoid" in k || "quit" in k -> "block"
        else -> "check"
    }

    val customTint = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
        colorKey = colorKey,
        customColorHex = customColorHex,
        isDark = palette.isDark
    )
    val tileTint = if (customTint != null) {
        customTint.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
    } else when (kind) {
        "calendar" -> if (palette.isDark) Color(0xFF2E254D) else Color(0xFFEEE8FF)
        "target" -> if (palette.isDark) Color(0xFF2E254D) else Color(0xFFEEE8FF)
        "done_green" -> if (palette.isDark) Color(0xFF1F382B) else Color(0xFFE7F7ED)
        "book" -> if (palette.isDark) Color(0xFF1F382B) else Color(0xFFE7F7ED)
        "workout" -> if (palette.isDark) Color(0xFF1E3247) else Color(0xFFE8F2FF)
        "water" -> if (palette.isDark) Color(0xFF1B354D) else Color(0xFFE5F4FF)
        "medit" -> if (palette.isDark) Color(0xFF3A2E1A) else Color(0xFFFFF4DC)
        "code" -> if (palette.isDark) Color(0xFF2E254D) else Color(0xFFEEE8FF)
        "sleep" -> if (palette.isDark) Color(0xFF28224A) else Color(0xFFECE9FF)
        "journal" -> if (palette.isDark) Color(0xFF3E2233) else Color(0xFFFFEBF1)
        "focus" -> if (palette.isDark) Color(0xFF38294A) else Color(0xFFF3EBFF)
        "block" -> if (palette.isDark) Color(0xFF3D2129) else Color(0xFFFFE8EE)
        else -> if (palette.isDark) Color(0xFF2B234A) else Color(0xFFF1ECFE)
    }

    val cornerDp = (size.value * 0.32f).dp
    val shape = RoundedCornerShape(cornerDp)
    val iconRes = fluentHabitIconRes(iconKey, category, habitName)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (!lite && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = cornerDp,
                        elevation = 8.dp,
                        shadowColor = palette.clayDropShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        tileTint,
                        tileTint.copy(alpha = 0.92f)
                    )
                )
            )
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        val rPx = cornerDp.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.72f),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = this.size.height * 0.45f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(
                width = if (selected) 2.dp else 1.35.dp,
                brush = if (selected) {
                    Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.20f else 0.98f),
                            palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.18f else 0.32f)
                        )
                    )
                },
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (emoji.isNotBlank()) {
            androidx.compose.material3.Text(
                text = emoji,
                fontSize = (size.value * 0.50f).sp
            )
        } else {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.68f)
            )
        }
    }
}

/**
 * 3D Clay Checkmark Logo from the Launch screen in the reference.
 */
