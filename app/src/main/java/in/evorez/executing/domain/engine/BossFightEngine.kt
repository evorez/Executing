package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

data class BossDefinition(
    val id: String,
    val name: String,
    val title: String,
    val description: String,
    val artVariant: Int // 0..11 geometric vector glyph
)

object BossCatalog {
    val ALL_BOSSES: List<BossDefinition> = listOf(
        BossDefinition("procrastinator", "The Procrastinator", "Keeper of Tomorrow", "Stalls momentum by turning small starts into endless delays.", 0),
        BossDefinition("lord_of_distractions", "Lord of Distractions", "Shatterer of Focus", "Splits deep attention into shallow restless checks.", 1),
        BossDefinition("endless_scroll", "The Endless Scroll", "Weaver of Loops", "Pulls quiet hours into bottomless feeds.", 2),
        BossDefinition("chaos_warden", "Chaos Warden", "Master of Drift", "Feeds on unscheduled mornings and scattered priorities.", 3),
        BossDefinition("comfort_king", "The Comfort King", "Sovereign of Ease", "Convinces you that staying comfortable beats growing.", 4),
        BossDefinition("midnight_phantom", "Midnight Phantom", "Thief of Rest", "Trades tomorrow's clarity for late-night noise.", 5),
        BossDefinition("doubtkeeper", "The Doubtkeeper", "Watcher of Hesitation", "Magnifies uncertainty right before action begins.", 6),
        BossDefinition("broken_rhythm", "Broken Rhythm", "Breaker of Chains", "Fights hardest on days when energy feels uneven.", 7),
        BossDefinition("time_devourer", "The Time Devourer", "Consumer of Gaps", "Swallows unguarded hours between tasks.", 8),
        BossDefinition("excuse_architect", "The Excuse Architect", "Builder of Alibis", "Crafts convincing reasons to skip just once.", 9),
        BossDefinition("shadow_tomorrow", "Shadow of Tomorrow", "Phantom of Monday", "Promises real discipline will start next week.", 10),
        BossDefinition("final_resistance", "The Final Resistance", "Guardian of Breakthrough", "Stands between steady effort and lasting identity.", 11)
    )

    fun byId(id: String): BossDefinition = ALL_BOSSES.firstOrNull { it.id == id } ?: ALL_BOSSES.first()

    fun bossForWeekStart(weekStart: LocalDate): BossDefinition {
        val weekBucket = abs(weekStart.toEpochDay() / 7L).toInt()
        return ALL_BOSSES[weekBucket % ALL_BOSSES.size]
    }
}

@Serializable
data class BossDailyLogEntry(
    val dateIso: String,
    val damage: Int,
    val completions: Int
)

@Serializable
data class BossWeeklyState(
    val weekStartIso: String,
    val weekEndIso: String,
    val bossId: String,
    val difficulty: String = BossDifficulty.STANDARD.name,
    val maxHp: Int = 100,
    val damageByKey: Map<String, Int> = emptyMap(), // "habitId|dateIso" -> damage
    val rewardGranted: Boolean = false
) {
    val totalDamage: Int get() = damageByKey.values.sum().coerceAtLeast(0)
    val remainingHp: Int get() = (maxHp - totalDamage).coerceAtLeast(0)
    val isDefeated: Boolean get() = maxHp > 0 && remainingHp == 0
    val hpProgress: Float get() = if (maxHp <= 0) 0f else (remainingHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)

    fun dailyBreakdown(): List<BossDailyLogEntry> {
        val byDate = linkedMapOf<String, MutableList<Int>>()
        damageByKey.forEach { (k, dmg) ->
            val dateIso = k.substringAfter('|', "")
            if (dateIso.isNotBlank() && dmg > 0) {
                byDate.getOrPut(dateIso) { mutableListOf() }.add(dmg)
            }
        }
        return byDate.entries
            .sortedByDescending { it.key }
            .map { (d, list) -> BossDailyLogEntry(dateIso = d, damage = list.sum(), completions = list.size) }
    }
}

@Serializable
data class BossCollectionRecord(
    val weekStartIso: String,
    val bossId: String,
    val difficulty: String,
    val maxHp: Int,
    val damageDealt: Int,
    val defeated: Boolean,
    val recordedAtMillis: Long
)

data class BossReconcileResult(
    val currentState: BossWeeklyState,
    val collection: List<BossCollectionRecord>,
    val personalBestDamage: Int,
    val defeatedCount: Int,
    val newlyDefeatedWeekStartIso: String? = null
)

/**
 * Pure offline Weekly Boss Fight engine:
 * - Opportunity-scaled HP so 1-habit users & rest-day schedules remain fair.
 * - Deterministic damage map per (habitId, dateIso) prevents toggle/Undo farming.
 * - Zero healing or penalty on missed habits.
 */
object BossFightEngine {
    const val DAMAGE_PER_HABIT_COMPLETION = 20
    const val BOSS_VICTORY_XP_BONUS = 40

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeState(state: BossWeeklyState?): String =
        if (state == null) "" else json.encodeToString(state)

    fun decodeState(raw: String): BossWeeklyState? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<BossWeeklyState>(raw) }.getOrNull()
    }

    fun encodeCollection(items: List<BossCollectionRecord>): String =
        json.encodeToString(items.takeLast(120))

    fun decodeCollection(raw: String): List<BossCollectionRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<BossCollectionRecord>>(raw) }.getOrDefault(emptyList())
    }

    fun weekBoundsFor(date: LocalDate, firstDayOfWeek: DayOfWeek): Pair<LocalDate, LocalDate> {
        val start = date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        return start to start.plusDays(6)
    }

    fun computeScheduledOpportunities(
        habits: List<HabitEntity>,
        weekStart: LocalDate,
        weekEnd: LocalDate
    ): Int {
        val activeHabits = habits.filter { !it.isArchived && it.scheduleType != ScheduleType.ONCE }
        var total = 0
        var cursor = weekStart
        while (!cursor.isAfter(weekEnd)) {
            activeHabits.forEach { h ->
                if (HabitScheduleEngine.isScheduledOn(h, cursor)) {
                    total++
                }
            }
            cursor = cursor.plusDays(1)
        }
        // Fallback for ONCE-only users or newly added habits
        if (total == 0) {
            total = habits.count { !it.isArchived }.coerceAtLeast(1)
        }
        return total.coerceAtLeast(1)
    }

    fun calculateScaledMaxHp(
        scheduledOpportunities: Int,
        difficulty: BossDifficulty
    ): Int {
        val baseFraction = when (difficulty) {
            BossDifficulty.CASUAL -> 0.70f
            BossDifficulty.STANDARD -> 0.85f
            BossDifficulty.HEROIC -> 1.00f
        }
        val raw = (scheduledOpportunities.coerceAtLeast(1) * DAMAGE_PER_HABIT_COMPLETION * baseFraction).roundToInt()
        val roundedStep = ((raw + 19) / 20) * 20
        return roundedStep.coerceAtLeast(DAMAGE_PER_HABIT_COMPLETION)
    }

    fun reconcileWeek(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        existingState: BossWeeklyState?,
        existingCollection: List<BossCollectionRecord>,
        difficulty: BossDifficulty,
        firstDayOfWeek: DayOfWeek,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): BossReconcileResult {
        val (weekStart, weekEnd) = weekBoundsFor(today, firstDayOfWeek)
        val weekStartIso = weekStart.toString()
        val weekEndIso = weekEnd.toString()
        val collection = existingCollection.toMutableList()

        // Archive previous week if rolled over (never duplicate same weekStartIso)
        if (existingState != null && existingState.weekStartIso != weekStartIso) {
            if (collection.none { it.weekStartIso == existingState.weekStartIso }) {
                collection += BossCollectionRecord(
                    weekStartIso = existingState.weekStartIso,
                    bossId = existingState.bossId,
                    difficulty = existingState.difficulty,
                    maxHp = existingState.maxHp,
                    damageDealt = existingState.totalDamage,
                    defeated = existingState.isDefeated,
                    recordedAtMillis = nowMillis
                )
            }
        }

        val opportunities = computeScheduledOpportunities(habits, weekStart, weekEnd)
        val targetMaxHp = calculateScaledMaxHp(opportunities, difficulty)
        val activeBoss = BossCatalog.bossForWeekStart(weekStart)

        // Rebuild authoritative damage entries strictly from genuine COMPLETED logs in [weekStartIso..weekEndIso]
        val activeHabitIds = habits.asSequence().filter { !it.isArchived }.map { it.id }.toSet()
        val authoritativeDamage = linkedMapOf<String, Int>()
        logs.forEach { log ->
            if (log.state == HabitDayState.COMPLETED &&
                log.habitId in activeHabitIds &&
                log.dateIso >= weekStartIso &&
                log.dateIso <= weekEndIso
            ) {
                authoritativeDamage["${log.habitId}|${log.dateIso}"] = DAMAGE_PER_HABIT_COMPLETION
            }
        }

        val sameWeek = existingState?.takeIf { it.weekStartIso == weekStartIso }
        val wasDefeatedBefore = sameWeek?.isDefeated == true
        val updatedState = BossWeeklyState(
            weekStartIso = weekStartIso,
            weekEndIso = weekEndIso,
            bossId = sameWeek?.bossId ?: activeBoss.id,
            difficulty = difficulty.name,
            maxHp = targetMaxHp,
            damageByKey = authoritativeDamage,
            rewardGranted = sameWeek?.rewardGranted == true
        )

        val newlyDefeated = if (!wasDefeatedBefore && updatedState.isDefeated && !updatedState.rewardGranted) {
            if (collection.none { it.weekStartIso == weekStartIso }) {
                collection += BossCollectionRecord(
                    weekStartIso = weekStartIso,
                    bossId = updatedState.bossId,
                    difficulty = updatedState.difficulty,
                    maxHp = updatedState.maxHp,
                    damageDealt = updatedState.totalDamage,
                    defeated = true,
                    recordedAtMillis = nowMillis
                )
            }
            weekStartIso
        } else {
            null
        }

        val finalState = if (newlyDefeated != null) {
            updatedState.copy(rewardGranted = true)
        } else {
            updatedState
        }

        val personalBest = maxOf(
            finalState.totalDamage,
            collection.maxOfOrNull { it.damageDealt } ?: 0
        )
        val defeatedCount = collection.count { it.defeated }

        return BossReconcileResult(
            currentState = finalState,
            collection = collection.takeLast(120),
            personalBestDamage = personalBest,
            defeatedCount = defeatedCount,
            newlyDefeatedWeekStartIso = newlyDefeated
        )
    }
}
