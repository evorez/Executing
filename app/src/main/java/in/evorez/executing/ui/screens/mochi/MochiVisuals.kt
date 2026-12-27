package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.ExecutingHeaderAvatarButton
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
@Composable
fun MochiClayLogo3D(
    size: Dp = 104.dp,
    animateOnMount: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val scaleX = remember { Animatable(if (animateOnMount && !reduced) 0.78f else 1f) }
    val scaleY = remember { Animatable(if (animateOnMount && !reduced) 1.18f else 1f) }

    LaunchedEffect(animateOnMount, reduced) {
        if (animateOnMount && !reduced) {
            scaleX.animateTo(1.10f, spring(dampingRatio = 0.52f, stiffness = 420f))
            scaleX.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 360f))
        }
    }
    LaunchedEffect(animateOnMount, reduced) {
        if (animateOnMount && !reduced) {
            scaleY.animateTo(0.88f, spring(dampingRatio = 0.52f, stiffness = 420f))
            scaleY.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 360f))
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                this.scaleX = scaleX.value
                this.scaleY = scaleY.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Soft ambient purple floor shadow
        drawOval(
            color = palette.purpleBottom.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.16f, h * 0.84f),
            size = Size(w * 0.68f, h * 0.12f)
        )
        // Plump clay squircle badge
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB59DFF), palette.purpleBottom, Color(0xFF5D3FD3)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.70f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        // Top glossy highlight
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0f))),
            topLeft = Offset(w * 0.20f, h * 0.20f),
            size = Size(w * 0.60f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Embossed white checkmark
        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // 3 playful clay splash ticks (top-right)
        listOf(
            Offset(w * 0.77f, h * 0.12f) to Offset(w * 0.83f, h * 0.04f),
            Offset(w * 0.86f, h * 0.19f) to Offset(w * 0.95f, h * 0.14f),
            Offset(w * 0.89f, h * 0.29f) to Offset(w * 0.96f, h * 0.29f)
        ).forEach { (p0, p1) ->
            drawLine(
                color = palette.purpleBottom.copy(alpha = 0.85f),
                start = p0,
                end = p1,
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 3D Clay Bullseye Target + Arrow (Consistency Hero Card).
 */
@Composable
fun MochiClayTarget3D(
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_bullseye_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * 3D Clay Flame for streak milestones.
 */
@Composable
fun MochiClayFlame3D(
    size: Dp = 24.dp,
    animate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(enabled = animate)
    val pulse = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiFlame")
        inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flameScale"
        ).value
    } else 1f

    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_fire_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
    )
}

/**
 * 3D Golden Clay Trophy on Lavender Pedestal (Completion Celebrations & Achievements).
 */
@Composable
fun MochiClayTrophy3D(
    size: Dp = 112.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val bounce = remember { Animatable(if (animate && !reduced) 0.72f else 1f) }
    LaunchedEffect(animate, reduced) {
        if (animate && !reduced) {
            bounce.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
        }
    }
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Lavender clay pedestal disc
        drawOval(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            topLeft = Offset(w * 0.20f, h * 0.78f),
            size = Size(w * 0.60f, h * 0.14f)
        )
        // Trophy handles
        val handleStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        drawArc(
            color = Color(0xFFF5B731),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        drawArc(
            color = Color(0xFFF5B731),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        // Stem
        drawRoundRect(
            color = Color(0xFFE79F20),
            topLeft = Offset(w * 0.43f, h * 0.60f),
            size = Size(w * 0.14f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Cup body
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.18f)
            cubicTo(w * 0.76f, h * 0.54f, w * 0.64f, h * 0.66f, w * 0.50f, h * 0.66f)
            cubicTo(w * 0.36f, h * 0.66f, w * 0.24f, h * 0.54f, w * 0.24f, h * 0.18f)
            close()
        }
        drawPath(
            cup,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE57D), Color(0xFFF9B82C), Color(0xFFE69415)),
                start = Offset(w * 0.24f, h * 0.18f),
                end = Offset(w * 0.76f, h * 0.66f)
            )
        )
        // Embossed white checkmark on cup
        val check = Path().apply {
            moveTo(w * 0.39f, h * 0.40f)
            lineTo(w * 0.47f, h * 0.49f)
            lineTo(w * 0.63f, h * 0.31f)
        }
        drawPath(
            check,
            color = Color.White,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Playful 3D Clay Alarm Clock (Reminder interfaces).
 */
@Composable
fun MochiClayAlarmClock3D(
    size: Dp = 104.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(enabled = animate)
    val wobble = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiAlarmWobble")
        inf.animateFloat(
            initialValue = -4.5f,
            targetValue = 4.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wobbleDeg"
        ).value
    } else 0f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = wobble }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Twin bells
        drawCircle(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            radius = w * 0.13f,
            center = Offset(w * 0.24f, h * 0.24f)
        )
        drawCircle(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            radius = w * 0.13f,
            center = Offset(w * 0.76f, h * 0.24f)
        )
        // Feet
        drawLine(
            color = palette.purpleBottom,
            start = Offset(w * 0.32f, h * 0.76f),
            end = Offset(w * 0.24f, h * 0.90f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.purpleBottom,
            start = Offset(w * 0.68f, h * 0.76f),
            end = Offset(w * 0.76f, h * 0.90f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        // Outer lavender clay body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.purpleTop, palette.purpleBottom),
                center = Offset(w * 0.36f, h * 0.36f),
                radius = w * 0.55f
            ),
            radius = w * 0.34f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
        // Pearl dial face
        drawCircle(
            color = Color(0xFFFBF9FF),
            radius = w * 0.24f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
        // Hands
        drawLine(
            color = Color(0xFF3E2B85),
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(w * 0.42f, h * 0.41f),
            strokeWidth = w * 0.05f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF3E2B85),
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(w * 0.60f, h * 0.46f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        // Splash ticks
        listOf(
            Offset(w * 0.83f, h * 0.14f) to Offset(w * 0.90f, h * 0.06f),
            Offset(w * 0.90f, h * 0.24f) to Offset(w * 0.98f, h * 0.19f)
        ).forEach { (p0, p1) ->
            drawLine(
                color = palette.purpleBottom.copy(alpha = 0.85f),
                start = p0,
                end = p1,
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Floating 3D Clay Clipboard Illustration (Empty states).
 */
@Composable
fun MochiClayClipboard3D(
    size: Dp = 116.dp,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val floatY = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiClipboardFloat")
        inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatY"
        ).value
    } else 0f

    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_clipboard_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = floatY.dp.toPx() }
    )
}

/**
 * Three bouncing clay dots for loading / launch state.
 */
@Composable
fun MochiBouncingDots(
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp
) {
    val palette = LocalMochiColors.current
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val phase = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiDots")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dotsPhase"
        ).value
    } else 0f

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val offsetDp = if (!shouldAnimate) 0f else {
                val wave = sin(phase - i * 0.9f).coerceAtLeast(0f)
                -wave * 5f
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .offset(y = offsetDp.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == 0) palette.purpleBottom
                        else if (i == 1) palette.purpleTop
                        else palette.purpleTop.copy(alpha = 0.55f)
                    )
            )
        }
    }
}

/**
 * Weekly Activity 7-bar squishy 3D pill chart matching the Status screen in the reference.
 */
@Composable
fun MochiClayWeeklyChart(
    dayValues: List<Float>,
    dayLabels: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    chartHeight: Dp = 128.dp
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val resolvedDayLabels = remember(dayLabels, firstDayOfWeek) {
        if (dayLabels.isNotEmpty()) dayLabels
        else (0..6).map { offset ->
            firstDayOfWeek.plus(offset.toLong())
                .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
        }
    }
    val safeValues = remember(dayValues) {
        (0..6).map { idx -> dayValues.getOrElse(idx) { 0f }.coerceIn(0f, 1f) }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Y-axis ticks matching reference (100%, 75%, 50%, 25%, 0%)
        Column(
            modifier = Modifier.height(chartHeight).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            listOf("100%", "75%", "50%", "25%", "0%").forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.inkMuted
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f).height(chartHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            safeValues.forEachIndexed { idx, value ->
                val animFraction by animateFloatAsState(
                    targetValue = value,
                    animationSpec = if (resolved.reducedMotion) tween(0) else spring(
                        dampingRatio = 0.72f,
                        stiffness = 260f
                    ),
                    label = "mochiBar$idx"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val isZero = value <= 0.01f
                        val barFrac = if (isZero) 0.08f else animFraction.coerceIn(0.14f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(barFrac)
                                .then(
                                    if (!isZero && !resolved.liteMode && resolved.shadowsEnabled) {
                                        Modifier.outwardGlassShadow(
                                            cornerRadius = 999.dp,
                                            elevation = 5.dp,
                                            shadowColor = palette.purpleBottom.copy(alpha = 0.28f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isZero) {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.purpleBottom.copy(alpha = 0.22f),
                                                palette.purpleBottom.copy(alpha = 0.16f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.purpleTop,
                                                palette.purpleBottom
                                            )
                                        )
                                    }
                                )
                                .then(
                                    if (!isZero && !resolved.liteMode) {
                                        Modifier.drawBehind {
                                            drawRoundRect(
                                                color = Color.White.copy(alpha = 0.28f),
                                                topLeft = Offset(size.width * 0.18f, size.height * 0.05f),
                                                size = Size(size.width * 0.22f, size.height * 0.88f),
                                                cornerRadius = CornerRadius(size.width / 2f, size.width / 2f)
                                            )
                                        }
                                    } else Modifier
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = resolvedDayLabels.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkSecondary
                    )
                }
            }
        }
    }
}

/**
 * 3D Clay Profile Avatar Frame with smooth scale+fade transition on photo change.
 */
@Composable
fun MochiClayAvatarFrame(
    profilePhotoPath: String,
    userName: String,
    size: Dp = 84.dp,
    showEditBadge: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    var bitmap by remember(profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        bitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath) }
        } else null
    }
    val initials = remember(userName) {
        userName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "E" }
    }

    Box(
        modifier = modifier
            .size(size + 6.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (!resolved.liteMode && resolved.shadowsEnabled) {
                        Modifier.outwardGlassShadow(
                            cornerRadius = 999.dp,
                            elevation = 9.dp,
                            shadowColor = palette.purpleBottom.copy(alpha = 0.25f)
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.clayElevated, palette.claySoftLavender)
                    )
                )
                .border(3.dp, palette.clayHighlight.copy(alpha = if (palette.isDark) 0.24f else 0.95f), CircleShape)
                .padding(3.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = bitmap,
                transitionSpec = {
                    if (resolved.reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f))) togetherWith
                            (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f))
                    }
                },
                label = "mochiAvatarTransition"
            ) { bmp ->
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.a11y_profile_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (size.value * 0.34f).sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)))
                    .border(2.dp, palette.clayElevated, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.a11y_edit_profile_photo),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Clean borderless 7-day clay pill strip matching the reference Habits screen (1576.png).
 */
@Composable
fun MochiClayWeekStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    dayCompletionRatio: (LocalDate) -> Float?,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val selected = day == selectedDate
            val isToday = day == today
            val ratio = dayCompletionRatio(day)
            val shape = RoundedCornerShape(16.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (selected && !resolved.liteMode && resolved.shadowsEnabled) {
                            Modifier.outwardGlassShadow(
                                cornerRadius = 16.dp,
                                elevation = 9.dp,
                                shadowColor = palette.purpleBottom.copy(alpha = 0.36f)
                            )
                        } else Modifier
                    )
                    .clip(shape)
                    .background(
                        when {
                            selected -> Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))
                            isToday -> Brush.verticalGradient(listOf(palette.clayElevated, palette.claySurface))
                            else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .then(
                        if (isToday && !selected) {
                            Modifier.border(1.dp, palette.purpleTop.copy(alpha = 0.45f), shape)
                        } else if (selected && !resolved.liteMode) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                        } else Modifier
                    )
                    .clickable {
                        haptics.calendarSelect()
                        onSelectDate(day)
                    }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = if (selected) Color.White.copy(alpha = 0.88f) else palette.inkMuted
                )
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = if (selected) Color.White else palette.inkPrimary
                )
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                selected -> Color.White.copy(alpha = if (ratio != null) 0.9f else 0f)
                                ratio != null && ratio >= 1f -> palette.mint
                                ratio != null && ratio > 0f -> palette.purpleBottom
                                ratio != null -> palette.inkMuted.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MochiTopHeader(
    @Suppress("UNUSED_PARAMETER") dateSubtitle: String,
    streakCount: Int,
    profilePhotoPath: String,
    userName: String,
    @Suppress("UNUSED_PARAMETER") hasPendingReminders: Boolean,
    onStreakClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onCalendarClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onWidgetsClick: () -> Unit,
    onAvatarClick: () -> Unit,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {}
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    ExecutingHeaderBarRow(
        modifier = Modifier.executingTopSafePadding(),
        horizontalPadding = 14.dp,
        verticalPadding = 8.dp,
        leftContent = { maxLeftWidth ->
            ExecutingTopLeftBrand(
                editionSuffix = null,
                textColor = palette.inkPrimary,
                iconSize = 36.dp,
                fontSize = 17.5.sp,
                letterSpacing = 0.75.sp,
                fontWeight = FontWeight.ExtraBold,
                stackEditionPillBelow = false,
                maxWidth = maxLeftWidth
            )
        },
        centerBadge = if (showRankBadge) {
            {
                HomeRankHeaderBadge(
                    rankingState = rankingState,
                    rewardsSnapshot = rewardsSnapshot,
                    isDark = palette.isDark,
                    onClick = onOpenRanksAndRewards,
                    fillWidth = false
                )
            }
        } else null,
        rightContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val themeToggleInteraction = remember { MutableInteractionSource() }
                val streakInteraction = remember { MutableInteractionSource() }
                // Dark/Light clay toggle sits immediately right of the centered badge
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .outwardGlassShadow(999.dp, 6.dp, palette.clayDropShadow)
                        .clip(CircleShape)
                        .background(palette.clayElevated)
                        .border(1.25.dp, palette.cardBorder, CircleShape)
                        .combinedClickable(
                            interactionSource = themeToggleInteraction,
                            indication = ripple(bounded = true, radius = 17.dp),
                            onClick = {
                                haptics.segmentSwitch()
                                onToggleTheme()
                            },
                            onLongClick = {
                                haptics.buttonPress()
                                onLongPressThemeToggle()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = stringResource(R.string.a11y_toggle_light_or_dark_mode),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Streak Flame Clay Pill
                Box(
                    modifier = Modifier
                        .outwardGlassShadow(999.dp, 6.dp, palette.clayDropShadow)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.clayElevated)
                        .border(1.25.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                        .clickable(
                            interactionSource = streakInteraction,
                            indication = ripple(bounded = true),
                            onClick = {
                                haptics.buttonPress()
                                onStreakClick()
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MochiClayFlame3D(size = 15.dp, animate = streakCount > 0)
                        Text(
                            text = streakCount.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.sp),
                            color = palette.inkPrimary
                        )
                    }
                }

                // Profile Photo Clay Circle
                ExecutingHeaderAvatarButton(
                    profilePhotoPath = profilePhotoPath,
                    userName = userName,
                    size = 34.dp,
                    containerColor = palette.purpleSoft,
                    borderColor = palette.cardBorder,
                    borderWidth = 1.25.dp,
                    tint = palette.purpleBottom,
                    contentDescription = stringResource(R.string.a11y_profile_settings),
                    onClick = {
                        haptics.buttonPress()
                        onAvatarClick()
                    },
                    modifier = Modifier.outwardGlassShadow(999.dp, 6.dp, palette.clayDropShadow)
                )
            }
        }
    )
}

/**
 * Preserved bendy Liquid Glass navbar wrapper for MOCHI's 4 tabs.
 * Never replaces or alters the shared Liquid Glass engine.
 */
@Composable
fun MochiBottomNavBar(
    currentTab: MochiTab,
    onSelectTab: (MochiTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = false,
    isFocusSelected: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val palette = LocalMochiColors.current
    val navItems = remember(showFocusTab) {
        if (!showFocusTab) {
            listOf(
                EditionNavItem("Habits", ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits),
                EditionNavItem("Plan", ExecutingNavbarIcons.Planner, ExecutingNavbarIcons.Planner),
                EditionNavItem("Status", ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights),
                EditionNavItem("Profile", Icons.Outlined.AccountCircle, Icons.Outlined.AccountCircle)
            )
        } else {
            listOf(
                EditionNavItem("Habits", ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits),
                EditionNavItem("Plan", ExecutingNavbarIcons.Planner, ExecutingNavbarIcons.Planner),
                EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                EditionNavItem("Status", ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights),
                EditionNavItem("Profile", Icons.Outlined.AccountCircle, Icons.Outlined.AccountCircle)
            )
        }
    }

    val selectedIndex = if (!showFocusTab) {
        currentTab.ordinal
    } else if (isFocusSelected) {
        2
    } else {
        when (currentTab) {
            MochiTab.HABITS -> 0
            MochiTab.PLAN -> 1
            MochiTab.STATUS -> 3
            MochiTab.PROFILE -> 4
        }
    }

    EditionSlidingNavBar(
        items = navItems,
        selectedIndex = selectedIndex,
        onSelectIndex = { idx ->
            if (!showFocusTab) {
                MochiTab.entries.getOrNull(idx)?.let(onSelectTab)
            } else {
                when (idx) {
                    0 -> onSelectTab(MochiTab.HABITS)
                    1 -> onSelectTab(MochiTab.PLAN)
                    2 -> onSelectFocus()
                    3 -> onSelectTab(MochiTab.STATUS)
                    4 -> onSelectTab(MochiTab.PROFILE)
                }
            }
        },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = Brush.verticalGradient(
            listOf(
                palette.purpleTop.copy(alpha = 0.24f),
                palette.purpleBottom.copy(alpha = 0.16f)
            )
        ),
        activeContentColor = palette.purpleBottom,
        inactiveContentColor = palette.inkSecondary,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged
    )
}
