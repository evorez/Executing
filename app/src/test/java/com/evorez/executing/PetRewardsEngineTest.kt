package com.evorez.executing

import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.rewards.DefaultPremiumEntitlementProvider
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetCatalog
import com.evorez.executing.domain.rewards.PetRewardsEngine
import com.evorez.executing.domain.rewards.PetRewardsPersistedState
import com.evorez.executing.domain.rewards.PetRewardsStorageCodec
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.rewards.PetAssetLoader
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class PetRewardsEngineTest {

    private fun habitLog(date: LocalDate, state: HabitDayState = HabitDayState.COMPLETED, id: Long = 1L) =
        HabitLogEntity(
            id = id,
            habitId = 1L,
            dateIso = date.toString(),
            state = state,
            recordedValue = if (state == HabitDayState.COMPLETED) 1.0 else 0.0
        )

    private fun task(date: LocalDate, completed: Boolean = true, id: Long = 1L) =
        TaskEntity(
            id = id,
            title = "Focus Block",
            dateIso = date.toString(),
            isCompleted = completed
        )

    @Test
    fun streakAndUndo_recomputesAccuratelyFromHistory() {
        val today = LocalDate.of(2026, 12, 11)
        val logs = (0..6).map { offset ->
            habitLog(today.minusDays(offset.toLong()), id = offset.toLong() + 1L)
        }
        val persisted = PetRewardsPersistedState(existingUserCatchupSeen = true)

        val snapBeforeUndo = PetRewardsEngine.evaluate(persisted, logs, emptyList(), today)
        assertThat(snapBeforeUndo.currentStreak).isEqualTo(7)
        assertThat(snapBeforeUndo.bestStreak).isEqualTo(7)
        assertThat(snapBeforeUndo.stage).isEqualTo(PetStage.YOUNG)
        assertThat(snapBeforeUndo.isStreakBrokenSleep).isFalse()

        // Undo today's task -> yesterday still keeps a 6-day active streak
        val logsWithoutToday = logs.filterNot { it.dateIso == today.toString() }
        val snapUndoToday = PetRewardsEngine.evaluate(persisted, logsWithoutToday, emptyList(), today)
        assertThat(snapUndoToday.currentStreak).isEqualTo(6)
        assertThat(snapUndoToday.bestStreak).isEqualTo(6)
        assertThat(snapUndoToday.stage).isEqualTo(PetStage.BABY)

        // Undo yesterday too -> active streak drops to 5 ending two days ago, so currentStreak == 0 (broken sleep)
        val yesterday = today.minusDays(1)
        val logsBroken = logsWithoutToday.filterNot { it.dateIso == yesterday.toString() }
        val snapBroken = PetRewardsEngine.evaluate(persisted, logsBroken, emptyList(), today)
        assertThat(snapBroken.currentStreak).isEqualTo(0)
        assertThat(snapBroken.bestStreak).isEqualTo(5)
        assertThat(snapBroken.isStreakBrokenSleep).isTrue()
    }

    @Test
    fun dayCountsWithEitherTaskOrHabit_andOnlyTodayAndYesterdayAreEditable() {
        val today = LocalDate.of(2026, 12, 11)
        assertThat(PetRewardsEngine.isTaskEditAllowedForDate(today, today)).isTrue()
        assertThat(PetRewardsEngine.isTaskEditAllowedForDate(today.minusDays(1), today)).isTrue()
        assertThat(PetRewardsEngine.isTaskEditAllowedForDate(today.minusDays(2), today)).isFalse()
        assertThat(PetRewardsEngine.isTaskEditAllowedForDate(today.plusDays(1), today)).isFalse()

        // Day 1 via TaskEntity, Day 2 via HabitLogEntity, Day 3 via TaskEntity -> 3-day streak
        val snap = PetRewardsEngine.evaluate(
            persisted = PetRewardsPersistedState(existingUserCatchupSeen = true),
            habitLogs = listOf(habitLog(today.minusDays(1))),
            tasks = listOf(task(today.minusDays(2), id = 1L), task(today, id = 2L)),
            deviceToday = today
        )
        assertThat(snap.currentStreak).isEqualTo(3)
        assertThat(snap.hasUnclaimedReward).isTrue()
        assertThat(snap.unclaimedBadgeDays).containsExactly(3)
    }

    @Test
    fun claimOnce_persistsAcrossUndoAndRedoWithoutDoubleGrant() {
        val today = LocalDate.of(2026, 12, 11)
        val logs30 = (0..29).map { habitLog(today.minusDays(it.toLong()), id = it.toLong() + 1L) }
        var state = PetRewardsPersistedState(existingUserCatchupSeen = true)

        val snap30 = PetRewardsEngine.evaluate(state, logs30, emptyList(), today)
        assertThat(snap30.stage).isEqualTo(PetStage.ELITE)
        assertThat(snap30.unclaimedBadgeDays).contains(30)

        // Claim 30-day reward -> grants 7 days of premium once
        state = PetRewardsEngine.claimBadge(state, 30, snap30, today)
        assertThat(30 in state.claimedBadgeDays).isTrue()
        assertThat(state.premiumExpiresAtEpochDay).isEqualTo(today.toEpochDay() + 7L)

        // Undo day 30, then redo day 30
        val logs29 = logs30.filterNot { it.dateIso == today.toString() }
        val snap29 = PetRewardsEngine.evaluate(state, logs29, emptyList(), today)
        assertThat(snap29.currentStreak).isEqualTo(29)
        assertThat(snap29.unclaimedBadgeDays).doesNotContain(30)

        val snap30Redo = PetRewardsEngine.evaluate(state, logs30, emptyList(), today)
        assertThat(snap30Redo.unclaimedBadgeDays).doesNotContain(30)

        // Attempt to claim 30 again -> idempotent no-op, expiry stays +7d
        val afterSecondAttempt = PetRewardsEngine.claimBadge(state, 30, snap30Redo, today)
        assertThat(afterSecondAttempt.premiumExpiresAtEpochDay).isEqualTo(today.toEpochDay() + 7L)
    }

    @Test
    fun dateRollback_blocksAwardsUntilClockCatchesUp() {
        val day10 = LocalDate.of(2026, 12, 11)
        val logs = (0..5).map { habitLog(day10.minusDays(it.toLong()), id = it.toLong() + 1L) }
        var state = PetRewardsEngine.recordClockObservation(
            PetRewardsPersistedState(existingUserCatchupSeen = true),
            day10
        )

        // User moves device date backwards by 3 days
        val rolledBackDate = day10.minusDays(3)
        val rolledBackSnap = PetRewardsEngine.evaluate(state, logs, emptyList(), rolledBackDate)
        assertThat(rolledBackSnap.isClockRolledBack).isTrue()
        assertThat(rolledBackSnap.hasUnclaimedReward).isFalse()
        assertThat(rolledBackSnap.unclaimedBadgeDays).isEmpty()

        // Claim attempt while rolled back must do nothing
        val afterBlockedClaim = PetRewardsEngine.claimBadge(state, 3, rolledBackSnap, rolledBackDate)
        assertThat(afterBlockedClaim.claimedBadgeDays).isEmpty()

        // Clock catches up back to day10 -> rewards work again
        val recoveredSnap = PetRewardsEngine.evaluate(state, logs, emptyList(), day10)
        assertThat(recoveredSnap.isClockRolledBack).isFalse()
        assertThat(recoveredSnap.unclaimedBadgeDays).containsExactly(3)
    }

    @Test
    fun stagesAndSpeciesSwitch_preserveGrowthAndFallbackOnExpiry() {
        assertThat(PetStage.fromBestStreak(0)).isEqualTo(PetStage.BABY)
        assertThat(PetStage.fromBestStreak(6)).isEqualTo(PetStage.BABY)
        assertThat(PetStage.fromBestStreak(7)).isEqualTo(PetStage.YOUNG)
        assertThat(PetStage.fromBestStreak(29)).isEqualTo(PetStage.YOUNG)
        assertThat(PetStage.fromBestStreak(30)).isEqualTo(PetStage.ELITE)
        assertThat(PetStage.fromBestStreak(89)).isEqualTo(PetStage.ELITE)
        assertThat(PetStage.fromBestStreak(90)).isEqualTo(PetStage.LEGENDARY)
        assertThat(PetStage.fromBestStreak(365)).isEqualTo(PetStage.LEGENDARY)

        val today = LocalDate.of(2026, 12, 11)
        val logs90 = (0..89).map { habitLog(today.minusDays(it.toLong()), id = it.toLong() + 1L) }
        val expiredState = PetRewardsPersistedState(
            selectedSpecies = PetSpeciesId.KITSUNE,
            petName = "Biscuit",
            unlockedAccessoryIds = setOf(PetAccessoryId.TOY_BALL, PetAccessoryId.BELL),
            premiumExpiresAtEpochDay = today.minusDays(1).toEpochDay(),
            existingUserCatchupSeen = true
        )

        val snap = PetRewardsEngine.evaluate(expiredState, logs90, emptyList(), today)
        assertThat(snap.premiumEntitlement.isActive).isFalse()
        // Falls back to Cat when premium expired or species unfinished, keeping stage, name, and unlocks
        assertThat(snap.effectiveSpecies).isEqualTo(PetSpeciesId.CAT)
        assertThat(snap.stage).isEqualTo(PetStage.LEGENDARY)
        assertThat(snap.petName).isEqualTo("Biscuit")
        assertThat(snap.unlockedAccessories).containsAtLeast(PetAccessoryId.TOY_BALL, PetAccessoryId.BELL)
        assertThat(snap.unlockedAccessories).doesNotContain(PetAccessoryId.STARLIGHT_CROWN)

        val activeSnap = PetRewardsEngine.evaluate(
            expiredState.copy(premiumExpiresAtEpochDay = today.plusDays(7).toEpochDay()),
            logs90,
            emptyList(),
            today
        )
        assertThat(activeSnap.premiumEntitlement.isActive).isTrue()
        assertThat(activeSnap.effectiveSpecies).isEqualTo(PetSpeciesId.KITSUNE)
        assertThat(com.evorez.executing.domain.rewards.PetCatalog.allSpecies.all { it.isImplemented }).isTrue()

        // Active premium unlocks v1 config perks cleanly
        val activeEntitlement = DefaultPremiumEntitlementProvider.resolveEntitlement(
            premiumExpiresAtEpochDay = today.plusDays(14).toEpochDay(),
            effectiveTodayEpochDay = today.toEpochDay()
        )
        assertThat(activeEntitlement.isActive).isTrue()
        assertThat(activeEntitlement.daysRemaining).isEqualTo(14)
        assertThat(activeEntitlement.activeUnlockIds).containsExactly(
            PremiumConfig.V1_GOLDEN_AURA_ID,
            PremiumConfig.V1_EXCLUSIVE_ACCESSORY_ID,
            PremiumConfig.V1_SPECIAL_EFFECT_ID
        )
    }

    @Test
    fun existingUserHistory_triggersCombinedCatchupAndStorageRoundtrips() {
        val today = LocalDate.of(2026, 12, 11)
        val logs90 = (0..89).map { habitLog(today.minusDays(it.toLong()), id = it.toLong() + 1L) }
        val freshState = PetRewardsPersistedState(existingUserCatchupSeen = false)

        val initialSnap = PetRewardsEngine.evaluate(freshState, logs90, emptyList(), today)
        assertThat(initialSnap.pendingExistingUserCatchup).isTrue()
        assertThat(initialSnap.unclaimedBadgeDays).containsExactly(3, 7, 14, 30, 60, 90)

        val caughtUp = PetRewardsEngine.claimAllEarnedCatchup(freshState, initialSnap, today)
        assertThat(caughtUp.existingUserCatchupSeen).isTrue()
        assertThat(caughtUp.claimedBadgeDays).containsExactly(3, 7, 14, 30, 60, 90)
        // 30d grants 7d, 90d grants +14d from extended expiry
        assertThat(caughtUp.premiumExpiresAtEpochDay).isEqualTo(today.toEpochDay() + 21L)

        val encoded = PetRewardsStorageCodec.encode(caughtUp)
        val decoded = PetRewardsStorageCodec.decode(encoded)
        assertThat(decoded).isEqualTo(caughtUp)
    }

    @Test
    fun petStageAssets_mapFourStagesToWebpAndPreferStageOverBabyFallback() {
        PetCatalog.allSpecies.forEach { spec ->
            assertThat(spec.stageAssets.map { it.stage }).containsExactly(
                PetStage.BABY,
                PetStage.YOUNG,
                PetStage.ELITE,
                PetStage.LEGENDARY
            ).inOrder()
            assertThat(spec.stageAssets.map { it.assetPath }).containsExactly(
                "pets/${spec.id.assetFolder}/baby.webp",
                "pets/${spec.id.assetFolder}/young.webp",
                "pets/${spec.id.assetFolder}/elite.webp",
                "pets/${spec.id.assetFolder}/legendary.webp"
            ).inOrder()
        }

        // Dropping young.webp later resolves before baby.webp with no code change
        assertThat(
            PetAssetLoader.candidateAssetPaths(PetSpeciesId.CAT, PetStage.ELITE, preferCutout = false)
        ).containsExactly(
            "pets/cat/elite.webp",
            "pets/cat/baby.webp"
        ).inOrder()

        assertThat(
            PetAssetLoader.candidateAssetPaths(PetSpeciesId.PHOENIX, PetStage.LEGENDARY, preferCutout = true)
        ).containsExactly(
            "pets/phoenix/legendary_cutout.webp",
            "pets/phoenix/legendary.webp",
            "pets/phoenix/baby_cutout.webp",
            "pets/phoenix/baby.webp"
        ).inOrder()
    }
}
