package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingHeaderAvatarButton
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons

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
