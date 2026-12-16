package `in`.evorez.executing.ui.screens.ironrealm

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IronRealmTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    HABITS("Habits", Icons.Outlined.TaskAlt),
    PLAN("Plan", Icons.Outlined.CalendarMonth),
    STATS("Stats", Icons.Outlined.Insights),
    PROFILE("Profile", Icons.Outlined.Person)
}

@Immutable
data class IronRealmPalette(
    val isDark: Boolean,
    val obsidianBg: Color,
    val obsidianBottom: Color,
    val stoneRecessed: Color,
    val ironTop: Color,
    val ironBottom: Color,
    val ironElevated: Color,
    val parchmentBg: Color,
    val parchmentInk: Color,
    val engravedBorder: Color,
    val engravedBorderInner: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val crimsonBanner: Color,
    val crimsonSoft: Color,
    val emberGlow: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val sapphire: Color,
    val danger: Color,
    val navPillBg: Color
)

fun buildIronRealmPalette(
    isDark: Boolean,
    accentOverride: Color? = null
): IronRealmPalette {
    val accent = accentOverride ?: if (isDark) Color(0xFFD4A74A) else Color(0xFF9A6B16)
    val accentBright = lerp(accent, Color(0xFFFFEAB5), if (isDark) 0.34f else 0.22f)
    val accentDeep = lerp(accent, Color(0xFF2B200B), if (isDark) 0.40f else 0.28f)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(accent) else Color(0xFF14110B)

    return if (isDark) {
        IronRealmPalette(
            isDark = true,
            obsidianBg = Color(0xFF0A0B0F),
            obsidianBottom = Color(0xFF11131B),
            stoneRecessed = Color(0xFF101218),
            ironTop = Color(0xFF1C202B),
            ironBottom = Color(0xFF12141B),
            ironElevated = Color(0xFF232836),
            parchmentBg = Color(0xFF221D15),
            parchmentInk = Color(0xFFF3E6CA),
            engravedBorder = lerp(Color(0xFF6B552D), accent, 0.35f),
            engravedBorderInner = Color(0xFF332D22),
            inkPrimary = Color(0xFFEFE7D6),
            inkSecondary = Color(0xFFC7B99D),
            inkMuted = Color(0xFF8F836C),
            accent = accent,
            accentBright = accentBright,
            accentDeep = accentDeep,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.18f),
            crimsonBanner = Color(0xFF8F1D24),
            crimsonSoft = Color(0xFF8F1D24).copy(alpha = 0.26f),
            emberGlow = Color(0xFFFF8C2A),
            emerald = Color(0xFF34D399),
            emeraldSoft = Color(0xFF34D399).copy(alpha = 0.18f),
            sapphire = Color(0xFF60A5FA),
            danger = Color(0xFFD9383E),
            navPillBg = Color(0xFF141720)
        )
    } else {
        IronRealmPalette(
            isDark = false,
            obsidianBg = Color(0xFFF3EBD6),
            obsidianBottom = Color(0xFFE6D8BA),
            stoneRecessed = Color(0xFFE4D6B9),
            ironTop = Color(0xFFFFFDF7),
            ironBottom = Color(0xFFF4ECDA),
            ironElevated = Color(0xFFFFFEF9),
            parchmentBg = Color(0xFFEADBC0),
            parchmentInk = Color(0xFF241D14),
            engravedBorder = lerp(Color(0xFF8C7245), accent, 0.30f),
            engravedBorderInner = Color(0xFFD1BFA0),
            inkPrimary = Color(0xFF1E1A15),
            inkSecondary = Color(0xFF4A3F30),
            inkMuted = Color(0xFF766650),
            accent = accent,
            accentBright = accentBright,
            accentDeep = accentDeep,
            onAccent = if (accentOverride == null) Color.White else onAccent,
            accentSoft = accent.copy(alpha = 0.15f),
            crimsonBanner = Color(0xFF9E1C22),
            crimsonSoft = Color(0xFF9E1C22).copy(alpha = 0.14f),
            emberGlow = Color(0xFFD97706),
            emerald = Color(0xFF15803D),
            emeraldSoft = Color(0xFFDCFCE7),
            sapphire = Color(0xFF1D4ED8),
            danger = Color(0xFF9E1C22),
            navPillBg = Color(0xFFFAF4E6)
        )
    }
}

val LocalIronRealmColors = compositionLocalOf { buildIronRealmPalette(true) }

/**
 * Atmospheric obsidian-stone & torchlit dark-fantasy backdrop with subtle animated embers.
 */
@Composable
fun IronRealmBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved

    if (resolved.liteMode || !resolved.illustrationsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.obsidianBg)
        ) {
            content()
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ironRealmEmbers")
    val emberPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emberFloat"
    )
    val flicker by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "torchFlicker"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.obsidianBg, palette.obsidianBottom, palette.obsidianBg)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val effFlicker = if (resolved.reducedMotion) 0.85f else flicker

            // Warm torchlight flank glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.emberGlow.copy(alpha = (if (palette.isDark) 0.14f else 0.08f) * effFlicker),
                        Color.Transparent
                    ),
                    center = Offset(0f, h * 0.24f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(0f, h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = (if (palette.isDark) 0.12f else 0.07f) * effFlicker),
                        Color.Transparent
                    ),
                    center = Offset(w, h * 0.30f),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(w, h * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.crimsonBanner.copy(alpha = if (palette.isDark) 0.14f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.92f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 0.92f)
            )

            // Subtle rising embers (frozen if reducedMotion)
            if (!resolved.reducedMotion && palette.isDark) {
                val emberSeeds = listOf(0.14f, 0.28f, 0.44f, 0.63f, 0.79f, 0.91f)
                emberSeeds.forEachIndexed { idx, xFrac ->
                    val yFrac = (1f - ((emberPhase + idx * 0.17f) % 1f))
                    val driftX = sin((emberPhase * 2f * PI + idx).toDouble()).toFloat() * 8.dp.toPx()
                    val radius = (1.5f + (idx % 3) * 0.6f).dp.toPx()
                    val alpha = (sin(yFrac * PI).toFloat() * 0.45f).coerceIn(0f, 0.45f)
                    drawCircle(
                        color = if (idx % 2 == 0) palette.emberGlow.copy(alpha = alpha) else palette.accentBright.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(w * xFrac + driftX, h * yFrac)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Engraved metallic iron panel with antique gold border, subtle bevel & corner rivets.
 */
@Composable
fun IronRealmIronPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    accentHighlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (accentHighlight) palette.accent else palette.engravedBorder
    val shadowDp = if (resolved.liteMode || !resolved.shadowsEnabled) 0.dp else 6.dp

    val bgBrush = if (resolved.liteMode) {
        Brush.verticalGradient(listOf(palette.ironTop, palette.ironTop))
    } else {
        Brush.verticalGradient(listOf(palette.ironTop, palette.ironBottom))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (shadowDp > 0.dp) Modifier.shadow(shadowDp, shape, ambientColor = Color.Black, spotColor = Color.Black) else Modifier)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (accentHighlight) 1.5.dp else 1.1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        borderColor,
                        palette.engravedBorderInner,
                        borderColor.copy(alpha = 0.72f)
                    )
                ),
                shape = shape
            )
            .then(
                if (!resolved.liteMode) {
                    Modifier.drawBehind {
                        // Subtle top metallic bevel sheen & 4 corner rivets
                        drawLine(
                            color = palette.accentBright.copy(alpha = if (palette.isDark) 0.22f else 0.45f),
                            start = Offset(12.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - 12.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                        val rOff = 7.dp.toPx()
                        val rivetR = 1.4.dp.toPx()
                        val rivetCol = borderColor.copy(alpha = 0.65f)
                        drawCircle(rivetCol, rivetR, Offset(rOff, rOff))
                        drawCircle(rivetCol, rivetR, Offset(size.width - rOff, rOff))
                        drawCircle(rivetCol, rivetR, Offset(rOff, size.height - rOff))
                        drawCircle(rivetCol, rivetR, Offset(size.width - rOff, size.height - rOff))
                    }
                } else Modifier
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/**
 * Aged parchment-inspired secondary card for insights, ranks & milestones.
 */
@Composable
fun IronRealmParchmentPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalIronRealmColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.parchmentBg,
                        lerp(palette.parchmentBg, palette.ironBottom, 0.22f)
                    )
                )
            )
            .border(1.2.dp, palette.engravedBorder.copy(alpha = 0.85f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun IronRealmPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val shape = RoundedCornerShape(10.dp)
    val bg = if (selected) {
        Brush.verticalGradient(listOf(palette.accentBright.copy(alpha = 0.28f), palette.accent.copy(alpha = 0.20f)))
    } else {
        Brush.verticalGradient(listOf(palette.ironTop, palette.ironBottom))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) palette.accent else palette.engravedBorder.copy(alpha = 0.65f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) (if (palette.isDark) palette.accentBright else palette.accentDeep) else palette.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Original dark-fantasy Citadel & Mountain Horizon Hero Artwork (no copyrighted sigils/logos).
 */
@Composable
fun IronRealmCastleHeroBanner(
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved

    val infiniteTransition = rememberInfiniteTransition(label = "castleTorch")
    val torchPulse by infiniteTransition.animateFloat(
        initialValue = 0.80f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "castleTorchPulse"
    )

    IronRealmIronPanel(
        modifier = modifier,
        cornerRadius = 16.dp,
        accentHighlight = true,
        padding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            if (!resolved.liteMode && resolved.illustrationsEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val pulse = if (resolved.reducedMotion) 0.92f else torchPulse

                    // Twilight ember sky
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                if (palette.isDark) Color(0xFF0E1320) else Color(0xFF28221D),
                                if (palette.isDark) Color(0xFF221C1E) else Color(0xFF473627),
                                if (palette.isDark) Color(0xFF3E261C) else Color(0xFF6B482B)
                            )
                        )
                    )

                    // Sunset / forge horizon glow behind citadel
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(palette.emberGlow.copy(alpha = 0.34f * pulse), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.72f),
                            radius = w * 0.56f
                        ),
                        radius = w * 0.56f,
                        center = Offset(w * 0.5f, h * 0.72f)
                    )

                    // Distant mountain ridge
                    val ridge = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, h * 0.62f)
                        lineTo(w * 0.18f, h * 0.44f)
                        lineTo(w * 0.34f, h * 0.56f)
                        lineTo(w * 0.54f, h * 0.36f)
                        lineTo(w * 0.74f, h * 0.52f)
                        lineTo(w * 0.90f, h * 0.40f)
                        lineTo(w, h * 0.54f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(ridge, color = Color(0xFF151822))

                    // Original Fortress Keep & Towers silhouette
                    val keepColor = Color(0xFF0A0C11)
                    // Left watchtower
                    drawRect(keepColor, Offset(w * 0.22f, h * 0.46f), Size(w * 0.10f, h * 0.54f))
                    // Battlements on left tower
                    for (b in 0..2) {
                        drawRect(keepColor, Offset(w * (0.22f + b * 0.036f), h * 0.42f), Size(w * 0.024f, h * 0.045f))
                    }
                    // Central Citadel Spire
                    drawRect(keepColor, Offset(w * 0.36f, h * 0.32f), Size(w * 0.24f, h * 0.68f))
                    val spireRoof = Path().apply {
                        moveTo(w * 0.43f, h * 0.32f)
                        lineTo(w * 0.48f, h * 0.15f)
                        lineTo(w * 0.53f, h * 0.32f)
                        close()
                    }
                    drawPath(spireRoof, keepColor)
                    // Right Citadel Tower
                    drawRect(keepColor, Offset(w * 0.64f, h * 0.40f), Size(w * 0.11f, h * 0.60f))
                    val rightSpire = Path().apply {
                        moveTo(w * 0.64f, h * 0.40f)
                        lineTo(w * 0.695f, h * 0.25f)
                        lineTo(w * 0.75f, h * 0.40f)
                        close()
                    }
                    drawPath(rightSpire, keepColor)

                    // Glowing fortress windows
                    val windowPositions = listOf(
                        Offset(w * 0.27f, h * 0.58f),
                        Offset(w * 0.43f, h * 0.48f),
                        Offset(w * 0.48f, h * 0.44f),
                        Offset(w * 0.53f, h * 0.48f),
                        Offset(w * 0.69f, h * 0.52f)
                    )
                    windowPositions.forEach { wp ->
                        drawRoundRect(
                            color = palette.emberGlow.copy(alpha = 0.85f * pulse),
                            topLeft = wp,
                            size = Size(3.5.dp.toPx(), 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }

                    // Crimson royal banner hanging on right flank
                    val bannerPath = Path().apply {
                        moveTo(w * 0.84f, h * 0.08f)
                        lineTo(w * 0.94f, h * 0.08f)
                        lineTo(w * 0.94f, h * 0.52f)
                        lineTo(w * 0.89f, h * 0.44f)
                        lineTo(w * 0.84f, h * 0.52f)
                        close()
                    }
                    drawPath(bannerPath, palette.crimsonBanner.copy(alpha = 0.92f))
                    drawPath(bannerPath, palette.accent, style = Stroke(width = 1.2.dp.toPx()))

                    // Original soaring wyvern silhouette in sky
                    val wyvern = Path().apply {
                        val wx = w * 0.72f
                        val wy = h * 0.22f
                        moveTo(wx, wy)
                        quadraticTo(wx - 14.dp.toPx(), wy - 10.dp.toPx(), wx - 24.dp.toPx(), wy - 2.dp.toPx())
                        quadraticTo(wx - 10.dp.toPx(), wy + 2.dp.toPx(), wx, wy + 4.dp.toPx())
                        quadraticTo(wx + 12.dp.toPx(), wy - 9.dp.toPx(), wx + 22.dp.toPx(), wy - 3.dp.toPx())
                        quadraticTo(wx + 9.dp.toPx(), wy + 3.dp.toPx(), wx, wy + 4.dp.toPx())
                        close()
                    }
                    drawPath(wyvern, Color(0xFF0A0C11))
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(palette.ironTop, palette.ironBottom)))
                )
            }

            // Crown + Title overlay
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                IronRealmCrownEmblem(size = 24.dp)
                Text(
                    text = "EXECUTING",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = 3.sp,
                    color = Color(0xFFF6ECD4)
                )
                Text(
                    text = "DISCIPLINE BUILDS A STRONGER REALM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.accentBright
                )
            }
        }
    }
}

@Composable
fun IronRealmCrownEmblem(
    size: Dp = 24.dp,
    tint: Color? = null
) {
    val palette = LocalIronRealmColors.current
    val gold = tint ?: palette.accentBright
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val crown = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.32f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.68f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.88f, h * 0.78f)
            close()
        }
        drawPath(crown, gold)
        drawRect(gold, Offset(w * 0.12f, h * 0.82f), Size(w * 0.76f, h * 0.10f))
    }
}

/**
 * Centerpiece Home Shield Crest Trio: THIS WEEK | Flaming DAY STREAK | WEEKLY %
 */
@Composable
fun IronRealmCrestStatTrio(
    thisWeekDone: Int,
    streakDays: Int,
    weeklyPercent: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IronRealmIronPanel(
            modifier = Modifier.weight(1f),
            cornerRadius = 14.dp,
            padding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.emberGlow, modifier = Modifier.size(16.dp))
                Text(
                    text = "$thisWeekDone",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )
                Text(
                    text = "THIS WEEK",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                    color = palette.inkMuted,
                    maxLines = 1
                )
            }
        }

        // Center Hero Streak Shield with subtle flame rim
        Box(
            modifier = Modifier
                .weight(1.22f)
                .then(
                    if (!resolved.liteMode) {
                        Modifier.drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(palette.emberGlow.copy(alpha = 0.30f), Color.Transparent)
                                ),
                                radius = size.maxDimension * 0.62f,
                                center = Offset(size.width / 2f, size.height * 0.45f)
                            )
                        }
                    } else Modifier
                )
        ) {
            IronRealmIronPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                accentHighlight = true,
                padding = PaddingValues(vertical = 13.dp, horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$streakDays",
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = palette.accentBright
                    )
                    Text(
                        text = "DAY STREAK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.inkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        IronRealmIronPanel(
            modifier = Modifier.weight(1f),
            cornerRadius = 14.dp,
            padding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = "$weeklyPercent%",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )
                Text(
                    text = "WEEKLY",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                    color = palette.inkMuted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Engraved antique-gold progress bar with riveted metallic ends.
 */
@Composable
fun IronRealmEngravedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val palette = LocalIronRealmColors.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "ironRealmProgress"
    )
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(palette.stoneRecessed)
            .border(1.1.dp, palette.engravedBorder, shape)
            .padding(2.dp)
    ) {
        if (anim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(anim)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.accentDeep, palette.accent, palette.accentBright)
                        )
                    )
            )
        }
    }
}

/**
 * Heraldic crest frame wrapping the app's existing habit icon types ("USE SAME Type ICONS").
 */
@Composable
fun IronRealmHeraldicIconBadge(
    iconKey: String,
    habitName: String,
    fallbackIcon: ImageVector,
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val shape = RoundedCornerShape(10.dp)
    val bg = if (completed) palette.accentSoft else palette.crimsonSoft
    val border = if (completed) palette.accent else palette.engravedBorder

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(shape)
            .background(bg)
            .border(1.2.dp, border, shape),
        contentAlignment = Alignment.Center
    ) {
        val iconRes = fluentHabitIconRes(iconKey, habitName)
        if (iconRes != null) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = if (completed) palette.accentBright else palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Golden illumination banner flash when completing a quest.
 */
@Composable
fun IronRealmGoldIlluminationOverlay(
    triggerId: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    var visible by remember { mutableStateOf(false) }
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.85f) }

    LaunchedEffect(triggerId) {
        if (triggerId <= 0 || reduceMotion || resolved.liteMode) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        alphaAnim.snapTo(0f)
        scaleAnim.snapTo(0.85f)
        alphaAnim.animateTo(1f, tween(130))
        scaleAnim.animateTo(1.0f, spring(dampingRatio = 0.65f, stiffness = 420f))
        alphaAnim.animateTo(0f, tween(340))
        visible = false
    }

    if (visible) {
        Surface(
            modifier = modifier.alpha(alphaAnim.value),
            shape = RoundedCornerShape(999.dp),
            color = palette.ironElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, palette.accentBright),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                Text(
                    text = "QUEST COMPLETE",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    color = palette.accentBright
                )
            }
        }
    }
}

/**
 * Ornate medieval portrait ring for Profile screen.
 */
@Composable
fun IronRealmPortraitFrame(
    avatarBitmap: Bitmap?,
    userInitials: String,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = (size.toPx() / 2f) + 5.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(listOf(palette.accentDeep, palette.accentBright, palette.accent, palette.accentDeep)),
                radius = r,
                center = c,
                style = Stroke(width = 3.dp.toPx())
            )
            // 4 cardinal rivets
            for (deg in listOf(0.0, 90.0, 180.0, 270.0)) {
                val rad = deg * PI / 180.0
                drawCircle(
                    color = palette.accentBright,
                    radius = 2.5.dp.toPx(),
                    center = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(palette.crimsonBanner)
                .border(2.dp, palette.engravedBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap.asImageBitmap(),
                    contentDescription = "Profile portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = userInitials,
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Color(0xFFF9EED7)
                )
            }
        }
    }
}

@Composable
fun IronRealmTopBrandBar(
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
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalIronRealmColors.current
    val haptics = LocalExecutingHaptics.current
    var menuOpen by remember { mutableStateOf(false) }

    ExecutingHeaderBarRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        leftContent = { _ ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.ironElevated)
                        .border(1.2.dp, palette.engravedBorder, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    IronRealmCrownEmblem(size = 18.dp)
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "EXECUTING",
                            fontFamily = ExecutingFonts.SourceSerif4Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            letterSpacing = 1.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.engravedBorder)
                        ) {
                            Text(
                                text = "Iron Realm",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = palette.accentBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Text(
                        text = dateSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        rightContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DisciplineRankBadge(
                    rank = rankingState.highestEarnedRank,
                    size = 26.dp,
                    unlocked = true,
                    liteMode = ExecutingTheme.resolved.liteMode,
                    reduceMotion = ExecutingTheme.reduceMotion,
                    modifier = Modifier.clickable {
                        haptics.buttonPress()
                        onOpenRanksAndRewards()
                    }
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.ironElevated,
                    border = BorderStroke(1.dp, palette.engravedBorder),
                    modifier = Modifier.clickable { onCalendarClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.emberGlow, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${streakDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onToggleTheme()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle Light/Dark",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.crimsonBanner)
                        .border(1.4.dp, palette.engravedBorder, CircleShape)
                        .clickable { onProfilePhotoClick() },
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = userInitials,
                            fontFamily = ExecutingFonts.SourceSerif4Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFF9EED7)
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            menuOpen = true
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Menu", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(text = { Text("Search") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, onClick = { menuOpen = false; onSearchClick() })
                        DropdownMenuItem(text = { Text("Focus Vigil") }, leadingIcon = { Icon(Icons.Outlined.TrackChanges, null) }, onClick = { menuOpen = false; onOpenFocus() })
                        DropdownMenuItem(text = { Text("Routines") }, leadingIcon = { Icon(Icons.Outlined.Repeat, null) }, onClick = { menuOpen = false; onOpenRoutines() })
                        DropdownMenuItem(text = { Text("Goals & Milestones") }, leadingIcon = { Icon(Icons.Outlined.EmojiEvents, null) }, onClick = { menuOpen = false; onOpenGoals() })
                        DropdownMenuItem(text = { Text("Ranks & Rewards") }, leadingIcon = { Icon(Icons.Outlined.EmojiEvents, null) }, onClick = { menuOpen = false; onOpenRanksAndRewards() })
                        DropdownMenuItem(text = { Text("Premium Plans") }, leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) }, onClick = { menuOpen = false; onOpenPremiumPlans() })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("Appearance Studio") }, leadingIcon = { Icon(Icons.Outlined.Palette, null) }, onClick = { menuOpen = false; onOpenAppearanceStudio() })
                        DropdownMenuItem(text = { Text("Settings") }, leadingIcon = { Icon(Icons.Outlined.Settings, null) }, onClick = { menuOpen = false; onOpenSettings() })
                        DropdownMenuItem(text = { Text("Profile") }, leadingIcon = { Icon(Icons.Outlined.Person, null) }, onClick = { menuOpen = false; onProfileClick() })
                        DropdownMenuItem(text = { Text("Data & Backup") }, leadingIcon = { Icon(Icons.Outlined.Settings, null) }, onClick = { menuOpen = false; onOpenBackup() })
                    }
                }
            }
        }
    )
}

@Composable
fun IronRealmBottomNavBar(
    currentTab: IronRealmTab,
    onSelectTab: (IronRealmTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    val items = remember {
        IronRealmTab.entries.map { tab ->
            EditionNavItem(
                label = tab.label,
                selectedIcon = tab.icon,
                unselectedIcon = tab.icon
            )
        }
    }
    val selectedIndex = IronRealmTab.entries.indexOf(currentTab).coerceAtLeast(0)

    EditionSlidingNavBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelectIndex = { idx ->
            IronRealmTab.entries.getOrNull(idx)?.let(onSelectTab)
        },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.navPillBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.engravedBorder,
        lensFillBrush = Brush.horizontalGradient(
            listOf(palette.accent.copy(alpha = 0.24f), palette.crimsonBanner.copy(alpha = 0.22f))
        ),
        activeContentColor = palette.accentBright,
        inactiveContentColor = palette.inkMuted,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}
