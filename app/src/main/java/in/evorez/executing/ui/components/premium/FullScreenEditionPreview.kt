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
                                Text(stringResource(R.string.ui_read_only_sample_preview),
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
                        Text(stringResource(R.string.ui_tap_habits_to_try),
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
                            Text(stringResource(R.string.ui_close_preview),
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
