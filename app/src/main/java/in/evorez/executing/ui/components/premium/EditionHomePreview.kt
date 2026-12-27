package `in`.evorez.executing.ui.components.premium

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ConfigureEdgeToEdgeDialogWindow
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.screens.aura.AuraCard
import `in`.evorez.executing.ui.screens.aura.AuraWaveBackdrop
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
import kotlinx.coroutines.launch
import kotlin.math.abs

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
private fun ClassicHomePreviewBody(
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
private fun VertexHomePreviewBody(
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
                        Text(
                            text = "Today's Execution",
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
private fun NeonHomePreviewBody(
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
private fun LuminaHomePreviewBody(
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
private fun MochiHomePreviewBody(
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
                        Text(
                            text = "Daily Rhythm",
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
private fun AuraHomePreviewBody(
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
                        Text(
                            text = "EXECUTION",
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
                        Text(
                            text = "TODAY",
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
                        Text(
                            text = "5-Day Habit Matrix",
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
private fun PreviewBrandHeaderRow(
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
private fun PreviewHabitRowContent(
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
private fun PreviewMiniTrendBars(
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
private fun EditionPreviewFloatingPill(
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
                            Text(
                                text = "ACTIVE",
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
                            Text(
                                text = "Explore",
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
                Text(
                    text = "Full Preview",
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
fun FullScreenEditionPreview(
    initialEdition: AppEdition,
    onDismiss: () -> Unit,
    initialDark: Boolean? = null,
    onSelectEdition: ((AppEdition) -> Unit)? = null
) {
    val editions = EditionPreviewCatalog.orderedEditions
    val initialIndex = remember(initialEdition) {
        editions.indexOf(initialEdition).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { editions.size })
    val scope = rememberCoroutineScope()
    val haptics = LocalExecutingHaptics.current

    val activeEdition = editions[pagerState.currentPage.coerceIn(0, editions.lastIndex)]
    val darkOverrides = remember {
        mutableStateMapOf<AppEdition, Boolean>().apply {
            if (initialDark != null) put(initialEdition, initialDark)
        }
    }
    var toggledHabitIds by rememberSaveable { mutableStateOf(emptySet<String>()) }

    val previewIsDark = darkOverrides[activeEdition] ?: EditionPreviewCatalog.defaultDarkFor(activeEdition)
    val style = EditionShowcaseTokens.resolve(activeEdition, previewIsDark)
    val topBarBg = if (previewIsDark) Color(0xFF0A0D14) else Color(0xFFF6F7FB)
    val topBarText = if (previewIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val topBarMuted = if (previewIsDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val topBarBorder = if (previewIsDark) Color(0xFF23293A) else Color(0xFFD8DFEC)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        ConfigureEdgeToEdgeDialogWindow(
            lightStatusBars = !previewIsDark,
            lightNavigationBars = !previewIsDark
        )
        // Dynamically adapt status & navigation bar icon contrast inside the preview dialog window,
        // automatically restoring its bar appearance on dismiss.
        ExecutingSystemBarsEffect(
            lightStatusBars = !previewIsDark,
            lightNavigationBars = !previewIsDark,
            targetWindow = dialogWindow
        )
        val safeInsets = rememberSafeAreaInsets()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(style.bgTop)
        ) {
            // Top Preview Control Bar (safe against status bar & display cutout)
            Surface(
                color = topBarBg.copy(alpha = 0.96f),
                border = BorderStroke(0.8.dp, topBarBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = safeInsets.top + 6.dp,
                            start = safeInsets.start + 12.dp,
                            end = safeInsets.end + 12.dp,
                            bottom = 8.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.buttonPress()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(topBarBorder.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.a11y_close_edition_preview),
                                    tint = topBarText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "${EditionPreviewCatalog.titleFor(activeEdition)} Edition",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = topBarText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Read-only sample preview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = topBarMuted,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (toggledHabitIds.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        toggledHabitIds = emptySet()
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(topBarBorder.copy(alpha = 0.45f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.a11y_reset_preview_sample_state),
                                        tint = topBarText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            if (EditionPreviewCatalog.supportsLightDarkToggle(activeEdition)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = style.accent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, style.accent.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            haptics.segmentSwitch()
                                            darkOverrides[activeEdition] = !previewIsDark
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (previewIsDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                            contentDescription = stringResource(R.string.a11y_toggle_light_or_dark_preview),
                                            tint = style.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (previewIsDark) "Dark" else "Light",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = topBarText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick horizontal edition switcher strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        editions.forEachIndexed { idx, ed ->
                            val selected = idx == pagerState.currentPage
                            val edAccent = EditionShowcaseTokens.resolve(
                                ed,
                                darkOverrides[ed] ?: EditionPreviewCatalog.defaultDarkFor(ed)
                            ).accent
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) edAccent else Color.Transparent,
                                border = BorderStroke(1.dp, if (selected) edAccent else topBarBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.segmentSwitch()
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                            ) {
                                Text(
                                    text = EditionPreviewCatalog.titleFor(ed),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) {
                                        if (previewIsDark) Color(0xFF0A0D12) else Color.White
                                    } else {
                                        topBarMuted
                                    },
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Main Swipeable Edition Home Preview Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = safeInsets.start, end = safeInsets.end)
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val pageEdition = editions[page]
                    val pageDark = darkOverrides[pageEdition] ?: EditionPreviewCatalog.defaultDarkFor(pageEdition)
                    val pageData = remember(pageEdition, pageDark, toggledHabitIds) {
                        EditionPreviewCatalog.sampleData(
                            edition = pageEdition,
                            isDark = pageDark,
                            toggledHabitIds = toggledHabitIds
                        )
                    }
                    EditionHomePreview(
                        data = pageData,
                        compactMode = false,
                        interactive = true,
                        showFloatingNavBar = true,
                        onHabitToggle = { habitId ->
                            haptics.buttonPress()
                            toggledHabitIds = if (habitId in toggledHabitIds) {
                                toggledHabitIds - habitId
                            } else {
                                toggledHabitIds + habitId
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Floating hint pill on top-right
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = topBarBg.copy(alpha = 0.86f),
                    border = BorderStroke(0.8.dp, topBarBorder),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TouchApp,
                            contentDescription = null,
                            tint = style.accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Tap habits to try",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = topBarText
                        )
                    }
                }
            }

            // Bottom Footer Clearance (navigation bar & cutout safe)
            Surface(
                color = topBarBg.copy(alpha = 0.96f),
                border = BorderStroke(0.8.dp, topBarBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 10.dp,
                            bottom = safeInsets.bottom + 10.dp,
                            start = safeInsets.start + 16.dp,
                            end = safeInsets.end + 16.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedContent(
                        targetState = activeEdition,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "previewFooterEdition",
                        modifier = Modifier.weight(1f)
                    ) { ed ->
                        Column {
                            Text(
                                text = EditionPreviewCatalog.tagFor(ed),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = style.accent
                            )
                            Text(
                                text = if (onSelectEdition != null) {
                                    "Sample data only · Real logs stay untouched"
                                } else {
                                    "Preview Only · Purchases Unavailable"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = topBarMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    if (onSelectEdition != null) {
                        Button(
                            onClick = {
                                haptics.buttonPress()
                                onSelectEdition(activeEdition)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = style.accent,
                                contentColor = if (previewIsDark) Color(0xFF0A0D12) else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Use ${EditionPreviewCatalog.titleFor(activeEdition)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptics.buttonPress()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, topBarBorder),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Close Preview",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = topBarText
                            )
                        }
                    }
                }
            }
        }
    }
}
