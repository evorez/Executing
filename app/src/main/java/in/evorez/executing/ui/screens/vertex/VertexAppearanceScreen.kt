package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.isThemeDefaultAccent
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import `in`.evorez.executing.ui.theme.withResetEditionCustomization
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun VertexAppearanceScreen(
    settings: AppSettings,
    bottomClearance: Dp,
    onOpenFontStudio: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var transparencyDraft by remember(settings.glassIntensity) { mutableFloatStateOf(settings.glassIntensity) }
    var blurDraft by remember(settings.animationIntensity) { mutableFloatStateOf(settings.animationIntensity) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Theme Mode (Light / Dark / System)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_theme_mode_2), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val options = listOf(
                        Triple("Light", settings.baseAppearance == BaseAppearance.WHITE) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.WHITE) }
                        },
                        Triple("Dark", settings.baseAppearance == BaseAppearance.AMOLED) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.AMOLED) }
                        },
                        Triple("System", settings.baseAppearance == BaseAppearance.SYSTEM) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.SYSTEM) }
                        }
                    )
                    options.forEach { (label, selected, onClick) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) palette.accentSoft else palette.cardBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onClick()
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.accent else palette.inkPrimary
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(11.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accent Color (Theme Default + 6 curated swatches + Color Vibrancy + Reset)
        item {
            val vertexAccents = remember { ThemeAccentCatalog.optionsFor(AppEdition.VERTEX) }
            val curatedAccents = remember(vertexAccents) { vertexAccents.drop(1) }
            val currentAccentId = settings.selectedAccentIdFor(AppEdition.VERTEX)
            val isDefaultAccent = settings.isThemeDefaultAccent(AppEdition.VERTEX)
            val storedVibrancy = remember(settings.editionVibrancies) {
                settings.vibrancyFor(AppEdition.VERTEX)
            }
            var vibrancyDraft by remember(storedVibrancy) { mutableFloatStateOf(storedVibrancy) }
            val previewSwatch = remember(palette.isDark, currentAccentId, vibrancyDraft) {
                ThemeAccentCatalog.resolveColor(
                    edition = AppEdition.VERTEX,
                    isDark = palette.isDark,
                    selectedId = currentAccentId,
                    accentIntensity = vibrancyDraft
                )
            }
            val vibrancyPercent = (vibrancyDraft * 100f).roundToInt().coerceIn(0, 200)
            val isDefaultVibrancy = abs(vibrancyDraft - ColorVibrancyEngine.DEFAULT_VIBRANCY) < 0.005f
            val isCustomized = !isDefaultAccent || !isDefaultVibrancy
            val resolvedAppearance = ExecutingTheme.resolved

            VertexGlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_accent_color_2),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCustomized) {
                                if (resolvedAppearance.liteMode) palette.cardSoft else previewSwatch.copy(alpha = 0.15f)
                            } else {
                                palette.cardSoft
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, if (isCustomized) previewSwatch.copy(alpha = 0.6f) else palette.cardBorder, RoundedCornerShape(999.dp))
                                .clickable(enabled = isCustomized) {
                                    haptics.segmentSwitch()
                                    vibrancyDraft = ColorVibrancyEngine.DEFAULT_VIBRANCY
                                    onUpdateSettings { it.withResetEditionCustomization(AppEdition.VERTEX) }
                                }
                        ) {
                            Text(stringResource(R.string.a11y_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCustomized) previewSwatch else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    val defaultSwatch = remember(palette.isDark, vibrancyDraft) {
                        ThemeAccentCatalog.resolveColor(
                            edition = AppEdition.VERTEX,
                            isDark = palette.isDark,
                            selectedId = THEME_DEFAULT_ACCENT_ID,
                            accentIntensity = vibrancyDraft
                        )
                    }
                    val defaultOnSwatch = resolveAccentOnColor(defaultSwatch)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(defaultSwatch)
                                .border(
                                    width = if (isDefaultAccent) 2.2.dp else 1.dp,
                                    color = if (isDefaultAccent) palette.inkPrimary else palette.cardBorder,
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = "Theme default accent" }
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.withEditionAccent(AppEdition.VERTEX, null) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDefaultAccent) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = defaultOnSwatch, modifier = Modifier.size(15.dp))
                            }
                        }

                        curatedAccents.forEach { opt ->
                            val selected = !isDefaultAccent && currentAccentId == opt.id
                            val swatch = remember(opt, palette.isDark, vibrancyDraft) {
                                ColorVibrancyEngine.apply(opt.colorFor(palette.isDark), palette.isDark, vibrancyDraft)
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) palette.inkPrimary else palette.cardBorder,
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = opt.label }
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.withEditionAccent(AppEdition.VERTEX, opt.id) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = resolveAccentOnColor(swatch),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Color Vibrancy Slider (0-200%)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_color_vibrancy), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(
                                text = "$vibrancyPercent%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = previewSwatch
                            )
                        }
                        Slider(
                            value = vibrancyDraft,
                            onValueChange = { vibrancyDraft = it.coerceIn(ColorVibrancyEngine.MIN_VIBRANCY, ColorVibrancyEngine.MAX_VIBRANCY) },
                            onValueChangeFinished = {
                                onUpdateSettings { it.withEditionVibrancy(AppEdition.VERTEX, vibrancyDraft) }
                            },
                            valueRange = ColorVibrancyEngine.MIN_VIBRANCY..ColorVibrancyEngine.MAX_VIBRANCY,
                            colors = SliderDefaults.colors(
                                thumbColor = previewSwatch,
                                activeTrackColor = previewSwatch,
                                inactiveTrackColor = palette.cardBorder
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0.0f to "0%", 0.5f to "50%", 1.0f to "100%", 1.5f to "150%", 2.0f to "200%").forEach { (stopVal, stopLabel) ->
                                val selected = abs(vibrancyDraft - stopVal) < 0.04f
                                Text(
                                    text = stopLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) palette.inkPrimary else palette.inkSecondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected && !resolvedAppearance.liteMode) previewSwatch.copy(alpha = 0.16f) else palette.cardSoft)
                                        .border(1.dp, if (selected) previewSwatch else palette.cardBorder, RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.segmentSwitch()
                                            vibrancyDraft = stopVal
                                            onUpdateSettings { it.withEditionVibrancy(AppEdition.VERTEX, stopVal) }
                                        }
                                        .padding(vertical = 5.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transparency & Blur Intensity sliders (1172.png Screen 2)
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(stringResource(R.string.ui_transparency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = transparencyDraft,
                        onValueChange = { transparencyDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(glassIntensity = transparencyDraft) }
                        },
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier.height(34.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_subtle), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(stringResource(R.string.ui_strong), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))

                    Text(stringResource(R.string.ui_blur_intensity), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = blurDraft,
                        onValueChange = { blurDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(blurIntensity = blurDraft) }
                        },
                        valueRange = 0.2f..1.2f,
                        modifier = Modifier.height(34.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_low), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(stringResource(R.string.ui_high), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                }
            }
        }

        // Font Style card (1172.png Screen 2)
        item {
            VertexGlassCard(onClick = onOpenFontStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.ui_font_style), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(settings.fontChoice.tagline, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    Text(stringResource(R.string.ui_aa), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                }
            }
        }

        item {
            VertexGlassCard(onClick = onOpenAppearanceStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_appearance_studio), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(
                            "Density (${settings.cardDensity.label}), Launcher Icon & Display",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                    Text(stringResource(R.string.ui_open_2), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.accent)
                }
            }
        }
    }
}

/* --- 6b. Vertex Design Edition (1172.png Screen 3) --- */
@Composable
internal fun VertexDesignEditionScreen(
    settings: AppSettings,
    bottomClearance: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var previewEdition by remember(settings.appEdition) { mutableStateOf(settings.appEdition) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Mountain Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            ) {
                VertexMountainHeroArt(
                    modifier = Modifier.fillMaxSize(),
                    accentOverride = when (previewEdition) {
                        AppEdition.CLASSIC -> Color(0xFF64748B)
                        AppEdition.NEON -> Color(0xFF00F0FF)
                        AppEdition.LUMINA -> Color(0xFF7C3AED)
                        AppEdition.MOCHI -> Color(0xFF7B5BF2)
                        AppEdition.AURA -> Color(0xFF7364F0)
                        AppEdition.VERTEX -> palette.accent
                    }
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Vertex Edition"
                            AppEdition.NEON -> "Neon Edition"
                            AppEdition.LUMINA -> "Lumina Edition"
                            AppEdition.MOCHI -> "Mochi Edition"
                            AppEdition.AURA -> "Aura Edition"
                            AppEdition.CLASSIC -> "EXECUTING Basic"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Performance & Discipline"
                            AppEdition.NEON -> "Futuristic & Electric"
                            AppEdition.LUMINA -> "Pastel Sunrise & Clarity"
                            AppEdition.MOCHI -> "Soft 3D Claymorphism"
                            AppEdition.AURA -> "Alabaster Lavender Frost"
                            AppEdition.CLASSIC -> "Clean Minimalist Workspace"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    if (previewEdition == settings.appEdition) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(11.dp))
                            }
                            Text(stringResource(R.string.a11y_active), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }
        }

        // Edition Preview strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_edition_preview), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cards = listOf(
                        Triple(AppEdition.CLASSIC, "Basic", listOf(Color(0xFF1F242D), Color(0xFF0A0C10))),
                        Triple(AppEdition.VERTEX, "Vertex", listOf(Color(0xFF2B6018), Color(0xFF070C07))),
                        Triple(AppEdition.NEON, "Neon", listOf(Color(0xFF00B8D9), Color(0xFF2D1658))),
                        Triple(AppEdition.LUMINA, "Lumina", listOf(Color(0xFF8B5CF6), Color(0xFFFFD8C2))),
                        Triple(AppEdition.MOCHI, "Mochi", listOf(Color(0xFF8B5CF6), Color(0xFFF3EEFC))),
                        Triple(AppEdition.AURA, "Aura", listOf(Color(0xFF7364F0), Color(0xFFF7F6FC)))
                    )
                    cards.forEach { (edition, label, grad) ->
                        val selected = previewEdition == edition
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.cardBg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    previewEdition = edition
                                }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.verticalGradient(grad))
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Edition Features checklist (1172.png Screen 3)
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.ui_edition_features), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    val features = when (previewEdition) {
                        AppEdition.VERTEX -> listOf(
                            "Obsidian-Emerald Glass UI",
                            "Customizable Neon Accent",
                            "Live Execution Score Card",
                            "Dedicated Settings & Widgets Suite",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.NEON -> listOf(
                            "Electric Cyan & Violet Glass",
                            "Summit Flag Mountain Visuals",
                            "Calendar Streaks & Completion Trend",
                            "Dedicated Inline Create Habit Flow",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.LUMINA -> listOf(
                            "Pastel Sunrise Frosted Glass UI",
                            "Completion Trend & Consistency Grid",
                            "Calendar Streaks & Champion Badges",
                            "Built-in Focus Timer & Smart Insights",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.MOCHI -> listOf(
                            "Soft 3D Claymorphism Visual Suite",
                            "Original 3D Icons & Clay Illustrations",
                            "Universal Modular Drag & Resize Widgets",
                            "Expandable Weekly-to-Monthly Calendar",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.AURA -> listOf(
                            "Alabaster & Lavender Frost Aesthetic",
                            "Execution Score & Top 3 Priorities",
                            "5-Day Habit Matrix & Vertical Timeline",
                            "30-Day Heatmap & Category Breakdown",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.CLASSIC -> listOf(
                            "Distraction-Free Minimalism",
                            "AMOLED, White & System Themes",
                            "Quick Home Dashboard",
                            "Focused Tasks & Calendar",
                            "All 6 Schedule Frequencies"
                        )
                    }
                    features.forEach { feat ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(13.dp))
                            }
                            Text(feat, style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                        }
                    }
                }
            }
        }

        // Apply Theme button (1172.png Screen 3)
        item {
            OutlinedButton(
                onClick = {
                    haptics.saveSuccess()
                    onUpdateSettings { it.copy(appEdition = previewEdition) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, palette.accent),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.accentSoft,
                    contentColor = palette.inkPrimary
                )
            ) {
                Text(
                    text = if (previewEdition == settings.appEdition) "Theme Active" else "Apply Theme",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/* --- 6c. Vertex Notifications (1172.png Screen 4) --- */
