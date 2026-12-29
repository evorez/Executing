package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.ui.platform.LocalContext
import `in`.evorez.executing.core.i18n.AppLanguage
import `in`.evorez.executing.core.i18n.AppLanguageStore
import `in`.evorez.executing.data.cloud.findActivityOrNull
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.ui.theme.MotionConstraintReason
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.ui.components.premium.EditionCompactThumbnail
import `in`.evorez.executing.ui.components.premium.FullScreenEditionPreview
import `in`.evorez.executing.ui.components.premium.PremiumFeatureCard
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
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
    val safeInsets = rememberSafeAreaInsets()
    var fullscreenPreviewEditionKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showPremiumUpgradeSheet by rememberSaveable { mutableStateOf(false) }

    val storedVibrancy = remember(settings.appEdition, settings.editionVibrancies, settings.accentIntensity) {
        settings.vibrancyFor(settings.appEdition)
    }
    var vibrancyDraft by remember(settings.appEdition, storedVibrancy) { mutableFloatStateOf(storedVibrancy) }
    var lastDetentBucket by remember(settings.appEdition, storedVibrancy) {
        mutableIntStateOf((storedVibrancy * 20f).roundToInt())
    }
    // The blur slider asserts 0f..1f and the pref is stored raw, so clamp on read.
    var blurDraft by remember(settings.blurIntensity) {
        mutableFloatStateOf(settings.blurIntensity.coerceIn(0f, 1f))
    }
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
                    Text(stringResource(R.string.a11y_reset), color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "theme_mode") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_theme_mode), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                            Text(stringResource(R.string.ui_lite_mode),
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
                    // 1. BASIC APPEARANCE — separate standalone card
                    ExecutingCard(elevated = true) {
                        val isBasicSelected = settings.appEdition == AppEdition.CLASSIC
                        val basicTitleColor = if (basicOption.lightInk) Color(0xFF141322) else Color.White
                        Row(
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = basicOption.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = basicTitleColor,
                                modifier = Modifier.weight(1f)
                            )
                            if (isBasicSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(basicOption.badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.a11y_active),
                                        tint = basicOption.badgeText,
                                        modifier = Modifier.size(14.dp)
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
                            Text(stringResource(R.string.ui_editions), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                            // Authentic miniature Home preview thumbnail
                                            EditionCompactThumbnail(
                                                edition = option.edition,
                                                isDark = previewIsDark,
                                                isSelected = isSelected,
                                                height = 104.dp
                                            )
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
                                                    Box(
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(option.borderColor),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = stringResource(R.string.a11y_selected),
                                                            tint = resolveAccentOnColor(option.borderColor),
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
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

                        // Optional larger authentic preview with full-screen launch
                        AnimatedVisibility(visible = showExpandedPreview) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EditionCompactThumbnail(
                                    edition = previewTarget.edition,
                                    isDark = previewIsDark,
                                    isSelected = settings.appEdition == previewTarget.edition,
                                    height = 224.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${previewTarget.title} Home",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.buttonPress()
                                            fullscreenPreviewEditionKey = previewTarget.edition.name
                                        }
                                    ) {
                                        Text(stringResource(R.string.ui_full_screen),
                                            color = previewTarget.borderColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "glass_blur_surfaces") {
                val controlsActive = !settings.liteMode
                val glassSlidersActive = controlsActive && settings.glassEffectsEnabled
                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    Text(stringResource(R.string.ui_glass_blur_backdrops), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ui_glass_blur_effects),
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

                    var showGlassTuning by rememberSaveable { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .alpha(if (glassSlidersActive) 1f else 0.45f)
                            .clickable(enabled = glassSlidersActive) {
                                haptics.buttonPress()
                                showGlassTuning = !showGlassTuning
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_optical_depth_tuning), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                text = "Blur ${(blurDraft * 100).roundToInt()}% · Opacity ${(transparencyDraft * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = if (showGlassTuning) "Hide" else "Tune",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }

                    AnimatedVisibility(visible = showGlassTuning) {
                        Column(modifier = Modifier.padding(top = 8.dp).alpha(if (glassSlidersActive) 1f else 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.ui_blur_intensity), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                            Text(stringResource(R.string.ui_bubble_magnification_refraction),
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
                                Text(stringResource(R.string.ui_focus), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text("12:30", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text(stringResource(R.string.ui_tasks_2), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                                    Color.White.copy(alpha = 0f),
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
                            Text(stringResource(R.string.ui_surface_transparency), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsActive) 1f else 0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ui_decorative_backdrops),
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
                val curatedOptions = remember(accentOptions) { accentOptions.drop(1) }
                val isDefaultSelected = settings.isThemeDefaultAccent(activeEdition)
                val vibrancyPercent = (vibrancyDraft * 100f).roundToInt().coerceIn(0, 200)
                val isDefaultVibrancy = abs(vibrancyDraft - ColorVibrancyEngine.DEFAULT_VIBRANCY) < 0.005f
                val isCustomizedForTheme = !isDefaultSelected || !isDefaultVibrancy
                val milestoneStops = remember {
                    listOf(
                        0.0f to "0%",
                        0.5f to "50%",
                        1.0f to "100%",
                        1.5f to "150%",
                        2.0f to "200%"
                    )
                }

                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_accent_color),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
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
                            Text(stringResource(R.string.a11y_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCustomizedForTheme) previewAccent else colors.textTertiary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val defaultLiveSwatch = remember(activeEdition, swatchIsDark, vibrancyDraft) {
                        ThemeAccentCatalog.resolveColor(
                            edition = activeEdition,
                            isDark = swatchIsDark,
                            selectedId = THEME_DEFAULT_ACCENT_ID,
                            accentIntensity = vibrancyDraft
                        )
                    }
                    val defaultCheckTint = resolveAccentOnColor(defaultLiveSwatch)

                    // Compact 7-swatch wrap/grid (Default + 6 curated swatches without visible color names)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(defaultLiveSwatch)
                                .border(
                                    width = if (isDefaultSelected) 2.2.dp else 1.dp,
                                    color = if (isDefaultSelected) colors.textPrimary else defaultLiveSwatch.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = "Theme default accent" }
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.withEditionAccent(activeEdition, null) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDefaultSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = defaultCheckTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        curatedOptions.forEach { option ->
                            val selected = !isDefaultSelected && selectedAccentId == option.id
                            val swatch = remember(option, swatchIsDark, vibrancyDraft) {
                                ColorVibrancyEngine.apply(
                                    rawAccent = option.colorFor(swatchIsDark),
                                    isDark = swatchIsDark,
                                    vibrancy = vibrancyDraft
                                )
                            }
                            val checkTint = resolveAccentOnColor(swatch)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else swatch.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = option.label }
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.withEditionAccent(activeEdition, option.id) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_color_vibrancy),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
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

                    if (activeEdition == AppEdition.LUMINA) {
                        var glowDraft by remember(settings.luminaGlowIntensity) {
                            mutableFloatStateOf(settings.luminaGlowIntensity.coerceIn(0f, 1f))
                        }
                        var lastGlowBucket by remember(settings.luminaGlowIntensity) {
                            mutableIntStateOf((settings.luminaGlowIntensity * 20f).roundToInt())
                        }
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text(stringResource(R.string.ui_amoled_glow_2),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminaGlowStyle.entries.forEach { glowOption ->
                                val selected = settings.luminaGlowStyle == glowOption
                                val chipShape = RoundedCornerShape(ExecutingRadii.sm)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(chipShape)
                                        .background(if (selected) previewAccent.copy(alpha = 0.14f) else colors.surfaceRecessed)
                                        .border(
                                            width = if (selected) 1.4.dp else ExecutingBorders.hairline,
                                            color = if (selected) previewAccent else colors.borderSubtle,
                                            shape = chipShape
                                        )
                                        .clickable {
                                            haptics.segmentSwitch()
                                            onUpdateSettings { it.copy(luminaGlowStyle = glowOption) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = glowOption.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.textPrimary else colors.textSecondary
                                    )
                                }
                            }
                        }
                        if (settings.luminaGlowStyle != LuminaGlowStyle.OFF) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.ui_glow_intensity),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = "${(glowDraft * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = previewAccent
                                )
                            }
                            Slider(
                                value = glowDraft,
                                onValueChange = { v ->
                                    glowDraft = v.coerceIn(0f, 1f)
                                    val bucket = (glowDraft * 20f).roundToInt()
                                    if (bucket != lastGlowBucket) {
                                        lastGlowBucket = bucket
                                        haptics.sliderDetent()
                                    }
                                },
                                onValueChangeFinished = {
                                    onUpdateSettings { it.copy(luminaGlowIntensity = glowDraft) }
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }
                }
            }

            item(key = "widget_customization_and_motion") {
                val customizationEnabled = WidgetCustomizationPolicy.isCustomizationEnabled(settings)
                ExecutingCard(customPadding = PaddingValues(13.dp)) {
                    Text(stringResource(R.string.ui_widgets_motion),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ui_widget_customization),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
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
                        Text(stringResource(R.string.ui_high_refresh_rate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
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
                        Text(stringResource(R.string.ui_reduced_motion),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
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
                            Text(stringResource(R.string.ui_animation_intensity),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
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
                                "System accessibility animations are off."
                            MotionConstraintReason.REDUCED_MOTION ->
                                "Reduced Motion is active."
                            MotionConstraintReason.LITE_MODE ->
                                "Lite Mode caps motion to Subtle."
                            MotionConstraintReason.POWER_SAVE_MODE ->
                                "Battery Saver limits motion to Subtle."
                            MotionConstraintReason.THERMAL_THROTTLED ->
                                "Thermal throttling limits motion to Subtle."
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

            item(key = "layout_density_card") {
                LayoutDensityStudioCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }

            item(key = "launcher_icon_card") {
                LauncherIconStudioCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }

            item(key = "app_language") {
                LanguagePreferenceCard()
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
                                Text(stringResource(R.string.ui_typography_fonts), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "${settings.fontChoice.label} · ${(settings.fontScaleMultiplier * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.a11y_open_font_studio),
                            tint = colors.textTertiary
                        )
                    }
                }
            }

            item(key = "premium_membership_link") {
                ExecutingCard(
                    onClick = {
                        haptics.buttonPress()
                        showPremiumUpgradeSheet = true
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
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(stringResource(R.string.ui_executing_premium), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(stringResource(R.string.ui_compare_all_6_crafted_editions_upcoming_options),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.a11y_explore_executing_premium),
                            tint = colors.textTertiary
                        )
                    }
                }
            }
        }
    }

    if (showPremiumUpgradeSheet) {
        `in`.evorez.executing.ui.components.premium.PremiumUpgradeSheet(
            title = "Executing Premium",
            subtitle = "Unlock all 6 crafted Editions, custom themes, and expanded tools when billing opens.",
            highlightedEdition = settings.appEdition,
            contextBadge = "APPEARANCE PREVIEW",
            onDismiss = { showPremiumUpgradeSheet = false },
            onOpenPremiumPlans = onOpenPremiumPlans
        )
    }

    fullscreenPreviewEditionKey?.let { key ->
        val edition = AppEdition.entries.firstOrNull { it.name == key }
        if (edition != null) {
            FullScreenEditionPreview(
                initialEdition = edition,
                initialDark = previewIsDark,
                onSelectEdition = { selected ->
                    onUpdateSettings { it.copy(appEdition = selected) }
                },
                onDismiss = { fullscreenPreviewEditionKey = null }
            )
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

/**
 * App language. Mandatory the moment the app ships more than one language: a user who cannot find
 * the switch will never see the translations, and Android 12 and below has no system setting to
 * fall back on.
 */
@Composable
private fun LanguagePreferenceCard() {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var selected by remember { mutableStateOf(AppLanguageStore.current(context)) }
    var showPicker by remember { mutableStateOf(false) }

    ExecutingCard(
        onClick = {
            haptics.buttonPress()
            showPicker = true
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
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.language_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(selected.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary
            )
        }
    }

    if (!showPicker) return

    AlertDialog(
        onDismissRequest = { showPicker = false },
        title = { Text(text = stringResource(R.string.language_title)) },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { showPicker = false }) {
                Text(text = stringResource(R.string.a11y_cancel))
            }
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.language_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                selected = language
                                showPicker = false
                                context.findActivityOrNull()?.let { AppLanguageStore.applyTo(it, language) }
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == language, onClick = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(language.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                if (selected.isRtl) {
                    Text(
                        text = stringResource(R.string.language_rtl_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    )
}
