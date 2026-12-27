package `in`.evorez.executing.widget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun WidgetDetailCustomizationScreen(
    config: LauncherWidgetConfig,
    settings: AppSettings,
    isBrowsePinMode: Boolean,
    isReconfiguringExisting: Boolean,
    isFavorite: Boolean,
    activeGoals: List<GoalEntity>,
    onBack: () -> Unit,
    onOpenGallery: () -> Unit,
    onToggleFavorite: () -> Unit,
    onConfigChange: (LauncherWidgetConfig) -> Unit,
    onResetToDefault: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val spec = remember(config.kind) { LauncherWidgetMetadata.specFor(config.kind) }
    val supportedSizes = spec.supportedSizes.ifEmpty { listOf(LauncherWidgetSizeTier.STANDARD_4X2) }
    val initialPage = supportedSizes.indexOf(spec.defaultSize).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { supportedSizes.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(config.kind) {
        val target = supportedSizes.indexOf(spec.defaultSize).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val resolvedEdition = remember(config.themeKey, config.kind, settings) {
        LauncherWidgetBindingStore.resolveEditionForBinding(config.themeKey, config.kind, settings)
    }
    val accentOptions = remember(resolvedEdition) {
        ThemeAccentCatalog.optionsFor(resolvedEdition)
    }
    val selectedGoalTitle = remember(config.selectedGoalId, activeGoals) {
        activeGoals.firstOrNull { it.id == config.selectedGoalId }?.title
            ?: activeGoals.firstOrNull()?.title
    }
    var previewDarkWallpaper by remember { mutableStateOf(true) }
    var advancedExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.a11y_back),
                        tint = colors.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.displayTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.shortSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isReconfiguringExisting) {
                    TextButton(onClick = onOpenGallery) {
                        Text(stringResource(R.string.ui_change))
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.a11y_favorite),
                        tint = if (isFavorite) colors.accent else colors.textSecondary
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetToDefault,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.a11y_reset))
                    }
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when {
                                isReconfiguringExisting -> "Save Changes"
                                isBrowsePinMode -> "Pin to Home Screen"
                                else -> "Add Widget"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Swipeable Live Preview Stage across supported widget sizes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_live_preview),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    if (config.backgroundOpacity < 0.96f) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = previewDarkWallpaper,
                                onClick = { previewDarkWallpaper = true },
                                label = { Text(stringResource(R.string.ui_dark_bg)) }
                            )
                            FilterChip(
                                selected = !previewDarkWallpaper,
                                onClick = { previewDarkWallpaper = false },
                                label = { Text(stringResource(R.string.ui_light_bg)) }
                            )
                        }
                    } else {
                        Text(stringResource(R.string.ui_swipe_to_inspect_sizes),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val stageBg = when {
                    config.backgroundOpacity >= 0.96f -> Color.Transparent
                    previewDarkWallpaper -> Color(0xFF1A2234)
                    else -> Color(0xFFE7ECF5)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(stageBg)
                        .padding(vertical = 4.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) { page ->
                        val tier = supportedSizes[page]
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewW = tier.previewDpSize.width.coerceAtMost(312.dp)
                            val previewH = tier.previewDpSize.height.coerceAtMost(208.dp)
                            LauncherWidgetComposePreview(
                                config = config,
                                sizeTier = tier,
                                settings = settings,
                                goalTitleOverride = selectedGoalTitle,
                                modifier = Modifier.size(width = previewW, height = previewH)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    supportedSizes.forEachIndexed { idx, tier ->
                        val selected = pagerState.currentPage == idx
                        FilterChip(
                            selected = selected,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            label = { Text("${tier.gridLabel} · ${tier.label}") }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.ui_actual_cell_sizes_and_resize_bounds_depend_on_your_androi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                // Style & Edition Controls
            CustomizationSection(title = "Edition & Appearance") {
                Text(stringResource(R.string.ui_edition_style), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                val themeChoices = listOf(
                    LauncherWidgetBindingStore.THEME_ORIGIN to "Widget Default",
                    LauncherWidgetBindingStore.THEME_FOLLOW_APP to "Follow App",
                    "CLASSIC" to "Classic",
                    "VERTEX" to "Vertex",
                    "NEON" to "Neon",
                    "LUMINA" to "Lumina",
                    "MOCHI" to "Mochi",
                    "AURA" to "Aura"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    themeChoices.forEach { (key, label) ->
                        FilterChip(
                            selected = config.themeKey.equals(key, ignoreCase = true),
                            onClick = {
                                onConfigChange(
                                    config.copy(
                                        themeKey = key,
                                        accentKey = LauncherWidgetConfig.ACCENT_EDITION_DEFAULT
                                    )
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ui_light_dark_mode), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherWidgetAppearanceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.appearanceMode.equals(mode.key, ignoreCase = true),
                            onClick = { onConfigChange(config.copy(appearanceMode = mode.key)) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ui_accent_color_2), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDefaultAccent = config.accentKey == LauncherWidgetConfig.ACCENT_EDITION_DEFAULT
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isDefaultAccent) colors.accent.copy(alpha = 0.16f) else colors.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (isDefaultAccent) colors.accent else colors.border,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                onConfigChange(config.copy(accentKey = LauncherWidgetConfig.ACCENT_EDITION_DEFAULT))
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.ui_default_2),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDefaultAccent) colors.accent else colors.textPrimary
                        )
                    }
                    accentOptions.forEach { opt ->
                        val selected = config.accentKey == opt.id
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(opt.colorFor(colors.isDark))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.border,
                                    shape = CircleShape
                                )
                                .clickable { onConfigChange(config.copy(accentKey = opt.id)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Surface & Layout Controls
            CustomizationSection(title = "Transparency & Surface") {
                Text(stringResource(R.string.ui_background_preset), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                val activePreset = LauncherWidgetOpacityPreset.nearestFor(config.backgroundOpacity)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherWidgetOpacityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = activePreset == preset,
                            onClick = { onConfigChange(config.copy(backgroundOpacity = preset.opacity)) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.ui_background_opacity), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text("${(config.backgroundOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
                Slider(
                    value = config.backgroundOpacity,
                    onValueChange = { onConfigChange(config.copy(backgroundOpacity = it)) },
                    valueRange = 0.0f..1.0f
                )

                if (config.isFullyTransparent) {
                    Text(stringResource(R.string.ui_0_removes_background_surfaces_and_borders_for_a_clean_wal),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_wallpaper_text_contrast), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundContrast.entries.forEach { contrast ->
                            FilterChip(
                                selected = config.foregroundContrast.equals(contrast.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundContrast = contrast.key)) },
                                label = { Text(contrast.label) }
                            )
                        }
                    }
                } else {
                    if (spec.supportsCornerRadius) {
                        val activeRadius = if (config.cornerRadiusDp < 0) 20f else config.cornerRadiusDp.toFloat()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.ui_corner_roundness), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = if (config.cornerRadiusDp < 0) "Auto" else "${config.cornerRadiusDp} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                        Slider(
                            value = activeRadius,
                            onValueChange = { onConfigChange(config.copy(cornerRadiusDp = it.roundToInt())) },
                            valueRange = 8f..28f
                        )
                    }

                    if (spec.supportsBorderToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_show_border), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = config.showBorder,
                                onCheckedChange = { onConfigChange(config.copy(showBorder = it)) }
                            )
                        }
                    }
                }

                if (spec.supportsDensity) {
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.ui_information_density), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetContentDensity.entries.forEach { density ->
                            FilterChip(
                                selected = config.contentDensity.equals(density.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(contentDensity = density.key)) },
                                label = { Text(density.label) }
                            )
                        }
                    }
                }
            }

            // Progressively Disclosed Advanced Customization (6L-F)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { advancedExpanded = !advancedExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_advanced_customization),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_minimal_mode_text_color_title_alignment),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (advancedExpanded) "Collapse" else "Expand",
                        tint = colors.textSecondary
                    )
                }

                if (advancedExpanded) {
                    Spacer(Modifier.height(12.dp))
                    if (spec.supportsTitleToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_show_widget_title), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = config.showTitle,
                                onCheckedChange = { onConfigChange(config.copy(showTitle = it)) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_show_secondary_info), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Switch(
                            checked = config.showSecondaryInfo,
                            onCheckedChange = { onConfigChange(config.copy(showSecondaryInfo = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_minimal_mode), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(stringResource(R.string.ui_focus_on_primary_metric_core_action), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = config.minimalMode,
                            onCheckedChange = { onConfigChange(config.copy(minimalMode = it)) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_foreground_contrast), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundContrast.entries.forEach { contrast ->
                            FilterChip(
                                selected = config.foregroundContrast.equals(contrast.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundContrast = contrast.key)) },
                                label = { Text(contrast.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_foreground_color), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LauncherWidgetForegroundColorOption.entries.forEach { fg ->
                            FilterChip(
                                selected = config.foregroundColorKey.equals(fg.key, ignoreCase = true),
                                onClick = { onConfigChange(config.copy(foregroundColorKey = fg.key)) },
                                label = { Text(fg.label) }
                            )
                        }
                    }

                    if (spec.supportsAlignment) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.ui_content_alignment), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherWidgetContentAlignment.entries.forEach { alignOpt ->
                                FilterChip(
                                    selected = config.contentAlignment.equals(alignOpt.key, ignoreCase = true),
                                    onClick = { onConfigChange(config.copy(contentAlignment = alignOpt.key)) },
                                    label = { Text(alignOpt.label) }
                                )
                            }
                        }
                    }
                }
            }
            } else {
                Text(stringResource(R.string.ui_style_customization_is_off_enable_widget_customization_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Progressive Disclosure Content Source Controls
            if (spec.supportsDataSource || spec.supportsGoalPicker || spec.supportsTrackerPicker ||
                spec.supportsQuickActionsPicker || spec.supportsPrivacyOverride
            ) {
                CustomizationSection(title = "Data & Privacy") {
                    if (spec.supportsDataSource) {
                        Text(stringResource(R.string.ui_items_filter), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherWidgetDataSource.entries.forEach { ds ->
                                FilterChip(
                                    selected = config.dataSource.equals(ds.key, ignoreCase = true),
                                    onClick = { onConfigChange(config.copy(dataSource = ds.key)) },
                                    label = { Text(ds.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsTrackerPicker) {
                        Text(stringResource(R.string.ui_tracker_type), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherTrackerOption.entries.forEach { tracker ->
                                FilterChip(
                                    selected = LauncherTrackerOption.fromKey(config.selectedTrackerKey) == tracker,
                                    onClick = { onConfigChange(config.copy(selectedTrackerKey = tracker.key)) },
                                    label = { Text(tracker.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsGoalPicker) {
                        Text(stringResource(R.string.ui_tracked_goal), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = config.selectedGoalId == null,
                                onClick = { onConfigChange(config.copy(selectedGoalId = null)) },
                                label = { Text(stringResource(R.string.ui_top_active_goal)) }
                            )
                            activeGoals.forEach { goal ->
                                FilterChip(
                                    selected = config.selectedGoalId == goal.id,
                                    onClick = { onConfigChange(config.copy(selectedGoalId = goal.id)) },
                                    label = { Text(goal.title, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsQuickActionsPicker) {
                        Text(stringResource(R.string.ui_visible_quick_actions_pick_up_to_4), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherQuickActionOption.entries.forEach { opt ->
                                val selected = opt.id in config.selectedQuickActions
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            if (config.selectedQuickActions.size > 1) {
                                                config.selectedQuickActions - opt.id
                                            } else {
                                                config.selectedQuickActions
                                            }
                                        } else {
                                            (config.selectedQuickActions + opt.id).takeLast(4)
                                        }
                                        onConfigChange(config.copy(selectedQuickActions = next))
                                    },
                                    label = { Text(opt.shortLabel) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (spec.supportsPrivacyOverride) {
                        Text(stringResource(R.string.ui_sensitivity_override), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        if (settings.appLockEnabled) {
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.ui_app_lock_is_active_widget_details_stay_masked_on_the_home),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val privacyOptions = listOf(
                                null to "Follow App",
                                true to "Mask Titles",
                                false to "Show Titles"
                            )
                            privacyOptions.forEach { (overrideVal, label) ->
                                FilterChip(
                                    selected = config.hideSensitiveOverride == overrideVal,
                                    onClick = { onConfigChange(config.copy(hideSensitiveOverride = overrideVal)) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun CustomizationSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}
