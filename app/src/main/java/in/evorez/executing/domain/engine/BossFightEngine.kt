package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BossEnvironment(
    val id: String,
    val label: String,
    val subtitle: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val accentHex: Long,
    val silhouetteHex: Long
) {
    EMBER_MOUNTAINS(
        id = "ember_mountains",
        label = "Ember Mountains",
        subtitle = "Volcanic ridges & rising embers",
        skyTopHex = 0xFF1F090A,
        skyBottomHex = 0xFF45120D,
        accentHex = 0xFFF97316,
        silhouetteHex = 0xFF140707
    ),
    FROZEN_VALLEY(
        id = "frozen_valley",
        label = "Frozen Valley",
        subtitle = "Glacial spires & aurora frost",
        skyTopHex = 0xFF071A2B,
        skyBottomHex = 0xFF0F3554,
        accentHex = 0xFF38BDF8,
        silhouetteHex = 0xFF061320
    ),
    MIDNIGHT_FOREST(
        id = "midnight_forest",
        label = "Midnight Forest",
        subtitle = "Pine canopy & firefly mist",
        skyTopHex = 0xFF061812,
        skyBottomHex = 0xFF0D3326,
        accentHex = 0xFF34D399,
        silhouetteHex = 0xFF04100C
    ),
    ANCIENT_RUINS(
        id = "ancient_ruins",
        label = "Ancient Ruins",
        subtitle = "Sandstone arches & twilight dust",
        skyTopHex = 0xFF1C140A,
        skyBottomHex = 0xFF3D2A13,
        accentHex = 0xFFF59E0B,
        silhouetteHex = 0xFF140E06
    ),
    COSMIC_ABYSS(
        id = "cosmic_abyss",
        label = "Cosmic Abyss",
        subtitle = "Deep-space nebula & starlight",
        skyTopHex = 0xFF0B071E,
        skyBottomHex = 0xFF21134A,
        accentHex = 0xFFA855F7,
        silhouetteHex = 0xFF070414
    ),
    GOLDEN_SANCTUARY(
        id = "golden_sanctuary",
        label = "Golden Sanctuary",
        subtitle = "Sunlit temple & gilded pillars",
        skyTopHex = 0xFF1B1204,
        skyBottomHex = 0xFF422C08,
        accentHex = 0xFFFBBF24,
        silhouetteHex = 0xFF130C03
    );

    companion object {
        const val AUTO_ID = "AUTO"
        fun byId(id: String?): BossEnvironment? = entries.firstOrNull { it.id == id }
    }
}

enum class CriticalHitTrigger(val label: String) {
    TOP_THREE_SWEEP("Top-3 Priority Sweep"),
    STREAK_MOMENTUM("7+ Day Streak Momentum"),
    DEEP_FOCUS_SURGE("Deep Focus Surge (45m+)"),
    LINKED_SYNERGY("Habit + Focus Synergy")
}

data class BossTrophyDefinition(
    val trophyId: String,
    val title: String,
    val subtitle: String,
    val bossId: String? = null,
    val artVariant: Int = 0,
    val accentHex: Long = 0xFFFBBF24
)

object BossTrophyCatalog {
    val ALL_TROPHIES: List<BossTrophyDefinition> by lazy {
        val milestoneTrophies = listOf(
            BossTrophyDefinition(
                trophyId = "trophy_milestone_first_victory",
                title = "First Vanguard Seal",
                subtitle = "Defeat your first Weekly Boss",
                artVariant = 0,
                accentHex = 0xFF38BDF8
            ),
            BossTrophyDefinition(
                trophyId = "trophy_milestone_focus_slayer",
                title = "Deep Focus Lance",
                subtitle = "Land 3+ genuine Focus attacks in a defeated week",
                artVariant = 1,
                accentHex = 0xFFA855F7
            ),
            BossTrophyDefinition(
                trophyId = "trophy_milestone_heroic_triumph",
                title = "Heroic Obsidian Crest",
                subtitle = "Defeat a Weekly Boss on Heroic difficulty",
                artVariant = 4,
                accentHex = 0xFFEF4444
            )
        )
        val bossTrophies = BossCatalog.ALL_BOSSES.map { boss ->
            BossTrophyDefinition(
                trophyId = "trophy_boss_${boss.id}",
                title = "${boss.name} Trophy",
                subtitle = "Victory trophy for defeating ${boss.name}",
                bossId = boss.id,
                artVariant = boss.artVariant,
                accentHex = BossCatalog.environmentForBoss(boss).accentHex
            )
        }
        milestoneTrophies + bossTrophies
    }

    fun unlockedTrophyIds(collection: List<BossCollectionRecord>): Set<String> {
        val defeated = collection.filter { it.defeated }
        if (defeated.isEmpty()) return emptySet()
        val ids = linkedSetOf("trophy_milestone_first_victory")
        if (defeated.any { it.focusAttacksCount >= 3 }) {
            ids += "trophy_milestone_focus_slayer"
        }
        if (defeated.any { it.difficulty == BossDifficulty.HEROIC.name }) {
            ids += "trophy_milestone_heroic_triumph"
        }
        defeated.forEach { rec ->
            ids += "trophy_boss_${rec.bossId}"
        }
        return ids
    }
}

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

    fun environmentForBoss(boss: BossDefinition): BossEnvironment {
        val envs = BossEnvironment.entries
        return envs[boss.artVariant.mod(envs.size)]
    }

    fun resolveEnvironment(bossId: String, selectedEnvId: String): BossEnvironment {
        if (selectedEnvId.isNotBlank() && selectedEnvId != BossEnvironment.AUTO_ID) {
            BossEnvironment.byId(selectedEnvId)?.let { return it }
        }
        return environmentForBoss(byId(bossId))
    }
}

@Serializable
data class BossDailyLogEntry(
    val dateIso: String,
    val damage: Int,
    val completions: Int,
    val focusAttacks: Int = 0,
    val criticalHits: Int = 0
)

@Serializable
data class BossWeeklyState(
    val weekStartIso: String,
    val weekEndIso: String,
    val bossId: String,
    val difficulty: String = BossDifficulty.STANDARD.name,
    val maxHp: Int = 100,
    val damageByKey: Map<String, Int> = emptyMap(), // "habitId|dateIso" -> base habit damage
    val focusDamageByKey: Map<String, Int> = emptyMap(), // "focus|startedAt|dateIso" -> focus damage
    val critDamageByKey: Map<String, Int> = emptyMap(), // "crit|sourceKey" -> crit bonus damage
    val critReasonsByKey: Map<String, String> = emptyMap(), // "crit|sourceKey" -> trigger label
    val focusMinutesTotal: Int = 0,
    val activatedMidweek: Boolean = false,
    val defeatedDateIso: String? = null,
    val rewardGranted: Boolean = false
) {
    val habitDamageTotal: Int get() = damageByKey.values.sum().coerceAtLeast(0)
    val focusDamageTotal: Int get() = focusDamageByKey.values.sum().coerceAtLeast(0)
    val critDamageTotal: Int get() = critDamageByKey.values.sum().coerceAtLeast(0)
    val totalDamage: Int get() = (habitDamageTotal + focusDamageTotal + critDamageTotal).coerceAtLeast(0)
    val remainingHp: Int get() = (maxHp - totalDamage).coerceAtLeast(0)
    val isDefeated: Boolean get() = maxHp > 0 && remainingHp == 0
    val hpProgress: Float get() = if (maxHp <= 0) 0f else (remainingHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)
    val focusAttacksCount: Int get() = focusDamageByKey.count { it.value > 0 }
    val criticalHitsCount: Int get() = critDamageByKey.count { it.value > 0 }

    fun dailyBreakdown(): List<BossDailyLogEntry> {
        val dmgByDate = linkedMapOf<String, Int>()
        val compByDate = linkedMapOf<String, Int>()
        val focusByDate = linkedMapOf<String, Int>()
        val critByDate = linkedMapOf<String, Int>()

        damageByKey.forEach { (k, dmg) ->
            val dateIso = k.substringAfter('|', "")
            if (dateIso.isNotBlank() && dmg > 0) {
                dmgByDate[dateIso] = (dmgByDate[dateIso] ?: 0) + dmg
                compByDate[dateIso] = (compByDate[dateIso] ?: 0) + 1
            }
        }
        focusDamageByKey.forEach { (k, dmg) ->
            val dateIso = k.substringAfterLast('|', "")
            if (dateIso.isNotBlank() && dmg > 0) {
                dmgByDate[dateIso] = (dmgByDate[dateIso] ?: 0) + dmg
                focusByDate[dateIso] = (focusByDate[dateIso] ?: 0) + 1
            }
        }
        critDamageByKey.forEach { (k, dmg) ->
            val dateIso = k.substringAfterLast('|', "")
            if (dateIso.isNotBlank() && dmg > 0) {
                dmgByDate[dateIso] = (dmgByDate[dateIso] ?: 0) + dmg
                critByDate[dateIso] = (critByDate[dateIso] ?: 0) + 1
            }
        }
        return dmgByDate.entries
            .sortedByDescending { it.key }
            .map { (d, sum) ->
                BossDailyLogEntry(
                    dateIso = d,
                    damage = sum,
                    completions = compByDate[d] ?: 0,
                    focusAttacks = focusByDate[d] ?: 0,
                    criticalHits = critByDate[d] ?: 0
                )
            }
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
    val recordedAtMillis: Long,
    val weekEndIso: String = "",
    val habitCompletionsCount: Int = 0,
    val focusAttacksCount: Int = 0,
    val focusMinutesTotal: Int = 0,
    val criticalHitsCount: Int = 0,
    val daysTaken: Int = 0,
    val activatedMidweek: Boolean = false
)

data class BossReconcileResult(
    val currentState: BossWeeklyState,
    val collection: List<BossCollectionRecord>,
    val personalBestDamage: Int,
    val defeatedCount: Int,
    val newlyDefeatedWeekStartIso: String? = null,
    val unlockedTrophyIds: Set<String> = emptySet(),
    val latestCriticalTrigger: CriticalHitTrigger? = null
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
    const val MIN_FOCUS_SECONDS_FOR_ATTACK = 600 // 10 minutes minimum genuine WORK focus
    const val DAILY_FOCUS_DAMAGE_CAP = 40
    const val LINKED_HABIT_SYNERGY_CAP = 15
    const val DEFAULT_CRIT_MULTIPLIER = 1.5f
    const val DEFAULT_DAILY_CRIT_CAP = 2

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

    fun computeFocusAttackDamage(elapsedSeconds: Int): Int {
        if (elapsedSeconds < MIN_FOCUS_SECONDS_FOR_ATTACK) return 0
        val minutes = elapsedSeconds / 60
        return when {
            minutes >= 90 -> 40
            minutes >= 45 -> 30
            minutes >= 25 -> 20
            else -> 10
        }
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

    private fun toCollectionRecord(
        state: BossWeeklyState,
        defeated: Boolean,
        nowMillis: Long
    ): BossCollectionRecord {
        val allDates = buildSet {
            state.damageByKey.keys.forEach { k ->
                k.substringAfter('|', "").takeIf { it.isNotBlank() }?.let { add(it) }
            }
            state.focusDamageByKey.keys.forEach { k ->
                k.substringAfterLast('|', "").takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
        val start = runCatching { LocalDate.parse(state.weekStartIso) }.getOrNull()
        val endOrDefeat = state.defeatedDateIso
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: allDates.maxOrNull()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val daysTaken = if (start != null && endOrDefeat != null && !endOrDefeat.isBefore(start)) {
            (ChronoUnit.DAYS.between(start, endOrDefeat).toInt() + 1).coerceIn(1, 7)
        } else {
            allDates.size
        }
        return BossCollectionRecord(
            weekStartIso = state.weekStartIso,
            bossId = state.bossId,
            difficulty = state.difficulty,
            maxHp = state.maxHp,
            damageDealt = state.totalDamage,
            defeated = defeated,
            recordedAtMillis = nowMillis,
            weekEndIso = state.weekEndIso,
            habitCompletionsCount = state.damageByKey.size,
            focusAttacksCount = state.focusAttacksCount,
            focusMinutesTotal = state.focusMinutesTotal,
            criticalHitsCount = state.criticalHitsCount,
            daysTaken = daysTaken,
            activatedMidweek = state.activatedMidweek
        )
    }

    fun reconcileWeek(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        existingState: BossWeeklyState?,
        existingCollection: List<BossCollectionRecord>,
        difficulty: BossDifficulty,
        firstDayOfWeek: DayOfWeek,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        focusSessions: List<FocusSessionEntity> = emptyList(),
        currentGenuineStreakDays: Int = 0,
        criticalHitsEnabled: Boolean = true,
        critMultiplier: Float = DEFAULT_CRIT_MULTIPLIER,
        dailyCritCap: Int = DEFAULT_DAILY_CRIT_CAP
    ): BossReconcileResult {
        val (weekStart, weekEnd) = weekBoundsFor(today, firstDayOfWeek)
        val weekStartIso = weekStart.toString()
        val weekEndIso = weekEnd.toString()
        val collection = existingCollection.toMutableList()

        // Archive previous week if rolled over (never duplicate same weekStartIso, never fabricate missed gap weeks)
        if (existingState != null && existingState.weekStartIso != weekStartIso) {
            if (collection.none { it.weekStartIso == existingState.weekStartIso }) {
                collection += toCollectionRecord(existingState, existingState.isDefeated, nowMillis)
            }
        }

        val opportunities = computeScheduledOpportunities(habits, weekStart, weekEnd)
        val targetMaxHp = calculateScaledMaxHp(opportunities, difficulty)
        val activeBoss = BossCatalog.bossForWeekStart(weekStart)

        // Rebuild authoritative habit damage strictly from genuine COMPLETED logs in [weekStartIso..weekEndIso]
        val activeHabitsById = habits.asSequence().filter { !it.isArchived }.associateBy { it.id }
        val completedHabitLogsInWeek = logs
            .filter { log ->
                log.state == HabitDayState.COMPLETED &&
                    log.habitId in activeHabitsById &&
                    log.dateIso >= weekStartIso &&
                    log.dateIso <= weekEndIso
            }
            .sortedWith(compareBy<HabitLogEntity> { it.dateIso }.thenBy { it.updatedAtMillis }.thenBy { it.habitId })

        val authoritativeDamage = linkedMapOf<String, Int>()
        completedHabitLogsInWeek.forEach { log ->
            authoritativeDamage["${log.habitId}|${log.dateIso}"] = DAMAGE_PER_HABIT_COMPLETION
        }

        // Rebuild authoritative Focus attacks:
        // - Genuine completed WORK sessions only (breaks & incomplete/paused-zero excluded)
        // - Minimum duration >= 10 min (600s)
        // - Stable key focus|<startedAtMillis>|<dateIso> prevents duplicate credit
        // - Linked-habit combined policy & daily Focus damage cap (40/day)
        val focusDamageByKey = linkedMapOf<String, Int>()
        val focusDamageOnDate = linkedMapOf<String, Int>()
        var focusMinutesTotal = 0

        val eligibleFocus = focusSessions
            .filter { session ->
                session.completed &&
                    session.phase == FocusSessionPhase.WORK &&
                    session.elapsedSeconds >= MIN_FOCUS_SECONDS_FOR_ATTACK &&
                    session.dateIso >= weekStartIso &&
                    session.dateIso <= weekEndIso
            }
            .sortedWith(compareBy<FocusSessionEntity> { it.dateIso }.thenBy { it.startedAtMillis }.thenBy { it.id })

        eligibleFocus.forEach { session ->
            val sessionKey = "focus|${session.startedAtMillis}|${session.dateIso}"
            if (sessionKey in focusDamageByKey) return@forEach
            val baseFocusDmg = computeFocusAttackDamage(session.elapsedSeconds)
            if (baseFocusDmg <= 0) return@forEach

            val linkedAlreadyHit = session.linkedHabitId != null &&
                "${session.linkedHabitId}|${session.dateIso}" in authoritativeDamage
            val policyCappedDmg = if (linkedAlreadyHit) {
                minOf(baseFocusDmg, LINKED_HABIT_SYNERGY_CAP)
            } else {
                baseFocusDmg
            }
            val usedOnDate = focusDamageOnDate[session.dateIso] ?: 0
            val remainingDailyCap = (DAILY_FOCUS_DAMAGE_CAP - usedOnDate).coerceAtLeast(0)
            val finalFocusDmg = minOf(policyCappedDmg, remainingDailyCap)
            if (finalFocusDmg > 0) {
                focusDamageByKey[sessionKey] = finalFocusDmg
                focusDamageOnDate[session.dateIso] = usedOnDate + finalFocusDmg
                focusMinutesTotal += (session.elapsedSeconds / 60).coerceAtLeast(1)
            }
        }

        // Deterministic Skill-Based Critical Hits (zero RNG / zero rank inflation / revocable on Undo)
        val critDamageByKey = linkedMapOf<String, Int>()
        val critReasonsByKey = linkedMapOf<String, String>()
        var latestCritTrigger: CriticalHitTrigger? = null
        if (criticalHitsEnabled) {
            val safeMultiplier = critMultiplier.coerceIn(1.1f, 2.5f)
            val safeDailyCritCap = dailyCritCap.coerceIn(0, 5)
            val critsUsedByDate = linkedMapOf<String, Int>()
            val topThreeHabitIds = activeHabitsById.values.filter { it.isTopThree }.map { it.id }.toSet()

            // Check per-date Top-3 Priority Sweep completion
            val completedByDate = completedHabitLogsInWeek.groupBy { it.dateIso }
                .mapValues { (_, list) -> list.map { it.habitId }.toSet() }

            completedHabitLogsInWeek.forEach { log ->
                val dateIso = log.dateIso
                val used = critsUsedByDate[dateIso] ?: 0
                if (used >= safeDailyCritCap) return@forEach
                val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                val scheduledTop3OnDate = if (parsedDate != null) {
                    topThreeHabitIds.filter { hid ->
                        activeHabitsById[hid]?.let { HabitScheduleEngine.isScheduledOn(it, parsedDate) } == true
                    }.toSet()
                } else emptySet()
                val completedOnDate = completedByDate[dateIso].orEmpty()
                val trigger = when {
                    scheduledTop3OnDate.isNotEmpty() &&
                        log.habitId in scheduledTop3OnDate &&
                        scheduledTop3OnDate.all { it in completedOnDate } -> CriticalHitTrigger.TOP_THREE_SWEEP
                    currentGenuineStreakDays >= 7 -> CriticalHitTrigger.STREAK_MOMENTUM
                    else -> null
                }
                if (trigger != null) {
                    val bonus = ((DAMAGE_PER_HABIT_COMPLETION * (safeMultiplier - 1f)).roundToInt()).coerceAtLeast(5)
                    val critKey = "crit|${log.habitId}|$dateIso"
                    critDamageByKey[critKey] = bonus
                    critReasonsByKey[critKey] = trigger.label
                    critsUsedByDate[dateIso] = used + 1
                    latestCritTrigger = trigger
                }
            }

            eligibleFocus.forEach { session ->
                val sessionKey = "focus|${session.startedAtMillis}|${session.dateIso}"
                if (sessionKey !in focusDamageByKey) return@forEach
                val dateIso = session.dateIso
                val used = critsUsedByDate[dateIso] ?: 0
                if (used >= safeDailyCritCap) return@forEach
                val linkedAlreadyHit = session.linkedHabitId != null &&
                    "${session.linkedHabitId}|$dateIso" in authoritativeDamage
                val trigger = when {
                    session.elapsedSeconds >= 45 * 60 -> CriticalHitTrigger.DEEP_FOCUS_SURGE
                    linkedAlreadyHit -> CriticalHitTrigger.LINKED_SYNERGY
                    else -> null
                }
                if (trigger != null) {
                    val baseDmg = focusDamageByKey[sessionKey] ?: 0
                    val bonus = ((baseDmg * (safeMultiplier - 1f)).roundToInt()).coerceAtLeast(5)
                    val critKey = "crit|${session.startedAtMillis}|$dateIso"
                    critDamageByKey[critKey] = bonus
                    critReasonsByKey[critKey] = trigger.label
                    critsUsedByDate[dateIso] = used + 1
                    latestCritTrigger = trigger
                }
            }
        }

        val sameWeek = existingState?.takeIf { it.weekStartIso == weekStartIso }
        val wasDefeatedBefore = sameWeek?.isDefeated == true
        val activatedMidweek = sameWeek?.activatedMidweek ?: (existingState == null && today != weekStart)

        val preliminaryState = BossWeeklyState(
            weekStartIso = weekStartIso,
            weekEndIso = weekEndIso,
            bossId = sameWeek?.bossId ?: activeBoss.id,
            difficulty = difficulty.name,
            maxHp = targetMaxHp,
            damageByKey = authoritativeDamage,
            focusDamageByKey = focusDamageByKey,
            critDamageByKey = critDamageByKey,
            critReasonsByKey = critReasonsByKey,
            focusMinutesTotal = focusMinutesTotal,
            activatedMidweek = activatedMidweek,
            defeatedDateIso = sameWeek?.defeatedDateIso,
            rewardGranted = sameWeek?.rewardGranted == true
        )

        val resolvedDefeatDate = if (preliminaryState.isDefeated) {
            preliminaryState.defeatedDateIso ?: today.toString()
        } else {
            null
        }
        val updatedState = preliminaryState.copy(defeatedDateIso = resolvedDefeatDate)

        val newlyDefeated = if (!wasDefeatedBefore && updatedState.isDefeated && !updatedState.rewardGranted) {
            if (collection.none { it.weekStartIso == weekStartIso }) {
                collection += toCollectionRecord(updatedState, true, nowMillis)
            }
            weekStartIso
        } else {
            // Keep collection record for the current week up to date if already recorded
            val idx = collection.indexOfFirst { it.weekStartIso == weekStartIso }
            if (idx >= 0) {
                collection[idx] = toCollectionRecord(updatedState, updatedState.isDefeated, collection[idx].recordedAtMillis)
            }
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
        val unlockedTrophies = BossTrophyCatalog.unlockedTrophyIds(collection)

        return BossReconcileResult(
            currentState = finalState,
            collection = collection.takeLast(120),
            personalBestDamage = personalBest,
            defeatedCount = defeatedCount,
            newlyDefeatedWeekStartIso = newlyDefeated,
            unlockedTrophyIds = unlockedTrophies,
            latestCriticalTrigger = latestCritTrigger
        )
    }
}
