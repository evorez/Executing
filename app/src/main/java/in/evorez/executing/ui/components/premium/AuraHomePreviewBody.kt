package `in`.evorez.executing.ui.components.premium

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.screens.aura.AuraCard
import `in`.evorez.executing.ui.screens.aura.AuraWaveBackdrop
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Provides an isolated theme & edition palette context for rendering authentic
 * edition Home previews without mutating user settings or persistent state.
 */
@Composable
internal fun AuraHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val palette = LocalAuraColors.current
    val visibleHabits = if (compactMode) data.habits.take(3) else data.habits
    AuraWaveBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .let { if (!compactMode) it.verticalScroll(rememberScrollState()) else it }
                .padding(
                    start = if (compactMode) 11.dp else 16.dp,
                    end = if (compactMode) 11.dp else 16.dp,
                    top = if (compactMode) 10.dp else 12.dp,
                    bottom = if (showFloatingNavBar) (if (compactMode) 52.dp else 88.dp) else 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 7.dp else 11.dp)
        ) {
            PreviewBrandHeaderRow(
                editionBadge = "AURA",
                streakDays = data.streakDays,
                textColor = palette.inkPrimary,
                accentColor = palette.accent,
                badgeBg = palette.accentSoft,
                compactMode = compactMode
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactMode) 7.dp else 10.dp)
            ) {
                AuraCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = if (compactMode) 16.dp else 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(if (compactMode) 9.dp else 13.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(stringResource(R.string.ui_execution),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compactMode) 8.sp else 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.inkMuted
                        )
                        Text(
                            text = "${data.executionScore}",
                            style = (if (compactMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                                .copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                            color = palette.inkPrimary
                        )
                        PreviewMiniTrendBars(
                            values = data.weeklyTrend.takeLast(5),
                            barColor = palette.accent,
                            trackColor = palette.accentSoft,
                            height = if (compactMode) 12.dp else 16.dp
                        )
                    }
                }
                AuraCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = if (compactMode) 16.dp else 20.dp,
                    softFill = true
                ) {
                    Column(
                        modifier = Modifier.padding(if (compactMode) 9.dp else 13.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(stringResource(R.string.ui_today),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compactMode) 8.sp else 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.inkMuted
                        )
                        Text(
                            text = "${data.completedCount}/${data.totalCount}",
                            style = (if (compactMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                                .copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                            color = palette.accent
                        )
                        Text(
                            text = "${data.completionPercent}% complete",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compactMode) 9.sp else 11.sp),
                            color = palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Signature Aura 5-Day Habit Matrix Widget
            AuraCard(cornerRadius = if (compactMode) 16.dp else 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compactMode) 9.dp else 13.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactMode) 5.dp else 7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_5_day_habit_matrix),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(if (compactMode) 7.dp else 11.dp)) {
                            listOf("M", "T", "W", "T", "F").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = palette.inkMuted
                                )
                            }
                        }
                    }
                    visibleHabits.take(3).forEachIndexed { rIdx, habit ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compactMode) 9.5.sp else 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 10.dp)) {
                                for (col in 0..4) {
                                    val filled = if (col == 4) habit.completed else ((rIdx + col) % 4 != 2)
                                    Box(
                                        modifier = Modifier
                                            .size(if (compactMode) 9.dp else 12.dp)
                                            .clip(CircleShape)
                                            .background(if (filled) palette.accent else palette.accentSoft)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            visibleHabits.forEach { habit ->
                AuraCard(
                    cornerRadius = if (compactMode) 16.dp else 20.dp,
                    onClick = if (interactive && onHabitToggle != null) {
                        { onHabitToggle(habit.id) }
                    } else null
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = if (compactMode) 10.dp else 14.dp,
                            vertical = if (compactMode) 7.dp else 11.dp
                        )
                    ) {
                        PreviewHabitRowContent(
                            habit = habit,
                            textPrimary = palette.inkPrimary,
                            textSecondary = palette.inkSecondary,
                            accent = palette.accent,
                            doneColor = palette.mintInk,
                            iconBg = palette.accentSoft,
                            compactMode = compactMode
                        )
                    }
                }
            }
        }

        if (showFloatingNavBar) {
            EditionPreviewFloatingPill(
                containerColor = palette.cardBg,
                borderColor = palette.cardBorder,
                activeColor = palette.accent,
                inactiveColor = palette.inkMuted,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun PreviewBrandHeaderRow(
    editionBadge: String?,
    streakDays: Int,
    textColor: Color,
    accentColor: Color,
    badgeBg: Color,
    compactMode: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ExecutingTopLeftBrand(
            editionSuffix = if (compactMode) null else editionBadge,
            textColor = textColor,
            iconSize = if (compactMode) 24.dp else 30.dp,
            fontSize = if (compactMode) 12.sp else 15.sp,
            letterSpacing = 0.7.sp,
            fontWeight = FontWeight.ExtraBold,
            stackEditionPillBelow = false
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = badgeBg,
            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compactMode) 7.dp else 9.dp,
                    vertical = if (compactMode) 3.dp else 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(if (compactMode) 11.dp else 13.dp)
                )
                Text(
                    text = "${streakDays}d",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactMode) 9.5.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentColor
                )
            }
        }
    }
}

@Composable
internal fun PreviewHabitRowContent(
    habit: EditionPreviewHabit,
    textPrimary: Color,
    textSecondary: Color,
    accent: Color,
    doneColor: Color,
    iconBg: Color,
    compactMode: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compactMode) 26.dp else 34.dp)
                .clip(RoundedCornerShape(if (compactMode) 8.dp else 10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = fluentHabitIconRes(habit.iconKey)),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compactMode) 16.dp else 21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.name,
                style = (if (compactMode) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium)
                    .copy(fontWeight = FontWeight.SemiBold),
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (habit.completed) habit.completedDetail else habit.detail,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactMode) 9.5.sp else 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (habit.completed) doneColor else textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(if (compactMode) 18.dp else 24.dp)
                .clip(CircleShape)
                .background(if (habit.completed) doneColor else Color.Transparent)
                .border(
                    width = 1.4.dp,
                    color = if (habit.completed) doneColor else accent.copy(alpha = 0.55f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (habit.completed) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compactMode) 11.dp else 14.dp)
                )
            }
        }
    }
}

@Composable
internal fun PreviewMiniTrendBars(
    values: List<Float>,
    barColor: Color,
    trackColor: Color,
    height: Dp
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val count = values.size.coerceAtLeast(1)
        val slotW = size.width / count
        val barW = slotW * 0.54f
        values.forEachIndexed { idx, frac ->
            val x = idx * slotW + (slotW - barW) / 2f
            val clamped = frac.coerceIn(0.18f, 1f)
            val barH = size.height * clamped
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = barColor.copy(alpha = 0.55f + 0.45f * clamped),
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Composable
internal fun EditionPreviewFloatingPill(
    containerColor: Color,
    borderColor: Color,
    activeColor: Color,
    inactiveColor: Color,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val navIcons = remember {
        listOf(
            Icons.Outlined.Home,
            Icons.Outlined.CalendarToday,
            Icons.Outlined.BarChart,
            Icons.Outlined.Adjust
        )
    }
    Surface(
        modifier = modifier
            .padding(
                horizontal = if (compactMode) 16.dp else 24.dp,
                vertical = if (compactMode) 8.dp else 12.dp
            )
            .fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = containerColor.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (compactMode) 2.dp else 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactMode) 12.dp else 18.dp,
                    vertical = if (compactMode) 6.dp else 9.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navIcons.forEachIndexed { idx, icon ->
                val active = idx == 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) activeColor.copy(alpha = 0.16f) else Color.Transparent)
                        .padding(
                            horizontal = if (compactMode) 8.dp else 12.dp,
                            vertical = if (compactMode) 3.dp else 5.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) activeColor else inactiveColor,
                        modifier = Modifier.size(if (compactMode) 14.dp else 18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Portrait device-framed card hosting an authentic edition Home preview.
 * Used inside the Premium snapping carousel and selector showcases.
 */
@Composable
fun EditionPreviewCard(
    edition: AppEdition,
    modifier: Modifier = Modifier,
    isDark: Boolean = EditionPreviewCatalog.defaultDarkFor(edition),
    isCurrentEdition: Boolean = false,
    forceLightweight: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val style = EditionShowcaseTokens.resolve(edition, isDark)
    val previewData = remember(edition, isDark) {
        EditionPreviewCatalog.sampleData(edition = edition, isDark = isDark)
    }
    val editionName = EditionPreviewCatalog.titleFor(edition)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Preview $editionName Edition full screen"
            },
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(
            width = if (isCurrentEdition) 1.6.dp else 1.dp,
            color = if (isCurrentEdition) style.accent else colors.border
        ),
        shadowElevation = if (ExecutingTheme.resolved.shadowsEnabled) 6.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Portrait phone-framed live preview window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        width = 1.dp,
                        color = style.borderColor.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                EditionHomePreview(
                    data = previewData,
                    compactMode = true,
                    interactive = false,
                    forceLightweight = forceLightweight,
                    showFloatingNavBar = true
                )

                // Subtle simulated status bar strip for authentic phone proportion
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "9:41",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = style.textPrimary.copy(alpha = 0.65f)
                    )
                    if (isCurrentEdition) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = style.accent
                        ) {
                            Text(stringResource(R.string.ui_active),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (isDark) Color(0xFF0A0D12) else Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Edition title, highlights, and Explore cue
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = EditionPreviewCatalog.tagFor(edition),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = style.accent,
                            maxLines = 1
                        )
                        Text(
                            text = "$editionName Edition",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = style.accent.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, style.accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = null,
                                tint = style.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(stringResource(R.string.ui_explore),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = style.accent
                            )
                        }
                    }
                }

                Text(
                    text = EditionPreviewCatalog.subtitleFor(edition),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Snapping portrait preview carousel (72–82% phone width) for the Premium screen,
 * paired with accessible prev/next controls and page indicators.
 */
@Composable
fun EditionPreviewCarousel(
    currentEdition: AppEdition,
    modifier: Modifier = Modifier,
    onOpenFullScreen: (AppEdition) -> Unit = {}
) {
    val editions = EditionPreviewCatalog.orderedEditions
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()

    val initialPage = remember(currentEdition) {
        editions.indexOf(currentEdition).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { editions.size })
    val activeEdition = editions[pagerState.currentPage.coerceIn(0, editions.lastIndex)]
    val activeAccent = EditionShowcaseTokens.resolve(
        edition = activeEdition,
        isDark = EditionPreviewCatalog.defaultDarkFor(activeEdition)
    ).accent

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val horizontalPeek = (maxWidth * 0.11f).coerceIn(24.dp, 56.dp)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = horizontalPeek),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val edition = editions[page]
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    .let { abs(it).coerceIn(0f, 1f) }
                val cardScale = if (policy.isReduced || policy.liteModeApplied) {
                    1f
                } else {
                    1f - pageOffset * 0.055f
                }
                val cardAlpha = if (policy.isReduced) 1f else (1f - pageOffset * 0.24f)

                EditionPreviewCard(
                    edition = edition,
                    isCurrentEdition = edition == currentEdition,
                    forceLightweight = policy.liteModeApplied,
                    onClick = {
                        haptics.buttonPress()
                        onOpenFullScreen(edition)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        }
                )
            }
        }

        // Accessible Prev / Dots / Next bar + Full-Screen trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.a11y_previous_edition_preview),
                        tint = if (pagerState.currentPage > 0) colors.textPrimary else colors.textTertiary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    editions.forEachIndexed { idx, ed ->
                        val selected = idx == pagerState.currentPage
                        val dotAccent = EditionShowcaseTokens.resolve(
                            edition = ed,
                            isDark = EditionPreviewCatalog.defaultDarkFor(ed)
                        ).accent
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (selected) 20.dp else 7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) dotAccent else colors.border)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val next = (pagerState.currentPage + 1).coerceAtMost(editions.lastIndex)
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                    enabled = pagerState.currentPage < editions.lastIndex,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.a11y_next_edition_preview),
                        tint = if (pagerState.currentPage < editions.lastIndex) colors.textPrimary else colors.textTertiary
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.buttonPress()
                    onOpenFullScreen(activeEdition)
                },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInFull,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.ui_full_preview),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
        }
    }
}

/**
 * Lightweight miniature preview for Appearance Studio, Onboarding, and Upgrade sheets.
 * Renders authentic edition palette, hero progress metric, and sample rows without heavy shaders.
 */
@Composable
fun EditionCompactThumbnail(
    edition: AppEdition,
    modifier: Modifier = Modifier,
    isDark: Boolean = EditionPreviewCatalog.defaultDarkFor(edition),
    isSelected: Boolean = false,
    height: Dp = 152.dp
) {
    val previewData = remember(edition, isDark) {
        EditionPreviewCatalog.sampleData(edition = edition, isDark = isDark)
    }
    val style = EditionShowcaseTokens.resolve(edition = edition, isDark = isDark)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = if (isSelected) style.accent else style.borderColor,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        EditionHomePreview(
            data = previewData,
            compactMode = true,
            interactive = false,
            forceLightweight = true,
            showFloatingNavBar = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Immersive full-screen read-only interactive preview dialog for all 6 Editions.
 * Supports vertical scroll, horizontal edition switching, light/dark toggle,
 * temporary harmless habit check-offs, dynamic system-bar contrast, and safe-area clearance.
 */
@Composable
