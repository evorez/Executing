package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.time.DateLabels
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusAnalyticsSnapshot
import `in`.evorez.executing.domain.model.FocusAppLimitRule
import `in`.evorez.executing.domain.model.FocusAppRestrictionConfig
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusDailyUsageLog
import `in`.evorez.executing.domain.model.FocusHeatmapCell
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object FocusTimerEngine {

    /**
     * Computes exact elapsed milliseconds using persisted start timestamp + accumulated ms,
     * immune to frame drops, rotation, app minimize, or process death.
     */
    fun computeElapsedMillis(
        isRunning: Boolean,
        startEpochMs: Long,
        accumulatedMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long {
        if (!isRunning || startEpochMs <= 0L) return accumulatedMs.coerceAtLeast(0L)
        val delta = (nowEpochMs - startEpochMs).coerceAtLeast(0L)
        return (accumulatedMs + delta).coerceAtLeast(0L)
    }

    /**
     * Monotonic-first elapsed computation resilient to manual wall-clock jumps while remaining
     * recoverable across device reboots via the wall-clock fallback anchor.
     */
    fun computeResilientElapsedMillis(
        isRunning: Boolean,
        startEpochMs: Long,
        startElapsedRealtimeMs: Long,
        accumulatedMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        nowElapsedRealtimeMs: Long = nowEpochMs
    ): Long {
        if (!isRunning) return accumulatedMs.coerceAtLeast(0L)
        val wallDelta = if (startEpochMs > 0L) (nowEpochMs - startEpochMs).coerceAtLeast(0L) else 0L
        val monotonicValid = startElapsedRealtimeMs > 0L && nowElapsedRealtimeMs >= startElapsedRealtimeMs
        if (monotonicValid) {
            val monoDelta = (nowElapsedRealtimeMs - startElapsedRealtimeMs).coerceAtLeast(0L)
            // If wall-clock jumped slightly forward/back without reboot, monotonic is authoritative;
            // if monotonic is smaller than wallDelta by > 15s (rare sleep drift), still trust monotonic
            // unless monotonic anchor was not from current boot.
            return (accumulatedMs + monoDelta).coerceAtLeast(0L)
        }
        return (accumulatedMs + wallDelta).coerceAtLeast(0L)
    }

    fun computeRemainingSeconds(
        mode: FocusModeType,
        plannedSeconds: Int,
        elapsedMillis: Long
    ): Int {
        if (mode == FocusModeType.STOPWATCH) {
            return (elapsedMillis / 1000L).toInt()
        }
        val elapsedSec = (elapsedMillis / 1000L).toInt()
        return (plannedSeconds - elapsedSec).coerceAtLeast(0)
    }

    /**
     * Caps countdown/Pomodoro persisted elapsed time at [plannedSeconds] so background completion
     * triggered slightly after deadline (e.g., Doze/alarm jitter) never credits phantom minutes.
     */
    fun computeCappedElapsedSeconds(
        mode: FocusModeType,
        plannedSeconds: Int,
        elapsedMillis: Long
    ): Int {
        val rawSec = (elapsedMillis / 1000L).toInt().coerceAtLeast(0)
        return if (mode == FocusModeType.STOPWATCH || plannedSeconds <= 0) {
            rawSec
        } else {
            rawSec.coerceAtMost(plannedSeconds)
        }
    }

    fun isCountdownFinished(
        mode: FocusModeType,
        plannedSeconds: Int,
        elapsedMillis: Long
    ): Boolean {
        if (mode == FocusModeType.STOPWATCH || plannedSeconds <= 0) return false
        return (elapsedMillis / 1000L) >= plannedSeconds
    }

    fun extendPlannedSeconds(currentPlannedSeconds: Int, addMinutes: Int = 5): Int {
        val added = addMinutes * 60
        return (currentPlannedSeconds.coerceAtLeast(0) + added).coerceIn(60, 8 * 3600)
    }

    fun nextPomodoroPhase(
        completedPhase: FocusSessionPhase,
        currentCycleIndex: Int,
        cyclesBeforeLongBreak: Int
    ): Pair<FocusSessionPhase, Int> {
        val safeTotal = cyclesBeforeLongBreak.coerceIn(2, 8)
        val safeCycle = currentCycleIndex.coerceIn(1, safeTotal)
        return when (completedPhase) {
            FocusSessionPhase.WORK -> {
                if (safeCycle >= safeTotal) {
                    FocusSessionPhase.LONG_BREAK to safeCycle
                } else {
                    FocusSessionPhase.SHORT_BREAK to safeCycle
                }
            }
            FocusSessionPhase.SHORT_BREAK -> FocusSessionPhase.WORK to (safeCycle + 1).coerceAtMost(safeTotal)
            FocusSessionPhase.LONG_BREAK -> FocusSessionPhase.WORK to 1
        }
    }

    fun formatMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            "%02d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }
}

object FocusEssentialApps {
    /**
     * System-critical & safety applications that must NEVER be blocked even in Strict Mode:
     * - Executing itself (debug/qa/release)
     * - Emergency calling & phone dialer/telecom
     * - Android Settings, permission controller, accessibility & device recovery
     * - Package installer / uninstaller
     * - Essential lockscreen, keyguard & biometric authentication
     */
    val ESSENTIAL_PACKAGES: Set<String> = setOf(
        "in.evorez.executing",
        "in.evorez.executing.debug",
        "in.evorez.executing.qa",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.android.settings",
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.android.keyguard",
        "com.android.credentialmanager",
        "com.google.android.gms",
        "com.samsung.android.biometrics.app.setting",
        "com.android.deskclock",
        "com.google.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.android.vending"
    )

    val SUGGESTED_DISTRACTION_KEYWORDS: List<String> = listOf(
        "instagram",
        "tiktok",
        "musically",
        "youtube",
        "snapchat",
        "facebook",
        "twitter",
        "reddit",
        "netflix",
        "twitch",
        "discord",
        "pinterest",
        "threads",
        "whatsapp",
        "telegram",
        "games",
        "roblox",
        "pubg",
        "freefire"
    )

    val SHORT_FORM_VIDEO_PACKAGES: Set<String> = setOf(
        "com.google.android.youtube",
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.facebook.katana"
    )

    val BROWSER_PACKAGES: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "org.mozilla.firefox",
        "org.mozilla.focus",
        "com.brave.browser",
        "com.opera.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android"
    )

    fun isEssentialPackage(packageName: String): Boolean {
        val clean = packageName.trim().lowercase()
        if (clean.isEmpty()) return true
        return clean in ESSENTIAL_PACKAGES ||
            clean.startsWith("com.android.launcher") ||
            clean.startsWith("com.google.android.apps.nexuslauncher") ||
            clean.startsWith("com.sec.android.app.launcher") ||
            clean.startsWith("com.miui.home") ||
            clean.contains("emergency") ||
            clean.contains("telecom") ||
            clean.contains("permissioncontroller") ||
            clean.contains("packageinstaller") ||
            clean.contains("accessibility") ||
            clean.contains("biometric") ||
            clean.contains("keyguard")
    }

    fun isBrowserPackage(packageName: String): Boolean =
        packageName.trim().lowercase() in BROWSER_PACKAGES

    fun isSuggestedDistraction(packageName: String, label: String): Boolean {
        if (isEssentialPackage(packageName)) return false
        val hay = "${packageName.lowercase()} ${label.lowercase()}"
        return SUGGESTED_DISTRACTION_KEYWORDS.any { it in hay }
    }
}

object FocusProfilesCatalog {
    val BUILT_IN_PROFILES: List<FocusProfile> = listOf(
        FocusProfile(
            id = "deep_work",
            name = "Deep Work",
            iconKey = "bolt",
            mode = FocusModeType.POMODORO,
            durationMinutes = 50,
            shortBreakMinutes = 10,
            longBreakMinutes = 20,
            cyclesBeforeLongBreak = 3,
            autoStartBreaks = true,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.BALANCED,
            ambientSound = FocusAmbientSound.BROWN_NOISE,
            ambientVolume = 0.42f,
            isBuiltIn = true
        ),
        FocusProfile(
            id = "study",
            name = "Study",
            iconKey = "book",
            mode = FocusModeType.POMODORO,
            durationMinutes = 25,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
            cyclesBeforeLongBreak = 4,
            autoStartBreaks = true,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.BALANCED,
            ambientSound = FocusAmbientSound.LIBRARY_AIR,
            ambientVolume = 0.40f,
            isBuiltIn = true
        ),
        FocusProfile(
            id = "reading",
            name = "Reading",
            iconKey = "menu_book",
            mode = FocusModeType.COUNTDOWN,
            durationMinutes = 30,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
            cyclesBeforeLongBreak = 2,
            autoStartBreaks = false,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.GENTLE,
            ambientSound = FocusAmbientSound.RAIN,
            ambientVolume = 0.35f,
            isBuiltIn = true
        ),
        FocusProfile(
            id = "sleep_wind_down",
            name = "Sleep Wind-Down",
            iconKey = "nightlight",
            mode = FocusModeType.COUNTDOWN,
            durationMinutes = 20,
            shortBreakMinutes = 5,
            longBreakMinutes = 10,
            cyclesBeforeLongBreak = 2,
            autoStartBreaks = false,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.STRICT,
            ambientSound = FocusAmbientSound.FOREST_WIND,
            ambientVolume = 0.30f,
            isBuiltIn = true,
            provisionalProTag = true
        ),
        FocusProfile(
            id = "coding",
            name = "Coding",
            iconKey = "code",
            mode = FocusModeType.STOPWATCH,
            durationMinutes = 60,
            shortBreakMinutes = 10,
            longBreakMinutes = 20,
            cyclesBeforeLongBreak = 4,
            autoStartBreaks = false,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.BALANCED,
            ambientSound = FocusAmbientSound.LOFI_PULSE,
            ambientVolume = 0.38f,
            isBuiltIn = true,
            provisionalProTag = true
        ),
        FocusProfile(
            id = "exam_mode",
            name = "Exam Mode",
            iconKey = "verified",
            mode = FocusModeType.COUNTDOWN,
            durationMinutes = 90,
            shortBreakMinutes = 10,
            longBreakMinutes = 20,
            cyclesBeforeLongBreak = 2,
            autoStartBreaks = false,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.STRICT,
            shortFormGuardEnabled = true,
            ambientSound = FocusAmbientSound.WHITE_NOISE,
            ambientVolume = 0.35f,
            isBuiltIn = true,
            provisionalProTag = true
        ),
        FocusProfile(
            id = "gym",
            name = "Gym",
            iconKey = "fitness_center",
            mode = FocusModeType.STOPWATCH,
            durationMinutes = 45,
            shortBreakMinutes = 5,
            longBreakMinutes = 10,
            cyclesBeforeLongBreak = 2,
            autoStartBreaks = false,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.GENTLE,
            ambientSound = FocusAmbientSound.NONE,
            ambientVolume = 0.30f,
            isBuiltIn = true
        ),
        FocusProfile(
            id = "creative_work",
            name = "Creative Work",
            iconKey = "palette",
            mode = FocusModeType.COUNTDOWN,
            durationMinutes = 60,
            shortBreakMinutes = 10,
            longBreakMinutes = 20,
            cyclesBeforeLongBreak = 3,
            autoStartBreaks = true,
            autoStartNextSession = false,
            blockerMode = FocusBlockerMode.BALANCED,
            ambientSound = FocusAmbientSound.FOREST_WIND,
            ambientVolume = 0.40f,
            isBuiltIn = true
        )
    )

    fun resolveProfile(profiles: List<FocusProfile>, preferredId: String): FocusProfile {
        val clean = preferredId.trim()
        return profiles.firstOrNull { it.id == clean }
            ?: profiles.firstOrNull { it.id == "deep_work" }
            ?: BUILT_IN_PROFILES.first()
    }

    fun mergeWithDefaults(customOrEdited: List<FocusProfile>): List<FocusProfile> {
        if (customOrEdited.isEmpty()) return BUILT_IN_PROFILES
        val byId = customOrEdited.associateBy { it.id }
        val mergedBuiltIns = BUILT_IN_PROFILES.map { def ->
            val override = byId[def.id]
            if (override != null) {
                override.copy(
                    isBuiltIn = true,
                    blockedPackages = override.blockedPackages.filterNot(FocusEssentialApps::isEssentialPackage),
                    intentionalOpeningPackages = override.intentionalOpeningPackages.filterNot(FocusEssentialApps::isEssentialPackage)
                )
            } else {
                def
            }
        }
        val builtInIds = BUILT_IN_PROFILES.map { it.id }.toSet()
        val extras = customOrEdited.filter { it.id !in builtInIds }.map { p ->
            p.copy(
                isBuiltIn = false,
                durationMinutes = p.durationMinutes.coerceIn(1, 360),
                shortBreakMinutes = p.shortBreakMinutes.coerceIn(1, 60),
                longBreakMinutes = p.longBreakMinutes.coerceIn(1, 90),
                cyclesBeforeLongBreak = p.cyclesBeforeLongBreak.coerceIn(1, 8),
                ambientVolume = p.ambientVolume.coerceIn(0f, 1f),
                blockedPackages = p.blockedPackages.filterNot(FocusEssentialApps::isEssentialPackage),
                intentionalOpeningPackages = p.intentionalOpeningPackages.filterNot(FocusEssentialApps::isEssentialPackage)
            )
        }
        return mergedBuiltIns + extras
    }
}

object FocusStoreCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    const val MAX_PROFILES = 24
    const val MAX_SCHEDULES = 20
    const val MAX_INTERRUPTIONS = 120
    const val MAX_APP_LIMITS = 80
    const val MAX_APP_RESTRICTIONS = 120
    const val MAX_USAGE_HISTORY_DAYS = 14

    fun decodeProfiles(rawJson: String): List<FocusProfile> {
        if (rawJson.isBlank()) return FocusProfilesCatalog.BUILT_IN_PROFILES
        val parsed = runCatching { json.decodeFromString<List<FocusProfile>>(rawJson) }.getOrNull()
        return FocusProfilesCatalog.mergeWithDefaults(parsed.orEmpty())
    }

    fun encodeProfiles(profiles: List<FocusProfile>): String {
        val cleaned = FocusProfilesCatalog.mergeWithDefaults(profiles).take(MAX_PROFILES)
        return json.encodeToString(cleaned)
    }

    fun decodeSchedules(rawJson: String): List<FocusScheduleRule> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<FocusScheduleRule>>(rawJson) }
            .getOrDefault(emptyList())
            .filter { it.id.isNotBlank() && it.startMinutes in 0..1439 && it.endMinutes in 1..1440 }
            .take(MAX_SCHEDULES)
    }

    fun encodeSchedules(rules: List<FocusScheduleRule>): String {
        val cleaned = rules.filter { it.id.isNotBlank() }.take(MAX_SCHEDULES)
        return if (cleaned.isEmpty()) "" else json.encodeToString(cleaned)
    }

    fun decodeInterruptions(rawJson: String): List<FocusInterruptionEvent> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<FocusInterruptionEvent>>(rawJson) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.timestampMillis }
            .take(MAX_INTERRUPTIONS)
    }

    fun appendInterruption(rawJson: String, event: FocusInterruptionEvent): String {
        val updated = (listOf(event) + decodeInterruptions(rawJson))
            .sortedByDescending { it.timestampMillis }
            .take(MAX_INTERRUPTIONS)
        return json.encodeToString(updated)
    }

    fun decodeAppLimits(rawJson: String): List<FocusAppLimitRule> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<FocusAppLimitRule>>(rawJson) }
            .getOrDefault(emptyList())
            .filter { it.packageName.isNotBlank() && !FocusEssentialApps.isEssentialPackage(it.packageName) }
            .distinctBy { it.packageName }
            .take(MAX_APP_LIMITS)
    }

    fun encodeAppLimits(rules: List<FocusAppLimitRule>): String {
        val cleaned = rules
            .filter { it.packageName.isNotBlank() && !FocusEssentialApps.isEssentialPackage(it.packageName) }
            .distinctBy { it.packageName }
            .map {
                it.copy(
                    weekdayLimitMinutes = it.weekdayLimitMinutes.coerceIn(1, 1440),
                    weekendLimitMinutes = it.weekendLimitMinutes.coerceIn(1, 1440),
                    maxDailyOpenings = it.maxDailyOpenings.coerceIn(0, 500),
                    openingCooldownMinutes = it.openingCooldownMinutes.coerceIn(0, 240),
                    warningThresholdPercent = it.warningThresholdPercent.coerceIn(0, 99)
                )
            }
            .take(MAX_APP_LIMITS)
        return if (cleaned.isEmpty()) "" else json.encodeToString(cleaned)
    }

    fun decodeAppRestrictions(rawJson: String): List<FocusAppRestrictionConfig> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<FocusAppRestrictionConfig>>(rawJson) }
            .getOrDefault(emptyList())
            .filter { it.packageName.isNotBlank() && !FocusEssentialApps.isEssentialPackage(it.packageName) }
            .distinctBy { it.packageName }
            .take(MAX_APP_RESTRICTIONS)
    }

    fun encodeAppRestrictions(configs: List<FocusAppRestrictionConfig>): String {
        val cleaned = configs
            .filter { it.packageName.isNotBlank() && !FocusEssentialApps.isEssentialPackage(it.packageName) }
            .distinctBy { it.packageName }
            .map {
                it.copy(
                    customDelaySeconds = it.customDelaySeconds?.coerceIn(3, 30),
                    customAllowMinutes = it.customAllowMinutes?.coerceIn(1, 60),
                    cooldownMinutes = it.cooldownMinutes.coerceIn(0, 240)
                )
            }
            .take(MAX_APP_RESTRICTIONS)
        return if (cleaned.isEmpty()) "" else json.encodeToString(cleaned)
    }

    fun decodeUsageHistory(rawJson: String): List<FocusDailyUsageLog> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<FocusDailyUsageLog>>(rawJson) }
            .getOrDefault(emptyList())
            .filter { runCatching { LocalDate.parse(it.dateIso) }.isSuccess }
            .sortedByDescending { it.dateIso }
            .take(MAX_USAGE_HISTORY_DAYS)
    }

    fun encodeUsageHistory(logs: List<FocusDailyUsageLog>): String {
        val cleaned = logs
            .filter { runCatching { LocalDate.parse(it.dateIso) }.isSuccess }
            .distinctBy { it.dateIso }
            .sortedByDescending { it.dateIso }
            .take(MAX_USAGE_HISTORY_DAYS)
        return if (cleaned.isEmpty()) "" else json.encodeToString(cleaned)
    }

    fun upsertDailyUsageLog(rawJson: String, log: FocusDailyUsageLog): String {
        val existing = decodeUsageHistory(rawJson).filterNot { it.dateIso == log.dateIso }
        return encodeUsageHistory(listOf(log) + existing)
    }
}

object FocusScheduleEngine {
    fun skipKey(ruleId: String, date: LocalDate): String = "${ruleId.trim()}|$date"

    fun promptKey(ruleId: String, triggerEpochMinute: Long): String = "${ruleId.trim()}|$triggerEpochMinute"

    fun isRuleSkippedOn(
        rule: FocusScheduleRule,
        date: LocalDate,
        skippedKeys: Set<String>
    ): Boolean = skipKey(rule.id, date) in skippedKeys

    fun isRuleActiveAt(
        rule: FocusScheduleRule,
        dateTime: LocalDateTime,
        skippedKeys: Set<String> = emptySet()
    ): Boolean {
        if (!rule.enabled || rule.daysOfWeek.isEmpty()) return false
        val minuteOfDay = dateTime.hour * 60 + dateTime.minute
        return if (rule.startMinutes < rule.endMinutes) {
            val isoDay = dateTime.dayOfWeek.value
            isoDay in rule.daysOfWeek &&
                !isRuleSkippedOn(rule, dateTime.toLocalDate(), skippedKeys) &&
                minuteOfDay in rule.startMinutes until rule.endMinutes
        } else {
            // Overnight rule (e.g. 22:30 -> 07:00): segment [start..1440) belongs to today,
            // segment [0..end) belongs to yesterday's scheduled start.
            if (minuteOfDay >= rule.startMinutes) {
                val isoDay = dateTime.dayOfWeek.value
                isoDay in rule.daysOfWeek && !isRuleSkippedOn(rule, dateTime.toLocalDate(), skippedKeys)
            } else if (minuteOfDay < rule.endMinutes) {
                val yesterday = dateTime.toLocalDate().minusDays(1)
                val yesterdayIso = yesterday.dayOfWeek.value
                yesterdayIso in rule.daysOfWeek && !isRuleSkippedOn(rule, yesterday, skippedKeys)
            } else {
                false
            }
        }
    }

    fun activeRuleNow(
        rules: List<FocusScheduleRule>,
        now: LocalDateTime = LocalDateTime.now(),
        skippedKeys: Set<String> = emptySet()
    ): FocusScheduleRule? = rules
        .filter { isRuleActiveAt(it, now, skippedKeys) }
        .maxWithOrNull(
            compareBy<FocusScheduleRule>(
                { it.autoActivate },
                { it.startMinutes },
                { it.id }
            )
        )

    fun nextScheduledOccurrence(
        rules: List<FocusScheduleRule>,
        skippedKeys: Set<String> = emptySet(),
        now: ZonedDateTime = ZonedDateTime.now()
    ): Triple<FocusScheduleRule, ZonedDateTime, Int>? {
        val enabled = rules.filter { it.enabled && it.daysOfWeek.isNotEmpty() }
        if (enabled.isEmpty()) return null
        val today = now.toLocalDate()
        var best: Triple<FocusScheduleRule, ZonedDateTime, Int>? = null
        for (rule in enabled) {
            for (dayOffset in 0..7) {
                val date = today.plusDays(dayOffset.toLong())
                if (date.dayOfWeek.value !in rule.daysOfWeek) continue
                if (isRuleSkippedOn(rule, date, skippedKeys)) continue
                val startTime = date.atStartOfDay(now.zone)
                    .plusMinutes(rule.startMinutes.toLong())
                val diffMillis = java.time.Duration.between(now, startTime).toMillis()
                if (diffMillis < -59_000L) continue
                val deltaMinutes = (diffMillis.coerceAtLeast(0L) / 60_000L).toInt()
                if (best == null || startTime.isBefore(best.second)) {
                    best = Triple(rule, startTime, deltaMinutes)
                }
                break
            }
        }
        return best
    }

    fun nextScheduledRule(
        rules: List<FocusScheduleRule>,
        now: LocalDateTime = LocalDateTime.now(),
        skippedKeys: Set<String> = emptySet()
    ): Pair<FocusScheduleRule, Int>? {
        val zonedNow = now.atZone(ZoneId.systemDefault())
        return nextScheduledOccurrence(rules, skippedKeys, zonedNow)?.let { (rule, _, mins) ->
            rule to mins
        }
    }

    fun suggestFocusBlocksFromPlanner(
        blocks: List<PlannerBlockEntity>,
        habits: List<HabitEntity>,
        today: LocalDate = LocalDate.now()
    ): List<String> {
        val todayIso = today.toString()
        val fromBlocks = blocks
            .filter { it.dateIso == todayIso }
            .sortedBy { it.startMinutes }
            .take(3)
            .map { b -> "${formatTime12Hour(b.startMinutes)} · ${b.title}" }
        val fromHabits = habits
            .filter { !it.isArchived && it.startTimeMinutes != null && it.durationMinutes > 0 }
            .sortedBy { it.startTimeMinutes }
            .take(3)
            .map { h -> "${formatTime12Hour(h.startTimeMinutes ?: 0)} · ${h.name}" }
        return (fromBlocks + fromHabits).distinct().take(4)
    }
}

object FocusAnalyticsEngine {
    fun buildSnapshot(
        sessions: List<FocusSessionEntity>,
        interruptions: List<FocusInterruptionEvent>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FocusAnalyticsSnapshot {
        val workSessions = sessions.filter { it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }
        val weekStart = today.minusDays(6)
        val monthStart = today.minusDays(29)

        val todaySummary = ExecutionStatsCalculator.summarizeFocus(workSessions, today, today)
        val weekSummary = ExecutionStatsCalculator.summarizeFocus(workSessions, weekStart, today)
        val monthSummary = ExecutionStatsCalculator.summarizeFocus(workSessions, monthStart, today)

        val totalSessions = workSessions.size
        val completedSessions = workSessions.count { it.completed }
        val completionRate = if (totalSessions == 0) 0 else ((completedSessions * 100f) / totalSessions).toInt().coerceIn(0, 100)
        val avgMin = if (totalSessions == 0) 0 else (workSessions.sumOf { it.elapsedSeconds } / 60) / totalSessions
        val longestMin = (workSessions.maxOfOrNull { it.elapsedSeconds } ?: 0) / 60

        val hourCounts = IntArray(24)
        workSessions.filter { it.completed && it.startedAtMillis > 0L }.forEach { s ->
            val hour = Instant.ofEpochMilli(s.startedAtMillis).atZone(zoneId).hour
            hourCounts[hour] += (s.elapsedSeconds / 60).coerceAtLeast(1)
        }
        val bestHour = hourCounts.indices.maxByOrNull { hourCounts[it] }?.takeIf { hourCounts[it] > 0 }
        val bestWindowLabel = bestHour?.let { h ->
            when (h) {
                in 5..11 -> "Morning (${formatHour(h)})"
                in 12..16 -> "Afternoon (${formatHour(h)})"
                in 17..20 -> "Evening (${formatHour(h)})"
                else -> "Night (${formatHour(h)})"
            }
        }

        val completedDates = workSessions
            .filter { it.completed }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .toSet()
        var streak = 0
        var cursor = if (today in completedDates) today else today.minusDays(1)
        while (cursor in completedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val weekCutoffMs = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val weekInterruptions = interruptions.count { it.timestampMillis >= weekCutoffMs }

        val daily7 = (0..6).map { offset ->
            val d = weekStart.plusDays(offset.toLong())
            val mins = ExecutionStatsCalculator.summarizeFocus(workSessions, d, d).totalMinutes
            DateLabels.weekdayShort(d.dayOfWeek) to mins
        }

        val topTargets = workSessions
            .groupBy { it.label.trim().ifEmpty { "Deep Focus" } }
            .mapValues { (_, list) -> list.sumOf { it.elapsedSeconds } / 60 }
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key to it.value }

        return FocusAnalyticsSnapshot(
            todayMinutes = todaySummary.totalMinutes,
            weekMinutes = weekSummary.totalMinutes,
            monthMinutes = monthSummary.totalMinutes,
            totalSessions = totalSessions,
            completedSessions = completedSessions,
            completionRatePercent = completionRate,
            averageSessionMinutes = avgMin,
            longestSessionMinutes = longestMin,
            bestFocusHour = bestHour,
            bestFocusWindowLabel = bestWindowLabel,
            focusStreakDays = streak,
            interruptionCountWeek = weekInterruptions,
            dailyMinutesLast7Days = daily7,
            topLinkedTargets = topTargets
        )
    }

    fun buildHeatmapCells(
        sessions: List<FocusSessionEntity>,
        today: LocalDate = LocalDate.now(),
        range: FocusHeatmapRange = FocusHeatmapRange.WEEKS_12,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        dailyGoalMinutes: Int = 60
    ): List<FocusHeatmapCell> {
        val weeks = range.weeks.coerceAtLeast(1)
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val gridStart = currentWeekStart.minusWeeks((weeks - 1).toLong())
        val workSessions = sessions.filter { it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }
        val groupedByDate = workSessions.groupBy { it.dateIso }
        val goalFloor = dailyGoalMinutes.coerceAtLeast(15)
        val observedMaxMinutes = groupedByDate.values
            .maxOfOrNull { list -> list.sumOf { it.elapsedSeconds } / 60 }
            ?: 0
        val scaleReference = maxOf(goalFloor, observedMaxMinutes).coerceAtLeast(1)

        val totalCells = weeks * 7
        return (0 until totalCells).map { idx ->
            val date = gridStart.plusDays(idx.toLong())
            val dateIso = date.toString()
            val isFuture = date.isAfter(today)
            val daySessions = if (isFuture) emptyList() else groupedByDate[dateIso].orEmpty()
            val minutes = daySessions.sumOf { it.elapsedSeconds } / 60
            val intensity = when {
                isFuture || minutes <= 0 -> 0f
                else -> (minutes.toFloat() / scaleReference.toFloat()).coerceIn(0.18f, 1f)
            }
            FocusHeatmapCell(
                dateIso = dateIso,
                minutes = minutes,
                sessionCount = daySessions.size,
                completedCount = daySessions.count { it.completed },
                intensity = intensity,
                isFuture = isFuture
            )
        }
    }

    private fun formatHour(h: Int): String {
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$h12 $amPm"
    }
}
