package com.evorez.executing.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withBaseAppearanceMode
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.theme.parseHexColorPure
import kotlin.math.roundToInt

private data class EditionOptionMeta(
    val edition: AppEdition,
    val title: String,
    val subtitle: String,
    val gradientColors: List<Color>,
    val borderColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val lightInk: Boolean
)

@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetAppearance: () -> Unit,
    onOpenFontStudio: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current

    var vibrancyDraft by remember(settings.accentIntensity) { mutableFloatStateOf(settings.accentIntensity) }
    var lastDetentBucket by remember(settings.accentIntensity) {
        mutableIntStateOf((settings.accentIntensity * 20f).roundToInt())
    }
    var blurDraft by remember(settings.blurIntensity) { mutableFloatStateOf(settings.blurIntensity) }
    var lastBlurBucket by remember(settings.blurIntensity) {
        mutableIntStateOf((settings.blurIntensity * 20f).roundToInt())
    }
    var transparencyDraft by remember(settings.surfaceTransparency) { mutableFloatStateOf(settings.surfaceTransparency) }
    var lastTransparencyBucket by remember(settings.surfaceTransparency) {
        mutableIntStateOf((settings.surfaceTransparency * 20f).roundToInt())
    }

    val previewAccent = remember(colors.accent, colors.surfaceMuted, settings.accentIntensity, vibrancyDraft) {
        val ratio = (vibrancyDraft - 0.65f) / (1.1f - 0.65f)
        val baseRatio = (settings.accentIntensity - 0.65f) / (1.1f - 0.65f)
        if (vibrancyDraft == settings.accentIntensity) colors.accent
        else lerp(
            colors.surfaceMuted,
            colors.accent,
            ((0.65f + ratio * 0.45f).coerceIn(0.55f, 1f) / (0.65f + baseRatio * 0.45f).coerceAtLeast(0.55f)).coerceIn(0f, 1f)
        )
    }

    val editionOptions = remember(colors.background, colors.surfaceElevated, colors.accent, colors.isDark) {
        listOf(
            EditionOptionMeta(
                edition = AppEdition.CLASSIC,
                title = "Basic",
                subtitle = "Clean minimal focus · Adaptive dark, light & system surfaces",
                gradientColors = listOf(colors.surfaceElevated, colors.surfaceRecessed),
                borderColor = colors.accent,
                badgeBg = colors.accent,
                badgeText = colors.onAccent,
                lightInk = !colors.isDark
            ),
            EditionOptionMeta(
                edition = AppEdition.CUSTOM,
                title = "Customisable",
                subtitle = "Unlimited custom theme studio & 43+ drag-and-drop cards across all tabs",
                gradientColors = listOf(Color(0xFF1A1038), Color(0xFF0A2E36)),
                borderColor = Color(0xFF38BDF8),
                badgeBg = Color(0xFF38BDF8),
                badgeText = Color(0xFF06131A),
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.VERTEX,
                title = "Vertex",
                subtitle = "Performance & discipline · Obsidian-lime glass, score suite & settings",
                gradientColors = listOf(Color(0xFF0A1408), Color(0xFF1A3311)),
                borderColor = Color(0xFF7CFF1B),
                badgeBg = Color(0xFF7CFF1B),
                badgeText = Color(0xFF071204),
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.OBSIDIAN,
                title = "Obsidian",
                subtitle = "Cinematic focus · Royal violet glass, insights & focus suite",
                gradientColors = listOf(Color(0xFF090612), Color(0xFF28104B)),
                borderColor = Color(0xFFA855F7),
                badgeBg = Color(0xFFA855F7),
                badgeText = Color.White,
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.NEON,
                title = "Neon",
                subtitle = "Futuristic & electric · Cyan-violet glass, summit art & streak calendar",
                gradientColors = listOf(Color(0xFF0A1228), Color(0xFF2D1658)),
                borderColor = Color(0xFF00F0FF),
                badgeBg = Color(0xFF00F0FF),
                badgeText = Color(0xFF061020),
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.LUMINA,
                title = "Lumina",
                subtitle = "Pastel sunrise horizon · Streak calendar, smart insights & focus timer",
                gradientColors = listOf(Color(0xFFEEE8FF), Color(0xFFFFEDE4)),
                borderColor = Color(0xFF7C3AED),
                badgeBg = Color(0xFF7C3AED),
                badgeText = Color.White,
                lightInk = true
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Appearance Studio",
            subtitle = "Visuals, glass & palette",
            onBack = onBack,
            actions = {
                TextButton(onClick = {
                    haptics.buttonPress()
                    onResetAppearance()
                }) {
                    Text("Reset", color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "live_preview") {
                val previewGlassOn = !settings.liteMode && settings.glassEffectsEnabled
                val previewAlpha = if (previewGlassOn) transparencyDraft.coerceIn(0.45f, 0.99f) else 1f
                val previewBlurNorm = if (previewGlassOn) (blurDraft / 1.0f).coerceIn(0f, 1f) else 0f
                val previewBackdropColors = remember(colors.background, colors.surfaceRecessed, previewAccent, settings.liteMode, settings.backgroundIllustrationEnabled, colors.isDark) {
                    if (settings.liteMode || !settings.backgroundIllustrationEnabled) {
                        listOf(colors.surfaceRecessed, colors.surfaceRecessed)
                    } else if (colors.isDark) {
                        listOf(previewAccent.copy(alpha = 0.24f), colors.surfaceRecessed, previewAccent.copy(alpha = 0.10f))
                    } else {
                        listOf(previewAccent.copy(alpha = 0.14f), colors.surfaceRecessed, previewAccent.copy(alpha = 0.08f))
                    }
                }
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = previewAccent.copy(alpha = 0.14f),
                            shadowElevation = 0.dp
                        ) {
                            val modeTag = if (resolved.isDark) "Dark" else "Light"
                            val liteTag = if (resolved.liteMode) " · Lite" else ""
                            Text(
                                text = "${resolved.edition.label} · $modeTag$liteTag",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = previewAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(Brush.linearGradient(previewBackdropColors))
                            .padding(10.dp)
                    ) {
                        val innerShape = RoundedCornerShape(ExecutingRadii.sm)
                        val innerBorder = if (previewGlassOn) {
                            Brush.verticalGradient(
                                listOf(
                                    colors.glassHighlight.copy(alpha = (if (colors.isDark) 0.24f else 0.78f) * (0.4f + 0.6f * previewBlurNorm)),
                                    colors.borderSubtle
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(colors.border, colors.border))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(innerShape)
                                .background(colors.surface.copy(alpha = previewAlpha))
                                .border(ExecutingBorders.hairline, innerBorder, innerShape)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExecutingProgressRing(
                                progress = 0.78f,
                                centerLabel = "78%",
                                centerSubLabel = "Sample",
                                size = 78.dp,
                                progressColor = previewAccent
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Execute the day.", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                LinearProgressIndicator(
                                    progress = { 0.72f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = previewAccent,
                                    trackColor = colors.surfaceMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UnifiedPreviewPill("Sample Action", previewAccent, colors.onAccent)
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = colors.surfaceMuted,
                                        shadowElevation = 0.dp
                                    ) {
                                        Text(
                                            text = if (settings.liteMode) "Opaque" else "Blur ${(blurDraft * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "theme_mode") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        if (settings.baseAppearance == BaseAppearance.SYSTEM) {
                            Text(
                                text = "System (${if (resolved.isDark) "Dark" else "Light"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeModeSegment(
                            label = "Dark",
                            icon = Icons.Outlined.DarkMode,
                            selected = settings.baseAppearance == BaseAppearance.AMOLED,
                            accent = colors.accent,
                            onAccent = colors.onAccent,
                            surface = colors.surfaceRecessed,
                            borderSubtle = colors.borderSubtle,
                            textColor = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptics.segmentSwitch()
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.AMOLED) }
                        }
                        ThemeModeSegment(
                            label = "Light",
                            icon = Icons.Outlined.LightMode,
                            selected = settings.baseAppearance == BaseAppearance.WHITE,
                            accent = colors.accent,
                            onAccent = colors.onAccent,
                            surface = colors.surfaceRecessed,
                            borderSubtle = colors.borderSubtle,
                            textColor = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptics.segmentSwitch()
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.WHITE) }
                        }
                        ThemeModeSegment(
                            label = "System",
                            icon = Icons.Outlined.SettingsBrightness,
                            selected = settings.baseAppearance == BaseAppearance.SYSTEM,
                            accent = colors.accent,
                            onAccent = colors.onAccent,
                            surface = colors.surfaceRecessed,
                            borderSubtle = colors.borderSubtle,
                            textColor = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptics.segmentSwitch()
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.SYSTEM) }
                        }
                    }
                }
            }

            item(key = "lite_mode") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Lite Mode",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Flat opaque surfaces, no blur or decorative blobs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = settings.liteMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(liteMode = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accent
                            )
                        )
                    }
                    if (settings.liteMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            color = colors.surfaceMuted
                        ) {
                            Text(
                                text = "Active: glass blur, surface transparency & ambient decorations are bypassed for maximum clarity and speed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (settings.appEdition == AppEdition.CUSTOM) {
                item(key = "customisable_theme_studio") {
                    var bgHexDraft by remember(settings.customBackgroundHex) { mutableStateOf(settings.customBackgroundHex) }
                    var surfaceHexDraft by remember(settings.customSurfaceHex) { mutableStateOf(settings.customSurfaceHex) }
                    var accentHexDraft by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }

                    ExecutingCard(elevated = true) {
                        Text("CUSTOMISABLE THEME & WIDGET STUDIO", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Build your own unlimited theme, surfaces, corner radii & drag-and-drop cards across Home, Tasks, Plan, and Insights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Custom Cards & Widgets",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "All 43+ cards unlocked across every tab with zero limits",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                checked = settings.universalWidgetsEnabled,
                                onCheckedChange = { enabled ->
                                    haptics.buttonPress()
                                    onUpdateSettings { it.copy(universalWidgetsEnabled = enabled) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onAccent,
                                    checkedTrackColor = colors.accent
                                )
                            )
                        }

                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Text("BACKGROUND & SURFACE COLORS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Auto" to "",
                                "AMOLED" to "#000000",
                                "Obsidian" to "#090612",
                                "Navy" to "#071024",
                                "Forest" to "#070C07",
                                "Pure White" to "#FFFFFF",
                                "Sunrise" to "#FFF9F5"
                            ).forEach { (label, hex) ->
                                val selected = settings.customBackgroundHex.equals(hex, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (selected) colors.accentSoft else colors.surfaceRecessed,
                                    border = BorderStroke(ExecutingBorders.hairline, if (selected) colors.accent else colors.borderSubtle),
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        bgHexDraft = hex
                                        onUpdateSettings { it.copy(customBackgroundHex = hex) }
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bgHexDraft,
                            onValueChange = { hex ->
                                bgHexDraft = hex
                                if (hex.isBlank() || parseHexColorPure(hex) != null) {
                                    onUpdateSettings { it.copy(customBackgroundHex = hex.trim()) }
                                }
                            },
                            label = { Text("Custom Background Hex (blank = auto)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = surfaceHexDraft,
                            onValueChange = { hex ->
                                surfaceHexDraft = hex
                                if (hex.isBlank() || parseHexColorPure(hex) != null) {
                                    onUpdateSettings { it.copy(customSurfaceHex = hex.trim()) }
                                }
                            },
                            label = { Text("Custom Card Surface Hex (blank = auto)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = accentHexDraft,
                            onValueChange = { hex ->
                                accentHexDraft = hex
                                if (parseHexColorPure(hex) != null) {
                                    onUpdateSettings { it.copy(customAccentHex = hex.trim()) }
                                }
                            },
                            label = { Text("Custom Primary Accent Hex (e.g. #00F0FF)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Card Corner Radius", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("${settings.customCardCornerRadiusDp} dp", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                        Slider(
                            value = settings.customCardCornerRadiusDp.toFloat().coerceIn(0f, 36f),
                            onValueChange = { v -> onUpdateSettings { it.copy(customCardCornerRadiusDp = v.roundToInt()) } },
                            valueRange = 0f..36f
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Widget Glass Opacity", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("${(settings.customGlassOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                        Slider(
                            value = settings.customGlassOpacity.coerceIn(0.10f, 1.0f),
                            onValueChange = { v -> onUpdateSettings { it.copy(customGlassOpacity = v) } },
                            valueRange = 0.10f..1.0f
                        )
                    }
                }
            }

            item(key = "appearance_styles") {
                val basicOption = editionOptions.first { it.edition == AppEdition.CLASSIC }
                val customOption = editionOptions.first { it.edition == AppEdition.CUSTOM }
                val specialOptions = editionOptions.filter { it.edition != AppEdition.CLASSIC && it.edition != AppEdition.CUSTOM }
                var showExpandedPreview by remember { mutableStateOf(false) }
                val previewTarget = specialOptions.firstOrNull { it.edition == settings.appEdition } ?: specialOptions.first()

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 1. BASIC APPEARANCE — separate standalone card in its existing position
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BASIC APPEARANCE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = if (settings.appEdition == AppEdition.CLASSIC) colors.accent.copy(alpha = 0.14f) else colors.surfaceMuted
                            ) {
                                Text(
                                    text = if (settings.appEdition == AppEdition.CLASSIC) "ACTIVE" else "MINIMAL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (settings.appEdition == AppEdition.CLASSIC) colors.accent else colors.textTertiary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val isBasicSelected = settings.appEdition == AppEdition.CLASSIC
                        val basicTitleColor = if (basicOption.lightInk) Color(0xFF141322) else Color.White
                        val basicSubColor = if (basicOption.lightInk) Color(0xFF4C4A63) else Color.White.copy(alpha = 0.80f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(Brush.linearGradient(basicOption.gradientColors))
                                .border(
                                    width = if (isBasicSelected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isBasicSelected) basicOption.borderColor else colors.borderSubtle,
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.copy(appEdition = AppEdition.CLASSIC) }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = basicOption.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = basicTitleColor
                                    )
                                    Text(
                                        text = basicOption.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = basicSubColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isBasicSelected) basicOption.badgeBg else colors.surfaceMuted
                                ) {
                                    Text(
                                        text = if (isBasicSelected) "Active" else "Select",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isBasicSelected) basicOption.badgeText else colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1b. CUSTOMISABLE THEME — standalone card with unlimited custom theme & all-cards widgets
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CUSTOMISABLE THEME", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = if (settings.appEdition == AppEdition.CUSTOM) customOption.badgeBg.copy(alpha = 0.16f) else colors.surfaceMuted
                            ) {
                                Text(
                                    text = if (settings.appEdition == AppEdition.CUSTOM) "ACTIVE" else "UNLIMITED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (settings.appEdition == AppEdition.CUSTOM) customOption.borderColor else colors.textTertiary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val isCustomSelected = settings.appEdition == AppEdition.CUSTOM
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(Brush.linearGradient(customOption.gradientColors))
                                .border(
                                    width = if (isCustomSelected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isCustomSelected) customOption.borderColor else colors.borderSubtle,
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = AppEdition.CUSTOM,
                                            universalWidgetsEnabled = true
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = customOption.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = customOption.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isCustomSelected) customOption.badgeBg else colors.surfaceMuted
                                ) {
                                    Text(
                                        text = if (isCustomSelected) "Active" else "Build",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCustomSelected) customOption.badgeText else colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. SPECIAL EDITIONS — ONE cohesive parent card containing ONLY Vertex, Obsidian, Neon, Lumina
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("SPECIAL EDITIONS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text(
                                    text = "4 distinct glass & visual suites",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = colors.surfaceRecessed,
                                    modifier = Modifier.clickable {
                                        haptics.buttonPress()
                                        showExpandedPreview = !showExpandedPreview
                                    }
                                ) {
                                    Text(
                                        text = if (showExpandedPreview) "Hide Preview" else "Preview",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (settings.appEdition != AppEdition.CLASSIC) {
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = colors.accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = settings.appEdition.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        // Compact 2x2 Grid inside ONE parent card (no nested shadows or duplicate glass borders)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            specialOptions.chunked(2).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowOptions.forEach { option ->
                                        val isSelected = settings.appEdition == option.edition
                                        val shortDesc = when (option.edition) {
                                            AppEdition.VERTEX -> "Obsidian-lime glass"
                                            AppEdition.OBSIDIAN -> "AMOLED royal violet"
                                            AppEdition.NEON -> "Electric cyan-violet"
                                            AppEdition.LUMINA -> "Pastel sunrise glass"
                                            AppEdition.CLASSIC, AppEdition.CUSTOM -> ""
                                        }
                                        val tileShape = RoundedCornerShape(ExecutingRadii.md)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(tileShape)
                                                .background(if (isSelected) option.borderColor.copy(alpha = 0.11f) else colors.surfaceRecessed)
                                                .border(
                                                    width = if (isSelected) 1.6.dp else ExecutingBorders.hairline,
                                                    color = if (isSelected) option.borderColor else colors.borderSubtle,
                                                    shape = tileShape
                                                )
                                                .clickable {
                                                    haptics.segmentSwitch()
                                                    onUpdateSettings { it.copy(appEdition = option.edition) }
                                                }
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            // Small visual preview thumbnail
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Brush.linearGradient(option.gradientColors))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(24.dp)
                                                            .height(4.dp)
                                                            .clip(CircleShape)
                                                            .background(option.badgeBg)
                                                    )
                                                    if (isSelected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(option.badgeBg),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Check,
                                                                contentDescription = "Active",
                                                                tint = option.badgeText,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = option.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.textPrimary,
                                                    maxLines = 1
                                                )
                                                if (isSelected) {
                                                    Text(
                                                        text = "Active",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = option.borderColor
                                                    )
                                                }
                                            }
                                            Text(
                                                text = shortDesc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional larger preview without expanding every edition by default
                        AnimatedVisibility(visible = showExpandedPreview) {
                            val titleColor = if (previewTarget.lightInk) Color(0xFF141322) else Color.White
                            val subColor = if (previewTarget.lightInk) Color(0xFF4C4A63) else Color.White.copy(alpha = 0.85f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.md))
                                    .background(Brush.linearGradient(previewTarget.gradientColors))
                                    .border(1.dp, previewTarget.borderColor.copy(alpha = 0.5f), RoundedCornerShape(ExecutingRadii.md))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${previewTarget.title} — Highlights",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = titleColor
                                    )
                                    Text(
                                        text = previewTarget.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "glass_blur_surfaces") {
                val controlsActive = !settings.liteMode
                val glassSlidersActive = controlsActive && settings.glassEffectsEnabled
                ExecutingCard {
                    Text("GLASS, BLUR & BACKDROPS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Glass & Blur Effects", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("Translucent floating pill and glass surfaces", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.glassEffectsEnabled,
                            enabled = controlsActive,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(glassEffectsEnabled = enabled) }
                            }
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Column(modifier = Modifier.alpha(if (glassSlidersActive) 1f else 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Blur Intensity", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(
                                text = "${(blurDraft * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                        }
                        Slider(
                            value = blurDraft,
                            enabled = glassSlidersActive,
                            onValueChange = { v ->
                                blurDraft = v
                                val bucket = (v * 20f).roundToInt()
                                if (bucket != lastBlurBucket) {
                                    lastBlurBucket = bucket
                                    haptics.sliderDetent()
                                }
                            },
                            onValueChangeFinished = {
                                onUpdateSettings {
                                    it.copy(
                                        blurIntensity = blurDraft,
                                        glassIntensity = blurDraft
                                    )
                                }
                            },
                            valueRange = 0f..1f
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Surface Transparency", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(
                                text = "${(transparencyDraft * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                        }
                        Slider(
                            value = transparencyDraft,
                            enabled = glassSlidersActive,
                            onValueChange = { v ->
                                transparencyDraft = v
                                val bucket = (v * 20f).roundToInt()
                                if (bucket != lastTransparencyBucket) {
                                    lastTransparencyBucket = bucket
                                    haptics.sliderDetent()
                                }
                            },
                            onValueChangeFinished = {
                                onUpdateSettings { it.copy(surfaceTransparency = transparencyDraft) }
                            },
                            valueRange = 0f..1f
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Decorative Backdrops", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("Ambient glows, waves & horizon artwork", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.backgroundIllustrationEnabled,
                            enabled = controlsActive,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(backgroundIllustrationEnabled = enabled) }
                            }
                        )
                    }
                }
            }

            item(key = "signature_accents") {
                ExecutingCard {
                    Text("ACCENT COLOR & VIBRANCY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = settings.accentPalette == palette
                            val swatch = Color(android.graphics.Color.parseColor(palette.hexPreview))
                            val checkTint = if (palette == AccentPalette.GOLDEN) Color(0xFF1F1600) else Color.White
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.copy(accentPalette = palette) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatch.copy(alpha = if (selected) 0.22f else 0f))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 0.75.dp,
                                                color = if (selected) colors.textPrimary else swatch.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = palette.label, tint = checkTint, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accent Vibrancy", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(
                            text = "${(vibrancyDraft * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                    }
                    Slider(
                        value = vibrancyDraft,
                        onValueChange = { v ->
                            vibrancyDraft = v
                            val bucket = (v * 20f).roundToInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptics.sliderDetent()
                            }
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(accentIntensity = vibrancyDraft) }
                        },
                        valueRange = 0.65f..1.1f
                    )
                }
            }

            item(key = "typography_link") {
                ExecutingCard(
                    onClick = {
                        haptics.buttonPress()
                        onOpenFontStudio()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FontDownload,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text("Typography & Fonts", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "${settings.fontChoice.label} · ${(settings.fontScaleMultiplier * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Font Studio",
                            tint = colors.textTertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    surface: Color,
    borderSubtle: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.sm))
            .background(if (selected) accent else surface)
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) accent else borderSubtle,
                shape = RoundedCornerShape(ExecutingRadii.sm)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) onAccent else textColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) onAccent else textColor
        )
    }
}

@Composable
private fun UnifiedPreviewPill(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
