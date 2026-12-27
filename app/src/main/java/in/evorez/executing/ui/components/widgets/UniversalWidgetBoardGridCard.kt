package `in`.evorez.executing.ui.components.widgets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.screens.aura.AuraCard
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.LocalLuminaColors
import `in`.evorez.executing.ui.screens.lumina.LuminaGlassCard
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.MochiClayCard
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.LocalNeonColors
import `in`.evorez.executing.ui.screens.neon.NeonGlassCard
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexGlassCard
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlin.math.roundToInt

@Composable
internal fun UniversalWidgetBoardGridCard(
    widget: UniversalWidgetInstance,
    flatIndex: Int,
    slotCount: Int,
    hostEdition: AppEdition,
    placement: UniversalWidgetPlacement,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    effectiveEditMode: Boolean,
    canCustomizeWidgets: Boolean,
    isBeingDragged: Boolean,
    anyDragging: Boolean,
    session: UniversalWidgetEditSession?,
    latestLayoutProvider: () -> List<UniversalWidgetInstance>,
    boardOriginProvider: () -> Offset,
    slotBounds: MutableMap<String, Rect>,
    onStartDrag: (id: String, startOffset: Offset, size: IntSize, boundsTopLeft: Offset) -> Unit,
    onDragDelta: (id: String, delta: Offset) -> Unit,
    onEndDrag: () -> Unit,
    onCancelDrag: () -> Unit,
    onTriggerEnterEdit: () -> Unit,
    onCommitEditChange: (List<UniversalWidgetInstance>) -> Unit,
    onOpenReplaceHere: (String) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenGoals: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val density = LocalDensity.current
    val renderEdition = if (widget.useOriginStyle) widget.kind.origin.edition else hostEdition
    val cardTokens = resolveThemeSurfaceTokens(renderEdition, widget.style.accentIntensity)
    var showContextMenu by remember(widget.id) { mutableStateOf(false) }
    var resizePreviewSize by remember(widget.id) { mutableStateOf<UniversalWidgetSize?>(null) }

    val jiggleDeg = if (effectiveEditMode && !isBeingDragged && !resolved.reducedMotion && !resolved.liteMode) {
        val inf = rememberInfiniteTransition(label = "uw_jiggle_${widget.id}")
        inf.animateFloat(
            initialValue = if (flatIndex % 2 == 0) -0.75f else 0.75f,
            targetValue = if (flatIndex % 2 == 0) 0.75f else -0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(210, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "uw_jiggle_deg"
        ).value
    } else 0f

    val displaySize = resizePreviewSize ?: widget.size
    val effectiveHeight = when (widget.mode) {
        UniversalWidgetMode.COMPACT -> (displaySize.minHeightDp - 20).coerceAtLeast(88).dp
        UniversalWidgetMode.EXPANDED -> displaySize.minHeightDp.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (canCustomizeWidgets) {
                    Modifier.onGloballyPositioned { coords ->
                        slotBounds[widget.id] = coords.boundsInRoot()
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                rotationZ = jiggleDeg
                clip = false
            }
            .then(
                if (canCustomizeWidgets) {
                    Modifier.pointerInput(widget.id, effectiveEditMode, slotCount) {
                        if (effectiveEditMode) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    onStartDrag(widget.id, startOffset, size, slotBounds[widget.id]?.topLeft ?: boardOriginProvider())
                                    haptics.buttonPress()
                                },
                                onDragEnd = onEndDrag,
                                onDragCancel = onCancelDrag,
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(widget.id, dragAmount)
                                }
                            )
                        } else {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    onTriggerEnterEdit()
                                    onStartDrag(widget.id, startOffset, size, slotBounds[widget.id]?.topLeft ?: boardOriginProvider())
                                },
                                onDragEnd = onEndDrag,
                                onDragCancel = onCancelDrag,
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(widget.id, dragAmount)
                                }
                            )
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (isBeingDragged) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = effectiveHeight)
                    .clip(RoundedCornerShape(widget.style.cornerRadiusDp.dp))
                    .background(cardTokens.accentSoft.copy(alpha = 0.32f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = widget.style.cornerRadiusDp.dp.toPx()
                    drawRoundRect(
                        color = cardTokens.accent.copy(alpha = 0.65f),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                        )
                    )
                }
                Text(stringResource(R.string.ui_drop_here),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cardTokens.accent
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                UniversalWidgetCardHost(
                    renderEdition = renderEdition,
                    styleConfig = widget.style,
                    selectedBorder = effectiveEditMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = effectiveHeight),
                    onClick = if (effectiveEditMode) {
                        {
                            haptics.segmentSwitch()
                            showContextMenu = true
                        }
                    } else if (!anyDragging) {
                        {
                            dispatchWidgetCardTap(
                                kind = widget.kind,
                                onOpenFocus = onOpenFocus,
                                onLogHydration = onLogHydration,
                                onOpenGoals = onOpenGoals,
                                onOpenInsights = onOpenInsights,
                                onOpenHabits = onOpenHabits
                            )
                        }
                    } else null
                ) {
                    UniversalWidgetContent(
                        widget = widget.copy(size = displaySize),
                        renderEdition = renderEdition,
                        tokens = cardTokens,
                        data = data,
                        metrics = metrics,
                        swipeEnabled = !effectiveEditMode,
                        onToggleHabitToday = onToggleHabitToday,
                        onToggleTask = onToggleTask,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onOpenFocus = onOpenFocus,
                        onLogHydration = onLogHydration,
                        onToggleDiscipline = onToggleDiscipline,
                        onOpenHabits = onOpenHabits,
                        onOpenGoals = onOpenGoals
                    )
                }

                if (effectiveEditMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cardTokens.surface.copy(alpha = 0.85f))
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DragIndicator,
                            contentDescription = stringResource(R.string.a11y_drag_to_reorder),
                            tint = cardTokens.inkSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cardTokens.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, cardTokens.accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(28.dp)
                                .clickable {
                                    haptics.segmentSwitch()
                                    showContextMenu = true
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreHoriz,
                                    contentDescription = stringResource(R.string.a11y_widget_options),
                                    tint = cardTokens.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        UniversalWidgetCardContextMenu(
                            expanded = showContextMenu,
                            onDismiss = { showContextMenu = false },
                            widget = widget,
                            flatIndex = flatIndex,
                            slotCount = slotCount,
                            hostEdition = hostEdition,
                            placement = placement,
                            cardTokens = cardTokens,
                            session = session,
                            latestLayoutProvider = latestLayoutProvider,
                            onCommitEditChange = onCommitEditChange,
                            onOpenReplaceHere = onOpenReplaceHere
                        )
                    }

                    if (widget.kind.supportedSizes.size > 1) {
                        var accumDrag by remember(widget.id) { mutableStateOf(Offset.Zero) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(28.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardTokens.accentSoft.copy(alpha = 0.92f))
                                .border(1.dp, cardTokens.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .pointerInput(widget.id, widget.size) {
                                    detectDragGestures(
                                        onDragStart = {
                                            accumDrag = Offset.Zero
                                            resizePreviewSize = widget.size
                                            haptics.buttonPress()
                                        },
                                        onDragEnd = {
                                            val finalSize = resizePreviewSize
                                            resizePreviewSize = null
                                            if (finalSize != null && finalSize != widget.size) {
                                                haptics.segmentSwitch()
                                                onCommitEditChange(
                                                    UniversalWidgetLayoutStore.resize(latestLayoutProvider(), widget.id, finalSize)
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            resizePreviewSize = null
                                            accumDrag = Offset.Zero
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            accumDrag += dragAmount
                                            val snapped = snapResizeFromDelta(
                                                current = widget.size,
                                                supported = widget.kind.supportedSizes,
                                                deltaPx = accumDrag,
                                                thresholdPx = with(density) { 42.dp.toPx() }
                                            )
                                            if (snapped != resizePreviewSize) {
                                                resizePreviewSize = snapped
                                                haptics.segmentSwitch()
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = stringResource(R.string.a11y_drag_to_resize),
                                tint = cardTokens.accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (resizePreviewSize != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cardTokens.accent,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = resizePreviewSize?.label.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun dispatchWidgetCardTap(
    kind: UniversalWidgetKind,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenHabits: () -> Unit
) {
    when (kind) {
        UniversalWidgetKind.MOCHI_QUICK_FOCUS,
        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> onOpenFocus()
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> onLogHydration()
        UniversalWidgetKind.GOALS_PROGRESS -> onOpenGoals()
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.MOCHI_STREAK_FLAME,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE,
        UniversalWidgetKind.LUMINA_BEST_TIME,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
        UniversalWidgetKind.STREAK_REWARDS_BADGE,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU -> onOpenInsights()
        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> onOpenHabits()
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> onOpenGoals()
        else -> {}
    }
}

@Composable
internal fun UniversalWidgetCardContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    widget: UniversalWidgetInstance,
    flatIndex: Int,
    slotCount: Int,
    hostEdition: AppEdition,
    placement: UniversalWidgetPlacement,
    cardTokens: WidgetSurfaceTokens,
    session: UniversalWidgetEditSession?,
    latestLayoutProvider: () -> List<UniversalWidgetInstance>,
    onCommitEditChange: (List<UniversalWidgetInstance>) -> Unit,
    onOpenReplaceHere: (String) -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    var showMoveSubmenu by remember(widget.id) { mutableStateOf(false) }
    var showResizeSubmenu by remember(widget.id) { mutableStateOf(false) }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = {
            onDismiss()
            showMoveSubmenu = false
            showResizeSubmenu = false
        }
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_edit_widget), fontWeight = FontWeight.SemiBold) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = {
                onDismiss()
                session?.openPersonalize(widget.id)
            }
        )
        DropdownMenuItem(
            text = { Text("Resize (${widget.size.shortBadge})") },
            leadingIcon = { Icon(Icons.Outlined.AspectRatio, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
            onClick = {
                showResizeSubmenu = !showResizeSubmenu
                showMoveSubmenu = false
            }
        )
        if (showResizeSubmenu) {
            widget.kind.supportedSizes.forEach { allowedSize ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (allowedSize == widget.size) "✓ ${allowedSize.label}" else "   ${allowedSize.label}",
                            fontWeight = if (allowedSize == widget.size) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onDismiss()
                        showResizeSubmenu = false
                        haptics.segmentSwitch()
                        onCommitEditChange(UniversalWidgetLayoutStore.resize(latestLayoutProvider(), widget.id, allowedSize))
                    }
                )
            }
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_move_to)) },
            leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
            onClick = {
                showMoveSubmenu = !showMoveSubmenu
                showResizeSubmenu = false
            }
        )
        if (showMoveSubmenu) {
            if (flatIndex > 0) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_earlier_on_tab)) },
                    leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onDismiss()
                        showMoveSubmenu = false
                        haptics.segmentSwitch()
                        onCommitEditChange(
                            UniversalWidgetLayoutStore.reorderWithinPlacement(latestLayoutProvider(), placement, flatIndex, flatIndex - 1)
                        )
                    }
                )
            }
            if (flatIndex < slotCount - 1) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_later_on_tab)) },
                    leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onDismiss()
                        showMoveSubmenu = false
                        haptics.segmentSwitch()
                        onCommitEditChange(
                            UniversalWidgetLayoutStore.reorderWithinPlacement(latestLayoutProvider(), placement, flatIndex, flatIndex + 1)
                        )
                    }
                )
            }
            UniversalWidgetPlacement.entries.forEach { targetSlot ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (targetSlot == widget.placement) "✓ ${targetSlot.label}" else "   ${targetSlot.label}",
                            fontWeight = if (targetSlot == widget.placement) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onDismiss()
                        showMoveSubmenu = false
                        haptics.buttonPress()
                        onCommitEditChange(
                            UniversalWidgetLayoutStore.setPlacement(latestLayoutProvider(), widget.id, targetSlot)
                        )
                    }
                )
            }
        }
        if (widget.kind.origin.edition != hostEdition) {
            DropdownMenuItem(
                text = {
                    Text(
                        if (widget.useOriginStyle) "Style: Follow Edition"
                        else "Style: Preserve ${widget.kind.origin.label}"
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    haptics.segmentSwitch()
                    onCommitEditChange(UniversalWidgetLayoutStore.toggleOriginStyle(latestLayoutProvider(), widget.id))
                }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_replace)) },
            leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = {
                onDismiss()
                onOpenReplaceHere(widget.id)
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_duplicate)) },
            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = {
                onDismiss()
                haptics.buttonPress()
                onCommitEditChange(UniversalWidgetLayoutStore.duplicateWidget(latestLayoutProvider(), widget.id))
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_reset_style)) },
            leadingIcon = { Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = {
                onDismiss()
                haptics.segmentSwitch()
                onCommitEditChange(UniversalWidgetLayoutStore.resetStyle(latestLayoutProvider(), widget.id))
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.a11y_remove), color = cardTokens.danger, fontWeight = FontWeight.SemiBold) },
            leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, tint = cardTokens.danger, modifier = Modifier.size(18.dp)) },
            onClick = {
                onDismiss()
                haptics.buttonPress()
                if (session != null && session.isEditing && session.editingEdition == hostEdition) {
                    session.removeWithUndoBanner(widget.id)
                } else {
                    onCommitEditChange(UniversalWidgetLayoutStore.removeWidget(latestLayoutProvider(), widget.id))
                }
            }
        )
    }
}

@Composable
internal fun UniversalWidgetFloatingDragOverlay(
    activeDragWidget: UniversalWidgetInstance,
    hostEdition: AppEdition,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    dragPointerRoot: Offset,
    boardOriginInRoot: Offset,
    dragTouchOffsetInCard: Offset,
    boardSizePx: IntSize,
    draggedCardSizePx: IntSize
) {
    val resolved = ExecutingTheme.resolved
    val density = LocalDensity.current
    val relOffset = dragPointerRoot - boardOriginInRoot - dragTouchOffsetInCard
    val maxRelX = (boardSizePx.width - draggedCardSizePx.width).coerceAtLeast(0).toFloat()
    val clampedX = relOffset.x.coerceIn(0f, maxRelX)
    val dragEdition = if (activeDragWidget.useOriginStyle) activeDragWidget.kind.origin.edition else hostEdition
    val dragTokens = resolveThemeSurfaceTokens(dragEdition, activeDragWidget.style.accentIntensity)
    val liftScale by animateFloatAsState(
        targetValue = if (resolved.reducedMotion) 1f else 1.04f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "floatingWidgetLift"
    )
    val widthDp = with(density) { draggedCardSizePx.width.toDp() }

    Box(
        modifier = Modifier
            .zIndex(100f)
            .offset { IntOffset(clampedX.roundToInt(), relOffset.y.roundToInt()) }
            .requiredWidth(widthDp)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                shadowElevation = if (resolved.liteMode) 4f else 22f
                clip = false
            }
    ) {
        UniversalWidgetCardHost(
            renderEdition = dragEdition,
            styleConfig = activeDragWidget.style,
            selectedBorder = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            UniversalWidgetContent(
                widget = activeDragWidget,
                renderEdition = dragEdition,
                tokens = dragTokens,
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

internal fun snapResizeFromDelta(
    current: UniversalWidgetSize,
    supported: List<UniversalWidgetSize>,
    deltaPx: Offset,
    thresholdPx: Float
): UniversalWidgetSize {
    if (supported.isEmpty()) return current
    val colShift = when {
        deltaPx.x > thresholdPx -> 2
        deltaPx.x < -thresholdPx -> -2
        else -> 0
    }
    val rowShift = when {
        deltaPx.y > thresholdPx * 1.4f -> 2
        deltaPx.y > thresholdPx * 0.7f -> 1
        deltaPx.y < -thresholdPx * 1.4f -> -2
        deltaPx.y < -thresholdPx * 0.7f -> -1
        else -> 0
    }
    val targetCols = (current.gridCols + colShift).coerceIn(2, 4)
    val targetRows = (current.gridRows + rowShift).coerceIn(1, 4)
    return supported.minByOrNull { candidate ->
        val colDist = kotlin.math.abs(candidate.gridCols - targetCols) * 3
        val rowDist = kotlin.math.abs(candidate.gridRows - targetRows)
        colDist + rowDist
    } ?: current
}

@Composable
internal fun UniversalWidgetCardHost(
    renderEdition: AppEdition,
    styleConfig: UniversalWidgetStyleConfig = UniversalWidgetStyleConfig(),
    selectedBorder: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val effectiveAccentIntensity = (resolved.accentIntensity * styleConfig.accentIntensity).coerceIn(0.3f, 1.8f)
    val effectiveGlass = if (resolved.liteMode) 0f else (resolved.effectiveGlassIntensity * styleConfig.glassIntensity).coerceIn(0f, 1.5f)
    val cornerDp = styleConfig.cornerRadiusDp.coerceIn(10, 32)
    val surfaceAlpha = styleConfig.backgroundOpacity.coerceIn(0.35f, 1f)
    val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = renderEdition,
        isDark = isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = effectiveAccentIntensity
    )

    val hostModifier = modifier.graphicsLayer { alpha = surfaceAlpha }

    when (renderEdition) {
        AppEdition.AURA -> {
            val auraPalette = remember(isDark, accentOverride) { buildAuraPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalAuraColors provides auraPalette) {
                AuraCard(
                    modifier = hostModifier.then(
                        when {
                            selectedBorder -> Modifier.border(1.5.dp, auraPalette.accent, RoundedCornerShape(cornerDp.dp))
                            !styleConfig.showBorder -> Modifier
                            else -> Modifier
                        }
                    ),
                    cornerRadius = cornerDp.dp,
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.MOCHI -> {
            val mochiPalette = remember(isDark, accentOverride) { buildMochiPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalMochiColors provides mochiPalette) {
                MochiClayCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    elevated = !resolved.liteMode,
                    selectedBorder = selectedBorder,
                    padding = PaddingValues(14.dp),
                    onClick = onClick
                ) {
                    content()
                }
            }
        }
        AppEdition.VERTEX -> {
            val vertexPalette = remember(isDark, effectiveGlass, accentOverride) {
                vertexColorsFor(isDark, effectiveGlass, accentOverride)
            }
            CompositionLocalProvider(LocalVertexColors provides vertexPalette) {
                VertexGlassCard(
                    modifier = hostModifier,
                    highlighted = selectedBorder,
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.NEON -> {
            val neonPalette = remember(isDark, accentOverride) { neonColorsFor(isDark, accentOverride) }
            CompositionLocalProvider(LocalNeonColors provides neonPalette) {
                NeonGlassCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    borderBrush = when {
                        selectedBorder -> Brush.linearGradient(listOf(neonPalette.cyan, neonPalette.magenta))
                        !styleConfig.showBorder -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        else -> null
                    },
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.LUMINA -> {
            val luminaPalette = remember(isDark, accentOverride) { buildLuminaPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalLuminaColors provides luminaPalette) {
                LuminaGlassCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    borderColor = when {
                        selectedBorder -> luminaPalette.violet
                        !styleConfig.showBorder -> Color.Transparent
                        else -> null
                    },
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.CLASSIC -> {
            val colors = ExecutingTheme.colors
            ExecutingCard(
                modifier = hostModifier.then(
                    if (selectedBorder) Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(cornerDp.dp)) else Modifier
                ),
                elevated = !resolved.liteMode,
                customPadding = PaddingValues(14.dp),
                onClick = onClick
            ) {
                content()
            }
        }
    }
}
