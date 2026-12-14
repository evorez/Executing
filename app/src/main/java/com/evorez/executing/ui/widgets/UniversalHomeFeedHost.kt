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
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.evorez.executing.domain.engine.HomeFeedEditHistory
import com.evorez.executing.domain.engine.HomeFeedRenderBlock
import com.evorez.executing.domain.engine.UniversalWidgetLayoutEngine
import com.evorez.executing.domain.model.UniversalWidgetWorkspaceConfig
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import kotlinx.coroutines.delay

data class HomeNativeSection(
    val id: String,
    val label: String,
    val content: @Composable () -> Unit
)

/**
 * Unified Home Feed Host shared across all 5 editions (Classic, Vertex, Obsidian, Neon, Lumina).
 *
 * - Default layout: all native Home sections stay on top in their native order, and widgets sit at the bottom.
 * - Edit Mode: individual widgets AND native sections can be dragged & dropped (or nudged ↑/↓ one-by-one)
 *   to ANY position on the Home tab — including moving individual widgets to the very top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UniversalHomeFeedLazyColumn(
    nativeSections: List<HomeNativeSection>,
    contentPadding: PaddingValues,
    verticalSpacing: Dp = 12.dp,
    sectionTitle: String = "Custom Ui/Widgets",
    modifier: Modifier = Modifier
) {
    val data = LocalUniversalWidgetData.current
    val actions = LocalUniversalWidgetActions.current
    val onUpdateSettings = LocalUniversalWidgetSettingsUpdater.current

    if (data == null || data.settings.appEdition != com.evorez.executing.domain.model.AppEdition.CUSTOM || !data.settings.universalWidgetsEnabled) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            nativeSections.forEach { sec ->
                item(key = sec.id) { sec.content() }
            }
        }
        return
    }

    val settings = data.settings
    val haptics = LocalExecutingHaptics.current
    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = if (screenWidthDp >= 600) 4 else 2

    val sectionIds = remember(nativeSections) { nativeSections.map { it.id } }
    val sectionMap = remember(nativeSections) { nativeSections.associateBy { it.id } }

    val workspaceConfig = remember(settings.universalWidgetWorkspaceJson) {
        UniversalWidgetLayoutEngine.decodeConfig(settings.universalWidgetWorkspaceJson)
    }
    val committedWidgets = remember(workspaceConfig, settings.appEdition) {
        UniversalWidgetLayoutEngine.resolveLayout(workspaceConfig, settings.appEdition, WidgetScreenScope.HOME)
    }
    val committedFeedOrder = remember(workspaceConfig, settings.appEdition, sectionIds, committedWidgets) {
        UniversalWidgetLayoutEngine.resolveHomeFeedOrder(workspaceConfig, settings.appEdition, sectionIds, committedWidgets)
    }

    var isEditMode by rememberSaveable("home_feed_edit_mode") { mutableStateOf(false) }
    var showGallery by rememberSaveable("home_feed_gallery") { mutableStateOf(false) }
    var showCustomizeSheet by rememberSaveable("home_feed_customize") { mutableStateOf(false) }
    var focusedWidgetId by rememberSaveable("home_feed_focused") { mutableStateOf<String?>(null) }
    var sizePickerWidgetId by rememberSaveable("home_feed_size_picker") { mutableStateOf<String?>(null) }

    var draftConfig by remember(workspaceConfig) { mutableStateOf(workspaceConfig) }
    var draftWidgets by remember(committedWidgets) { mutableStateOf(committedWidgets) }
    var draftFeedOrder by remember(committedFeedOrder) { mutableStateOf(committedFeedOrder) }
    var editHistory by remember(committedWidgets, committedFeedOrder) {
        mutableStateOf(HomeFeedEditHistory(committedWidgets, committedFeedOrder))
    }

    LaunchedEffect(committedWidgets, committedFeedOrder, workspaceConfig, isEditMode) {
        if (!isEditMode) {
            draftConfig = workspaceConfig
            draftWidgets = committedWidgets
            draftFeedOrder = committedFeedOrder
            editHistory = HomeFeedEditHistory(committedWidgets, committedFeedOrder)
        }
    }

    val activeWidgets = if (isEditMode) draftWidgets else committedWidgets
    val activeFeedOrder = if (isEditMode) draftFeedOrder else committedFeedOrder
    val activeConfig = if (isEditMode) draftConfig else workspaceConfig
    val baseTokens = rememberUniversalWidgetThemeTokens(settings, activeConfig.globalCardCornerRadiusDp)

    val feedBlocks = remember(activeFeedOrder, activeWidgets, columns) {
        UniversalWidgetLayoutEngine.buildHomeFeedBlocks(activeFeedOrder, activeWidgets, columns)
    }

    val trailingWidgetsHeaderIndex = remember(feedBlocks) {
        val lastNativeIdx = feedBlocks.indexOfLast { it is HomeFeedRenderBlock.NativeSection }
        if (lastNativeIdx + 1 in feedBlocks.indices && feedBlocks[lastNativeIdx + 1] is HomeFeedRenderBlock.WidgetRowBlock) {
            lastNativeIdx + 1
        } else {
            -1
        }
    }

    val enterEditMode: () -> Unit = {
        if (!isEditMode) {
            haptics.buttonPress()
            draftConfig = workspaceConfig
            draftWidgets = committedWidgets
            draftFeedOrder = committedFeedOrder
            editHistory = HomeFeedEditHistory(committedWidgets, committedFeedOrder)
            isEditMode = true
        }
    }

    val applyDraftStep: (List<WidgetInstance>, List<String>) -> Unit = { nextWidgets, nextFeedOrder ->
        val normalized = UniversalWidgetLayoutEngine.normalizeOrder(nextWidgets)
        val validIds = normalized.map { UniversalWidgetLayoutEngine.widgetToken(it.id) }.toSet()
        val validSecs = sectionIds.map { UniversalWidgetLayoutEngine.sectionToken(it) }.toSet()
        val cleanedOrder = nextFeedOrder.filter { it in validIds || it in validSecs }.distinct()
        editHistory.commitStep(normalized, cleanedOrder)
        draftWidgets = normalized
        draftFeedOrder = cleanedOrder
    }

    val commitEditMode: () -> Unit = {
        haptics.saveSuccess()
        val finalConfig = UniversalWidgetLayoutEngine.saveHomeFeedLayout(
            config = draftConfig,
            edition = settings.appEdition,
            items = draftWidgets,
            feedOrder = draftFeedOrder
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
        draftFeedOrder = committedFeedOrder
        editHistory = HomeFeedEditHistory(committedWidgets, committedFeedOrder)
        isEditMode = false
        sizePickerWidgetId = null
        focusedWidgetId = null
    }

    val jiggleAngle = if (isEditMode && !baseTokens.liteMode && !baseTokens.reducedMotion) {
        val transition = rememberInfiniteTransition(label = "home_widget_jiggle")
        val angle by transition.animateFloat(
            initialValue = -0.65f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 170),
                repeatMode = RepeatMode.Reverse
            ),
            label = "home_jiggle_angle"
        )
        angle
    } else 0f

    val lazyListState = rememberLazyListState()
    var draggingToken by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var listTopInWindowPx by remember { mutableFloatStateOf(0f) }
    var listHeightPx by remember { mutableIntStateOf(0) }
    var lastPointerWindowY by remember { mutableFloatStateOf(-1f) }

    val latestDraftWidgets by rememberUpdatedState(draftWidgets)
    val latestDraftFeedOrder by rememberUpdatedState(draftFeedOrder)
    val latestFeedBlocks by rememberUpdatedState(feedBlocks)
    val spacingPx = with(density) { verticalSpacing.toPx() }
    val autoScrollEdgePx = with(density) { 78.dp.toPx() }
    val horizontalSwapPx = with(density) { 72.dp.toPx() }

    fun tryReorderDraggedToken(token: String) {
        val blocks = latestFeedBlocks
        val currentBlockIdx = blocks.indexOfFirst { block ->
            when (block) {
                is HomeFeedRenderBlock.NativeSection -> block.token == token
                is HomeFeedRenderBlock.WidgetRowBlock -> block.widgets.any { UniversalWidgetLayoutEngine.widgetToken(it.id) == token }
            }
        }
        if (currentBlockIdx < 0) return

        val visible = lazyListState.layoutInfo.visibleItemsInfo
        val currentKey = blocks[currentBlockIdx].blockKey
        val currentInfo = visible.firstOrNull { it.key == currentKey } ?: return
        val draggedCenterY = currentInfo.offset + (currentInfo.size / 2f) + dragOffsetY

        if (currentBlockIdx > 0) {
            val prevIdx = currentBlockIdx - 1
            val prevInfo = visible.firstOrNull { it.key == blocks[prevIdx].blockKey }
            if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size * 0.58f) {
                val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                    feedOrder = latestDraftFeedOrder,
                    widgets = latestDraftWidgets,
                    token = token,
                    targetBlockIndex = prevIdx,
                    columns = columns
                )
                if (nextOrder != latestDraftFeedOrder) {
                    haptics.segmentSwitch()
                    val orderedWidgets = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                    applyDraftStep(orderedWidgets, nextOrder)
                    dragOffsetY += (prevInfo.size + spacingPx)
                    return
                }
            }
        }

        if (currentBlockIdx < blocks.lastIndex) {
            val nextIdx = currentBlockIdx + 1
            val nextInfo = visible.firstOrNull { it.key == blocks[nextIdx].blockKey }
            if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size * 0.42f) {
                val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                    feedOrder = latestDraftFeedOrder,
                    widgets = latestDraftWidgets,
                    token = token,
                    targetBlockIndex = nextIdx,
                    columns = columns
                )
                if (nextOrder != latestDraftFeedOrder) {
                    haptics.segmentSwitch()
                    val orderedWidgets = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                    applyDraftStep(orderedWidgets, nextOrder)
                    dragOffsetY -= (nextInfo.size + spacingPx)
                    return
                }
            }
        }
    }

    // Smooth auto-scroll while dragging near top or bottom of Home feed
    LaunchedEffect(draggingToken) {
        val activeToken = draggingToken ?: return@LaunchedEffect
        while (draggingToken == activeToken) {
            val localY = lastPointerWindowY - listTopInWindowPx
            if (lastPointerWindowY >= 0f && listHeightPx > 0) {
                val scrollDelta = when {
                    localY < autoScrollEdgePx -> -16f * ((autoScrollEdgePx - localY) / autoScrollEdgePx).coerceIn(0.25f, 1.5f)
                    localY > listHeightPx - autoScrollEdgePx -> 16f * ((localY - (listHeightPx - autoScrollEdgePx)) / autoScrollEdgePx).coerceIn(0.25f, 1.5f)
                    else -> 0f
                }
                if (scrollDelta != 0f) {
                    val consumed = lazyListState.scrollBy(scrollDelta)
                    if (consumed != 0f) {
                        tryReorderDraggedToken(activeToken)
                    }
                }
            }
            delay(16L)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = isEditMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(baseTokens.surfaceElevatedColor)
                    .border(1.dp, baseTokens.accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HomeFeedToolbarPill("+ Add", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                            showGallery = true
                        }
                        IconButton(
                            onClick = {
                                val prev = editHistory.undo()
                                draftWidgets = prev.widgets
                                draftFeedOrder = prev.feedOrder
                            },
                            enabled = editHistory.canUndo,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Undo",
                                tint = if (editHistory.canUndo) baseTokens.inkPrimary else baseTokens.inkTertiary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = editHistory.redo()
                                draftWidgets = next.widgets
                                draftFeedOrder = next.feedOrder
                            },
                            enabled = editHistory.canRedo,
                            modifier = Modifier.size(30.dp)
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
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Palette,
                                contentDescription = "Workspace Style",
                                tint = baseTokens.inkPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.buttonPress()
                                val defaultOrder = UniversalWidgetLayoutEngine.defaultHomeFeedOrder(sectionIds, draftWidgets)
                                applyDraftStep(draftWidgets, defaultOrder)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Outlined.RestartAlt,
                                contentDescription = "Reset Home order",
                                tint = baseTokens.inkSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HomeFeedToolbarPill("Cancel", baseTokens.surfaceRecessedColor, baseTokens.inkSecondary) {
                            cancelEditMode()
                        }
                        HomeFeedToolbarPill("Done", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                            commitEditMode()
                        }
                    }
                }
                Text(
                    text = "Drag any widget or section anywhere · Use ↑↓ to move one by one",
                    style = MaterialTheme.typography.labelSmall,
                    color = baseTokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { listHeightPx = it.height }
                .onGloballyPositioned { coords ->
                    listTopInWindowPx = coords.positionInWindow().y
                },
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            itemsIndexed(
                items = feedBlocks,
                key = { _, block -> block.blockKey }
            ) { blockIdx, block ->
                val isDraggingBlock = when (block) {
                    is HomeFeedRenderBlock.NativeSection -> draggingToken == block.token
                    is HomeFeedRenderBlock.WidgetRowBlock -> block.widgets.any { UniversalWidgetLayoutEngine.widgetToken(it.id) == draggingToken }
                }
                val itemPlacementMod = if (isDraggingBlock) Modifier else Modifier.animateItem()

                when (block) {
                    is HomeFeedRenderBlock.NativeSection -> {
                        val sec = sectionMap[block.sectionId]
                        if (sec != null) {
                            val secToken = block.token
                            val isDraggingThis = draggingToken == secToken
                            var itemTopWindowY by remember { mutableFloatStateOf(0f) }

                            Box(
                                modifier = itemPlacementMod
                                    .fillMaxWidth()
                                    .zIndex(if (isDraggingThis) 12f else 0f)
                                    .onGloballyPositioned { itemTopWindowY = it.positionInWindow().y }
                                    .graphicsLayer {
                                        if (isDraggingThis) {
                                            translationY = dragOffsetY
                                            scaleX = 1.015f
                                            scaleY = 1.015f
                                        }
                                    }
                            ) {
                                sec.content()

                                if (isEditMode) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = if (isDraggingThis) 2.dp else 1.2.dp,
                                                color = if (isDraggingThis) baseTokens.accentColor else baseTokens.accentColor.copy(alpha = 0.38f),
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(baseTokens.surfaceElevatedColor.copy(alpha = 0.94f))
                                                .border(1.dp, baseTokens.borderColor, RoundedCornerShape(50))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = sec.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = baseTokens.inkSecondary,
                                                maxLines = 1
                                            )
                                            Icon(
                                                Icons.Outlined.ArrowUpward,
                                                contentDescription = "Move ${sec.label} Up",
                                                tint = if (blockIdx > 0) baseTokens.inkPrimary else baseTokens.inkTertiary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable(enabled = blockIdx > 0) {
                                                        val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                                                            latestDraftFeedOrder, latestDraftWidgets, secToken, blockIdx - 1, columns
                                                        )
                                                        val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                                                        applyDraftStep(orderedW, nextOrder)
                                                    }
                                            )
                                            Icon(
                                                Icons.Outlined.ArrowDownward,
                                                contentDescription = "Move ${sec.label} Down",
                                                tint = if (blockIdx < feedBlocks.lastIndex) baseTokens.inkPrimary else baseTokens.inkTertiary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable(enabled = blockIdx < feedBlocks.lastIndex) {
                                                        val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                                                            latestDraftFeedOrder, latestDraftWidgets, secToken, blockIdx + 1, columns
                                                        )
                                                        val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                                                        applyDraftStep(orderedW, nextOrder)
                                                    }
                                            )
                                            Icon(
                                                Icons.Outlined.DragIndicator,
                                                contentDescription = "Drag ${sec.label}",
                                                tint = baseTokens.accentColor,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .pointerInput(secToken) {
                                                        detectDragGestures(
                                                            onDragStart = { startOffset ->
                                                                haptics.buttonPress()
                                                                draggingToken = secToken
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = itemTopWindowY + startOffset.y
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                lastPointerWindowY = itemTopWindowY + change.position.y
                                                                tryReorderDraggedToken(secToken)
                                                            },
                                                            onDragEnd = {
                                                                draggingToken = null
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = -1f
                                                            },
                                                            onDragCancel = {
                                                                draggingToken = null
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = -1f
                                                            }
                                                        )
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is HomeFeedRenderBlock.WidgetRowBlock -> {
                        Column(
                            modifier = itemPlacementMod
                                .fillMaxWidth()
                                .zIndex(if (isDraggingBlock) 12f else 0f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isEditMode && blockIdx == trailingWidgetsHeaderIndex) {
                                HomeWidgetsSectionHeader(
                                    sectionTitle = sectionTitle,
                                    accentColor = baseTokens.accentColor,
                                    inkPrimary = baseTokens.inkPrimary,
                                    inkSecondary = baseTokens.inkSecondary,
                                    surfaceRecessed = baseTokens.surfaceRecessedColor,
                                    borderColor = baseTokens.borderColor,
                                    onAddClick = {
                                        enterEditMode()
                                        showGallery = true
                                    },
                                    onCustomizeClick = enterEditMode
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                block.widgets.forEach { widget ->
                                    val wToken = UniversalWidgetLayoutEngine.widgetToken(widget.id)
                                    val weight = widget.size.widthUnits.coerceIn(1, columns).toFloat()
                                    val widgetTokens = rememberUniversalWidgetThemeTokens(
                                        settings = settings,
                                        globalCornerRadiusOverrideDp = activeConfig.globalCardCornerRadiusDp,
                                        overrides = widget.overrides
                                    )
                                    val isDraggingThis = draggingToken == wToken
                                    val widgetIdx = activeWidgets.indexOfFirst { it.id == widget.id }
                                    var widgetTopWindowY by remember { mutableFloatStateOf(0f) }

                                    Box(
                                        modifier = Modifier
                                            .weight(weight)
                                            .zIndex(if (isDraggingThis) 14f else 0f)
                                            .onGloballyPositioned { widgetTopWindowY = it.positionInWindow().y }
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
                                                val nextCfg = UniversalWidgetLayoutEngine.saveHomeFeedLayout(
                                                    config = workspaceConfig,
                                                    edition = settings.appEdition,
                                                    items = updated,
                                                    feedOrder = committedFeedOrder
                                                )
                                                onUpdateSettings {
                                                    it.copy(universalWidgetWorkspaceJson = UniversalWidgetLayoutEngine.encodeConfig(nextCfg))
                                                }
                                            }
                                        )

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
                                                    .pointerInput(wToken) {
                                                        detectDragGestures(
                                                            onDragStart = { startOffset ->
                                                                haptics.buttonPress()
                                                                draggingToken = wToken
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = widgetTopWindowY + startOffset.y
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetX += dragAmount.x
                                                                dragOffsetY += dragAmount.y
                                                                lastPointerWindowY = widgetTopWindowY + change.position.y

                                                                if (dragOffsetX > horizontalSwapPx) {
                                                                    val swapped = UniversalWidgetLayoutEngine.swapWidgetWithinRow(
                                                                        latestDraftFeedOrder, widget.id, moveRight = true
                                                                    )
                                                                    if (swapped != latestDraftFeedOrder) {
                                                                        haptics.segmentSwitch()
                                                                        val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(swapped, latestDraftWidgets)
                                                                        applyDraftStep(orderedW, swapped)
                                                                        dragOffsetX = 0f
                                                                    }
                                                                } else if (dragOffsetX < -horizontalSwapPx) {
                                                                    val swapped = UniversalWidgetLayoutEngine.swapWidgetWithinRow(
                                                                        latestDraftFeedOrder, widget.id, moveRight = false
                                                                    )
                                                                    if (swapped != latestDraftFeedOrder) {
                                                                        haptics.segmentSwitch()
                                                                        val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(swapped, latestDraftWidgets)
                                                                        applyDraftStep(orderedW, swapped)
                                                                        dragOffsetX = 0f
                                                                    }
                                                                }

                                                                tryReorderDraggedToken(wToken)
                                                            },
                                                            onDragEnd = {
                                                                draggingToken = null
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = -1f
                                                            },
                                                            onDragCancel = {
                                                                draggingToken = null
                                                                dragOffsetX = 0f
                                                                dragOffsetY = 0f
                                                                lastPointerWindowY = -1f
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
                                                            val (nextFeed, nextWidgets) = UniversalWidgetLayoutEngine.removeWidgetFromFeed(
                                                                latestDraftFeedOrder,
                                                                latestDraftWidgets,
                                                                widget.id
                                                            )
                                                            applyDraftStep(nextWidgets, nextFeed)
                                                        }
                                                        .semantics { contentDescription = "Remove ${widget.type.title}" },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                }

                                                // Top-right Move Up / Move Down / Style / Drag handle
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(widgetTokens.surfaceElevatedColor.copy(alpha = 0.94f))
                                                        .border(1.dp, widgetTokens.borderColor, RoundedCornerShape(50))
                                                        .padding(horizontal = 5.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.ArrowUpward,
                                                        contentDescription = "Move Up",
                                                        tint = if (blockIdx > 0) widgetTokens.inkPrimary else widgetTokens.inkTertiary,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clickable(enabled = blockIdx > 0) {
                                                                haptics.buttonPress()
                                                                val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                                                                    latestDraftFeedOrder, latestDraftWidgets, wToken, blockIdx - 1, columns
                                                                )
                                                                val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                                                                applyDraftStep(orderedW, nextOrder)
                                                            }
                                                    )
                                                    Icon(
                                                        Icons.Outlined.ArrowDownward,
                                                        contentDescription = "Move Down",
                                                        tint = if (blockIdx < feedBlocks.lastIndex) widgetTokens.inkPrimary else widgetTokens.inkTertiary,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clickable(enabled = blockIdx < feedBlocks.lastIndex) {
                                                                haptics.buttonPress()
                                                                val nextOrder = UniversalWidgetLayoutEngine.moveFeedTokenToBlockIndex(
                                                                    latestDraftFeedOrder, latestDraftWidgets, wToken, blockIdx + 1, columns
                                                                )
                                                                val orderedW = UniversalWidgetLayoutEngine.extractWidgetOrderFromFeed(nextOrder, latestDraftWidgets)
                                                                applyDraftStep(orderedW, nextOrder)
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

                                                // Bottom-right resize handle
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
                                                                        val resized = UniversalWidgetLayoutEngine.resizeWidget(latestDraftWidgets, widget.id, closest)
                                                                        applyDraftStep(resized, latestDraftFeedOrder)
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
                                                                        val resized = UniversalWidgetLayoutEngine.resizeWidget(latestDraftWidgets, widget.id, sz)
                                                                        applyDraftStep(resized, latestDraftFeedOrder)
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

                                val rowWidth = block.widgets.sumOf { it.size.widthUnits.coerceIn(1, columns) }
                                if (rowWidth < columns) {
                                    Spacer(modifier = Modifier.weight((columns - rowWidth).toFloat()))
                                }
                            }
                        }
                    }
                }
            }

            // Always show a clean Add / Customize entry point when no trailing bottom header was already rendered
            if (!isEditMode && trailingWidgetsHeaderIndex < 0) {
                item(key = "__home_widgets_controls__") {
                    if (activeWidgets.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(baseTokens.surfaceColor)
                                .border(1.dp, baseTokens.borderColor, RoundedCornerShape(16.dp))
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No widgets on Home", style = MaterialTheme.typography.titleSmall, color = baseTokens.inkPrimary)
                            Text("Add live progress, habit, calendar, or tracker widgets.", style = MaterialTheme.typography.bodySmall, color = baseTokens.inkSecondary)
                            HomeFeedToolbarPill("+ Add Widget", baseTokens.accentColor, baseTokens.accentColor.contrastOnAccent()) {
                                enterEditMode()
                                showGallery = true
                            }
                        }
                    } else {
                        HomeWidgetsSectionHeader(
                            sectionTitle = sectionTitle,
                            accentColor = baseTokens.accentColor,
                            inkPrimary = baseTokens.inkPrimary,
                            inkSecondary = baseTokens.inkSecondary,
                            surfaceRecessed = baseTokens.surfaceRecessedColor,
                            borderColor = baseTokens.borderColor,
                            onAddClick = {
                                enterEditMode()
                                showGallery = true
                            },
                            onCustomizeClick = enterEditMode
                        )
                    }
                }
            }
        }
    }

    UniversalWidgetGallerySheet(
        visible = showGallery,
        settings = settings,
        screenScope = WidgetScreenScope.HOME,
        currentWidgets = activeWidgets,
        recentlyUsedTypes = activeConfig.recentlyUsedTypes,
        globalCornerRadiusOverrideDp = activeConfig.globalCardCornerRadiusDp,
        onAddWidget = { type, size ->
            haptics.buttonPress()
            val (nextFeed, nextWidgets) = UniversalWidgetLayoutEngine.addWidgetToFeed(
                draftFeedOrder,
                draftWidgets,
                type,
                size
            )
            applyDraftStep(nextWidgets, nextFeed)
            draftConfig = UniversalWidgetLayoutEngine.saveHomeFeedLayout(
                config = draftConfig,
                edition = settings.appEdition,
                items = nextWidgets,
                feedOrder = nextFeed,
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
        screenScope = WidgetScreenScope.HOME,
        workspaceConfig = draftConfig,
        focusedWidget = focusedWidget,
        trackers = data.trackers,
        onUpdateFocusedWidget = { updated ->
            val nextWidgets = draftWidgets.map { if (it.id == updated.id) updated else it }
            applyDraftStep(nextWidgets, draftFeedOrder)
        },
        onUpdateWorkspaceConfig = { updatedCfg ->
            draftConfig = updatedCfg
            val resolvedWidgets = UniversalWidgetLayoutEngine.resolveLayout(updatedCfg, settings.appEdition, WidgetScreenScope.HOME)
            val resolvedFeed = UniversalWidgetLayoutEngine.resolveHomeFeedOrder(updatedCfg, settings.appEdition, sectionIds, resolvedWidgets)
            applyDraftStep(resolvedWidgets, resolvedFeed)
        },
        onCopyFromEdition = { fromEdition ->
            val copied = UniversalWidgetLayoutEngine.copyThemeLayout(draftConfig, fromEdition, settings.appEdition, WidgetScreenScope.HOME)
            draftConfig = copied
            val resolvedWidgets = UniversalWidgetLayoutEngine.resolveLayout(copied, settings.appEdition, WidgetScreenScope.HOME)
            val resolvedFeed = UniversalWidgetLayoutEngine.resolveHomeFeedOrder(copied, settings.appEdition, sectionIds, resolvedWidgets)
            applyDraftStep(resolvedWidgets, resolvedFeed)
        },
        onResetCurrentScreen = {
            val defaults = UniversalWidgetLayoutEngine.defaultLayoutFor(settings.appEdition, WidgetScreenScope.HOME)
            val defaultFeed = UniversalWidgetLayoutEngine.defaultHomeFeedOrder(sectionIds, defaults)
            applyDraftStep(defaults, defaultFeed)
        },
        onRestoreAllDefaults = {
            draftConfig = UniversalWidgetWorkspaceConfig()
            val defaults = UniversalWidgetLayoutEngine.defaultLayoutFor(settings.appEdition, WidgetScreenScope.HOME)
            val defaultFeed = UniversalWidgetLayoutEngine.defaultHomeFeedOrder(sectionIds, defaults)
            applyDraftStep(defaults, defaultFeed)
        },
        onDismiss = { showCustomizeSheet = false }
    )
}

@Composable
private fun HomeWidgetsSectionHeader(
    sectionTitle: String,
    accentColor: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    surfaceRecessed: Color,
    borderColor: Color,
    onAddClick: () -> Unit,
    onCustomizeClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = inkPrimary
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(surfaceRecessed)
                    .border(1.dp, borderColor, RoundedCornerShape(50))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(surfaceRecessed)
                    .border(1.dp, borderColor, RoundedCornerShape(50))
                    .clickable(onClick = onCustomizeClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.DashboardCustomize, contentDescription = null, tint = inkSecondary, modifier = Modifier.size(13.dp))
                    Text("Customize", style = MaterialTheme.typography.labelMedium, color = inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun HomeFeedToolbarPill(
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
