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

@Serializable
enum class WidgetOriginTheme(val label: String, val edition: AppEdition) {
    AURA("Aura", AppEdition.AURA),
    MOCHI("Mochi", AppEdition.MOCHI),
    VERTEX("Vertex", AppEdition.VERTEX),
    NEON("Neon", AppEdition.NEON),
    LUMINA("Lumina", AppEdition.LUMINA),
    VANGUARD("Vanguard", AppEdition.VANGUARD),
    IRON_REALM("Iron Realm", AppEdition.IRON_REALM),
    CLASSIC("Classic", AppEdition.CLASSIC)
}

@Serializable
enum class UniversalWidgetSize(val label: String, val columnSpan: Int, val minHeightDp: Int) {
    SMALL("Small", 1, 108),
    MEDIUM("Medium", 1, 140),
    WIDE("Wide", 2, 134),
    LARGE("Large", 2, 186);

    fun nextSize(): UniversalWidgetSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> WIDE
        WIDE -> LARGE
        LARGE -> SMALL
    }
}

@Serializable
enum class UniversalWidgetMode(val label: String) {
    COMPACT("Compact"),
    EXPANDED("Expanded");

    fun toggled(): UniversalWidgetMode = if (this == COMPACT) EXPANDED else COMPACT
}

@Serializable
enum class UniversalWidgetPlacement(val label: String, val shortLabel: String) {
    HOME_TOP("Home · Top", "Home Top"),
    HOME_MIDDLE("Home · Between UI", "Home Mid"),
    HOME_BOTTOM("Home · Dashboard", "Home"),
    HABITS_TOP("Habits / Tasks Tab", "Habits"),
    PLANNER_TOP("Planner / Calendar Tab", "Planner"),
    INSIGHTS_TOP("Insights / Stats Tab", "Insights");

    fun nextPlacement(): UniversalWidgetPlacement {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Serializable
enum class UniversalWidgetKind(
    val title: String,
    val description: String,
    val origin: WidgetOriginTheme,
    val defaultSize: UniversalWidgetSize = UniversalWidgetSize.WIDE
) {
    // Aura widgets
    AURA_EXECUTION_SCORE(
        title = "Aura Execution Score",
        description = "0–100 score card with weekly delta pill & frosted gradient meter",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    AURA_STAT_TRIO(
        title = "Aura Stat Trio",
        description = "Streak, 30-day consistency & today completion pills",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    AURA_TOP_PRIORITIES(
        title = "Aura Priorities",
        description = "Top 3 pinned habits & today tasks with live checkoff",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.LARGE
    ),
    AURA_FOCUS_DISCIPLINE(
        title = "Focus & Discipline",
        description = "Quick Pomodoro launch & strict discipline mode toggle",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    AURA_MULTI_DAY_TIMELINE(
        title = "Multi-Day Timeline",
        description = "Vertical multi-day spine with daily tasks, completed toggle & quick add",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.LARGE
    ),
    AURA_HOURLY_PLANNER_TIMELINE(
        title = "Hourly Capsule Timeline",
        description = "Time-blocked capsule spine with duration blocks, gaps & live time",
        origin = WidgetOriginTheme.AURA,
        defaultSize = UniversalWidgetSize.LARGE
    ),

    // Mochi widgets
    MOCHI_CONSISTENCY_RING(
        title = "Consistency Target",
        description = "Daily & weekly consistency score with 3D bullseye target",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    MOCHI_WEEKLY_ACTIVITY(
        title = "Weekly Activity",
        description = "7-day soft 3D bar chart of completion momentum",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    MOCHI_STREAK_FLAME(
        title = "Streak Flame",
        description = "Current active habit streak & best milestone",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    MOCHI_TOP_PRIORITIES(
        title = "Mochi Priorities",
        description = "Starred high-leverage habits with quick 3D checkmarks",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    MOCHI_QUICK_FOCUS(
        title = "Quick Focus Timer",
        description = "Launch or monitor your Pomodoro focus sprint",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    MOCHI_DAILY_PROGRESS(
        title = "Progress Meter",
        description = "Real-time daily completion count & elastic bar",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    MOCHI_HYDRATION_PULSE(
        title = "Water & Trackers",
        description = "Quick daily hydration logging & wellness check",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    MOCHI_UPCOMING_REMINDERS(
        title = "Upcoming Reminders",
        description = "Next scheduled habits with alarm/reminder times",
        origin = WidgetOriginTheme.MOCHI,
        defaultSize = UniversalWidgetSize.WIDE
    ),

    // Vertex widgets
    VERTEX_EXECUTION_SCORE(
        title = "Vertex Score Pulse",
        description = "Tactical execution score with 7-day sparkline bars",
        origin = WidgetOriginTheme.VERTEX,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    VERTEX_HERO_RING(
        title = "Target Lock Ring",
        description = "Precision completion ring with remaining count & streak",
        origin = WidgetOriginTheme.VERTEX,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    VERTEX_WEEK_STRIP(
        title = "Tactical Week Strip",
        description = "Mon–Sun completion status capsules at a glance",
        origin = WidgetOriginTheme.VERTEX,
        defaultSize = UniversalWidgetSize.WIDE
    ),

    // Neon widgets
    NEON_PROGRESS_BENTO(
        title = "Overdrive Ring",
        description = "Cyberpunk luminous completion ring & daily percentage",
        origin = WidgetOriginTheme.NEON,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    NEON_TELEMETRY_STACK(
        title = "Cyber Telemetry",
        description = "Live Score, Streak & Done telemetry readout",
        origin = WidgetOriginTheme.NEON,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    NEON_WEEK_MATRIX(
        title = "Neon Week Matrix",
        description = "7-day cyber completion matrix with glow indicators",
        origin = WidgetOriginTheme.NEON,
        defaultSize = UniversalWidgetSize.WIDE
    ),

    // Lumina widgets
    LUMINA_ENERGY_CURVE(
        title = "Energy Wave",
        description = "Smooth luminous weekly momentum Bezier wave",
        origin = WidgetOriginTheme.LUMINA,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    LUMINA_BEST_TIME(
        title = "Peak Window",
        description = "Your optimal execution window across the day",
        origin = WidgetOriginTheme.LUMINA,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),
    LUMINA_SUNRISE_RING(
        title = "Sunrise Completion",
        description = "Pastel sunrise completion ring & daily summary",
        origin = WidgetOriginTheme.LUMINA,
        defaultSize = UniversalWidgetSize.WIDE
    ),

    // Vanguard widgets
    VANGUARD_HERO_STATS(
        title = "Vanguard Hero Stats",
        description = "Comic-panel consistency percentage & active streak readout",
        origin = WidgetOriginTheme.VANGUARD,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    VANGUARD_WEEKLY_BARS(
        title = "Vanguard Weekly Bars",
        description = "7-day ink-outlined comic bar chart of execution momentum",
        origin = WidgetOriginTheme.VANGUARD,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    VANGUARD_FOCUS_MISSION(
        title = "Vanguard Focus Mission",
        description = "Launch a Pomodoro mission sprint in comic style",
        origin = WidgetOriginTheme.VANGUARD,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),

    // Iron Realm widgets
    IRON_REALM_QUEST_PROGRESS(
        title = "Realm Quest Progress",
        description = "Engraved antique-gold weekly completion progress bar",
        origin = WidgetOriginTheme.IRON_REALM,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    IRON_REALM_WEEKLY_ACTIVITY(
        title = "Realm Weekly Activity",
        description = "7-day burnished antique-gold bar chart of quest momentum",
        origin = WidgetOriginTheme.IRON_REALM,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    IRON_REALM_FOCUS_VIGIL(
        title = "Focus Vigil",
        description = "Launch a deep-work Pomodoro vigil in engraved iron style",
        origin = WidgetOriginTheme.IRON_REALM,
        defaultSize = UniversalWidgetSize.MEDIUM
    ),

    // Classic widgets
    CLASSIC_QUICK_ACTIONS(
        title = "Quick Actions",
        description = "Fast-tap shortcuts for Focus, Habits, Goals & Water",
        origin = WidgetOriginTheme.CLASSIC,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    CLASSIC_MONTHLY_CONSISTENCY(
        title = "Monthly Consistency",
        description = "30-day execution rate, streak & completion totals",
        origin = WidgetOriginTheme.CLASSIC,
        defaultSize = UniversalWidgetSize.WIDE
    ),
    CLASSIC_TODAY_INTENTION(
        title = "Today's Intention",
        description = "Daily intention statement & grounding mantra",
        origin = WidgetOriginTheme.CLASSIC,
        defaultSize = UniversalWidgetSize.WIDE
    )
}

@Serializable
data class UniversalWidgetInstance(
    val id: String,
    val kind: UniversalWidgetKind,
    val size: UniversalWidgetSize = kind.defaultSize,
    val mode: UniversalWidgetMode = UniversalWidgetMode.EXPANDED,
    val useOriginStyle: Boolean = true,
    val placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM
)

object UniversalWidgetLayoutStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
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
        AppEdition.VANGUARD -> listOf(
            UniversalWidgetInstance("van_hero", UniversalWidgetKind.VANGUARD_HERO_STATS, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("van_focus", UniversalWidgetKind.VANGUARD_FOCUS_MISSION, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("van_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.IRON_REALM -> listOf(
            UniversalWidgetInstance("ir_progress", UniversalWidgetKind.IRON_REALM_QUEST_PROGRESS, UniversalWidgetSize.WIDE, UniversalWidgetMode.EXPANDED, useOriginStyle = false),
            UniversalWidgetInstance("ir_focus", UniversalWidgetKind.IRON_REALM_FOCUS_VIGIL, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("ir_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
        AppEdition.CLASSIC -> listOf(
            UniversalWidgetInstance("cls_weekly", UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY, UniversalWidgetSize.WIDE, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_water", UniversalWidgetKind.MOCHI_HYDRATION_PULSE, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false),
            UniversalWidgetInstance("cls_focus", UniversalWidgetKind.MOCHI_QUICK_FOCUS, UniversalWidgetSize.MEDIUM, UniversalWidgetMode.COMPACT, useOriginStyle = false)
        )
    }

    fun decodeAllMap(raw: String?): Map<String, List<UniversalWidgetInstance>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<UniversalWidgetInstance>>>(raw)
        }.getOrElse { emptyMap() }
    }

    fun encodeAllMap(map: Map<String, List<UniversalWidgetInstance>>): String =
        runCatching { json.encodeToString(map) }.getOrDefault("")

    fun decodeForEdition(settings: AppSettings, edition: AppEdition): List<UniversalWidgetInstance> {
        val map = decodeAllMap(settings.universalWidgetLayoutsJson)
        val stored = map[edition.name]
        if (stored != null) return stored
        if (edition == AppEdition.MOCHI && settings.mochiWidgetLayoutJson.isNotBlank()) {
            return MochiWidgetLayoutStore.decode(settings.mochiWidgetLayoutJson).map { it.toUniversal() }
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
        val nextMap = decodeAllMap(settings.universalWidgetLayoutsJson).toMutableMap()
        nextMap[edition.name] = items
        val nextUniversalJson = encodeAllMap(nextMap)
        val nextMochiJson = if (edition == AppEdition.MOCHI) {
            val mappedMochi = items.mapNotNull { it.toLegacyMochiOrNull() }
            if (mappedMochi.isNotEmpty()) MochiWidgetLayoutStore.encode(mappedMochi) else settings.mochiWidgetLayoutJson
        } else {
            settings.mochiWidgetLayoutJson
        }
        return settings.copy(
            universalWidgetLayoutsJson = nextUniversalJson,
            mochiWidgetLayoutJson = nextMochiJson
        )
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

    fun resize(
        items: List<UniversalWidgetInstance>,
        id: String,
        targetSize: UniversalWidgetSize? = null
    ): List<UniversalWidgetInstance> = items.map { item ->
        if (item.id == id) item.copy(size = targetSize ?: item.size.nextSize()) else item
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
            item.copy(
                kind = newKind,
                size = newKind.defaultSize,
                useOriginStyle = useOriginStyle ?: item.useOriginStyle
            )
        } else {
            item
        }
    }

    fun addWidget(
        items: List<UniversalWidgetInstance>,
        kind: UniversalWidgetKind,
        useOriginStyle: Boolean = true,
        placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM
    ): List<UniversalWidgetInstance> {
        val uniqueId = "uw_${kind.name.lowercase()}_${items.size + 1}_${System.currentTimeMillis() % 100000}"
        return items + UniversalWidgetInstance(
            id = uniqueId,
            kind = kind,
            size = kind.defaultSize,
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

private fun MochiWidgetInstance.toUniversal(): UniversalWidgetInstance {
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

private fun UniversalWidgetInstance.toLegacyMochiOrNull(): MochiWidgetInstance? {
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
        UniversalWidgetSize.MEDIUM -> MochiWidgetSize.MEDIUM
        UniversalWidgetSize.WIDE -> MochiWidgetSize.WIDE
        UniversalWidgetSize.LARGE -> MochiWidgetSize.LARGE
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
