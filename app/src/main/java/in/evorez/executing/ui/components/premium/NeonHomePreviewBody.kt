package `in`.evorez.executing.ui.components.premium

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.LocalLuminaColors
import `in`.evorez.executing.ui.screens.lumina.LuminaGlassCard
import `in`.evorez.executing.ui.screens.lumina.LuminaProgressRing
import `in`.evorez.executing.ui.screens.lumina.LuminaSunriseBackdrop
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.MochiBackdrop
import `in`.evorez.executing.ui.screens.mochi.MochiClayCard
import `in`.evorez.executing.ui.screens.mochi.MochiClayProgressBar
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.LocalNeonColors
import `in`.evorez.executing.ui.screens.neon.NeonBackdropCanvas
import `in`.evorez.executing.ui.screens.neon.NeonGlassCard
import `in`.evorez.executing.ui.screens.neon.NeonProgressRing
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexBackdropCanvas
import `in`.evorez.executing.ui.screens.vertex.VertexExecutionScoreCard
import `in`.evorez.executing.ui.screens.vertex.VertexGlassCard
import `in`.evorez.executing.ui.screens.vertex.VertexHeroRing
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalExecutingColors
import `in`.evorez.executing.ui.theme.LocalResolvedAppearance
import `in`.evorez.executing.ui.theme.buildAuraExecutingColors
import `in`.evorez.executing.ui.theme.buildExecutingColors
import `in`.evorez.executing.ui.theme.buildLuminaExecutingColors
import `in`.evorez.executing.ui.theme.buildMochiExecutingColors
import `in`.evorez.executing.ui.theme.buildNeonExecutingColors
import `in`.evorez.executing.ui.theme.buildVertexExecutingColors

/**
 * Provides an isolated theme & edition palette context for rendering authentic
 * edition Home previews without mutating user settings or persistent state.
 */
@Composable
fun EditionPreviewHost(
    edition: AppEdition,
    isDark: Boolean,
    forceLightweight: Boolean = false,
    content: @Composable () -> Unit
) {
    val hostResolved = ExecutingTheme.resolved
    val lightweight = forceLightweight || hostResolved.liteMode
    val previewResolved = remember(hostResolved, edition, isDark, lightweight) {
        hostResolved.copy(
            edition = edition,
            baseAppearance = if (isDark) BaseAppearance.AMOLED else BaseAppearance.WHITE,
            isDark = isDark,
            liteMode = lightweight,
            glassEnabled = if (lightweight) false else hostResolved.glassEnabled,
            blurEnabled = if (lightweight) false else hostResolved.blurEnabled,
            illustrationsEnabled = if (lightweight) false else hostResolved.illustrationsEnabled,
            shadowsEnabled = if (lightweight) false else hostResolved.shadowsEnabled,
            glowEnabled = if (lightweight) false else hostResolved.glowEnabled
        )
    }

    val previewExecutingColors = remember(edition, isDark) {
        when (edition) {
            AppEdition.CLASSIC -> buildExecutingColors(
                baseAppearance = if (isDark) BaseAppearance.AMOLED else BaseAppearance.WHITE,
                accentPalette = AccentPalette.CRIMSON,
                systemIsDark = isDark
            )
            AppEdition.VERTEX -> buildVertexExecutingColors(darkMode = isDark)
            AppEdition.NEON -> buildNeonExecutingColors(darkMode = isDark)
            AppEdition.LUMINA -> buildLuminaExecutingColors(darkMode = isDark)
            AppEdition.MOCHI -> buildMochiExecutingColors(darkMode = isDark)
            AppEdition.AURA -> buildAuraExecutingColors(darkMode = isDark)
        }
    }

    val vertexColors = remember(isDark) { vertexColorsFor(isDark = isDark) }
    val neonColors = remember(isDark) { neonColorsFor(isDark = isDark) }
    val luminaColors = remember(isDark) { buildLuminaPalette(darkMode = isDark) }
    val mochiColors = remember(isDark) { buildMochiPalette(darkMode = isDark) }
    val auraColors = remember(isDark) { buildAuraPalette(isDark = isDark) }

    CompositionLocalProvider(
        LocalResolvedAppearance provides previewResolved,
        LocalExecutingColors provides previewExecutingColors,
        LocalVertexColors provides vertexColors,
        LocalNeonColors provides neonColors,
        LocalLuminaColors provides luminaColors,
        LocalMochiColors provides mochiColors,
        LocalAuraColors provides auraColors
    ) {
        content()
    }
}

/**
 * Authentic Home dashboard preview rendered using each edition's real palette,
 * backdrop, surfaces, progress rings, and typography on isolated sample data.
 */
@Composable
fun EditionHomePreview(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false,
    interactive: Boolean = false,
    forceLightweight: Boolean = false,
    showFloatingNavBar: Boolean = true,
    onHabitToggle: ((String) -> Unit)? = null
) {
    EditionPreviewHost(
        edition = data.edition,
        isDark = data.isDark,
        forceLightweight = forceLightweight
    ) {
        when (data.edition) {
            AppEdition.CLASSIC -> ClassicHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
            AppEdition.VERTEX -> VertexHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
            AppEdition.NEON -> NeonHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
            AppEdition.LUMINA -> LuminaHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
            AppEdition.MOCHI -> MochiHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
            AppEdition.AURA -> AuraHomePreviewBody(
                data = data,
                modifier = modifier,
                compactMode = compactMode,
                interactive = interactive,
                showFloatingNavBar = showFloatingNavBar,
                onHabitToggle = onHabitToggle
            )
        }
    }
}

@Composable
internal fun ClassicHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val colors = ExecutingTheme.colors
    val visibleHabits = if (compactMode) data.habits.take(4) else data.habits
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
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
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 12.dp)
        ) {
            PreviewBrandHeaderRow(
                editionBadge = null,
                streakDays = data.streakDays,
                textColor = colors.textPrimary,
                accentColor = colors.accent,
                badgeBg = colors.accentSoft,
                compactMode = compactMode
            )

            ExecutingCard(
                accentBorder = true,
                customPadding = PaddingValues(if (compactMode) 11.dp else 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = data.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            maxLines = 1
                        )
                        Text(
                            text = "${data.completedCount} of ${data.totalCount} Complete",
                            style = (if (compactMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                                .copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Score ${data.executionScore} · ${data.focusMinutesToday}m focus",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    ExecutingProgressRing(
                        progress = data.completionFraction,
                        centerLabel = "${data.completionPercent}%",
                        centerSubLabel = "${data.completedCount}/${data.totalCount}",
                        size = if (compactMode) 64.dp else 86.dp,
                        strokeWidth = if (compactMode) 6.dp else 8.dp,
                        trackColor = colors.surfaceMuted,
                        progressColor = colors.accent
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 8.dp)) {
                visibleHabits.forEach { habit ->
                    ExecutingCard(
                        customPadding = PaddingValues(
                            horizontal = if (compactMode) 10.dp else 14.dp,
                            vertical = if (compactMode) 7.dp else 11.dp
                        ),
                        onClick = if (interactive && onHabitToggle != null) {
                            { onHabitToggle(habit.id) }
                        } else null
                    ) {
                        PreviewHabitRowContent(
                            habit = habit,
                            textPrimary = colors.textPrimary,
                            textSecondary = colors.textSecondary,
                            accent = colors.accent,
                            doneColor = colors.success,
                            iconBg = colors.surfaceMuted,
                            compactMode = compactMode
                        )
                    }
                }
            }
        }

        if (showFloatingNavBar) {
            EditionPreviewFloatingPill(
                containerColor = colors.glassFill,
                borderColor = colors.border,
                activeColor = colors.accent,
                inactiveColor = colors.textTertiary,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun VertexHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val palette = LocalVertexColors.current
    val visibleHabits = if (compactMode) data.habits.take(3) else data.habits
    Box(modifier = modifier.fillMaxSize()) {
        VertexBackdropCanvas(modifier = Modifier.fillMaxSize())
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
                editionBadge = "VERTEX",
                streakDays = data.streakDays,
                textColor = palette.inkPrimary,
                accentColor = palette.accent,
                badgeBg = palette.accentSoft,
                compactMode = compactMode
            )

            VertexExecutionScoreCard(
                scorePercent = data.executionScore,
                deltaLabel = data.scoreDeltaLabel,
                barHeights = data.weeklyTrend.takeLast(5)
            )

            VertexGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compactMode) 10.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VertexHeroRing(
                        progress = data.completionFraction,
                        centerLabel = "${data.completedCount}/${data.totalCount}",
                        subLabel = "${data.completionPercent}%",
                        size = if (compactMode) 62.dp else 80.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(R.string.ui_today_s_execution),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${data.rankTitle} · Best ${data.bestStreakDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            visibleHabits.forEach { habit ->
                VertexGlassCard(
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
                            doneColor = palette.accent,
                            iconBg = palette.cardSoft,
                            compactMode = compactMode
                        )
                    }
                }
            }
        }

        if (showFloatingNavBar) {
            EditionPreviewFloatingPill(
                containerColor = palette.cardBg,
                borderColor = palette.accent.copy(alpha = 0.34f),
                activeColor = palette.accent,
                inactiveColor = palette.inkMuted,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun NeonHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val palette = LocalNeonColors.current
    val visibleHabits = if (compactMode) data.habits.take(3) else data.habits
    Box(modifier = modifier.fillMaxSize()) {
        NeonBackdropCanvas(modifier = Modifier.fillMaxSize())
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
                editionBadge = "NEON",
                streakDays = data.streakDays,
                textColor = palette.inkPrimary,
                accentColor = palette.cyan,
                badgeBg = palette.cyan.copy(alpha = 0.14f),
                compactMode = compactMode
            )

            NeonGlassCard(chamfered = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compactMode) 10.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeonProgressRing(
                        percent = data.completionPercent,
                        subtitle = if (compactMode) "DONE" else "DAILY COMPLETE",
                        size = if (compactMode) 68.dp else 92.dp,
                        strokeDp = if (compactMode) 7.dp else 9.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SCORE ${data.executionScore} ///",
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compactMode) 11.sp else 13.sp,
                            color = palette.cyan,
                            maxLines = 1
                        )
                        Text(
                            text = "${data.completedCount}/${data.totalCount} protocols",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 1
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, day ->
                                val lit = idx != 3
                                Box(
                                    modifier = Modifier
                                        .size(if (compactMode) 15.dp else 20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (lit) palette.cyan.copy(alpha = 0.22f) else palette.cardSoft
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            color = if (lit) palette.cyan.copy(alpha = 0.7f) else palette.cardBorder,
                                            shape = RoundedCornerShape(4.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day,
                                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                        fontSize = if (compactMode) 7.sp else 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (lit) palette.cyan else palette.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            visibleHabits.forEach { habit ->
                NeonGlassCard(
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
                            accent = palette.cyan,
                            doneColor = palette.lime,
                            iconBg = palette.cardSoft,
                            compactMode = compactMode
                        )
                    }
                }
            }
        }

        if (showFloatingNavBar) {
            EditionPreviewFloatingPill(
                containerColor = palette.cardBg,
                borderColor = palette.cyan.copy(alpha = 0.42f),
                activeColor = palette.cyan,
                inactiveColor = palette.inkMuted,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun LuminaHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val palette = LocalLuminaColors.current
    val visibleHabits = if (compactMode) data.habits.take(3) else data.habits
    LuminaSunriseBackdrop(modifier = modifier.fillMaxSize()) {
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
                editionBadge = "LUMINA",
                streakDays = data.streakDays,
                textColor = palette.inkPrimary,
                accentColor = palette.violet,
                badgeBg = palette.violetSoft,
                compactMode = compactMode
            )

            LuminaGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compactMode) 10.dp else 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LuminaProgressRing(
                        progress = data.completionFraction,
                        percentText = "${data.completionPercent}%",
                        subtitleText = "${data.completedCount}/${data.totalCount} done",
                        deltaText = if (compactMode) null else data.scoreDeltaLabel,
                        ringSize = if (compactMode) 68.dp else 94.dp,
                        strokeWidth = if (compactMode) 7.dp else 10.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = data.greeting,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.violet,
                            maxLines = 1
                        )
                        Text(
                            text = "Execution Score ${data.executionScore}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 1
                        )
                        PreviewMiniTrendBars(
                            values = data.weeklyTrend.takeLast(5),
                            barColor = palette.violet,
                            trackColor = palette.violetSoft,
                            height = if (compactMode) 18.dp else 24.dp
                        )
                    }
                }
            }

            visibleHabits.forEach { habit ->
                LuminaGlassCard(
                    onClick = if (interactive && onHabitToggle != null) {
                        { onHabitToggle(habit.id) }
                    } else null
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactMode) 10.dp else 14.dp,
                                vertical = if (compactMode) 7.dp else 11.dp
                            )
                    ) {
                        PreviewHabitRowContent(
                            habit = habit,
                            textPrimary = palette.inkPrimary,
                            textSecondary = palette.inkSecondary,
                            accent = palette.violet,
                            doneColor = palette.emerald,
                            iconBg = palette.cardSoft,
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
                activeColor = palette.violet,
                inactiveColor = palette.inkMuted,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun MochiHomePreviewBody(
    data: EditionPreviewData,
    modifier: Modifier = Modifier,
    compactMode: Boolean,
    interactive: Boolean,
    showFloatingNavBar: Boolean,
    onHabitToggle: ((String) -> Unit)?
) {
    val palette = LocalMochiColors.current
    val visibleHabits = if (compactMode) data.habits.take(3) else data.habits
    MochiBackdrop(modifier = modifier.fillMaxSize()) {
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
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 12.dp)
        ) {
            PreviewBrandHeaderRow(
                editionBadge = "MOCHI",
                streakDays = data.streakDays,
                textColor = palette.inkPrimary,
                accentColor = palette.purpleBottom,
                badgeBg = palette.purpleSoft,
                compactMode = compactMode
            )

            MochiClayCard(
                cornerRadius = if (compactMode) 20.dp else 26.dp,
                padding = PaddingValues(if (compactMode) 11.dp else 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.ui_daily_rhythm),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "${data.completedCount}/${data.totalCount} habits · Score ${data.executionScore}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.mintSoft
                    ) {
                        Text(
                            text = "${data.completionPercent}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.mint,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(if (compactMode) 8.dp else 11.dp))
                MochiClayProgressBar(
                    progress = data.completionFraction,
                    height = if (compactMode) 10.dp else 13.dp
                )
            }

            visibleHabits.forEach { habit ->
                MochiClayCard(
                    cornerRadius = if (compactMode) 18.dp else 22.dp,
                    elevated = !habit.completed,
                    padding = PaddingValues(
                        horizontal = if (compactMode) 10.dp else 14.dp,
                        vertical = if (compactMode) 7.dp else 11.dp
                    ),
                    onClick = if (interactive && onHabitToggle != null) {
                        { onHabitToggle(habit.id) }
                    } else null
                ) {
                    PreviewHabitRowContent(
                        habit = habit,
                        textPrimary = palette.inkPrimary,
                        textSecondary = palette.inkSecondary,
                        accent = palette.purpleBottom,
                        doneColor = palette.mint,
                        iconBg = palette.clayWell,
                        compactMode = compactMode
                    )
                }
            }
        }

        if (showFloatingNavBar) {
            EditionPreviewFloatingPill(
                containerColor = palette.clayElevated,
                borderColor = palette.cardBorder,
                activeColor = palette.purpleBottom,
                inactiveColor = palette.inkMuted,
                compactMode = compactMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
