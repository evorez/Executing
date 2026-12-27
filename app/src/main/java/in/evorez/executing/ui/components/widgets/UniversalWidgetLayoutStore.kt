package `in`.evorez.executing.ui.components.widgets

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetInstance
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetKind
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetLayoutStore
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetMode
import `in`.evorez.executing.ui.screens.mochi.MochiWidgetSize
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicInteger

@Serializable
object UniversalWidgetLayoutStore {
    private val idCounter = AtomicInteger(100)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun generateWidgetId(kind: UniversalWidgetKind): String {
        val seq = idCounter.incrementAndGet()
        return "uw_${kind.name.lowercase()}_${System.currentTimeMillis() % 100000}_$seq"
    }

    fun defaultLayoutFor(edition: AppEdition): List<UniversalWidgetInstance> = when (edition) {
        AppEdition.AURA -> listOf(
            UniversalWidgetInstance("aura_score", UniversalWidgetKind.AURA_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_trio", UniversalWidgetKind.AURA_STAT_TRIO, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_priorities", UniversalWidgetKind.AURA_TOP_PRIORITIES, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_multi_timeline", UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_hourly_timeline", UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_focus_disc", UniversalWidgetKind.AURA_FOCUS_DISCIPLINE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_weekly", UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("aura_progress", UniversalWidgetKind.MOCHI_DAILY_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_streak", UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_reminders", UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_energy", UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_week_strip", UniversalWidgetKind.VERTEX_WEEK_STRIP, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("aura_monthly", UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.MOCHI -> MochiWidgetLayoutStore.defaultLayout().map { it.toUniversal() }
        AppEdition.VERTEX -> listOf(
            UniversalWidgetInstance("vtx_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("vtx_focus", UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.NEON -> listOf(
            UniversalWidgetInstance("neon_energy", UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("neon_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("neon_reminders", UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.LUMINA -> listOf(
            UniversalWidgetInstance("lum_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("lum_streak", UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.CLASSIC -> listOf(
            UniversalWidgetInstance("cls_weekly", UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_focus", UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
    }

    fun buildPreset(
        preset: WidgetLayoutPreset,
        edition: AppEdition
    ): List<UniversalWidgetInstance> {
        val followEdition = edition != AppEdition.MOCHI
        return when (preset) {
            WidgetLayoutPreset.MINIMAL -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_DAILY_PROGRESS), UniversalWidgetKind.MOCHI_DAILY_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_STREAK_FLAME), UniversalWidgetKind.MOCHI_STREAK_FLAME, UniversalWidgetSize.SMALL, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_QUICK_FOCUS), UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.SMALL, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
            WidgetLayoutPreset.BALANCED -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_EXECUTION_SCORE), UniversalWidgetKind.AURA_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_TOP_PRIORITIES), UniversalWidgetKind.MOCHI_TOP_PRIORITIES, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_HYDRATION_PULSE), UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_QUICK_FOCUS), UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.GOALS_PROGRESS), UniversalWidgetKind.GOALS_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
            WidgetLayoutPreset.PRODUCTIVITY -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_TOP_PRIORITIES), UniversalWidgetKind.AURA_TOP_PRIORITIES, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_FOCUS_DISCIPLINE), UniversalWidgetKind.AURA_FOCUS_DISCIPLINE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.CLASSIC_QUICK_ACTIONS), UniversalWidgetKind.CLASSIC_QUICK_ACTIONS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE), UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.PLANNER_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS), UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HABITS_TOP)
            )
            WidgetLayoutPreset.ANALYTICS -> listOf(
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.VERTEX_EXECUTION_SCORE), UniversalWidgetKind.VERTEX_EXECUTION_SCORE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY), UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.LARGE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.LUMINA_ENERGY_CURVE), UniversalWidgetKind.LUMINA_ENERGY_CURVE, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.INSIGHTS_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY), UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, !followEdition, UniversalWidgetPlacement.INSIGHTS_TOP),
                UniversalWidgetInstance(generateWidgetId(UniversalWidgetKind.STREAK_REWARDS_BADGE), UniversalWidgetKind.STREAK_REWARDS_BADGE, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, !followEdition, UniversalWidgetPlacement.HOME_BOTTOM)
            )
        }
    }

    fun decodeAllMap(raw: String?): Map<String, List<UniversalWidgetInstance>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<UniversalWidgetInstance>>>(raw)
        }.getOrElse { emptyMap() }
    }

    fun encodeAllMap(map: Map<String, List<UniversalWidgetInstance>>): String =
        runCatching { json.encodeToString(map) }.getOrDefault("")

    fun decodeSavedPresets(raw: String?): List<SavedWidgetLayoutPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SavedWidgetLayoutPreset>>(raw)
        }.getOrElse { emptyList() }
    }

    fun encodeSavedPresets(presets: List<SavedWidgetLayoutPreset>): String =
        runCatching { json.encodeToString(presets) }.getOrDefault("")

    fun decodeForEdition(settings: AppSettings, edition: AppEdition): List<UniversalWidgetInstance> {
        val map = decodeAllMap(settings.universalWidgetLayoutsJson)
        val stored = map[edition.name]
        if (stored != null) return ensureUniqueIds(stored)
        if (edition == AppEdition.MOCHI && settings.mochiWidgetLayoutJson.isNotBlank()) {
            return ensureUniqueIds(MochiWidgetLayoutStore.decode(settings.mochiWidgetLayoutJson).map { it.toUniversal() })
        }
        return defaultLayoutFor(edition)
    }

    fun hasUserSetWidgetsForEdition(settings: AppSettings, edition: AppEdition): Boolean {
        val map = decodeAllMap(settings.universalWidgetLayoutsJson)
        if (map.containsKey(edition.name)) {
            return map[edition.name].orEmpty().isNotEmpty()
        }
        if (edition == AppEdition.MOCHI && settings.mochiWidgetLayoutJson.isNotBlank()) {
            return MochiWidgetLayoutStore.decode(settings.mochiWidgetLayoutJson).isNotEmpty()
        }
        return false
    }

    fun encodeForEdition(
        settings: AppSettings,
        edition: AppEdition,
        items: List<UniversalWidgetInstance>
    ): AppSettings {
        val normalized = ensureUniqueIds(items)
        val nextMap = decodeAllMap(settings.universalWidgetLayoutsJson).toMutableMap()
        nextMap[edition.name] = normalized
        val nextUniversalJson = encodeAllMap(nextMap)
        val nextMochiJson = if (edition == AppEdition.MOCHI) {
            val mappedMochi = normalized.mapNotNull { it.toLegacyMochiOrNull() }
            if (mappedMochi.isNotEmpty()) MochiWidgetLayoutStore.encode(mappedMochi) else settings.mochiWidgetLayoutJson
        } else {
            settings.mochiWidgetLayoutJson
        }
        return settings.copy(
            universalWidgetLayoutsJson = nextUniversalJson,
            mochiWidgetLayoutJson = nextMochiJson
        )
    }

    fun ensureUniqueIds(items: List<UniversalWidgetInstance>): List<UniversalWidgetInstance> {
        val seen = HashSet<String>(items.size)
        return items.mapIndexed { idx, item ->
            if (item.id.isNotBlank() && seen.add(item.id)) {
                item
            } else {
                var candidate = "${item.id.ifBlank { "uw_${item.kind.name.lowercase()}" }}_$idx"
                while (!seen.add(candidate)) {
                    candidate = "${candidate}_x"
                }
                item.copy(id = candidate)
            }
        }
    }

    fun adaptResponsiveLayout(
        items: List<UniversalWidgetInstance>,
        availableColumns: Int = 2
    ): List<UniversalWidgetInstance> {
        val clampedCols = availableColumns.coerceAtLeast(1)
        return items.map { item ->
            if (item.size.columnSpan > clampedCols) {
                val fallback = item.kind.supportedSizes.firstOrNull { it.columnSpan <= clampedCols }
                    ?: UniversalWidgetSize.MEDIUM
                item.copy(size = fallback)
            } else {
                item
            }
        }
    }

    fun packWidgetGridRows(
        items: List<UniversalWidgetInstance>,
        maxColumns: Int = 2
    ): List<PackedWidgetRow> {
        val cols = maxColumns.coerceAtLeast(1)
        val rows = mutableListOf<PackedWidgetRow>()
        val pending = mutableListOf<UniversalWidgetInstance>()
        var spanAccum = 0
        var rowStart = 0
        items.forEachIndexed { idx, item ->
            val span = item.size.columnSpan.coerceIn(1, cols)
            if (spanAccum + span > cols && pending.isNotEmpty()) {
                rows += PackedWidgetRow(pending.toList(), rowStart)
                pending.clear()
                spanAccum = 0
                rowStart = idx
            }
            if (pending.isEmpty()) rowStart = idx
            pending += item
            spanAccum += span
            if (spanAccum >= cols) {
                rows += PackedWidgetRow(pending.toList(), rowStart)
                pending.clear()
                spanAccum = 0
            }
        }
        if (pending.isNotEmpty()) {
            rows += PackedWidgetRow(pending.toList(), rowStart)
        }
        return rows
    }

    fun forPlacement(
        items: List<UniversalWidgetInstance>,
        placement: UniversalWidgetPlacement
    ): List<UniversalWidgetInstance> = items.filter { it.placement == placement }

    fun reorder(
        items: List<UniversalWidgetInstance>,
        fromIndex: Int,
        toIndex: Int
    ): List<UniversalWidgetInstance> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return items
        }
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun reorderWithinPlacement(
        items: List<UniversalWidgetInstance>,
        placement: UniversalWidgetPlacement,
        fromSubIndex: Int,
        toSubIndex: Int
    ): List<UniversalWidgetInstance> {
        val indices = items.indices.filter { items[it].placement == placement }
        if (fromSubIndex !in indices.indices || toSubIndex !in indices.indices || fromSubIndex == toSubIndex) {
            return items
        }
        val fromGlobal = indices[fromSubIndex]
        val toGlobal = indices[toSubIndex]
        return reorder(items, fromGlobal, toGlobal)
    }

    fun moveWidgetById(
        items: List<UniversalWidgetInstance>,
        draggedId: String,
        targetId: String
    ): List<UniversalWidgetInstance> {
        if (draggedId == targetId) return items
        val fromIdx = items.indexOfFirst { it.id == draggedId }
        val toIdx = items.indexOfFirst { it.id == targetId }
        if (fromIdx < 0 || toIdx < 0) return items
        return reorder(items, fromIdx, toIdx)
    }

    fun resize(
        items: List<UniversalWidgetInstance>,
        id: String,
        targetSize: UniversalWidgetSize? = null
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) {
            val allowed = item.kind.supportedSizes
            val next = targetSize?.takeIf { it in allowed } ?: item.size.nextSize(allowed)
            item.copy(size = next)
        } else {
            item
        }
    }

    fun toggleMode(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(mode = item.mode.toggled()) else item
    }

    fun toggleOriginStyle(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(useOriginStyle = !item.useOriginStyle) else item
    }

    fun updateStyle(
        items: List<UniversalWidgetInstance>,
        id: String,
        transform: (UniversalWidgetStyleConfig) -> UniversalWidgetStyleConfig
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(style = transform(item.style)) else item
    }

    fun resetStyle(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(style = UniversalWidgetStyleConfig()) else item
    }

    fun setPlacement(
        items: List<UniversalWidgetInstance>,
        id: String,
        targetPlacement: UniversalWidgetPlacement
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(placement = targetPlacement) else item
    }

    fun replaceWidget(
        items: List<UniversalWidgetInstance>,
        id: String,
        newKind: UniversalWidgetKind,
        useOriginStyle: Boolean? = null
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) {
            val compatibleSize = if (item.size in newKind.supportedSizes) item.size else newKind.defaultSize
            item.copy(
                kind = newKind,
                size = compatibleSize,
                useOriginStyle = useOriginStyle ?: item.useOriginStyle
            )
        } else {
            item
        }
    }

    fun duplicateWidget(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> {
        val idx = items.indexOfFirst { it.id == id }
        if (idx < 0) return items
        val source = items[idx]
        val clone = source.copy(id = generateWidgetId(source.kind))
        val mutable = items.toMutableList()
        mutable.add(idx + 1, clone)
        return mutable
    }

    fun addWidget(
        items: List<UniversalWidgetInstance>,
        kind: UniversalWidgetKind,
        useOriginStyle: Boolean = true,
        placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
        size: UniversalWidgetSize = kind.defaultSize
    ): List<UniversalWidgetInstance> {
        val chosenSize = if (size in kind.supportedSizes) size else kind.defaultSize
        return items + UniversalWidgetInstance(
            id = generateWidgetId(kind),
            kind = kind,
            size = chosenSize,
            mode = UniversalWidgetMode.EXPANDED,
            useOriginStyle = useOriginStyle,
            placement = placement
        )
    }

    fun removeWidget(
        items: List<UniversalWidgetInstance>,
        id: String
    ): List<UniversalWidgetInstance> = items.filterNot { it.id == id }
}

internal fun MochiWidgetInstance.toUniversal(): UniversalWidgetInstance {
    val mappedKind = when (kind) {
        MochiWidgetKind.CONSISTENCY_RING -> UniversalWidgetKind.MOCHI_CONSISTENCY_RING
        MochiWidgetKind.WEEKLY_ACTIVITY -> UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY
        MochiWidgetKind.STREAK_FLAME -> UniversalWidgetKind.MOCHI_STREAK_FLAME
        MochiWidgetKind.TOP_PRIORITIES -> UniversalWidgetKind.MOCHI_TOP_PRIORITIES
        MochiWidgetKind.QUICK_FOCUS -> UniversalWidgetKind.MOCHI_QUICK_FOCUS
        MochiWidgetKind.DAILY_PROGRESS -> UniversalWidgetKind.MOCHI_DAILY_PROGRESS
        MochiWidgetKind.HYDRATION_PULSE -> UniversalWidgetKind.MOCHI_HYDRATION_PULSE
        MochiWidgetKind.UPCOMING_REMINDERS -> UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS
    }
    val mappedSize = when (size) {
        MochiWidgetSize.SMALL -> UniversalWidgetSize.SMALL
        MochiWidgetSize.MEDIUM -> UniversalWidgetSize.MEDIUM
        MochiWidgetSize.WIDE -> UniversalWidgetSize.WIDE
        MochiWidgetSize.LARGE -> UniversalWidgetSize.LARGE
    }
    val mappedMode = when (mode) {
        MochiWidgetMode.COMPACT -> UniversalWidgetMode.COMPACT
        MochiWidgetMode.EXPANDED -> UniversalWidgetMode.EXPANDED
    }
    return UniversalWidgetInstance(
        id = id,
        kind = mappedKind,
        size = mappedSize,
        mode = mappedMode,
        useOriginStyle = true
    )
}

internal fun UniversalWidgetInstance.toLegacyMochiOrNull(): MochiWidgetInstance? {
    val mappedKind = when (kind) {
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING -> MochiWidgetKind.CONSISTENCY_RING
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY -> MochiWidgetKind.WEEKLY_ACTIVITY
        UniversalWidgetKind.MOCHI_STREAK_FLAME -> MochiWidgetKind.STREAK_FLAME
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> MochiWidgetKind.TOP_PRIORITIES
        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> MochiWidgetKind.QUICK_FOCUS
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> MochiWidgetKind.DAILY_PROGRESS
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> MochiWidgetKind.HYDRATION_PULSE
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> MochiWidgetKind.UPCOMING_REMINDERS
        else -> return null
    }
    val mappedSize = when (size) {
        UniversalWidgetSize.SMALL -> MochiWidgetSize.SMALL
        UniversalWidgetSize.MEDIUM, UniversalWidgetSize.TALL -> MochiWidgetSize.MEDIUM
        UniversalWidgetSize.WIDE -> MochiWidgetSize.WIDE
        UniversalWidgetSize.LARGE, UniversalWidgetSize.EXPANDED -> MochiWidgetSize.LARGE
    }
    val mappedMode = when (mode) {
        UniversalWidgetMode.COMPACT -> MochiWidgetMode.COMPACT
        UniversalWidgetMode.EXPANDED -> MochiWidgetMode.EXPANDED
    }
    return MochiWidgetInstance(
        id = id,
        kind = mappedKind,
        size = mappedSize,
        mode = mappedMode
    )
}
