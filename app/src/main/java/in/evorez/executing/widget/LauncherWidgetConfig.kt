package `in`.evorez.executing.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSize
import `in`.evorez.executing.ui.components.widgets.WidgetOriginTheme
import kotlinx.serialization.Serializable

object LauncherWidgetPrivacyPolicy {
    /**
     * Resolves whether sensitive details (task/habit/goal/focus/tracker labels) must be hidden
     * on home-screen widgets. App Lock takes precedence over weaker global or per-widget overrides.
     */
    fun resolveHideDetails(
        config: LauncherWidgetConfig,
        settings: AppSettings
    ): Boolean {
        if (settings.appLockEnabled) return true
        return config.hideSensitiveOverride ?: settings.hideSensitiveWidgets
    }

    fun resolveJournalHideDetails(
        config: LauncherWidgetConfig,
        settings: AppSettings
    ): Boolean = resolveHideDetails(config, settings) || !settings.canShowJournalPreviews()
}

@Serializable
enum class LauncherWidgetSizeTier(
    val label: String,
    val gridLabel: String,
    val aspectRatio: Float,
    val previewDpSize: DpSize
) {
    COMPACT_2X1("Compact", "2×1", 2.0f, DpSize(132.dp, 68.dp)),
    SQUARE_2X2("Square", "2×2", 1.0f, DpSize(132.dp, 132.dp)),
    WIDE_4X1("Wide", "4×1", 3.6f, DpSize(276.dp, 76.dp)),
    STANDARD_4X2("Standard", "4×2", 1.95f, DpSize(276.dp, 142.dp)),
    TALL_2X4("Tall", "2×4", 0.54f, DpSize(138.dp, 254.dp)),
    EXPANDED_4X4("Expanded", "4×4", 1.04f, DpSize(276.dp, 266.dp));

    val isCompactCard: Boolean
        get() = this == COMPACT_2X1 || this == SQUARE_2X2

    val isFullWidthGalleryRow: Boolean
        get() = this == WIDE_4X1 || this == STANDARD_4X2 || this == EXPANDED_4X4

    fun toUniversalSize(): UniversalWidgetSize = when (this) {
        COMPACT_2X1 -> UniversalWidgetSize.SMALL
        SQUARE_2X2 -> UniversalWidgetSize.MEDIUM
        WIDE_4X1 -> UniversalWidgetSize.WIDE
        STANDARD_4X2 -> UniversalWidgetSize.LARGE
        TALL_2X4 -> UniversalWidgetSize.TALL
        EXPANDED_4X4 -> UniversalWidgetSize.EXPANDED
    }

    companion object {
        fun fromUniversalSize(size: UniversalWidgetSize): LauncherWidgetSizeTier = when (size) {
            UniversalWidgetSize.SMALL -> COMPACT_2X1
            UniversalWidgetSize.MEDIUM -> SQUARE_2X2
            UniversalWidgetSize.WIDE -> WIDE_4X1
            UniversalWidgetSize.LARGE -> STANDARD_4X2
            UniversalWidgetSize.TALL -> TALL_2X4
            UniversalWidgetSize.EXPANDED -> EXPANDED_4X4
        }

        fun resolveFromDpSize(size: DpSize, supported: List<LauncherWidgetSizeTier>): LauncherWidgetSizeTier {
            val w = size.width.value
            val h = size.height.value
            val ideal = when {
                w >= 210f && h >= 195f -> EXPANDED_4X4
                w < 190f && h >= 190f -> TALL_2X4
                w >= 210f && h >= 104f -> STANDARD_4X2
                w >= 210f -> WIDE_4X1
                h >= 104f -> SQUARE_2X2
                else -> COMPACT_2X1
            }
            if (ideal in supported) return ideal
            return supported.minByOrNull { tier ->
                val dw = (tier.previewDpSize.width.value - w)
                val dh = (tier.previewDpSize.height.value - h)
                dw * dw + dh * dh
            } ?: ideal
        }
    }
}

enum class LauncherGalleryCategory(val label: String) {
    RECOMMENDED("Recommended"),
    TODAY("Today"),
    HABITS("Habits"),
    FOCUS("Focus"),
    CALENDAR("Calendar"),
    PROGRESS("Progress"),
    PERSONAL_TRACKERS("Personal Trackers"),
    GOALS("Goals"),
    STREAKS_REWARDS("Streaks & Rewards"),
    QUICK_ACTIONS("Quick Actions"),
    FAVORITES("Favorites")
}

enum class LauncherQuickActionOption(
    val id: String,
    val shortLabel: String,
    val route: String
) {
    ADD_TASK("ADD_TASK", "Add Task", "add_task"),
    START_FOCUS("FOCUS", "Focus", "focus"),
    LOG_WATER("WATER", "+Water", "trackers/water"),
    OPEN_JOURNAL("JOURNAL", "Journal", "journal"),
    OPEN_CALENDAR("CALENDAR", "Calendar", "calendar");

    companion object {
        val DEFAULT_IDS = listOf(ADD_TASK.id, START_FOCUS.id, LOG_WATER.id, OPEN_JOURNAL.id)
        fun fromId(id: String): LauncherQuickActionOption? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

enum class LauncherTrackerOption(
    val key: String,
    val label: String,
    val defaultUnit: String
) {
    WATER("water", "Hydration", "L"),
    MOOD("mood", "Mood", ""),
    SLEEP("sleep", "Sleep", "hrs"),
    ENERGY("energy", "Energy", "/5");

    companion object {
        fun fromKey(key: String?): LauncherTrackerOption =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: WATER
    }
}

enum class LauncherWidgetAppearanceMode(val key: String, val label: String) {
    FOLLOW_APP("FOLLOW_APP", "Follow App"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromKey(key: String?): LauncherWidgetAppearanceMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOLLOW_APP
    }
}

enum class LauncherWidgetOpacityPreset(val label: String, val opacity: Float) {
    SOLID("Solid", 1.0f),
    TRANSLUCENT("Translucent", 0.72f),
    TRANSPARENT("Fully Transparent", 0.0f);

    companion object {
        fun nearestFor(opacity: Float): LauncherWidgetOpacityPreset = when {
            opacity <= 0.05f -> TRANSPARENT
            opacity >= 0.96f -> SOLID
            else -> TRANSLUCENT
        }
    }
}

enum class LauncherWidgetForegroundContrast(val key: String, val label: String) {
    AUTO("AUTO", "Auto"),
    LIGHT_TEXT("LIGHT_TEXT", "Light Text"),
    DARK_TEXT("DARK_TEXT", "Dark Text");

    companion object {
        fun fromKey(key: String?): LauncherWidgetForegroundContrast =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO
    }
}

enum class LauncherWidgetForegroundColorOption(
    val key: String,
    val label: String,
    val colorArgb: Long?
) {
    AUTO("AUTO", "Auto", null),
    PURE_WHITE("WHITE", "White", 0xFFFFFFFF),
    SOFT_CREAM("CREAM", "Cream", 0xFFFDF3E7),
    SLATE_INK("SLATE", "Ink", 0xFF141B26),
    CHARCOAL("CHARCOAL", "Charcoal", 0xFF22252A),
    ACCENT("ACCENT", "Accent", null);

    companion object {
        fun fromKey(key: String?): LauncherWidgetForegroundColorOption =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO
    }
}

enum class LauncherWidgetContentAlignment(val key: String, val label: String) {
    START("START", "Left"),
    CENTER("CENTER", "Centered");

    companion object {
        fun fromKey(key: String?): LauncherWidgetContentAlignment =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: START
    }
}

enum class LauncherWidgetContentDensity(val key: String, val label: String) {
    AUTO("AUTO", "Auto"),
    COMPACT("COMPACT", "Compact"),
    DETAILED("DETAILED", "Detailed");

    companion object {
        fun fromKey(key: String?): LauncherWidgetContentDensity =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO
    }
}

enum class LauncherWidgetDataSource(val key: String, val label: String) {
    ALL("ALL", "All Active"),
    TOP_THREE("TOP_THREE", "Top 3 Priorities"),
    TIMED("TIMED", "Scheduled Only"),
    PENDING_FIRST("PENDING_FIRST", "Pending First");

    companion object {
        fun fromKey(key: String?): LauncherWidgetDataSource =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ALL
    }
}

@Serializable
data class LauncherWidgetConfig(
    val kind: UniversalWidgetKind,
    val themeKey: String = LauncherWidgetBindingStore.THEME_ORIGIN,
    val appearanceMode: String = LauncherWidgetAppearanceMode.FOLLOW_APP.key,
    val backgroundOpacity: Float = 1.0f,
    val accentKey: String = ACCENT_EDITION_DEFAULT,
    val cornerRadiusDp: Int = -1, // -1 uses edition default
    val showBorder: Boolean = true,
    val contentDensity: String = LauncherWidgetContentDensity.AUTO.key,
    val showTitle: Boolean = true,
    val showSecondaryInfo: Boolean = true,
    val minimalMode: Boolean = false,
    val foregroundContrast: String = LauncherWidgetForegroundContrast.AUTO.key,
    val foregroundColorKey: String = LauncherWidgetForegroundColorOption.AUTO.key,
    val contentAlignment: String = LauncherWidgetContentAlignment.START.key,
    val dataSource: String = LauncherWidgetDataSource.ALL.key,
    val selectedGoalId: Long? = null,
    val selectedTrackerKey: String? = null,
    val selectedQuickActions: List<String> = LauncherQuickActionOption.DEFAULT_IDS,
    val hideSensitiveOverride: Boolean? = null,
    /** P4 heatmap #30: 0 = auto (follows widget width), otherwise 12 / 26 / 52 weeks. */
    val heatmapRangeWeeks: Int = 0,
    /** P4 heatmap #30: [LauncherHeatmapPalette] key. */
    val heatmapPaletteKey: String = LauncherHeatmapPalette.ACCENT.key,
    /** P4 heatmap #30: null = overall discipline; otherwise a single habit's completion grid. */
    val heatmapHabitId: Long? = null
) {
    val isFullyTransparent: Boolean
        get() = backgroundOpacity <= 0.02f

    fun normalized(): LauncherWidgetConfig {
        val spec = LauncherWidgetMetadata.specFor(kind)
        val clampedOpacity = backgroundOpacity.coerceIn(0.0f, 1.0f)
        val clampedRadius = if (cornerRadiusDp < 0) -1 else cornerRadiusDp.coerceIn(8, 28)
        val validActions = selectedQuickActions
            .mapNotNull { LauncherQuickActionOption.fromId(it)?.id }
            .distinct()
            .ifEmpty { LauncherQuickActionOption.DEFAULT_IDS }
            .take(5)
        val validTracker = if (spec.supportsTrackerPicker) {
            LauncherTrackerOption.fromKey(selectedTrackerKey).key
        } else {
            selectedTrackerKey
        }
        return copy(
            backgroundOpacity = clampedOpacity,
            cornerRadiusDp = clampedRadius,
            appearanceMode = LauncherWidgetAppearanceMode.fromKey(appearanceMode).key,
            contentDensity = LauncherWidgetContentDensity.fromKey(contentDensity).key,
            foregroundContrast = LauncherWidgetForegroundContrast.fromKey(foregroundContrast).key,
            foregroundColorKey = LauncherWidgetForegroundColorOption.fromKey(foregroundColorKey).key,
            contentAlignment = LauncherWidgetContentAlignment.fromKey(contentAlignment).key,
            dataSource = LauncherWidgetDataSource.fromKey(dataSource).key,
            selectedQuickActions = validActions,
            selectedTrackerKey = validTracker,
            heatmapRangeWeeks = LauncherHeatmapRange.normalizeWeeks(heatmapRangeWeeks),
            heatmapPaletteKey = LauncherHeatmapPalette.fromKey(heatmapPaletteKey).key
        )
    }

    companion object {
        const val ACCENT_EDITION_DEFAULT = "EDITION_DEFAULT"

        fun defaultFor(
            kind: UniversalWidgetKind,
            themeKey: String = LauncherWidgetBindingStore.THEME_ORIGIN
        ): LauncherWidgetConfig = LauncherWidgetConfig(
            kind = kind,
            themeKey = themeKey,
            selectedTrackerKey = if (kind == UniversalWidgetKind.MOCHI_HYDRATION_PULSE) {
                LauncherTrackerOption.WATER.key
            } else {
                null
            }
        )
    }
}

/**
 * P4 — Discipline Heatmap (#30) options. Kept as its own model so the widget config, the in-app
 * gallery and the launcher renderer all read the same values.
 */
@Serializable
enum class LauncherHeatmapPalette(val key: String, val label: String) {
    ACCENT("accent", "Sapphire accent"),
    GREEN("green", "Contribution green"),
    MONO("mono", "High contrast mono");

    companion object {
        fun fromKey(key: String?): LauncherHeatmapPalette =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ACCENT
    }
}

enum class LauncherHeatmapRange(val weeks: Int, val label: String) {
    AUTO(0, "Auto (fit width)"),
    W12(12, "12 weeks"),
    W26(26, "26 weeks"),
    W52(52, "52 weeks");

    companion object {
        fun normalizeWeeks(weeks: Int): Int = when {
            weeks <= 0 -> 0
            weeks <= 12 -> 12
            weeks <= 26 -> 26
            else -> 52
        }

        /** Resolves the concrete column count, falling back to a width-appropriate density. */
        fun resolveWeeks(configuredWeeks: Int, availableWidthDp: Int): Int {
            if (configuredWeeks > 0) return normalizeWeeks(configuredWeeks)
            return when {
                availableWidthDp >= 300 -> 26
                availableWidthDp >= 220 -> 12
                else -> 8
            }
        }
    }
}

/**
 * Pure calendar math for the GitHub-style contribution grid used by widget #30 and the Insights
 * heatmap, so the two can never disagree about which day a cell represents.
 *
 * Columns are ISO weeks (Monday → Sunday); the last column always contains [today].
 */
object DisciplineHeatmapGrid {

    /** Weekday index used for the rows: Monday = 0 … Sunday = 6. */
    fun rowIndexFor(date: java.time.LocalDate): Int = date.dayOfWeek.value - 1

    /**
     * Dates for a grid of [weeks] columns × 7 rows, column-major (index = column * 7 + row),
     * ending with the week that contains [today] — future days of the current week are included and
     * must render as "empty", exactly like GitHub.
     */
    fun datesFor(
        today: java.time.LocalDate,
        weeks: Int
    ): List<java.time.LocalDate> {
        val safeWeeks = weeks.coerceIn(1, 53)
        val lastMonday = today.minusDays(rowIndexFor(today).toLong())
        val firstMonday = lastMonday.minusWeeks((safeWeeks - 1).toLong())
        return (0 until safeWeeks).flatMap { column ->
            val weekStart = firstMonday.plusWeeks(column.toLong())
            (0 until 7).map { row -> weekStart.plusDays(row.toLong()) }
        }
    }
}

data class LauncherWidgetSpec(
    val kind: UniversalWidgetKind,
    val displayTitle: String,
    val shortSummary: String,
    val categories: Set<LauncherGalleryCategory>,
    val defaultSize: LauncherWidgetSizeTier,
    val supportedSizes: List<LauncherWidgetSizeTier>,
    val isRecommended: Boolean = false,
    val supportsDataSource: Boolean = false,
    val supportsGoalPicker: Boolean = false,
    val supportsTrackerPicker: Boolean = false,
    val supportsQuickActionsPicker: Boolean = false,
    val supportsDensity: Boolean = true,
    val supportsTitleToggle: Boolean = true,
    val supportsBorderToggle: Boolean = true,
    val supportsCornerRadius: Boolean = true,
    val supportsAlignment: Boolean = true,
    val supportsPrivacyOverride: Boolean = false
)
