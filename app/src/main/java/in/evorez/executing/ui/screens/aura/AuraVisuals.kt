package `in`.evorez.executing.ui.screens.aura

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.navigation.AuraLiquidGlassNavBar
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Immutable
data class AuraPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val cardBg: Color,
    val cardSoftBg: Color,
    val cardBorder: Color,
    val navBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val accentMid: Color,
    val mintBg: Color,
    val mintInk: Color,
    val peachBg: Color,
    val peachInk: Color,
    val skyBg: Color,
    val skyInk: Color,
    val danger: Color,
    val chipInactiveBg: Color,
    val shadowColor: Color
)

fun buildAuraPalette(
    isDark: Boolean,
    accentOverride: Color? = null
): AuraPalette {
    val accent = accentOverride ?: if (isDark) Color(0xFF8C7EF8) else Color(0xFF7364F0)
    val accentDeep = if (accentOverride != null) {
        lerp(accentOverride, Color.Black, if (isDark) 0.16f else 0.20f)
    } else if (isDark) {
        Color(0xFF7060ED)
    } else {
        Color(0xFF5D4DE0)
    }
    val accentMid = if (accentOverride != null) {
        lerp(accentOverride, Color.White, if (isDark) 0.24f else 0.26f)
    } else if (isDark) {
        Color(0xFFA79CFA)
    } else {
        Color(0xFF9487F6)
    }
    return if (!isDark) {
        val soft = if (accentOverride != null) lerp(Color.White, accentOverride, 0.14f) else Color(0xFFECE8FC)
        AuraPalette(
            isDark = false,
            bgTop = Color(0xFFFCFCFE),
            bgBottom = Color(0xFFECEAF8),
            wavePrimary = Color(0xFFDFDAF8),
            waveSecondary = Color(0xFFEBE7FC),
            cardBg = Color(0xFFFFFFFF),
            cardSoftBg = Color(0xFFF6F4FC),
            cardBorder = Color(0xFFDAD4F2),
            navBg = Color(0xF5FFFFFF),
            inkPrimary = Color(0xFF141320),
            inkSecondary = Color(0xFF5A5870),
            inkMuted = Color(0xFF8C89A3),
            accent = accent,
            accentDeep = accentDeep,
            accentSoft = soft,
            accentMid = accentMid,
            mintBg = Color(0xFFDCF7EA),
            mintInk = Color(0xFF0E8F63),
            peachBg = Color(0xFFFBF0E6),
            peachInk = Color(0xFFD97706),
            skyBg = Color(0xFFE8F1FD),
            skyInk = Color(0xFF3B82F6),
            danger = Color(0xFFEF4444),
            chipInactiveBg = Color(0xFFEBE7F7),
            shadowColor = Color(0x1C534599)
        )
    } else {
        val soft = if (accentOverride != null) lerp(Color(0xFF11101C), accentOverride, 0.26f) else Color(0xFF1E1A38)
        AuraPalette(
            isDark = true,
            bgTop = Color.Black,
            bgBottom = Color(0xFF040309),
            wavePrimary = Color(0xFF1D1838),
            waveSecondary = Color(0xFF121024),
            cardBg = Color(0xFF0E0E15),
            cardSoftBg = Color(0xFF151420),
            cardBorder = Color(0xFF2C2942),
            navBg = Color(0xEB0A0A10),
            inkPrimary = Color(0xFFF6F6FC),
            inkSecondary = Color(0xFFB9B7CF),
            inkMuted = Color(0xFF7B7894),
            accent = accent,
            accentDeep = accentDeep,
            accentSoft = soft,
            accentMid = accentMid,
            mintBg = Color(0xFF12362B),
            mintInk = Color(0xFF34D399),
            peachBg = Color(0xFF352418),
            peachInk = Color(0xFFFBBF24),
            skyBg = Color(0xFF172742),
            skyInk = Color(0xFF60A5FA),
            danger = Color(0xFFFB7185),
            chipInactiveBg = Color(0xFF161522),
            shadowColor = Color(0x72000000)
        )
    }
}

val LocalAuraColors = compositionLocalOf { buildAuraPalette(false) }

enum class AuraTab(val label: String, val icon: ImageVector) {
    TODAY("Today", ExecutingNavbarIcons.Home),
    HABITS("Habits", ExecutingNavbarIcons.Habits),
    PLANNER("Planner", ExecutingNavbarIcons.Planner),
    INSIGHTS("Insights", ExecutingNavbarIcons.Insights)
}

@Composable
fun AuraWaveBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAuraColors.current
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
                if (palette.isDark) {
                    SolidColor(Color.Black)
                } else {
                    Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgBottom))
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft atmospheric radial aura blooms in top-right and bottom-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentMid.copy(alpha = if (palette.isDark) 0.16f else 0.18f),
                        palette.accentMid.copy(alpha = 0f)
                    ),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.88f, h * 0.12f),
                radius = w * 0.72f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.skyInk.copy(alpha = if (palette.isDark) 0.10f else 0.12f),
                        palette.skyInk.copy(alpha = 0f)
                    ),
                    center = Offset(w * 0.14f, h * 0.78f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.14f, h * 0.78f),
                radius = w * 0.65f
            )

            // Layered translucent wave contours with subtle luminous rim
            val upperWave = Path().apply {
                moveTo(0f, h * 0.14f)
                cubicTo(w * 0.34f, h * 0.24f, w * 0.62f, h * 0.04f, w, h * 0.17f)
                lineTo(w, h * 0.44f)
                cubicTo(w * 0.66f, h * 0.31f, w * 0.34f, h * 0.51f, 0f, h * 0.39f)
                close()
            }
            drawPath(
                path = upperWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.waveSecondary.copy(alpha = if (palette.isDark) 0.52f else 0.72f),
                        palette.wavePrimary.copy(alpha = if (palette.isDark) 0.65f else 0.84f)
                    ),
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h * 0.44f)
                )
            )
            drawPath(
                path = upperWave,
                color = palette.accentMid.copy(alpha = if (palette.isDark) 0.16f else 0.14f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
            )

            val lowerWave = Path().apply {
                moveTo(0f, h * 0.60f)
                cubicTo(w * 0.38f, h * 0.48f, w * 0.68f, h * 0.76f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = lowerWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.wavePrimary.copy(alpha = if (palette.isDark) 0.44f else 0.66f),
                        palette.wavePrimary.copy(alpha = 0f)
                    ),
                    startY = h * 0.56f,
                    endY = h
                )
            )
        }
        content()
    }
}

@Composable
fun AuraCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    softFill: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)

    if (resolved.liteMode || !resolved.glassEnabled) {
        Surface(
            modifier = modifier
                .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
            shape = shape,
            color = if (softFill) palette.cardSoftBg else palette.cardBg,
            border = BorderStroke(1.dp, palette.cardBorder),
            shadowElevation = 0.dp
        ) {
            Column(content = content)
        }
        return
    }

    val alphaScale = resolved.effectiveTransparency.coerceIn(0.36f, 0.96f)
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenStrength = (0.48f + 0.52f * blurNorm) * resolved.effectiveGlassIntensity

    val fillBrush = remember(palette.isDark, palette.cardBg, palette.cardSoftBg, softFill, alphaScale) {
        if (!palette.isDark) {
            val baseA = if (softFill) 0.76f else 0.88f
            val midA = if (softFill) 0.64f else 0.74f
            val botA = if (softFill) 0.54f else 0.64f
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = (baseA * alphaScale).coerceIn(0.34f, 0.97f)),
                    palette.cardBg.copy(alpha = (midA * alphaScale).coerceIn(0.28f, 0.94f)),
                    palette.cardSoftBg.copy(alpha = (botA * alphaScale).coerceIn(0.24f, 0.90f))
                )
            )
        } else {
            val topColor = if (softFill) palette.cardSoftBg else lerp(palette.cardBg, palette.accent, 0.08f)
            val botColor = palette.cardBg
            Brush.linearGradient(
                listOf(
                    topColor.copy(alpha = (0.90f * alphaScale).coerceIn(0.32f, 0.96f)),
                    botColor.copy(alpha = (0.78f * alphaScale).coerceIn(0.28f, 0.92f))
                )
            )
        }
    }

    val glassBorderBrush = remember(palette.isDark, palette.cardBorder, palette.accentMid, resolved.effectiveGlassIntensity) {
        if (!palette.isDark) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    palette.cardBorder.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.84f)
                )
            )
        } else {
            val rimAlpha = (0.14f + 0.14f * resolved.effectiveGlassIntensity).coerceIn(0.10f, 0.30f)
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = rimAlpha),
                    palette.cardBorder.copy(alpha = 0.85f),
                    palette.accentMid.copy(alpha = rimAlpha * 0.9f)
                )
            )
        }
    }

    Column(
        modifier = modifier
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 8.dp else 10.dp) else 0.dp,
                shadowColor = if (palette.isDark) Color.Black.copy(alpha = 0.45f) else palette.accent.copy(alpha = 0.13f)
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (sheenStrength > 0.01f) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                        val peakAlpha = (if (palette.isDark) 0.13f else 0.46f) * sheenStrength
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = peakAlpha), Color.White.copy(alpha = 0f)),
                                startY = 0f,
                                endY = size.height * 0.48f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(BorderStroke(1.dp, glassBorderBrush), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun auraGlassChipFill(selected: Boolean = false): Brush {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    if (selected) {
        return Brush.linearGradient(listOf(palette.accentMid, palette.accentDeep))
    }
    if (resolved.liteMode || !resolved.glassEnabled) {
        return SolidColor(palette.chipInactiveBg)
    }
    val alphaScale = resolved.effectiveTransparency.coerceIn(0.38f, 0.95f)
    return if (!palette.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.82f * alphaScale).coerceIn(0.32f, 0.94f)),
                palette.chipInactiveBg.copy(alpha = (0.68f * alphaScale).coerceIn(0.28f, 0.90f))
            )
        )
    } else {
        SolidColor(palette.chipInactiveBg.copy(alpha = (0.85f * alphaScale).coerceIn(0.34f, 0.92f)))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuraTopBrandBar(
    @Suppress("UNUSED_PARAMETER") showAvatar: Boolean,
    userInitials: String,
    avatarBitmap: Bitmap? = null,
    onToggleTheme: () -> Unit = {},
    onSearchClick: () -> Unit,
    onAvatarOrProfileClick: () -> Unit,
    onProfilePhotoClick: () -> Unit = onAvatarOrProfileClick,
    onOpenSettings: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenTemplates: () -> Unit = {},
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    var menuExpanded by remember { mutableStateOf(false) }

    ExecutingHeaderBarRow(
        modifier = modifier,
        horizontalPadding = 16.dp,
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
            // Right: Dark/Light toggle + Search + Avatar (on Today) or Menu (on other tabs)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val themeToggleInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.cardSoftBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .combinedClickable(
                            interactionSource = themeToggleInteraction,
                            indication = ripple(bounded = true, radius = 17.dp),
                            onClick = {
                                haptics.segmentSwitch()
                                onToggleTheme()
                            },
                            onLongClick = {
                                haptics.segmentSwitch()
                                onOpenAppearanceStudio()
                            }
                        )
                        .semantics {
                            contentDescription = if (palette.isDark) {
                                "Switch to Light mode. Long press to open Appearance Studio"
                            } else {
                                "Switch to Dark mode. Long press to open Appearance Studio"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.a11y_search),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box {
                    val auraMaxActive = LocalPhase4Actions.current?.isMaxAuraActive == true
                    MaxAuraAvatarFrame(
                        enabled = auraMaxActive,
                        size = 34.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(palette.accentMid, palette.accentDeep)
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.a11y_profile_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (userInitials.isNotBlank()) {
                                Text(
                                    text = userInitials.take(2),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = stringResource(R.string.a11y_profile_settings),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = if (resolved.liteMode || !resolved.glassEnabled) {
                            palette.cardBg
                        } else {
                            palette.cardBg.copy(alpha = resolved.effectiveTransparency.coerceIn(0.75f, 0.96f))
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_profile_photo), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onProfilePhotoClick() }
                        )
                        DropdownMenuItem(
                            text = {
                                val p4 = LocalPhase4Actions.current
                                val badgeLabel = p4?.featuredBadgeRank?.title ?: p4?.highestEarnedRank?.title ?: "Unranked"
                                Text("Ranks & Rewards · $badgeLabel", color = palette.inkPrimary)
                            },
                            onClick = { menuExpanded = false; onOpenRanksAndRewards() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_focus_timer), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenFocus() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_goals), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenGoals() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_routines), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenRoutines() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_templates_programs), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenTemplates() }
                        )
                        val auraLibraryAction = LocalPhase4Actions.current?.openLibrary
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_executing_library), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; auraLibraryAction?.invoke() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_appearance_studio), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenAppearanceStudio() }
                        )
                        val auraCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_account_cloud_backup), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; auraCloudAction?.invoke() ?: onOpenBackup() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_backup_restore), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenBackup() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_executing_premium), color = palette.accent, fontWeight = FontWeight.SemiBold) },
                            onClick = { menuExpanded = false; onOpenPremiumPlans() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_ranks_rewards), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenRanksAndRewards() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.a11y_settings), color = palette.inkPrimary) },
                            onClick = { menuExpanded = false; onOpenSettings() }
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun AuraGradientFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAuraColors.current
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = palette.accent.copy(alpha = 0.45f),
                spotColor = palette.accent.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.accentMid, palette.accentDeep),
                    start = Offset(0f, 0f),
                    end = Offset(140f, 140f)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = stringResource(R.string.a11y_create),
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun AuraBottomNavBar(
    currentTab: AuraTab,
    onSelectTab: (AuraTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = false,
    isFocusSelected: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val tabs = AuraTab.entries
    val items = remember(tabs, showFocusTab) {
        if (!showFocusTab) {
            tabs.map { EditionNavItem(it.label, it.icon, it.icon) }
        } else {
            listOf(
                EditionNavItem(AuraTab.TODAY.label, AuraTab.TODAY.icon, AuraTab.TODAY.icon),
                EditionNavItem(AuraTab.HABITS.label, AuraTab.HABITS.icon, AuraTab.HABITS.icon),
                EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                EditionNavItem(AuraTab.PLANNER.label, AuraTab.PLANNER.icon, AuraTab.PLANNER.icon),
                EditionNavItem(AuraTab.INSIGHTS.label, AuraTab.INSIGHTS.icon, AuraTab.INSIGHTS.icon)
            )
        }
    }
    val selectedIndex = if (!showFocusTab) {
        tabs.indexOf(currentTab).coerceAtLeast(0)
    } else if (isFocusSelected) {
        2
    } else {
        when (currentTab) {
            AuraTab.TODAY -> 0
            AuraTab.HABITS -> 1
            AuraTab.PLANNER -> 3
            AuraTab.INSIGHTS -> 4
        }
    }
    // Aura renders its own Liquid Glass capsule ([AuraLiquidGlassNavBar]) inside the shell's
    // floating pill host: real backdrop blur comes from the host, and the bar owns the travelling
    // lens, its refraction rim, shadow and spring physics. Destinations, order, callbacks, the
    // optional Focus tab and navigation state are unchanged.
    val tabDescriptions = if (!showFocusTab) {
        listOf(
            stringResource(R.string.a11y_aura_tab_today),
            stringResource(R.string.a11y_aura_tab_habits),
            stringResource(R.string.a11y_aura_tab_planner),
            stringResource(R.string.a11y_aura_tab_insights)
        )
    } else {
        listOf(
            stringResource(R.string.a11y_aura_tab_today),
            stringResource(R.string.a11y_aura_tab_habits),
            stringResource(R.string.a11y_aura_tab_focus),
            stringResource(R.string.a11y_aura_tab_planner),
            stringResource(R.string.a11y_aura_tab_insights)
        )
    }
    AuraLiquidGlassNavBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelectIndex = { idx ->
            if (!showFocusTab) {
                tabs.getOrNull(idx)?.let(onSelectTab)
            } else {
                when (idx) {
                    0 -> onSelectTab(AuraTab.TODAY)
                    1 -> onSelectTab(AuraTab.HABITS)
                    2 -> onSelectFocus()
                    3 -> onSelectTab(AuraTab.PLANNER)
                    4 -> onSelectTab(AuraTab.INSIGHTS)
                }
            }
        },
        activeContentColor = palette.accent,
        inactiveContentColor = palette.inkSecondary,
        tabDescriptions = tabDescriptions,
        hostedInExternalPill = useExternalGlassSurface,
        iconSize = 22.dp,
        labelFontSize = 11.5.sp,
        showNavLabels = ExecutingTheme.settings.showNavLabels,
        onInteractionChanged = onInteractionChanged
    )
}
