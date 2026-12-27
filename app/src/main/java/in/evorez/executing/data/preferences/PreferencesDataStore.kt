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

private val Context.executingDataStore: DataStore<Preferences> by preferencesDataStore(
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

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val P3_APPEARANCE_MIGRATED = booleanPreferencesKey("p3_appearance_migrated")
        val APP_EDITION = stringPreferencesKey("app_edition")
        val VERTEX_DARK_MODE = booleanPreferencesKey("vertex_dark_mode")
        val VERTEX_WIDGET_STYLE = stringPreferencesKey("vertex_widget_style")
        val NEON_DARK_MODE = booleanPreferencesKey("neon_dark_mode")
        val LUMINA_DARK_MODE = booleanPreferencesKey("lumina_dark_mode")
        val MOCHI_DARK_MODE = booleanPreferencesKey("mochi_dark_mode")
        val MOCHI_WIDGET_LAYOUT = stringPreferencesKey("mochi_widget_layout_json")
        val UNIVERSAL_WIDGET_LAYOUTS = stringPreferencesKey("universal_widget_layouts_json")
        val BASE_APPEARANCE = stringPreferencesKey("base_appearance")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val EDITION_ACCENTS = stringPreferencesKey("edition_accents")
        val EDITION_VIBRANCIES = stringPreferencesKey("edition_vibrancies")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val LITE_MODE = booleanPreferencesKey("lite_mode")
        val GLASS_EFFECTS = booleanPreferencesKey("glass_effects")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val SURFACE_TRANSPARENCY = floatPreferencesKey("surface_transparency")
        val BG_ILLUSTRATION = booleanPreferencesKey("bg_illustration")
        val ACCENT_INTENSITY = floatPreferencesKey("accent_intensity")
        val LUMINA_GLOW_STYLE = stringPreferencesKey("lumina_glow_style")
        val LUMINA_GLOW_INTENSITY = floatPreferencesKey("lumina_glow_intensity")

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
        val SHOW_JOURNAL_PREVIEWS = booleanPreferencesKey("show_journal_previews")
        val WEEK_START_DAY = intPreferencesKey("week_start_day")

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
        val LAUNCHER_WIDGET_THEME = stringPreferencesKey("launcher_widget_theme")
        val SHOW_CLAY_WIDGETS = booleanPreferencesKey("show_clay_widgets")
        val WIDGET_CUSTOMIZATION_ENABLED = booleanPreferencesKey("widget_customization_enabled")
        val SAVED_WIDGET_PRESETS = stringPreferencesKey("saved_widget_presets_json")
        val WIDGET_FAVORITE_KINDS = stringPreferencesKey("widget_favorite_kinds")
        val WIDGET_RECENT_KINDS = stringPreferencesKey("widget_recent_kinds")
        val WIDGET_LAYOUT_LOCKED = booleanPreferencesKey("widget_layout_locked")
        val LAST_CELEBRATED_ALL_DONE_DATE = stringPreferencesKey("last_celebrated_all_done_date")
        val STREAK_RESCUED_DATES = stringPreferencesKey("streak_rescued_dates")
        val STREAK_HIGHEST_DATE = stringPreferencesKey("streak_highest_observed_date")
        val STREAK_RESCUE_ENABLED = booleanPreferencesKey("streak_rescue_enabled")
        val RANK_UNLOCK_RECORDS = stringPreferencesKey("rank_unlock_records")
        val CONSUMED_REWARD_CLAIMS = stringPreferencesKey("consumed_reward_claims")
        val CELEBRATED_RANK_IDS = stringPreferencesKey("celebrated_rank_ids")
        val FEATURED_BADGE_RANK_ID = stringPreferencesKey("featured_badge_rank_id")
        val MAX_AURA_ENABLED = booleanPreferencesKey("max_aura_enabled")
        val WATER_CUP_SIZE_ML = intPreferencesKey("water_cup_size_ml")
        val SHOW_SMART_NEXT_ACTION = booleanPreferencesKey("show_smart_next_action")
        val SHOW_DAY_CLOSING_PROMPT = booleanPreferencesKey("show_day_closing_prompt")
        val DAY_CLOSING_REMINDER_MINUTES = intPreferencesKey("day_closing_reminder_minutes")
        val DISMISSED_NEXT_ACTION_DATE = stringPreferencesKey("dismissed_next_action_date")
        val DISMISSED_NEXT_ACTION_KEYS = stringPreferencesKey("dismissed_next_action_keys")
        val DAY_CLOSING_COMPLETED_DATE = stringPreferencesKey("day_closing_completed_date")
        val LAST_CREDITED_FOCUS_START_MS = longPreferencesKey("last_credited_focus_start_ms")
        val AF_SESSION_ANCHOR_MS = longPreferencesKey("af_session_anchor_ms")
        val AF_ELAPSED_REALTIME_MS = longPreferencesKey("af_elapsed_realtime_ms")
        val AF_PROFILE_ID = stringPreferencesKey("af_profile_id")
        val AF_BLOCKER_MODE = stringPreferencesKey("af_blocker_mode")
        val AF_CYCLE_INDEX = intPreferencesKey("af_cycle_index")
        val AF_CYCLES_TOTAL = intPreferencesKey("af_cycles_total")
        val AF_AUTO_BREAK = booleanPreferencesKey("af_auto_break")
        val AF_AUTO_NEXT = booleanPreferencesKey("af_auto_next")
        val AF_AMBIENT_SOUND = stringPreferencesKey("af_ambient_sound")
        val AF_AMBIENT_VOLUME = floatPreferencesKey("af_ambient_volume")
        val FOCUS_PROFILES_JSON = stringPreferencesKey("focus_profiles_json")
        val FOCUS_SCHEDULES_JSON = stringPreferencesKey("focus_schedules_json")
        val FOCUS_INTERRUPTIONS_JSON = stringPreferencesKey("focus_interruptions_json")
        val FOCUS_ONBOARDING_COMPLETED = booleanPreferencesKey("focus_onboarding_completed")
        val FOCUS_SHOW_IN_NAVBAR = booleanPreferencesKey("focus_show_in_navbar")
        val FOCUS_A11Y_GUARD = booleanPreferencesKey("focus_a11y_guard")
        val FOCUS_SHORT_FORM_GUARD = booleanPreferencesKey("focus_short_form_guard")
        val FOCUS_INTENTIONAL_DELAY_SEC = intPreferencesKey("focus_intentional_delay_sec")
        val FOCUS_INTENTIONAL_ALLOW_MIN = intPreferencesKey("focus_intentional_allow_min")
        val FOCUS_DAILY_GOAL_MIN = intPreferencesKey("focus_daily_goal_min")
        val FOCUS_CUSTOM_PRESETS_CSV = stringPreferencesKey("focus_custom_presets_csv")
        val AF_SESSION_ID = stringPreferencesKey("af_session_id")
        val AF_BLOCK_ID = longPreferencesKey("af_block_id")
        val FOCUS_DEFAULT_PROFILE_ID = stringPreferencesKey("focus_default_profile_id")
        val FOCUS_PENDING_SESSION_JSON = stringPreferencesKey("focus_pending_session_json")
        val FOCUS_SKIPPED_SCHEDULE_KEYS = stringPreferencesKey("focus_skipped_schedule_keys")
        val FOCUS_PROMPTED_SCHEDULE_KEYS = stringPreferencesKey("focus_prompted_schedule_keys")
        val FOCUS_AUTO_COMPLETE_PLANNER_BLOCK = booleanPreferencesKey("focus_auto_complete_planner_block")
        val FOCUS_PROTECTION_ENABLED = booleanPreferencesKey("focus_protection_enabled")
        val FOCUS_ALLOWED_PACKAGES = stringPreferencesKey("focus_allowed_packages")
        val FOCUS_APP_LIMITS_JSON = stringPreferencesKey("focus_app_limits_json")
        val FOCUS_APP_RESTRICTIONS_JSON = stringPreferencesKey("focus_app_restrictions_json")
        val FOCUS_DAILY_USAGE_HISTORY_JSON = stringPreferencesKey("focus_daily_usage_history_json")
        val FOCUS_SHORT_FORM_YT = booleanPreferencesKey("focus_short_form_yt")
        val FOCUS_SHORT_FORM_IG = booleanPreferencesKey("focus_short_form_ig")
        val FOCUS_SHORT_FORM_OTHER = booleanPreferencesKey("focus_short_form_other")
        val FOCUS_LIMIT_DURING_FOCUS = booleanPreferencesKey("focus_limit_during_focus")
        val FOCUS_LIMIT_DURING_SCHEDULES = booleanPreferencesKey("focus_limit_during_schedules")
        val FOCUS_LIMIT_ALL_DAY = booleanPreferencesKey("focus_limit_all_day")
        val FOCUS_LIMIT_WARNING_ENABLED = booleanPreferencesKey("focus_limit_warning_enabled")
        val FOCUS_OPEN_COOLDOWN_SEC = intPreferencesKey("focus_open_cooldown_sec")
        val FOCUS_UNVERIFIED_SHORT_FORM_PKGS = stringPreferencesKey("focus_unverified_short_form_pkgs")
        val SKIPPED_TASK_KEYS = stringPreferencesKey("skipped_task_keys")
        val EVENING_INBOX_REVIEW_ENABLED = booleanPreferencesKey("evening_inbox_review_enabled")
        val EVENING_INBOX_REVIEW_TIME_MIN = intPreferencesKey("evening_inbox_review_time_min")
        val LAST_EVENING_REVIEW_PROMPT_DATE = stringPreferencesKey("last_evening_review_prompt_date")
        val SHARE_DEFAULT_DESTINATION = stringPreferencesKey("share_default_destination")
        val QUICK_CAPTURE_DEFAULT_DESTINATION = stringPreferencesKey("quick_capture_default_destination")
        val RECENT_HABIT_EMOJIS = stringPreferencesKey("recent_habit_emojis")
        val RECENT_HABIT_COLOR_HEXES = stringPreferencesKey("recent_habit_color_hexes")
        val AT_RISK_ALERTS_ENABLED = booleanPreferencesKey("at_risk_alerts_enabled")
        val DISMISSED_RISK_HABIT_KEYS = stringPreferencesKey("dismissed_risk_habit_keys")
        val WELCOME_BACK_ENABLED = booleanPreferencesKey("welcome_back_enabled")
        val QUIET_WEEKDAYS_MASK = intPreferencesKey("quiet_weekdays_mask")
        val MORNING_SUMMARY_ENABLED = booleanPreferencesKey("morning_summary_enabled")
        val MORNING_SUMMARY_TIME_MIN = intPreferencesKey("morning_summary_time_min")
        val SHOW_DAILY_QUOTES = booleanPreferencesKey("show_daily_quotes")
        val FAVORITE_QUOTE_IDS = stringPreferencesKey("favorite_quote_ids")
        val LAST_FOREGROUND_VISIT_MS = longPreferencesKey("last_foreground_visit_ms")
        val WELCOME_BACK_PROMPTED_KEY = stringPreferencesKey("welcome_back_prompted_key")
        val GUIDED_ROUTINE_STATE_JSON = stringPreferencesKey("guided_routine_state_json")
        val MISSED_QUIET_REMINDERS_JSON = stringPreferencesKey("missed_quiet_reminders_json")
        val DAILY_QUOTE_REFRESH_OFFSET = intPreferencesKey("daily_quote_refresh_offset")
        val DAILY_QUOTE_REFRESH_DATE = stringPreferencesKey("daily_quote_refresh_date")
        val VOICE_INCLUDE_IN_BACKUP = booleanPreferencesKey("voice_include_in_backup")
        val VOICE_ENCRYPT_FILES = booleanPreferencesKey("voice_encrypt_files")
        val MD_EXPORT_ENABLED = booleanPreferencesKey("md_export_enabled")
        val MD_EXPORT_URI = stringPreferencesKey("md_export_uri")
        val MD_AUTO_EXPORT_ENABLED = booleanPreferencesKey("md_auto_export_enabled")
        val MD_AUTO_EXPORT_TIME_MIN = intPreferencesKey("md_auto_export_time_min")
        val MD_INCLUDE_FRONTMATTER = booleanPreferencesKey("md_include_frontmatter")
        val MD_INCLUDE_AUDIO_LINKS = booleanPreferencesKey("md_include_audio_links")
        val MD_MANIFEST_JSON = stringPreferencesKey("md_manifest_json")
        val MD_LAST_EXPORT_MS = longPreferencesKey("md_last_export_ms")
        val FREEZE_ENABLED = booleanPreferencesKey("freeze_enabled")
        val FREEZE_AUTO_ENABLED = booleanPreferencesKey("freeze_auto_enabled")
        val FREEZE_TOKENS = intPreferencesKey("freeze_tokens")
        val FREEZE_MAX_TOKENS = intPreferencesKey("freeze_max_tokens")
        val FREEZE_EARN_INTERVAL = intPreferencesKey("freeze_earn_interval")
        val FREEZE_RECOVERY_HOURS = intPreferencesKey("freeze_recovery_hours")
        val FREEZE_EARNED_MILESTONES = intPreferencesKey("freeze_earned_milestones")
        val FREEZE_HISTORY_JSON = stringPreferencesKey("freeze_history_json")
        val VAR_REWARD_ENABLED = booleanPreferencesKey("var_reward_enabled")
        val VAR_REWARD_DAILY_CAP = intPreferencesKey("var_reward_daily_cap")
        val VAR_REWARD_ANIM = booleanPreferencesKey("var_reward_anim")
        val VAR_REWARD_SOUND = booleanPreferencesKey("var_reward_sound")
        val VAR_REWARD_ACHIEVEMENTS = stringPreferencesKey("var_reward_achievements")
        val VAR_REWARD_COSMETICS = stringPreferencesKey("var_reward_cosmetics")
        val VAR_REWARD_TOTAL_XP = intPreferencesKey("var_reward_total_xp")
        val COMMITMENTS_GLOBAL_ENABLED = booleanPreferencesKey("commitments_global_enabled")
        val COMMITMENT_REMINDER_ENABLED = booleanPreferencesKey("commitment_reminder_enabled")
        val LOCAL_TEMP_EDITION_PASS_JSON = stringPreferencesKey("local_temp_edition_pass_json")
        val LAST_MANUAL_EDITION_SELECT_MS = longPreferencesKey("last_manual_edition_select_ms")
        val PENDING_INITIATION_CELEBRATION_RANK_ID = stringPreferencesKey("pending_initiation_celebration_rank_id")
        val UNLOCKED_ALT_COSMETIC_IDS = stringPreferencesKey("unlocked_alt_cosmetic_ids")
        val STREAK_RECOVERY_CHALLENGES_JSON = stringPreferencesKey("streak_recovery_challenges_json")
        val VAR_REWARD_TEMP_COSMETICS_JSON = stringPreferencesKey("var_reward_temp_cosmetics_json")
        val VAR_REWARD_DAILY_ROLL_LIMIT = intPreferencesKey("var_reward_daily_roll_limit")
        val COMMITMENT_ACCOUNTABILITY_CONFIGS_JSON = stringPreferencesKey("commitment_accountability_configs_json")
        val LAUNCHER_ICON_KEY = stringPreferencesKey("launcher_icon_key")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val CLOUD_SYNC_URI = stringPreferencesKey("cloud_sync_uri")
        val LAST_CLOUD_SYNC_MS = longPreferencesKey("last_cloud_sync_ms")
        val LAST_LOCAL_BACKUP_MS = longPreferencesKey("last_local_backup_ms")
        val ONBOARDING_LAST_STEP = intPreferencesKey("onboarding_last_step")
        val ONBOARDING_PERSONA_IDS = stringPreferencesKey("onboarding_persona_ids")
        val DISMISSED_FEATURE_DISCOVERY_IDS = stringPreferencesKey("dismissed_feature_discovery_ids")
        val LAST_FEEDBACK_MILESTONE_COUNT = intPreferencesKey("last_feedback_milestone_count")
        val FEEDBACK_PROMPT_DISMISSED = booleanPreferencesKey("feedback_prompt_dismissed")
        val READER_THEME_ID = stringPreferencesKey("reader_theme_id")
        val READER_CUSTOM_THEME_JSON = stringPreferencesKey("reader_custom_theme_json")
        val READER_FONT_FAMILY = stringPreferencesKey("reader_font_family")
        val READER_FONT_SIZE_SP = floatPreferencesKey("reader_font_size_sp")
        val READER_FONT_WEIGHT = intPreferencesKey("reader_font_weight")
        val READER_LINE_SPACING = floatPreferencesKey("reader_line_spacing")
        val READER_PARAGRAPH_SPACING = floatPreferencesKey("reader_paragraph_spacing")
        val READER_HORIZONTAL_MARGIN = floatPreferencesKey("reader_horizontal_margin")
        val READER_TEXT_ALIGN = stringPreferencesKey("reader_text_align")
        val READER_PAGE_ANIMATION = stringPreferencesKey("reader_page_animation")
        val READER_VERTICAL_SCROLL = booleanPreferencesKey("reader_vertical_scroll")
        val READER_DIRECTION_RTL = booleanPreferencesKey("reader_direction_rtl")
        val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
        val READER_KEEP_AWAKE = booleanPreferencesKey("reader_keep_awake")
        val READER_DAILY_GOAL_MIN = intPreferencesKey("reader_daily_goal_min")
        val READER_DEFAULT_DEPTH = stringPreferencesKey("reader_default_depth")
        val CLOUD_ACCOUNT_V1_JSON = stringPreferencesKey("cloud_account_v1_json")
        val DIARY_V1_JSON = stringPreferencesKey("diary_v1_json")
    }

    val settingsFlow: Flow<AppSettings> = context.executingDataStore.data.map { mapPreferences(it) }

    private fun prefBool(p: Preferences, key: Preferences.Key<Boolean>, default: Boolean): Boolean =
        p[key] ?: default

    private fun prefStr(p: Preferences, key: Preferences.Key<String>, default: String = ""): String =
        p[key] ?: default

    private fun prefNonBlankStr(p: Preferences, key: Preferences.Key<String>, default: String): String =
        p[key]?.takeIf { it.isNotBlank() } ?: default

    private fun prefInt(p: Preferences, key: Preferences.Key<Int>, default: Int): Int =
        p[key] ?: default

    private fun prefLong(p: Preferences, key: Preferences.Key<Long>, default: Long): Long =
        p[key] ?: default

    private fun prefFloat(p: Preferences, key: Preferences.Key<Float>, default: Float): Float =
        p[key] ?: default

    private inline fun <reified T : Enum<T>> prefEnum(p: Preferences, key: Preferences.Key<String>, default: T): T =
        p[key]?.let { safeEnum(it, default) } ?: default

    private fun mapPreferences(p: Preferences): AppSettings {
        val base = AppSettings()
        val s1 = applyAppearancePreferences(base, p)
        val s2 = applyCoreAndNotificationPreferences(s1, p, base.userMantra)
        val s3 = applyFocusPreferences(s2, p)
        val s4 = applyGrowthAndOnboardingPreferences(s3, p)
        return applyReaderPreferences(s4, p)
    }

    private fun applyAppearancePreferences(base: AppSettings, p: Preferences): AppSettings {
        val parsedIntensity = p[Keys.HAPTIC_INTENSITY]?.let { safeEnum(it, HapticIntensity.STANDARD) }
        val hapticsEnabled = prefBool(p, Keys.HAPTICS, parsedIntensity != HapticIntensity.OFF)
        val hapticIntensity = when {
            !hapticsEnabled -> HapticIntensity.OFF
            parsedIntensity != null && parsedIntensity != HapticIntensity.OFF -> parsedIntensity
            else -> HapticIntensity.STANDARD
        }
        val deletedTemplates = parseStringSet(p[Keys.DELETED_BUILTIN_TEMPLATES])
        return base.copy(
            onboardingCompleted = prefBool(p, Keys.ONBOARDING, false),
            appEdition = migrateAppEdition(p[Keys.APP_EDITION]),
            vertexDarkMode = prefBool(p, Keys.VERTEX_DARK_MODE, true),
            vertexWidgetStyle = prefStr(p, Keys.VERTEX_WIDGET_STYLE, "MODERN"),
            neonDarkMode = prefBool(p, Keys.NEON_DARK_MODE, true),
            luminaDarkMode = prefBool(p, Keys.LUMINA_DARK_MODE, false),
            mochiDarkMode = prefBool(p, Keys.MOCHI_DARK_MODE, false),
            mochiWidgetLayoutJson = prefStr(p, Keys.MOCHI_WIDGET_LAYOUT),
            universalWidgetLayoutsJson = prefStr(p, Keys.UNIVERSAL_WIDGET_LAYOUTS),
            baseAppearance = migrateBaseAppearance(p[Keys.BASE_APPEARANCE]),
            accentPalette = prefEnum(p, Keys.ACCENT_PALETTE, AccentPalette.SAPPHIRE),
            editionAccentIds = parseEditionAccents(p[Keys.EDITION_ACCENTS]),
            editionVibrancies = parseEditionVibrancies(p[Keys.EDITION_VIBRANCIES]),
            cardDensity = prefEnum(p, Keys.CARD_DENSITY, CardDensity.COMFORTABLE),
            liteMode = prefBool(p, Keys.LITE_MODE, false),
            glassEffectsEnabled = prefBool(p, Keys.GLASS_EFFECTS, true),
            blurIntensity = prefFloat(p, Keys.BLUR_INTENSITY, 1.0f),
            surfaceTransparency = prefFloat(p, Keys.SURFACE_TRANSPARENCY, 0.85f),
            backgroundIllustrationEnabled = prefBool(p, Keys.BG_ILLUSTRATION, true),
            accentIntensity = prefFloat(p, Keys.ACCENT_INTENSITY, 1.0f),
            luminaGlowStyle = prefEnum(p, Keys.LUMINA_GLOW_STYLE, LuminaGlowStyle.WHITE),
            luminaGlowIntensity = prefFloat(p, Keys.LUMINA_GLOW_INTENSITY, 0.55f).coerceIn(0f, 1f),
            fontChoice = prefEnum(p, Keys.FONT_CHOICE, FontChoice.DEFAULT),
            fontScaleMultiplier = prefFloat(p, Keys.FONT_SCALE, 1.0f),
            headingFontChoice = prefEnum(p, Keys.HEADING_FONT, FontChoice.DEFAULT),
            headingOnlyCustomFont = prefBool(p, Keys.HEADING_ONLY_CUSTOM, false),
            notebookJournalTypography = prefBool(p, Keys.NOTEBOOK_JOURNAL_TYPO, true),
            journalFont = prefEnum(p, Keys.JOURNAL_FONT, JournalFontStyle.DEFAULT),
            deletedBuiltInTemplateIds = deletedTemplates,
            navStyle = prefEnum(p, Keys.NAV_STYLE, NavStyle.MINIMAL_FLOATING),
            glassIntensity = prefFloat(p, Keys.GLASS_INTENSITY, 0.85f),
            animationIntensity = prefFloat(p, Keys.ANIM_INTENSITY, 1.0f),
            graphicsQuality = prefEnum(p, Keys.GRAPHICS_QUALITY, GraphicsQuality.HIGH),
            showNavLabels = prefBool(p, Keys.SHOW_NAV_LABELS, true),
            autoHideNavOnScroll = prefBool(p, Keys.AUTO_HIDE_NAV_ON_SCROLL, false),
            hapticsEnabled = hapticsEnabled,
            hapticIntensity = hapticIntensity,
            reducedMotion = prefBool(p, Keys.REDUCED_MOTION, false),
            highRefreshRatePreferred = prefBool(p, Keys.HIGH_REFRESH_PREFERRED, true),
            launcherIconKey = prefNonBlankStr(p, Keys.LAUNCHER_ICON_KEY, "ORIGINAL")
        )
    }

    private fun applyCoreAndNotificationPreferences(
        base: AppSettings,
        p: Preferences,
        defaultMantra: String
    ): AppSettings {
        val order = p[Keys.HOME_ORDER]?.split(",")?.mapNotNull { name ->
            runCatching { HomeSectionKey.valueOf(name) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: HomeSectionKey.entries
        val hidden = p[Keys.HOME_HIDDEN]?.split(",")?.mapNotNull { name ->
            runCatching { HomeSectionKey.valueOf(name) }.getOrNull()
        }?.toSet() ?: emptySet()
        val quick = p[Keys.QUICK_ACTIONS]?.split(",")?.mapNotNull { name ->
            runCatching { QuickActionKey.valueOf(name) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: defaultQuickActions()
        val hideNotif = if (p[Keys.HIDE_NOTIF_CONTENT_V2_MIGRATED] == true) {
            prefBool(p, Keys.HIDE_NOTIF_CONTENT, false)
        } else {
            false
        }
        val quietMaskRaw = prefInt(p, Keys.QUIET_WEEKDAYS_MASK, 0b1111111)
        val quietMask = if (quietMaskRaw in 1..0b1111111) quietMaskRaw else 0b1111111
        val widgetRecents = p[Keys.WIDGET_RECENT_KINDS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.take(12)
            ?: emptyList()

        return base.copy(
            userName = prefStr(p, Keys.USER_NAME),
            profilePhotoPath = prefStr(p, Keys.PROFILE_PHOTO_PATH),
            showGreetings = prefBool(p, Keys.SHOW_GREETINGS, true),
            p3AppearanceMigrated = prefBool(p, Keys.P3_APPEARANCE_MIGRATED, false),
            userMantra = prefStr(p, Keys.USER_MANTRA, defaultMantra),
            todayIntention = prefStr(p, Keys.TODAY_INTENTION),
            todayIntentionDateIso = prefStr(p, Keys.TODAY_INTENTION_DATE),
            homeSectionOrder = order,
            hiddenHomeSections = hidden,
            enabledQuickActions = quick,
            disciplineModeEnabled = prefBool(p, Keys.DISCIPLINE_MODE, false),
            defaultPomodoroWorkMin = prefInt(p, Keys.POMO_WORK, 25),
            defaultShortBreakMin = prefInt(p, Keys.POMO_SHORT, 5),
            defaultLongBreakMin = prefInt(p, Keys.POMO_LONG, 15),
            focusSoundEnabled = prefBool(p, Keys.FOCUS_SOUND, true),
            focusHapticsEnabled = prefBool(p, Keys.FOCUS_HAPTICS, true),
            scoreWeights = ExecutionScoreWeights(
                habitWeight = prefInt(p, Keys.SCORE_W_HABIT, 50),
                priorityWeight = prefInt(p, Keys.SCORE_W_PRIORITY, 30),
                reflectionWeight = prefInt(p, Keys.SCORE_W_REFLECTION, 20)
            ),
            notificationsEnabled = prefBool(p, Keys.NOTIF_MASTER, false),
            habitRemindersEnabled = prefBool(p, Keys.NOTIF_HABIT, true),
            plannerRemindersEnabled = prefBool(p, Keys.NOTIF_PLANNER, true),
            focusCompletionAlertEnabled = prefBool(p, Keys.NOTIF_FOCUS, true),
            dailyDebriefReminderEnabled = prefBool(p, Keys.NOTIF_DEBRIEF, false),
            dailyDebriefTimeMinutes = prefInt(p, Keys.DEBRIEF_MIN, 21 * 60),
            weeklyReviewReminderEnabled = prefBool(p, Keys.NOTIF_WEEKLY, false),
            weeklyReviewDayOfWeek = prefInt(p, Keys.WEEKLY_DAY, 7),
            weeklyReviewTimeMinutes = prefInt(p, Keys.WEEKLY_MIN, 19 * 60),
            morningPlanningReminderEnabled = prefBool(p, Keys.NOTIF_MORNING, false),
            morningPlanningTimeMinutes = prefInt(p, Keys.MORNING_MIN, 8 * 60),
            quietHoursEnabled = prefBool(p, Keys.QUIET_ENABLED, false),
            quietHoursStartMinutes = prefInt(p, Keys.QUIET_START, 22 * 60 + 30),
            quietHoursEndMinutes = prefInt(p, Keys.QUIET_END, 7 * 60),
            quietHoursWeekdaysMask = quietMask,
            appLockEnabled = prefBool(p, Keys.APP_LOCK, false),
            hideSensitiveWidgets = prefBool(p, Keys.HIDE_WIDGET_SENSITIVE, true),
            hideNotificationContent = hideNotif,
            showJournalPreviews = prefBool(p, Keys.SHOW_JOURNAL_PREVIEWS, false),
            weekStartDay = prefInt(p, Keys.WEEK_START_DAY, 1),
            launcherWidgetTheme = prefStr(p, Keys.LAUNCHER_WIDGET_THEME, "FOLLOW_APP"),
            showClayWidgets = prefBool(p, Keys.SHOW_CLAY_WIDGETS, false),
            widgetCustomizationEnabled = prefBool(p, Keys.WIDGET_CUSTOMIZATION_ENABLED, false),
            savedWidgetPresetsJson = prefStr(p, Keys.SAVED_WIDGET_PRESETS),
            widgetFavoriteKinds = parseStringSet(p[Keys.WIDGET_FAVORITE_KINDS]),
            widgetRecentKinds = widgetRecents,
            widgetLayoutLocked = prefBool(p, Keys.WIDGET_LAYOUT_LOCKED, false),
            waterCupSizeMl = prefInt(p, Keys.WATER_CUP_SIZE_ML, 250).coerceIn(50, 1000)
        )
    }

    private fun applyFocusPreferences(base: AppSettings, p: Preferences): AppSettings = base.copy(
        activeFocusRunning = prefBool(p, Keys.AF_RUNNING, false),
        activeFocusMode = prefStr(p, Keys.AF_MODE, "POMODORO"),
        activeFocusPhase = prefStr(p, Keys.AF_PHASE, "WORK"),
        activeFocusStartEpochMs = prefLong(p, Keys.AF_START_MS, 0L),
        activeFocusAccumulatedMs = prefLong(p, Keys.AF_ACCUM_MS, 0L),
        activeFocusPlannedSeconds = prefInt(p, Keys.AF_PLANNED_SEC, 25 * 60),
        activeFocusLinkedHabitId = prefLong(p, Keys.AF_HABIT_ID, -1L),
        activeFocusLinkedTaskId = prefLong(p, Keys.AF_TASK_ID, -1L),
        activeFocusLinkedGoalId = prefLong(p, Keys.AF_GOAL_ID, -1L),
        activeFocusLabel = prefStr(p, Keys.AF_LABEL),
        lastCreditedFocusStartEpochMs = prefLong(p, Keys.LAST_CREDITED_FOCUS_START_MS, 0L),
        activeFocusSessionAnchorMs = prefLong(p, Keys.AF_SESSION_ANCHOR_MS, 0L),
        activeFocusElapsedRealtimeMs = prefLong(p, Keys.AF_ELAPSED_REALTIME_MS, 0L),
        activeFocusProfileId = prefNonBlankStr(p, Keys.AF_PROFILE_ID, "deep_work"),
        activeFocusBlockerMode = prefNonBlankStr(p, Keys.AF_BLOCKER_MODE, "BALANCED"),
        activeFocusCycleIndex = prefInt(p, Keys.AF_CYCLE_INDEX, 1).coerceIn(1, 8),
        activeFocusCyclesTotal = prefInt(p, Keys.AF_CYCLES_TOTAL, 4).coerceIn(1, 8),
        activeFocusAutoStartBreak = prefBool(p, Keys.AF_AUTO_BREAK, true),
        activeFocusAutoStartNext = prefBool(p, Keys.AF_AUTO_NEXT, false),
        activeFocusAmbientSound = prefNonBlankStr(p, Keys.AF_AMBIENT_SOUND, "NONE"),
        activeFocusAmbientVolume = prefFloat(p, Keys.AF_AMBIENT_VOLUME, 0.45f).coerceIn(0f, 1f),
        focusProfilesJson = prefStr(p, Keys.FOCUS_PROFILES_JSON),
        focusSchedulesJson = prefStr(p, Keys.FOCUS_SCHEDULES_JSON),
        focusInterruptionsJson = prefStr(p, Keys.FOCUS_INTERRUPTIONS_JSON),
        focusOnboardingCompleted = prefBool(p, Keys.FOCUS_ONBOARDING_COMPLETED, false),
        focusShowInNavbar = prefBool(p, Keys.FOCUS_SHOW_IN_NAVBAR, true),
        focusAccessibilityGuardEnabled = prefBool(p, Keys.FOCUS_A11Y_GUARD, false),
        focusShortFormGuardEnabled = prefBool(p, Keys.FOCUS_SHORT_FORM_GUARD, false),
        focusIntentionalDelaySeconds = prefInt(p, Keys.FOCUS_INTENTIONAL_DELAY_SEC, 5).coerceIn(0, 30),
        focusIntentionalAllowMinutes = prefInt(p, Keys.FOCUS_INTENTIONAL_ALLOW_MIN, 10).coerceIn(1, 60),
        focusDailyGoalMinutes = prefInt(p, Keys.FOCUS_DAILY_GOAL_MIN, 60).coerceIn(10, 480),
        focusCustomPresetsCsv = prefNonBlankStr(p, Keys.FOCUS_CUSTOM_PRESETS_CSV, "15,25,45,60,90"),
        activeFocusSessionId = prefStr(p, Keys.AF_SESSION_ID),
        activeFocusLinkedBlockId = prefLong(p, Keys.AF_BLOCK_ID, -1L),
        focusDefaultProfileId = prefNonBlankStr(p, Keys.FOCUS_DEFAULT_PROFILE_ID, "deep_work"),
        focusPendingSessionJson = prefStr(p, Keys.FOCUS_PENDING_SESSION_JSON),
        focusSkippedScheduleKeys = parseStringSet(p[Keys.FOCUS_SKIPPED_SCHEDULE_KEYS]),
        focusLastPromptedScheduleKeys = parseStringSet(p[Keys.FOCUS_PROMPTED_SCHEDULE_KEYS]),
        focusAutoCompletePlannerBlock = prefBool(p, Keys.FOCUS_AUTO_COMPLETE_PLANNER_BLOCK, false),
        focusProtectionEnabled = prefBool(p, Keys.FOCUS_PROTECTION_ENABLED, true),
        focusAllowedPackages = parseStringSet(p[Keys.FOCUS_ALLOWED_PACKAGES]),
        focusAppLimitsJson = prefStr(p, Keys.FOCUS_APP_LIMITS_JSON),
        focusAppRestrictionsJson = prefStr(p, Keys.FOCUS_APP_RESTRICTIONS_JSON),
        focusDailyUsageHistoryJson = prefStr(p, Keys.FOCUS_DAILY_USAGE_HISTORY_JSON),
        focusShortFormYouTubeEnabled = prefBool(p, Keys.FOCUS_SHORT_FORM_YT, true),
        focusShortFormInstagramEnabled = prefBool(p, Keys.FOCUS_SHORT_FORM_IG, true),
        focusShortFormOtherEnabled = prefBool(p, Keys.FOCUS_SHORT_FORM_OTHER, true),
        focusLimitDuringFocus = prefBool(p, Keys.FOCUS_LIMIT_DURING_FOCUS, true),
        focusLimitDuringSchedules = prefBool(p, Keys.FOCUS_LIMIT_DURING_SCHEDULES, true),
        focusLimitAllDayEnabled = prefBool(p, Keys.FOCUS_LIMIT_ALL_DAY, false),
        focusLimitWarningEnabled = prefBool(p, Keys.FOCUS_LIMIT_WARNING_ENABLED, true),
        focusOpenCooldownSeconds = prefInt(p, Keys.FOCUS_OPEN_COOLDOWN_SEC, 0).coerceIn(0, 3600),
        focusUnverifiedShortFormPackages = parseStringSet(p[Keys.FOCUS_UNVERIFIED_SHORT_FORM_PKGS])
    )

    private fun applyGrowthAndOnboardingPreferences(base: AppSettings, p: Preferences): AppSettings {
        val mdUri = prefStr(p, Keys.MD_EXPORT_URI)
        val cloudUri = prefStr(p, Keys.CLOUD_SYNC_URI)
        return base.copy(
            streakRescuedDateIsos = parseIsoDateSet(p[Keys.STREAK_RESCUED_DATES]),
            streakHighestObservedDateIso = prefStr(p, Keys.STREAK_HIGHEST_DATE),
            streakRescueEnabled = false, // Disabled in Phase 01 (future rewarded-ad extension point)
            rankUnlockRecords = parseRankUnlockRecords(p[Keys.RANK_UNLOCK_RECORDS]),
            consumedRewardClaims = parseStringSet(p[Keys.CONSUMED_REWARD_CLAIMS]),
            celebratedRankIds = parseStringSet(p[Keys.CELEBRATED_RANK_IDS]),
            featuredBadgeRankId = prefStr(p, Keys.FEATURED_BADGE_RANK_ID),
            maxAuraEnabled = prefBool(p, Keys.MAX_AURA_ENABLED, true),
            lastCelebratedAllDoneDateIso = prefStr(p, Keys.LAST_CELEBRATED_ALL_DONE_DATE),
            showSmartNextAction = prefBool(p, Keys.SHOW_SMART_NEXT_ACTION, true),
            showDayClosingPrompt = prefBool(p, Keys.SHOW_DAY_CLOSING_PROMPT, true),
            dayClosingReminderMinutes = prefInt(p, Keys.DAY_CLOSING_REMINDER_MINUTES, 19 * 60).coerceIn(0, 1439),
            dismissedNextActionDateIso = prefStr(p, Keys.DISMISSED_NEXT_ACTION_DATE),
            dismissedNextActionKeys = parseStringSet(p[Keys.DISMISSED_NEXT_ACTION_KEYS]),
            dayClosingCompletedDateIso = prefStr(p, Keys.DAY_CLOSING_COMPLETED_DATE),
            skippedTaskKeys = SkippedTaskKeyStore.sanitize(parseStringSet(p[Keys.SKIPPED_TASK_KEYS])),
            eveningInboxReviewEnabled = prefBool(p, Keys.EVENING_INBOX_REVIEW_ENABLED, false),
            eveningInboxReviewTimeMinutes = prefInt(p, Keys.EVENING_INBOX_REVIEW_TIME_MIN, 20 * 60).coerceIn(0, 1439),
            lastEveningReviewPromptDateIso = prefStr(p, Keys.LAST_EVENING_REVIEW_PROMPT_DATE),
            shareDefaultDestination = prefNonBlankStr(p, Keys.SHARE_DEFAULT_DESTINATION, "ASK"),
            quickCaptureDefaultDestination = prefNonBlankStr(p, Keys.QUICK_CAPTURE_DEFAULT_DESTINATION, "INBOX"),
            recentHabitEmojis = parseRecentStrings(p[Keys.RECENT_HABIT_EMOJIS], 12),
            recentHabitColorHexes = parseRecentLongs(p[Keys.RECENT_HABIT_COLOR_HEXES], 8),
            atRiskPredictorAlertsEnabled = prefBool(p, Keys.AT_RISK_ALERTS_ENABLED, false),
            dismissedRiskHabitKeys = parseStringSet(p[Keys.DISMISSED_RISK_HABIT_KEYS]),
            welcomeBackEnabled = prefBool(p, Keys.WELCOME_BACK_ENABLED, true),
            morningSummaryEnabled = prefBool(p, Keys.MORNING_SUMMARY_ENABLED, false),
            morningSummaryTimeMinutes = prefInt(p, Keys.MORNING_SUMMARY_TIME_MIN, 7 * 60 + 30).coerceIn(0, 1439),
            showDailyQuotes = prefBool(p, Keys.SHOW_DAILY_QUOTES, true),
            favoriteQuoteIds = parseIntSet(p[Keys.FAVORITE_QUOTE_IDS]),
            lastForegroundVisitEpochMs = prefLong(p, Keys.LAST_FOREGROUND_VISIT_MS, 0L).coerceAtLeast(0L),
            welcomeBackPromptedInactivityKey = prefStr(p, Keys.WELCOME_BACK_PROMPTED_KEY),
            guidedRoutineStateJson = prefStr(p, Keys.GUIDED_ROUTINE_STATE_JSON),
            missedQuietRemindersJson = prefStr(p, Keys.MISSED_QUIET_REMINDERS_JSON),
            dailyQuoteRefreshOffset = prefInt(p, Keys.DAILY_QUOTE_REFRESH_OFFSET, 0).coerceAtLeast(0),
            dailyQuoteRefreshDateIso = prefStr(p, Keys.DAILY_QUOTE_REFRESH_DATE),
            voiceJournalIncludeInBackup = prefBool(p, Keys.VOICE_INCLUDE_IN_BACKUP, false),
            voiceJournalEncryptFiles = prefBool(p, Keys.VOICE_ENCRYPT_FILES, true),
            markdownExportEnabled = prefBool(p, Keys.MD_EXPORT_ENABLED, false) && mdUri.isNotBlank(),
            markdownExportUri = mdUri,
            markdownAutoExportEnabled = prefBool(p, Keys.MD_AUTO_EXPORT_ENABLED, false),
            markdownAutoExportTimeMinutes = prefInt(p, Keys.MD_AUTO_EXPORT_TIME_MIN, 22 * 60).coerceIn(0, 1439),
            markdownIncludeFrontmatter = prefBool(p, Keys.MD_INCLUDE_FRONTMATTER, true),
            markdownIncludeAudioLinks = prefBool(p, Keys.MD_INCLUDE_AUDIO_LINKS, true),
            markdownManifestJson = prefStr(p, Keys.MD_MANIFEST_JSON, "{}"),
            lastMarkdownExportMillis = prefLong(p, Keys.MD_LAST_EXPORT_MS, 0L).coerceAtLeast(0L),
            streakFreezeEnabled = prefBool(p, Keys.FREEZE_ENABLED, true),
            autoStreakFreezeEnabled = prefBool(p, Keys.FREEZE_AUTO_ENABLED, true),
            streakFreezeTokens = prefInt(p, Keys.FREEZE_TOKENS, 0).coerceIn(0, 10),
            streakFreezeMaxTokens = prefInt(p, Keys.FREEZE_MAX_TOKENS, 3).coerceIn(1, 10),
            streakFreezeEarnIntervalDays = prefInt(p, Keys.FREEZE_EARN_INTERVAL, 7).coerceIn(3, 30),
            streakFreezeRecoveryWindowHours = prefInt(p, Keys.FREEZE_RECOVERY_HOURS, 48).coerceIn(12, 168),
            streakFreezeEarnedMilestones = prefInt(p, Keys.FREEZE_EARNED_MILESTONES, 0).coerceAtLeast(0),
            streakProtectionHistoryJson = prefStr(p, Keys.FREEZE_HISTORY_JSON, "[]"),
            variableRewardsEnabled = prefBool(p, Keys.VAR_REWARD_ENABLED, false),
            variableRewardDailyXpCap = prefInt(p, Keys.VAR_REWARD_DAILY_CAP, 50).coerceIn(10, 500),
            variableRewardAnimationsEnabled = prefBool(p, Keys.VAR_REWARD_ANIM, true),
            variableRewardSoundEnabled = prefBool(p, Keys.VAR_REWARD_SOUND, true),
            variableRewardUnlockedAchievements = parseStringSet(p[Keys.VAR_REWARD_ACHIEVEMENTS]),
            variableRewardUnlockedCosmetics = parseStringSet(p[Keys.VAR_REWARD_COSMETICS]),
            variableRewardTotalBonusXp = prefInt(p, Keys.VAR_REWARD_TOTAL_XP, 0).coerceAtLeast(0),
            commitmentsGlobalEnabled = prefBool(p, Keys.COMMITMENTS_GLOBAL_ENABLED, true),
            commitmentReminderEnabled = prefBool(p, Keys.COMMITMENT_REMINDER_ENABLED, true),
            gamificationV2 = GamificationExtensionSettings(
                localTemporaryEditionPassJson = prefStr(p, Keys.LOCAL_TEMP_EDITION_PASS_JSON),
                lastManualEditionSelectMillis = prefLong(p, Keys.LAST_MANUAL_EDITION_SELECT_MS, 0L).coerceAtLeast(0L),
                pendingInitiationCelebrationRankId = prefStr(p, Keys.PENDING_INITIATION_CELEBRATION_RANK_ID),
                unlockedAlternativeCosmeticIds = parseStringSet(p[Keys.UNLOCKED_ALT_COSMETIC_IDS]),
                streakRecoveryChallengesJson = prefStr(p, Keys.STREAK_RECOVERY_CHALLENGES_JSON, "[]"),
                variableRewardTempCosmeticsJson = prefStr(p, Keys.VAR_REWARD_TEMP_COSMETICS_JSON, "[]"),
                variableRewardDailyRollLimit = prefInt(p, Keys.VAR_REWARD_DAILY_ROLL_LIMIT, 5).coerceIn(1, 20),
                commitmentAccountabilityConfigsJson = prefStr(p, Keys.COMMITMENT_ACCOUNTABILITY_CONFIGS_JSON, "{}")
            ),
            cloudSyncEnabled = prefBool(p, Keys.CLOUD_SYNC_ENABLED, false) && cloudUri.isNotBlank(),
            cloudSyncUri = cloudUri,
            lastCloudSyncAtMillis = prefLong(p, Keys.LAST_CLOUD_SYNC_MS, 0L),
            lastLocalBackupAtMillis = prefLong(p, Keys.LAST_LOCAL_BACKUP_MS, 0L),
            onboardingLastStep = prefInt(p, Keys.ONBOARDING_LAST_STEP, 0).coerceIn(0, 5),
            onboardingPersonaIds = parseStringSet(p[Keys.ONBOARDING_PERSONA_IDS]),
            dismissedFeatureDiscoveryIds = parseStringSet(p[Keys.DISMISSED_FEATURE_DISCOVERY_IDS]),
            lastFeedbackPromptMilestoneCount = prefInt(p, Keys.LAST_FEEDBACK_MILESTONE_COUNT, 0).coerceAtLeast(0),
            feedbackPromptDismissed = prefBool(p, Keys.FEEDBACK_PROMPT_DISMISSED, false)
        )
    }

    private fun applyReaderPreferences(base: AppSettings, p: Preferences): AppSettings {
        val readerApplied = base.copy(
            readerV1 = ReaderExtensionSettings(
                readerThemeId = prefNonBlankStr(p, Keys.READER_THEME_ID, "PAPER"),
                readerCustomThemeJson = prefStr(p, Keys.READER_CUSTOM_THEME_JSON),
                readerFontFamily = prefNonBlankStr(p, Keys.READER_FONT_FAMILY, "SERIF"),
                readerFontSizeSp = prefFloat(p, Keys.READER_FONT_SIZE_SP, 18.5f).coerceIn(13f, 30f),
                readerFontWeight = prefInt(p, Keys.READER_FONT_WEIGHT, 400).let { if (it in listOf(400, 500, 600)) it else 400 },
                readerLineSpacingMultiplier = prefFloat(p, Keys.READER_LINE_SPACING, 1.55f).coerceIn(1.2f, 2.2f),
                readerParagraphSpacingDp = prefFloat(p, Keys.READER_PARAGRAPH_SPACING, 14f).coerceIn(6f, 28f),
                readerHorizontalMarginDp = prefFloat(p, Keys.READER_HORIZONTAL_MARGIN, 24f).coerceIn(12f, 48f),
                readerTextAlign = prefNonBlankStr(p, Keys.READER_TEXT_ALIGN, "START"),
                readerPageAnimation = prefNonBlankStr(p, Keys.READER_PAGE_ANIMATION, "PAPER_TURN"),
                readerVerticalScrollMode = prefBool(p, Keys.READER_VERTICAL_SCROLL, false),
                readerDirectionRtl = prefBool(p, Keys.READER_DIRECTION_RTL, false),
                readerBrightnessOverride = prefFloat(p, Keys.READER_BRIGHTNESS, -1f).let { if (it < 0f) -1f else it.coerceIn(0.05f, 1f) },
                readerKeepScreenAwake = prefBool(p, Keys.READER_KEEP_AWAKE, false),
                readerDailyGoalMinutes = prefInt(p, Keys.READER_DAILY_GOAL_MIN, 10).coerceIn(5, 180),
                readerDefaultDepth = prefNonBlankStr(p, Keys.READER_DEFAULT_DEPTH, "STANDARD")
            )
        )
        val cloudJsonRaw = prefStr(p, Keys.CLOUD_ACCOUNT_V1_JSON)
        val cloudSettings = if (cloudJsonRaw.isBlank()) {
            `in`.evorez.executing.domain.model.CloudAccountExtensionSettings()
        } else {
            runCatching {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString<`in`.evorez.executing.domain.model.CloudAccountExtensionSettings>(cloudJsonRaw)
            }.getOrDefault(`in`.evorez.executing.domain.model.CloudAccountExtensionSettings())
        }
        val diaryJsonRaw = prefStr(p, Keys.DIARY_V1_JSON)
        val diarySettings = if (diaryJsonRaw.isBlank()) {
            `in`.evorez.executing.domain.model.DiaryExtensionSettings()
        } else {
            runCatching {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString<`in`.evorez.executing.domain.model.DiaryExtensionSettings>(diaryJsonRaw)
            }.getOrDefault(`in`.evorez.executing.domain.model.DiaryExtensionSettings())
        }
        return readerApplied.copy(cloudAccountV1 = cloudSettings, diaryV1 = diarySettings)
    }

    suspend fun recordObservedDateIfHigher(dateIso: String) {
        val candidate = runCatching { java.time.LocalDate.parse(dateIso) }.getOrNull() ?: return
        context.executingDataStore.edit { p ->
            val currentRaw = p[Keys.STREAK_HIGHEST_DATE].orEmpty()
            val current = runCatching { java.time.LocalDate.parse(currentRaw) }.getOrNull()
            if (current == null || candidate.isAfter(current)) {
                p[Keys.STREAK_HIGHEST_DATE] = candidate.toString()
            }
        }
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

    /**
     * P3 one-time appearance migration.
     *
     * Existing installs that still carry the old Dark + Red look move to the new
     * Light + Sapphire Blue design exactly once, so the redesign is actually visible after an
     * update. It is idempotent: the marker is persisted, so a user who later switches back to
     * AMOLED / Crimson is never overridden again.
     */
    suspend fun applyP3AppearanceMigrationOnce() = update { it.withP3AppearanceDesignOnce() }

    /**
     * P14 — internal build only: make sure in-app widget customization is switched on.
     *
     * "Advanced widgets unlocked" needs both the Pro tier ([EntitlementManager]) *and* the user
     * toggle, which defaults to off. An owner/internal build therefore flips it once. Normal builds
     * are untouched (`InternalAccessPolicy.FULL_PRO_UNLOCK == false` → identity), and a later manual
     * change by the owner is never overridden again because the toggle is then already true.
     */
    suspend fun applyInternalFullAccessMigrationOnce() = update { settings ->
        if (!InternalAccessPolicy.FULL_PRO_UNLOCK || settings.widgetCustomizationEnabled) {
            settings
        } else {
            settings.copy(widgetCustomizationEnabled = true, widgetLayoutLocked = false)
        }
    }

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
            cardDensity = CardDensity.COMFORTABLE
        )
    }

    private fun writeToPrefs(p: androidx.datastore.preferences.core.MutablePreferences, s: AppSettings) {
        p[Keys.ONBOARDING] = s.onboardingCompleted
        p[Keys.APP_EDITION] = s.appEdition.name
        p[Keys.VERTEX_DARK_MODE] = s.vertexDarkMode
        p[Keys.VERTEX_WIDGET_STYLE] = s.vertexWidgetStyle
        p[Keys.NEON_DARK_MODE] = s.neonDarkMode
        p[Keys.LUMINA_DARK_MODE] = s.luminaDarkMode
        p[Keys.MOCHI_DARK_MODE] = s.mochiDarkMode
        p[Keys.MOCHI_WIDGET_LAYOUT] = s.mochiWidgetLayoutJson
        p[Keys.UNIVERSAL_WIDGET_LAYOUTS] = s.universalWidgetLayoutsJson
        p[Keys.BASE_APPEARANCE] = s.baseAppearance.name
        p[Keys.ACCENT_PALETTE] = s.accentPalette.name
        p[Keys.EDITION_ACCENTS] = encodeEditionAccents(s.editionAccentIds)
        p[Keys.EDITION_VIBRANCIES] = encodeEditionVibrancies(s.editionVibrancies)
        p[Keys.CARD_DENSITY] = s.cardDensity.name
        p[Keys.LITE_MODE] = s.liteMode
        p[Keys.GLASS_EFFECTS] = s.glassEffectsEnabled
        p[Keys.BLUR_INTENSITY] = s.blurIntensity
        p[Keys.SURFACE_TRANSPARENCY] = s.surfaceTransparency
        p[Keys.BG_ILLUSTRATION] = s.backgroundIllustrationEnabled
        p[Keys.ACCENT_INTENSITY] = s.accentIntensity
        p[Keys.LUMINA_GLOW_STYLE] = s.luminaGlowStyle.name
        p[Keys.LUMINA_GLOW_INTENSITY] = s.luminaGlowIntensity.coerceIn(0f, 1f)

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
        p[Keys.HAPTIC_INTENSITY] = if (s.hapticsEnabled) s.hapticIntensity.name else HapticIntensity.OFF.name
        p[Keys.REDUCED_MOTION] = s.reducedMotion
        p[Keys.HIGH_REFRESH_PREFERRED] = s.highRefreshRatePreferred

        p[Keys.USER_NAME] = s.userName
        p[Keys.PROFILE_PHOTO_PATH] = s.profilePhotoPath
        p[Keys.SHOW_GREETINGS] = s.showGreetings
        p[Keys.P3_APPEARANCE_MIGRATED] = s.p3AppearanceMigrated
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
        p[Keys.SHOW_JOURNAL_PREVIEWS] = s.showJournalPreviews
        p[Keys.WEEK_START_DAY] = s.weekStartDay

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
        p[Keys.LAUNCHER_WIDGET_THEME] = s.launcherWidgetTheme
        p[Keys.SHOW_CLAY_WIDGETS] = s.showClayWidgets
        p[Keys.WIDGET_CUSTOMIZATION_ENABLED] = s.widgetCustomizationEnabled
        p[Keys.SAVED_WIDGET_PRESETS] = s.savedWidgetPresetsJson
        p[Keys.WIDGET_FAVORITE_KINDS] = s.widgetFavoriteKinds.sorted().joinToString(",")
        p[Keys.WIDGET_RECENT_KINDS] = s.widgetRecentKinds.distinct().take(12).joinToString(",")
        p[Keys.WIDGET_LAYOUT_LOCKED] = s.widgetLayoutLocked
        p[Keys.STREAK_RESCUED_DATES] = s.streakRescuedDateIsos.sorted().joinToString(",")
        p[Keys.STREAK_HIGHEST_DATE] = s.streakHighestObservedDateIso
        p[Keys.STREAK_RESCUE_ENABLED] = false
        p[Keys.RANK_UNLOCK_RECORDS] = encodeRankUnlockRecords(s.rankUnlockRecords)
        p[Keys.CONSUMED_REWARD_CLAIMS] = s.consumedRewardClaims.sorted().joinToString(",")
        p[Keys.CELEBRATED_RANK_IDS] = s.celebratedRankIds.sorted().joinToString(",")
        p[Keys.FEATURED_BADGE_RANK_ID] = s.featuredBadgeRankId
        p[Keys.MAX_AURA_ENABLED] = s.maxAuraEnabled
        p[Keys.LAST_CELEBRATED_ALL_DONE_DATE] = s.lastCelebratedAllDoneDateIso
        p[Keys.WATER_CUP_SIZE_ML] = s.waterCupSizeMl.coerceIn(50, 1000)
        p[Keys.SHOW_SMART_NEXT_ACTION] = s.showSmartNextAction
        p[Keys.SHOW_DAY_CLOSING_PROMPT] = s.showDayClosingPrompt
        p[Keys.DAY_CLOSING_REMINDER_MINUTES] = s.dayClosingReminderMinutes.coerceIn(0, 1439)
        p[Keys.DISMISSED_NEXT_ACTION_DATE] = s.dismissedNextActionDateIso
        p[Keys.DISMISSED_NEXT_ACTION_KEYS] = s.dismissedNextActionKeys.sorted().joinToString(",")
        p[Keys.DAY_CLOSING_COMPLETED_DATE] = s.dayClosingCompletedDateIso
        p[Keys.LAST_CREDITED_FOCUS_START_MS] = s.lastCreditedFocusStartEpochMs
        p[Keys.AF_SESSION_ANCHOR_MS] = s.activeFocusSessionAnchorMs
        p[Keys.AF_ELAPSED_REALTIME_MS] = s.activeFocusElapsedRealtimeMs
        p[Keys.AF_PROFILE_ID] = s.activeFocusProfileId
        p[Keys.AF_BLOCKER_MODE] = s.activeFocusBlockerMode
        p[Keys.AF_CYCLE_INDEX] = s.activeFocusCycleIndex.coerceIn(1, 8)
        p[Keys.AF_CYCLES_TOTAL] = s.activeFocusCyclesTotal.coerceIn(1, 8)
        p[Keys.AF_AUTO_BREAK] = s.activeFocusAutoStartBreak
        p[Keys.AF_AUTO_NEXT] = s.activeFocusAutoStartNext
        p[Keys.AF_AMBIENT_SOUND] = s.activeFocusAmbientSound
        p[Keys.AF_AMBIENT_VOLUME] = s.activeFocusAmbientVolume.coerceIn(0f, 1f)
        p[Keys.FOCUS_PROFILES_JSON] = s.focusProfilesJson
        p[Keys.FOCUS_SCHEDULES_JSON] = s.focusSchedulesJson
        p[Keys.FOCUS_INTERRUPTIONS_JSON] = s.focusInterruptionsJson
        p[Keys.FOCUS_ONBOARDING_COMPLETED] = s.focusOnboardingCompleted
        p[Keys.FOCUS_SHOW_IN_NAVBAR] = s.focusShowInNavbar
        p[Keys.FOCUS_A11Y_GUARD] = s.focusAccessibilityGuardEnabled
        p[Keys.FOCUS_SHORT_FORM_GUARD] = s.focusShortFormGuardEnabled
        p[Keys.FOCUS_INTENTIONAL_DELAY_SEC] = s.focusIntentionalDelaySeconds.coerceIn(0, 30)
        p[Keys.FOCUS_INTENTIONAL_ALLOW_MIN] = s.focusIntentionalAllowMinutes.coerceIn(1, 60)
        p[Keys.FOCUS_DAILY_GOAL_MIN] = s.focusDailyGoalMinutes.coerceIn(10, 480)
        p[Keys.FOCUS_CUSTOM_PRESETS_CSV] = s.focusCustomPresetsCsv
        p[Keys.AF_SESSION_ID] = s.activeFocusSessionId
        p[Keys.AF_BLOCK_ID] = s.activeFocusLinkedBlockId
        p[Keys.FOCUS_DEFAULT_PROFILE_ID] = s.focusDefaultProfileId.ifBlank { "deep_work" }
        p[Keys.FOCUS_PENDING_SESSION_JSON] = s.focusPendingSessionJson
        p[Keys.FOCUS_SKIPPED_SCHEDULE_KEYS] = s.focusSkippedScheduleKeys.sorted().take(200).joinToString(",")
        p[Keys.FOCUS_PROMPTED_SCHEDULE_KEYS] = s.focusLastPromptedScheduleKeys.sorted().take(200).joinToString(",")
        p[Keys.FOCUS_AUTO_COMPLETE_PLANNER_BLOCK] = s.focusAutoCompletePlannerBlock
        p[Keys.FOCUS_PROTECTION_ENABLED] = s.focusProtectionEnabled
        p[Keys.FOCUS_ALLOWED_PACKAGES] = s.focusAllowedPackages.sorted().take(200).joinToString(",")
        p[Keys.FOCUS_APP_LIMITS_JSON] = s.focusAppLimitsJson
        p[Keys.FOCUS_APP_RESTRICTIONS_JSON] = s.focusAppRestrictionsJson
        p[Keys.FOCUS_DAILY_USAGE_HISTORY_JSON] = s.focusDailyUsageHistoryJson
        p[Keys.FOCUS_SHORT_FORM_YT] = s.focusShortFormYouTubeEnabled
        p[Keys.FOCUS_SHORT_FORM_IG] = s.focusShortFormInstagramEnabled
        p[Keys.FOCUS_SHORT_FORM_OTHER] = s.focusShortFormOtherEnabled
        p[Keys.FOCUS_LIMIT_DURING_FOCUS] = s.focusLimitDuringFocus
        p[Keys.FOCUS_LIMIT_DURING_SCHEDULES] = s.focusLimitDuringSchedules
        p[Keys.FOCUS_LIMIT_ALL_DAY] = s.focusLimitAllDayEnabled
        p[Keys.FOCUS_LIMIT_WARNING_ENABLED] = s.focusLimitWarningEnabled
        p[Keys.FOCUS_OPEN_COOLDOWN_SEC] = s.focusOpenCooldownSeconds.coerceIn(0, 3600)
        p[Keys.FOCUS_UNVERIFIED_SHORT_FORM_PKGS] = s.focusUnverifiedShortFormPackages.sorted().take(40).joinToString(",")
        p[Keys.SKIPPED_TASK_KEYS] = SkippedTaskKeyStore.sanitize(s.skippedTaskKeys).sorted().joinToString(",")
        p[Keys.EVENING_INBOX_REVIEW_ENABLED] = s.eveningInboxReviewEnabled
        p[Keys.EVENING_INBOX_REVIEW_TIME_MIN] = s.eveningInboxReviewTimeMinutes.coerceIn(0, 1439)
        p[Keys.LAST_EVENING_REVIEW_PROMPT_DATE] = s.lastEveningReviewPromptDateIso
        p[Keys.SHARE_DEFAULT_DESTINATION] = s.shareDefaultDestination.ifBlank { "ASK" }
        p[Keys.QUICK_CAPTURE_DEFAULT_DESTINATION] = s.quickCaptureDefaultDestination.ifBlank { "INBOX" }
        p[Keys.RECENT_HABIT_EMOJIS] = s.recentHabitEmojis.filter { it.isNotBlank() }.distinct().take(12).joinToString("\u001F")
        p[Keys.RECENT_HABIT_COLOR_HEXES] = s.recentHabitColorHexes.distinct().take(8).joinToString(",")
        p[Keys.AT_RISK_ALERTS_ENABLED] = s.atRiskPredictorAlertsEnabled
        p[Keys.DISMISSED_RISK_HABIT_KEYS] = s.dismissedRiskHabitKeys.sorted().take(200).joinToString(",")
        p[Keys.WELCOME_BACK_ENABLED] = s.welcomeBackEnabled
        p[Keys.QUIET_WEEKDAYS_MASK] = s.quietHoursWeekdaysMask.let { if (it in 1..0b1111111) it else 0b1111111 }
        p[Keys.MORNING_SUMMARY_ENABLED] = s.morningSummaryEnabled
        p[Keys.MORNING_SUMMARY_TIME_MIN] = s.morningSummaryTimeMinutes.coerceIn(0, 1439)
        p[Keys.SHOW_DAILY_QUOTES] = s.showDailyQuotes
        p[Keys.FAVORITE_QUOTE_IDS] = s.favoriteQuoteIds.sorted().joinToString(",")
        p[Keys.LAST_FOREGROUND_VISIT_MS] = s.lastForegroundVisitEpochMs.coerceAtLeast(0L)
        p[Keys.WELCOME_BACK_PROMPTED_KEY] = s.welcomeBackPromptedInactivityKey
        p[Keys.GUIDED_ROUTINE_STATE_JSON] = s.guidedRoutineStateJson
        p[Keys.MISSED_QUIET_REMINDERS_JSON] = s.missedQuietRemindersJson
        p[Keys.DAILY_QUOTE_REFRESH_OFFSET] = s.dailyQuoteRefreshOffset.coerceAtLeast(0)
        p[Keys.DAILY_QUOTE_REFRESH_DATE] = s.dailyQuoteRefreshDateIso
        p[Keys.VOICE_INCLUDE_IN_BACKUP] = s.voiceJournalIncludeInBackup
        p[Keys.VOICE_ENCRYPT_FILES] = s.voiceJournalEncryptFiles
        p[Keys.MD_EXPORT_ENABLED] = s.markdownExportEnabled && s.markdownExportUri.isNotBlank()
        p[Keys.MD_EXPORT_URI] = s.markdownExportUri
        p[Keys.MD_AUTO_EXPORT_ENABLED] = s.markdownAutoExportEnabled
        p[Keys.MD_AUTO_EXPORT_TIME_MIN] = s.markdownAutoExportTimeMinutes.coerceIn(0, 1439)
        p[Keys.MD_INCLUDE_FRONTMATTER] = s.markdownIncludeFrontmatter
        p[Keys.MD_INCLUDE_AUDIO_LINKS] = s.markdownIncludeAudioLinks
        p[Keys.MD_MANIFEST_JSON] = s.markdownManifestJson
        p[Keys.MD_LAST_EXPORT_MS] = s.lastMarkdownExportMillis.coerceAtLeast(0L)
        p[Keys.FREEZE_ENABLED] = s.streakFreezeEnabled
        p[Keys.FREEZE_AUTO_ENABLED] = s.autoStreakFreezeEnabled
        p[Keys.FREEZE_TOKENS] = s.streakFreezeTokens.coerceIn(0, s.streakFreezeMaxTokens.coerceIn(1, 10))
        p[Keys.FREEZE_MAX_TOKENS] = s.streakFreezeMaxTokens.coerceIn(1, 10)
        p[Keys.FREEZE_EARN_INTERVAL] = s.streakFreezeEarnIntervalDays.coerceIn(3, 30)
        p[Keys.FREEZE_RECOVERY_HOURS] = s.streakFreezeRecoveryWindowHours.coerceIn(12, 168)
        p[Keys.FREEZE_EARNED_MILESTONES] = s.streakFreezeEarnedMilestones.coerceAtLeast(0)
        p[Keys.FREEZE_HISTORY_JSON] = s.streakProtectionHistoryJson
        p[Keys.VAR_REWARD_ENABLED] = s.variableRewardsEnabled
        p[Keys.VAR_REWARD_DAILY_CAP] = s.variableRewardDailyXpCap.coerceIn(10, 500)
        p[Keys.VAR_REWARD_ANIM] = s.variableRewardAnimationsEnabled
        p[Keys.VAR_REWARD_SOUND] = s.variableRewardSoundEnabled
        p[Keys.VAR_REWARD_ACHIEVEMENTS] = s.variableRewardUnlockedAchievements.sorted().joinToString(",")
        p[Keys.VAR_REWARD_COSMETICS] = s.variableRewardUnlockedCosmetics.sorted().joinToString(",")
        p[Keys.VAR_REWARD_TOTAL_XP] = s.variableRewardTotalBonusXp.coerceAtLeast(0)
        p[Keys.COMMITMENTS_GLOBAL_ENABLED] = s.commitmentsGlobalEnabled
        p[Keys.COMMITMENT_REMINDER_ENABLED] = s.commitmentReminderEnabled
        p[Keys.LOCAL_TEMP_EDITION_PASS_JSON] = s.localTemporaryEditionPassJson
        p[Keys.LAST_MANUAL_EDITION_SELECT_MS] = s.lastManualEditionSelectMillis.coerceAtLeast(0L)
        p[Keys.PENDING_INITIATION_CELEBRATION_RANK_ID] = s.pendingInitiationCelebrationRankId
        p[Keys.UNLOCKED_ALT_COSMETIC_IDS] = s.unlockedAlternativeCosmeticIds.sorted().joinToString(",")
        p[Keys.STREAK_RECOVERY_CHALLENGES_JSON] = s.streakRecoveryChallengesJson
        p[Keys.VAR_REWARD_TEMP_COSMETICS_JSON] = s.variableRewardTempCosmeticsJson
        p[Keys.VAR_REWARD_DAILY_ROLL_LIMIT] = s.variableRewardDailyRollLimit.coerceIn(1, 20)
        p[Keys.COMMITMENT_ACCOUNTABILITY_CONFIGS_JSON] = s.commitmentAccountabilityConfigsJson
        p[Keys.LAUNCHER_ICON_KEY] = s.launcherIconKey.ifBlank { "ORIGINAL" }
        p[Keys.CLOUD_SYNC_ENABLED] = s.cloudSyncEnabled
        p[Keys.CLOUD_SYNC_URI] = s.cloudSyncUri
        p[Keys.LAST_CLOUD_SYNC_MS] = s.lastCloudSyncAtMillis
        p[Keys.LAST_LOCAL_BACKUP_MS] = s.lastLocalBackupAtMillis
        p[Keys.ONBOARDING_LAST_STEP] = s.onboardingLastStep.coerceIn(0, 5)
        p[Keys.ONBOARDING_PERSONA_IDS] = s.onboardingPersonaIds.sorted().joinToString(",")
        p[Keys.DISMISSED_FEATURE_DISCOVERY_IDS] = s.dismissedFeatureDiscoveryIds.sorted().joinToString(",")
        p[Keys.LAST_FEEDBACK_MILESTONE_COUNT] = s.lastFeedbackPromptMilestoneCount.coerceAtLeast(0)
        p[Keys.FEEDBACK_PROMPT_DISMISSED] = s.feedbackPromptDismissed
        writeReaderPreferences(p, s)
    }

    private fun writeReaderPreferences(p: androidx.datastore.preferences.core.MutablePreferences, s: AppSettings) {
        p[Keys.READER_THEME_ID] = s.readerThemeId.ifBlank { "PAPER" }
        p[Keys.READER_CUSTOM_THEME_JSON] = s.readerCustomThemeJson
        p[Keys.READER_FONT_FAMILY] = s.readerFontFamily.ifBlank { "SERIF" }
        p[Keys.READER_FONT_SIZE_SP] = s.readerFontSizeSp.coerceIn(13f, 30f)
        p[Keys.READER_FONT_WEIGHT] = if (s.readerFontWeight in listOf(400, 500, 600)) s.readerFontWeight else 400
        p[Keys.READER_LINE_SPACING] = s.readerLineSpacingMultiplier.coerceIn(1.2f, 2.2f)
        p[Keys.READER_PARAGRAPH_SPACING] = s.readerParagraphSpacingDp.coerceIn(6f, 28f)
        p[Keys.READER_HORIZONTAL_MARGIN] = s.readerHorizontalMarginDp.coerceIn(12f, 48f)
        p[Keys.READER_TEXT_ALIGN] = s.readerTextAlign.ifBlank { "START" }
        p[Keys.READER_PAGE_ANIMATION] = s.readerPageAnimation.ifBlank { "PAPER_TURN" }
        p[Keys.READER_VERTICAL_SCROLL] = s.readerVerticalScrollMode
        p[Keys.READER_DIRECTION_RTL] = s.readerDirectionRtl
        p[Keys.READER_BRIGHTNESS] = if (s.readerBrightnessOverride < 0f) -1f else s.readerBrightnessOverride.coerceIn(0.05f, 1f)
        p[Keys.READER_KEEP_AWAKE] = s.readerKeepScreenAwake
        p[Keys.READER_DAILY_GOAL_MIN] = s.readerDailyGoalMinutes.coerceIn(5, 180)
        p[Keys.READER_DEFAULT_DEPTH] = s.readerDefaultDepth.ifBlank { "STANDARD" }
        p[Keys.CLOUD_ACCOUNT_V1_JSON] = runCatching {
            kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(
                `in`.evorez.executing.domain.model.CloudAccountExtensionSettings.serializer(),
                s.cloudAccountV1
            )
        }.getOrDefault("{}")
        p[Keys.DIARY_V1_JSON] = runCatching {
            kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(
                `in`.evorez.executing.domain.model.DiaryExtensionSettings.serializer(),
                s.diaryV1
            )
        }.getOrDefault("{}")
    }

    suspend fun recordLocalBackupTimestamp(millis: Long = System.currentTimeMillis()) {
        context.executingDataStore.edit { p ->
            p[Keys.LAST_LOCAL_BACKUP_MS] = millis
        }
    }

    suspend fun markRanksCelebrated(rankIds: Set<String>) {
        if (rankIds.isEmpty()) return
        context.executingDataStore.edit { p ->
            val current = parseStringSet(p[Keys.CELEBRATED_RANK_IDS])
            val merged = (current + rankIds.map { it.trim() }.filter { it.isNotEmpty() }).toSortedSet()
            p[Keys.CELEBRATED_RANK_IDS] = merged.joinToString(",")
        }
    }

    suspend fun pruneCelebratedRanksTo(validRankIds: Set<String>) {
        context.executingDataStore.edit { p ->
            val current = parseStringSet(p[Keys.CELEBRATED_RANK_IDS])
            val pruned = current.filter { it in validRankIds }.toSortedSet()
            if (pruned != current) {
                p[Keys.CELEBRATED_RANK_IDS] = pruned.joinToString(",")
            }
        }
    }

    suspend fun setFeaturedBadgeRankId(rankId: String) {
        context.executingDataStore.edit { p ->
            val clean = rankId.trim()
            if (p[Keys.FEATURED_BADGE_RANK_ID].orEmpty() != clean) {
                p[Keys.FEATURED_BADGE_RANK_ID] = clean
            }
        }
    }

    suspend fun setMaxAuraEnabled(enabled: Boolean) {
        context.executingDataStore.edit { p ->
            if (p[Keys.MAX_AURA_ENABLED] != enabled) {
                p[Keys.MAX_AURA_ENABLED] = enabled
            }
        }
    }

    suspend fun recordConsumedRewardClaim(rewardId: String) {
        if (rewardId.isBlank()) return
        mergeConsumedRewardClaims(setOf(rewardId.trim()))
    }

    suspend fun mergeConsumedRewardClaims(rewardIds: Set<String>) {
        if (rewardIds.isEmpty()) return
        context.executingDataStore.edit { p ->
            val current = parseStringSet(p[Keys.CONSUMED_REWARD_CLAIMS])
            val merged = (current + rewardIds.map { it.trim() }.filter { it.isNotEmpty() }).toSortedSet()
            p[Keys.CONSUMED_REWARD_CLAIMS] = merged.joinToString(",")
        }
    }

    private fun parseStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toCollection(linkedSetOf())
    }

    private fun parseRecentStrings(raw: String?, max: Int): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\u001F")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(max)
            .toList()
    }

    private fun parseRecentLongs(raw: String?, max: Int): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .asSequence()
            .mapNotNull { it.trim().toLongOrNull() }
            .distinct()
            .take(max)
            .toList()
    }

    private fun parseIntSet(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .asSequence()
            .mapNotNull { it.trim().toIntOrNull() }
            .toCollection(linkedSetOf())
    }

    suspend fun saveRankUnlockRecordsIfChanged(records: Map<String, String>) {
        context.executingDataStore.edit { p ->
            val encoded = encodeRankUnlockRecords(records)
            if (p[Keys.RANK_UNLOCK_RECORDS].orEmpty() != encoded) {
                p[Keys.RANK_UNLOCK_RECORDS] = encoded
            }
        }
    }

    private fun parseRankUnlockRecords(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            raw.split(",").forEach { entry ->
                val idx = entry.indexOf(':')
                if (idx > 0 && idx < entry.lastIndex) {
                    val key = entry.substring(0, idx).trim()
                    val value = entry.substring(idx + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        put(key, value)
                    }
                }
            }
        }
    }

    private fun encodeRankUnlockRecords(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return map.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key.trim()}:${it.value.trim()}" }
    }

    private fun parseIsoDateSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && runCatching { java.time.LocalDate.parse(it) }.isSuccess }
            .toCollection(linkedSetOf())
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String, fallback: T): T {
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    private fun parseEditionAccents(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            raw.split(",").forEach { entry ->
                val idx = entry.indexOf(':')
                if (idx > 0 && idx < entry.lastIndex) {
                    val key = entry.substring(0, idx).trim()
                    val value = entry.substring(idx + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        put(key, value)
                    }
                }
            }
        }
    }

    private fun encodeEditionAccents(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return map.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .joinToString(",") { "${it.key.trim()}:${it.value.trim()}" }
    }

    private fun parseEditionVibrancies(raw: String?): Map<String, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            raw.split(",").forEach { entry ->
                val idx = entry.indexOf(':')
                if (idx > 0 && idx < entry.lastIndex) {
                    val key = entry.substring(0, idx).trim()
                    val parsed = entry.substring(idx + 1).trim().toFloatOrNull()
                    if (key.isNotEmpty() && parsed != null && parsed.isFinite()) {
                        put(key, parsed.coerceIn(0f, 2f))
                    }
                }
            }
        }
    }

    private fun encodeEditionVibrancies(map: Map<String, Float>): String {
        if (map.isEmpty()) return ""
        return map.entries
            .filter { it.key.isNotBlank() && it.value.isFinite() }
            .joinToString(",") {
                "${it.key.trim()}:${String.format(java.util.Locale.US, "%.3f", it.value.coerceIn(0f, 2f))}"
            }
    }
}

/**
 * P3 one-time appearance migration (pure). Idempotent through [AppSettings.p3AppearanceMigrated]:
 * the new Light + Sapphire Blue look is applied exactly once, and a user who later picks
 * AMOLED / Crimson / any accent keeps that choice forever.
 */
fun AppSettings.withP3AppearanceDesignOnce(): AppSettings =
    if (p3AppearanceMigrated) {
        this
    } else {
        withUnifiedDarkMode(false).copy(
            accentPalette = AccentPalette.SAPPHIRE,
            p3AppearanceMigrated = true
        )
    }

fun AppSettings.withUnifiedDarkMode(dark: Boolean): AppSettings {
    val base = if (dark) BaseAppearance.AMOLED else BaseAppearance.WHITE
    return copy(
        baseAppearance = base,
        vertexDarkMode = dark,
        neonDarkMode = dark,
        luminaDarkMode = dark,
        mochiDarkMode = dark
    )
}

fun AppSettings.withBaseAppearanceMode(base: BaseAppearance): AppSettings = when (base) {
    BaseAppearance.AMOLED -> withUnifiedDarkMode(true)
    BaseAppearance.WHITE -> withUnifiedDarkMode(false)
    BaseAppearance.SYSTEM -> copy(baseAppearance = BaseAppearance.SYSTEM)
}

fun AppSettings.withResetAppearance(): AppSettings = copy(
    appEdition = AppEdition.CLASSIC,
    p3AppearanceMigrated = true,
    vertexDarkMode = true,
    vertexWidgetStyle = "MODERN",
    neonDarkMode = true,
    luminaDarkMode = false,
    mochiDarkMode = false,
    baseAppearance = BaseAppearance.WHITE,
    accentPalette = AccentPalette.SAPPHIRE,
    editionAccentIds = emptyMap(),
    editionVibrancies = emptyMap(),
    cardDensity = CardDensity.COMFORTABLE,
    liteMode = false,
    glassEffectsEnabled = true,
    glassIntensity = 0.85f,
    blurIntensity = 1.0f,
    surfaceTransparency = 0.85f,
    backgroundIllustrationEnabled = true,
    accentIntensity = 1.0f,
    luminaGlowStyle = LuminaGlowStyle.WHITE,
    luminaGlowIntensity = 0.55f,
    navStyle = NavStyle.MINIMAL_FLOATING,
    showNavLabels = true,
    autoHideNavOnScroll = false,
    fontChoice = FontChoice.DEFAULT,
    fontScaleMultiplier = 1.0f,
    headingFontChoice = FontChoice.DEFAULT,
    headingOnlyCustomFont = false,
    animationIntensity = 1.0f
)
