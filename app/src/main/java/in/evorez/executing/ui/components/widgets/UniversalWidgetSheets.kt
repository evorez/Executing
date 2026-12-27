package `in`.evorez.executing.ui.components.widgets

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.PinWidgetStatus
import `in`.evorez.executing.widget.requestPinGalleryLauncherWidget
import kotlin.math.roundToInt

private enum class GallerySectionTab {
    ALL,
    FAVORITES,
    RECENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWidgetGallerySheet(
    hostEdition: AppEdition,
    currentLayout: List<UniversalWidgetInstance>,
    data: UniversalWidgetBoardData,
    initialPlacement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
    replacingWidgetId: String? = null,
    favoriteKindNames: Set<String> = data.settings.widgetFavoriteKinds,
    recentKindNames: List<String> = data.settings.widgetRecentKinds,
    onToggleFavoriteKind: (UniversalWidgetKind) -> Unit = {},
    onAddWidget: (UniversalWidgetKind, Boolean) -> Unit = { _, _ -> },
    onAddWidgetToPlacement: ((UniversalWidgetKind, Boolean, UniversalWidgetPlacement) -> Unit)? = null,
    onAddWidgetWithSize: ((UniversalWidgetKind, Boolean, UniversalWidgetPlacement, UniversalWidgetSize) -> Unit)? = null,
    onReplaceWidget: ((String, UniversalWidgetKind, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val hostTokens = resolveThemeSurfaceTokens(hostEdition)
    val metrics = rememberComputedMetrics(data)
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var sectionTab by remember { mutableStateOf(GallerySectionTab.ALL) }
    var selectedCategory by remember { mutableStateOf<WidgetCategory?>(null) }
    var selectedOriginFilter by remember { mutableStateOf<WidgetOriginTheme?>(null) }
    var useOriginStyleOnAdd by remember { mutableStateOf(hostEdition == AppEdition.MOCHI) }
    var targetPlacement by remember(initialPlacement) { mutableStateOf(initialPlacement) }
    val chosenSizeByKind = remember { mutableStateMapOf<UniversalWidgetKind, UniversalWidgetSize>() }

    val installedCountByKind = remember(currentLayout) {
        currentLayout.groupingBy { it.kind }.eachCount()
    }

    val filteredKinds = remember(
        searchQuery,
        sectionTab,
        selectedCategory,
        selectedOriginFilter,
        favoriteKindNames,
        recentKindNames
    ) {
        val basePool = when (sectionTab) {
            GallerySectionTab.ALL -> UniversalWidgetKind.entries
            GallerySectionTab.FAVORITES -> UniversalWidgetKind.entries.filter { it.name in favoriteKindNames }
            GallerySectionTab.RECENT -> recentKindNames.mapNotNull { name ->
                runCatching { UniversalWidgetKind.valueOf(name) }.getOrNull()
            }
        }
        val q = searchQuery.trim().lowercase()
        basePool.filter { kind ->
            val matchesCat = selectedCategory == null || kind.category == selectedCategory
            val matchesOrigin = selectedOriginFilter == null || kind.origin == selectedOriginFilter
            val matchesQuery = q.isEmpty() ||
                kind.title.lowercase().contains(q) ||
                kind.description.lowercase().contains(q) ||
                kind.category.label.lowercase().contains(q) ||
                kind.origin.label.lowercase().contains(q)
            matchesCat && matchesOrigin && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (replacingWidgetId != null) "Replace Widget" else "Widget Gallery",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (replacingWidgetId != null) {
                            "Choose a replacement widget for ${targetPlacement.shortLabel}"
                        } else {
                            "Destination: ${targetPlacement.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                WidgetActionPill(
                    label = if (useOriginStyleOnAdd) "Original Style" else "Follow ${hostEdition.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    bg = hostTokens.accentSoft,
                    ink = hostTokens.accent,
                    borderColor = hostTokens.accent.copy(alpha = 0.35f),
                    onClick = {
                        haptics.segmentSwitch()
                        useOriginStyleOnAdd = !useOriginStyleOnAdd
                    }
                )
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.ui_search_widgets_categories_or_styles)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_clear_search), modifier = Modifier.size(16.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Destination picker (only when adding)
            if (replacingWidgetId == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_add_to),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    UniversalWidgetPlacement.entries.forEach { slot ->
                        GalleryFilterChip(
                            label = slot.shortLabel,
                            selected = targetPlacement == slot,
                            accent = hostTokens.accent,
                            trackBg = colors.surfaceRecessed,
                            ink = colors.textSecondary,
                            onClick = {
                                haptics.segmentSwitch()
                                targetPlacement = slot
                            }
                        )
                    }
                }
            }

            // Favorites / Recent / Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GalleryFilterChip(
                    label = "All (${UniversalWidgetKind.entries.size})",
                    selected = sectionTab == GallerySectionTab.ALL && selectedCategory == null,
                    accent = hostTokens.accent,
                    trackBg = colors.surfaceRecessed,
                    ink = colors.textSecondary,
                    onClick = {
                        haptics.segmentSwitch()
                        sectionTab = GallerySectionTab.ALL
                        selectedCategory = null
                    }
                )
                GalleryFilterChip(
                    label = "Favorites (${favoriteKindNames.size})",
                    selected = sectionTab == GallerySectionTab.FAVORITES,
                    accent = hostTokens.accent,
                    trackBg = colors.surfaceRecessed,
                    ink = colors.textSecondary,
                    onClick = {
                        haptics.segmentSwitch()
                        sectionTab = GallerySectionTab.FAVORITES
                        selectedCategory = null
                    }
                )
                GalleryFilterChip(
                    label = "Recent (${recentKindNames.size})",
                    selected = sectionTab == GallerySectionTab.RECENT,
                    accent = hostTokens.accent,
                    trackBg = colors.surfaceRecessed,
                    ink = colors.textSecondary,
                    onClick = {
                        haptics.segmentSwitch()
                        sectionTab = GallerySectionTab.RECENT
                        selectedCategory = null
                    }
                )
                WidgetCategory.entries.forEach { category ->
                    GalleryFilterChip(
                        label = category.label,
                        selected = sectionTab == GallerySectionTab.ALL && selectedCategory == category,
                        accent = hostTokens.accent,
                        trackBg = colors.surfaceRecessed,
                        ink = colors.textSecondary,
                        onClick = {
                            haptics.segmentSwitch()
                            sectionTab = GallerySectionTab.ALL
                            selectedCategory = if (selectedCategory == category) null else category
                        }
                    )
                }
            }

            // Origin edition quick filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_style),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textTertiary,
                    modifier = Modifier.padding(end = 2.dp)
                )
                GalleryFilterChip(
                    label = "All Editions",
                    selected = selectedOriginFilter == null,
                    accent = hostTokens.accentDeep,
                    trackBg = colors.surfaceRecessed,
                    ink = colors.textSecondary,
                    onClick = {
                        haptics.segmentSwitch()
                        selectedOriginFilter = null
                    }
                )
                WidgetOriginTheme.entries.forEach { origin ->
                    GalleryFilterChip(
                        label = origin.label,
                        selected = selectedOriginFilter == origin,
                        accent = hostTokens.accentDeep,
                        trackBg = colors.surfaceRecessed,
                        ink = colors.textSecondary,
                        onClick = {
                            haptics.segmentSwitch()
                            selectedOriginFilter = if (selectedOriginFilter == origin) null else origin
                        }
                    )
                }
            }

            if (filteredKinds.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (sectionTab) {
                                GallerySectionTab.FAVORITES -> "No favorite widgets yet"
                                GallerySectionTab.RECENT -> "No recently added widgets yet"
                                GallerySectionTab.ALL -> "No matching widgets"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_tap_the_star_on_any_widget_card_to_save_it_to_favorites_o),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.heightIn(max = 480.dp)
                ) {
                    items(filteredKinds, key = { it.name }) { kind ->
                        val existingCount = installedCountByKind[kind] ?: 0
                        val isFav = kind.name in favoriteKindNames
                        val selectedSize = chosenSizeByKind[kind] ?: kind.defaultSize
                        val previewEdition = if (useOriginStyleOnAdd) kind.origin.edition else hostEdition
                        val previewTokens = resolveThemeSurfaceTokens(previewEdition)
                        val previewInstance = remember(kind, selectedSize, useOriginStyleOnAdd) {
                            UniversalWidgetInstance(
                                id = "preview_${kind.name}",
                                kind = kind,
                                size = selectedSize,
                                mode = UniversalWidgetMode.COMPACT,
                                useOriginStyle = useOriginStyleOnAdd
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            shadowElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = previewTokens.accentSoft,
                                                shadowElevation = 0.dp
                                            ) {
                                                Text(
                                                    text = kind.category.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                    color = previewTokens.accent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (existingCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = hostTokens.mintSoft,
                                                    shadowElevation = 0.dp
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = hostTokens.mint, modifier = Modifier.size(11.dp))
                                                        Text(
                                                            text = if (existingCount > 1) "Added ×$existingCount" else "Added",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                            color = hostTokens.mint
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = kind.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = kind.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptics.segmentSwitch()
                                                onToggleFavoriteKind(kind)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                                contentDescription = if (isFav) "Remove favorite" else "Favorite widget",
                                                tint = if (isFav) Color(0xFFF59E0B) else colors.textTertiary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = hostTokens.accent,
                                            shadowElevation = 0.dp,
                                            modifier = Modifier.clickable {
                                                haptics.buttonPress()
                                                if (replacingWidgetId != null && onReplaceWidget != null) {
                                                    onReplaceWidget(replacingWidgetId, kind, useOriginStyleOnAdd)
                                                } else if (onAddWidgetWithSize != null) {
                                                    onAddWidgetWithSize(kind, useOriginStyleOnAdd, targetPlacement, selectedSize)
                                                } else if (onAddWidgetToPlacement != null) {
                                                    onAddWidgetToPlacement(kind, useOriginStyleOnAdd, targetPlacement)
                                                } else {
                                                    onAddWidget(kind, useOriginStyleOnAdd)
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Add,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (replacingWidgetId != null) "Replace" else "Add",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compatible size selector pills
                                if (replacingWidgetId == null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(stringResource(R.string.ui_size),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textTertiary
                                        )
                                        kind.supportedSizes.forEach { sz ->
                                            val isSelected = selectedSize == sz
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isSelected) hostTokens.accentSoft else colors.surfaceRecessed,
                                                border = if (isSelected) BorderStroke(1.dp, hostTokens.accent.copy(alpha = 0.5f)) else null,
                                                modifier = Modifier.clickable {
                                                    haptics.segmentSwitch()
                                                    chosenSizeByKind[kind] = sz
                                                }
                                            ) {
                                                Text(
                                                    text = sz.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = if (isSelected) hostTokens.accent else colors.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(stringResource(R.string.ui_pin_to_phone),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = previewTokens.accent,
                                            modifier = Modifier
                                                .clickable {
                                                    haptics.buttonPress()
                                                    val pinThemeKey = if (useOriginStyleOnAdd) {
                                                        LauncherWidgetBindingStore.THEME_ORIGIN
                                                    } else {
                                                        hostEdition.name
                                                    }
                                                    val status = requestPinGalleryLauncherWidget(context, kind, pinThemeKey)
                                                    val msg = if (status == PinWidgetStatus.REQUESTED) {
                                                        "Pin ${kind.title} to your home screen."
                                                    } else {
                                                        "Add via your phone launcher's Widgets menu."
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // Live Theme Preview Frame
                                UniversalWidgetCardHost(
                                    renderEdition = previewEdition,
                                    styleConfig = previewInstance.style,
                                    selectedBorder = false,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    UniversalWidgetContent(
                                        widget = previewInstance,
                                        renderEdition = previewEdition,
                                        tokens = previewTokens,
                                        data = data,
                                        metrics = metrics,
                                        onToggleHabitToday = {},
                                        onToggleTask = {},
                                        onOpenHabitDetail = {},
                                        onOpenFocus = {},
                                        onLogHydration = {},
                                        onToggleDiscipline = {},
                                        onOpenHabits = {},
                                        onOpenGoals = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWidgetPersonalizationSheet(
    hostEdition: AppEdition,
    widget: UniversalWidgetInstance,
    data: UniversalWidgetBoardData,
    onUpdateWidget: (UniversalWidgetInstance) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val metrics = rememberComputedMetrics(data)

    val renderEdition = if (widget.useOriginStyle) widget.kind.origin.edition else hostEdition
    val renderTokens = resolveThemeSurfaceTokens(renderEdition)
    val style = widget.style

    val supportsGraphStyle = widget.kind in setOf(
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY
    )
    val supportsDataSource = widget.kind in setOf(
        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS,
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
        UniversalWidgetKind.JOURNAL_REFLECTION
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize ${widget.kind.title}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(stringResource(R.string.ui_changes_update_live_and_save_when_you_tap_done),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                TextButton(
                    onClick = {
                        haptics.buttonPress()
                        onUpdateWidget(widget.copy(style = UniversalWidgetStyleConfig()))
                    }
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_reset_style))
                }
            }

            // Live preview of the customized widget
            UniversalWidgetCardHost(
                renderEdition = renderEdition,
                styleConfig = style,
                selectedBorder = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                UniversalWidgetContent(
                    widget = widget,
                    renderEdition = renderEdition,
                    tokens = renderTokens,
                    data = data,
                    metrics = metrics,
                    onToggleHabitToday = {},
                    onToggleTask = {},
                    onOpenHabitDetail = {},
                    onOpenFocus = {},
                    onLogHydration = {},
                    onToggleDiscipline = {},
                    onOpenHabits = {},
                    onOpenGoals = {}
                )
            }

            // Size & Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ui_size_2), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    widget.kind.supportedSizes.forEach { sz ->
                        GalleryFilterChip(
                            label = sz.label,
                            selected = widget.size == sz,
                            accent = renderTokens.accent,
                            trackBg = colors.surfaceRecessed,
                            ink = colors.textSecondary,
                            onClick = {
                                haptics.segmentSwitch()
                                onUpdateWidget(widget.copy(size = sz))
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_information_density), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Text(stringResource(R.string.ui_compact_shows_essentials_detailed_adds_context), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UniversalWidgetMode.entries.forEach { mode ->
                        GalleryFilterChip(
                            label = mode.label,
                            selected = widget.mode == mode,
                            accent = renderTokens.accent,
                            trackBg = colors.surfaceRecessed,
                            ink = colors.textSecondary,
                            onClick = {
                                haptics.segmentSwitch()
                                onUpdateWidget(widget.copy(mode = mode))
                            }
                        )
                    }
                }
            }

            // Edition Style: Follow current vs Preserve original
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_widget_design_theme), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = if (widget.useOriginStyle) "Preserving ${widget.kind.origin.label} original styling"
                        else "Following current ${hostEdition.name.lowercase().replaceFirstChar { it.uppercase() }} edition",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                WidgetActionPill(
                    label = if (widget.useOriginStyle) widget.kind.origin.label else "Follow Edition",
                    bg = renderTokens.accentSoft,
                    ink = renderTokens.accent,
                    icon = Icons.Outlined.Palette,
                    onClick = {
                        haptics.segmentSwitch()
                        onUpdateWidget(widget.copy(useOriginStyle = !widget.useOriginStyle))
                    }
                )
            }

            // Opacity Slider
            StyleSliderRow(
                label = "Background Opacity",
                valueLabel = "${(style.backgroundOpacity * 100).roundToInt()}%",
                value = style.backgroundOpacity,
                range = 0.35f..1.0f,
                accent = renderTokens.accent,
                onValueChange = { v -> onUpdateWidget(widget.copy(style = style.copy(backgroundOpacity = v))) }
            )

            // Glass Intensity Slider
            StyleSliderRow(
                label = if (resolved.liteMode) "Glass Intensity (Lite Mode active)" else "Glass & Blur Intensity",
                valueLabel = "${(style.glassIntensity * 100).roundToInt()}%",
                value = style.glassIntensity,
                range = 0.0f..1.5f,
                accent = renderTokens.accent,
                onValueChange = { v -> onUpdateWidget(widget.copy(style = style.copy(glassIntensity = v))) }
            )

            // Corner Radius Slider
            StyleSliderRow(
                label = "Corner Roundness",
                valueLabel = "${style.cornerRadiusDp}dp",
                value = style.cornerRadiusDp.toFloat(),
                range = 10f..32f,
                accent = renderTokens.accent,
                onValueChange = { v -> onUpdateWidget(widget.copy(style = style.copy(cornerRadiusDp = v.roundToInt()))) }
            )

            // Accent Intensity Slider
            StyleSliderRow(
                label = "Accent Intensity",
                valueLabel = "${(style.accentIntensity * 100).roundToInt()}%",
                value = style.accentIntensity,
                range = 0.3f..1.6f,
                accent = renderTokens.accent,
                onValueChange = { v -> onUpdateWidget(widget.copy(style = style.copy(accentIntensity = v))) }
            )

            // Border & Title Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_border_visibility), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                Switch(
                    checked = style.showBorder,
                    onCheckedChange = { checked ->
                        haptics.segmentSwitch()
                        onUpdateWidget(widget.copy(style = style.copy(showBorder = checked)))
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_show_widget_title), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                Switch(
                    checked = style.showTitle,
                    onCheckedChange = { checked ->
                        haptics.segmentSwitch()
                        onUpdateWidget(widget.copy(style = style.copy(showTitle = checked)))
                    }
                )
            }

            if (supportsGraphStyle) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ui_graph_presentation), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WidgetGraphStyle.entries.forEach { gs ->
                            GalleryFilterChip(
                                label = gs.label,
                                selected = style.graphStyle == gs,
                                accent = renderTokens.accent,
                                trackBg = colors.surfaceRecessed,
                                ink = colors.textSecondary,
                                onClick = {
                                    haptics.segmentSwitch()
                                    onUpdateWidget(widget.copy(style = style.copy(graphStyle = gs)))
                                }
                            )
                        }
                    }
                }
            }

            if (supportsDataSource) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ui_data_source), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetDataSource.entries.forEach { ds ->
                            GalleryFilterChip(
                                label = ds.label,
                                selected = style.dataSource == ds,
                                accent = renderTokens.accent,
                                trackBg = colors.surfaceRecessed,
                                ink = colors.textSecondary,
                                onClick = {
                                    haptics.segmentSwitch()
                                    onUpdateWidget(widget.copy(style = style.copy(dataSource = ds)))
                                }
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = renderTokens.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.buttonPress()
                        onDismiss()
                    }
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.ui_apply_close),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StyleSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            )
        )
    }
}

@Composable
internal fun GalleryFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    trackBg: Color,
    ink: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else trackBg,
        shadowElevation = 0.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) Color.White else ink,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
