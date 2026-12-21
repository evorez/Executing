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
    val mode: String, // "AUTO" or "MANUAL"
    val appliedAtMillis: Long,
    val habitIds: Set<Long> = emptySet()
)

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
            habitIds = resolvedHabitId?.let { setOf(it) } ?: emptySet()
        )
        val nextHistory = (existingHistory + record).takeLast(120)
        return Triple(currentTokens - 1, nextProtected, nextHistory)
    }
}
