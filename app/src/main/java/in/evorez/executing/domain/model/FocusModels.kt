package `in`.evorez.executing.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class FocusBlockerMode(
    val label: String,
    val description: String
) {
    GENTLE(
        label = "Gentle",
        description = "Mindful pause prompt with easy continue or return to Focus."
    ),
    BALANCED(
        label = "Balanced",
        description = "Blocks selected distracting apps during Focus with intentional-open option."
    ),
    STRICT(
        label = "Strict",
        description = "Locks out blocked apps during Focus. Requires deliberate hold-to-exit emergency flow."
    )
}

@Serializable
enum class FocusAmbientSound(
    val label: String,
    val subtitle: String,
    val provisionalProTag: Boolean = false
) {
    NONE("Silent", "Pure quiet focus"),
    RAIN("Rain", "Soft steady rainfall"),
    WHITE_NOISE("White Noise", "Crisp broadband masking"),
    BROWN_NOISE("Brown Noise", "Warm deep low-frequency hum"),
    LOFI_PULSE("Lo-Fi Pulse", "Gentle warm ambient chord drift", provisionalProTag = true),
    FOREST_WIND("Forest Wind", "Filtered breeze & soft rustle", provisionalProTag = true),
    SOFT_FIRE("Fireplace", "Warm crackling ember texture", provisionalProTag = true),
    LIBRARY_AIR("Library Air", "Subtle quiet study room tone")
}

enum class FocusCapabilityStatus(val label: String) {
    ACTIVE("Active"),
    REQUIRES_PERMISSION("Needs Permission"),
    EXPERIMENTAL("Experimental"),
    UNSUPPORTED("Unsupported"),
    POLICY_BOUNDED("Offline Policy Boundary")
}

enum class FocusProtectionReadiness(val label: String) {
    ACTIVE_PROTECTION("Active Protection"),
    REMINDER_ONLY("Reminder-Only Mode"),
    PERMISSION_REQUIRED("Permission Required"),
    UNSUPPORTED("Unsupported Protection"),
    INTERRUPTED("Interrupted Protection"),
    DISABLED("Disabled Protection")
}

@Serializable
enum class FocusDistractionCategory(val label: String) {
    SOCIAL("Social"),
    VIDEO("Video"),
    GAMES("Games"),
    NEWS("News & Feeds"),
    SHOPPING("Shopping"),
    OTHER("Other")
}

@Serializable
enum class FocusLimitScope(val label: String) {
    ALWAYS("All Day"),
    DURING_FOCUS("During Focus Only"),
    DURING_SCHEDULES("During Schedules Only")
}

@Serializable
data class FocusAppLimitRule(
    val packageName: String,
    val appLabel: String = "",
    val category: FocusDistractionCategory = FocusDistractionCategory.OTHER,
    val weekdayLimitMinutes: Int = 30,
    val weekendLimitMinutes: Int = 45,
    val maxDailyOpenings: Int = 0,
    val openingCooldownMinutes: Int = 0,
    val warningThresholdPercent: Int = 80,
    val scope: FocusLimitScope = FocusLimitScope.ALWAYS,
    val scheduleRuleIds: Set<String> = emptySet(),
    val paused: Boolean = false,
    val enabled: Boolean = true
) {
    fun limitMinutesFor(dayOfWeek: java.time.DayOfWeek): Int =
        if (dayOfWeek == java.time.DayOfWeek.SATURDAY || dayOfWeek == java.time.DayOfWeek.SUNDAY) {
            weekendLimitMinutes.coerceAtLeast(1)
        } else {
            weekdayLimitMinutes.coerceAtLeast(1)
        }
}

@Serializable
data class FocusAppRestrictionConfig(
    val packageName: String,
    val allowIntentionalOpening: Boolean = true,
    val customDelaySeconds: Int? = null,
    val customAllowMinutes: Int? = null,
    val cooldownMinutes: Int = 0,
    val shortFormOnly: Boolean = false,
    val category: FocusDistractionCategory = FocusDistractionCategory.OTHER
)

@Serializable
data class FocusAppUsageEntry(
    val packageName: String,
    val appLabel: String = "",
    val usedMillis: Long = 0L,
    val openCount: Int = 0,
    val lastOpenedEpochMs: Long = 0L,
    val lastEventTimestampMs: Long = 0L,
    val category: FocusDistractionCategory = FocusDistractionCategory.OTHER
)

@Serializable
data class FocusDailyUsageLog(
    val dateIso: String,
    val entries: List<FocusAppUsageEntry> = emptyList(),
    val warnedPackages: Set<String> = emptySet()
)

data class FocusAppScreenTimeItem(
    val packageName: String,
    val appLabel: String,
    val usedMinutes: Int,
    val openCount: Int,
    val limitMinutes: Int?,
    val maxDailyOpenings: Int?,
    val remainingMinutes: Int?,
    val progressFraction: Float,
    val category: FocusDistractionCategory,
    val isOverLimit: Boolean,
    val isPaused: Boolean = false
)

data class FocusScreenTimeInsights(
    val hasUsageAccess: Boolean = false,
    val todayScreenTimeMinutes: Int = 0,
    val yesterdayMinutes: Int? = null,
    val weeklyAverageMinutes: Int? = null,
    val weeklyDeltaPercent: Int? = null,
    val todayFocusMinutes: Int = 0,
    val totalInterventionsToday: Int = 0,
    val totalInterventionsWeek: Int = 0,
    val mostUsedApps: List<FocusAppScreenTimeItem> = emptyList(),
    val categoryBreakdown: List<Pair<FocusDistractionCategory, Int>> = emptyList()
)

data class FocusTemporaryAllowance(
    val targetKey: String,
    val grantedAtMs: Long,
    val expiresAtMs: Long,
    val durationMinutes: Int,
    val reason: String = ""
)

enum class FocusInterventionKind {
    ALLOW,
    BLOCK_FOCUS,
    LIMIT_TIME_REACHED,
    LIMIT_OPENINGS_REACHED,
    COOLDOWN_ACTIVE,
    SHORT_FORM_GUARD
}

data class FocusInterventionDecision(
    val kind: FocusInterventionKind,
    val packageName: String,
    val reasonCode: String = "",
    val remainingMinutes: Int? = null,
    val openCountToday: Int = 0,
    val maxOpeningsToday: Int? = null,
    val cooldownRemainingSeconds: Int = 0,
    val allowIntentionalOpen: Boolean = true,
    val suggestedDelaySeconds: Int = 5,
    val suggestedAllowMinutes: Int = 10
)

@Serializable
data class FocusProfile(
    val id: String,
    val name: String,
    val iconKey: String = "target",
    val mode: FocusModeType = FocusModeType.POMODORO,
    val durationMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val autoStartBreaks: Boolean = true,
    val autoStartNextSession: Boolean = false,
    val blockerMode: FocusBlockerMode = FocusBlockerMode.BALANCED,
    val blockedPackages: List<String> = emptyList(),
    val intentionalOpeningPackages: List<String> = emptyList(),
    val allowedPackages: List<String> = emptyList(),
    val shortFormGuardEnabled: Boolean = false,
    val ambientSound: FocusAmbientSound = FocusAmbientSound.NONE,
    val ambientVolume: Float = 0.45f,
    val isBuiltIn: Boolean = false,
    val provisionalProTag: Boolean = false
)

@Serializable
data class FocusScheduleRule(
    val id: String,
    val label: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5), // ISO 1=Mon .. 7=Sun
    val profileId: String = "deep_work",
    val autoActivate: Boolean = false,
    val enabled: Boolean = true
)

@Serializable
data class FocusInterruptionEvent(
    val timestampMillis: Long,
    val packageName: String = "",
    val appLabel: String = "",
    val actionTaken: String = "blocked", // blocked | intentional_open | short_form_guard | emergency_exit | paused | limit_reached | limit_warning | reminder_sent
    val note: String = ""
)

data class FocusInstalledAppInfo(
    val packageName: String,
    val appLabel: String,
    val isSuggestedDistraction: Boolean = false,
    val isEssentialExcluded: Boolean = false,
    val category: FocusDistractionCategory = FocusDistractionCategory.OTHER,
    val isBrowser: Boolean = false
)

data class FocusCapabilitySnapshot(
    val hasUsageStatsPermission: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val supportsAccessibility: Boolean = true,
    val supportsUsageStats: Boolean = true,
    val supportsQuickSettingsTile: Boolean = true,
    val appBlockerStatus: FocusCapabilityStatus = FocusCapabilityStatus.REQUIRES_PERMISSION,
    val intentionalOpeningStatus: FocusCapabilityStatus = FocusCapabilityStatus.REQUIRES_PERMISSION,
    val shortFormFeedStatus: FocusCapabilityStatus = FocusCapabilityStatus.EXPERIMENTAL,
    val websiteProtectionStatus: FocusCapabilityStatus = FocusCapabilityStatus.POLICY_BOUNDED,
    val protectionReadiness: FocusProtectionReadiness = FocusProtectionReadiness.PERMISSION_REQUIRED,
    val protectionReadinessReason: String = "",
    val canDisplayCompliantReminderNotification: Boolean = false
)

data class FocusAnalyticsSnapshot(
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val monthMinutes: Int = 0,
    val totalSessions: Int = 0,
    val completedSessions: Int = 0,
    val completionRatePercent: Int = 0,
    val averageSessionMinutes: Int = 0,
    val longestSessionMinutes: Int = 0,
    val bestFocusHour: Int? = null,
    val bestFocusWindowLabel: String? = null,
    val focusStreakDays: Int = 0,
    val interruptionCountWeek: Int = 0,
    val dailyMinutesLast7Days: List<Pair<String, Int>> = emptyList(),
    val topLinkedTargets: List<Pair<String, Int>> = emptyList()
)

enum class FocusHeatmapRange(val label: String, val weeks: Int) {
    WEEKS_12("12W", 12),
    WEEKS_26("26W", 26),
    ANNUAL("1Y", 52)
}

data class FocusHeatmapCell(
    val dateIso: String,
    val minutes: Int,
    val sessionCount: Int,
    val completedCount: Int,
    val intensity: Float,
    val isFuture: Boolean
)

data class FocusCompletionSummary(
    val actualDurationSec: Int,
    val plannedDurationSec: Int,
    val mode: FocusModeType,
    val phase: FocusSessionPhase,
    val linkedLabel: String,
    val hasLinkedHabit: Boolean,
    val hasLinkedTask: Boolean = false,
    val completedNaturally: Boolean,
    val linkedHabitUpdated: Boolean,
    val linkedTaskCompleted: Boolean = false,
    val savedToHistory: Boolean,
    val cycleIndex: Int = 1,
    val cyclesTotal: Int = 4,
    val nextPhaseSuggestion: FocusSessionPhase? = null
)

/**
 * Provisional architecture separating Free and Premium Focus capabilities without
 * activating paywalls, billing flows, ads, or local permanent unlocks.
 */
data class FocusTierBoundaryConfig(
    val enforceBoundaries: Boolean = false,
    val freeMaxCustomProfiles: Int = 3,
    val freeAnalyticsLookbackDays: Int = 14,
    val freeSounds: Set<FocusAmbientSound> = setOf(
        FocusAmbientSound.NONE,
        FocusAmbientSound.RAIN,
        FocusAmbientSound.WHITE_NOISE,
        FocusAmbientSound.BROWN_NOISE,
        FocusAmbientSound.LIBRARY_AIR
    )
)
