package `in`.evorez.executing.ui.screens.vanguard

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingHeaderAvatarButton
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.pressScale
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class VanguardPalette(
    val isDark: Boolean,
    val paperBg: Color,
    val paperBottom: Color,
    val paperRecessed: Color,
    val panelBg: Color,
    val panelElevated: Color,
    val inkOutline: Color,
    val shadowInk: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val navyPrimary: Color,
    val navyDeep: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val gold: Color,
    val goldSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val sky: Color,
    val skySoft: Color,
    val danger: Color,
    val halftoneTint: Color,
    val speedLineTint: Color,
    val navBg: Color,
    val chipInactiveBg: Color
)

fun buildVanguardPalette(
    isDark: Boolean,
    accentOverride: Color? = null
): VanguardPalette {
    val accent = accentOverride ?: if (isDark) Color(0xFFFF3644) else Color(0xFFC81D2A)
    val accentBright = lerp(accent, Color.White, if (isDark) 0.18f else 0.14f)
    val accentDeep = lerp(accent, Color.Black, if (isDark) 0.22f else 0.24f)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color.White

    return if (!isDark) {
        VanguardPalette(
            isDark = false,
            paperBg = Color(0xFFF6EFE0),
            paperBottom = Color(0xFFEDE2CC),
            paperRecessed = Color(0xFFE9DEC7),
            panelBg = Color(0xFFFCF8EE),
            panelElevated = Color(0xFFFFFCF5),
            inkOutline = Color(0xFF101729),
            shadowInk = Color(0xFF101729),
            inkPrimary = Color(0xFF0E1629),
            inkSecondary = Color(0xFF2B3856),
            inkMuted = Color(0xFF5A6682),
            navyPrimary = Color(0xFF162547),
            navyDeep = Color(0xFF0C162E),
            accent = accent,
            accentBright = accentBright,
            accentDeep = accentDeep,
            accentSoft = accent.copy(alpha = 0.13f),
            onAccent = onAccent,
            gold = Color(0xFFF59E0B),
            goldSoft = Color(0xFFFEF3C7),
            emerald = Color(0xFF15803D),
            emeraldSoft = Color(0xFFDCFCE7),
            sky = Color(0xFF1D4ED8),
            skySoft = Color(0xFFDBEAFE),
            danger = Color(0xFFB91C1C),
            halftoneTint = Color(0xFF101729).copy(alpha = 0.055f),
            speedLineTint = accent.copy(alpha = 0.07f),
            navBg = Color(0xEBFCF8EE),
            chipInactiveBg = Color(0xFFEEE4CE)
        )
    } else {
        VanguardPalette(
            isDark = true,
            paperBg = Color(0xFF091020),
            paperBottom = Color(0xFF0E1830),
            paperRecessed = Color(0xFF0E172D),
            panelBg = Color(0xFF131E38),
            panelElevated = Color(0xFF1A284A),
            inkOutline = Color(0xFF03050B),
            shadowInk = Color(0xFF020408),
            inkPrimary = Color(0xFFFAF3E3),
            inkSecondary = Color(0xFFD5CCB7),
            inkMuted = Color(0xFF9AA5BE),
            navyPrimary = Color(0xFF1E3261),
            navyDeep = Color(0xFF070D1C),
            accent = accent,
            accentBright = accentBright,
            accentDeep = accentDeep,
            accentSoft = accent.copy(alpha = 0.22f),
            onAccent = onAccent,
            gold = Color(0xFFFBBF24),
            goldSoft = Color(0xFF3A2C0A),
            emerald = Color(0xFF22C55E),
            emeraldSoft = Color(0xFF0E2F1E),
            sky = Color(0xFF60A5FA),
            skySoft = Color(0xFF13264A),
            danger = Color(0xFFFF4D5E),
            halftoneTint = Color(0xFFFAF3E3).copy(alpha = 0.045f),
            speedLineTint = accent.copy(alpha = 0.08f),
            navBg = Color(0xE8131E38),
            chipInactiveBg = Color(0xFF1C2A4B)
        )
    }
}

val LocalVanguardColors = compositionLocalOf { buildVanguardPalette(false) }

enum class VanguardTab(val label: String, val icon: ImageVector) {
    HOME("Home", ExecutingNavbarIcons.Home),
    HABITS("Habits", ExecutingNavbarIcons.Habits),
    PLAN("Plan", ExecutingNavbarIcons.Planner),
    STATS("Stats", ExecutingNavbarIcons.Insights),
    PROFILE("Profile", Icons.Outlined.AccountCircle)
}

@Composable
fun VanguardComicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved

    if (resolved.liteMode || !resolved.illustrationsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.paperBg)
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
                    colors = listOf(palette.paperBg, palette.paperBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle halftone dot matrix at upper-right and lower-left comic margins
            val step = 18.dp.toPx()
            val topCols = (w * 0.45f / step).toInt().coerceAtLeast(1)
            val topRows = (h * 0.16f / step).toInt().coerceAtLeast(1)
            for (r in 0..topRows) {
                for (c in 0..topCols) {
                    val x = w - c * step - 8.dp.toPx()
                    val y = r * step + 10.dp.toPx()
                    val fade = ((1f - c / topCols.toFloat()) * (1f - r / topRows.toFloat())).coerceIn(0f, 1f)
                    if (fade > 0.08f) {
                        drawCircle(
                            color = palette.halftoneTint,
                            radius = (1.1f + fade * 2.2f).dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            // Diagonal editorial speed lines in lower margin
            val lineCount = 7
            for (i in 0 until lineCount) {
                val yBase = h * (0.76f + i * 0.032f)
                drawLine(
                    color = palette.speedLineTint,
                    start = Offset(-w * 0.1f, yBase),
                    end = Offset(w * 0.52f - i * 18.dp.toPx(), yBase - 42.dp.toPx()),
                    strokeWidth = (1.2f + (i % 2) * 0.8f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        content()
    }
}

@Composable
fun VanguardComicPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color? = null,
    outlineColor: Color? = null,
    outlineWidth: Dp = 1.8.dp,
    shadowOffset: Dp = 3.5.dp,
    halftoneAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)
    val bg = containerColor ?: palette.panelBg
    val border = outlineColor ?: if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline
    val shadowColor = if (palette.isDark) Color.Black.copy(alpha = 0.72f) else palette.shadowInk
    val effectiveShadow = if (resolved.liteMode || !resolved.shadowsEnabled) 0.dp else shadowOffset

    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val pressMod = if (onClick != null && interactionSource != null) {
        Modifier.pressScale(interactionSource, targetScale = 0.985f)
    } else Modifier

    Column(
        modifier = modifier
            .then(pressMod)
            .then(
                if (effectiveShadow > 0.dp) {
                    Modifier.drawBehind {
                        val off = effectiveShadow.toPx()
                        val r = cornerRadius.toPx()
                        drawRoundRect(
                            color = shadowColor,
                            topLeft = Offset(off, off),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                } else Modifier
            )
            .clip(shape)
            .background(bg)
            .then(
                if (halftoneAccent && !resolved.liteMode && resolved.illustrationsEnabled) {
                    Modifier.drawBehind {
                        val dotStep = 10.dp.toPx()
                        val maxCols = 6
                        val maxRows = 4
                        for (r in 0 until maxRows) {
                            for (c in 0 until maxCols) {
                                val fade = (1f - c / maxCols.toFloat()) * (1f - r / maxRows.toFloat())
                                drawCircle(
                                    color = palette.accent.copy(alpha = 0.09f * fade),
                                    radius = (1.6f * fade + 0.6f).dp.toPx(),
                                    center = Offset(size.width - 10.dp.toPx() - c * dotStep, 10.dp.toPx() + r * dotStep)
                                )
                            }
                        }
                    }
                } else Modifier
            )
            .border(BorderStroke(outlineWidth, border), shape)
            .then(
                if (onClick != null && interactionSource != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(padding),
        content = content
    )
}

@Composable
fun VanguardComicPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    selectedBg: Color? = null
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(10.dp)
    val bg = if (selected) (selectedBg ?: palette.accent) else palette.panelBg
    val fg = if (selected) palette.onAccent else palette.inkPrimary
    val border = if (palette.isDark) {
        if (selected) palette.accentBright else Color(0xFF3E5283)
    } else {
        palette.inkOutline
    }
    val shadowOff = if (resolved.liteMode || !resolved.shadowsEnabled) 0.dp else 2.5.dp

    Row(
        modifier = modifier
            .then(
                if (shadowOff > 0.dp) {
                    Modifier.drawBehind {
                        val o = shadowOff.toPx()
                        val r = 10.dp.toPx()
                        drawRoundRect(
                            color = if (palette.isDark) Color.Black.copy(alpha = 0.7f) else palette.shadowInk,
                            topLeft = Offset(o, o),
                            size = size,
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                } else Modifier
            )
            .clip(shape)
            .background(bg)
            .border(1.6.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VanguardHeroComicBanner(
    completedToday: Int,
    totalToday: Int,
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val allDone = totalToday > 0 && completedToday >= totalToday
    val headline = when {
        allDone -> "MISSION COMPLETE!"
        streakDays >= 7 -> "UNSTOPPABLE STREAK!"
        else -> "DISCIPLINE BUILDS MOMENTUM"
    }

    VanguardComicPanel(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        containerColor = palette.navyDeep,
        outlineWidth = 2.dp,
        shadowOffset = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Dramatic crimson-amber-navy sunset sky
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.navyDeep,
                            palette.accentDeep.copy(alpha = 0.92f),
                            palette.accent.copy(alpha = 0.88f),
                            palette.gold.copy(alpha = 0.80f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Solar comic disc behind skyline
                val sunCenter = Offset(w * 0.72f, h * 0.64f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF3C4),
                            palette.gold.copy(alpha = 0.85f),
                            palette.accent.copy(alpha = 0f)
                        ),
                        center = sunCenter,
                        radius = h * 0.68f
                    ),
                    center = sunCenter,
                    radius = h * 0.68f
                )

                if (!resolved.liteMode && resolved.illustrationsEnabled) {
                    // Comic halftone dot cluster in upper sky
                    val step = 11.dp.toPx()
                    for (row in 0..5) {
                        for (col in 0..10) {
                            val cx = 12.dp.toPx() + col * step
                            val cy = 10.dp.toPx() + row * step
                            val fade = (1f - col / 11f) * (1f - row / 6f)
                            if (fade > 0.08f) {
                                drawCircle(
                                    color = Color(0xFFFFF8E7).copy(alpha = 0.22f * fade),
                                    radius = (1.1f + fade * 1.9f).dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }

                    // Dynamic comic speed rays radiating from sentinel lookout
                    for (i in -3..4) {
                        val angle = (-0.28f + i * 0.11f)
                        val start = Offset(w * 0.74f, h * 0.54f)
                        val end = Offset(
                            start.x - cos(angle) * w * 0.65f,
                            start.y - sin(angle) * h * 0.85f
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.12f),
                            start = start,
                            end = end,
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Multi-tier city skyline silhouette in deep navy
                val skyColor = Color(0xFF0A1329)
                val buildings = listOf(
                    0.00f to 0.72f to 0.09f,
                    0.08f to 0.56f to 0.09f,
                    0.16f to 0.66f to 0.08f,
                    0.23f to 0.48f to 0.09f,
                    0.31f to 0.63f to 0.08f,
                    0.38f to 0.52f to 0.10f,
                    0.47f to 0.68f to 0.09f,
                    0.55f to 0.58f to 0.10f,
                    0.64f to 0.74f to 0.10f
                )
                buildings.forEach { (startAndTop, widthFrac) ->
                    val bx = w * startAndTop.first
                    val by = h * startAndTop.second
                    val bw = w * widthFrac
                    drawRect(
                        color = skyColor,
                        topLeft = Offset(bx, by),
                        size = Size(bw + 1f, h - by)
                    )
                    // Crisp warm lit window slits
                    val winCol = Color(0xFFFFD56B).copy(alpha = 0.42f)
                    if (bw > 18f) {
                        drawRect(winCol, Offset(bx + bw * 0.25f, by + 10f), Size(4f, 6f))
                        drawRect(winCol, Offset(bx + bw * 0.58f, by + 18f), Size(4f, 6f))
                    }
                }

                // Rooftop ledge on right + original Vanguard sentinel silhouette (with flowing cape)
                val ledgePath = Path().apply {
                    moveTo(w * 0.68f, h)
                    lineTo(w * 0.72f, h * 0.76f)
                    lineTo(w, h * 0.76f)
                    lineTo(w, h)
                    close()
                }
                drawPath(ledgePath, color = Color(0xFF070D1D))

                // Flowing cape silhouette
                val capePath = Path().apply {
                    moveTo(w * 0.81f, h * 0.34f)
                    cubicTo(w * 0.72f, h * 0.46f, w * 0.65f, h * 0.62f, w * 0.60f, h * 0.73f)
                    lineTo(w * 0.71f, h * 0.76f)
                    cubicTo(w * 0.75f, h * 0.63f, w * 0.79f, h * 0.50f, w * 0.83f, h * 0.40f)
                    close()
                }
                drawPath(capePath, color = palette.accentDeep)
                drawPath(
                    capePath,
                    color = Color(0xFF050814),
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                )

                // Sentinel hero torso, shoulders, and heroic raised chin profile (original art)
                val bodyPath = Path().apply {
                    moveTo(w * 0.80f, h * 0.76f) // left boot
                    lineTo(w * 0.815f, h * 0.52f)
                    lineTo(w * 0.785f, h * 0.36f) // left shoulder
                    lineTo(w * 0.825f, h * 0.31f)
                    lineTo(w * 0.865f, h * 0.34f) // right shoulder
                    lineTo(w * 0.855f, h * 0.52f)
                    lineTo(w * 0.875f, h * 0.76f) // right boot
                    lineTo(w * 0.842f, h * 0.76f)
                    lineTo(w * 0.835f, h * 0.58f)
                    lineTo(w * 0.822f, h * 0.76f)
                    close()
                }
                drawPath(bodyPath, color = Color(0xFF091124))
                drawCircle(
                    color = Color(0xFF091124),
                    radius = 7.5.dp.toPx(),
                    center = Offset(w * 0.83f, h * 0.24f)
                )
                // Rim highlight on silhouette edge
                drawCircle(
                    color = Color(0xFFFFD875).copy(alpha = 0.65f),
                    radius = 7.5.dp.toPx(),
                    center = Offset(w * 0.83f, h * 0.24f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Editorial comic caption plaque on left
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth(0.70f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFAF3E3),
                    border = BorderStroke(1.6.dp, Color(0xFF0E1629))
                ) {
                    Text(
                        text = if (allDone) "STATUS · 100% CLEARED" else "ISSUE #01 · VANGUARD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.8.sp,
                            fontSize = 9.5.sp
                        ),
                        color = palette.accentDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (-0.4).sp
                    ),
                    color = Color(0xFFFFFAF0),
                    maxLines = 2
                )

                Text(
                    text = if (totalToday == 0) "Ready to lock in today's mission"
                    else "$completedToday of $totalToday missions complete · ${streakDays}d streak",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFEBC2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun VanguardSpeedLineProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    fillColor: Color? = null
) {
    val palette = LocalVanguardColors.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "vanguardProgress"
    )
    val activeFill = fillColor ?: palette.accent
    val border = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline
    val track = if (palette.isDark) Color(0xFF0A1224) else Color(0xFFE7DBC2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(track)
            .border(1.8.dp, border, RoundedCornerShape(999.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = (size.width * animatedProgress).coerceAtLeast(0f)
            if (fillW > 2f) {
                val barPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = 0f,
                            top = 0f,
                            right = fillW,
                            bottom = size.height,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    )
                }
                clipPath(barPath) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(palette.accentDeep, activeFill, palette.accentBright)),
                        size = Size(fillW, size.height)
                    )
                    // Comic speed-stripe highlights across bar
                    val stripeStep = 14.dp.toPx()
                    var sx = -size.height
                    while (sx < fillW + size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(sx, size.height),
                            end = Offset(sx + size.height * 0.7f, 0f),
                            strokeWidth = 3.dp.toPx()
                        )
                        sx += stripeStep
                    }
                }
            }
        }
    }
}

@Composable
fun VanguardTargetIllustration(
    size: Dp = 78.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width * 0.48f, this.size.height * 0.54f)
        val rOuter = this.size.minDimension * 0.40f
        // Comic target concentric rings
        drawCircle(color = Color(0xFF0E1629), radius = rOuter + 2.dp.toPx(), center = c)
        drawCircle(color = Color(0xFFFCF8EE), radius = rOuter, center = c)
        drawCircle(color = palette.accent, radius = rOuter * 0.72f, center = c)
        drawCircle(color = Color(0xFFFCF8EE), radius = rOuter * 0.45f, center = c)
        drawCircle(color = palette.accentDeep, radius = rOuter * 0.22f, center = c)

        // Dynamic comic arrow hitting bullseye
        val tip = c
        val tail = Offset(this.size.width * 0.88f, this.size.height * 0.14f)
        drawLine(
            color = Color(0xFF0E1629),
            start = tail,
            end = tip,
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.gold,
            start = tail,
            end = tip,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Arrow fletching
        drawLine(
            color = palette.navyPrimary,
            start = tail,
            end = Offset(tail.x - 6.dp.toPx(), tail.y - 4.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.navyPrimary,
            start = tail,
            end = Offset(tail.x + 4.dp.toPx(), tail.y + 6.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun VanguardProfileStarburstBadge(
    avatarBitmap: Bitmap?,
    userInitials: String,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved

    Box(
        modifier = modifier.size(size + 36.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!resolved.liteMode && resolved.illustrationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val rayCount = 16
                val outerR = this.size.minDimension * 0.49f
                val innerR = (size.toPx() * 0.52f)
                for (i in 0 until rayCount) {
                    val angle = (2.0 * PI * i / rayCount).toFloat()
                    val start = Offset(
                        center.x + cos(angle) * innerR,
                        center.y + sin(angle) * innerR
                    )
                    val end = Offset(
                        center.x + cos(angle) * (if (i % 2 == 0) outerR else outerR * 0.84f),
                        center.y + sin(angle) * (if (i % 2 == 0) outerR else outerR * 0.84f)
                    )
                    drawLine(
                        color = if (i % 2 == 0) palette.accent.copy(alpha = 0.55f) else palette.gold.copy(alpha = 0.55f),
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(palette.accent, palette.navyPrimary)
                    )
                )
                .border(3.dp, if (palette.isDark) palette.inkPrimary else palette.inkOutline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap.asImageBitmap(),
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = userInitials,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 28.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Comic impact starburst pop triggered on task/habit completion inside Vanguard.
 * Respects reducedMotion and Lite Mode.
 */
@Composable
fun VanguardImpactBurstOverlay(
    burstTriggerId: Int,
    impactWord: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion

    var show by remember { mutableStateOf(false) }
    val scaleAnim = remember { Animatable(0.4f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(burstTriggerId) {
        if (burstTriggerId <= 0 || reduceMotion || resolved.liteMode) {
            show = false
            return@LaunchedEffect
        }
        show = true
        scaleAnim.snapTo(0.45f)
        alphaAnim.snapTo(1f)
        scaleAnim.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f)
        )
        delay(260L)
        alphaAnim.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        show = false
    }

    AnimatedVisibility(
        visible = show,
        enter = fadeIn(tween(60)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = alphaAnim.value
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val spikes = 12
                val outer = size.minDimension * 0.47f
                val inner = size.minDimension * 0.30f
                val star = Path().apply {
                    for (i in 0 until spikes * 2) {
                        val r = if (i % 2 == 0) outer else inner
                        val angle = (PI * i / spikes).toFloat()
                        val pt = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                // Offset shadow starburst
                drawPath(
                    path = star,
                    color = palette.inkOutline,
                    style = Stroke(width = 6.dp.toPx(), join = StrokeJoin.Miter)
                )
                drawPath(path = star, color = palette.gold)
                drawPath(
                    path = star,
                    color = palette.accent,
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Miter)
                )
            }
            Text(
                text = impactWord,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = 18.sp,
                    letterSpacing = 0.6.sp
                ),
                color = Color(0xFF0E1629)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VanguardTopBrandBar(
    dateSubtitle: String,
    streakDays: Int,
    userInitials: String,
    avatarBitmap: Bitmap? = null,
    onToggleTheme: () -> Unit,
    onCalendarClick: () -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onProfilePhotoClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenBackup: () -> Unit,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    val haptics = LocalExecutingHaptics.current
    var menuExpanded by remember { mutableStateOf(false) }

    ExecutingHeaderBarRow(
        modifier = modifier,
        horizontalPadding = 16.dp,
        verticalPadding = 10.dp,
        leftContent = { maxLeftWidth ->
            Column(
                modifier = Modifier.widthIn(max = maxLeftWidth),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ExecutingTopLeftBrand(
                    editionSuffix = "Vanguard",
                    textColor = palette.inkPrimary,
                    redColor = palette.accent,
                    pillContainerColor = palette.accent,
                    pillBorderColor = if (palette.isDark) palette.accentBright else palette.inkOutline,
                    pillTextColor = palette.onAccent,
                    iconSize = 38.dp,
                    fontSize = 19.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = FontWeight.Black,
                    stackEditionPillBelow = true
                )
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    ),
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        centerBadge = if (showRankBadge) {
            {
                HomeRankHeaderBadge(
                    rankingState = rankingState,
                    rewardsSnapshot = rewardsSnapshot,
                    isDark = palette.isDark,
                    onClick = onOpenRanksAndRewards
                )
            }
        } else null,
        rightContent = {
            // Streak pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.panelBg,
                border = BorderStroke(1.5.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline),
                modifier = Modifier.clickable {
                    haptics.buttonPress()
                    onOpenRanksAndRewards()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$streakDays",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.inkPrimary
                    )
                }
            }

            IconButton(
                onClick = {
                    haptics.buttonPress()
                    onCalendarClick()
                },
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.panelBg)
                    .border(1.4.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = "Calendar",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = {
                    haptics.buttonPress()
                    onToggleTheme()
                },
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.panelBg)
                    .border(1.4.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline, CircleShape)
            ) {
                Icon(
                    imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle light/dark",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }

            Box(
                modifier = Modifier
                    .combinedClickable(
                        onClick = {
                            haptics.buttonPress()
                            onProfilePhotoClick()
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            onProfileClick()
                        }
                    )
            ) {
                ExecutingHeaderAvatarButton(
                    profilePhotoPath = ExecutingTheme.settings.profilePhotoPath,
                    userName = userInitials,
                    size = 34.dp,
                    containerColor = palette.accent,
                    borderColor = if (palette.isDark) palette.inkPrimary else palette.inkOutline,
                    borderWidth = 1.6.dp,
                    tint = palette.onAccent,
                    onClick = {
                        haptics.buttonPress()
                        onProfilePhotoClick()
                    }
                )
            }

            Box {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        menuExpanded = true
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Menu",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Search Habits") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSearchClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Appearance Studio") },
                        onClick = {
                            menuExpanded = false
                            onOpenAppearanceStudio()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Ranks & Rewards") },
                        onClick = {
                            menuExpanded = false
                            onOpenRanksAndRewards()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Premium Plans") },
                        onClick = {
                            menuExpanded = false
                            onOpenPremiumPlans()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Focus Timer") },
                        onClick = {
                            menuExpanded = false
                            onOpenFocus()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Goals & Milestones") },
                        onClick = {
                            menuExpanded = false
                            onOpenGoals()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Routines") },
                        onClick = {
                            menuExpanded = false
                            onOpenRoutines()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Backup & Sync") },
                        onClick = {
                            menuExpanded = false
                            onOpenBackup()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    )
}

@Composable
fun VanguardBottomNavBar(
    currentTab: VanguardTab,
    onSelectTab: (VanguardTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    val items = remember {
        VanguardTab.entries.map { tab ->
            EditionNavItem(
                label = tab.label,
                selectedIcon = tab.icon,
                unselectedIcon = tab.icon
            )
        }
    }
    val selectedIndex = VanguardTab.entries.indexOf(currentTab).coerceAtLeast(0)

    EditionSlidingNavBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelectIndex = { idx ->
            onSelectTab(VanguardTab.entries[idx])
        },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.navBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.inkOutline,
        lensFillBrush = Brush.horizontalGradient(
            listOf(palette.accent.copy(alpha = 0.24f), palette.navyPrimary.copy(alpha = 0.22f))
        ),
        activeContentColor = palette.accent,
        inactiveContentColor = palette.inkSecondary,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}
