package com.evorez.executing.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.UniversalWidgetLayoutEngine
import com.evorez.executing.domain.engine.WidgetEditHistory
import com.evorez.executing.domain.model.UniversalWidgetWorkspaceConfig
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.domain.model.WidgetSize
import com.evorez.executing.platform.haptics.LocalExecutingHaptics

val LocalUniversalWidgetData = compositionLocalOf<UniversalWidgetData?> { null }
val LocalUniversalWidgetActions = compositionLocalOf { UniversalWidgetActions() }
val LocalUniversalWidgetSettingsUpdater = compositionLocalOf<(((AppSettings) -> AppSettings) -> Unit)> { {} }

@Composable
fun UniversalWidgetSectionSlot(
    screenScope: WidgetScreenScope,
    sectionTitle: String = "Custom Ui/Widgets",
    modifier: Modifier = Modifier
) {
    val data = LocalUniversalWidgetData.current ?: return
    if (data.settings.appEdition != com.evorez.executing.domain.model.AppEdition.CUSTOM || !data.settings.universalWidgetsEnabled) return
    val actions = LocalUniversalWidgetActions.current
    val onUpdateSettings = LocalUniversalWidgetSettingsUpdater.current
    UniversalWidgetGridHost(
        screenScope = screenScope,
        data = data,
        actions = actions,
        onUpdateSettings = onUpdateSettings,
        sectionTitle = sectionTitle,
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UniversalWidgetGridHost(
    screenScope: WidgetScreenScope,
    data: UniversalWidgetData,
    actions: UniversalWidgetActions,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    sectionTitle: String = "Widgets",
    modifier: Modifier = Modifier
) {
    val settings = data.settings
    if (settings.appEdition != com.evorez.executing.domain.model.AppEdition.CUSTOM || !settings.universalWidgetsEnabled) return
    val haptics = LocalExecutingHaptics.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = if (screenWidthDp >= 600) 4 else 2

    val workspaceConfig = remember(settings.universalWidgetWorkspaceJson) {
        UniversalWidgetLayoutEngine.decodeConfig(settings.universalWidgetWorkspaceJson)
    }

    val committedWidgets = remember(workspaceConfig, settings.appEdition, screenScope) {
        UniversalWidgetLayoutEngine.resolveLayout(workspaceConfig, settings.appEdition, screenScope)
    }

    var isEditMode by rememberSaveable(screenScope.name) { mutableStateOf(false) }
    var showGallery by rememberSaveable(screenScope.name) { mutableStateOf(false) }
    var showCustomizeSheet by rememberSaveable(screenScope.name) { mutableStateOf(false) }
    var focusedWidgetId by rememberSaveable(screenScope.name) { mutableStateOf<String?>(null) }
    var sizePickerWidgetId by rememberSaveable(screenScope.name) { mutableStateOf<String?>(null) }

    var draftConfig by remember(workspaceConfig) { mutableStateOf(workspaceConfig) }
    var draftWidgets by remember(committedWidgets) { mutableStateOf(committedWidgets) }
    var editHistory by remember(committedWidgets) { mutableStateOf(WidgetEditHistory(committedWidgets)) }

    // Synchronize drafts when entering edit mode or when committed external settings change outside edit mode
    LaunchedEffect(committedWidgets, workspaceConfig, isEditMode) {
        if (!isEditMode) {
            draftConfig = workspaceConfig
            draftWidgets = committedWidgets
            editHistory = WidgetEditHistory(committedWidgets)
        }
    }

    val activeWidgets = if (isEditMode) draftWidgets else committedWidgets
    val activeConfig = if (isEditMode) draftConfig else workspaceConfig
    val baseTokens = rememberUniversalWidgetThemeTokens(settings, activeConfig.globalCardCornerRadiusDp)

    val enterEditMode: () -> Unit = {
        if (!isEditMode) {
            haptics.buttonPress()
            draftConfig = workspaceConfig
            draftWidgets = committedWidgets
            editHistory = WidgetEditHistory(committedWidgets)
            isEditMode = true
        }
    }

    val applyDraftStep: (List<WidgetInstance>) -> Unit = { next ->
        val normalized = UniversalWidgetLayoutEngine.normalizeOrder(next)
        editHistory.commitStep(normalized)
        draftWidgets = normalized
    }

    val commitEditMode: () -> Unit = {
        haptics.saveSuccess()
        val finalConfig = UniversalWidgetLayoutEngine.saveLayout(
            config = draftConfig,
            edition = settings.appEdition,
            screen = screenScope,
            items = draftWidgets
        )
        val encoded = UniversalWidgetLayoutEngine.encodeConfig(finalConfig)
        onUpdateSettings { it.copy(universalWidgetWorkspaceJson = encoded) }
        isEditMode = false
        sizePickerWidgetId = null
        focusedWidgetId = null
    }

    val cancelEditMode: () -> Unit = {
        haptics.buttonPress()
        draftConfig = workspaceConfig
        draftWidgets = committedWidgets
        editHistory = WidgetEditHistory(committedWidgets)
        isEditMode = false
        sizePickerWidgetId = null
        focusedWidgetId = null
    }

    // Subtle iOS-like jiggle while in Edit Mode (disabled in Lite Mode & Reduced Motion)
    val jiggleAngle = if (isEditMode && !baseTokens.liteMode && !baseTokens.reducedMotion) {
        val transition = rememberInfiniteTransition(label = "widget_jiggle")
        val angle by transition.animateFloat(
            initialValue = -0.8f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 165),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggle_angle"
        )
        angle
    } else 0f

    val rows = remember(activeWidgets, columns) {
        UniversalWidgetLayoutEngine.packIntoRows(activeWidgets, columns = columns)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(isEditMode) {
                detectTapGestures(onLongPress = { enterEditMode() })
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header / Edit Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = baseTokens.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = baseTokens.inkPrimary
                )
            }

            if (!isEditMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(baseTokens.surfaceRecessedColor)
                            .border(1.dp, baseTokens.borderColor, RoundedCornerShape(50))
                            .clickable {
                                enterEditMode()
                                showGallery = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "+ Add",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = baseTokens.accentColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(baseTokens.surfaceRecessedColor)
                            .border(1.dp, baseTokens.borderColor, RoundedCornerShape(50))
                            .clickable { enterEditMode() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.DashboardCustomize, contentDescription = null, tint = baseTokens.inkSecondary, modifier = Modifier.size(13.dp))
                            Text("Customize", style = MaterialTheme.typography.labelMedium, color = baseTokens.inkSecondary)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(baseTokens.surfaceElevatedColor)
                    .border(1.dp, baseTokens.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToolbarPill("+ Add", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                        showGallery = true
                    }
                    IconButton(
                        onClick = { draftWidgets = editHistory.undo() },
                        enabled = editHistory.canUndo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Undo",
                            tint = if (editHistory.canUndo) baseTokens.inkPrimary else baseTokens.inkTertiary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = { draftWidgets = editHistory.redo() },
                        enabled = editHistory.canRedo,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Redo,
                            contentDescription = "Redo",
                            tint = if (editHistory.canRedo) baseTokens.inkPrimary else baseTokens.inkTertiary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            focusedWidgetId = null
                            showCustomizeSheet = true
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Palette,
                            contentDescription = "Workspace Style",
                            tint = baseTokens.inkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolbarPill("Cancel", baseTokens.surfaceRecessedColor, baseTokens.inkSecondary) {
                        cancelEditMode()
                    }
                    ToolbarPill("Done", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                        commitEditMode()
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(baseTokens.surfaceColor)
                    .border(1.dp, baseTokens.borderColor, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("No widgets on ${screenScope.label}", style = MaterialTheme.typography.titleSmall, color = baseTokens.inkPrimary)
                Text("Add live progress, habit, calendar, or tracker widgets.", style = MaterialTheme.typography.bodySmall, color = baseTokens.inkSecondary)
                ToolbarPill("+ Add Widget", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                    if (!isEditMode) enterEditMode()
                    showGallery = true
                }
            }
        } else {
            val density = LocalDensity.current
            var draggingId by remember { mutableStateOf<String?>(null) }
            var dragOffsetX by remember { mutableFloatStateOf(0f) }
            var dragOffsetY by remember { mutableFloatStateOf(0f) }

            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.items.forEach { widget ->
                        val weight = widget.size.widthUnits.coerceIn(1, columns).toFloat()
                        val widgetTokens = rememberUniversalWidgetThemeTokens(
                            settings = settings,
                            globalCornerRadiusOverrideDp = activeConfig.globalCardCornerRadiusDp,
                            overrides = widget.overrides
                        )
                        val isDraggingThis = draggingId == widget.id
                        val widgetIdx = activeWidgets.indexOfFirst { it.id == widget.id }

                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .zIndex(if (isDraggingThis) 10f else 0f)
                                .graphicsLayer {
                                    if (isDraggingThis) {
                                        translationX = dragOffsetX
                                        translationY = dragOffsetY
                                        scaleX = 1.03f
                                        scaleY = 1.03f
                                    } else if (isEditMode && jiggleAngle != 0f) {
                                        rotationZ = if (widgetIdx % 2 == 0) jiggleAngle else -jiggleAngle
                                    }
                                }
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { enterEditMode() }
                                )
                        ) {
                            UniversalWidgetCard(
                                instance = widget,
                                data = data,
                                actions = actions,
                                tokens = widgetTokens,
                                isEditMode = isEditMode,
                                onToggleExpanded = {
                                    val updated = UniversalWidgetLayoutEngine.toggleExpanded(committedWidgets, widget.id)
                                    val nextCfg = UniversalWidgetLayoutEngine.saveLayout(
                                        config = workspaceConfig,
                                        edition = settings.appEdition,
                                        screen = screenScope,
                                        items = updated
                                    )
                                    onUpdateSettings {
                                        it.copy(universalWidgetWorkspaceJson = UniversalWidgetLayoutEngine.encodeConfig(nextCfg))
                                    }
                                }
                            )

                            // Tap-blocker & drag/edit overlay while in Edit Mode
                            if (isEditMode) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(widgetTokens.cornerRadius))
                                        .border(
                                            width = if (isDraggingThis) 2.dp else 1.5.dp,
                                            color = if (isDraggingThis) widgetTokens.accentColor else widgetTokens.accentColor.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(widgetTokens.cornerRadius)
                                        )
                                        .pointerInput(widget.id, activeWidgets.size) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    haptics.buttonPress()
                                                    draggingId = widget.id
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetX += dragAmount.x
                                                    dragOffsetY += dragAmount.y
                                                    val thresholdPx = with(density) { 78.dp.toPx() }
                                                    if (dragOffsetY > thresholdPx) {
                                                        val next = UniversalWidgetLayoutEngine.moveDown(draftWidgets, widget.id)
                                                        if (next != draftWidgets) {
                                                            applyDraftStep(next)
                                                            dragOffsetY -= thresholdPx
                                                        }
                                                    } else if (dragOffsetY < -thresholdPx) {
                                                        val next = UniversalWidgetLayoutEngine.moveUp(draftWidgets, widget.id)
                                                        if (next != draftWidgets) {
                                                            applyDraftStep(next)
                                                            dragOffsetY += thresholdPx
                                                        }
                                                    } else if (dragOffsetX > thresholdPx) {
                                                        val next = UniversalWidgetLayoutEngine.moveDown(draftWidgets, widget.id)
                                                        if (next != draftWidgets) {
                                                            applyDraftStep(next)
                                                            dragOffsetX -= thresholdPx
                                                        }
                                                    } else if (dragOffsetX < -thresholdPx) {
                                                        val next = UniversalWidgetLayoutEngine.moveUp(draftWidgets, widget.id)
                                                        if (next != draftWidgets) {
                                                            applyDraftStep(next)
                                                            dragOffsetX += thresholdPx
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingId = null
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    draggingId = null
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                }
                                            )
                                        }
                                ) {
                                    // Top-left remove button
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48))
                                            .clickable {
                                                haptics.buttonPress()
                                                applyDraftStep(UniversalWidgetLayoutEngine.removeWidget(draftWidgets, widget.id))
                                            }
                                            .semantics { contentDescription = "Remove ${widget.type.title}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }

                                    // Top-right accessible controls: Move Up, Move Down, Drag indicator, Style
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(widgetTokens.surfaceElevatedColor.copy(alpha = 0.94f))
                                            .border(1.dp, widgetTokens.borderColor, RoundedCornerShape(50))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.ArrowUpward,
                                            contentDescription = "Move Up",
                                            tint = if (widgetIdx > 0) widgetTokens.inkPrimary else widgetTokens.inkTertiary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable(enabled = widgetIdx > 0) {
                                                    applyDraftStep(UniversalWidgetLayoutEngine.moveUp(draftWidgets, widget.id))
                                                }
                                        )
                                        Icon(
                                            Icons.Outlined.ArrowDownward,
                                            contentDescription = "Move Down",
                                            tint = if (widgetIdx in 0 until activeWidgets.lastIndex) widgetTokens.inkPrimary else widgetTokens.inkTertiary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable(enabled = widgetIdx in 0 until activeWidgets.lastIndex) {
                                                    applyDraftStep(UniversalWidgetLayoutEngine.moveDown(draftWidgets, widget.id))
                                                }
                                        )
                                        Icon(
                                            Icons.Outlined.Palette,
                                            contentDescription = "Style ${widget.type.title}",
                                            tint = widgetTokens.accentColor,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable {
                                                    focusedWidgetId = widget.id
                                                    showCustomizeSheet = true
                                                }
                                        )
                                        Icon(
                                            Icons.Outlined.DragIndicator,
                                            contentDescription = "Drag to reorder",
                                            tint = widgetTokens.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Bottom-right direct resize handle (drag or tap for inline size picker)
                                    var resizeDragX by remember(widget.id) { mutableFloatStateOf(0f) }
                                    var resizeDragY by remember(widget.id) { mutableFloatStateOf(0f) }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(widgetTokens.surfaceElevatedColor.copy(alpha = 0.94f))
                                            .border(1.dp, widgetTokens.accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .pointerInput(widget.id, widget.size) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        resizeDragX = 0f
                                                        resizeDragY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        resizeDragX += dragAmount.x
                                                        resizeDragY += dragAmount.y
                                                    },
                                                    onDragEnd = {
                                                        val wantW = if (resizeDragX > 36f) 2 else if (resizeDragX < -36f) 1 else widget.size.widthUnits
                                                        val wantH = when {
                                                            resizeDragY > 110f -> 4
                                                            resizeDragY > 55f -> 3
                                                            resizeDragY > 24f -> (widget.size.heightUnits + 1).coerceAtMost(4)
                                                            resizeDragY < -24f -> (widget.size.heightUnits - 1).coerceAtLeast(1)
                                                            else -> widget.size.heightUnits
                                                        }
                                                        val closest = widget.type.supportedSizes.minByOrNull { s ->
                                                            kotlin.math.abs(s.widthUnits - wantW) * 10 + kotlin.math.abs(s.heightUnits - wantH)
                                                        } ?: widget.size
                                                        if (closest != widget.size) {
                                                            haptics.buttonPress()
                                                            applyDraftStep(UniversalWidgetLayoutEngine.resizeWidget(draftWidgets, widget.id, closest))
                                                        }
                                                    }
                                                )
                                            }
                                            .clickable {
                                                sizePickerWidgetId = if (sizePickerWidgetId == widget.id) null else widget.id
                                            }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Outlined.AspectRatio, contentDescription = "Resize", tint = widgetTokens.accentColor, modifier = Modifier.size(12.dp))
                                            Text(widget.size.shortLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = widgetTokens.inkPrimary)
                                        }
                                    }

                                    // Inline size picker pills when resize handle tapped
                                    if (sizePickerWidgetId == widget.id) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(widgetTokens.surfaceElevatedColor)
                                                .border(1.dp, widgetTokens.accentColor, RoundedCornerShape(10.dp))
                                                .horizontalScroll(rememberScrollState())
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            widget.type.supportedSizes.forEach { sz ->
                                                val sel = sz == widget.size
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (sel) widgetTokens.accentColor else widgetTokens.surfaceRecessedColor)
                                                        .clickable {
                                                            haptics.buttonPress()
                                                            applyDraftStep(UniversalWidgetLayoutEngine.resizeWidget(draftWidgets, widget.id, sz))
                                                            sizePickerWidgetId = null
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = sz.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (sel) widgetTokens.accentColor.contrastOnAccent() else widgetTokens.inkPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Trailing filler if a single 1x1 widget sits in a row alone
                    val rowWidth = row.items.sumOf { it.size.widthUnits.coerceIn(1, columns) }
                    if (rowWidth < columns) {
                        Spacer(modifier = Modifier.weight((columns - rowWidth).toFloat()))
                    }
                }
            }
        }
    }

    UniversalWidgetGallerySheet(
        visible = showGallery,
        settings = settings,
        screenScope = screenScope,
        currentWidgets = activeWidgets,
        recentlyUsedTypes = activeConfig.recentlyUsedTypes,
        globalCornerRadiusOverrideDp = activeConfig.globalCardCornerRadiusDp,
        onAddWidget = { type, size ->
            haptics.buttonPress()
            val next = UniversalWidgetLayoutEngine.addWidget(draftWidgets, type, size)
            applyDraftStep(next)
            draftConfig = UniversalWidgetLayoutEngine.saveLayout(
                config = draftConfig,
                edition = settings.appEdition,
                screen = screenScope,
                items = next,
                addedType = type
            )
            showGallery = false
        },
        onDismiss = { showGallery = false }
    )

    val focusedWidget = activeWidgets.firstOrNull { it.id == focusedWidgetId }
    UniversalWidgetCustomizationSheet(
        visible = showCustomizeSheet,
        settings = settings,
        screenScope = screenScope,
        workspaceConfig = draftConfig,
        focusedWidget = focusedWidget,
        trackers = data.trackers,
        onUpdateFocusedWidget = { updated ->
            applyDraftStep(draftWidgets.map { if (it.id == updated.id) updated else it })
        },
        onUpdateWorkspaceConfig = { updatedCfg ->
            draftConfig = updatedCfg
            draftWidgets = UniversalWidgetLayoutEngine.resolveLayout(updatedCfg, settings.appEdition, screenScope)
            editHistory.commitStep(draftWidgets)
        },
        onCopyFromEdition = { fromEdition ->
            val copied = UniversalWidgetLayoutEngine.copyThemeLayout(draftConfig, fromEdition, settings.appEdition, screenScope)
            draftConfig = copied
            val resolved = UniversalWidgetLayoutEngine.resolveLayout(copied, settings.appEdition, screenScope)
            applyDraftStep(resolved)
        },
        onResetCurrentScreen = {
            val defaults = UniversalWidgetLayoutEngine.defaultLayoutFor(settings.appEdition, screenScope)
            applyDraftStep(defaults)
        },
        onRestoreAllDefaults = {
            draftConfig = UniversalWidgetWorkspaceConfig()
            val defaults = UniversalWidgetLayoutEngine.defaultLayoutFor(settings.appEdition, screenScope)
            applyDraftStep(defaults)
        },
        onDismiss = { showCustomizeSheet = false }
    )
}

@Composable
private fun ToolbarPill(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}
