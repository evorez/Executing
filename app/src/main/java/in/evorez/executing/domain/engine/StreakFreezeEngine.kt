package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class StreakProtectionRecord(
    val dateIso: String,
    val mode: String, // "AUTO", "MANUAL", or "CHALLENGE"
    val appliedAtMillis: Long,
    val habitIds: Set<Long> = emptySet(),
    val reason: String = ""
)

@Serializable
data class StreakRecoveryChallenge(
    val challengeId: String,
    val habitId: Long,
    val habitName: String,
    val missedDateIso: String,
    val title: String,
    val targetSteps: Int = 2,
    val completedSteps: Int = 0,
    val status: String = STATUS_ACTIVE,
    val createdAtMillis: Long = 0L,
    val resolvedAtMillis: Long? = null
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_DISMISSED = "DISMISSED"
    }

    val progressFraction: Float
        get() = (completedSteps.toFloat() / targetSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class StreakFreezeRecoveryCandidate(
    val habitId: Long,
    val habitName: String,
    val dateIso: String
)

data class StreakFreezeEvaluationResult(
    val tokens: Int,
    val earnedMilestones: Int,
    val protectedDateIsos: Set<String>,
    val history: List<StreakProtectionRecord>,
    val newlyAutoProtectedDates: List<String>,
    val eligibleManualRecoveryDates: List<String>,
    val daysTowardNextToken: Int,
    val earnIntervalDays: Int,
    val eligibleManualRecoveryItems: List<StreakFreezeRecoveryCandidate> = emptyList(),
    val protectedDatesByHabit: Map<Long, Set<String>> = emptyMap()
)

/**
 * Earnable Streak Freeze & 48-hour Recovery engine.
 * - Earns 1 token per [earnIntervalDays] (default 7) genuine qualifying days, capped at [maxTokens] (default 3).
 * - Uses [earnedMilestones] watermark to prevent duplicate token farming via clock rollback or toggling.
 * - Enforces per-habit isolation: freezing Habit A on a date does NOT protect Habit B on the same date.
 * - Never fabricates completions or alters raw genuine execution stats.
 */
object StreakFreezeEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeHistory(records: List<StreakProtectionRecord>): String =
        json.encodeToString(records.takeLast(120))

    fun decodeHistory(raw: String): List<StreakProtectionRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<StreakProtectionRecord>>(raw) }.getOrDefault(emptyList())
    }

    /**
     * Resolves the exact protected dates for [habitId] from [history], falling back to
     * [fallbackProtectedIsos] only for dates that have no explicit per-habit record in [history].
     */
    fun protectedDatesForHabit(
        habitId: Long,
        history: List<StreakProtectionRecord>,
        fallbackProtectedIsos: Set<String> = emptySet()
    ): Set<String> {
        val result = linkedSetOf<String>()
        val historyDates = hashSetOf<String>()
        history.forEach { rec ->
            historyDates.add(rec.dateIso)
            if (rec.habitIds.isEmpty() || habitId in rec.habitIds) {
                result.add(rec.dateIso)
            }
        }
        fallbackProtectedIsos.forEach { iso ->
            if (iso !in historyDates) {
                result.add(iso)
            }
        }
        return result
    }

    fun protectedDatesByHabit(
        habits: List<HabitEntity>,
        history: List<StreakProtectionRecord>,
        fallbackProtectedIsos: Set<String> = emptySet()
    ): Map<Long, Set<String>> =
        habits.associate { h ->
            h.id to if (h.streakProtectionEnabled) {
                protectedDatesForHabit(h.id, history, fallbackProtectedIsos)
            } else {
                emptySet()
            }
        }

    fun isHabitProtectedOnDate(
        habitId: Long,
        dateIso: String,
        history: List<StreakProtectionRecord>,
        fallbackProtectedIsos: Set<String> = emptySet()
    ): Boolean = dateIso in protectedDatesForHabit(habitId, history, fallbackProtectedIsos)

    fun reconcile(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        existingProtectedIsos: Set<String>,
        existingHistory: List<StreakProtectionRecord>,
        currentTokens: Int,
        earnedMilestones: Int,
        freezeEnabled: Boolean,
        autoFreezeEnabled: Boolean,
        maxTokens: Int = 3,
        earnIntervalDays: Int = 7,
        recoveryWindowHours: Int = 48,
        today: LocalDate = SystemExecutingClock.today(),
        highestObservedDate: LocalDate? = null,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): StreakFreezeEvaluationResult {
        val safeMax = maxTokens.coerceIn(1, 10)
        val safeInterval = earnIntervalDays.coerceIn(3, 30)
        val windowDays = (recoveryWindowHours.coerceIn(12, 168) / 24).coerceAtLeast(1)
        val clockRollback = HabitScheduleEngine.isClockRollbackDetected(today, highestObservedDate)

        // Genuine qualifying dates strictly from actual completed habits/tasks
        val genuineDates = linkedSetOf<LocalDate>()
        logs.forEach { l ->
            if (l.state == HabitDayState.COMPLETED) {
                runCatching { LocalDate.parse(l.dateIso) }.getOrNull()?.takeIf { !it.isAfter(today) }?.let { genuineDates.add(it) }
            }
        }
        tasks.forEach { t ->
            if (t.isCompleted) {
                runCatching { LocalDate.parse(t.dateIso) }.getOrNull()?.takeIf { !it.isAfter(today) }?.let { genuineDates.add(it) }
            }
        }

        // Award tokens strictly for new genuine milestones (never on clock rollback)
        var tokens = currentTokens.coerceIn(0, safeMax)
        var milestones = earnedMilestones.coerceAtLeast(0)
        if (!clockRollback) {
            val totalGenuine = genuineDates.size
            val reachedMilestones = totalGenuine / safeInterval
            if (reachedMilestones > milestones) {
                val gained = reachedMilestones - milestones
                tokens = (tokens + gained).coerceAtMost(safeMax)
                milestones = reachedMilestones
            }
        }

        val logsByHabitDate = logs.associateBy { it.habitId to it.dateIso }
        val protectableHabits = habits.filter { !it.isArchived && it.scheduleType != ScheduleType.ONCE }
        val protectableById = protectableHabits.associateBy { it.id }

        // Prune protection history per-habit: only drop a habit's protection on a date if THAT habit
        // was genuinely completed on that date (or if legacy habitIds is empty and account genuineDates has it).
        val history = mutableListOf<StreakProtectionRecord>()
        existingHistory.forEach { rec ->
            val d = runCatching { LocalDate.parse(rec.dateIso) }.getOrNull() ?: return@forEach
            if (d.isAfter(today)) return@forEach
            if (rec.habitIds.isEmpty()) {
                if (d !in genuineDates && rec.dateIso in existingProtectedIsos) {
                    history += rec
                }
            } else {
                val remainingHabits = rec.habitIds.filterTo(linkedSetOf()) { hId ->
                    hId in protectableById &&
                        logsByHabitDate[hId to rec.dateIso]?.state != HabitDayState.COMPLETED
                }
                if (remainingHabits.isNotEmpty()) {
                    history += rec.copy(habitIds = remainingHabits)
                }
            }
        }

        // Legacy fallback dates that have no explicit history entry
        val historyDateSet = history.mapTo(hashSetOf()) { it.dateIso }
        val legacyFallbackDates = existingProtectedIsos
            .asSequence()
            .filter { iso ->
                iso !in historyDateSet &&
                    runCatching { LocalDate.parse(iso) }.getOrNull()?.let { !it.isAfter(today) && it !in genuineDates } == true
            }
            .toCollection(linkedSetOf())

        val newlyProtected = mutableListOf<String>()

        fun isHabitEligibleMissedDate(habit: HabitEntity, d: LocalDate): Boolean {
            if (!habit.streakProtectionEnabled) return false
            if (d.isAfter(today.minusDays(1)) || d.isBefore(today.minusDays(windowDays.toLong()))) return false
            val iso = d.toString()
            if (isHabitProtectedOnDate(habit.id, iso, history, legacyFallbackDates)) return false
            val state = HabitScheduleEngine.resolveDayState(
                habit = habit,
                date = d,
                log = logsByHabitDate[habit.id to iso],
                today = today
            )
            return state != HabitDayState.NOT_SCHEDULED &&
                state != HabitDayState.INTENTIONALLY_SKIPPED &&
                state != HabitDayState.COMPLETED
        }

        fun habitHasPriorMomentum(habit: HabitEntity, candidate: LocalDate): Boolean {
            var cursor = candidate.minusDays(1)
            for (step in 1..7) {
                val iso = cursor.toString()
                if (isHabitProtectedOnDate(habit.id, iso, history, legacyFallbackDates)) return true
                val state = HabitScheduleEngine.resolveDayState(
                    habit = habit,
                    date = cursor,
                    log = logsByHabitDate[habit.id to iso],
                    today = today
                )
                when (state) {
                    HabitDayState.COMPLETED -> return true
                    HabitDayState.NOT_SCHEDULED,
                    HabitDayState.INTENTIONALLY_SKIPPED -> cursor = cursor.minusDays(1)
                    else -> return false
                }
            }
            return false
        }

        // Automatic freeze applies per-habit only when freezeEnabled + autoFreezeEnabled + not clock rollback,
        // and only for habits that actually had an active prior streak before the missed date.
        if (freezeEnabled && autoFreezeEnabled && !clockRollback && tokens > 0) {
            for (offset in windowDays downTo 1) {
                if (tokens <= 0) break
                val candidate = today.minusDays(offset.toLong())
                val iso = candidate.toString()
                for (habit in protectableHabits) {
                    if (tokens <= 0) break
                    if (!isHabitEligibleMissedDate(habit, candidate)) continue
                    if (!habitHasPriorMomentum(habit, candidate)) continue
                    tokens--
                    if (iso !in newlyProtected) newlyProtected += iso
                    history += StreakProtectionRecord(
                        dateIso = iso,
                        mode = "AUTO",
                        appliedAtMillis = nowMillis,
                        habitIds = setOf(habit.id)
                    )
                }
            }
        }

        val manualCandidates = if (freezeEnabled && tokens > 0 && !clockRollback) {
            (1..windowDays).flatMap { offset ->
                val d = today.minusDays(offset.toLong())
                val iso = d.toString()
                protectableHabits
                    .filter { isHabitEligibleMissedDate(it, d) }
                    .map { habit ->
                        StreakFreezeRecoveryCandidate(
                            habitId = habit.id,
                            habitName = habit.name,
                            dateIso = iso
                        )
                    }
            }
        } else {
            emptyList()
        }

        val protectedSet = linkedSetOf<String>()
        protectedSet.addAll(legacyFallbackDates)
        history.forEach { rec ->
            val d = runCatching { LocalDate.parse(rec.dateIso) }.getOrNull()
            if (d != null && d !in genuineDates) {
                protectedSet.add(rec.dateIso)
            }
        }

        val byHabit = protectedDatesByHabit(habits, history, protectedSet)
        val daysTowardNext = genuineDates.size % safeInterval

        return StreakFreezeEvaluationResult(
            tokens = tokens,
            earnedMilestones = milestones,
            protectedDateIsos = protectedSet,
            history = history.takeLast(120),
            newlyAutoProtectedDates = newlyProtected,
            eligibleManualRecoveryDates = manualCandidates.map { it.dateIso }.distinct(),
            daysTowardNextToken = daysTowardNext,
            earnIntervalDays = safeInterval,
            eligibleManualRecoveryItems = manualCandidates,
            protectedDatesByHabit = byHabit
        )
    }

    fun applyManualFreeze(
        targetDateIso: String,
        currentTokens: Int,
        existingProtectedIsos: Set<String>,
        existingHistory: List<StreakProtectionRecord>,
        eligibleDates: List<String>,
        targetHabitId: Long? = null,
        eligibleItems: List<StreakFreezeRecoveryCandidate> = emptyList(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): Triple<Int, Set<String>, List<StreakProtectionRecord>>? {
        if (currentTokens <= 0) return null
        val resolvedHabitId = targetHabitId
            ?: eligibleItems.firstOrNull { it.dateIso == targetDateIso }?.habitId
        if (resolvedHabitId != null) {
            if (eligibleItems.isNotEmpty()) {
                if (eligibleItems.none { it.dateIso == targetDateIso && it.habitId == resolvedHabitId }) return null
            } else if (targetDateIso !in eligibleDates) {
                return null
            }
            if (isHabitProtectedOnDate(resolvedHabitId, targetDateIso, existingHistory, existingProtectedIsos)) {
                return null
            }
        } else {
            if (targetDateIso !in eligibleDates) return null
            if (targetDateIso in existingProtectedIsos) return null
        }

        val nextProtected = existingProtectedIsos + targetDateIso
        val record = StreakProtectionRecord(
            dateIso = targetDateIso,
            mode = "MANUAL",
            appliedAtMillis = nowMillis,
            habitIds = resolvedHabitId?.let { setOf(it) } ?: emptySet(),
            reason = "Manually recovered with Streak Freeze token within 48h window."
        )
        val nextHistory = (existingHistory + record).takeLast(120)
        return Triple(currentTokens - 1, nextProtected, nextHistory)
    }

    fun explainProtectionRecord(
        record: StreakProtectionRecord,
        habitNameById: Map<Long, String> = emptyMap()
    ): String {
        val targetHabits = record.habitIds
            .mapNotNull { habitNameById[it] }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
        val scope = if (targetHabits != null) " ($targetHabits)" else ""
        if (record.reason.isNotBlank()) return "${record.dateIso}$scope · ${record.reason}"
        return when (record.mode) {
            "AUTO" -> "${record.dateIso}$scope · Auto-protected by Streak Freeze token within 48h. Preserves streak continuity without counting as a genuine rank day."
            "CHALLENGE" -> "${record.dateIso}$scope · Recovered via opt-in Streak Recovery Challenge. Preserves streak continuity without counting as a genuine rank day."
            else -> "${record.dateIso}$scope · Manually recovered via Streak Freeze token. Preserves streak continuity without counting as a genuine rank day."
        }
    }
}

data class StreakRecoveryChallengeResolution(
    val challenges: List<StreakRecoveryChallenge>,
    val recoveredProtectedIsos: Set<String>,
    val updatedHistory: List<StreakProtectionRecord>,
    val newlyCompletedChallenge: StreakRecoveryChallenge? = null
)

object StreakRecoveryChallengeEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val PRESET_CHALLENGES: List<Pair<String, Int>> = listOf(
        "Complete 2 consecutive scheduled check-ins" to 2,
        "Finish a 15-minute Focus session + check-in" to 2,
        "Complete 3 mindful reset steps" to 3
    )

    fun encodeChallenges(list: List<StreakRecoveryChallenge>): String =
        json.encodeToString(list.takeLast(80))

    fun decodeChallenges(raw: String): List<StreakRecoveryChallenge> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<StreakRecoveryChallenge>>(raw) }.getOrDefault(emptyList())
    }

    fun createOptInChallenge(
        existing: List<StreakRecoveryChallenge>,
        habitId: Long,
        habitName: String,
        missedDateIso: String,
        customTitle: String,
        targetSteps: Int,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): List<StreakRecoveryChallenge>? {
        val cleanTitle = customTitle.trim()
        if (cleanTitle.isEmpty()) return null
        val alreadyActive = existing.any {
            it.habitId == habitId &&
                it.missedDateIso == missedDateIso &&
                it.status == StreakRecoveryChallenge.STATUS_ACTIVE
        }
        if (alreadyActive) return null

        val newItem = StreakRecoveryChallenge(
            challengeId = "rec_${habitId}_${missedDateIso}_$nowMillis",
            habitId = habitId,
            habitName = habitName,
            missedDateIso = missedDateIso,
            title = cleanTitle.take(120),
            targetSteps = targetSteps.coerceIn(1, 7),
            completedSteps = 0,
            status = StreakRecoveryChallenge.STATUS_ACTIVE,
            createdAtMillis = nowMillis,
            resolvedAtMillis = null
        )
        return (existing + newItem).takeLast(80)
    }

    fun advanceChallengeStep(
        challengeId: String,
        existingChallenges: List<StreakRecoveryChallenge>,
        existingProtectedIsos: Set<String>,
        existingHistory: List<StreakProtectionRecord>,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): StreakRecoveryChallengeResolution? {
        val target = existingChallenges.firstOrNull { it.challengeId == challengeId } ?: return null
        if (target.status != StreakRecoveryChallenge.STATUS_ACTIVE) return null

        val nextSteps = (target.completedSteps + 1).coerceAtMost(target.targetSteps)
        val completedNow = nextSteps >= target.targetSteps
        val updatedChallenge = target.copy(
            completedSteps = nextSteps,
            status = if (completedNow) StreakRecoveryChallenge.STATUS_COMPLETED else StreakRecoveryChallenge.STATUS_ACTIVE,
            resolvedAtMillis = if (completedNow) nowMillis else null
        )
        val nextChallenges = existingChallenges.map {
            if (it.challengeId == challengeId) updatedChallenge else it
        }

        if (!completedNow) {
            return StreakRecoveryChallengeResolution(
                challenges = nextChallenges,
                recoveredProtectedIsos = existingProtectedIsos,
                updatedHistory = existingHistory,
                newlyCompletedChallenge = null
            )
        }

        // Recovery challenges protect continuity ONLY — never silently log missed habit as genuinely completed.
        val nextProtected = existingProtectedIsos + target.missedDateIso
        val record = StreakProtectionRecord(
            dateIso = target.missedDateIso,
            mode = "CHALLENGE",
            appliedAtMillis = nowMillis,
            habitIds = setOf(target.habitId),
            reason = "Recovered via opt-in challenge: ${target.title}"
        )
        val nextHistory = (existingHistory + record).takeLast(120)
        return StreakRecoveryChallengeResolution(
            challenges = nextChallenges,
            recoveredProtectedIsos = nextProtected,
            updatedHistory = nextHistory,
            newlyCompletedChallenge = updatedChallenge
        )
    }

    fun dismissChallenge(
        challengeId: String,
        existingChallenges: List<StreakRecoveryChallenge>,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): List<StreakRecoveryChallenge> = existingChallenges.map {
        if (it.challengeId == challengeId && it.status == StreakRecoveryChallenge.STATUS_ACTIVE) {
            it.copy(
                status = StreakRecoveryChallenge.STATUS_DISMISSED,
                resolvedAtMillis = nowMillis
            )
        } else {
            it
        }
    }

    /**
     * Evaluates active opt-in recovery challenges against genuine completed habit logs strictly
     * AFTER each challenge's missed date (and never before creation).
     * Never writes fake HabitLogEntity entries or inflates genuine rank qualifying days.
     */
    fun reconcileActiveChallenges(
        challenges: List<StreakRecoveryChallenge>,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        existingProtectedIsos: Set<String>,
        existingHistory: List<StreakProtectionRecord>,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): StreakRecoveryChallengeResolution {
        if (challenges.isEmpty()) {
            return StreakRecoveryChallengeResolution(
                challenges = emptyList(),
                recoveredProtectedIsos = existingProtectedIsos,
                updatedHistory = existingHistory,
                newlyCompletedChallenge = null
            )
        }
        val activeHabitIds = habits.asSequence().filter { !it.isArchived }.map { it.id }.toSet()
        val protected = existingProtectedIsos.toMutableSet()
        val history = existingHistory.toMutableList()
        var newlyCompleted: StreakRecoveryChallenge? = null
        val todayIso = today.toString()

        val updated = challenges.map { ch ->
            if (ch.status != StreakRecoveryChallenge.STATUS_ACTIVE) return@map ch
            val genuineFollowUpDates = logs
                .asSequence()
                .filter { log ->
                    log.state == HabitDayState.COMPLETED &&
                        log.habitId in activeHabitIds &&
                        (ch.habitId <= 0L || log.habitId == ch.habitId) &&
                        log.dateIso > ch.missedDateIso &&
                        log.dateIso <= todayIso
                }
                .map { it.dateIso }
                .distinct()
                .count()
            val nextSteps = genuineFollowUpDates.coerceIn(ch.completedSteps, ch.targetSteps)
            val completedNow = nextSteps >= ch.targetSteps
            val next = ch.copy(
                completedSteps = nextSteps,
                status = if (completedNow) StreakRecoveryChallenge.STATUS_COMPLETED else StreakRecoveryChallenge.STATUS_ACTIVE,
                resolvedAtMillis = if (completedNow) (ch.resolvedAtMillis ?: nowMillis) else null
            )
            if (completedNow) {
                protected += ch.missedDateIso
                if (history.none { it.dateIso == ch.missedDateIso && it.mode == "CHALLENGE" }) {
                    history += StreakProtectionRecord(
                        dateIso = ch.missedDateIso,
                        mode = "CHALLENGE",
                        appliedAtMillis = nowMillis,
                        habitIds = if (ch.habitId > 0L) setOf(ch.habitId) else emptySet(),
                        reason = "Recovered via opt-in Streak Recovery Challenge without fake habit completions."
                    )
                }
                if (newlyCompleted == null) newlyCompleted = next
            }
            next
        }

        return StreakRecoveryChallengeResolution(
            challenges = updated,
            recoveredProtectedIsos = protected,
            updatedHistory = history.takeLast(120),
            newlyCompletedChallenge = newlyCompleted
        )
    }
}
