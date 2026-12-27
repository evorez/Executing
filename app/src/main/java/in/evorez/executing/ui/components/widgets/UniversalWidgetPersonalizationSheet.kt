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
internal fun StyleSliderRow(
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
