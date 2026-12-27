package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.domain.model.FocusAppLimitRule
import `in`.evorez.executing.domain.model.FocusAppRestrictionConfig
import `in`.evorez.executing.domain.model.FocusAppScreenTimeItem
import `in`.evorez.executing.domain.model.FocusAppUsageEntry
import `in`.evorez.executing.domain.model.FocusDailyUsageLog
import `in`.evorez.executing.domain.model.FocusDistractionCategory
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusInterventionDecision
import `in`.evorez.executing.domain.model.FocusInterventionKind
import `in`.evorez.executing.domain.model.FocusLimitScope
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusScreenTimeInsights
import `in`.evorez.executing.domain.model.FocusSessionPhase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

enum class UsageEventKind {
    FOREGROUND_RESUMED,
    FOREGROUND_PAUSED,
    SCREEN_INTERACTIVE,
    SCREEN_NON_INTERACTIVE,
    DEVICE_SHUTDOWN,
    DEVICE_STARTUP
}

data class UsageTimelineEvent(
    val packageName: String,
    val timestampMillis: Long,
    val kind: UsageEventKind,
    val className: String = ""
)

data class DailyUsageComputationResult(
    val dateIso: String,
    val entries: List<FocusAppUsageEntry>,
    val totalForegroundMillis: Long,
    val discardedMalformedCount: Int = 0
)

/**
 * Pure, deterministic foreground usage & limit-evaluation engine.
 *
 * Handles duplicate events, missing pause events, app switching, device reboot,
 * timezone boundaries, clock backward/forward jumps, screen-off periods, and
 * conservative multi-window attribution without fabricating unavailable data.
 */
object FocusUsageEngine {

    private const val DUPLICATE_EVENT_WINDOW_MS = 250L
    private const val REOPEN_DEBOUNCE_WINDOW_MS = 3_000L
    private const val MAX_FUTURE_CLOCK_SKEW_MS = 5_000L

    fun categorizePackage(packageName: String, label: String = ""): FocusDistractionCategory {
        val hay = "${packageName.lowercase()} ${label.lowercase()}"
        return when {
            listOf("instagram", "tiktok", "musically", "snapchat", "facebook", "twitter", "threads", "discord", "whatsapp", "telegram", "reddit", "pinterest", "linkedin")
                .any { it in hay } -> FocusDistractionCategory.SOCIAL
            listOf("youtube", "netflix", "twitch", "primevideo", "hotstar", "disney", "vimeo", "mxplayer")
                .any { it in hay } -> FocusDistractionCategory.VIDEO
            listOf("game", "roblox", "pubg", "freefire", "minecraft", "clash", "brawl", "genshin", "candycrush", "ea.", "supercell", "zynga")
                .any { it in hay } -> FocusDistractionCategory.GAMES
            listOf("news", "flipboard", "inshorts", "medium", "substack", "bbc", "cnn", "nytimes")
                .any { it in hay } -> FocusDistractionCategory.NEWS
            listOf("amazon", "flipkart", "myntra", "ebay", "etsy", "shein", "temu", "shopify", "meesho")
                .any { it in hay } -> FocusDistractionCategory.SHOPPING
            else -> FocusDistractionCategory.OTHER
        }
    }

    /**
     * Computes foreground duration and opening counts strictly bounded to [targetDate] in [zoneId].
     */
    fun computeDailyUsage(
        events: List<UsageTimelineEvent>,
        targetDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        labelResolver: (String) -> String = { it }
    ): DailyUsageComputationResult {
        val dayStartMs = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nextDayStartMs = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val windowEndMs = minOf(nextDayStartMs, nowMillis).coerceAtLeast(dayStartMs)

        if (events.isEmpty() || windowEndMs <= dayStartMs) {
            return DailyUsageComputationResult(
                dateIso = targetDate.toString(),
                entries = emptyList(),
                totalForegroundMillis = 0L
            )
        }

        val maxAcceptableTs = nowMillis + MAX_FUTURE_CLOCK_SKEW_MS
        var discardedCount = 0
        val sorted = events
            .asSequence()
            .filter { ev ->
                val valid = ev.timestampMillis > 0L && ev.timestampMillis <= maxAcceptableTs
                if (!valid) discardedCount++
                valid
            }
            .sortedBy { it.timestampMillis }
            .toList()

        val activeSinceByPkg = linkedMapOf<String, Long>()
        val usedMsByPkg = linkedMapOf<String, Long>()
        val opensByPkg = linkedMapOf<String, Int>()
        val lastOpenedByPkg = linkedMapOf<String, Long>()
        val lastPausedByPkg = linkedMapOf<String, Long>()
        val lastEventByPkg = linkedMapOf<String, Long>()

        var lastRawSignature = ""
        var lastRawTs = Long.MIN_VALUE
        var screenInteractive = true
        var deviceShutDown = false
        var lastActiveNonTransientPkg: String? = null

        fun attributeInterval(pkg: String, rawStartMs: Long, rawEndMs: Long) {
            if (pkg.isBlank() || FocusEssentialApps.isEssentialPackage(pkg)) return
            val clampedStart = maxOf(rawStartMs, dayStartMs)
            val clampedEnd = minOf(rawEndMs, windowEndMs)
            if (clampedEnd > clampedStart) {
                usedMsByPkg[pkg] = (usedMsByPkg[pkg] ?: 0L) + (clampedEnd - clampedStart)
            }
        }

        fun closeAllActive(atMs: Long) {
            activeSinceByPkg.entries.forEach { (pkg, sinceMs) ->
                attributeInterval(pkg, sinceMs, atMs)
                lastPausedByPkg[pkg] = atMs
            }
            activeSinceByPkg.clear()
        }

        for (ev in sorted) {
            if (ev.timestampMillis > windowEndMs) break
            val sig = "${ev.kind.name}|${ev.packageName}"
            if (sig == lastRawSignature && (ev.timestampMillis - lastRawTs) in 0L..DUPLICATE_EVENT_WINDOW_MS) {
                continue
            }
            lastRawSignature = sig
            lastRawTs = ev.timestampMillis

            when (ev.kind) {
                UsageEventKind.DEVICE_SHUTDOWN -> {
                    closeAllActive(ev.timestampMillis)
                    deviceShutDown = true
                    lastActiveNonTransientPkg = null
                }
                UsageEventKind.DEVICE_STARTUP -> {
                    // Never carry stale pre-reboot open intervals across a power cycle
                    activeSinceByPkg.clear()
                    deviceShutDown = false
                    screenInteractive = true
                    lastActiveNonTransientPkg = null
                }
                UsageEventKind.SCREEN_NON_INTERACTIVE -> {
                    closeAllActive(ev.timestampMillis)
                    screenInteractive = false
                    lastActiveNonTransientPkg = null
                }
                UsageEventKind.SCREEN_INTERACTIVE -> {
                    screenInteractive = true
                }
                UsageEventKind.FOREGROUND_PAUSED -> {
                    val pkg = ev.packageName.trim()
                    if (pkg.isNotEmpty()) {
                        val startedAt = activeSinceByPkg.remove(pkg)
                        if (startedAt != null) {
                            attributeInterval(pkg, startedAt, ev.timestampMillis)
                        }
                        lastPausedByPkg[pkg] = ev.timestampMillis
                        lastEventByPkg[pkg] = ev.timestampMillis
                    }
                }
                UsageEventKind.FOREGROUND_RESUMED -> {
                    val pkg = ev.packageName.trim()
                    if (pkg.isEmpty()) continue
                    if (deviceShutDown) deviceShutDown = false
                    screenInteractive = true

                    val essential = FocusEssentialApps.isEssentialPackage(pkg)

                    // Handle missing FOREGROUND_PAUSED on prior foreground app cleanly:
                    // close any other non-essential app still marked active before starting the new one.
                    val staleOtherKeys = activeSinceByPkg.keys.filter { it != pkg }
                    for (other in staleOtherKeys) {
                        val started = activeSinceByPkg.remove(other) ?: continue
                        attributeInterval(other, started, ev.timestampMillis)
                        lastPausedByPkg[other] = ev.timestampMillis
                    }

                    if (essential) {
                        // Do not credit essential system packages as distraction usage,
                        // and keep brief launcher/overlay bounces from fragmenting app sessions.
                        continue
                    }

                    val alreadyActive = pkg in activeSinceByPkg
                    if (!alreadyActive) {
                        activeSinceByPkg[pkg] = ev.timestampMillis
                    }

                    // Increment opening count ONLY when within today's window and not a duplicate / rapid bounce
                    if (ev.timestampMillis >= dayStartMs) {
                        val lastOpen = lastOpenedByPkg[pkg] ?: Long.MIN_VALUE
                        val lastPause = lastPausedByPkg[pkg] ?: Long.MIN_VALUE
                        val sameContinuousApp = lastActiveNonTransientPkg == pkg &&
                            (ev.timestampMillis - lastPause) in 0L..REOPEN_DEBOUNCE_WINDOW_MS
                        val duplicateResume = alreadyActive ||
                            (ev.timestampMillis - lastOpen) in 0L..REOPEN_DEBOUNCE_WINDOW_MS ||
                            sameContinuousApp

                        if (!duplicateResume) {
                            opensByPkg[pkg] = (opensByPkg[pkg] ?: 0) + 1
                            lastOpenedByPkg[pkg] = ev.timestampMillis
                        }
                        lastEventByPkg[pkg] = ev.timestampMillis
                        lastActiveNonTransientPkg = pkg
                    }
                }
            }
        }

        if (screenInteractive && !deviceShutDown) {
            closeAllActive(windowEndMs)
        } else {
            activeSinceByPkg.clear()
        }

        val allPkgs = (usedMsByPkg.keys + opensByPkg.keys).distinct()
        val entries = allPkgs.mapNotNull { pkg ->
            val used = usedMsByPkg[pkg] ?: 0L
            val opens = opensByPkg[pkg] ?: 0
            if (used <= 0L && opens <= 0) return@mapNotNull null
            val label = labelResolver(pkg).ifBlank { pkg }
            FocusAppUsageEntry(
                packageName = pkg,
                appLabel = label,
                usedMillis = used,
                openCount = opens,
                lastOpenedEpochMs = lastOpenedByPkg[pkg] ?: 0L,
                lastEventTimestampMs = lastEventByPkg[pkg] ?: 0L,
                category = categorizePackage(pkg, label)
            )
        }.sortedByDescending { it.usedMillis }

        return DailyUsageComputationResult(
            dateIso = targetDate.toString(),
            entries = entries,
            totalForegroundMillis = entries.sumOf { it.usedMillis },
            discardedMalformedCount = discardedCount
        )
    }

    /**
     * Merges a live event-driven transition (e.g., from Accessibility Guard) into today's
     * [FocusDailyUsageLog], automatically resetting at midnight and deduplicating repeated events.
     */
    fun recordLiveOpenEvent(
        currentLog: FocusDailyUsageLog?,
        packageName: String,
        appLabel: String,
        nowMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
        debounceMs: Long = REOPEN_DEBOUNCE_WINDOW_MS
    ): Pair<FocusDailyUsageLog, Boolean> {
        val todayIso = today.toString()
        val baseLog = if (currentLog == null || currentLog.dateIso != todayIso) {
            FocusDailyUsageLog(dateIso = todayIso)
        } else {
            currentLog
        }
        if (packageName.isBlank() || FocusEssentialApps.isEssentialPackage(packageName)) {
            return baseLog to false
        }
        val existing = baseLog.entries.firstOrNull { it.packageName == packageName }
        if (existing != null && (nowMillis - existing.lastOpenedEpochMs) in 0L..debounceMs) {
            return baseLog to false
        }
        val label = appLabel.ifBlank { existing?.appLabel.orEmpty() }.ifBlank { packageName }
        val updatedEntry = if (existing == null) {
            FocusAppUsageEntry(
                packageName = packageName,
                appLabel = label,
                usedMillis = 0L,
                openCount = 1,
                lastOpenedEpochMs = nowMillis,
                lastEventTimestampMs = nowMillis,
                category = categorizePackage(packageName, label)
            )
        } else {
            existing.copy(
                appLabel = label,
                openCount = existing.openCount + 1,
                lastOpenedEpochMs = nowMillis,
                lastEventTimestampMs = nowMillis
            )
        }
        val updatedEntries = listOf(updatedEntry) + baseLog.entries.filterNot { it.packageName == packageName }
        return baseLog.copy(entries = updatedEntries.sortedByDescending { it.usedMillis }) to true
    }

    /**
     * Credits a live foreground interval (bounded to [today] and capped at 4h per continuous span)
     * when switching away from [packageName] without waiting for periodic UsageStats sync.
     */
    fun recordLiveForegroundDuration(
        currentLog: FocusDailyUsageLog?,
        packageName: String,
        appLabel: String,
        enteredAtMillis: Long,
        exitedAtMillis: Long,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FocusDailyUsageLog {
        val todayIso = today.toString()
        val baseLog = if (currentLog == null || currentLog.dateIso != todayIso) {
            FocusDailyUsageLog(dateIso = todayIso)
        } else {
            currentLog
        }
        if (packageName.isBlank() || FocusEssentialApps.isEssentialPackage(packageName) || enteredAtMillis <= 0L) {
            return baseLog
        }
        val dayStartMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val clampedStart = maxOf(enteredAtMillis, dayStartMs)
        val deltaMs = (exitedAtMillis - clampedStart).coerceIn(0L, 4 * 3_600_000L)
        if (deltaMs <= 0L) return baseLog

        val existing = baseLog.entries.firstOrNull { it.packageName == packageName }
        val label = appLabel.ifBlank { existing?.appLabel.orEmpty() }.ifBlank { packageName }
        val updatedEntry = if (existing == null) {
            FocusAppUsageEntry(
                packageName = packageName,
                appLabel = label,
                usedMillis = deltaMs,
                openCount = 1,
                lastOpenedEpochMs = clampedStart,
                lastEventTimestampMs = exitedAtMillis,
                category = categorizePackage(packageName, label)
            )
        } else {
            existing.copy(
                appLabel = label,
                usedMillis = existing.usedMillis + deltaMs,
                lastEventTimestampMs = exitedAtMillis
            )
        }
        val updatedEntries = listOf(updatedEntry) + baseLog.entries.filterNot { it.packageName == packageName }
        return baseLog.copy(entries = updatedEntries.sortedByDescending { it.usedMillis })
    }

    fun isLimitRuleCurrentlyInScope(
        rule: FocusAppLimitRule,
        focusRunning: Boolean,
        focusLimitDuringFocus: Boolean,
        focusLimitDuringSchedules: Boolean,
        focusLimitAllDayEnabled: Boolean,
        schedules: List<FocusScheduleRule>,
        skippedScheduleKeys: Set<String>,
        nowDateTime: LocalDateTime
    ): Boolean {
        if (!rule.enabled || rule.paused) return false
        return when (rule.scope) {
            FocusLimitScope.ALWAYS -> focusLimitAllDayEnabled
            FocusLimitScope.DURING_FOCUS -> focusLimitDuringFocus && focusRunning
            FocusLimitScope.DURING_SCHEDULES -> {
                if (!focusLimitDuringSchedules) return false
                val activeRules = schedules.filter {
                    FocusScheduleEngine.isRuleActiveAt(it, nowDateTime, skippedScheduleKeys)
                }
                if (rule.scheduleRuleIds.isEmpty()) {
                    activeRules.isNotEmpty()
                } else {
                    activeRules.any { it.id in rule.scheduleRuleIds }
                }
            }
        }
    }

    fun evaluateLimitIntervention(
        packageName: String,
        rule: FocusAppLimitRule?,
        restrictionConfig: FocusAppRestrictionConfig?,
        usageEntry: FocusAppUsageEntry?,
        lastAllowedAtMs: Long?,
        nowEpochMs: Long,
        nowDateTime: LocalDateTime,
        focusRunning: Boolean,
        focusLimitDuringFocus: Boolean,
        focusLimitDuringSchedules: Boolean,
        focusLimitAllDayEnabled: Boolean,
        schedules: List<FocusScheduleRule>,
        skippedScheduleKeys: Set<String>,
        globalCooldownSeconds: Int,
        defaultDelaySeconds: Int,
        defaultAllowMinutes: Int
    ): FocusInterventionDecision {
        val allowIntentional = restrictionConfig?.allowIntentionalOpening ?: true
        val delaySec = (restrictionConfig?.customDelaySeconds ?: defaultDelaySeconds).coerceIn(0, 30)
        val allowMin = (restrictionConfig?.customAllowMinutes ?: defaultAllowMinutes).coerceIn(1, 60)

        if (rule == null ||
            !isLimitRuleCurrentlyInScope(
                rule = rule,
                focusRunning = focusRunning,
                focusLimitDuringFocus = focusLimitDuringFocus,
                focusLimitDuringSchedules = focusLimitDuringSchedules,
                focusLimitAllDayEnabled = focusLimitAllDayEnabled,
                schedules = schedules,
                skippedScheduleKeys = skippedScheduleKeys,
                nowDateTime = nowDateTime
            )
        ) {
            return FocusInterventionDecision(
                kind = FocusInterventionKind.ALLOW,
                packageName = packageName,
                allowIntentionalOpen = allowIntentional,
                suggestedDelaySeconds = delaySec,
                suggestedAllowMinutes = allowMin
            )
        }

        val limitMin = rule.limitMinutesFor(nowDateTime.dayOfWeek)
        val usedMin = ((usageEntry?.usedMillis ?: 0L) / 60_000L).toInt()
        val remainingMin = (limitMin - usedMin).coerceAtLeast(0)
        val openCount = usageEntry?.openCount ?: 0
        val maxOpens = rule.maxDailyOpenings.takeIf { it > 0 }

        if ((usageEntry?.usedMillis ?: 0L) >= limitMin * 60_000L) {
            return FocusInterventionDecision(
                kind = FocusInterventionKind.LIMIT_TIME_REACHED,
                packageName = packageName,
                reasonCode = "daily_limit",
                remainingMinutes = 0,
                openCountToday = openCount,
                maxOpeningsToday = maxOpens,
                allowIntentionalOpen = false,
                suggestedDelaySeconds = delaySec,
                suggestedAllowMinutes = allowMin
            )
        }

        if (maxOpens != null && openCount >= maxOpens) {
            return FocusInterventionDecision(
                kind = FocusInterventionKind.LIMIT_OPENINGS_REACHED,
                packageName = packageName,
                reasonCode = "daily_openings",
                remainingMinutes = remainingMin,
                openCountToday = openCount,
                maxOpeningsToday = maxOpens,
                allowIntentionalOpen = false,
                suggestedDelaySeconds = delaySec,
                suggestedAllowMinutes = allowMin
            )
        }

        val cooldownMs = maxOf(
            rule.openingCooldownMinutes * 60_000L,
            (restrictionConfig?.cooldownMinutes ?: 0) * 60_000L,
            globalCooldownSeconds.coerceAtLeast(0) * 1_000L
        )
        if (cooldownMs > 0L && lastAllowedAtMs != null && lastAllowedAtMs > 0L) {
            val remainingCdMs = (lastAllowedAtMs + cooldownMs) - nowEpochMs
            if (remainingCdMs > 0L) {
                return FocusInterventionDecision(
                    kind = FocusInterventionKind.COOLDOWN_ACTIVE,
                    packageName = packageName,
                    reasonCode = "cooldown",
                    remainingMinutes = remainingMin,
                    openCountToday = openCount,
                    maxOpeningsToday = maxOpens,
                    cooldownRemainingSeconds = ((remainingCdMs + 999L) / 1000L).toInt(),
                    allowIntentionalOpen = false,
                    suggestedDelaySeconds = delaySec,
                    suggestedAllowMinutes = allowMin
                )
            }
        }

        return FocusInterventionDecision(
            kind = FocusInterventionKind.ALLOW,
            packageName = packageName,
            remainingMinutes = remainingMin,
            openCountToday = openCount,
            maxOpeningsToday = maxOpens,
            allowIntentionalOpen = allowIntentional,
            suggestedDelaySeconds = delaySec,
            suggestedAllowMinutes = allowMin
        )
    }

    fun shouldEmitApproachingLimitWarning(
        rule: FocusAppLimitRule,
        usageEntry: FocusAppUsageEntry?,
        alreadyWarnedPackages: Set<String>,
        today: LocalDate
    ): Boolean {
        if (!rule.enabled || rule.paused || rule.warningThresholdPercent <= 0) return false
        if (rule.packageName in alreadyWarnedPackages) return false
        val limitMs = rule.limitMinutesFor(today.dayOfWeek) * 60_000L
        val usedMs = usageEntry?.usedMillis ?: 0L
        if (usedMs <= 0L || usedMs >= limitMs) return false
        val pct = ((usedMs.toDouble() / limitMs.toDouble()) * 100.0)
        return pct >= rule.warningThresholdPercent.toDouble()
    }

    fun buildScreenTimeInsights(
        hasUsageAccess: Boolean,
        usageHistory: List<FocusDailyUsageLog>,
        limits: List<FocusAppLimitRule>,
        sessions: List<FocusSessionEntity>,
        interruptions: List<FocusInterruptionEvent>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FocusScreenTimeInsights {
        val todayIso = today.toString()
        val yesterdayIso = today.minusDays(1).toString()
        val weekStart = today.minusDays(6)
        val weekCutoffMs = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val todayStartMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val todayLog = usageHistory.firstOrNull { it.dateIso == todayIso }
        val yesterdayLog = usageHistory.firstOrNull { it.dateIso == yesterdayIso }

        val todayScreenMin = ((todayLog?.entries?.sumOf { it.usedMillis } ?: 0L) / 60_000L).toInt()
        val yesterdayMin = yesterdayLog?.entries?.sumOf { it.usedMillis }?.let { (it / 60_000L).toInt() }

        val recentLogs = usageHistory.filter { log ->
            val d = runCatching { LocalDate.parse(log.dateIso) }.getOrNull() ?: return@filter false
            !d.isBefore(weekStart) && !d.isAfter(today)
        }
        val priorLogs = recentLogs.filter { it.dateIso != todayIso }
        val weeklyAvgMin = if (priorLogs.isNotEmpty()) {
            priorLogs.map { (it.entries.sumOf { e -> e.usedMillis } / 60_000L).toInt() }.average().roundToInt()
        } else {
            null
        }
        val weeklyDelta = if (weeklyAvgMin != null && weeklyAvgMin > 0 && hasUsageAccess) {
            (((todayScreenMin - weeklyAvgMin).toFloat() / weeklyAvgMin.toFloat()) * 100f).roundToInt()
        } else {
            null
        }

        val todayFocusMin = ExecutionStatsCalculator.summarizeFocus(
            sessions.filter { it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 },
            today,
            today
        ).totalMinutes

        val interventionActions = setOf("blocked", "intentional_open", "short_form_guard", "limit_reached", "limit_openings", "cooldown", "reminder_sent")
        val interventionsWeek = interruptions.count { it.timestampMillis >= weekCutoffMs && it.actionTaken in interventionActions }
        val interventionsToday = interruptions.count { it.timestampMillis >= todayStartMs && it.actionTaken in interventionActions }

        val limitsByPkg = limits.associateBy { it.packageName }
        val entriesByPkg = todayLog?.entries.orEmpty().associateBy { it.packageName }
        val allReportPkgs = (entriesByPkg.keys + limitsByPkg.keys).distinct()

        val mostUsed = allReportPkgs.mapNotNull { pkg ->
            val entry = entriesByPkg[pkg]
            val limit = limitsByPkg[pkg]
            val usedMin = ((entry?.usedMillis ?: 0L) / 60_000L).toInt()
            val opens = entry?.openCount ?: 0
            if (entry == null && limit == null) return@mapNotNull null
            val limitMin = limit?.takeIf { it.enabled }?.limitMinutesFor(today.dayOfWeek)
            val remainingMin = limitMin?.let { (it - usedMin).coerceAtLeast(0) }
            val frac = if (limitMin != null && limitMin > 0) (usedMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f
            FocusAppScreenTimeItem(
                packageName = pkg,
                appLabel = entry?.appLabel?.ifBlank { null } ?: limit?.appLabel?.ifBlank { null } ?: pkg,
                usedMinutes = usedMin,
                openCount = opens,
                limitMinutes = limitMin,
                maxDailyOpenings = limit?.maxDailyOpenings?.takeIf { it > 0 },
                remainingMinutes = remainingMin,
                progressFraction = frac,
                category = limit?.category ?: entry?.category ?: categorizePackage(pkg),
                isOverLimit = limitMin != null && usedMin >= limitMin,
                isPaused = limit?.paused == true
            )
        }.sortedWith(
            compareByDescending<FocusAppScreenTimeItem> { it.usedMinutes }
                .thenByDescending { it.openCount }
                .thenBy { it.appLabel.lowercase() }
        ).take(8)

        val categoryBreakdown = todayLog?.entries.orEmpty()
            .groupBy { limitsByPkg[it.packageName]?.category ?: it.category }
            .mapValues { (_, list) -> (list.sumOf { it.usedMillis } / 60_000L).toInt() }
            .entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        return FocusScreenTimeInsights(
            hasUsageAccess = hasUsageAccess,
            todayScreenTimeMinutes = todayScreenMin,
            yesterdayMinutes = yesterdayMin,
            weeklyAverageMinutes = weeklyAvgMin,
            weeklyDeltaPercent = weeklyDelta,
            todayFocusMinutes = todayFocusMin,
            totalInterventionsToday = interventionsToday,
            totalInterventionsWeek = interventionsWeek,
            mostUsedApps = mostUsed,
            categoryBreakdown = categoryBreakdown
        )
    }
}
