package com.evorez.executing.ui.screens.mochi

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
import com.evorez.executing.ui.rewards.TopCenterRewardsDiamondSlot
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import com.evorez.executing.ui.theme.ExecutingTheme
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
    darkMode: Boolean
): MochiPalette {
    val purpleTop = if (darkMode) Color(0xFFB399FF) else Color(0xFFA68BFF)
    val purpleBottom = if (darkMode) Color(0xFF9E7EFF) else Color(0xFF7B5BF2)

    return if (!darkMode) {
        MochiPalette(
            isDark = false,
            bgTop = Color(0xFFF4F0FB),
            bgMid = Color(0xFFF6F2FD),
            bgBottom = Color(0xFFECE4F9),
            claySurface = Color(0xFFFAF8FF),
            clayElevated = Color(0xFFFFFFFF),
            clayWell = Color(0xFFE9E1F7),
            claySoftLavender = Color(0xFFE4DAFA),
            clayHighlight = Color(0xFFFFFFFF),
            clayInnerShadow = Color(0xFFD0C0EC),
            clayDropShadow = Color(0xFF7B63B8).copy(alpha = 0.20f),
            cardBorder = Color(0xFFFFFFFF).copy(alpha = 0.94f),
            navBg = Color(0xEBFAF7FF),
            inkPrimary = Color(0xFF231B3E),
            inkSecondary = Color(0xFF625884),
            inkMuted = Color(0xFF9388B5),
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
            divider = Color(0xFFE1D7F5)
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
            navBg = Color(0xDC201A38),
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.purpleTop.copy(alpha = if (palette.isDark) 0.16f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.16f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.clayHighlight.copy(alpha = if (palette.isDark) 0.06f else 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.34f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.85f, size.height * 0.34f)
            )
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

    val fillBrush = if (lite) {
        Brush.verticalGradient(listOf(fillColor, fillColor))
    } else {
        Brush.linearGradient(
            colors = listOf(
                fillColor.copy(alpha = alphaScale),
                if (palette.isDark) fillColor.copy(alpha = (0.90f * alphaScale).coerceIn(0.54f, 0.96f))
                else Color(0xFFF6F2FD).copy(alpha = (0.92f * alphaScale).coerceIn(0.58f, 0.98f))
            )
        )
    }

    val borderStroke = when {
        selectedBorder -> BorderStroke(1.8.dp, palette.purpleBottom)
        lite -> BorderStroke(1.dp, palette.divider)
        else -> BorderStroke(
            width = 1.15.dp,
            brush = Brush.verticalGradient(
                listOf(
                    palette.clayHighlight.copy(alpha = if (palette.isDark) 0.24f else 0.98f),
                    palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.30f else 0.40f)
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
                    }
                } else Modifier
            )
            .then(
                if (!lite && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = cornerRadius,
                        elevation = if (elevated) 14.dp else 9.dp,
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
                        // Soft top-left pearl clay pillow dome highlight
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    palette.clayHighlight.copy(alpha = (if (palette.isDark) 0.16f else 0.78f) * sheenStrength),
                                    Color.Transparent
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width * 0.55f, size.height * 0.65f)
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                        // Subtle bottom-right bevel shading inside clay rim
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.clayInnerShadow.copy(alpha = if (palette.isDark) 0.24f else 0.24f)
                                ),
                                startY = size.height * 0.68f,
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
                                    Color.Transparent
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
    val textColor = if (secondary) palette.inkPrimary else Color.White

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
                                    Color.Transparent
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
    val haptics = LocalExecutingHaptics.current
    val reduced = resolved.reducedMotion
    val lite = resolved.liteMode

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked && !reduced) {
            popScale.snapTo(0.80f)
            popScale.animateTo(
                targetValue = 1.12f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 620f)
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f)
            )
        } else {
            popScale.snapTo(1f)
        }
    }
    val checkDrawProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(260, easing = FastOutSlowInEasing),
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
                if (checked && !lite && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = 999.dp,
                        elevation = 7.dp,
                        shadowColor = palette.mint.copy(alpha = 0.40f)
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
                    Brush.linearGradient(
                        colors = listOf(palette.clayWell, palette.clayElevated),
                        start = Offset(0f, 0f),
                        end = Offset(90f, 90f)
                    )
                }
            )
            .border(
                width = 1.4.dp,
                color = if (checked) Color.White.copy(alpha = 0.45f) else palette.clayInnerShadow.copy(alpha = 0.7f),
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
    val resolved = ExecutingTheme.resolved
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (resolved.reducedMotion) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = 280f
        ),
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
                        if (!resolved.liteMode) {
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
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val k = "${iconKey.lowercase()} ${category.lowercase()}"
    val kind = when {
        "calendar" in k || "total" in k -> "calendar"
        "target" in k || "goal" in k -> "target"
        "done_green" in k -> "done_green"
        "read" in k || "book" in k || "study" in k -> "book"
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k -> "workout"
        "water" in k || "hydrat" in k -> "water"
        "medit" in k || "mind" in k || "breath" in k -> "medit"
        "code" in k || "dev" in k || "build" in k || "deep" in k || "work" in k -> "code"
        "sleep" in k || "night" in k || "rest" in k -> "sleep"
        "journal" in k || "write" in k || "note" in k -> "journal"
        "focus" in k || "bolt" in k || "energy" in k -> "focus"
        else -> "check"
    }

    val tileTint = when (kind) {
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
        else -> if (palette.isDark) Color(0xFF2B234A) else Color(0xFFF1ECFE)
    }

    val shape = RoundedCornerShape((size.value * 0.32f).dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tileTint)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.purpleBottom else palette.clayHighlight.copy(alpha = if (palette.isDark) 0.14f else 0.85f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height
            when (kind) {
                "book" -> {
                    // 3D plump green clay book with bookmark
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF56D67D), Color(0xFF26A852))),
                        topLeft = Offset(w * 0.12f, h * 0.14f),
                        size = Size(w * 0.76f, h * 0.74f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    // Spine shading
                    drawRoundRect(
                        color = Color(0xFF1C853E),
                        topLeft = Offset(w * 0.12f, h * 0.14f),
                        size = Size(w * 0.16f, h * 0.74f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                    )
                    // Cream page edge
                    drawRoundRect(
                        color = Color(0xFFFAF7EE),
                        topLeft = Offset(w * 0.28f, h * 0.70f),
                        size = Size(w * 0.54f, h * 0.12f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                    // Gloss highlight
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.34f, h * 0.22f),
                        size = Size(w * 0.42f, h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                }
                "workout" -> {
                    // 3D sky-blue clay dumbbell
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF79B8FF), Color(0xFF3E83EC))),
                        topLeft = Offset(w * 0.24f, h * 0.42f),
                        size = Size(w * 0.52f, h * 0.16f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF8ECAFF), Color(0xFF3B7CE6))),
                        topLeft = Offset(w * 0.10f, h * 0.24f),
                        size = Size(w * 0.20f, h * 0.52f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF8ECAFF), Color(0xFF3B7CE6))),
                        topLeft = Offset(w * 0.70f, h * 0.24f),
                        size = Size(w * 0.20f, h * 0.52f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = w * 0.05f,
                        center = Offset(w * 0.18f, h * 0.34f)
                    )
                }
                "water" -> {
                    // 3D glossy aqua clay droplet
                    val dropPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.08f)
                        cubicTo(w * 0.86f, h * 0.46f, w * 0.88f, h * 0.90f, w * 0.50f, h * 0.92f)
                        cubicTo(w * 0.12f, h * 0.90f, w * 0.14f, h * 0.46f, w * 0.50f, h * 0.08f)
                        close()
                    }
                    drawPath(
                        path = dropPath,
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF9AD9FF), Color(0xFF3594F5), Color(0xFF1F6FD6)),
                            center = Offset(w * 0.38f, h * 0.42f),
                            radius = w * 0.58f
                        )
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.58f),
                        radius = w * 0.09f,
                        center = Offset(w * 0.38f, h * 0.56f)
                    )
                }
                "medit" -> {
                    // 3D warm golden clay meditation figure
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFDF78), Color(0xFFF39F27)),
                            center = Offset(w * 0.45f, h * 0.24f),
                            radius = w * 0.22f
                        ),
                        radius = w * 0.14f,
                        center = Offset(w * 0.50f, h * 0.26f)
                    )
                    val bodyPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.42f)
                        cubicTo(w * 0.72f, h * 0.44f, w * 0.86f, h * 0.68f, w * 0.80f, h * 0.82f)
                        lineTo(w * 0.20f, h * 0.82f)
                        cubicTo(w * 0.14f, h * 0.68f, w * 0.28f, h * 0.44f, w * 0.50f, h * 0.42f)
                        close()
                    }
                    drawPath(
                        path = bodyPath,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFD35A), Color(0xFFE9931E)))
                    )
                }
                "code" -> {
                    // 3D lavender code pill < />
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFB59DFF), Color(0xFF7B5BF2))),
                        topLeft = Offset(w * 0.08f, h * 0.22f),
                        size = Size(w * 0.84f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                    )
                    val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val leftBracket = Path().apply {
                        moveTo(w * 0.38f, h * 0.39f)
                        lineTo(w * 0.25f, h * 0.50f)
                        lineTo(w * 0.38f, h * 0.61f)
                    }
                    val rightBracket = Path().apply {
                        moveTo(w * 0.62f, h * 0.39f)
                        lineTo(w * 0.75f, h * 0.50f)
                        lineTo(w * 0.62f, h * 0.61f)
                    }
                    drawPath(leftBracket, color = Color.White, style = stroke)
                    drawPath(rightBracket, color = Color.White, style = stroke)
                    drawLine(
                        color = Color.White.copy(alpha = 0.90f),
                        start = Offset(w * 0.54f, h * 0.37f),
                        end = Offset(w * 0.46f, h * 0.63f),
                        strokeWidth = w * 0.075f,
                        cap = StrokeCap.Round
                    )
                }
                "sleep" -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE58A), Color(0xFF8C73FF)),
                            center = Offset(w * 0.38f, h * 0.38f),
                            radius = w * 0.45f
                        ),
                        radius = w * 0.34f,
                        center = Offset(w * 0.46f, h * 0.52f)
                    )
                    drawCircle(
                        color = tileTint,
                        radius = w * 0.26f,
                        center = Offset(w * 0.62f, h * 0.40f)
                    )
                }
                "journal" -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFF90B6), Color(0xFFE14D80))),
                        topLeft = Offset(w * 0.18f, h * 0.14f),
                        size = Size(w * 0.64f, h * 0.74f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(w * 0.34f, h * 0.38f),
                        end = Offset(w * 0.66f, h * 0.38f),
                        strokeWidth = w * 0.08f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.70f),
                        start = Offset(w * 0.34f, h * 0.56f),
                        end = Offset(w * 0.56f, h * 0.56f),
                        strokeWidth = w * 0.08f,
                        cap = StrokeCap.Round
                    )
                }
                "calendar" -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
                        topLeft = Offset(w * 0.14f, h * 0.20f),
                        size = Size(w * 0.72f, h * 0.66f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.22f, h * 0.40f),
                        size = Size(w * 0.56f, h * 0.38f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        color = Color(0xFF5D3FD3),
                        topLeft = Offset(w * 0.28f, h * 0.10f),
                        size = Size(w * 0.12f, h * 0.18f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    drawRoundRect(
                        color = Color(0xFF5D3FD3),
                        topLeft = Offset(w * 0.60f, h * 0.10f),
                        size = Size(w * 0.12f, h * 0.18f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                }
                "target" -> {
                    val c = Offset(w * 0.50f, h * 0.52f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(palette.purpleTop, palette.purpleBottom)),
                        radius = w * 0.38f,
                        center = c
                    )
                    drawCircle(color = Color.White, radius = w * 0.24f, center = c)
                    drawCircle(color = palette.purpleBottom, radius = w * 0.12f, center = c)
                }
                "done_green" -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF5CE08A), Color(0xFF28B45B))),
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.72f, h * 0.72f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                    )
                    val checkPath = Path().apply {
                        moveTo(w * 0.32f, h * 0.52f)
                        lineTo(w * 0.45f, h * 0.66f)
                        lineTo(w * 0.69f, h * 0.38f)
                    }
                    drawPath(
                        path = checkPath,
                        color = Color.White,
                        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                "focus" -> {
                    val bolt = Path().apply {
                        moveTo(w * 0.56f, h * 0.10f)
                        lineTo(w * 0.24f, h * 0.54f)
                        lineTo(w * 0.48f, h * 0.54f)
                        lineTo(w * 0.42f, h * 0.90f)
                        lineTo(w * 0.76f, h * 0.44f)
                        lineTo(w * 0.52f, h * 0.44f)
                        close()
                    }
                    drawPath(
                        path = bolt,
                        brush = Brush.verticalGradient(listOf(Color(0xFFA78BFF), Color(0xFF6B46EE)))
                    )
                }
                else -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.72f, h * 0.72f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                    )
                    val checkPath = Path().apply {
                        moveTo(w * 0.32f, h * 0.52f)
                        lineTo(w * 0.45f, h * 0.66f)
                        lineTo(w * 0.69f, h * 0.38f)
                    }
                    drawPath(
                        path = checkPath,
                        color = Color.White,
                        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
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
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)),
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
    val palette = LocalMochiColors.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w * 0.48f, h * 0.54f)
        // Outer soft shadow
        drawCircle(
            color = palette.purpleBottom.copy(alpha = 0.22f),
            radius = w * 0.40f,
            center = Offset(c.x, c.y + h * 0.05f)
        )
        // Outer lavender ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC2AEFF), Color(0xFF7D5CF0)),
                center = Offset(c.x - w * 0.10f, c.y - h * 0.10f),
                radius = w * 0.50f
            ),
            radius = w * 0.38f,
            center = c
        )
        // Pearl inner ring
        drawCircle(
            color = Color(0xFFF6F2FF),
            radius = w * 0.26f,
            center = c
        )
        // Core bullseye
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA78BFF), palette.purpleBottom),
                center = Offset(c.x - w * 0.04f, c.y - h * 0.04f),
                radius = w * 0.18f
            ),
            radius = w * 0.14f,
            center = c
        )
        // 3D dart arrow sticking into top-right
        drawLine(
            color = Color(0xFF4A2CB8),
            start = c,
            end = Offset(w * 0.86f, h * 0.16f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )
        val fletching = Path().apply {
            moveTo(w * 0.72f, h * 0.28f)
            lineTo(w * 0.75f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.15f)
            lineTo(w * 0.90f, h * 0.28f)
            close()
        }
        drawPath(fletching, brush = Brush.linearGradient(listOf(palette.purpleTop, palette.purpleBottom)))
    }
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
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val lite = ExecutingTheme.resolved.liteMode
    val pulse = if (animate && !reduced && !lite) {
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

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.52f, h * 0.08f)
            cubicTo(w * 0.86f, h * 0.36f, w * 0.90f, h * 0.86f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.12f, h * 0.88f, w * 0.14f, h * 0.44f, w * 0.36f, h * 0.28f)
            cubicTo(w * 0.36f, h * 0.44f, w * 0.46f, h * 0.28f, w * 0.52f, h * 0.08f)
            close()
        }
        drawPath(
            outer,
            brush = Brush.verticalGradient(listOf(palette.flameGold, palette.flameOrange))
        )
        val inner = Path().apply {
            moveTo(w * 0.50f, h * 0.44f)
            cubicTo(w * 0.68f, h * 0.58f, w * 0.68f, h * 0.84f, w * 0.50f, h * 0.86f)
            cubicTo(w * 0.32f, h * 0.84f, w * 0.34f, h * 0.58f, w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(inner, color = Color(0xFFFFEA8A))
    }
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
    val reduced = ExecutingTheme.reduceMotion
    val lite = ExecutingTheme.resolved.liteMode
    val wobble = if (animate && !reduced && !lite) {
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
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val lite = ExecutingTheme.resolved.liteMode
    val floatY = if (!reduced && !lite) {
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

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = floatY.dp.toPx() }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Soft floor shadow
        drawOval(
            color = palette.purpleBottom.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.22f, h * 0.86f),
            size = Size(w * 0.56f, h * 0.10f)
        )
        rotate(degrees = -7f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            // Board back
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFCBB9FF), Color(0xFF9F82F8))),
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(w * 0.54f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
            // Pearl paper sheet
            drawRoundRect(
                color = Color(0xFFFDFCFF),
                topLeft = Offset(w * 0.28f, h * 0.23f),
                size = Size(w * 0.42f, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            // Purple clay clip
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
                topLeft = Offset(w * 0.37f, h * 0.10f),
                size = Size(w * 0.24f, h * 0.12f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // 3 checklist lines
            listOf(0.36f, 0.50f, 0.64f).forEach { yFrac ->
                drawRoundRect(
                    color = palette.purpleTop.copy(alpha = 0.48f),
                    topLeft = Offset(w * 0.34f, h * yFrac),
                    size = Size(w * 0.07f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
                drawLine(
                    color = Color(0xFFDAD0F5),
                    start = Offset(w * 0.45f, h * (yFrac + 0.035f)),
                    end = Offset(w * 0.64f, h * (yFrac + 0.035f)),
                    strokeWidth = w * 0.045f,
                    cap = StrokeCap.Round
                )
            }
        }
        // Floating pencil accent
        rotate(degrees = 26f, pivot = Offset(w * 0.78f, h * 0.66f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
                topLeft = Offset(w * 0.73f, h * 0.42f),
                size = Size(w * 0.10f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
        }
    }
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
    val reduced = ExecutingTheme.reduceMotion
    val lite = ExecutingTheme.resolved.liteMode
    val phase = if (!reduced && !lite) {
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
            val offsetDp = if (reduced || lite) 0f else {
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
    dayLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    modifier: Modifier = Modifier,
    chartHeight: Dp = 128.dp
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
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
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.clayWell.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val barFrac = if (animFraction <= 0.01f) 0.08f else animFraction.coerceIn(0.14f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(barFrac)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (value <= 0.01f) {
                                        Brush.verticalGradient(listOf(palette.clayWell, palette.clayWell))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                palette.purpleTop.copy(alpha = 0.96f),
                                                palette.purpleBottom,
                                                Color(0xFF6B48E8)
                                            )
                                        )
                                    }
                                )
                                .then(
                                    if (value > 0.01f && !resolved.liteMode) {
                                        Modifier.drawBehind {
                                            drawRoundRect(
                                                color = Color.White.copy(alpha = 0.28f),
                                                topLeft = Offset(size.width * 0.16f, size.height * 0.04f),
                                                size = Size(size.width * 0.22f, size.height * 0.90f),
                                                cornerRadius = CornerRadius(size.width / 2f, size.width / 2f)
                                            )
                                        }
                                    } else Modifier
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dayLabels.getOrElse(idx) { "" },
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
                        contentDescription = "Profile avatar",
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
                    contentDescription = "Edit profile photo",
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
    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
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
    dateSubtitle: String,
    streakCount: Int,
    profilePhotoPath: String,
    userName: String,
    hasPendingReminders: Boolean,
    onStreakClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit,
    onWidgetsClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Executing",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = dateSubtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.inkSecondary,
                maxLines = 1
            )
        }

        TopCenterRewardsDiamondSlot()

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Streak Flame Clay Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.clayElevated,
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 0.dp,
                modifier = Modifier.clickable {
                    haptics.buttonPress()
                    onStreakClick()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MochiClayFlame3D(size = 17.dp, animate = streakCount > 0)
                    Text(
                        text = streakCount.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                }
            }

            // Calendar clay circle (long-press opens Widgets)
            Surface(
                shape = CircleShape,
                color = palette.clayElevated,
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(36.dp)
                    .combinedClickable(
                        onClick = {
                            haptics.buttonPress()
                            onCalendarClick()
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onWidgetsClick()
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Calendar",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Dark/Light clay toggle (long-press opens Appearance Studio)
            Surface(
                shape = CircleShape,
                color = palette.clayElevated,
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(36.dp)
                    .combinedClickable(
                        onClick = {
                            haptics.segmentSwitch()
                            onToggleTheme()
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onLongPressThemeToggle()
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle Light or Dark mode",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * Preserved bendy Liquid Glass navbar wrapper for MOCHI's 5 tabs.
 * Never replaces or alters the shared Liquid Glass engine.
 */
@Composable
fun MochiBottomNavBar(
    currentTab: MochiTab,
    onSelectTab: (MochiTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalMochiColors.current
    val navItems = remember {
        listOf(
            EditionNavItem("Habits", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
            EditionNavItem("Plan", Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday),
            EditionNavItem("Status", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
            EditionNavItem("Focus", Icons.Rounded.Adjust, Icons.Outlined.Adjust),
            EditionNavItem("Profile", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle)
        )
    }

    EditionSlidingNavBar(
        items = navItems,
        selectedIndex = currentTab.ordinal,
        onSelectIndex = { idx ->
            MochiTab.entries.getOrNull(idx)?.let(onSelectTab)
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
