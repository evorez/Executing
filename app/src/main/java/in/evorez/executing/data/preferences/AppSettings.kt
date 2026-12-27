package `in`.evorez.executing.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.evorez.executing.domain.entitlement.InternalAccessPolicy
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.migrateAppEdition
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.GraphicsQuality
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.NavStyle
import `in`.evorez.executing.domain.model.migrateBaseAppearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

internal val Context.executingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "executing_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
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
data class ReaderExtensionSettings(
    val readerThemeId: String = "PAPER",
    val readerCustomThemeJson: String = "",
    val readerFontFamily: String = "SERIF",
    val readerFontSizeSp: Float = 18.5f,
    val readerFontWeight: Int = 400,
    val readerLineSpacingMultiplier: Float = 1.55f,
    val readerParagraphSpacingDp: Float = 14f,
    val readerHorizontalMarginDp: Float = 24f,
    val readerTextAlign: String = "START",
    val readerPageAnimation: String = "PAPER_TURN",
    val readerVerticalScrollMode: Boolean = false,
    val readerDirectionRtl: Boolean = false,
    val readerBrightnessOverride: Float = -1f,
    val readerKeepScreenAwake: Boolean = false,
    val readerDailyGoalMinutes: Int = 10,
    val readerDefaultDepth: String = "STANDARD"
)

@Serializable
data class GamificationExtensionSettings(
    val localTemporaryEditionPassJson: String = "",
    val lastManualEditionSelectMillis: Long = 0L,
    val pendingInitiationCelebrationRankId: String = "",
    val unlockedAlternativeCosmeticIds: Set<String> = emptySet(),
    val streakRecoveryChallengesJson: String = "[]",
    val variableRewardTempCosmeticsJson: String = "[]",
    val variableRewardDailyRollLimit: Int = 5,
    val commitmentAccountabilityConfigsJson: String = "{}"
)

@Serializable
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    // Appearance Studio
    val appEdition: AppEdition = AppEdition.CLASSIC,
    val vertexDarkMode: Boolean = true,
    val vertexWidgetStyle: String = "MODERN",
    val neonDarkMode: Boolean = true,
    val luminaDarkMode: Boolean = false,
    val mochiDarkMode: Boolean = false,
    val mochiWidgetLayoutJson: String = "",
    val universalWidgetLayoutsJson: String = "",
    val baseAppearance: BaseAppearance = BaseAppearance.WHITE,
    val accentPalette: AccentPalette = AccentPalette.SAPPHIRE,
    val editionAccentIds: Map<String, String> = emptyMap(),
    val editionVibrancies: Map<String, Float> = emptyMap(),
    val cardDensity: CardDensity = CardDensity.COMFORTABLE,
    val liteMode: Boolean = false,
    val glassEffectsEnabled: Boolean = true,
    val blurIntensity: Float = 1.0f,
    val surfaceTransparency: Float = 0.85f,
    val backgroundIllustrationEnabled: Boolean = true,
    val accentIntensity: Float = 1.0f,
    val luminaGlowStyle: LuminaGlowStyle = LuminaGlowStyle.WHITE,
    val luminaGlowIntensity: Float = 0.55f,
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
    val autoHideNavOnScroll: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.STANDARD,
    val reducedMotion: Boolean = false,
    val highRefreshRatePreferred: Boolean = true,
    // Profile & Home Dashboard customization
    val userName: String = "",
    val profilePhotoPath: String = "",
    val showGreetings: Boolean = true,
    /**
     * P3: one-time appearance migration marker. When false, the app adopts the new
     * Light + Sapphire Blue look exactly once (existing installs included), then never
     * touches the user's appearance again.
     */
    val p3AppearanceMigrated: Boolean = false,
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
    val showJournalPreviews: Boolean = false,
    // Calendar & Weekly Schedule Preferences (1 = Monday, 7 = Sunday, 0 = System default)
    val weekStartDay: Int = 1,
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
    val launcherWidgetTheme: String = "FOLLOW_APP",
    // Mochi Clay Widgets & Phase 3 Universal Widget Customization
    val showClayWidgets: Boolean = false,
    val widgetCustomizationEnabled: Boolean = false,
    val savedWidgetPresetsJson: String = "",
    val widgetFavoriteKinds: Set<String> = emptySet(),
    val widgetRecentKinds: List<String> = emptyList(),
    val widgetLayoutLocked: Boolean = false,
    // Project Legacy Phase 01: Streak Engine & disabled Streak Rescue extension point
    val streakRescuedDateIsos: Set<String> = emptySet(),
    val streakHighestObservedDateIso: String = "",
    val streakRescueEnabled: Boolean = false,
    // Project Legacy Phase 02: Discipline Ranking Engine persisted milestone records (rankId -> "dateIso|epochMs")
    val rankUnlockRecords: Map<String, String> = emptyMap(),
    // Project Legacy Phase 03: Anti-replay consumed temporary reward claims (never grants Premium authorization)
    val consumedRewardClaims: Set<String> = emptySet(),
    // Project Legacy Phase 04: Rank unlock celebration deduplication across restarts
    val celebratedRankIds: Set<String> = emptySet(),
    // Phase 5: Optional featured profile badge selection (empty = automatic highest earned rank)
    val featuredBadgeRankId: String = "",
    // Phase 5K: Optional Max Aura customization toggle (effective only for eligible 365-day Executors)
    val maxAuraEnabled: Boolean = true,
    // Phase 2C: Full daily completion celebration shown at most once per qualifying date
    val lastCelebratedAllDoneDateIso: String = "",
    // Phase 4: Smart Quick Actions, Linked Trackers, Focus Guard & Day Closing
    val waterCupSizeMl: Int = 250,
    val showSmartNextAction: Boolean = true,
    val showDayClosingPrompt: Boolean = true,
    val dayClosingReminderMinutes: Int = 19 * 60,
    val dismissedNextActionDateIso: String = "",
    val dismissedNextActionKeys: Set<String> = emptySet(),
    val dayClosingCompletedDateIso: String = "",
    val lastCreditedFocusStartEpochMs: Long = 0L,
    val activeFocusSessionAnchorMs: Long = 0L,
    // P1-B10.0.4: Executing Focus Engine, Profiles, Protection, Ambient Sound & Schedules
    val activeFocusElapsedRealtimeMs: Long = 0L,
    val activeFocusProfileId: String = "deep_work",
    val activeFocusBlockerMode: String = "BALANCED",
    val activeFocusCycleIndex: Int = 1,
    val activeFocusCyclesTotal: Int = 4,
    val activeFocusAutoStartBreak: Boolean = true,
    val activeFocusAutoStartNext: Boolean = false,
    val activeFocusAmbientSound: String = "NONE",
    val activeFocusAmbientVolume: Float = 0.45f,
    val focusProfilesJson: String = "",
    val focusSchedulesJson: String = "",
    val focusInterruptionsJson: String = "",
    val focusOnboardingCompleted: Boolean = false,
    val focusShowInNavbar: Boolean = true,
    val focusAccessibilityGuardEnabled: Boolean = false,
    val focusShortFormGuardEnabled: Boolean = false,
    val focusIntentionalDelaySeconds: Int = 5,
    val focusIntentionalAllowMinutes: Int = 10,
    val focusDailyGoalMinutes: Int = 60,
    val focusCustomPresetsCsv: String = "15,25,45,60,90",
    // P1-B10.0.4B: Authoritative session identity, planner block link, default tile profile, recovery buffer & schedule states
    val activeFocusSessionId: String = "",
    val activeFocusLinkedBlockId: Long = -1L,
    val focusDefaultProfileId: String = "deep_work",
    val focusPendingSessionJson: String = "",
    val focusSkippedScheduleKeys: Set<String> = emptySet(),
    val focusLastPromptedScheduleKeys: Set<String> = emptySet(),
    val focusAutoCompletePlannerBlock: Boolean = false,
    // P1-B10.0.4C: Focus protection, per-app daily limits, intentional opening, short-form toggles & local usage insights
    val focusProtectionEnabled: Boolean = true,
    val focusAllowedPackages: Set<String> = emptySet(),
    val focusAppLimitsJson: String = "",
    val focusAppRestrictionsJson: String = "",
    val focusDailyUsageHistoryJson: String = "",
    val focusShortFormYouTubeEnabled: Boolean = true,
    val focusShortFormInstagramEnabled: Boolean = true,
    val focusShortFormOtherEnabled: Boolean = true,
    val focusLimitDuringFocus: Boolean = true,
    val focusLimitDuringSchedules: Boolean = true,
    val focusLimitAllDayEnabled: Boolean = false,
    val focusLimitWarningEnabled: Boolean = true,
    val focusOpenCooldownSeconds: Int = 0,
    val focusUnverifiedShortFormPackages: Set<String> = emptySet(),
    // P1-B9.2: Persistent lightweight Skip keys ("taskId|dateIso") for standalone TaskEntity rows without schema migration
    val skippedTaskKeys: Set<String> = emptySet(),
    // P1-B10.0.5: Brain Dump Inbox, Evening Review (strictly opt-in), Quick Capture & Share to Executing
    val eveningInboxReviewEnabled: Boolean = false,
    val eveningInboxReviewTimeMinutes: Int = 20 * 60,
    val lastEveningReviewPromptDateIso: String = "",
    val shareDefaultDestination: String = "ASK",
    val quickCaptureDefaultDestination: String = "INBOX",
    // P1-B10.0.6: Habit Customization, Guided Routines, Personal Intelligence, Quiet Hours, Welcome Back & Quotes
    val recentHabitEmojis: List<String> = emptyList(),
    val recentHabitColorHexes: List<Long> = emptyList(),
    val atRiskPredictorAlertsEnabled: Boolean = false,
    val dismissedRiskHabitKeys: Set<String> = emptySet(),
    val welcomeBackEnabled: Boolean = true,
    val quietHoursWeekdaysMask: Int = 0b1111111,
    val morningSummaryEnabled: Boolean = false,
    val morningSummaryTimeMinutes: Int = 7 * 60 + 30,
    val showDailyQuotes: Boolean = true,
    val favoriteQuoteIds: Set<Int> = emptySet(),
    // P1-B10.0.6 transient runtime state (excluded from backups on restore)
    val lastForegroundVisitEpochMs: Long = 0L,
    val welcomeBackPromptedInactivityKey: String = "",
    val guidedRoutineStateJson: String = "",
    val missedQuietRemindersJson: String = "",
    val dailyQuoteRefreshOffset: Int = 0,
    val dailyQuoteRefreshDateIso: String = "",
    // P1-B10.0.7: Voice Journal, Markdown Export, Streak Freeze, Variable Rewards, Commitments, Launcher Icon
    val voiceJournalIncludeInBackup: Boolean = false,
    val voiceJournalEncryptFiles: Boolean = true,
    val markdownExportEnabled: Boolean = false,
    val markdownExportUri: String = "",
    val markdownAutoExportEnabled: Boolean = false,
    val markdownAutoExportTimeMinutes: Int = 22 * 60,
    val markdownIncludeFrontmatter: Boolean = true,
    val markdownIncludeAudioLinks: Boolean = true,
    val markdownManifestJson: String = "{}",
    val lastMarkdownExportMillis: Long = 0L,
    val streakFreezeEnabled: Boolean = true,
    val autoStreakFreezeEnabled: Boolean = true,
    val streakFreezeTokens: Int = 0,
    val streakFreezeMaxTokens: Int = 3,
    val streakFreezeEarnIntervalDays: Int = 7,
    val streakFreezeRecoveryWindowHours: Int = 48,
    val streakFreezeEarnedMilestones: Int = 0,
    val streakProtectionHistoryJson: String = "[]",
    val variableRewardsEnabled: Boolean = false,
    val variableRewardDailyXpCap: Int = 50,
    val variableRewardAnimationsEnabled: Boolean = true,
    val variableRewardSoundEnabled: Boolean = true,
    val variableRewardUnlockedAchievements: Set<String> = emptySet(),
    val variableRewardUnlockedCosmetics: Set<String> = emptySet(),
    val variableRewardTotalBonusXp: Int = 0,
    val commitmentsGlobalEnabled: Boolean = true,
    val commitmentReminderEnabled: Boolean = true,
    // P1-B10.1 grouped settings (keeps AppSettings constructor well under JVM 255-slot limit)
    val gamificationV2: GamificationExtensionSettings = GamificationExtensionSettings(),
    val launcherIconKey: String = "ORIGINAL",
    // Google Drive Manual Export / Sync
    val cloudSyncEnabled: Boolean = false,
    val cloudSyncUri: String = "",
    val lastCloudSyncAtMillis: Long = 0L,
    val lastLocalBackupAtMillis: Long = 0L,
    // P1-B10.0.8: Interactive Onboarding Resume, Feature Discovery & Milestone Feedback
    val onboardingLastStep: Int = 0,
    val onboardingPersonaIds: Set<String> = emptySet(),
    val dismissedFeatureDiscoveryIds: Set<String> = emptySet(),
    val lastFeedbackPromptMilestoneCount: Int = 0,
    val feedbackPromptDismissed: Boolean = false,
    // P1-B10.0.9A: Immersive Book Reader Preferences grouped to stay well under JVM 255-slot constructor limit
    val readerV1: ReaderExtensionSettings = ReaderExtensionSettings(),
    // P2.1: Google Account & Cloud Backup settings grouped in a nested extension block
    val cloudAccountV1: `in`.evorez.executing.domain.model.CloudAccountExtensionSettings =
        `in`.evorez.executing.domain.model.CloudAccountExtensionSettings(),
    // P1-B10.2A: Digital Diary & Stationery settings grouped in a nested extension block
    val diaryV1: `in`.evorez.executing.domain.model.DiaryExtensionSettings =
        `in`.evorez.executing.domain.model.DiaryExtensionSettings()
) {
    val readerThemeId: String get() = readerV1.readerThemeId
    val readerCustomThemeJson: String get() = readerV1.readerCustomThemeJson
    val readerFontFamily: String get() = readerV1.readerFontFamily
    val readerFontSizeSp: Float get() = readerV1.readerFontSizeSp
    val readerFontWeight: Int get() = readerV1.readerFontWeight
    val readerLineSpacingMultiplier: Float get() = readerV1.readerLineSpacingMultiplier
    val readerParagraphSpacingDp: Float get() = readerV1.readerParagraphSpacingDp
    val readerHorizontalMarginDp: Float get() = readerV1.readerHorizontalMarginDp
    val readerTextAlign: String get() = readerV1.readerTextAlign
    val readerPageAnimation: String get() = readerV1.readerPageAnimation
    val readerVerticalScrollMode: Boolean get() = readerV1.readerVerticalScrollMode
    val readerDirectionRtl: Boolean get() = readerV1.readerDirectionRtl
    val readerBrightnessOverride: Float get() = readerV1.readerBrightnessOverride
    val readerKeepScreenAwake: Boolean get() = readerV1.readerKeepScreenAwake
    val readerDailyGoalMinutes: Int get() = readerV1.readerDailyGoalMinutes
    val readerDefaultDepth: String get() = readerV1.readerDefaultDepth
    val localTemporaryEditionPassJson: String get() = gamificationV2.localTemporaryEditionPassJson
    val lastManualEditionSelectMillis: Long get() = gamificationV2.lastManualEditionSelectMillis
    val pendingInitiationCelebrationRankId: String get() = gamificationV2.pendingInitiationCelebrationRankId
    val unlockedAlternativeCosmeticIds: Set<String> get() = gamificationV2.unlockedAlternativeCosmeticIds
    val streakRecoveryChallengesJson: String get() = gamificationV2.streakRecoveryChallengesJson
    val variableRewardTempCosmeticsJson: String get() = gamificationV2.variableRewardTempCosmeticsJson
    val variableRewardDailyRollLimit: Int get() = gamificationV2.variableRewardDailyRollLimit
    val commitmentAccountabilityConfigsJson: String get() = gamificationV2.commitmentAccountabilityConfigsJson

    fun resolvedFirstDayOfWeek(locale: java.util.Locale = java.util.Locale.getDefault()): java.time.DayOfWeek = when (weekStartDay) {
        1 -> java.time.DayOfWeek.MONDAY
        7 -> java.time.DayOfWeek.SUNDAY
        else -> java.time.temporal.WeekFields.of(locale).firstDayOfWeek
    }

    fun canShowJournalPreviews(): Boolean = showJournalPreviews && !appLockEnabled

    fun parsedLocalTemporaryEditionPass(): `in`.evorez.executing.domain.engine.TemporaryEditionPassState? =
        `in`.evorez.executing.domain.engine.EntitlementResolver.decodeEditionPass(localTemporaryEditionPassJson)

    fun toReaderPreferencesState(): `in`.evorez.executing.domain.model.ReaderPreferencesState {
        val custom = if (readerCustomThemeJson.isNotBlank()) {
            runCatching {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString<`in`.evorez.executing.domain.model.CustomReaderTheme>(readerCustomThemeJson)
            }.getOrDefault(`in`.evorez.executing.domain.model.CustomReaderTheme())
        } else {
            `in`.evorez.executing.domain.model.CustomReaderTheme()
        }
        val depth = runCatching {
            `in`.evorez.executing.domain.model.ReadingDepth.valueOf(readerDefaultDepth)
        }.getOrDefault(`in`.evorez.executing.domain.model.ReadingDepth.STANDARD)
        return `in`.evorez.executing.domain.model.ReaderPreferencesState(
            themeId = `in`.evorez.executing.domain.model.ReaderThemeId.fromId(readerThemeId),
            customTheme = custom,
            fontFamily = `in`.evorez.executing.domain.model.ReaderFontFamilyOption.fromId(readerFontFamily),
            fontSizeSp = (readerFontSizeSp.takeIf { it.isFinite() } ?: 18.5f).coerceIn(13f, 30f),
            fontWeight = if (readerFontWeight in listOf(400, 500, 600)) readerFontWeight else 400,
            lineSpacingMultiplier = (readerLineSpacingMultiplier.takeIf { it.isFinite() } ?: 1.55f).coerceIn(1.2f, 2.2f),
            paragraphSpacingDp = (readerParagraphSpacingDp.takeIf { it.isFinite() } ?: 14f).coerceIn(6f, 28f),
            horizontalMarginDp = (readerHorizontalMarginDp.takeIf { it.isFinite() } ?: 24f).coerceIn(12f, 48f),
            textAlign = `in`.evorez.executing.domain.model.ReaderTextAlignOption.fromId(readerTextAlign),
            pageAnimation = `in`.evorez.executing.domain.model.ReaderPageAnimation.fromId(readerPageAnimation),
            verticalScrollMode = readerVerticalScrollMode,
            directionRtl = readerDirectionRtl,
            brightnessOverride = readerBrightnessOverride.takeIf { it.isFinite() }?.let { if (it < 0f) -1f else it.coerceIn(0.05f, 1f) } ?: -1f,
            keepScreenAwake = readerKeepScreenAwake,
            dailyGoalMinutes = readerDailyGoalMinutes.coerceIn(5, 180),
            defaultDepth = depth
        )
    }

    fun withReaderPreferences(state: `in`.evorez.executing.domain.model.ReaderPreferencesState): AppSettings = copy(
        readerV1 = ReaderExtensionSettings(
            readerThemeId = state.themeId.name,
            readerCustomThemeJson = kotlinx.serialization.json.Json.encodeToString(
                `in`.evorez.executing.domain.model.CustomReaderTheme.serializer(),
                state.customTheme
            ),
            readerFontFamily = state.fontFamily.name,
            readerFontSizeSp = state.fontSizeSp.coerceIn(13f, 30f),
            readerFontWeight = if (state.fontWeight in listOf(400, 500, 600)) state.fontWeight else 400,
            readerLineSpacingMultiplier = state.lineSpacingMultiplier.coerceIn(1.2f, 2.2f),
            readerParagraphSpacingDp = state.paragraphSpacingDp.coerceIn(6f, 28f),
            readerHorizontalMarginDp = state.horizontalMarginDp.coerceIn(12f, 48f),
            readerTextAlign = state.textAlign.name,
            readerPageAnimation = state.pageAnimation.name,
            readerVerticalScrollMode = state.verticalScrollMode,
            readerDirectionRtl = state.directionRtl,
            readerBrightnessOverride = if (state.brightnessOverride < 0f) -1f else state.brightnessOverride.coerceIn(0.05f, 1f),
            readerKeepScreenAwake = state.keepScreenAwake,
            readerDailyGoalMinutes = state.dailyGoalMinutes.coerceIn(5, 180),
            readerDefaultDepth = state.defaultDepth.name
        )
    )
}

/**
 * Pure sanitization, parsing, and bounded retention helper for [AppSettings.skippedTaskKeys].
 */
object SkippedTaskKeyStore {
    const val MAX_SKIPPED_TASK_KEYS = 500

    fun formatKey(taskId: Long, dateIso: String): String = "$taskId|$dateIso"

    fun parseKey(key: String): Pair<Long, String>? {
        val idx = key.indexOf('|')
        if (idx <= 0 || idx >= key.lastIndex) return null
        val id = key.substring(0, idx).trim().toLongOrNull()?.takeIf { it > 0L } ?: return null
        val dateIso = key.substring(idx + 1).trim()
        val parsed = runCatching { java.time.LocalDate.parse(dateIso) }.getOrNull() ?: return null
        return id to parsed.toString()
    }

    fun removeTaskKeys(keys: Set<String>, taskId: Long): Set<String> {
        if (keys.isEmpty() || taskId <= 0L) return keys
        val prefix = "$taskId|"
        return keys.filterNot { it.startsWith(prefix) }.toSet()
    }

    /**
     * Normalizes and validates skipped task keys against live tasks when [validTasksById] is provided
     * (`taskId -> (dateIso, isCompleted)`). Valid keys are NEVER silently truncated by default
     * ([maxSize] = null) so active skips beyond 500 entries are always preserved.
     */
    fun sanitize(
        keys: Set<String>,
        validTasksById: Map<Long, Pair<String, Boolean>>? = null,
        maxSize: Int? = null
    ): Set<String> {
        if (keys.isEmpty()) return emptySet()
        val sorted = keys.asSequence()
            .mapNotNull { raw ->
                val (id, dateIso) = parseKey(raw) ?: return@mapNotNull null
                if (validTasksById != null) {
                    val taskInfo = validTasksById[id] ?: return@mapNotNull null
                    val (taskDateIso, isCompleted) = taskInfo
                    if (isCompleted || taskDateIso != dateIso) return@mapNotNull null
                }
                Triple(formatKey(id, dateIso), dateIso, id)
            }
            .distinctBy { it.first }
            .sortedWith(compareByDescending<Triple<String, String, Long>> { it.second }.thenByDescending { it.third })
        val limited = if (maxSize != null) sorted.take(maxSize.coerceAtLeast(1)) else sorted
        return limited
            .map { it.first }
            .toCollection(linkedSetOf())
    }
}
