package com.evorez.executing.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.migrateAppEdition
import com.evorez.executing.domain.model.CardDensity
import com.evorez.executing.domain.model.ExecutionScoreWeights
import com.evorez.executing.domain.model.FontChoice
import com.evorez.executing.domain.model.GraphicsQuality
import com.evorez.executing.domain.model.HapticIntensity
import com.evorez.executing.domain.model.JournalFontStyle
import com.evorez.executing.domain.model.NavStyle
import com.evorez.executing.domain.model.migrateBaseAppearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.executingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "executing_settings"
)

enum class HomeSectionKey(val label: String) {
    PROGRESS_SUMMARY("Daily Progress & Streak"),
    TOP_PRIORITIES("Top 3 Priorities"),
    NEXT_UP("Next Scheduled Action"),
    TODAY_HABITS("Today's Tasks"),
    ACTIVE_GOALS("Active Goals"),
    QUICK_ACTIONS("Quick Actions"),
    DAILY_SUMMARY_STATS("Monthly Consistency")
}

enum class QuickActionKey(val label: String) {
    ADD_HABIT("Add Task"),
    COMPLETE_HABIT("Check Task"),
    ADD_TASK("Add Priority"),
    START_FOCUS("Focus Mode"),
    WRITE_JOURNAL("Journal"),
    LOG_MOOD("Log Mood"),
    LOG_WATER("Water"),
    REVIEW_PROGRESS("Stats")
}

@Serializable
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    // Appearance Studio
    val appEdition: AppEdition = AppEdition.CLASSIC,
    val vertexDarkMode: Boolean = true,
    val vertexAccentHex: String = "#7CFF1B",
    val vertexWidgetStyle: String = "MODERN",
    val obsidianDarkMode: Boolean = true,
    val obsidianAmoledBlack: Boolean = true,
    val obsidianAccentHex: String = "#9333EA",
    val obsidianBackdropStyle: String = "VIOLET_MOUNTAINS",
    val neonDarkMode: Boolean = true,
    val luminaDarkMode: Boolean = false,
    val baseAppearance: BaseAppearance = BaseAppearance.AMOLED,
    val accentPalette: AccentPalette = AccentPalette.CRIMSON,
    val cardDensity: CardDensity = CardDensity.COMPACT,
    val liteMode: Boolean = false,
    val glassEffectsEnabled: Boolean = true,
    val blurIntensity: Float = 1.0f,
    val surfaceTransparency: Float = 0.85f,
    val backgroundIllustrationEnabled: Boolean = true,
    val accentIntensity: Float = 1.0f,
    // Font Studio
    val fontChoice: FontChoice = FontChoice.DEFAULT,
    val fontScaleMultiplier: Float = 1.0f,
    val headingFontChoice: FontChoice = FontChoice.DEFAULT,
    val headingOnlyCustomFont: Boolean = false,
    val notebookJournalTypography: Boolean = true,
    val journalFont: JournalFontStyle = JournalFontStyle.DEFAULT,
    val deletedBuiltInTemplateIds: Set<String> = emptySet(),
    // Navigation & Effects
    val navStyle: NavStyle = NavStyle.MINIMAL_FLOATING,
    val glassIntensity: Float = 0.85f,
    val animationIntensity: Float = 1.0f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val showNavLabels: Boolean = true,
    val autoHideNavOnScroll: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.STANDARD,
    val reducedMotion: Boolean = false,
    val highRefreshRatePreferred: Boolean = true,
    // Profile & Home Dashboard customization
    val userName: String = "",
    val profilePhotoPath: String = "",
    val showGreetings: Boolean = true,
    val userMantra: String = "Wake up. Do the work. Be better than yesterday. Build the life you want. Repeat.\nBecome your future you.",
    val todayIntention: String = "",
    val todayIntentionDateIso: String = "",
    val homeSectionOrder: List<HomeSectionKey> = HomeSectionKey.entries,
    val hiddenHomeSections: Set<HomeSectionKey> = emptySet(),
    val enabledQuickActions: List<QuickActionKey> = listOf(
        QuickActionKey.ADD_HABIT,
        QuickActionKey.START_FOCUS,
        QuickActionKey.WRITE_JOURNAL,
        QuickActionKey.LOG_WATER,
        QuickActionKey.ADD_TASK,
        QuickActionKey.LOG_MOOD
    ),
    // Productivity & Focus
    val disciplineModeEnabled: Boolean = false,
    val defaultPomodoroWorkMin: Int = 25,
    val defaultShortBreakMin: Int = 5,
    val defaultLongBreakMin: Int = 15,
    val focusSoundEnabled: Boolean = true,
    val focusHapticsEnabled: Boolean = true,
    val scoreWeights: ExecutionScoreWeights = ExecutionScoreWeights(),
    // Notifications
    val notificationsEnabled: Boolean = false,
    val habitRemindersEnabled: Boolean = true,
    val plannerRemindersEnabled: Boolean = true,
    val focusCompletionAlertEnabled: Boolean = true,
    val dailyDebriefReminderEnabled: Boolean = false,
    val dailyDebriefTimeMinutes: Int = 21 * 60, // 21:00
    val weeklyReviewReminderEnabled: Boolean = false,
    val weeklyReviewDayOfWeek: Int = 7, // Sunday
    val weeklyReviewTimeMinutes: Int = 19 * 60,
    val morningPlanningReminderEnabled: Boolean = false,
    val morningPlanningTimeMinutes: Int = 8 * 60,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinutes: Int = 22 * 60 + 30,
    val quietHoursEndMinutes: Int = 7 * 60,
    // Privacy & Security
    val appLockEnabled: Boolean = false,
    val hideSensitiveWidgets: Boolean = true,
    val hideNotificationContent: Boolean = false,
    // Active Focus Timer Persistence (survives minimize/rotation/process kill)
    val activeFocusRunning: Boolean = false,
    val activeFocusMode: String = "POMODORO",
    val activeFocusPhase: String = "WORK",
    val activeFocusStartEpochMs: Long = 0L,
    val activeFocusAccumulatedMs: Long = 0L,
    val activeFocusPlannedSeconds: Int = 25 * 60,
    val activeFocusLinkedHabitId: Long = -1L,
    val activeFocusLinkedTaskId: Long = -1L,
    val activeFocusLinkedGoalId: Long = -1L,
    val activeFocusLabel: String = "",
    val universalWidgetsEnabled: Boolean = false,
    val universalWidgetWorkspaceJson: String = "",
    val launcherWidgetTheme: String = "FOLLOW_APP",
    // Customisable Edition (AppEdition.CUSTOM) unlimited theme builder fields
    val customBackgroundHex: String = "",
    val customSurfaceHex: String = "",
    val customAccentHex: String = "#FF2E3B",
    val customSecondaryAccentHex: String = "#38BDF8",
    val customCardCornerRadiusDp: Int = 18,
    val customGlassOpacity: Float = 0.90f
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val APP_EDITION = stringPreferencesKey("app_edition")
        val VERTEX_DARK_MODE = booleanPreferencesKey("vertex_dark_mode")
        val VERTEX_ACCENT_HEX = stringPreferencesKey("vertex_accent_hex")
        val VERTEX_WIDGET_STYLE = stringPreferencesKey("vertex_widget_style")
        val OBSIDIAN_DARK_MODE = booleanPreferencesKey("obsidian_dark_mode")
        val OBSIDIAN_AMOLED_BLACK = booleanPreferencesKey("obsidian_amoled_black")
        val OBSIDIAN_ACCENT_HEX = stringPreferencesKey("obsidian_accent_hex")
        val OBSIDIAN_BACKDROP_STYLE = stringPreferencesKey("obsidian_backdrop_style")
        val NEON_DARK_MODE = booleanPreferencesKey("neon_dark_mode")
        val LUMINA_DARK_MODE = booleanPreferencesKey("lumina_dark_mode")
        val BASE_APPEARANCE = stringPreferencesKey("base_appearance")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val LITE_MODE = booleanPreferencesKey("lite_mode")
        val GLASS_EFFECTS = booleanPreferencesKey("glass_effects")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val SURFACE_TRANSPARENCY = floatPreferencesKey("surface_transparency")
        val BG_ILLUSTRATION = booleanPreferencesKey("bg_illustration")
        val ACCENT_INTENSITY = floatPreferencesKey("accent_intensity")

        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HEADING_FONT = stringPreferencesKey("heading_font")
        val HEADING_ONLY_CUSTOM = booleanPreferencesKey("heading_only_custom")
        val NOTEBOOK_JOURNAL_TYPO = booleanPreferencesKey("notebook_journal_typo")
        val JOURNAL_FONT = stringPreferencesKey("journal_font")
        val DELETED_BUILTIN_TEMPLATES = stringPreferencesKey("deleted_builtin_templates")

        val NAV_STYLE = stringPreferencesKey("nav_style")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val SHOW_NAV_LABELS = booleanPreferencesKey("show_nav_labels")
        val AUTO_HIDE_NAV_ON_SCROLL = booleanPreferencesKey("auto_hide_nav_on_scroll")
        val HAPTICS = booleanPreferencesKey("haptics")
        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_REFRESH_PREFERRED = booleanPreferencesKey("high_refresh_preferred")

        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val SHOW_GREETINGS = booleanPreferencesKey("show_greetings")
        val USER_MANTRA = stringPreferencesKey("user_mantra")
        val TODAY_INTENTION = stringPreferencesKey("today_intention")
        val TODAY_INTENTION_DATE = stringPreferencesKey("today_intention_date")
        val HOME_ORDER = stringPreferencesKey("home_section_order")
        val HOME_HIDDEN = stringPreferencesKey("home_hidden_sections")
        val QUICK_ACTIONS = stringPreferencesKey("quick_actions")

        val DISCIPLINE_MODE = booleanPreferencesKey("discipline_mode")
        val POMO_WORK = intPreferencesKey("pomo_work_min")
        val POMO_SHORT = intPreferencesKey("pomo_short_min")
        val POMO_LONG = intPreferencesKey("pomo_long_min")
        val FOCUS_SOUND = booleanPreferencesKey("focus_sound")
        val FOCUS_HAPTICS = booleanPreferencesKey("focus_haptics")
        val SCORE_W_HABIT = intPreferencesKey("score_w_habit")
        val SCORE_W_PRIORITY = intPreferencesKey("score_w_priority")
        val SCORE_W_REFLECTION = intPreferencesKey("score_w_reflection")

        val NOTIF_MASTER = booleanPreferencesKey("notif_master")
        val NOTIF_HABIT = booleanPreferencesKey("notif_habit")
        val NOTIF_PLANNER = booleanPreferencesKey("notif_planner")
        val NOTIF_FOCUS = booleanPreferencesKey("notif_focus")
        val NOTIF_DEBRIEF = booleanPreferencesKey("notif_debrief")
        val DEBRIEF_MIN = intPreferencesKey("debrief_min")
        val NOTIF_WEEKLY = booleanPreferencesKey("notif_weekly")
        val WEEKLY_DAY = intPreferencesKey("weekly_day")
        val WEEKLY_MIN = intPreferencesKey("weekly_min")
        val NOTIF_MORNING = booleanPreferencesKey("notif_morning")
        val MORNING_MIN = intPreferencesKey("morning_min")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")

        val APP_LOCK = booleanPreferencesKey("app_lock")
        val HIDE_WIDGET_SENSITIVE = booleanPreferencesKey("hide_widget_sensitive")
        val HIDE_NOTIF_CONTENT = booleanPreferencesKey("hide_notif_content")
        val HIDE_NOTIF_CONTENT_V2_MIGRATED = booleanPreferencesKey("hide_notif_content_v2_migrated")

        val AF_RUNNING = booleanPreferencesKey("af_running")
        val AF_MODE = stringPreferencesKey("af_mode")
        val AF_PHASE = stringPreferencesKey("af_phase")
        val AF_START_MS = longPreferencesKey("af_start_ms")
        val AF_ACCUM_MS = longPreferencesKey("af_accum_ms")
        val AF_PLANNED_SEC = intPreferencesKey("af_planned_sec")
        val AF_HABIT_ID = longPreferencesKey("af_habit_id")
        val AF_TASK_ID = longPreferencesKey("af_task_id")
        val AF_GOAL_ID = longPreferencesKey("af_goal_id")
        val AF_LABEL = stringPreferencesKey("af_label")
        val UNIVERSAL_WIDGETS_ENABLED = booleanPreferencesKey("universal_widgets_enabled")
        val UNIVERSAL_WIDGET_WORKSPACE_JSON = stringPreferencesKey("universal_widget_workspace_json")
        val LAUNCHER_WIDGET_THEME = stringPreferencesKey("launcher_widget_theme")
        val CUSTOM_BG_HEX = stringPreferencesKey("custom_bg_hex")
        val CUSTOM_SURFACE_HEX = stringPreferencesKey("custom_surface_hex")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val CUSTOM_SECONDARY_ACCENT_HEX = stringPreferencesKey("custom_secondary_accent_hex")
        val CUSTOM_CORNER_RADIUS_DP = intPreferencesKey("custom_corner_radius_dp")
        val CUSTOM_GLASS_OPACITY = floatPreferencesKey("custom_glass_opacity")
    }

    val settingsFlow: Flow<AppSettings> = context.executingDataStore.data.map { mapPreferences(it) }

    private fun mapPreferences(p: Preferences): AppSettings {
        val order = p[Keys.HOME_ORDER]?.split(",")?.mapNotNull { name ->
            runCatching { HomeSectionKey.valueOf(name) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: HomeSectionKey.entries

        val hidden = p[Keys.HOME_HIDDEN]?.split(",")?.mapNotNull { name ->
            runCatching { HomeSectionKey.valueOf(name) }.getOrNull()
        }?.toSet() ?: emptySet()

        val quick = p[Keys.QUICK_ACTIONS]?.split(",")?.mapNotNull { name ->
            runCatching { QuickActionKey.valueOf(name) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: defaultQuickActions()

        val hapticsEnabled = p[Keys.HAPTICS]
            ?: (p[Keys.HAPTIC_INTENSITY]?.let { safeEnum(it, HapticIntensity.STANDARD) != HapticIntensity.OFF } ?: true)
        val hapticIntensity = if (hapticsEnabled) HapticIntensity.STANDARD else HapticIntensity.OFF

        return AppSettings(
            onboardingCompleted = p[Keys.ONBOARDING] ?: false,
            appEdition = migrateAppEdition(p[Keys.APP_EDITION]),
            vertexDarkMode = p[Keys.VERTEX_DARK_MODE] ?: true,
            vertexAccentHex = p[Keys.VERTEX_ACCENT_HEX] ?: "#7CFF1B",
            vertexWidgetStyle = p[Keys.VERTEX_WIDGET_STYLE] ?: "MODERN",
            obsidianDarkMode = p[Keys.OBSIDIAN_DARK_MODE] ?: true,
            obsidianAmoledBlack = p[Keys.OBSIDIAN_AMOLED_BLACK] ?: true,
            obsidianAccentHex = p[Keys.OBSIDIAN_ACCENT_HEX] ?: "#9333EA",
            obsidianBackdropStyle = p[Keys.OBSIDIAN_BACKDROP_STYLE] ?: "VIOLET_MOUNTAINS",
            neonDarkMode = p[Keys.NEON_DARK_MODE] ?: true,
            luminaDarkMode = p[Keys.LUMINA_DARK_MODE] ?: false,
            baseAppearance = migrateBaseAppearance(p[Keys.BASE_APPEARANCE]),
            accentPalette = p[Keys.ACCENT_PALETTE]?.let { safeEnum(it, AccentPalette.CRIMSON) }
                ?: AccentPalette.CRIMSON,
            cardDensity = p[Keys.CARD_DENSITY]?.let { safeEnum(it, CardDensity.COMPACT) }
                ?: CardDensity.COMPACT,
            liteMode = p[Keys.LITE_MODE] ?: false,
            glassEffectsEnabled = p[Keys.GLASS_EFFECTS] ?: true,
            blurIntensity = p[Keys.BLUR_INTENSITY] ?: 1.0f,
            surfaceTransparency = p[Keys.SURFACE_TRANSPARENCY] ?: 0.85f,
            backgroundIllustrationEnabled = p[Keys.BG_ILLUSTRATION] ?: true,
            accentIntensity = p[Keys.ACCENT_INTENSITY] ?: 1.0f,

            fontChoice = p[Keys.FONT_CHOICE]?.let { safeEnum(it, FontChoice.DEFAULT) }
                ?: FontChoice.DEFAULT,
            fontScaleMultiplier = p[Keys.FONT_SCALE] ?: 1.0f,
            headingFontChoice = p[Keys.HEADING_FONT]?.let { safeEnum(it, FontChoice.DEFAULT) }
                ?: FontChoice.DEFAULT,
            headingOnlyCustomFont = p[Keys.HEADING_ONLY_CUSTOM] ?: false,
            notebookJournalTypography = p[Keys.NOTEBOOK_JOURNAL_TYPO] ?: true,
            journalFont = p[Keys.JOURNAL_FONT]?.let { safeEnum(it, JournalFontStyle.DEFAULT) }
                ?: JournalFontStyle.DEFAULT,
            deletedBuiltInTemplateIds = p[Keys.DELETED_BUILTIN_TEMPLATES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet() ?: emptySet(),

            navStyle = p[Keys.NAV_STYLE]?.let { safeEnum(it, NavStyle.MINIMAL_FLOATING) }
                ?: NavStyle.MINIMAL_FLOATING,
            glassIntensity = p[Keys.GLASS_INTENSITY] ?: 0.85f,
            animationIntensity = p[Keys.ANIM_INTENSITY] ?: 1.0f,
            graphicsQuality = p[Keys.GRAPHICS_QUALITY]?.let { safeEnum(it, GraphicsQuality.HIGH) }
                ?: GraphicsQuality.HIGH,
            showNavLabels = p[Keys.SHOW_NAV_LABELS] ?: true,
            autoHideNavOnScroll = p[Keys.AUTO_HIDE_NAV_ON_SCROLL] ?: true,
            hapticsEnabled = hapticsEnabled,
            hapticIntensity = hapticIntensity,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            highRefreshRatePreferred = p[Keys.HIGH_REFRESH_PREFERRED] ?: true,

            userName = p[Keys.USER_NAME] ?: "",
            profilePhotoPath = p[Keys.PROFILE_PHOTO_PATH] ?: "",
            showGreetings = p[Keys.SHOW_GREETINGS] ?: true,
            userMantra = p[Keys.USER_MANTRA] ?: AppSettings().userMantra,
            todayIntention = p[Keys.TODAY_INTENTION] ?: "",
            todayIntentionDateIso = p[Keys.TODAY_INTENTION_DATE] ?: "",
            homeSectionOrder = order,
            hiddenHomeSections = hidden,
            enabledQuickActions = quick,

            disciplineModeEnabled = p[Keys.DISCIPLINE_MODE] ?: false,
            defaultPomodoroWorkMin = p[Keys.POMO_WORK] ?: 25,
            defaultShortBreakMin = p[Keys.POMO_SHORT] ?: 5,
            defaultLongBreakMin = p[Keys.POMO_LONG] ?: 15,
            focusSoundEnabled = p[Keys.FOCUS_SOUND] ?: true,
            focusHapticsEnabled = p[Keys.FOCUS_HAPTICS] ?: true,
            scoreWeights = ExecutionScoreWeights(
                habitWeight = p[Keys.SCORE_W_HABIT] ?: 50,
                priorityWeight = p[Keys.SCORE_W_PRIORITY] ?: 30,
                reflectionWeight = p[Keys.SCORE_W_REFLECTION] ?: 20
            ),

            notificationsEnabled = p[Keys.NOTIF_MASTER] ?: false,
            habitRemindersEnabled = p[Keys.NOTIF_HABIT] ?: true,
            plannerRemindersEnabled = p[Keys.NOTIF_PLANNER] ?: true,
            focusCompletionAlertEnabled = p[Keys.NOTIF_FOCUS] ?: true,
            dailyDebriefReminderEnabled = p[Keys.NOTIF_DEBRIEF] ?: false,
            dailyDebriefTimeMinutes = p[Keys.DEBRIEF_MIN] ?: (21 * 60),
            weeklyReviewReminderEnabled = p[Keys.NOTIF_WEEKLY] ?: false,
            weeklyReviewDayOfWeek = p[Keys.WEEKLY_DAY] ?: 7,
            weeklyReviewTimeMinutes = p[Keys.WEEKLY_MIN] ?: (19 * 60),
            morningPlanningReminderEnabled = p[Keys.NOTIF_MORNING] ?: false,
            morningPlanningTimeMinutes = p[Keys.MORNING_MIN] ?: (8 * 60),
            quietHoursEnabled = p[Keys.QUIET_ENABLED] ?: false,
            quietHoursStartMinutes = p[Keys.QUIET_START] ?: (22 * 60 + 30),
            quietHoursEndMinutes = p[Keys.QUIET_END] ?: (7 * 60),

            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            hideSensitiveWidgets = p[Keys.HIDE_WIDGET_SENSITIVE] ?: true,
            hideNotificationContent = if (p[Keys.HIDE_NOTIF_CONTENT_V2_MIGRATED] == true) {
                p[Keys.HIDE_NOTIF_CONTENT] ?: false
            } else {
                false
            },

            activeFocusRunning = p[Keys.AF_RUNNING] ?: false,
            activeFocusMode = p[Keys.AF_MODE] ?: "POMODORO",
            activeFocusPhase = p[Keys.AF_PHASE] ?: "WORK",
            activeFocusStartEpochMs = p[Keys.AF_START_MS] ?: 0L,
            activeFocusAccumulatedMs = p[Keys.AF_ACCUM_MS] ?: 0L,
            activeFocusPlannedSeconds = p[Keys.AF_PLANNED_SEC] ?: (25 * 60),
            activeFocusLinkedHabitId = p[Keys.AF_HABIT_ID] ?: -1L,
            activeFocusLinkedTaskId = p[Keys.AF_TASK_ID] ?: -1L,
            activeFocusLinkedGoalId = p[Keys.AF_GOAL_ID] ?: -1L,
            activeFocusLabel = p[Keys.AF_LABEL] ?: "",
            universalWidgetsEnabled = p[Keys.UNIVERSAL_WIDGETS_ENABLED] ?: false,
            universalWidgetWorkspaceJson = p[Keys.UNIVERSAL_WIDGET_WORKSPACE_JSON] ?: "",
            launcherWidgetTheme = p[Keys.LAUNCHER_WIDGET_THEME] ?: "FOLLOW_APP",
            customBackgroundHex = p[Keys.CUSTOM_BG_HEX] ?: "",
            customSurfaceHex = p[Keys.CUSTOM_SURFACE_HEX] ?: "",
            customAccentHex = p[Keys.CUSTOM_ACCENT_HEX] ?: "#FF2E3B",
            customSecondaryAccentHex = p[Keys.CUSTOM_SECONDARY_ACCENT_HEX] ?: "#38BDF8",
            customCardCornerRadiusDp = p[Keys.CUSTOM_CORNER_RADIUS_DP] ?: 18,
            customGlassOpacity = p[Keys.CUSTOM_GLASS_OPACITY] ?: 0.90f
        )
    }

    private fun defaultQuickActions(): List<QuickActionKey> = listOf(
        QuickActionKey.ADD_HABIT,
        QuickActionKey.START_FOCUS,
        QuickActionKey.WRITE_JOURNAL,
        QuickActionKey.LOG_WATER,
        QuickActionKey.ADD_TASK,
        QuickActionKey.LOG_MOOD
    )

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.executingDataStore.edit { p ->
            val current = mapPreferences(p)
            val next = transform(current)
            writeToPrefs(p, next)
        }
    }

    suspend fun replaceAll(settings: AppSettings) {
        context.executingDataStore.edit { p ->
            writeToPrefs(p, settings)
        }
    }

    suspend fun resetAppearance() = update { it.withResetAppearance() }

    suspend fun resetFonts() = update {
        it.copy(
            fontChoice = FontChoice.DEFAULT,
            fontScaleMultiplier = 1.0f,
            headingFontChoice = FontChoice.DEFAULT,
            headingOnlyCustomFont = false,
            notebookJournalTypography = true,
            journalFont = JournalFontStyle.DEFAULT
        )
    }

    suspend fun resetHomeLayout() = update {
        it.copy(
            showGreetings = true,
            homeSectionOrder = HomeSectionKey.entries,
            hiddenHomeSections = emptySet(),
            enabledQuickActions = AppSettings().enabledQuickActions,
            backgroundIllustrationEnabled = true,
            cardDensity = CardDensity.COMPACT
        )
    }

    private fun writeToPrefs(p: androidx.datastore.preferences.core.MutablePreferences, s: AppSettings) {
        p[Keys.ONBOARDING] = s.onboardingCompleted
        p[Keys.APP_EDITION] = s.appEdition.name
        p[Keys.VERTEX_DARK_MODE] = s.vertexDarkMode
        p[Keys.VERTEX_ACCENT_HEX] = s.vertexAccentHex
        p[Keys.VERTEX_WIDGET_STYLE] = s.vertexWidgetStyle
        p[Keys.OBSIDIAN_DARK_MODE] = s.obsidianDarkMode
        p[Keys.OBSIDIAN_AMOLED_BLACK] = s.obsidianAmoledBlack
        p[Keys.OBSIDIAN_ACCENT_HEX] = s.obsidianAccentHex
        p[Keys.OBSIDIAN_BACKDROP_STYLE] = s.obsidianBackdropStyle
        p[Keys.NEON_DARK_MODE] = s.neonDarkMode
        p[Keys.LUMINA_DARK_MODE] = s.luminaDarkMode
        p[Keys.BASE_APPEARANCE] = s.baseAppearance.name
        p[Keys.ACCENT_PALETTE] = s.accentPalette.name
        p[Keys.CARD_DENSITY] = s.cardDensity.name
        p[Keys.LITE_MODE] = s.liteMode
        p[Keys.GLASS_EFFECTS] = s.glassEffectsEnabled
        p[Keys.BLUR_INTENSITY] = s.blurIntensity
        p[Keys.SURFACE_TRANSPARENCY] = s.surfaceTransparency
        p[Keys.BG_ILLUSTRATION] = s.backgroundIllustrationEnabled
        p[Keys.ACCENT_INTENSITY] = s.accentIntensity

        p[Keys.FONT_CHOICE] = s.fontChoice.name
        p[Keys.FONT_SCALE] = s.fontScaleMultiplier
        p[Keys.HEADING_FONT] = s.headingFontChoice.name
        p[Keys.HEADING_ONLY_CUSTOM] = s.headingOnlyCustomFont
        p[Keys.NOTEBOOK_JOURNAL_TYPO] = s.notebookJournalTypography
        p[Keys.JOURNAL_FONT] = s.journalFont.name
        p[Keys.DELETED_BUILTIN_TEMPLATES] = s.deletedBuiltInTemplateIds.joinToString(",")

        p[Keys.NAV_STYLE] = s.navStyle.name
        p[Keys.GLASS_INTENSITY] = s.glassIntensity
        p[Keys.ANIM_INTENSITY] = s.animationIntensity
        p[Keys.GRAPHICS_QUALITY] = s.graphicsQuality.name
        p[Keys.SHOW_NAV_LABELS] = s.showNavLabels
        p[Keys.AUTO_HIDE_NAV_ON_SCROLL] = s.autoHideNavOnScroll
        p[Keys.HAPTICS] = s.hapticsEnabled
        p[Keys.HAPTIC_INTENSITY] = if (s.hapticsEnabled) HapticIntensity.STANDARD.name else HapticIntensity.OFF.name
        p[Keys.REDUCED_MOTION] = s.reducedMotion
        p[Keys.HIGH_REFRESH_PREFERRED] = s.highRefreshRatePreferred

        p[Keys.USER_NAME] = s.userName
        p[Keys.PROFILE_PHOTO_PATH] = s.profilePhotoPath
        p[Keys.SHOW_GREETINGS] = s.showGreetings
        p[Keys.USER_MANTRA] = s.userMantra
        p[Keys.TODAY_INTENTION] = s.todayIntention
        p[Keys.TODAY_INTENTION_DATE] = s.todayIntentionDateIso
        p[Keys.HOME_ORDER] = s.homeSectionOrder.joinToString(",") { it.name }
        p[Keys.HOME_HIDDEN] = s.hiddenHomeSections.joinToString(",") { it.name }
        p[Keys.QUICK_ACTIONS] = s.enabledQuickActions.joinToString(",") { it.name }

        p[Keys.DISCIPLINE_MODE] = s.disciplineModeEnabled
        p[Keys.POMO_WORK] = s.defaultPomodoroWorkMin
        p[Keys.POMO_SHORT] = s.defaultShortBreakMin
        p[Keys.POMO_LONG] = s.defaultLongBreakMin
        p[Keys.FOCUS_SOUND] = s.focusSoundEnabled
        p[Keys.FOCUS_HAPTICS] = s.focusHapticsEnabled
        p[Keys.SCORE_W_HABIT] = s.scoreWeights.habitWeight
        p[Keys.SCORE_W_PRIORITY] = s.scoreWeights.priorityWeight
        p[Keys.SCORE_W_REFLECTION] = s.scoreWeights.reflectionWeight

        p[Keys.NOTIF_MASTER] = s.notificationsEnabled
        p[Keys.NOTIF_HABIT] = s.habitRemindersEnabled
        p[Keys.NOTIF_PLANNER] = s.plannerRemindersEnabled
        p[Keys.NOTIF_FOCUS] = s.focusCompletionAlertEnabled
        p[Keys.NOTIF_DEBRIEF] = s.dailyDebriefReminderEnabled
        p[Keys.DEBRIEF_MIN] = s.dailyDebriefTimeMinutes
        p[Keys.NOTIF_WEEKLY] = s.weeklyReviewReminderEnabled
        p[Keys.WEEKLY_DAY] = s.weeklyReviewDayOfWeek
        p[Keys.WEEKLY_MIN] = s.weeklyReviewTimeMinutes
        p[Keys.NOTIF_MORNING] = s.morningPlanningReminderEnabled
        p[Keys.MORNING_MIN] = s.morningPlanningTimeMinutes
        p[Keys.QUIET_ENABLED] = s.quietHoursEnabled
        p[Keys.QUIET_START] = s.quietHoursStartMinutes
        p[Keys.QUIET_END] = s.quietHoursEndMinutes

        p[Keys.APP_LOCK] = s.appLockEnabled
        p[Keys.HIDE_WIDGET_SENSITIVE] = s.hideSensitiveWidgets
        p[Keys.HIDE_NOTIF_CONTENT] = s.hideNotificationContent
        p[Keys.HIDE_NOTIF_CONTENT_V2_MIGRATED] = true

        p[Keys.AF_RUNNING] = s.activeFocusRunning
        p[Keys.AF_MODE] = s.activeFocusMode
        p[Keys.AF_PHASE] = s.activeFocusPhase
        p[Keys.AF_START_MS] = s.activeFocusStartEpochMs
        p[Keys.AF_ACCUM_MS] = s.activeFocusAccumulatedMs
        p[Keys.AF_PLANNED_SEC] = s.activeFocusPlannedSeconds
        p[Keys.AF_HABIT_ID] = s.activeFocusLinkedHabitId
        p[Keys.AF_TASK_ID] = s.activeFocusLinkedTaskId
        p[Keys.AF_GOAL_ID] = s.activeFocusLinkedGoalId
        p[Keys.AF_LABEL] = s.activeFocusLabel
        p[Keys.UNIVERSAL_WIDGETS_ENABLED] = s.universalWidgetsEnabled
        p[Keys.UNIVERSAL_WIDGET_WORKSPACE_JSON] = s.universalWidgetWorkspaceJson
        p[Keys.LAUNCHER_WIDGET_THEME] = s.launcherWidgetTheme
        p[Keys.CUSTOM_BG_HEX] = s.customBackgroundHex
        p[Keys.CUSTOM_SURFACE_HEX] = s.customSurfaceHex
        p[Keys.CUSTOM_ACCENT_HEX] = s.customAccentHex
        p[Keys.CUSTOM_SECONDARY_ACCENT_HEX] = s.customSecondaryAccentHex
        p[Keys.CUSTOM_CORNER_RADIUS_DP] = s.customCardCornerRadiusDp
        p[Keys.CUSTOM_GLASS_OPACITY] = s.customGlassOpacity
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String, fallback: T): T {
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}

fun AppSettings.withUnifiedDarkMode(dark: Boolean): AppSettings {
    val base = if (dark) BaseAppearance.AMOLED else BaseAppearance.WHITE
    return copy(
        baseAppearance = base,
        vertexDarkMode = dark,
        obsidianDarkMode = dark,
        neonDarkMode = dark,
        luminaDarkMode = dark
    )
}

fun AppSettings.withBaseAppearanceMode(base: BaseAppearance): AppSettings = when (base) {
    BaseAppearance.AMOLED -> withUnifiedDarkMode(true)
    BaseAppearance.WHITE -> withUnifiedDarkMode(false)
    BaseAppearance.SYSTEM -> copy(baseAppearance = BaseAppearance.SYSTEM)
}

fun AppSettings.withResetAppearance(): AppSettings = copy(
    appEdition = AppEdition.CLASSIC,
    vertexDarkMode = true,
    vertexAccentHex = "#7CFF1B",
    vertexWidgetStyle = "MODERN",
    obsidianDarkMode = true,
    obsidianAmoledBlack = true,
    obsidianAccentHex = "#9333EA",
    obsidianBackdropStyle = "VIOLET_MOUNTAINS",
    neonDarkMode = true,
    luminaDarkMode = false,
    baseAppearance = BaseAppearance.AMOLED,
    accentPalette = AccentPalette.CRIMSON,
    cardDensity = CardDensity.COMPACT,
    liteMode = false,
    glassEffectsEnabled = true,
    glassIntensity = 0.85f,
    blurIntensity = 1.0f,
    surfaceTransparency = 0.85f,
    backgroundIllustrationEnabled = true,
    accentIntensity = 1.0f,
    navStyle = NavStyle.MINIMAL_FLOATING,
    showNavLabels = true,
    autoHideNavOnScroll = true,
    fontChoice = FontChoice.DEFAULT,
    fontScaleMultiplier = 1.0f,
    headingFontChoice = FontChoice.DEFAULT,
    headingOnlyCustomFont = false
)
