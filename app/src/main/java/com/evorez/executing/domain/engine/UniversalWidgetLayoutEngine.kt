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
            (listOf(addedType) + config.recentlyUsedTypes.filterNot { it == addedType }).take(8)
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
