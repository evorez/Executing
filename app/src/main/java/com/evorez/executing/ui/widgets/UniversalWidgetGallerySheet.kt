package com.evorez.executing.ui.widgets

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.UniversalWidgetLayoutEngine
import com.evorez.executing.domain.model.WidgetCategory
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.domain.model.WidgetSize
import com.evorez.executing.domain.model.WidgetType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWidgetGallerySheet(
    visible: Boolean,
    settings: AppSettings,
    screenScope: WidgetScreenScope,
    currentWidgets: List<WidgetInstance>,
    recentlyUsedTypes: List<WidgetType>,
    globalCornerRadiusOverrideDp: Int?,
    onAddWidget: (WidgetType, WidgetSize) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val tokens = rememberUniversalWidgetThemeTokens(settings, globalCornerRadiusOverrideDp)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sampleData = remember(settings) { UniversalWidgetSampleFactory.sampleData(settings) }
    val sampleActions = remember { UniversalWidgetActions() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<WidgetCategory?>(null) }
    var previewType by remember { mutableStateOf<WidgetType?>(null) }
    var previewSize by remember { mutableStateOf(WidgetSize.SIZE_2X1) }

    val filteredWidgets = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        WidgetType.entries.filter { type ->
            val catOk = selectedCategory == null || type.category == selectedCategory
            val qOk = q.isEmpty() || q in type.title.lowercase() || q in type.description.lowercase()
            catOk && qOk
        }
    }

    val recommended = remember(screenScope, filteredWidgets) {
        filteredWidgets.filter { screenScope in it.recommendedOn }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surfaceElevatedColor,
        contentColor = tokens.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Widget Gallery",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "${settings.appEdition.label} Edition · ${screenScope.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.inkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Gallery", tint = tokens.inkSecondary)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${WidgetType.entries.size} widgets…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GalleryFilterChip("All", selectedCategory == null, tokens) { selectedCategory = null }
                WidgetCategory.entries.forEach { cat ->
                    GalleryFilterChip(cat.label, selectedCategory == cat, tokens) { selectedCategory = cat }
                }
            }

            previewType?.let { activePreview ->
                val canAdd = UniversalWidgetLayoutEngine.canAddWidget(currentWidgets, activePreview)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.surfaceRecessedColor)
                        .border(1.dp, tokens.borderColor, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sample Preview · ${activePreview.title}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accentColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activePreview.supportedSizes.forEach { sz ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (previewSize == sz) tokens.accentColor else tokens.surfaceColor)
                                        .clickable { previewSize = sz }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = sz.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (previewSize == sz) tokens.accentColor.contrastOnAccent() else tokens.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    UniversalWidgetCard(
                        instance = WidgetInstance(
                            id = "preview_${activePreview.name}",
                            type = activePreview,
                            size = previewSize,
                            isExpanded = previewSize.isExpandedLayout
                        ),
                        data = sampleData,
                        actions = sampleActions,
                        tokens = tokens,
                        isEditMode = false,
                        isPreview = true
                    )

                    Button(
                        onClick = {
                            onAddWidget(activePreview, previewSize)
                            previewType = null
                        },
                        enabled = canAdd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentColor,
                            contentColor = tokens.accentColor.contrastOnAccent()
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (canAdd) Icons.Outlined.Add else Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (canAdd) "Add ${activePreview.title} (${previewSize.shortLabel})" else "Already on ${screenScope.label}")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(360.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (searchQuery.isBlank() && selectedCategory == null && recentlyUsedTypes.isNotEmpty()) {
                    item(key = "hdr_recent") {
                        Text("Recently Used", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                    }
                    items(recentlyUsedTypes.filter { it in filteredWidgets }, key = { "recent_${it.name}" }) { type ->
                        val count = currentWidgets.count { it.type == type }
                        GalleryWidgetRow(
                            type = type,
                            addedCount = count,
                            tokens = tokens,
                            onPreview = {
                                previewType = type
                                previewSize = type.defaultSize
                            },
                            onQuickAdd = { onAddWidget(type, type.defaultSize) }
                        )
                    }
                }

                if (searchQuery.isBlank() && selectedCategory == null && recommended.isNotEmpty()) {
                    item(key = "hdr_rec") {
                        Text("Recommended for ${screenScope.label}", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                    }
                    items(recommended, key = { "rec_${it.name}" }) { type ->
                        val count = currentWidgets.count { it.type == type }
                        GalleryWidgetRow(
                            type = type,
                            addedCount = count,
                            tokens = tokens,
                            onPreview = {
                                previewType = type
                                previewSize = type.defaultSize
                            },
                            onQuickAdd = { onAddWidget(type, type.defaultSize) }
                        )
                    }
                }

                item(key = "hdr_all") {
                    Text("All Widgets (${filteredWidgets.size})", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                }
                items(filteredWidgets, key = { "all_${it.name}" }) { type ->
                    val count = currentWidgets.count { it.type == type }
                    GalleryWidgetRow(
                        type = type,
                        addedCount = count,
                        tokens = tokens,
                        onPreview = {
                            previewType = type
                            previewSize = type.defaultSize
                        },
                        onQuickAdd = { onAddWidget(type, type.defaultSize) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryFilterChip(
    label: String,
    selected: Boolean,
    tokens: UniversalWidgetThemeTokens,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) tokens.accentColor else tokens.surfaceRecessedColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) tokens.accentColor.contrastOnAccent() else tokens.inkSecondary
        )
    }
}

@Composable
private fun GalleryWidgetRow(
    type: WidgetType,
    addedCount: Int,
    tokens: UniversalWidgetThemeTokens,
    onPreview: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceColor)
            .border(1.dp, tokens.borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onPreview)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(type.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary)
                Text(type.defaultSize.shortLabel, style = MaterialTheme.typography.labelSmall, color = tokens.accentColor)
                if (addedCount > 0) {
                    Text("· $addedCount×", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkTertiary)
                }
            }
            Text(type.description, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
        }
        Spacer(Modifier.size(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tokens.accentColor.copy(alpha = 0.16f))
                .clickable(onClick = onQuickAdd)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "+ Add",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentColor
            )
        }
    }
}
