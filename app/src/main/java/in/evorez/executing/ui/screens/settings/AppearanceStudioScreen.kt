package `in`.evorez.executing.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.theme.MotionConstraintReason
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.ui.components.premium.PremiumFeatureCard
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import `in`.evorez.executing.ui.navigation.LiquidGlassLiveState
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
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

private data class EditionOptionMeta(
    val edition: AppEdition,
    val title: String,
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
    onOpenFontStudio: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current

    val storedVibrancy = remember(settings.appEdition, settings.editionVibrancies, settings.accentIntensity) {
        settings.vibrancyFor(settings.appEdition)
    }
    var vibrancyDraft by remember(settings.appEdition, storedVibrancy) { mutableFloatStateOf(storedVibrancy) }
    var lastDetentBucket by remember(settings.appEdition, storedVibrancy) {
        mutableIntStateOf((storedVibrancy * 20f).roundToInt())
    }
    var blurDraft by remember(settings.blurIntensity) { mutableFloatStateOf(settings.blurIntensity) }
    var lastBlurBucket by remember(settings.blurIntensity) {
        mutableIntStateOf((settings.blurIntensity * 20f).roundToInt())
    }
    var bubbleDraft by remember(settings.glassIntensity) {
        mutableFloatStateOf(settings.glassIntensity.coerceIn(0f, 1f))
    }
    var lastBubbleBucket by remember(settings.glassIntensity) {
        mutableIntStateOf((settings.glassIntensity.coerceIn(0f, 1f) * 20f).roundToInt())
    }
    var transparencyDraft by remember(settings.surfaceTransparency) { mutableFloatStateOf(settings.surfaceTransparency) }
    var lastTransparencyBucket by remember(settings.surfaceTransparency) {
        mutableIntStateOf((settings.surfaceTransparency * 20f).roundToInt())
    }

    LaunchedEffect(settings.glassIntensity) {
        LiquidGlassLiveState.liveBubbleIntensityOverride = null
    }
    DisposableEffect(Unit) {
        onDispose {
            LiquidGlassLiveState.liveBubbleIntensityOverride = null
        }
    }

    val selectedAccentId = remember(settings.appEdition, settings.editionAccentIds) {
        settings.selectedAccentIdFor(settings.appEdition)
    }
    val previewIsDark = resolved.isDark
    val previewAccent = remember(
        settings.appEdition,
        previewIsDark,
        selectedAccentId,
        vibrancyDraft,
        settings.accentPalette
    ) {
        ThemeAccentCatalog.resolveColor(
            edition = settings.appEdition,
            isDark = previewIsDark,
            selectedId = selectedAccentId,
            accentIntensity = vibrancyDraft,
            legacyClassicPalette = settings.accentPalette
        )
    }
    val previewOnAccent = remember(previewAccent) { resolveAccentOnColor(previewAccent) }

    val editionOptions = remember(colors.background, colors.surfaceElevated, colors.accent, colors.isDark) {
        listOf(
            EditionOptionMeta(
                edition = AppEdition.CLASSIC,
                title = "Basic",
                gradientColors = listOf(colors.surfaceElevated, colors.surfaceRecessed),
                borderColor = colors.accent,
                badgeBg = colors.accent,
                badgeText = colors.onAccent,
                lightInk = !colors.isDark
            ),
            EditionOptionMeta(
                edition = AppEdition.VERTEX,
                title = "Vertex",
                gradientColors = listOf(Color(0xFF0A1408), Color(0xFF1A3311)),
                borderColor = Color(0xFF7CFF1B),
                badgeBg = Color(0xFF7CFF1B),
                badgeText = Color(0xFF071204),
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.NEON,
                title = "Neon",
                gradientColors = listOf(Color(0xFF05060A), Color(0xFF280B3B)),
                borderColor = Color(0xFF00F5D4),
                badgeBg = Color(0xFF00F5D4),
                badgeText = Color(0xFF05060A),
                lightInk = false
            ),
            EditionOptionMeta(
                edition = AppEdition.LUMINA,
                title = "Lumina",
                gradientColors = listOf(Color(0xFFEEE8FF), Color(0xFFFFEDE4)),
                borderColor = Color(0xFF7C3AED),
                badgeBg = Color(0xFF7C3AED),
                badgeText = Color.White,
                lightInk = true
            ),
            EditionOptionMeta(
                edition = AppEdition.MOCHI,
                title = "Mochi",
                gradientColors = listOf(Color(0xFFF3EEFC), Color(0xFFDAD0F8)),
                borderColor = Color(0xFF7B5BF2),
                badgeBg = Color(0xFF7B5BF2),
                badgeText = Color.White,
                lightInk = true
            ),
            EditionOptionMeta(
                edition = AppEdition.AURA,
                title = "Aura",
                gradientColors = listOf(Color(0xFFF9F8FD), Color(0xFFE6E0FA)),
                borderColor = Color(0xFF7364F0),
                badgeBg = Color(0xFF7364F0),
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                ExecutingCard(elevated = true, customPadding = PaddingValues(13.dp)) {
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(Brush.linearGradient(previewBackdropColors))
                            .padding(8.dp)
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
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExecutingProgressRing(
                                progress = 0.78f,
                                centerLabel = "78%",
                                centerSubLabel = "Sample",
                                size = 64.dp,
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
                                    UnifiedPreviewPill("Sample Action", previewAccent, previewOnAccent)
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
                            Text(
                                text = "Lite Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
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
                }
            }

            item(key = "appearance_styles") {
                val basicOption = editionOptions.first { it.edition == AppEdition.CLASSIC }
                val specialOptions = editionOptions.filter { it.edition != AppEdition.CLASSIC }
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
                                Text(
                                    text = basicOption.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = basicTitleColor,
                                    modifier = Modifier.weight(1f)
                                )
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

                    // 2. SPECIAL EDITIONS — ONE cohesive parent card containing Vertex, Neon, Lumina, Mochi, Aura
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SPECIAL EDITIONS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                            }
                                        }
                                        if (rowOptions.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                            }
                        }

                        // Optional larger preview without expanding every edition by default
                        AnimatedVisibility(visible = showExpandedPreview) {
                            val titleColor = if (previewTarget.lightInk) Color(0xFF141322) else Color.White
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
                                }
                            }
                        }
                    }

                    PremiumFeatureCard(
                        showcase = PremiumPlanCatalog.capabilityShowcases.first { it.previewKind == CapabilityPreviewKind.EDITIONS },
                        actionLabel = "Explore Executing Premium",
                        onActionClick = onOpenPremiumPlans
                    )
                }
            }

            item(key = "glass_blur_surfaces") {
                val controlsActive = !settings.liteMode
                val glassSlidersActive = controlsActive && settings.glassEffectsEnabled
                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    Text("GLASS, BLUR & BACKDROPS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Glass & Blur Effects",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.glassEffectsEnabled,
                            enabled = controlsActive,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(glassEffectsEnabled = enabled) }
                            }
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))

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
                                onUpdateSettings { it.copy(blurIntensity = blurDraft) }
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.height(34.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val bubblePercent = (bubbleDraft * 100f).roundToInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bubble Magnification & Refraction",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "$bubblePercent%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.accent
                            )
                        }
                        Slider(
                            value = bubbleDraft,
                            enabled = glassSlidersActive,
                            onValueChange = { v ->
                                val clamped = v.coerceIn(0f, 1f)
                                bubbleDraft = clamped
                                LiquidGlassLiveState.liveBubbleIntensityOverride = clamped
                                val bucket = (clamped * 20f).roundToInt()
                                if (bucket != lastBubbleBucket) {
                                    lastBubbleBucket = bucket
                                    haptics.sliderDetent()
                                }
                            },
                            onValueChangeFinished = {
                                onUpdateSettings { it.copy(glassIntensity = bubbleDraft) }
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.height(34.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0f, 0.25f, 0.50f, 0.75f, 1.0f).forEach { stop ->
                                val selectedStop = abs(bubbleDraft - stop) < 0.04f
                                val stopPercent = (stop * 100f).roundToInt()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (selectedStop && glassSlidersActive) {
                                                colors.accent.copy(alpha = 0.14f)
                                            } else {
                                                colors.surfaceRecessed
                                            }
                                        )
                                        .border(
                                            width = if (selectedStop) 1.2.dp else ExecutingBorders.hairline,
                                            color = if (selectedStop) colors.accent else colors.borderSubtle,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable(enabled = glassSlidersActive) {
                                            haptics.segmentSwitch()
                                            bubbleDraft = stop
                                            lastBubbleBucket = (stop * 20f).roundToInt()
                                            LiquidGlassLiveState.liveBubbleIntensityOverride = stop
                                            onUpdateSettings { it.copy(glassIntensity = stop) }
                                        }
                                        .padding(vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "$stopPercent%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selectedStop) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (selectedStop) colors.textPrimary else colors.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Live inline optical preview: shows unmagnified background vs. magnified transparent bubble interior
                        val previewMagScale = 1f + (0.28f * bubbleDraft + 0.16f * bubbleDraft * bubbleDraft)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .background(colors.surfaceRecessed)
                                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("FOCUS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text("12:30", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text("TASKS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 112.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .background(Color.Transparent)
                                    .border(1.dp, colors.accent.copy(alpha = 0.72f), RoundedCornerShape(ExecutingRadii.pill)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(colors.surfaceRecessed)
                                        .graphicsLayer {
                                            scaleX = previewMagScale
                                            scaleY = previewMagScale
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "12:30",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .border(
                                            width = 0.75.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (colors.isDark) 0.24f else 0.62f),
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.26f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(ExecutingRadii.pill)
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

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
                            valueRange = 0f..1f,
                            modifier = Modifier.height(34.dp)
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Decorative Backdrops",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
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
                val activeEdition = settings.appEdition
                val swatchIsDark = resolved.isDark
                val accentOptions = remember(activeEdition) { ThemeAccentCatalog.optionsFor(activeEdition) }
                val defaultOption = accentOptions.first()
                val defaultSignatureName = remember(activeEdition) { ThemeAccentCatalog.defaultSignatureName(activeEdition) }
                val curatedOptions = remember(accentOptions) { accentOptions.drop(1) }
                val isDefaultSelected = settings.isThemeDefaultAccent(activeEdition)
                val activeAccentLabel = remember(activeEdition, selectedAccentId, isDefaultSelected, settings.accentPalette) {
                    when {
                        isDefaultSelected -> "Theme Default · $defaultSignatureName"
                        activeEdition == AppEdition.CLASSIC && selectedAccentId == null -> settings.accentPalette.label
                        else -> ThemeAccentCatalog.resolveOption(activeEdition, selectedAccentId).label
                    }
                }
                val vibrancyPercent = (vibrancyDraft * 100f).roundToInt().coerceIn(0, 200)
                val isDefaultVibrancy = abs(vibrancyDraft - ColorVibrancyEngine.DEFAULT_VIBRANCY) < 0.005f
                val isCustomizedForTheme = !isDefaultSelected || !isDefaultVibrancy
                val tierLabel = remember(vibrancyDraft) { ColorVibrancyEngine.labelFor(vibrancyDraft) }
                val milestoneStops = remember {
                    listOf(
                        0.0f to "0%",
                        0.5f to "50%",
                        1.0f to "100%",
                        1.5f to "150%",
                        2.0f to "200%"
                    )
                }
                val modeLabel = remember(settings.baseAppearance, resolved.isDark, resolved.liteMode) {
                    val baseLabel = when (settings.baseAppearance) {
                        BaseAppearance.SYSTEM -> "System (${if (resolved.isDark) "Dark" else "Light"})"
                        BaseAppearance.AMOLED -> "Dark"
                        BaseAppearance.WHITE -> "Light"
                    }
                    if (resolved.liteMode) "$baseLabel · Lite" else baseLabel
                }

                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    // Header + Active Accent Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeEdition.label.uppercase()} ACCENT CUSTOMIZATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                            Text(
                                text = "$activeAccentLabel · $vibrancyPercent%",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (resolved.liteMode) colors.surfaceRecessed else previewAccent.copy(alpha = 0.14f),
                            border = if (resolved.liteMode) BorderStroke(ExecutingBorders.hairline, previewAccent) else null,
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(previewAccent)
                                )
                                Text(
                                    text = if (isDefaultSelected) "Default" else "Custom",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = previewAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Live Accent Preview (compatible with Light, Dark, System and Lite Mode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(
                                if (resolved.liteMode) colors.surfaceRecessed else previewAccent.copy(alpha = if (previewIsDark) 0.12f else 0.08f)
                            )
                            .border(
                                width = ExecutingBorders.hairline,
                                color = if (resolved.liteMode) colors.border else previewAccent.copy(alpha = 0.36f),
                                shape = RoundedCornerShape(ExecutingRadii.md)
                            )
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(previewAccent)
                                .border(1.5.dp, colors.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = previewOnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Preview",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { 0.72f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = previewAccent,
                                trackColor = colors.surfaceMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = previewAccent,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = "Sample",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = previewOnAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Theme Default option to restore the active theme's signature accent
                    val defaultLiveSwatch = remember(activeEdition, swatchIsDark, vibrancyDraft) {
                        ThemeAccentCatalog.resolveColor(
                            edition = activeEdition,
                            isDark = swatchIsDark,
                            selectedId = THEME_DEFAULT_ACCENT_ID,
                            accentIntensity = vibrancyDraft
                        )
                    }
                    val defaultCheckTint = resolveAccentOnColor(defaultLiveSwatch)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(
                                when {
                                    isDefaultSelected && !resolved.liteMode -> defaultLiveSwatch.copy(alpha = 0.12f)
                                    else -> colors.surfaceRecessed
                                }
                            )
                            .border(
                                width = if (isDefaultSelected) 1.5.dp else ExecutingBorders.hairline,
                                color = if (isDefaultSelected) defaultLiveSwatch else colors.borderSubtle,
                                shape = RoundedCornerShape(ExecutingRadii.md)
                            )
                            .clickable {
                                haptics.segmentSwitch()
                                onUpdateSettings { it.withEditionAccent(activeEdition, null) }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(defaultLiveSwatch)
                                    .border(
                                        width = if (isDefaultSelected) 2.dp else 0.75.dp,
                                        color = if (isDefaultSelected) colors.textPrimary else defaultLiveSwatch.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDefaultSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Theme Default",
                                        tint = defaultCheckTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Theme Default",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (isDefaultSelected) defaultLiveSwatch else colors.surfaceMuted,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = if (isDefaultSelected) "Selected" else "Use Default",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDefaultSelected) defaultCheckTint else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Six curated theme-specific color swatches with meaningful names
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        curatedOptions.chunked(3).forEach { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowOptions.forEach { option ->
                                    val selected = !isDefaultSelected && selectedAccentId == option.id
                                    val swatch = remember(option, swatchIsDark, vibrancyDraft) {
                                        ColorVibrancyEngine.apply(
                                            rawAccent = option.colorFor(swatchIsDark),
                                            isDark = swatchIsDark,
                                            vibrancy = vibrancyDraft
                                        )
                                    }
                                    val checkTint = resolveAccentOnColor(swatch)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    selected && !resolved.liteMode -> swatch.copy(alpha = 0.11f)
                                                    else -> colors.surfaceRecessed
                                                }
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else ExecutingBorders.hairline,
                                                color = if (selected) swatch else colors.borderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                onUpdateSettings { it.withEditionAccent(activeEdition, option.id) }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected && !resolved.liteMode) swatch.copy(alpha = 0.22f) else Color.Transparent
                                                )
                                                .padding(2.5.dp),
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
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = option.label,
                                                        tint = checkTint,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // Color Vibrancy Slider (0-200%, saved per theme)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Color Vibrancy",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = tierLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = "$vibrancyPercent%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = previewAccent
                        )
                    }

                    Slider(
                        value = vibrancyDraft,
                        onValueChange = { v ->
                            vibrancyDraft = v.coerceIn(
                                ColorVibrancyEngine.MIN_VIBRANCY,
                                ColorVibrancyEngine.MAX_VIBRANCY
                            )
                            val bucket = (vibrancyDraft * 20f).roundToInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptics.sliderDetent()
                            }
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.withEditionVibrancy(activeEdition, vibrancyDraft) }
                        },
                        valueRange = ColorVibrancyEngine.MIN_VIBRANCY..ColorVibrancyEngine.MAX_VIBRANCY,
                        modifier = Modifier.height(34.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        milestoneStops.forEach { (stopValue, stopLabel) ->
                            val selected = abs(vibrancyDraft - stopValue) < 0.04f
                            val stopPreviewColor = remember(
                                activeEdition,
                                swatchIsDark,
                                selectedAccentId,
                                stopValue,
                                settings.accentPalette
                            ) {
                                ThemeAccentCatalog.resolveColor(
                                    edition = activeEdition,
                                    isDark = swatchIsDark,
                                    selectedId = selectedAccentId,
                                    accentIntensity = stopValue,
                                    legacyClassicPalette = settings.accentPalette
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            selected && !resolved.liteMode -> stopPreviewColor.copy(alpha = 0.14f)
                                            else -> colors.surfaceRecessed
                                        }
                                    )
                                    .border(
                                        width = if (selected) 1.4.dp else ExecutingBorders.hairline,
                                        color = if (selected) stopPreviewColor else colors.borderSubtle,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        vibrancyDraft = stopValue
                                        lastDetentBucket = (stopValue * 20f).roundToInt()
                                        onUpdateSettings { it.withEditionVibrancy(activeEdition, stopValue) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(stopPreviewColor)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stopLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // Reset to Theme Defaults (resets accent + vibrancy for active theme only)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saved independently for ${activeEdition.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (isCustomizedForTheme) {
                                if (resolved.liteMode) colors.surfaceRecessed else previewAccent.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceMuted
                            },
                            border = if (isCustomizedForTheme) {
                                BorderStroke(ExecutingBorders.hairline, previewAccent.copy(alpha = 0.6f))
                            } else {
                                null
                            },
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable(enabled = isCustomizedForTheme) {
                                    haptics.segmentSwitch()
                                    vibrancyDraft = ColorVibrancyEngine.DEFAULT_VIBRANCY
                                    lastDetentBucket = 20
                                    onUpdateSettings { it.withResetEditionCustomization(activeEdition) }
                                }
                        ) {
                            Text(
                                text = "Reset to Theme Defaults",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCustomizedForTheme) previewAccent else colors.textTertiary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item(key = "widget_customization_and_motion") {
                val customizationEnabled = WidgetCustomizationPolicy.isCustomizationEnabled(settings)
                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    Text(
                        text = "WIDGET CUSTOMIZATION & MOTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Widget Customization",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Long-press editing, gallery, and layout presets across all editions",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = customizationEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(widgetCustomizationEnabled = enabled) }
                            }
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "High Refresh Rate",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Use highest display refresh rate (90/120/144Hz+) when supported",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.highRefreshRatePreferred,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(highRefreshRatePreferred = enabled) }
                            }
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Reduced Motion",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Minimize animations and transitions across screens",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.reducedMotion,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(reducedMotion = enabled) }
                            }
                        )
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))

                    val motionPolicy = ExecutingTheme.motionPolicy
                    val selectedIntensity = AnimationIntensity.fromFloat(settings.animationIntensity)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Animation Intensity",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = selectedIntensity.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = motionPolicy.effectiveIntensity.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimationIntensity.entries.forEach { level ->
                                val isSelected = selectedIntensity == level
                                val shape = RoundedCornerShape(ExecutingRadii.sm)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(shape)
                                        .background(if (isSelected) colors.accent else colors.surfaceRecessed)
                                        .border(
                                            width = if (isSelected) 1.4.dp else ExecutingBorders.hairline,
                                            color = if (isSelected) colors.accent else colors.borderSubtle,
                                            shape = shape
                                        )
                                        .clickable {
                                            haptics.segmentSwitch()
                                            onUpdateSettings {
                                                it.copy(animationIntensity = level.storedFloat)
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = level.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) colors.onAccent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val capNote = when (motionPolicy.constraintReason) {
                            MotionConstraintReason.SYSTEM_ANIMATIONS_DISABLED ->
                                "System accessibility animations are off — transitions stay instant."
                            MotionConstraintReason.REDUCED_MOTION ->
                                "Reduced Motion is active — animations are suppressed while preserving touch feedback."
                            MotionConstraintReason.LITE_MODE ->
                                "Lite Mode caps motion to Subtle without altering your saved preference."
                            MotionConstraintReason.POWER_SAVE_MODE ->
                                "Battery Saver temporarily limits motion to Subtle."
                            MotionConstraintReason.THERMAL_THROTTLED ->
                                "Device thermal protection temporarily limits motion to Subtle."
                            else -> null
                        }
                        if (capNote != null) {
                            Text(
                                text = capNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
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
