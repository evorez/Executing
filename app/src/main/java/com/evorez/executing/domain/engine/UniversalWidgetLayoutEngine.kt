package com.evorez.executing.domain.engine

import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.UniversalWidgetWorkspaceConfig
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.domain.model.WidgetSize
import com.evorez.executing.domain.model.WidgetType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max

data class WidgetGridRow(
    val items: List<WidgetInstance>
)

sealed interface HomeFeedRenderBlock {
    val blockKey: String
    data class NativeSection(
        val sectionId: String,
        val token: String
    ) : HomeFeedRenderBlock {
        override val blockKey: String get() = token
    }

    data class WidgetRowBlock(
        val rowKey: String,
        val widgets: List<WidgetInstance>
    ) : HomeFeedRenderBlock {
        override val blockKey: String get() = rowKey
    }
}

/**
 * Pure, deterministic widget grid validator, serializer & layout manipulator.
 * Guarantees:
 * - Zero overlapping cells
 * - Validated WidgetSize per WidgetType
 * - Clean 2-column packing (and adaptive 4-column packing on wide tablets)
 * - Distinction between uninitialized layout vs intentionally cleared layout
 * - Full Undo/Redo history snapshots
 */
object UniversalWidgetLayoutEngine {
    const val SHARED_THEME_KEY = "SHARED"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun layoutKey(
        edition: AppEdition,
        screen: WidgetScreenScope,
        sharedAcrossThemes: Boolean = false
    ): String {
        val themePart = if (sharedAcrossThemes) SHARED_THEME_KEY else edition.name
        return "${themePart}::${screen.name}"
    }

    fun encodeConfig(config: UniversalWidgetWorkspaceConfig): String =
        json.encodeToString(config)

    fun decodeConfig(raw: String?): UniversalWidgetWorkspaceConfig {
        if (raw.isNullOrBlank()) return UniversalWidgetWorkspaceConfig()
        return runCatching {
            json.decodeFromString<UniversalWidgetWorkspaceConfig>(raw)
        }.getOrDefault(UniversalWidgetWorkspaceConfig())
    }

    fun validateSize(type: WidgetType, requested: WidgetSize): WidgetSize {
        if (requested in type.supportedSizes) return requested
        // Choose closest supported size by area/width
        return type.supportedSizes.minByOrNull { candidate ->
            kotlin.math.abs(candidate.widthUnits - requested.widthUnits) * 10 +
                kotlin.math.abs(candidate.heightUnits - requested.heightUnits)
        } ?: type.defaultSize
    }

    fun defaultLayoutFor(edition: AppEdition, screen: WidgetScreenScope): List<WidgetInstance> {
        val raw = when (screen) {
            WidgetScreenScope.HOME -> when (edition) {
                AppEdition.CLASSIC -> listOf(
                    WidgetType.DAILY_PROGRESS to WidgetSize.SIZE_2X1,
                    WidgetType.CURRENT_STREAK to WidgetSize.SIZE_1X1,
                    WidgetType.EXECUTION_SCORE to WidgetSize.SIZE_1X1,
                    WidgetType.QUICK_ACTIONS to WidgetSize.SIZE_2X1
                )
                AppEdition.CUSTOM -> listOf(
                    WidgetType.DAILY_PROGRESS to WidgetSize.SIZE_2X1,
                    WidgetType.EXECUTION_SCORE to WidgetSize.SIZE_1X1,
                    WidgetType.CURRENT_STREAK to WidgetSize.SIZE_1X1,
                    WidgetType.WEEKLY_PULSE to WidgetSize.SIZE_2X1,
                    WidgetType.TOP_THREE_PRIORITIES to WidgetSize.SIZE_2X2,
                    WidgetType.POMODORO_QUICK_PRESETS to WidgetSize.SIZE_2X1
                )
                AppEdition.VERTEX -> listOf(
                    WidgetType.EXECUTION_SCORE to WidgetSize.SIZE_2X1,
                    WidgetType.CURRENT_STREAK to WidgetSize.SIZE_1X1,
                    WidgetType.FOCUS_SUMMARY to WidgetSize.SIZE_1X1,
                    WidgetType.TOP_THREE_PRIORITIES to WidgetSize.SIZE_2X2
                )
                AppEdition.OBSIDIAN -> listOf(
                    WidgetType.DAILY_PROGRESS to WidgetSize.SIZE_2X1,
                    WidgetType.CURRENT_STREAK to WidgetSize.SIZE_1X1,
                    WidgetType.WATER_TRACKER to WidgetSize.SIZE_1X1,
                    WidgetType.DAILY_QUOTE to WidgetSize.SIZE_2X1
                )
                AppEdition.NEON -> listOf(
                    WidgetType.DAILY_PROGRESS to WidgetSize.SIZE_2X1,
                    WidgetType.FOCUS_TIMER to WidgetSize.SIZE_2X1,
                    WidgetType.CURRENT_STREAK to WidgetSize.SIZE_1X1,
                    WidgetType.MOOD_TRACKER to WidgetSize.SIZE_1X1
                )
                AppEdition.LUMINA -> listOf(
                    WidgetType.DAILY_PROGRESS to WidgetSize.SIZE_2X1,
                    WidgetType.WEEKLY_PROGRESS to WidgetSize.SIZE_2X2,
                    WidgetType.WATER_TRACKER to WidgetSize.SIZE_1X1,
                    WidgetType.MOOD_TRACKER to WidgetSize.SIZE_1X1
                )
            }
            WidgetScreenScope.TASKS -> listOf(
                WidgetType.TOP_THREE_PRIORITIES to WidgetSize.SIZE_2X1,
                WidgetType.ROUTINES to WidgetSize.SIZE_2X1
            )
            WidgetScreenScope.PLAN -> listOf(
                WidgetType.UPCOMING_PLANS to WidgetSize.SIZE_2X1,
                WidgetType.GOALS to WidgetSize.SIZE_2X1
            )
            WidgetScreenScope.INSIGHTS -> listOf(
                WidgetType.EXECUTION_SCORE to WidgetSize.SIZE_1X1,
                WidgetType.BEST_STREAK to WidgetSize.SIZE_1X1,
                WidgetType.HEATMAP to WidgetSize.SIZE_2X2
            )
        }
        return normalizeOrder(
            raw.mapIndexed { idx, (type, size) ->
                WidgetInstance(
                    id = "${edition.name.lowercase()}_${screen.name.lowercase()}_${type.name.lowercase()}_$idx",
                    type = type,
                    size = validateSize(type, size),
                    isExpanded = validateSize(type, size).isExpandedLayout,
                    orderIndex = idx
                )
            }
        )
    }

    fun resolveLayout(
        config: UniversalWidgetWorkspaceConfig,
        edition: AppEdition,
        screen: WidgetScreenScope
    ): List<WidgetInstance> {
        val key = layoutKey(edition, screen, config.sharedLayoutAcrossThemes)
        val stored = config.layouts[key]
        if (stored != null) {
            // Preserve intentionally empty layout (emptyList()) vs missing key!
            return normalizeOrder(stored)
        }
        return defaultLayoutFor(edition, screen)
    }

    fun normalizeOrder(items: List<WidgetInstance>): List<WidgetInstance> {
        return items.mapIndexed { idx, item ->
            val validSize = validateSize(item.type, item.size)
            item.copy(size = validSize, orderIndex = idx)
        }
    }

    fun packIntoRows(
        items: List<WidgetInstance>,
        columns: Int = 2
    ): List<WidgetGridRow> {
        val safeCols = max(1, columns)
        val rows = mutableListOf<WidgetGridRow>()
        val currentRow = mutableListOf<WidgetInstance>()
        var usedWidth = 0

        for (item in normalizeOrder(items)) {
            val span = item.size.widthUnits.coerceIn(1, safeCols)
            if (usedWidth + span > safeCols && currentRow.isNotEmpty()) {
                rows.add(WidgetGridRow(currentRow.toList()))
                currentRow.clear()
                usedWidth = 0
            }
            currentRow.add(item)
            usedWidth += span
            if (usedWidth >= safeCols) {
                rows.add(WidgetGridRow(currentRow.toList()))
                currentRow.clear()
                usedWidth = 0
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(WidgetGridRow(currentRow.toList()))
        }
        return rows
    }

    fun canAddWidget(items: List<WidgetInstance>, type: WidgetType): Boolean {
        if (type.allowMultiple) return true
        return items.none { it.type == type }
    }

    fun addWidget(
        items: List<WidgetInstance>,
        type: WidgetType,
        size: WidgetSize = type.defaultSize,
        trackerId: Long? = null
    ): List<WidgetInstance> {
        if (!canAddWidget(items, type)) return normalizeOrder(items)
        val validSize = validateSize(type, size)
        val id = "w_${type.name.lowercase()}_${System.nanoTime()}"
        val instance = WidgetInstance(
            id = id,
            type = type,
            size = validSize,
            isExpanded = validSize.isExpandedLayout,
            orderIndex = items.size,
            overrides = com.evorez.executing.domain.model.WidgetInstanceOverrides(trackerId = trackerId)
        )
        return normalizeOrder(items + instance)
    }

    fun removeWidget(items: List<WidgetInstance>, widgetId: String): List<WidgetInstance> =
        normalizeOrder(items.filterNot { it.id == widgetId })

    fun moveWidget(
        items: List<WidgetInstance>,
        fromId: String,
        toIndex: Int
    ): List<WidgetInstance> {
        val mutable = items.toMutableList()
        val fromIdx = mutable.indexOfFirst { it.id == fromId }
        if (fromIdx < 0) return normalizeOrder(items)
        val clampedTo = toIndex.coerceIn(0, mutable.lastIndex)
        if (fromIdx == clampedTo) return normalizeOrder(items)
        val moved = mutable.removeAt(fromIdx)
        mutable.add(clampedTo, moved)
        return normalizeOrder(mutable)
    }

    fun moveUp(items: List<WidgetInstance>, widgetId: String): List<WidgetInstance> {
        val idx = items.indexOfFirst { it.id == widgetId }
        return if (idx > 0) moveWidget(items, widgetId, idx - 1) else normalizeOrder(items)
    }

    fun moveDown(items: List<WidgetInstance>, widgetId: String): List<WidgetInstance> {
        val idx = items.indexOfFirst { it.id == widgetId }
        return if (idx in 0 until items.lastIndex) moveWidget(items, widgetId, idx + 1) else normalizeOrder(items)
    }

    fun resizeWidget(
        items: List<WidgetInstance>,
        widgetId: String,
        requestedSize: WidgetSize
    ): List<WidgetInstance> {
        return normalizeOrder(
            items.map { item ->
                if (item.id == widgetId) {
                    val valid = validateSize(item.type, requestedSize)
                    item.copy(size = valid, isExpanded = valid.isExpandedLayout)
                } else {
                    item
                }
            }
        )
    }

    fun toggleExpanded(items: List<WidgetInstance>, widgetId: String): List<WidgetInstance> {
        return normalizeOrder(
            items.map { item ->
                if (item.id == widgetId && item.type.supportsCompactExpandedToggle) {
                    val nextExpanded = !item.isExpanded
                    val targetSize = if (nextExpanded) {
                        item.type.supportedSizes.maxByOrNull { it.heightUnits * 10 + it.widthUnits } ?: item.size
                    } else {
                        item.type.supportedSizes.minByOrNull { it.heightUnits * 10 + it.widthUnits } ?: item.size
                    }
                    item.copy(isExpanded = nextExpanded, size = targetSize)
                } else {
                    item
                }
            }
        )
    }

    fun saveLayout(
        config: UniversalWidgetWorkspaceConfig,
        edition: AppEdition,
        screen: WidgetScreenScope,
        items: List<WidgetInstance>,
        addedType: WidgetType? = null
    ): UniversalWidgetWorkspaceConfig {
        val key = layoutKey(edition, screen, config.sharedLayoutAcrossThemes)
        val updatedRecent = if (addedType != null) {
            (listOf(addedType) + config.recentlyUsedTypes.filterNot { it == addedType }).take(24)
        } else {
            config.recentlyUsedTypes
        }
        return config.copy(
            layouts = config.layouts + (key to normalizeOrder(items)),
            recentlyUsedTypes = updatedRecent
        )
    }

    fun copyThemeLayout(
        config: UniversalWidgetWorkspaceConfig,
        fromEdition: AppEdition,
        toEdition: AppEdition,
        screen: WidgetScreenScope
    ): UniversalWidgetWorkspaceConfig {
        val source = resolveLayout(config, fromEdition, screen)
        val copied = source.mapIndexed { idx, w ->
            w.copy(id = "${toEdition.name.lowercase()}_${screen.name.lowercase()}_copy_${idx}_${System.nanoTime()}")
        }
        return saveLayout(config, toEdition, screen, copied)
    }

    const val SECTION_TOKEN_PREFIX = "sec:"
    const val WIDGET_TOKEN_PREFIX = "wid:"

    fun sectionToken(sectionId: String): String = "$SECTION_TOKEN_PREFIX$sectionId"
    fun widgetToken(widgetId: String): String = "$WIDGET_TOKEN_PREFIX$widgetId"
    fun isSectionToken(token: String): Boolean = token.startsWith(SECTION_TOKEN_PREFIX)
    fun isWidgetToken(token: String): Boolean = token.startsWith(WIDGET_TOKEN_PREFIX)
    fun extractSectionId(token: String): String = token.removePrefix(SECTION_TOKEN_PREFIX)
    fun extractWidgetId(token: String): String = token.removePrefix(WIDGET_TOKEN_PREFIX)

    fun homeFeedKey(
        edition: AppEdition,
        sharedAcrossThemes: Boolean = false
    ): String = if (sharedAcrossThemes) SHARED_THEME_KEY else edition.name

    fun defaultHomeFeedOrder(
        sectionIds: List<String>,
        widgets: List<WidgetInstance>
    ): List<String> = sectionIds.map(::sectionToken) + normalizeOrder(widgets).map { widgetToken(it.id) }

    fun resolveHomeFeedOrder(
        config: UniversalWidgetWorkspaceConfig,
        edition: AppEdition,
        sectionIds: List<String>,
        widgets: List<WidgetInstance>
    ): List<String> {
        val key = homeFeedKey(edition, config.sharedLayoutAcrossThemes)
        val stored = config.homeFeedOrders[key]
        val validSections = sectionIds.map(::sectionToken)
        val validWidgets = normalizeOrder(widgets).map { widgetToken(it.id) }
        if (stored == null) return validSections + validWidgets

        val validSet = (validSections + validWidgets).toSet()
        val result = stored.filter { it in validSet }.distinct().toMutableList()

        val missingSections = validSections.filterNot { it in result }
        if (missingSections.isNotEmpty()) {
            val lastSecIdx = result.indexOfLast { isSectionToken(it) }
            val insertAt = if (lastSecIdx >= 0) lastSecIdx + 1 else 0
            result.addAll(insertAt, missingSections)
        }

        val missingWidgets = validWidgets.filterNot { it in result }
        if (missingWidgets.isNotEmpty()) {
            result.addAll(missingWidgets)
        }
        return result
    }

    fun buildHomeFeedBlocks(
        feedOrder: List<String>,
        widgets: List<WidgetInstance>,
        columns: Int = 2
    ): List<HomeFeedRenderBlock> {
        val widgetById = widgets.associateBy { it.id }
        val blocks = mutableListOf<HomeFeedRenderBlock>()
        val pendingWidgets = mutableListOf<WidgetInstance>()

        fun flushWidgets() {
            if (pendingWidgets.isEmpty()) return
            packIntoRows(pendingWidgets, columns).forEach { row ->
                blocks.add(
                    HomeFeedRenderBlock.WidgetRowBlock(
                        rowKey = "wrow:" + row.items.joinToString("_") { it.id },
                        widgets = row.items
                    )
                )
            }
            pendingWidgets.clear()
        }

        for (token in feedOrder) {
            when {
                isSectionToken(token) -> {
                    flushWidgets()
                    blocks.add(
                        HomeFeedRenderBlock.NativeSection(
                            sectionId = extractSectionId(token),
                            token = token
                        )
                    )
                }
                isWidgetToken(token) -> {
                    val w = widgetById[extractWidgetId(token)]
                    if (w != null) pendingWidgets.add(w)
                }
            }
        }
        flushWidgets()
        return blocks
    }

    fun extractWidgetOrderFromFeed(
        feedOrder: List<String>,
        widgets: List<WidgetInstance>
    ): List<WidgetInstance> {
        val widgetById = widgets.associateBy { it.id }
        val ordered = mutableListOf<WidgetInstance>()
        val seen = mutableSetOf<String>()
        for (token in feedOrder) {
            if (isWidgetToken(token)) {
                val id = extractWidgetId(token)
                val w = widgetById[id]
                if (w != null && seen.add(id)) ordered.add(w)
            }
        }
        for (w in widgets) {
            if (seen.add(w.id)) ordered.add(w)
        }
        return normalizeOrder(ordered)
    }

    fun moveFeedTokenToBlockIndex(
        feedOrder: List<String>,
        widgets: List<WidgetInstance>,
        token: String,
        targetBlockIndex: Int,
        columns: Int = 2
    ): List<String> {
        val fromIdx = feedOrder.indexOf(token)
        if (fromIdx < 0) return feedOrder
        val blocks = buildHomeFeedBlocks(feedOrder, widgets, columns)
        if (blocks.isEmpty()) return feedOrder
        val currentBlockIdx = blocks.indexOfFirst { block ->
            when (block) {
                is HomeFeedRenderBlock.NativeSection -> block.token == token
                is HomeFeedRenderBlock.WidgetRowBlock -> block.widgets.any { widgetToken(it.id) == token }
            }
        }
        if (currentBlockIdx < 0) return feedOrder
        val clampedTargetBlock = targetBlockIndex.coerceIn(0, blocks.lastIndex)
        if (clampedTargetBlock == currentBlockIdx) return feedOrder

        val targetBlock = blocks[clampedTargetBlock]
        val anchorToken = when (targetBlock) {
            is HomeFeedRenderBlock.NativeSection -> targetBlock.token
            is HomeFeedRenderBlock.WidgetRowBlock -> {
                if (clampedTargetBlock < currentBlockIdx) {
                    widgetToken(targetBlock.widgets.first().id)
                } else {
                    widgetToken(targetBlock.widgets.last().id)
                }
            }
        }

        val mutable = feedOrder.toMutableList()
        mutable.removeAt(fromIdx)
        val anchorIdx = mutable.indexOf(anchorToken)
        if (anchorIdx < 0) return feedOrder
        val insertIdx = if (clampedTargetBlock < currentBlockIdx) anchorIdx else anchorIdx + 1
        mutable.add(insertIdx.coerceIn(0, mutable.size), token)
        return mutable
    }

    fun swapWidgetWithinRow(
        feedOrder: List<String>,
        widgetId: String,
        moveRight: Boolean
    ): List<String> {
        val token = widgetToken(widgetId)
        val idx = feedOrder.indexOf(token)
        if (idx < 0) return feedOrder
        val neighborIdx = if (moveRight) idx + 1 else idx - 1
        if (neighborIdx !in feedOrder.indices) return feedOrder
        if (!isWidgetToken(feedOrder[neighborIdx])) return feedOrder
        val mutable = feedOrder.toMutableList()
        mutable[idx] = mutable[neighborIdx]
        mutable[neighborIdx] = token
        return mutable
    }

    fun addWidgetToFeed(
        feedOrder: List<String>,
        widgets: List<WidgetInstance>,
        type: WidgetType,
        size: WidgetSize = type.defaultSize,
        trackerId: Long? = null
    ): Pair<List<String>, List<WidgetInstance>> {
        val nextWidgets = addWidget(widgets, type, size, trackerId)
        if (nextWidgets.size <= widgets.size) return feedOrder to nextWidgets
        val existingIds = widgets.map { it.id }.toSet()
        val added = nextWidgets.firstOrNull { it.id !in existingIds }
        val nextFeed = if (added != null) feedOrder + widgetToken(added.id) else feedOrder
        return nextFeed to nextWidgets
    }

    fun removeWidgetFromFeed(
        feedOrder: List<String>,
        widgets: List<WidgetInstance>,
        widgetId: String
    ): Pair<List<String>, List<WidgetInstance>> {
        val nextWidgets = removeWidget(widgets, widgetId)
        val token = widgetToken(widgetId)
        val nextFeed = feedOrder.filterNot { it == token }
        return nextFeed to nextWidgets
    }

    fun saveHomeFeedLayout(
        config: UniversalWidgetWorkspaceConfig,
        edition: AppEdition,
        items: List<WidgetInstance>,
        feedOrder: List<String>,
        addedType: WidgetType? = null
    ): UniversalWidgetWorkspaceConfig {
        val orderedItems = extractWidgetOrderFromFeed(feedOrder, items)
        val baseSaved = saveLayout(config, edition, WidgetScreenScope.HOME, orderedItems, addedType)
        val fKey = homeFeedKey(edition, config.sharedLayoutAcrossThemes)
        return baseSaved.copy(
            homeFeedOrders = baseSaved.homeFeedOrders + (fKey to feedOrder.distinct())
        )
    }
}

data class HomeFeedSnapshot(
    val widgets: List<WidgetInstance>,
    val feedOrder: List<String>
)

class HomeFeedEditHistory(
    initialWidgets: List<WidgetInstance>,
    initialFeedOrder: List<String>
) {
    private val undoStack = ArrayDeque<HomeFeedSnapshot>()
    private val redoStack = ArrayDeque<HomeFeedSnapshot>()
    var current: HomeFeedSnapshot = HomeFeedSnapshot(initialWidgets, initialFeedOrder)
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commitStep(widgets: List<WidgetInstance>, feedOrder: List<String>) {
        val next = HomeFeedSnapshot(widgets, feedOrder)
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        current = next
    }

    fun undo(): HomeFeedSnapshot {
        val prev = undoStack.removeLastOrNull() ?: return current
        redoStack.addLast(current)
        current = prev
        return current
    }

    fun redo(): HomeFeedSnapshot {
        val next = redoStack.removeLastOrNull() ?: return current
        undoStack.addLast(current)
        current = next
        return current
    }
}

class WidgetEditHistory(initial: List<WidgetInstance>) {
    private val undoStack = ArrayDeque<List<WidgetInstance>>()
    private val redoStack = ArrayDeque<List<WidgetInstance>>()
    var current: List<WidgetInstance> = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commitStep(next: List<WidgetInstance>) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        current = next
    }

    fun undo(): List<WidgetInstance> {
        val prev = undoStack.removeLastOrNull() ?: return current
        redoStack.addLast(current)
        current = prev
        return current
    }

    fun redo(): List<WidgetInstance> {
        val next = redoStack.removeLastOrNull() ?: return current
        undoStack.addLast(current)
        current = next
        return current
    }
}
