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
