package `in`.evorez.executing.domain.model

import `in`.evorez.executing.domain.engine.EntitlementState
import kotlinx.serialization.Serializable

@Serializable
enum class DiaryWeatherOption(val code: String, val emoji: String, val label: String) {
    NONE("", "", "None"),
    SUNNY("SUNNY", "☀️", "Sunny"),
    CLOUDY("CLOUDY", "⛅", "Cloudy"),
    RAINY("RAINY", "🌧️", "Rainy"),
    STORMY("STORMY", "⛈️", "Stormy"),
    SNOWY("SNOWY", "❄️", "Snowy"),
    WINDY("WINDY", "🍃", "Breezy"),
    NIGHT("NIGHT", "🌙", "Starry Night");

    companion object {
        fun fromCode(code: String?): DiaryWeatherOption =
            entries.firstOrNull { it.code.equals(code.orEmpty(), ignoreCase = true) } ?: NONE
    }
}

@Serializable
enum class DiarySketchTool(val label: String, val isPremium: Boolean = false) {
    PEN("Pen", false),
    PENCIL("Pencil", false),
    HIGHLIGHTER("Highlighter", true),
    ERASER("Eraser", false)
}

@Serializable
data class DiaryStrokePoint(
    val x: Float,
    val y: Float,
    val p: Float = 1.0f
)

@Serializable
data class DiaryStroke(
    val tool: DiarySketchTool = DiarySketchTool.PEN,
    val colorHex: Long = 0xFF1B1C20,
    val strokeWidthFraction: Float = 0.006f,
    val opacity: Float = 1.0f,
    val points: List<DiaryStrokePoint> = emptyList()
)

enum class DiaryStickerCategory(val label: String) {
    EMOTIONS("Emotions"),
    PRODUCTIVITY("Productivity"),
    NATURE("Nature"),
    FLOWERS("Flowers"),
    STARS("Stars"),
    WEATHER("Weather"),
    COFFEE("Coffee"),
    STUDY("Study"),
    TRAVEL("Travel"),
    FITNESS("Fitness"),
    HEARTS("Hearts"),
    MINIMAL_STATIONERY("Minimal Stationery")
}

enum class DiaryDecorationKind(val label: String) {
    STICKER("Sticker"),
    WASHI_TAPE("Washi Tape"),
    STICKY_NOTE("Sticky Note"),
    PAPER_CLIP("Paper Clip"),
    CORNER("Decorative Corner"),
    DATE_STAMP("Date Stamp")
}

data class DiaryStickerItem(
    val key: String,
    val category: DiaryStickerCategory,
    val glyph: String,
    val label: String,
    val tintHex: Long,
    val isPremium: Boolean = true
)

data class DiaryStationeryPreset(
    val key: String,
    val kind: DiaryDecorationKind,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val isPremium: Boolean = true
)

object DiaryStickerCatalog {
    val STICKERS: List<DiaryStickerItem> = listOf(
        // Emotions
        DiaryStickerItem("emo_peace", DiaryStickerCategory.EMOTIONS, "😌", "Calm", 0xFFF59E0B, false),
        DiaryStickerItem("emo_joy", DiaryStickerCategory.EMOTIONS, "✨", "Radiant", 0xFFEAB308, false),
        DiaryStickerItem("emo_reflect", DiaryStickerCategory.EMOTIONS, "🪞", "Reflective", 0xFF6366F1, true),
        DiaryStickerItem("emo_grateful", DiaryStickerCategory.EMOTIONS, "🙏", "Grateful", 0xFFEC4899, false),
        // Productivity
        DiaryStickerItem("prod_check", DiaryStickerCategory.PRODUCTIVITY, "☑️", "Done", 0xFF10B981, false),
        DiaryStickerItem("prod_focus", DiaryStickerCategory.PRODUCTIVITY, "🎯", "Focus", 0xFFEF4444, true),
        DiaryStickerItem("prod_hourglass", DiaryStickerCategory.PRODUCTIVITY, "⏳", "Deep Work", 0xFF0EA5E9, true),
        DiaryStickerItem("prod_spark", DiaryStickerCategory.PRODUCTIVITY, "⚡", "Momentum", 0xFFF97316, true),
        // Nature
        DiaryStickerItem("nat_leaf", DiaryStickerCategory.NATURE, "🌿", "Fern", 0xFF22C55E, true),
        DiaryStickerItem("nat_pine", DiaryStickerCategory.NATURE, "🌲", "Pine", 0xFF15803D, true),
        DiaryStickerItem("nat_mountain", DiaryStickerCategory.NATURE, "🏔️", "Summit", 0xFF64748B, true),
        // Flowers
        DiaryStickerItem("flw_sakura", DiaryStickerCategory.FLOWERS, "🌸", "Sakura", 0xFFF472B6, true),
        DiaryStickerItem("flw_lavender", DiaryStickerCategory.FLOWERS, "🪻", "Lavender", 0xFF8B5CF6, true),
        DiaryStickerItem("flw_sunflower", DiaryStickerCategory.FLOWERS, "🌻", "Sunflower", 0xFFFACC15, true),
        // Stars
        DiaryStickerItem("str_star", DiaryStickerCategory.STARS, "⭐", "Gold Star", 0xFFEAB308, false),
        DiaryStickerItem("str_crescent", DiaryStickerCategory.STARS, "🌙", "Crescent", 0xFFFCD34D, true),
        DiaryStickerItem("str_constellation", DiaryStickerCategory.STARS, "💫", "Orbit", 0xFF818CF8, true),
        // Weather
        DiaryStickerItem("wth_sun", DiaryStickerCategory.WEATHER, "☀️", "Sunbeam", 0xFFF59E0B, true),
        DiaryStickerItem("wth_rain", DiaryStickerCategory.WEATHER, "🌧️", "Raindrop", 0xFF38BDF8, true),
        DiaryStickerItem("wth_rainbow", DiaryStickerCategory.WEATHER, "🌈", "After Rain", 0xFFEC4899, true),
        // Coffee
        DiaryStickerItem("cof_cup", DiaryStickerCategory.COFFEE, "☕", "Espresso", 0xFF78350F, true),
        DiaryStickerItem("cof_matcha", DiaryStickerCategory.COFFEE, "🍵", "Matcha", 0xFF16A34A, true),
        DiaryStickerItem("cof_croissant", DiaryStickerCategory.COFFEE, "🥐", "Morning Café", 0xFFD97706, true),
        // Study
        DiaryStickerItem("sty_book", DiaryStickerCategory.STUDY, "📖", "Open Book", 0xFF2563EB, true),
        DiaryStickerItem("sty_fountain", DiaryStickerCategory.STUDY, "🖋️", "Fountain Pen", 0xFF334155, true),
        DiaryStickerItem("sty_bulb", DiaryStickerCategory.STUDY, "💡", "Insight", 0xFFEAB308, true),
        // Travel
        DiaryStickerItem("trv_compass", DiaryStickerCategory.TRAVEL, "🧭", "Compass", 0xFF0F766E, true),
        DiaryStickerItem("trv_plane", DiaryStickerCategory.TRAVEL, "✈️", "Flight", 0xFF0284C7, true),
        DiaryStickerItem("trv_postage", DiaryStickerCategory.TRAVEL, "📮", "Postcard", 0xFFDC2626, true),
        // Fitness
        DiaryStickerItem("fit_run", DiaryStickerCategory.FITNESS, "🏃", "Stride", 0xFFEA580C, true),
        DiaryStickerItem("fit_drop", DiaryStickerCategory.FITNESS, "💧", "Hydrate", 0xFF06B6D4, true),
        DiaryStickerItem("fit_medal", DiaryStickerCategory.FITNESS, "🏅", "Milestone", 0xFFCA8A04, true),
        // Hearts
        DiaryStickerItem("hrt_warm", DiaryStickerCategory.HEARTS, "🤎", "Warm Heart", 0xFF92400E, true),
        DiaryStickerItem("hrt_rose", DiaryStickerCategory.HEARTS, "🩷", "Blush Heart", 0xFFEC4899, false),
        DiaryStickerItem("hrt_spark", DiaryStickerCategory.HEARTS, "💖", "Cherish", 0xFFF43F5E, true),
        // Minimal Stationery
        DiaryStickerItem("min_seal", DiaryStickerCategory.MINIMAL_STATIONERY, "🔖", "Tab", 0xFF991B1B, false),
        DiaryStickerItem("min_wax", DiaryStickerCategory.MINIMAL_STATIONERY, "Wax", "Wax Seal", 0xFF881337, true),
        DiaryStickerItem("min_bracket", DiaryStickerCategory.MINIMAL_STATIONERY, "❖", "Ornament", 0xFF52525B, false)
    )

    val STATIONERY_PRESETS: List<DiaryStationeryPreset> = listOf(
        DiaryStationeryPreset("washi_sakura", DiaryDecorationKind.WASHI_TAPE, "Sakura Washi", 0xFFF3B8C8, 0xFFE68EA5, true),
        DiaryStationeryPreset("washi_sage", DiaryDecorationKind.WASHI_TAPE, "Sage Grid Washi", 0xFFB8D1BC, 0xFF6B9472, true),
        DiaryStationeryPreset("washi_gold", DiaryDecorationKind.WASHI_TAPE, "Gold Foil Washi", 0xFFE9C97B, 0xFFB8923A, true),
        DiaryStationeryPreset("sticky_butter", DiaryDecorationKind.STICKY_NOTE, "Butter Sticky Note", 0xFFFFF3B0, 0xFFE5CE6B, false),
        DiaryStationeryPreset("sticky_blush", DiaryDecorationKind.STICKY_NOTE, "Blush Sticky Note", 0xFFFFDCE5, 0xFFE6A5B8, true),
        DiaryStationeryPreset("clip_brass", DiaryDecorationKind.PAPER_CLIP, "Brass Paper Clip", 0xFFD4A853, 0xFF8C6822, false),
        DiaryStationeryPreset("clip_black", DiaryDecorationKind.PAPER_CLIP, "Matte Black Clip", 0xFF27272A, 0xFF52525B, false),
        DiaryStationeryPreset("corner_gold", DiaryDecorationKind.CORNER, "Brass Photo Corner", 0xFFCFA552, 0xFF7D5D1E, true),
        DiaryStationeryPreset("stamp_date", DiaryDecorationKind.DATE_STAMP, "Archival Date Stamp", 0xFF9F1D2E, 0xFF5F111B, false)
    )
}

@Serializable
enum class DiaryDefaultNotebookPreset(
    val slug: String,
    val title: String,
    val subtitle: String,
    val coverId: String,
    val defaultTemplateId: String,
    val paperPattern: DiaryPaperPattern,
    val paperMaterial: DiaryPaperMaterial
) {
    MY_DIARY(
        slug = "my_diary",
        title = "My Diary",
        subtitle = "Personal daily reflections & memories",
        coverId = "cover_01_classic_black_leather",
        defaultTemplateId = "free_writing",
        paperPattern = DiaryPaperPattern.CLASSIC_RULED,
        paperMaterial = DiaryPaperMaterial.WARM_IVORY
    ),
    GRATITUDE(
        slug = "gratitude",
        title = "Gratitude",
        subtitle = "Small moments worth remembering",
        coverId = "cover_02_ivory_linen",
        defaultTemplateId = "gratitude_journal",
        paperPattern = DiaryPaperPattern.CLASSIC_RULED,
        paperMaterial = DiaryPaperMaterial.CREAM
    ),
    GOALS_DREAMS(
        slug = "goals_dreams",
        title = "Goals & Dreams",
        subtitle = "Long-horizon clarity & aspirations",
        coverId = "cover_05_midnight_blue",
        defaultTemplateId = "letter_to_future_self",
        paperPattern = DiaryPaperPattern.DOTTED,
        paperMaterial = DiaryPaperMaterial.PEARL_WHITE
    ),
    IDEAS(
        slug = "ideas",
        title = "Ideas",
        subtitle = "Sketches, sparks & unpolished drafts",
        coverId = "cover_03_kraft_paper",
        defaultTemplateId = "personal_thoughts",
        paperPattern = DiaryPaperPattern.SQUARE_GRID,
        paperMaterial = DiaryPaperMaterial.NATURAL_PAPER
    )
}

enum class DiaryCapability(val label: String, val isProposedPremium: Boolean) {
    NOTEBOOK_WRITING("Full notebook writing & organization", false),
    STANDARD_COVERS("Standard cover collection (01–08)", false),
    BASIC_PAPER_AND_INK("Core paper patterns, colors & ink", false),
    VOICE_DIARY("Encrypted voice diary & waveform playback", false),
    SEARCH_AND_CALENDAR("Calendar, search & essential notebook lock", false),
    BACKUP_AND_DATA_EXPORT("Backup, recovery, Markdown & basic exports", false),
    DESIGNER_COVERS("Designer cover collection (09–30)", true),
    EXCLUSIVE_PAPER_MATERIALS("Exclusive paper materials & patterns", true),
    CUSTOM_COVER_PHOTO("Custom cover photographs & styling", true),
    PREMIUM_TYPOGRAPHY_AND_INK("Monospace & custom ink effects", true),
    DECORATIVE_STICKERS("Decorative stickers & stationery packs", true),
    ADVANCED_SKETCH_TOOLS("Advanced highlighter & sketch palette", true),
    PREMIUM_PDF_THEMES("Notebook-styled designer PDF themes", true),
    ADVANCED_CUSTOM_TEMPLATES("Advanced custom diary templates", true)
}

/**
 * Entitlement-ready Free vs Proposed Premium capability policy.
 * Always preserves pre-billing behavior (unrestricted while enforcement is disabled)
 * and guarantees users NEVER lose access to existing writing, exports, recovery, or security.
 */
object DiaryCapabilityPolicy {
    fun isCapabilityAvailable(
        capability: DiaryCapability,
        entitlementState: EntitlementState
    ): Boolean {
        if (!capability.isProposedPremium) return true
        if (!entitlementState.enforceThemeLocks) return true
        return entitlementState.effectiveTier == AccessTier.FULL_PREMIUM
    }

    fun isCoverAccessible(coverId: String, entitlementState: EntitlementState): Boolean {
        if (DiaryCoverCatalog.isFree(coverId)) return true
        if (!entitlementState.enforceThemeLocks) return true
        return entitlementState.effectiveTier == AccessTier.FULL_PREMIUM
    }
}

@Serializable
data class DiaryExtensionSettings(
    val libraryLayout: String = DiaryLibraryLayout.BOOKSHELF.name,
    val sortOrder: String = DiarySortOrder.LAST_ACTIVITY.name,
    val memoriesEnabled: Boolean = true,
    val includeJournalTextInBackup: Boolean = true,
    val includePhotosInBackup: Boolean = true,
    val includeVoiceInBackup: Boolean = false,
    val includeCustomCoversInBackup: Boolean = true,
    val includeSketchesInBackup: Boolean = true,
    val notebookAutoRelockMinutes: Int = 5,
    val lockNotebooksOnBackground: Boolean = true,
    val screenshotProtectionForLockedPages: Boolean = true,
    val lastOpenedNotebookId: Long = 1L,
    val recentCustomTagsCsv: String = "",
    val favoriteTagsCsv: String = ""
)
