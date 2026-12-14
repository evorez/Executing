package com.evorez.executing.ui.screens.mochi

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class MochiTab(val label: String) {
    HABITS("Habits"),
    PLAN("Plan"),
    STATUS("Status"),
    FOCUS("Focus"),
    PROFILE("Profile")
}

@Serializable
enum class MochiWidgetKind(
    val title: String,
    val description: String,
    val defaultSize: MochiWidgetSize = MochiWidgetSize.WIDE
) {
    CONSISTENCY_RING(
        title = "Consistency Target",
        description = "Daily & weekly consistency score with 3D bullseye",
        defaultSize = MochiWidgetSize.WIDE
    ),
    WEEKLY_ACTIVITY(
        title = "Weekly Activity",
        description = "7-day soft 3D bar chart of completion momentum",
        defaultSize = MochiWidgetSize.WIDE
    ),
    STREAK_FLAME(
        title = "Streak Flame",
        description = "Current active habit streak & best milestone",
        defaultSize = MochiWidgetSize.MEDIUM
    ),
    TOP_PRIORITIES(
        title = "Top Priorities",
        description = "Starred high-leverage habits with quick checkoff",
        defaultSize = MochiWidgetSize.WIDE
    ),
    QUICK_FOCUS(
        title = "Quick Focus Timer",
        description = "Launch or monitor your Pomodoro focus sprint",
        defaultSize = MochiWidgetSize.MEDIUM
    ),
    DAILY_PROGRESS(
        title = "Progress Meter",
        description = "Real-time daily completion count & elastic bar",
        defaultSize = MochiWidgetSize.WIDE
    ),
    HYDRATION_PULSE(
        title = "Water & Trackers",
        description = "Quick daily tracker logging & wellness check",
        defaultSize = MochiWidgetSize.MEDIUM
    ),
    UPCOMING_REMINDERS(
        title = "Upcoming Reminders",
        description = "Next scheduled habits with alarm/reminder times",
        defaultSize = MochiWidgetSize.WIDE
    )
}

@Serializable
enum class MochiWidgetSize(val label: String, val columnSpan: Int, val minHeightDp: Int) {
    SMALL("Small", 1, 108),
    MEDIUM("Medium", 1, 140),
    WIDE("Wide", 2, 134),
    LARGE("Large", 2, 184);

    fun nextSize(): MochiWidgetSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> WIDE
        WIDE -> LARGE
        LARGE -> SMALL
    }
}

@Serializable
enum class MochiWidgetMode(val label: String) {
    COMPACT("Compact"),
    EXPANDED("Expanded");

    fun toggled(): MochiWidgetMode = if (this == COMPACT) EXPANDED else COMPACT
}

@Serializable
data class MochiWidgetInstance(
    val id: String,
    val kind: MochiWidgetKind,
    val size: MochiWidgetSize = kind.defaultSize,
    val mode: MochiWidgetMode = MochiWidgetMode.EXPANDED
)

object MochiWidgetLayoutStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultLayout(): List<MochiWidgetInstance> = listOf(
        MochiWidgetInstance(
            id = "w_consistency",
            kind = MochiWidgetKind.CONSISTENCY_RING,
            size = MochiWidgetSize.WIDE,
            mode = MochiWidgetMode.EXPANDED
        ),
        MochiWidgetInstance(
            id = "w_streak",
            kind = MochiWidgetKind.STREAK_FLAME,
            size = MochiWidgetSize.MEDIUM,
            mode = MochiWidgetMode.COMPACT
        ),
        MochiWidgetInstance(
            id = "w_focus",
            kind = MochiWidgetKind.QUICK_FOCUS,
            size = MochiWidgetSize.MEDIUM,
            mode = MochiWidgetMode.COMPACT
        ),
        MochiWidgetInstance(
            id = "w_weekly",
            kind = MochiWidgetKind.WEEKLY_ACTIVITY,
            size = MochiWidgetSize.WIDE,
            mode = MochiWidgetMode.EXPANDED
        )
    )

    fun decode(raw: String?): List<MochiWidgetInstance> {
        if (raw.isNullOrBlank()) return defaultLayout()
        return runCatching {
            val decoded = json.decodeFromString<List<MochiWidgetInstance>>(raw)
            decoded.ifEmpty { defaultLayout() }
        }.getOrElse { defaultLayout() }
    }

    fun encode(items: List<MochiWidgetInstance>): String =
        runCatching { json.encodeToString(items) }.getOrDefault("")

    fun reorder(
        items: List<MochiWidgetInstance>,
        fromIndex: Int,
        toIndex: Int
    ): List<MochiWidgetInstance> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return items
        }
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun resize(
        items: List<MochiWidgetInstance>,
        id: String,
        targetSize: MochiWidgetSize? = null
    ): List<MochiWidgetInstance> = items.map { item ->
        if (item.id == id) {
            item.copy(size = targetSize ?: item.size.nextSize())
        } else {
            item
        }
    }

    fun toggleMode(
        items: List<MochiWidgetInstance>,
        id: String
    ): List<MochiWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(mode = item.mode.toggled()) else item
    }

    fun addWidget(
        items: List<MochiWidgetInstance>,
        kind: MochiWidgetKind
    ): List<MochiWidgetInstance> {
        val uniqueId = "w_${kind.name.lowercase()}_${items.size + 1}_${System.currentTimeMillis() % 10000}"
        return items + MochiWidgetInstance(
            id = uniqueId,
            kind = kind,
            size = kind.defaultSize,
            mode = MochiWidgetMode.EXPANDED
        )
    }

    fun removeWidget(
        items: List<MochiWidgetInstance>,
        id: String
    ): List<MochiWidgetInstance> = items.filterNot { it.id == id }
}
