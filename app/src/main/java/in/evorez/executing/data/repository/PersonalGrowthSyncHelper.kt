package `in`.evorez.executing.data.repository

import android.content.Context
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.BossFightEngine
import `in`.evorez.executing.domain.engine.BossReconcileResult
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEvaluationResult
import `in`.evorez.executing.domain.engine.StreakProtectionRecord
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import java.time.LocalDate

data class PersonalGrowthReconcileSummary(
    val freezeEval: StreakFreezeEvaluationResult,
    val bossResult: BossReconcileResult,
    val newlyAutoProtectedDates: List<String>
)

/**
 * Single authoritative coordinator for Streak Freeze, Weekly Boss Fight,
 * Boss Victory / Program Completion ledger rewards, Supportive Commitments,
 * and linked Guided Program auto-check-ins across UI, Widgets, and Notifications.
 */
object PersonalGrowthSyncHelper {

    suspend fun reconcile(
        context: Context?,
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        repo: ExecutingRepository = ExecutingRepository(db),
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis(),
        sendCommitmentNotification: Boolean = true
    ): PersonalGrowthReconcileSummary {
        val snap = prefs.getSnapshot()
        val protector = SelectiveFieldProtector()
        val habits = repo.getAllHabits().map(protector::unprotectHabit)
        val logs = db.habitLogDao().getAllLogs().map(protector::unprotectHabitLog)
        val tasks = db.taskDao().getAllTasks().map(protector::unprotectTask)
        val focusSessions = db.focusSessionDao().getAllSessions()

        val highest = snap.streakHighestObservedDateIso
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        // 1. Streak Freeze + Opt-In Streak Recovery Challenge
        val challengeResolution = StreakRecoveryChallengeEngine.evaluateChallenges(
            challenges = StreakRecoveryChallengeEngine.decodeChallenges(snap.streakRecoveryChallengesJson),
            habits = habits,
            logs = logs,
            today = today,
            nowMillis = nowMillis
        )
        val preChallengeProtected = snap.streakRescuedDateIsos + challengeResolution.newlyRecoveredDateIsos
        val preChallengeHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson).toMutableList().apply {
            challengeResolution.newlyRecoveredDateIsos.forEach { dIso ->
                if (none { it.dateIso == dIso }) {
                    add(
                        StreakProtectionRecord(
                            dateIso = dIso,
                            mode = "CHALLENGE",
                            appliedAtMillis = nowMillis,
                            tokensAfter = snap.streakFreezeTokens,
                            reason = "Recovered via Streak Recovery Challenge without fake habit completions"
                        )
                    )
                }
            }
        }
        val freezeEval = StreakFreezeEngine.reconcile(
            habits = habits,
            logs = logs,
            tasks = tasks,
            existingProtectedIsos = preChallengeProtected,
            existingHistory = preChallengeHistory,
            currentTokens = snap.streakFreezeTokens,
            earnedMilestones = snap.streakFreezeEarnedMilestones,
            freezeEnabled = snap.streakFreezeEnabled,
            autoFreezeEnabled = snap.autoStreakFreezeEnabled,
            maxTokens = snap.streakFreezeMaxTokens,
            earnIntervalDays = snap.streakFreezeEarnIntervalDays,
            recoveryWindowHours = snap.streakFreezeRecoveryWindowHours,
            today = today,
            highestObservedDate = highest,
            nowMillis = nowMillis
        )

        // 2. Weekly Boss Fight (with Focus Attacks, Critical Hits & Trophies)
        val bossResult = BossFightEngine.reconcileWeek(
            habits = habits,
            logs = logs,
            existingState = BossFightEngine.decodeState(snap.bossWeeklyStateJson),
            existingCollection = BossFightEngine.decodeCollection(snap.bossCollectionJson),
            difficulty = runCatching { BossDifficulty.valueOf(snap.bossDifficulty) }.getOrDefault(BossDifficulty.STANDARD),
            firstDayOfWeek = snap.resolvedFirstDayOfWeek(),
            today = today,
            nowMillis = nowMillis,
            focusSessions = focusSessions,
            focusAutoAttackEnabled = snap.bossAutoAttackOnFocusEnabled,
            criticalHitsEnabled = snap.bossCriticalHitsEnabled,
            existingTrophyIds = snap.bossUnlockedTrophyIds
        )

        val bossLedgerKey = VariableRewardEngine.bossLedgerKeyForWeek(bossResult.currentState.weekStartIso)
        if (snap.bossFightEnabled && bossResult.currentState.isDefeated) {
            val existingBossReward = db.rewardLedgerDao().getEntry(bossLedgerKey)
            if (existingBossReward == null || existingBossReward.isRevoked) {
                repo.upsertRewardLedgerEntry(
                    VariableRewardEngine.createBossVictoryEntry(
                        weekStartIso = bossResult.currentState.weekStartIso,
                        dateIso = today.toString(),
                        nowMillis = nowMillis
                    )
                )
            }
        } else {
            val existingBossReward = db.rewardLedgerDao().getEntry(bossLedgerKey)
            if (existingBossReward != null && !existingBossReward.isRevoked) {
                repo.revokeRewardLedgerByKey(bossLedgerKey)
            }
        }

        val encodedChallenges = StreakRecoveryChallengeEngine.encodeChallenges(challengeResolution.challenges)
        val encodedFreezeHistory = StreakFreezeEngine.encodeHistory(freezeEval.history)
        val encodedBossState = BossFightEngine.encodeState(bossResult.currentState)
        val encodedBossCollection = BossFightEngine.encodeCollection(bossResult.collection)

        if (freezeEval.tokens != snap.streakFreezeTokens ||
            freezeEval.earnedMilestones != snap.streakFreezeEarnedMilestones ||
            freezeEval.protectedDateIsos != snap.streakRescuedDateIsos ||
            encodedFreezeHistory != snap.streakProtectionHistoryJson ||
            encodedChallenges != snap.streakRecoveryChallengesJson ||
            encodedBossState != snap.bossWeeklyStateJson ||
            encodedBossCollection != snap.bossCollectionJson ||
            bossResult.personalBestDamage != snap.bossPersonalBestDamage ||
            bossResult.defeatedCount != snap.bossDefeatedCount ||
            bossResult.unlockedTrophyIds != snap.bossUnlockedTrophyIds
        ) {
            prefs.update { cur ->
                cur.copy(
                    streakFreezeTokens = freezeEval.tokens,
                    streakFreezeEarnedMilestones = freezeEval.earnedMilestones,
                    streakRescuedDateIsos = freezeEval.protectedDateIsos,
                    streakProtectionHistoryJson = encodedFreezeHistory,
                    streakRecoveryChallengesJson = encodedChallenges,
                    bossWeeklyStateJson = encodedBossState,
                    bossCollectionJson = encodedBossCollection,
                    bossPersonalBestDamage = maxOf(cur.bossPersonalBestDamage, bossResult.personalBestDamage),
                    bossDefeatedCount = bossResult.defeatedCount,
                    bossUnlockedTrophyIds = bossResult.unlockedTrophyIds
                )
            }
        }

        // 3. Supportive Commitments: auto-resolve completed habits, evaluate new misses, and send 1 reminder
        if (snap.commitmentsGlobalEnabled) {
            val existingChallenges = repo.getAllCommitments()
            val todayIso = today.toString()
            val completedHabitIdsToday = logs
                .filter { it.dateIso == todayIso && it.state == HabitDayState.COMPLETED }
                .map { it.habitId }
                .toSet()

            existingChallenges
                .filter {
                    (it.status == CommitmentEngine.STATUS_ACTIVE || it.status == CommitmentEngine.STATUS_RESCHEDULED) &&
                        it.habitId in completedHabitIdsToday
                }
                .forEach { active ->
                    repo.saveCommitment(CommitmentEngine.completeChallenge(active, nowMillis))
                }

            val updatedChallenges = repo.getAllCommitments()
            val accountabilityConfigs = CommitmentEngine.decodeConfigs(snap.commitmentAccountabilityConfigsJson)
            val newChallenges = CommitmentEngine.evaluateNewCommitments(
                habits = habits,
                logs = logs,
                existingChallenges = updatedChallenges,
                protectedDateIsos = freezeEval.protectedDateIsos,
                commitmentsGlobalEnabled = true,
                today = today,
                nowMillis = nowMillis,
                protectedDatesByHabit = freezeEval.protectedDatesByHabit,
                accountabilityConfigs = accountabilityConfigs
            )
            if (newChallenges.isNotEmpty()) {
                repo.insertNewCommitments(newChallenges)
            }

            if (sendCommitmentNotification && context != null) {
                val postRefresh = repo.getAllCommitments()
                postRefresh
                    .filter {
                        !it.reminderSent &&
                            (it.status == CommitmentEngine.STATUS_ACTIVE || it.status == CommitmentEngine.STATUS_RESCHEDULED)
                    }
                    .forEach { pending ->
                        val sent = ReminderScheduler.showCommitmentSupportNotification(context, pending, snap)
                        if (sent) {
                            repo.saveCommitment(
                                pending.copy(reminderSent = true, updatedAtMillis = nowMillis)
                            )
                        }
                    }
            }
        }

        return PersonalGrowthReconcileSummary(
            freezeEval = freezeEval,
            bossResult = bossResult,
            newlyAutoProtectedDates = freezeEval.newlyAutoProtectedDates
        )
    }

    suspend fun autoCheckInLinkedPrograms(
        db: ExecutingDatabase,
        repo: ExecutingRepository = ExecutingRepository(db),
        habitId: Long,
        today: LocalDate,
        nowMillis: Long
    ) {
        val enrollments = db.guidedProgramDao().getAllEnrollments()
        enrollments
            .filter { it.status == GuidedProgramEngine.STATUS_ACTIVE }
            .forEach { enrollment ->
                val linked = GuidedProgramEngine.parseLongCsv(enrollment.linkedHabitIdsCsv)
                if (habitId in linked) {
                    val summary = GuidedProgramEngine.summarize(enrollment, today)
                    if (summary.daysUntilStart <= 0) {
                        val updated = GuidedProgramEngine.markDayCompleted(
                            enrollment = enrollment,
                            dayIndex = summary.currentDayIndex,
                            today = today,
                            nowMillis = nowMillis
                        )
                        if (updated != enrollment) {
                            repo.upsertProgramEnrollment(updated)
                            if (updated.status == GuidedProgramEngine.STATUS_COMPLETED) {
                                recordProgramCompletionReward(repo, updated.programId, updated.id, today.toString(), nowMillis)
                            }
                        }
                    }
                }
            }
    }

    suspend fun recordProgramCompletionReward(
        repo: ExecutingRepository,
        programId: String,
        enrollmentId: Long,
        dateIso: String,
        nowMillis: Long
    ) {
        if (enrollmentId <= 0L) return
        val key = VariableRewardEngine.programLedgerKey(programId, enrollmentId)
        val existing = dbEntryOrNull(repo, key)
        if (existing == null || existing.isRevoked) {
            repo.upsertRewardLedgerEntry(
                VariableRewardEngine.createProgramCompletionEntry(
                    programId = programId,
                    enrollmentId = enrollmentId,
                    dateIso = dateIso,
                    nowMillis = nowMillis
                )
            )
        }
    }

    private suspend fun dbEntryOrNull(repo: ExecutingRepository, key: String) =
        repo.getAllRewardLedgerEntries().firstOrNull { it.ledgerKey == key }

    suspend fun onHabitChangedExternally(
        context: Context,
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        habitId: Long,
        dateIso: String,
        completedNow: Boolean,
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis()
    ): VariableRewardOutcome? {
        val repo = ExecutingRepository(db)
        val snap = prefs.getSnapshot()
        var outcome: VariableRewardOutcome? = null
        if (completedNow) {
            if (snap.variableRewardsEnabled) {
                val entries = repo.getAllRewardLedgerEntries()
                outcome = VariableRewardEngine.evaluateForHabitCompletion(
                    habitId = habitId,
                    dateIso = dateIso,
                    existingEntries = entries,
                    unlockedAchievements = snap.variableRewardUnlockedAchievements,
                    unlockedCosmetics = snap.variableRewardUnlockedCosmetics,
                    dailyXpCap = snap.variableRewardDailyXpCap,
                    nowMillis = nowMillis,
                    dailyRollLimit = snap.variableRewardDailyRollLimit
                )
                if (outcome != null) {
                    repo.upsertRewardLedgerEntry(outcome.ledgerEntry)
                    val nextAch = outcome.unlockedAchievement?.id?.let { snap.variableRewardUnlockedAchievements + it }
                        ?: snap.variableRewardUnlockedAchievements
                    val nextCos = if (outcome.temporaryCosmeticGrant == null) {
                        outcome.unlockedCosmetic?.id?.let { snap.variableRewardUnlockedCosmetics + it }
                            ?: snap.variableRewardUnlockedCosmetics
                    } else snap.variableRewardUnlockedCosmetics
                    val tempGrant = outcome.temporaryCosmeticGrant
                    val existingTemp = VariableRewardEngine.activeTemporaryCosmetics(snap.variableRewardTempCosmeticsJson, nowMillis)
                    val nextTempJson = if (tempGrant != null) {
                        VariableRewardEngine.encodeTemporaryCosmetics((existingTemp + tempGrant).distinctBy { it.cosmeticId })
                    } else snap.variableRewardTempCosmeticsJson
                    if (nextAch != snap.variableRewardUnlockedAchievements ||
                        nextCos != snap.variableRewardUnlockedCosmetics ||
                        nextTempJson != snap.variableRewardTempCosmeticsJson
                    ) {
                        prefs.update {
                            it.copy(
                                variableRewardUnlockedAchievements = nextAch,
                                variableRewardUnlockedCosmetics = nextCos,
                                variableRewardTempCosmeticsJson = nextTempJson
                            )
                        }
                    }
                }
            }
            if (dateIso == today.toString()) {
                autoCheckInLinkedPrograms(db, repo, habitId, today, nowMillis)
            }
        } else {
            val key = VariableRewardEngine.ledgerKeyForHabitDate(habitId, dateIso)
            repo.revokeRewardLedgerByKey(key)
        }
        reconcile(
            context = context,
            db = db,
            prefs = prefs,
            repo = repo,
            today = today,
            nowMillis = nowMillis,
            sendCommitmentNotification = true
        )
        return outcome
    }
}
