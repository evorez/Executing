package `in`.evorez.executing.ui
import android.net.Uri
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.repository.InboxConversionUndoSnapshot
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.GuidedProgramDefinition
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.MarkdownExportDataset
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.domain.engine.MarkdownExportOptions
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.domain.model.TimetableInputSource
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.export.MarkdownSafStorage
import `in`.evorez.executing.platform.export.MarkdownSafWriteOutcome
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.deleteInboxItems(itemIds: List<Long>) {
    if (itemIds.isEmpty()) return
    viewModelScope.launch {
        mutationMutex.withLock {
            val deleted = repo.deleteInboxItems(itemIds)
            if (deleted.isNotEmpty()) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Deleted ${deleted.size} Inbox item${if (deleted.size == 1) "" else "s"}",
                        dateIso = clock.today().toString(),
                        restoredInboxItems = deleted
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }
}
internal fun ExecutingViewModel.bulkSetInboxKind(itemIds: List<Long>, kind: InboxItemKind) {
    if (itemIds.isEmpty()) return
    viewModelScope.launch {
        mutationMutex.withLock {
            val previous = repo.bulkSetInboxKind(itemIds, kind)
            if (previous.isNotEmpty()) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Moved ${previous.size} to ${kind.name.lowercase().replace('_', ' ')}",
                        dateIso = clock.today().toString(),
                        inboxConversionSnapshot = InboxConversionUndoSnapshot(updatedPreviousInboxItems = previous)
                    )
                )
            }
        }
    }
}
internal fun ExecutingViewModel.convertInboxItemsToTasks(
    items: List<InboxItemEntity>,
    targetDateIso: String,
    category: String = "Planning",
    isTopThree: Boolean = false
) {
    if (items.isEmpty()) return
    viewModelScope.launch {
        mutationMutex.withLock {
            val snapshot = repo.convertInboxItemsToTasks(
                items = items,
                targetDateIso = targetDateIso,
                category = category,
                isTopThree = isTopThree,
                removeInboxSource = true
            )
            if (snapshot.createdHabitIds.isNotEmpty()) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Scheduled ${snapshot.createdHabitIds.size} task${if (snapshot.createdHabitIds.size == 1) "" else "s"}",
                        dateIso = targetDateIso,
                        inboxConversionSnapshot = snapshot
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }
}
internal fun ExecutingViewModel.convertInboxItemsToJournal(items: List<InboxItemEntity>, dateIso: String = clock.today().toString()) {
    if (items.isEmpty()) return
    viewModelScope.launch {
        mutationMutex.withLock {
            val snapshot = repo.convertInboxItemsToJournal(
                items = items,
                dateIso = dateIso,
                removeInboxSource = true
            )
            if (snapshot.createdJournalId != null) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Saved to Journal",
                        dateIso = dateIso,
                        inboxConversionSnapshot = snapshot
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }
}
internal fun ExecutingViewModel.updateEveningInboxReviewSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    quietStartMinutes: Int,
    quietEndMinutes: Int
) {
    viewModelScope.launch {
        prefs.update {
            it.copy(
                eveningInboxReviewEnabled = enabled,
                eveningInboxReviewTimeMinutes = (hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)).coerceIn(0, 1439),
                quietHoursStartMinutes = quietStartMinutes.coerceIn(0, 1439),
                quietHoursEndMinutes = quietEndMinutes.coerceIn(0, 1439)
            )
        }
        ReminderScheduler.rescheduleAll(app, force = true)
        _messages.tryEmit(if (enabled) "Evening Inbox Review updated" else "Evening Inbox Review paused")
    }
}
internal fun ExecutingViewModel.dismissEveningInboxReviewForToday() {
    val todayIso = clock.today().toString()
    viewModelScope.launch {
        prefs.update { it.copy(lastEveningReviewPromptDateIso = todayIso) }
    }
}
internal fun ExecutingViewModel.importTimetableBatch(
    batchName: String,
    sourceType: TimetableInputSource,
    entries: List<TimetableEntryEntity>,
    effectiveFromDateIso: String = clock.today().toString(),
    effectiveUntilDateIso: String? = null
) {
    if (entries.isEmpty()) {
        _messages.tryEmit("Select at least one class before saving")
        return
    }
    viewModelScope.launch {
        mutationMutex.withLock {
            val now = System.currentTimeMillis()
            val batch = TimetableBatchEntity(
                name = batchName.trim().ifBlank { "Semester Timetable" },
                sourceType = sourceType,
                startDateIso = effectiveFromDateIso,
                endDateIso = effectiveUntilDateIso,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val normalizedEntries = entries.map {
                it.copy(
                    effectiveFromDateIso = it.effectiveFromDateIso.ifBlank { effectiveFromDateIso },
                    effectiveUntilDateIso = it.effectiveUntilDateIso ?: effectiveUntilDateIso,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            val outcome = repo.importTimetableBatch(batch, normalizedEntries)
            _undoEvents.tryEmit(
                PendingUndoAction(
                    id = undoSeq.incrementAndGet(),
                    label = "Imported ${outcome.entryIds.size} timetable classes",
                    dateIso = effectiveFromDateIso,
                    timetableImportBatchId = outcome.batchId
                )
            )
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            _messages.tryEmit("Saved ${outcome.entryIds.size} classes to Schedule")
        }
    }
}
internal fun ExecutingViewModel.updateTimetableBatch(
    batchId: Long,
    batchName: String,
    entries: List<TimetableEntryEntity>,
    effectiveFromDateIso: String = clock.today().toString(),
    effectiveUntilDateIso: String? = null
) {
    if (entries.isEmpty()) {
        _messages.tryEmit("Add at least one period before saving")
        return
    }
    viewModelScope.launch {
        mutationMutex.withLock {
            val now = System.currentTimeMillis()
            val normalizedEntries = entries.map {
                it.copy(
                    effectiveFromDateIso = effectiveFromDateIso,
                    effectiveUntilDateIso = effectiveUntilDateIso,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            val outcome = repo.replaceTimetableBatch(
                batchId = batchId,
                name = batchName.trim().ifBlank { "Semester Timetable" },
                startDateIso = effectiveFromDateIso,
                endDateIso = effectiveUntilDateIso,
                entries = normalizedEntries
            )
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            _messages.tryEmit("Updated timetable (${outcome.entryIds.size} periods)")
        }
    }
}
internal fun ExecutingViewModel.setTimetableBatchPaused(batchId: Long, paused: Boolean) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.setTimetableBatchPaused(batchId, paused)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
        }
    }
}
internal fun ExecutingViewModel.setTimetableBatchArchived(batchId: Long, archived: Boolean) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.setTimetableBatchArchived(batchId, archived)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
        }
    }
}
internal fun ExecutingViewModel.deleteTimetableBatch(batchId: Long) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.deleteTimetableBatch(batchId)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            _messages.tryEmit("Timetable batch removed")
        }
    }
}
internal fun ExecutingViewModel.setTimetableEntryPaused(entryId: Long, paused: Boolean) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.setTimetableEntryPaused(entryId, paused)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
        }
    }
}
internal fun ExecutingViewModel.skipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.skipTimetableOccurrenceForDate(entryId, dateIso)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
        }
    }
}
internal fun ExecutingViewModel.unskipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.unskipTimetableOccurrenceForDate(entryId, dateIso)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
        }
    }
}
internal fun ExecutingViewModel.editTimetableSingleOccurrence(
    entryId: Long,
    dateIso: String,
    subject: String,
    room: String,
    instructor: String,
    startMinutes: Int,
    endMinutes: Int
) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.editTimetableSingleOccurrence(entryId, dateIso, subject, room, instructor, startMinutes, endMinutes)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            _messages.tryEmit("Updated class for $dateIso")
        }
    }
}
internal fun ExecutingViewModel.editTimetableFutureOccurrences(
    entryId: Long,
    fromDateIso: String,
    subject: String,
    room: String,
    instructor: String,
    startMinutes: Int,
    endMinutes: Int,
    reminderEnabled: Boolean,
    reminderOffsetMinutes: Int
) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.editTimetableFutureOccurrences(
                entryId = entryId,
                fromDateIso = fromDateIso,
                subject = subject,
                room = room,
                instructor = instructor,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                reminderEnabled = reminderEnabled,
                reminderOffsetMinutes = reminderOffsetMinutes
            )
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            _messages.tryEmit("Updated future classes")
        }
    }
}
internal fun ExecutingViewModel.reconcilePersonalGrowthState() {
    viewModelScope.launch {
        val summary = `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.reconcile(
            context = app,
            db = db,
            prefs = prefs,
            repo = repo,
            today = clock.today(),
            nowMillis = clock.nowMillis(),
            sendCommitmentNotification = true
        )
        if (summary.newlyAutoProtectedDates.isNotEmpty()) {
            _messages.tryEmit("Streak Freeze protected ${summary.newlyAutoProtectedDates.last()}")
        }
    }
}
internal suspend fun ExecutingViewModel.onCompletionGamificationEvent(eventKey: String) {
    val snap = prefs.getSnapshot()
    val today = clock.today()
    val todayIso = today.toString()
    val nowMs = clock.nowMillis()
    val habitId = if (eventKey.startsWith("habit_")) {
        eventKey.removePrefix("habit_").substringBefore("_").toLongOrNull()
    } else null
    val habitDateIso = if (habitId != null) {
        eventKey.removePrefix("habit_${habitId}_").ifBlank { todayIso }
    } else todayIso

    if (habitId != null && habitDateIso == todayIso) {
        `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.autoCheckInLinkedPrograms(
            db = db,
            repo = repo,
            habitId = habitId,
            today = today,
            nowMillis = nowMs
        )
    }

    if (snap.variableRewardsEnabled && (habitId != null || eventKey.startsWith("focus_"))) {
        val entries = repo.getAllRewardLedgerEntries()
        val outcome = if (habitId != null) {
            VariableRewardEngine.evaluateForHabitCompletion(
                habitId = habitId,
                dateIso = habitDateIso,
                existingEntries = entries,
                unlockedAchievements = snap.variableRewardUnlockedAchievements,
                unlockedCosmetics = snap.variableRewardUnlockedCosmetics,
                dailyXpCap = snap.variableRewardDailyXpCap,
                nowMillis = nowMs,
                dailyRollLimit = snap.variableRewardDailyRollLimit
            )
        } else {
            VariableRewardEngine.evaluateForFocusCompletion(
                sessionToken = eventKey,
                dateIso = todayIso,
                existingEntries = entries,
                unlockedAchievements = snap.variableRewardUnlockedAchievements,
                unlockedCosmetics = snap.variableRewardUnlockedCosmetics,
                dailyXpCap = snap.variableRewardDailyXpCap,
                nowMillis = nowMs,
                dailyRollLimit = snap.variableRewardDailyRollLimit
            )
        }
        if (outcome != null) {
            repo.upsertRewardLedgerEntry(outcome.ledgerEntry)
            val nextAch = outcome.unlockedAchievement?.id?.let { snap.variableRewardUnlockedAchievements + it }
                ?: snap.variableRewardUnlockedAchievements
            val nextCos = if (outcome.temporaryCosmeticGrant == null) {
                outcome.unlockedCosmetic?.id?.let { snap.variableRewardUnlockedCosmetics + it }
                    ?: snap.variableRewardUnlockedCosmetics
            } else snap.variableRewardUnlockedCosmetics
            val tempGrant = outcome.temporaryCosmeticGrant
            val existingTemp = VariableRewardEngine.activeTemporaryCosmetics(snap.variableRewardTempCosmeticsJson, nowMs)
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
                        gamificationV2 = it.gamificationV2.copy(variableRewardTempCosmeticsJson = nextTempJson)
                    )
                }
            }
            _lastVariableRewardOutcome.value = outcome
        }
    }
    reconcilePersonalGrowthState()
}
internal suspend fun ExecutingViewModel.revokeGamificationEvent(eventKey: String) {
    if (eventKey.startsWith("habit_")) {
        val rest = eventKey.removePrefix("habit_")
        val habitId = rest.substringBefore("_").toLongOrNull()
        val dateIso = rest.substringAfter("_", "")
        if (habitId != null && dateIso.isNotBlank()) {
            val ledgerKey = VariableRewardEngine.ledgerKeyForHabitDate(habitId, dateIso)
            repo.revokeRewardLedgerByKey(ledgerKey)
        }
    }
    reconcilePersonalGrowthState()
}
internal fun ExecutingViewModel.dismissVariableRewardOutcome() {
    _lastVariableRewardOutcome.value = null
}
internal fun ExecutingViewModel.applyManualStreakFreeze(dateIso: String, habitId: Long? = null) {
    viewModelScope.launch {
        val snap = prefs.getSnapshot()
        if (!snap.streakFreezeEnabled) {
            _messages.tryEmit("Streak Freeze is disabled in Settings")
            return@launch
        }
        val currentEval = streakFreezeState.value
        val applied = StreakFreezeEngine.applyManualFreeze(
            targetDateIso = dateIso,
            currentTokens = snap.streakFreezeTokens,
            existingProtectedIsos = snap.streakRescuedDateIsos,
            existingHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson),
            eligibleDates = currentEval.eligibleManualRecoveryDates,
            targetHabitId = habitId,
            eligibleItems = currentEval.eligibleManualRecoveryItems,
            nowMillis = clock.nowMillis()
        )
        if (applied == null) {
            _messages.tryEmit("No eligible freeze token available for $dateIso")
        } else {
            val (nextTokens, nextProtected, nextHistory) = applied
            prefs.update {
                it.copy(
                    streakFreezeTokens = nextTokens,
                    streakRescuedDateIsos = nextProtected,
                    streakProtectionHistoryJson = StreakFreezeEngine.encodeHistory(nextHistory)
                )
            }
            val habitLabel = habitId?.let { id ->
                currentEval.eligibleManualRecoveryItems.firstOrNull { it.habitId == id }?.habitName
            }
            _messages.tryEmit(
                if (habitLabel != null) "Applied Streak Freeze to $habitLabel ($dateIso)"
                else "Applied Streak Freeze to $dateIso"
            )
        }
    }
}
internal fun ExecutingViewModel.completeCommitmentChallenge(challenge: CommitmentChallengeEntity) {
    viewModelScope.launch {
        repo.saveCommitment(CommitmentEngine.completeChallenge(challenge, clock.nowMillis()))
        _messages.tryEmit("Reset step completed")
    }
}
internal fun ExecutingViewModel.rescheduleCommitmentChallenge(challenge: CommitmentChallengeEntity) {
    viewModelScope.launch {
        repo.saveCommitment(CommitmentEngine.rescheduleChallenge(challenge, extraDays = 1, today = clock.today(), nowMillis = clock.nowMillis()))
        _messages.tryEmit("Reset step moved forward 1 day")
    }
}
internal fun ExecutingViewModel.dismissCommitmentChallenge(challenge: CommitmentChallengeEntity) {
    viewModelScope.launch {
        repo.saveCommitment(CommitmentEngine.dismissChallenge(challenge, clock.nowMillis()))
    }
}
internal fun ExecutingViewModel.startStreakRecoveryChallenge(missedDateIso: String, requiredCompletions: Int = 1) {
    viewModelScope.launch {
        val snap = prefs.getSnapshot()
        if (!snap.streakFreezeEnabled) {
            _messages.tryEmit("Streak Freeze & Recovery Challenges are disabled in Settings.")
            return@launch
        }
        val currentEval = streakFreezeState.value
        if (missedDateIso !in currentEval.eligibleManualRecoveryDates) {
            _messages.tryEmit("$missedDateIso is outside the active recovery window.")
            return@launch
        }
        val existing = StreakRecoveryChallengeEngine.decodeChallenges(snap.streakRecoveryChallengesJson)
        val candidate = currentEval.eligibleManualRecoveryItems.firstOrNull { it.dateIso == missedDateIso }
        val updated = StreakRecoveryChallengeEngine.createOptInChallenge(
            existing = existing,
            habitId = candidate?.habitId ?: 0L,
            habitName = candidate?.habitName ?: "Daily Execution",
            missedDateIso = missedDateIso,
            customTitle = "Complete $requiredCompletions genuine scheduled check-in${if (requiredCompletions == 1) "" else "s"}",
            targetSteps = requiredCompletions,
            nowMillis = clock.nowMillis()
        )
        if (updated == null) {
            _messages.tryEmit("Recovery challenge already active for $missedDateIso.")
            return@launch
        }
        prefs.update { cur ->
            cur.copy(
                gamificationV2 = cur.gamificationV2.copy(
                    streakRecoveryChallengesJson = StreakRecoveryChallengeEngine.encodeChallenges(updated)
                )
            )
        }
        _messages.tryEmit("Recovery challenge started for $missedDateIso — complete your focus goal to restore continuity.")
    }
}
internal fun ExecutingViewModel.setCommitmentAccountabilityConfig(habitId: Long, config: AccountabilityCommitmentConfig) {
    viewModelScope.launch {
        prefs.update { cur ->
            val map = CommitmentEngine.decodeConfigs(cur.commitmentAccountabilityConfigsJson).toMutableMap()
            map[habitId] = config.copy(habitId = habitId)
            cur.copy(
                gamificationV2 = cur.gamificationV2.copy(
                    commitmentAccountabilityConfigsJson = CommitmentEngine.encodeConfigs(map)
                )
            )
        }
        _messages.tryEmit("Accountability reminder saved.")
    }
}
internal fun ExecutingViewModel.startGuidedProgram(
    program: GuidedProgramDefinition,
    durationDays: Int,
    startDateIso: String,
    linkedHabitIds: List<Long>,
    targetScalePercent: Int
) {
    viewModelScope.launch {
        val enrollment = GuidedProgramEngine.startEnrollment(
            program = program,
            durationDays = durationDays,
            startDateIso = startDateIso,
            linkedHabitIds = linkedHabitIds,
            targetScalePercent = targetScalePercent,
            nowMillis = clock.nowMillis()
        )
        repo.upsertProgramEnrollment(enrollment)
        _messages.tryEmit("Started ${program.title}")
    }
}
internal fun ExecutingViewModel.updateGuidedProgramEnrollment(enrollment: GuidedProgramEnrollmentEntity) {
    viewModelScope.launch {
        repo.upsertProgramEnrollment(enrollment)
        if (enrollment.status == GuidedProgramEngine.STATUS_COMPLETED) {
            `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.recordProgramCompletionReward(
                repo = repo,
                programId = enrollment.programId,
                enrollmentId = enrollment.id,
                dateIso = clock.today().toString(),
                nowMillis = clock.nowMillis()
            )
        }
    }
}
internal suspend fun ExecutingViewModel.saveVoiceAttachmentFromTempFile(
    journalEntryId: Long,
    dateIso: String,
    tempFile: java.io.File,
    durationMs: Long,
    title: String
): Long = withContext(Dispatchers.IO) {
    val snap = prefs.getSnapshot()
    val committed = VoiceJournalStorage.commitTempRecording(
        context = app,
        tempFile = tempFile,
        encryptAtRest = snap.voiceJournalEncryptFiles || snap.appLockEnabled
    ) ?: return@withContext -1L
    val (relPath, isEnc) = committed
    val sizeBytes = VoiceJournalStorage.resolveAudioFile(app, relPath)?.length() ?: 0L
    val now = clock.nowMillis()
    repo.addVoiceAttachment(
        VoiceJournalAttachmentEntity(
            journalEntryId = journalEntryId,
            dateIso = dateIso,
            title = title.ifBlank { "Voice Note" },
            relativePath = relPath,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            isEncryptedFile = isEnc,
            createdAtMillis = now,
            updatedAtMillis = now
        )
    )
}
internal fun ExecutingViewModel.renameVoiceAttachmentById(attachmentId: Long, newTitle: String) {
    viewModelScope.launch {
        val att = voiceAttachments.value.firstOrNull { it.id == attachmentId } ?: return@launch
        repo.updateVoiceAttachment(
            att.copy(
                title = newTitle.trim().ifBlank { "Voice Note" },
                updatedAtMillis = clock.nowMillis()
            )
        )
    }
}
internal fun ExecutingViewModel.deleteVoiceAttachment(attachment: VoiceJournalAttachmentEntity) {
    viewModelScope.launch {
        repo.deleteVoiceAttachment(attachment.id)
    }
}
internal fun ExecutingViewModel.undoDeleteVoiceAttachment(attachment: VoiceJournalAttachmentEntity) {
    viewModelScope.launch {
        repo.addVoiceAttachment(attachment)
    }
}
internal suspend fun ExecutingViewModel.runMarkdownFolderExport(
    treeUri: Uri,
    scope: MarkdownExportScope,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    singleEntryId: Long?
): MarkdownSafWriteOutcome = withContext(Dispatchers.IO) {
    val snap = prefs.getSnapshot()
    val dataset = MarkdownExportDataset(
        habits = allHabits.value,
        logs = allLogs.value,
        tasks = allTasks.value,
        focusSessions = focusSessions.value,
        journalEntries = journalEntries.value,
        voiceAttachments = voiceAttachments.value,
        reviews = reviews.value,
        executionStreak = executionStreak.value,
        protectionHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson)
    )
    val docs = MarkdownExportEngine.generateDocuments(
        scope = scope,
        dataset = dataset,
        options = MarkdownExportOptions(
            includeFrontmatter = snap.markdownIncludeFrontmatter,
            includeAudioLinks = snap.markdownIncludeAudioLinks,
            firstDayOfWeek = snap.resolvedFirstDayOfWeek()
        ),
        targetDate = clock.today(),
        rangeStart = rangeStart,
        rangeEnd = rangeEnd,
        singleEntryId = singleEntryId
    )
    val outcome = MarkdownSafStorage.writeDocumentsToSafTree(
        context = app,
        treeUri = treeUri,
        documents = docs,
        existingManifestJson = snap.markdownManifestJson
    )
    if (outcome is MarkdownSafWriteOutcome.Success) {
        prefs.update {
            it.copy(
                markdownManifestJson = outcome.updatedManifestJson,
                lastMarkdownExportMillis = clock.nowMillis()
            )
        }
    }
    outcome
}
internal suspend fun ExecutingViewModel.generateSingleMarkdownPayload(
    scope: MarkdownExportScope,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    singleEntryId: Long?
): Pair<String, String>? = withContext(Dispatchers.IO) {
    val snap = prefs.getSnapshot()
    val dataset = MarkdownExportDataset(
        habits = allHabits.value,
        logs = allLogs.value,
        tasks = allTasks.value,
        focusSessions = focusSessions.value,
        journalEntries = journalEntries.value,
        voiceAttachments = voiceAttachments.value,
        reviews = reviews.value,
        executionStreak = executionStreak.value,
        protectionHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson)
    )
    val docs = MarkdownExportEngine.generateDocuments(
        scope = scope,
        dataset = dataset,
        options = MarkdownExportOptions(
            includeFrontmatter = snap.markdownIncludeFrontmatter,
            includeAudioLinks = false,
            firstDayOfWeek = snap.resolvedFirstDayOfWeek()
        ),
        targetDate = clock.today(),
        rangeStart = rangeStart,
        rangeEnd = rangeEnd,
        singleEntryId = singleEntryId
    )
    if (docs.isEmpty()) return@withContext null
    val fileName = if (docs.size == 1) docs.first().fileName else "EXECUTING_${scope.name.lowercase()}_${clock.today()}.md"
    val combined = docs.joinToString("\n\n---\n\n") { it.content }
    fileName to combined
}
internal fun ExecutingViewModel.loadLibraryCatalogIfNeeded() {
    if (_bookCatalog.value.isNotEmpty()) return
    viewModelScope.launch {
        val loaded = runCatching { app.libraryCatalog.getCatalog() }.getOrDefault(emptyList())
        if (loaded.isNotEmpty()) {
            _bookCatalog.value = loaded
        }
    }
}
internal suspend fun ExecutingViewModel.loadBookContent(bookId: String): BookContent? =
    app.libraryCatalog.getBook(bookId)

fun toggleBookFavourite(bookId: String) {
    viewModelScope.launch {
        repo.toggleBookFavourite(bookId)
    }
}
internal fun ExecutingViewModel.markBookOpened(bookId: String, contentVersion: Int) {
    viewModelScope.launch {
        val defaultDepth = prefs.getSnapshot().readerDefaultDepth
        repo.markBookOpened(bookId, contentVersion, defaultDepth)
    }
}
internal fun ExecutingViewModel.setBookReadingDepth(bookId: String, depth: ReadingDepth) {
    viewModelScope.launch {
        repo.setBookReadingDepth(bookId, depth.name)
    }
}
internal fun ExecutingViewModel.saveBookAnchor(
    bookId: String,
    sectionId: String,
    paragraphIndex: Int,
    charOffset: Int,
    progressPercent: Float,
    contentVersion: Int,
    depth: ReadingDepth
) {
    viewModelScope.launch {
        repo.saveBookAnchor(
            bookId = bookId,
            sectionId = sectionId,
            paragraphIndex = paragraphIndex,
            charOffset = charOffset,
            progressPercent = progressPercent,
            contentVersion = contentVersion,
            readingDepth = depth.name
        )
    }
}
internal fun ExecutingViewModel.setBookCompletedExplicit(bookId: String, completed: Boolean) {
    viewModelScope.launch {
        repo.setBookCompletedExplicit(bookId, completed)
        _messages.tryEmit(if (completed) "Marked as completed" else "Marked in progress")
    }
}
