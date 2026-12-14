package com.evorez.executing.domain.rewards

import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.domain.model.HabitDayState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class PetRewardsPersistedState(
    val selectedSpecies: PetSpeciesId = PetSpeciesId.CAT,
    val petName: String = "Ginger",
    val claimedBadgeDays: Set<Int> = emptySet(),
    val unlockedAccessoryIds: Set<PetAccessoryId> = emptySet(),
    val disabledAccessoryIds: Set<PetAccessoryId> = emptySet(),
    val highestSeenStageIndex: Int = 0,
    val maxSeenEpochDay: Long = 0L,
    val premiumExpiresAtEpochDay: Long? = null,
    val existingUserCatchupSeen: Boolean = false
)

object PetRewardsStorageCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String): PetRewardsPersistedState {
        if (raw.isBlank()) return PetRewardsPersistedState()
        return runCatching { json.decodeFromString<PetRewardsPersistedState>(raw) }
            .getOrDefault(PetRewardsPersistedState())
    }

    fun encode(state: PetRewardsPersistedState): String = json.encodeToString(state)
}

data class MilestoneBadgeStatus(
    val dayThreshold: Int,
    val title: String,
    val accessoryUnlock: PetAccessoryId?,
    val premiumGrantDays: Int?,
    val isEarned: Boolean,
    val isClaimed: Boolean,
    val canClaimNow: Boolean
)

data class PetRewardsSnapshot(
    val effectiveSpecies: PetSpeciesId,
    val requestedSpecies: PetSpeciesId,
    val petName: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val stage: PetStage,
    val nextBadgeDay: Int?,
    val progressToNextReward: Float,
    val auraLevel: Float,
    val badges: List<MilestoneBadgeStatus>,
    val unclaimedBadgeDays: List<Int>,
    val hasUnclaimedReward: Boolean,
    val activeAccessories: Set<PetAccessoryId>,
    val unlockedAccessories: Set<PetAccessoryId>,
    val premiumEntitlement: PremiumEntitlement,
    val isClockRolledBack: Boolean,
    val isStreakBrokenSleep: Boolean,
    val pendingEvolutionTargetStage: PetStage?,
    val pendingExistingUserCatchup: Boolean,
    val completedDayCount: Int
)

object PetRewardsEngine {

    val milestoneDays: List<Int> = listOf(3, 7, 14, 30, 60, 90, 180, 365)

    fun accessoryForDay(day: Int): PetAccessoryId? = when (day) {
        3 -> PetAccessoryId.TOY_BALL
        14 -> PetAccessoryId.BELL
        60 -> PetAccessoryId.SCARF
        180 -> PetAccessoryId.GOLDEN_COLLAR
        365 -> PetAccessoryId.HALO
        else -> null
    }

    fun badgeTitle(day: Int): String = when (day) {
        3 -> "First Spark"
        7 -> "7-Day Rhythm"
        14 -> "Two-Week Bond"
        30 -> "30-Day Pillar"
        60 -> "60-Day Iron"
        90 -> "90-Day Legend"
        180 -> "Half-Year Sovereign"
        365 -> "Solar Ascendant"
        else -> "$day-Day Milestone"
    }

    /**
     * Collects all calendar dates with >= 1 completed habit log or completed task,
     * ignoring any dates in the future beyond [effectiveToday].
     */
    fun collectCompletedDates(
        habitLogs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        effectiveToday: LocalDate
    ): Set<LocalDate> {
        val dates = HashSet<LocalDate>()
        habitLogs.forEach { log ->
            if (log.state == HabitDayState.COMPLETED) {
                val parsed = runCatching { LocalDate.parse(log.dateIso) }.getOrNull()
                if (parsed != null && !parsed.isAfter(effectiveToday)) {
                    dates.add(parsed)
                }
            }
        }
        tasks.forEach { task ->
            if (task.isCompleted) {
                val parsed = runCatching { LocalDate.parse(task.dateIso) }.getOrNull()
                if (parsed != null && !parsed.isAfter(effectiveToday)) {
                    dates.add(parsed)
                }
            }
        }
        return dates
    }

    data class StreakHistoryResult(
        val currentStreak: Int,
        val bestStreak: Int
    )

    /**
     * Pure deterministic streak computation from completion history.
     * Recomputing directly from history guarantees undo/redo stays exact.
     */
    fun computeStreaksFromDates(
        completedDates: Set<LocalDate>,
        effectiveToday: LocalDate
    ): StreakHistoryResult {
        if (completedDates.isEmpty()) return StreakHistoryResult(0, 0)

        val sorted = completedDates.filter { !it.isAfter(effectiveToday) }.sorted()
        if (sorted.isEmpty()) return StreakHistoryResult(0, 0)

        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }

        val anchor = when {
            effectiveToday in completedDates -> effectiveToday
            effectiveToday.minusDays(1) in completedDates -> effectiveToday.minusDays(1)
            else -> null
        }

        var current = 0
        if (anchor != null) {
            var cursor: LocalDate = anchor
            while (cursor in completedDates) {
                current++
                cursor = cursor.minusDays(1)
            }
        }

        return StreakHistoryResult(currentStreak = current, bestStreak = best)
    }

    fun isTaskEditAllowedForDate(
        targetDate: LocalDate,
        deviceToday: LocalDate = LocalDate.now()
    ): Boolean {
        return !targetDate.isAfter(deviceToday) && !targetDate.isBefore(deviceToday.minusDays(1))
    }

    fun evaluate(
        persisted: PetRewardsPersistedState,
        habitLogs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        deviceToday: LocalDate = LocalDate.now(),
        entitlementProvider: PremiumEntitlementProvider = DefaultPremiumEntitlementProvider
    ): PetRewardsSnapshot {
        val deviceEpochDay = deviceToday.toEpochDay()
        val isRolledBack = persisted.maxSeenEpochDay > 0L && deviceEpochDay < persisted.maxSeenEpochDay

        // When device date moves backwards, ignore any new claims/progress until clock catches up.
        val completedDates = collectCompletedDates(habitLogs, tasks, deviceToday)
        val streaks = computeStreaksFromDates(completedDates, deviceToday)
        val effectiveBest = if (isRolledBack) {
            val prevBestFromClaimed = persisted.claimedBadgeDays.maxOrNull() ?: 0
            minOf(streaks.bestStreak, maxOf(prevBestFromClaimed, PetStage.entries[persisted.highestSeenStageIndex.coerceIn(0, 3)].minBestStreak))
        } else {
            streaks.bestStreak
        }
        val effectiveCurrent = if (isRolledBack) 0 else streaks.currentStreak

        val stage = PetStage.fromBestStreak(effectiveBest)
        val entitlement = entitlementProvider.resolveEntitlement(
            premiumExpiresAtEpochDay = persisted.premiumExpiresAtEpochDay,
            effectiveTodayEpochDay = maxOf(deviceEpochDay, persisted.maxSeenEpochDay)
        )

        val effectiveSpecies = resolveEffectiveSpecies(
            requested = persisted.selectedSpecies,
            premiumActive = entitlement.isActive
        )

        val badges = milestoneDays.map { day ->
            val earned = effectiveBest >= day
            val claimed = day in persisted.claimedBadgeDays
            MilestoneBadgeStatus(
                dayThreshold = day,
                title = badgeTitle(day),
                accessoryUnlock = accessoryForDay(day),
                premiumGrantDays = PremiumConfig.badgePremiumGrantDays[day],
                isEarned = earned,
                isClaimed = claimed,
                canClaimNow = !isRolledBack && earned && !claimed
            )
        }

        val unclaimed = badges.filter { it.canClaimNow }.map { it.dayThreshold }
        val nextBadge = milestoneDays.firstOrNull { it > effectiveBest }
        val prevBadge = milestoneDays.lastOrNull { it <= effectiveBest } ?: 0
        val progressToNext = if (nextBadge == null) {
            1f
        } else {
            val span = (nextBadge - prevBadge).coerceAtLeast(1)
            ((effectiveBest - prevBadge).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        val unlockedAcc = buildSet {
            addAll(persisted.unlockedAccessoryIds)
            badges.forEach { b ->
                if (b.isClaimed && b.accessoryUnlock != null) add(b.accessoryUnlock)
            }
            if (entitlement.isActive) add(PetAccessoryId.STARLIGHT_CROWN)
        }
        val activeAcc = unlockedAcc.filterNotTo(linkedSetOf()) { it in persisted.disabledAccessoryIds }

        val auraLevel = when {
            effectiveCurrent <= 0 -> 0f
            else -> (effectiveCurrent / 90f).coerceIn(0.12f, 1f)
        }

        val isBrokenSleep = completedDates.isNotEmpty() && effectiveCurrent == 0 && !isRolledBack
        val pendingCatchup = !isRolledBack && !persisted.existingUserCatchupSeen &&
            (effectiveBest >= 3 || stage.index > persisted.highestSeenStageIndex)
        val pendingEvoStage = if (!isRolledBack && !pendingCatchup && stage.index > persisted.highestSeenStageIndex) {
            stage
        } else {
            null
        }

        return PetRewardsSnapshot(
            effectiveSpecies = effectiveSpecies,
            requestedSpecies = persisted.selectedSpecies,
            petName = persisted.petName.ifBlank { PetCatalog.specFor(effectiveSpecies).defaultPetName },
            currentStreak = effectiveCurrent,
            bestStreak = effectiveBest,
            stage = stage,
            nextBadgeDay = nextBadge,
            progressToNextReward = progressToNext,
            auraLevel = auraLevel,
            badges = badges,
            unclaimedBadgeDays = unclaimed,
            hasUnclaimedReward = unclaimed.isNotEmpty(),
            activeAccessories = activeAcc,
            unlockedAccessories = unlockedAcc,
            premiumEntitlement = entitlement,
            isClockRolledBack = isRolledBack,
            isStreakBrokenSleep = isBrokenSleep,
            pendingEvolutionTargetStage = pendingEvoStage,
            pendingExistingUserCatchup = pendingCatchup,
            completedDayCount = completedDates.size
        )
    }

    fun resolveEffectiveSpecies(
        requested: PetSpeciesId,
        premiumActive: Boolean
    ): PetSpeciesId {
        val spec = PetCatalog.specFor(requested)
        if (!spec.isImplemented) return PetSpeciesId.CAT
        if (!spec.isFree && !premiumActive) return PetSpeciesId.CAT
        return spec.id
    }

    /**
     * Records normal forward clock observation. Never lowers maxSeenEpochDay.
     */
    fun recordClockObservation(
        persisted: PetRewardsPersistedState,
        deviceToday: LocalDate
    ): PetRewardsPersistedState {
        val todayEpoch = deviceToday.toEpochDay()
        if (todayEpoch <= persisted.maxSeenEpochDay) return persisted
        return persisted.copy(maxSeenEpochDay = todayEpoch)
    }

    /**
     * Claims a single milestone badge once (idempotent even after undo/redo).
     * Refuses claims when clock rollback is active or milestone wasn't earned.
     */
    fun claimBadge(
        persisted: PetRewardsPersistedState,
        dayThreshold: Int,
        snapshot: PetRewardsSnapshot,
        deviceToday: LocalDate = LocalDate.now()
    ): PetRewardsPersistedState {
        if (snapshot.isClockRolledBack) return persisted
        if (dayThreshold !in milestoneDays) return persisted
        if (dayThreshold in persisted.claimedBadgeDays) return persisted
        if (snapshot.bestStreak < dayThreshold) return persisted

        val grantDays = PremiumConfig.badgePremiumGrantDays[dayThreshold]
        val nextPremiumExpiry = if (grantDays != null) {
            val baseDay = maxOf(deviceToday.toEpochDay(), persisted.premiumExpiresAtEpochDay ?: 0L)
            baseDay + grantDays
        } else {
            persisted.premiumExpiresAtEpochDay
        }
        val unlockedAcc = accessoryForDay(dayThreshold)
        return persisted.copy(
            claimedBadgeDays = persisted.claimedBadgeDays + dayThreshold,
            unlockedAccessoryIds = if (unlockedAcc != null) {
                persisted.unlockedAccessoryIds + unlockedAcc
            } else {
                persisted.unlockedAccessoryIds
            },
            premiumExpiresAtEpochDay = nextPremiumExpiry,
            maxSeenEpochDay = maxOf(persisted.maxSeenEpochDay, deviceToday.toEpochDay())
        )
    }

    /**
     * Claims all currently earned unclaimed rewards in one combined action (used for existing-user catchup).
     */
    fun claimAllEarnedCatchup(
        persisted: PetRewardsPersistedState,
        snapshot: PetRewardsSnapshot,
        deviceToday: LocalDate = LocalDate.now()
    ): PetRewardsPersistedState {
        if (snapshot.isClockRolledBack) return persisted
        var next = persisted.copy(
            existingUserCatchupSeen = true,
            highestSeenStageIndex = maxOf(persisted.highestSeenStageIndex, snapshot.stage.index),
            maxSeenEpochDay = maxOf(persisted.maxSeenEpochDay, deviceToday.toEpochDay())
        )
        snapshot.unclaimedBadgeDays.forEach { day ->
            val currentSnap = snapshot.copy(bestStreak = maxOf(snapshot.bestStreak, day))
            next = claimBadge(next, day, currentSnap, deviceToday)
        }
        return next
    }

    fun markEvolutionSeen(
        persisted: PetRewardsPersistedState,
        stage: PetStage
    ): PetRewardsPersistedState {
        if (stage.index <= persisted.highestSeenStageIndex) return persisted
        return persisted.copy(highestSeenStageIndex = stage.index)
    }

    fun toggleAccessory(
        persisted: PetRewardsPersistedState,
        accessoryId: PetAccessoryId
    ): PetRewardsPersistedState {
        val nextDisabled = if (accessoryId in persisted.disabledAccessoryIds) {
            persisted.disabledAccessoryIds - accessoryId
        } else {
            persisted.disabledAccessoryIds + accessoryId
        }
        return persisted.copy(disabledAccessoryIds = nextDisabled)
    }
}
