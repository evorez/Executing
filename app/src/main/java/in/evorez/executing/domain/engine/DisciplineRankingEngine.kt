package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.LocalDate

/**
 * Official centralized discipline rank registry.
 * Stable IDs and fixed thresholds shared across domain, persistence, and UI.
 */
enum class DisciplineRank(
    val id: String,
    val tier: Int,
    val romanNumeral: String,
    val title: String,
    val requiredDays: Int,
    val badgeTitle: String,
    val subtitle: String = ""
) {
    UNRANKED(
        id = "unranked",
        tier = 0,
        romanNumeral = "",
        title = "UNRANKED",
        requiredDays = 0,
        badgeTitle = "Unranked",
        subtitle = "0–6 Qualifying Days"
    ),
    INITIATE(
        id = "rank_1_initiate",
        tier = 1,
        romanNumeral = "I",
        title = "INITIATE",
        requiredDays = 7,
        badgeTitle = "Minimal Steel Shield",
        subtitle = "Rank I · 7 Days"
    ),
    DISCIPLINED(
        id = "rank_2_disciplined",
        tier = 2,
        romanNumeral = "II",
        title = "DISCIPLINED",
        requiredDays = 30,
        badgeTitle = "Bronze Insignia",
        subtitle = "Rank II · 30 Days"
    ),
    VANGUARD(
        id = "rank_3_vanguard",
        tier = 3,
        romanNumeral = "III",
        title = "VANGUARD",
        requiredDays = 60,
        badgeTitle = "Silver Crossed Blades",
        subtitle = "Rank III · 60 Days"
    ),
    ELITE(
        id = "rank_4_elite",
        tier = 4,
        romanNumeral = "IV",
        title = "ELITE",
        requiredDays = 90,
        badgeTitle = "Precision Golden Emblem",
        subtitle = "Rank IV · 90 Days"
    ),
    ASCENDANT(
        id = "rank_5_ascendant",
        tier = 5,
        romanNumeral = "V",
        title = "ASCENDANT",
        requiredDays = 120,
        badgeTitle = "Amethyst Crystal & Wings",
        subtitle = "Rank V · 120 Days"
    ),
    SOVEREIGN(
        id = "rank_6_sovereign",
        tier = 6,
        romanNumeral = "VI",
        title = "SOVEREIGN",
        requiredDays = 180,
        badgeTitle = "Sapphire & Platinum Crown",
        subtitle = "Rank VI · 180 Days"
    ),
    IMMORTAL(
        id = "rank_7_immortal",
        tier = 7,
        romanNumeral = "VII",
        title = "IMMORTAL",
        requiredDays = 240,
        badgeTitle = "Titanium & Emerald Crest",
        subtitle = "Rank VII · 240 Days"
    ),
    THE_EXECUTOR(
        id = "rank_8_the_executor",
        tier = 8,
        romanNumeral = "VIII",
        title = "THE EXECUTOR",
        requiredDays = 365,
        badgeTitle = "Obsidian, Platinum & Gold Crest",
        subtitle = "Rank VIII · Max Aura Holder"
    );

    val isMaxRank: Boolean
        get() = this == THE_EXECUTOR

    val hasExclusiveAura: Boolean
        get() = this == THE_EXECUTOR
}

object DisciplineRankRegistry {
    val ALL_RANKS: List<DisciplineRank> = DisciplineRank.entries.sortedBy { it.tier }
    val MILESTONE_RANKS: List<DisciplineRank> = ALL_RANKS.filter { it.tier > 0 }

    private val byId: Map<String, DisciplineRank> = ALL_RANKS.associateBy { it.id }
    private val byTier: Map<Int, DisciplineRank> = ALL_RANKS.associateBy { it.tier }

    fun findById(id: String): DisciplineRank? = byId[id]
    fun findByTier(tier: Int): DisciplineRank? = byTier[tier]

    fun rankForStreakDays(streakDays: Int): DisciplineRank {
        val safeDays = streakDays.coerceAtLeast(0)
        return MILESTONE_RANKS.lastOrNull { safeDays >= it.requiredDays } ?: DisciplineRank.UNRANKED
    }

    fun nextRankAfter(rank: DisciplineRank): DisciplineRank? {
        return MILESTONE_RANKS.firstOrNull { it.tier > rank.tier }
    }
}

data class PersistedRankUnlock(
    val rankId: String,
    val unlockDateIso: String,
    val unlockedAtEpochMs: Long
)

data class UnlockedRankBadge(
    val rank: DisciplineRank,
    val unlockDateIso: String,
    val unlockedAtEpochMs: Long
)

data class RankMilestoneEntry(
    val rank: DisciplineRank,
    val isUnlocked: Boolean,
    val unlockDateIso: String?,
    val requiredDays: Int,
    val daysRemaining: Int,
    val progressFraction: Float
)

data class DisciplineRankingState(
    val highestEarnedRank: DisciplineRank = DisciplineRank.UNRANKED,
    val currentQualifyingStreak: Int = 0,
    val longestGenuineStreak: Int = 0,
    val totalGenuineQualifyingDays: Int = 0,
    val unlockedBadges: List<UnlockedRankBadge> = emptyList(),
    val rankUnlockDateIso: String? = null,
    val nextRank: DisciplineRank? = DisciplineRank.INITIATE,
    val daysRemainingToNextRank: Int = DisciplineRank.INITIATE.requiredDays,
    val progressToNextRank: Float = 0f,
    val milestoneHistory: List<RankMilestoneEntry> = DisciplineRankRegistry.MILESTONE_RANKS.map {
        RankMilestoneEntry(
            rank = it,
            isUnlocked = false,
            unlockDateIso = null,
            requiredDays = it.requiredDays,
            daysRemaining = it.requiredDays,
            progressFraction = 0f
        )
    },
    val newlyUnlockedRanks: List<DisciplineRank> = emptyList()
)

data class DisciplineRankingEvaluation(
    val state: DisciplineRankingState,
    val reconciledRecords: Map<String, String>
)

/**
 * Centralized milestone-based personal discipline ranking engine.
 *
 * Guarantees:
 * - Uses ONLY genuine completed execution days (rescued days, ads, IAP, and premium flags are excluded).
 * - Preserves the highest legitimately earned rank permanently after normal streak breaks.
 * - Re-validates against genuine completion history so invalid/undone data corrections revoke unearned ranks.
 * - Evaluates existing users' historical streak data accurately without fabrication.
 * - Never awards the same milestone twice.
 */
object DisciplineRankingEngine {

    fun encodeUnlockRecords(records: Map<String, PersistedRankUnlock>): Map<String, String> {
        if (records.isEmpty()) return emptyMap()
        return records.entries
            .sortedBy { DisciplineRankRegistry.findById(it.key)?.tier ?: Int.MAX_VALUE }
            .associate { (rankId, record) ->
                rankId to "${record.unlockDateIso}|${record.unlockedAtEpochMs}"
            }
    }

    fun decodeUnlockRecords(raw: Map<String, String>): Map<String, PersistedRankUnlock> {
        if (raw.isEmpty()) return emptyMap()
        val out = linkedMapOf<String, PersistedRankUnlock>()
        raw.forEach { (rankId, encoded) ->
            val rank = DisciplineRankRegistry.findById(rankId)
            if (rank != null && rank.tier > 0) {
                val parts = encoded.split("|")
                val dateIso = parts.getOrNull(0)?.trim().orEmpty()
                val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                val epochMs = parts.getOrNull(1)?.trim()?.toLongOrNull() ?: 0L
                if (parsedDate != null) {
                    out[rank.id] = PersistedRankUnlock(
                        rankId = rank.id,
                        unlockDateIso = parsedDate.toString(),
                        unlockedAtEpochMs = epochMs.coerceAtLeast(0L)
                    )
                }
            }
        }
        return out
    }

    fun evaluate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        persistedRawRecords: Map<String, String> = emptyMap(),
        clock: ExecutingClock = SystemExecutingClock
    ): DisciplineRankingEvaluation = evaluate(
        habits = habits,
        logs = logs,
        tasks = tasks,
        persistedRawRecords = persistedRawRecords,
        today = clock.today(),
        nowMillis = clock.nowMillis()
    )

    fun evaluate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        persistedRawRecords: Map<String, String> = emptyMap(),
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): DisciplineRankingEvaluation {
        // Genuine qualifying streak excludes rescued days strictly.
        val genuineSummary = StreakCalculator.calculateExecutionStreak(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = emptySet(),
            today = today,
            highestObservedDate = null,
            rescuePolicy = DisabledStreakRescuePolicy
        )

        val genuineDates = collectGenuineDates(logs, tasks, today)
        val historicalMilestoneDates = computeHistoricalMilestoneUnlockDates(
            habits = habits,
            logs = logs,
            tasks = tasks,
            genuineDates = genuineDates,
            today = today
        )

        val persistedUnlocks = decodeUnlockRecords(persistedRawRecords)
        val reconciledUnlocks = linkedMapOf<String, PersistedRankUnlock>()
        val newlyUnlockedRanks = mutableListOf<DisciplineRank>()

        for (rank in DisciplineRankRegistry.MILESTONE_RANKS) {
            val verifiedDate = historicalMilestoneDates[rank] ?: continue
            val existing = persistedUnlocks[rank.id]
            val existingDate = existing?.unlockDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

            if (existing != null && existingDate != null && !existingDate.isAfter(today)) {
                val resolvedDate = if (existingDate.isBefore(verifiedDate)) verifiedDate else existingDate
                reconciledUnlocks[rank.id] = existing.copy(unlockDateIso = resolvedDate.toString())
            } else {
                reconciledUnlocks[rank.id] = PersistedRankUnlock(
                    rankId = rank.id,
                    unlockDateIso = verifiedDate.toString(),
                    unlockedAtEpochMs = nowMillis
                )
                newlyUnlockedRanks += rank
            }
        }

        val unlockedBadges = reconciledUnlocks.values
            .mapNotNull { record ->
                val rank = DisciplineRankRegistry.findById(record.rankId) ?: return@mapNotNull null
                UnlockedRankBadge(
                    rank = rank,
                    unlockDateIso = record.unlockDateIso,
                    unlockedAtEpochMs = record.unlockedAtEpochMs
                )
            }
            .sortedBy { it.rank.tier }

        val highestEarnedRank = unlockedBadges.lastOrNull()?.rank ?: DisciplineRank.UNRANKED
        val highestUnlockDateIso = unlockedBadges.lastOrNull()?.unlockDateIso
        val currentStreak = genuineSummary.currentUninterruptedStreak
        val nextRank = DisciplineRankRegistry.nextRankAfter(highestEarnedRank)

        val daysRemainingToNext = if (nextRank == null) {
            0
        } else {
            (nextRank.requiredDays - currentStreak).coerceAtLeast(0)
        }

        val progressToNext = if (nextRank == null) {
            1f
        } else {
            computeProgressFraction(
                currentStreak = currentStreak,
                currentRank = highestEarnedRank,
                targetRank = nextRank
            )
        }

        val milestoneHistory = DisciplineRankRegistry.MILESTONE_RANKS.map { rank ->
            val unlock = reconciledUnlocks[rank.id]
            val isUnlocked = unlock != null
            val remaining = if (isUnlocked) 0 else (rank.requiredDays - currentStreak).coerceAtLeast(0)
            val progress = if (isUnlocked) {
                1f
            } else {
                (currentStreak.toFloat() / rank.requiredDays.toFloat()).coerceIn(0f, 1f)
            }
            RankMilestoneEntry(
                rank = rank,
                isUnlocked = isUnlocked,
                unlockDateIso = unlock?.unlockDateIso,
                requiredDays = rank.requiredDays,
                daysRemaining = remaining,
                progressFraction = progress
            )
        }

        val state = DisciplineRankingState(
            highestEarnedRank = highestEarnedRank,
            currentQualifyingStreak = currentStreak,
            longestGenuineStreak = genuineSummary.longestExecutionStreak,
            totalGenuineQualifyingDays = genuineSummary.totalQualifyingDays,
            unlockedBadges = unlockedBadges,
            rankUnlockDateIso = highestUnlockDateIso,
            nextRank = nextRank,
            daysRemainingToNextRank = daysRemainingToNext,
            progressToNextRank = progressToNext,
            milestoneHistory = milestoneHistory,
            newlyUnlockedRanks = newlyUnlockedRanks
        )

        return DisciplineRankingEvaluation(
            state = state,
            reconciledRecords = encodeUnlockRecords(reconciledUnlocks)
        )
    }

    private fun computeProgressFraction(
        currentStreak: Int,
        currentRank: DisciplineRank,
        targetRank: DisciplineRank
    ): Float {
        if (currentStreak >= targetRank.requiredDays) return 1f
        if (currentStreak <= 0) return 0f
        val baseline = if (currentRank.tier > 0 && currentStreak >= currentRank.requiredDays) {
            currentRank.requiredDays
        } else {
            0
        }
        val span = (targetRank.requiredDays - baseline).coerceAtLeast(1)
        return ((currentStreak - baseline).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    private fun collectGenuineDates(
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        today: LocalDate
    ): Set<LocalDate> {
        val dates = linkedSetOf<LocalDate>()
        logs.forEach { log ->
            if (log.state == HabitDayState.COMPLETED) {
                parseValidPastOrToday(log.dateIso, today)?.let { dates.add(it) }
            }
        }
        tasks.forEach { task ->
            if (task.isCompleted) {
                parseValidPastOrToday(task.dateIso, today)?.let { dates.add(it) }
            }
        }
        return dates
    }

    private fun computeHistoricalMilestoneUnlockDates(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        genuineDates: Set<LocalDate>,
        today: LocalDate
    ): Map<DisciplineRank, LocalDate> {
        if (genuineDates.isEmpty()) return emptyMap()

        val logsByHabitAndDate = logs.associateBy { it.habitId to it.dateIso }
        val tasksByDate = tasks.groupBy { it.dateIso }
        val bridgeEligibleHabits = habits.filter { !it.isArchived && it.scheduleType != ScheduleType.ONCE }
        val habitStartDates = bridgeEligibleHabits.associate {
            it.id to (parseDateOrNull(it.startDateIso) ?: today)
        }
        val habitEndDates = bridgeEligibleHabits.associate {
            it.id to it.endDateIso?.let(::parseDateOrNull)
        }

        fun isRestOrSkipBridgeDay(date: LocalDate): Boolean {
            if (date in genuineDates) return false
            val iso = date.toString()
            val dayTasks = tasksByDate[iso].orEmpty()
            if (dayTasks.any { !it.isCompleted }) return false

            var activeCount = 0
            for (habit in bridgeEligibleHabits) {
                val start = habitStartDates[habit.id] ?: continue
                if (date.isBefore(start)) continue
                val end = habitEndDates[habit.id]
                if (end != null && date.isAfter(end)) continue
                activeCount++
                val state = HabitScheduleEngine.resolveDayState(
                    habit = habit,
                    date = date,
                    log = logsByHabitAndDate[habit.id to iso],
                    today = today
                )
                if (state != HabitDayState.INTENTIONALLY_SKIPPED && state != HabitDayState.NOT_SCHEDULED) {
                    return false
                }
            }
            return activeCount > 0
        }

        val unlockDates = linkedMapOf<DisciplineRank, LocalDate>()
        val earliest = genuineDates.min()
        var runningStreak = 0
        var cursor = earliest

        while (!cursor.isAfter(today)) {
            when {
                cursor in genuineDates -> {
                    runningStreak++
                    for (rank in DisciplineRankRegistry.MILESTONE_RANKS) {
                        if (runningStreak >= rank.requiredDays && rank !in unlockDates) {
                            unlockDates[rank] = cursor
                        }
                    }
                }
                isRestOrSkipBridgeDay(cursor) -> {
                    // Scheduled rest days & intentional skips preserve genuine streak without incrementing.
                }
                cursor == today -> {
                    // Pending today does not alter completed historical streaks.
                }
                else -> {
                    runningStreak = 0
                }
            }
            cursor = cursor.plusDays(1)
        }

        return unlockDates
    }

    private fun parseDateOrNull(dateIso: String): LocalDate? =
        runCatching { LocalDate.parse(dateIso) }.getOrNull()

    private fun parseValidPastOrToday(dateIso: String, today: LocalDate): LocalDate? {
        val parsed = parseDateOrNull(dateIso) ?: return null
        return if (parsed.isAfter(today)) null else parsed
    }
}
