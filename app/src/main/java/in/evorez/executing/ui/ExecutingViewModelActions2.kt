package `in`.evorez.executing.ui
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusSessionPhase
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.focus.FocusTileService
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.routines.GuidedRoutineForegroundService
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.hideDailyQuotes() {
    viewModelScope.launch {
        prefs.update { it.copy(showDailyQuotes = false) }
        _messages.tryEmit("Daily quotes hidden (re-enable in Settings)")
    }
}
internal fun ExecutingViewModel.deleteRoutine(routineId: Long) {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val snap = prefs.getSnapshot()
            val active = GuidedRoutineEngine.decodeState(snap.guidedRoutineStateJson)
            if (active != null && active.routineId == routineId) {
                prefs.update { it.copy(guidedRoutineStateJson = "") }
                GuidedRoutineForegroundService.stop(app)
            }
        }
        repo.deleteRoutine(routineId)
        _messages.tryEmit("Routine deleted")
    }
}
internal fun ExecutingViewModel.saveGoal(goal: GoalEntity, milestoneTitles: List<String>? = null) {
    viewModelScope.launch {
        repo.saveGoal(goal, milestoneTitles)
        _messages.tryEmit("Goal saved")
    }
}
internal fun ExecutingViewModel.addMilestone(goalId: Long, title: String) {
    viewModelScope.launch { repo.addMilestone(goalId, title) }
}
internal fun ExecutingViewModel.toggleMilestone(milestone: MilestoneEntity) {
    viewModelScope.launch { repo.toggleMilestone(milestone) }
}
internal fun ExecutingViewModel.deleteMilestone(id: Long) {
    viewModelScope.launch { repo.deleteMilestone(id) }
}
internal fun ExecutingViewModel.deleteGoal(id: Long) {
    viewModelScope.launch {
        repo.deleteGoal(id)
        _messages.tryEmit("Goal deleted")
    }
}
internal fun ExecutingViewModel.saveTask(task: TaskEntity) {
    viewModelScope.launch {
        val result = saveTaskGuarded(task)
        if (result.isFailure) {
            _messages.tryEmit(
                result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not save task. Please try again."
            )
        }
    }
}
internal suspend fun ExecutingViewModel.saveTaskGuarded(task: TaskEntity): Result<Long> {
    val highest = currentHighestObservedDate()
    return try {
        val id = mutationMutex.withLock {
            val previous = if (task.id != 0L) db.taskDao().getTask(task.id) else null
            val savedId = withContext(Dispatchers.IO) {
                repo.saveTask(task, highestObservedDate = highest)
            }
            if (previous != null && (previous.dateIso != task.dateIso || task.isCompleted)) {
                prefs.update {
                    it.copy(
                        skippedTaskKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore
                            .removeTaskKeys(it.skippedTaskKeys, task.id)
                    )
                }
            }
            refreshWidgets(WidgetRefreshDomain.TASKS)
            savedId
        }
        Result.success(id)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}
internal fun ExecutingViewModel.toggleTask(task: TaskEntity) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "task_toggle_${task.id}"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val fresh = db.taskDao().getTask(task.id) ?: task
                val outcome = repo.toggleTaskGuarded(fresh, highest)
                if (!outcome.allowed) {
                    emitBlockReason(outcome.reason)
                } else {
                    val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                    val hadSkipKey = !fresh.isCompleted && skipKey in settings.value.skippedTaskKeys
                    if (hadSkipKey) {
                        prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                    }
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshWidgets(WidgetRefreshDomain.TASKS)
                    val gKey = "task_${fresh.id}_${fresh.dateIso}"
                    if (fresh.isCompleted) {
                        revokeGamificationEvent(gKey)
                    } else {
                        onCompletionGamificationEvent(gKey)
                    }
                    reconcilePersonalGrowthState()
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = if (!fresh.isCompleted) "Completed: ${fresh.title}" else "Marked incomplete: ${fresh.title}",
                            dateIso = fresh.dateIso,
                            previousTask = fresh,
                            skipKeyDeltaAdd = if (hadSkipKey) skipKey else null,
                            gamificationEventKey = if (!fresh.isCompleted) gKey else null
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not update task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}
internal fun ExecutingViewModel.swipeCompleteTask(task: TaskEntity) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "task_swipe_${task.id}_${task.dateIso}"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val fresh = db.taskDao().getTask(task.id) ?: task
                if (fresh.isCompleted) return@withLock

                val outcome = repo.toggleTaskGuarded(fresh, highest)
                if (!outcome.allowed) {
                    emitBlockReason(outcome.reason)
                } else {
                    val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                    val hadSkipKey = skipKey in settings.value.skippedTaskKeys
                    if (hadSkipKey) {
                        prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                    }
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshWidgets(WidgetRefreshDomain.TASKS)
                    val gKey = "task_${fresh.id}_${fresh.dateIso}"
                    onCompletionGamificationEvent(gKey)
                    reconcilePersonalGrowthState()
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Completed: ${fresh.title}",
                            dateIso = fresh.dateIso,
                            previousTask = fresh,
                            skipKeyDeltaAdd = if (hadSkipKey) skipKey else null,
                            gamificationEventKey = gKey
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not complete task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}
internal fun ExecutingViewModel.swipeSkipTask(task: TaskEntity) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "task_swipe_${task.id}_${task.dateIso}"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val fresh = db.taskDao().getTask(task.id) ?: task
                val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                val curSkipped = settings.value.skippedTaskKeys
                if (!fresh.isCompleted && skipKey in curSkipped) return@withLock

                var previousTaskForUndo: TaskEntity? = null
                if (fresh.isCompleted) {
                    val outcome = repo.toggleTaskGuarded(fresh, highest)
                    if (!outcome.allowed) {
                        emitBlockReason(outcome.reason)
                        return@withLock
                    }
                    previousTaskForUndo = fresh
                }

                prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys + skipKey) }
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshWidgets(WidgetRefreshDomain.TASKS)
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Skipped: ${fresh.title}",
                        dateIso = fresh.dateIso,
                        previousTask = previousTaskForUndo,
                        skipKeyDeltaRemove = skipKey
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not skip task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}
internal fun ExecutingViewModel.unskipTask(task: TaskEntity) {
    val key = "task_unskip_${task.id}_${task.dateIso}"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val fresh = db.taskDao().getTask(task.id) ?: task
                val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                if (skipKey !in settings.value.skippedTaskKeys) return@withLock
                prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                refreshWidgets(WidgetRefreshDomain.TASKS)
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Restored: ${fresh.title}",
                        dateIso = fresh.dateIso,
                        skipKeyDeltaAdd = skipKey
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not restore task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}
internal fun ExecutingViewModel.togglePlannerBlock(block: PlannerBlockEntity) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(block.dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "block_toggle_${block.id}"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val outcome = repo.togglePlannerBlockGuarded(block, highest)
                if (!outcome.allowed) {
                    emitBlockReason(outcome.reason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshWidgets(WidgetRefreshDomain.PLANNER)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = if (!block.isCompleted) "Completed block: ${block.title}" else "Reopened block: ${block.title}",
                            dateIso = block.dateIso,
                            previousBlock = block
                        )
                    )
                }
            }
        } finally {
            activeActionKeys.remove(key)
        }
    }
}
internal fun ExecutingViewModel.dismissSmartNextAction(key: String) {
    val todayIso = clock.today().toString()
    viewModelScope.launch {
        prefs.update { s ->
            val existing = if (s.dismissedNextActionDateIso == todayIso) s.dismissedNextActionKeys else emptySet()
            s.copy(
                dismissedNextActionDateIso = todayIso,
                dismissedNextActionKeys = existing + key
            )
        }
    }
}
internal fun ExecutingViewModel.rolloverDayClosingSelection(
    onceHabitIds: List<Long>,
    taskIds: List<Long>,
    targetDateIso: String
) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.rolloverDayClosingSelection(onceHabitIds, taskIds, targetDateIso)
            if (taskIds.isNotEmpty()) {
                prefs.update { current ->
                    var nextKeys = current.skippedTaskKeys
                    taskIds.distinct().forEach { tid ->
                        nextKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.removeTaskKeys(nextKeys, tid)
                    }
                    current.copy(skippedTaskKeys = nextKeys)
                }
            }
        }
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = buildSet {
                    if (onceHabitIds.isNotEmpty()) add(WidgetRefreshDomain.HABITS)
                    if (taskIds.isNotEmpty()) add(WidgetRefreshDomain.TASKS)
                },
                reminderHabitIds = onceHabitIds.toSet()
            )
        )
        val total = onceHabitIds.distinct().size + taskIds.distinct().size
        if (total > 0) {
            _messages.tryEmit("Moved $total item${if (total == 1) "" else "s"} to tomorrow")
        }
    }
}
internal fun ExecutingViewModel.saveTomorrowTopThree(tomorrowIso: String, titles: List<String>, replaceExisting: Boolean = false) {
    viewModelScope.launch {
        repo.saveTomorrowTopThree(tomorrowIso, titles, replaceExisting)
        refreshWidgets(WidgetRefreshDomain.TASKS)
        _messages.tryEmit("Tomorrow's Top 3 updated")
    }
}
internal fun ExecutingViewModel.markDayClosingCompleted(dateIso: String = clock.today().toString()) {
    viewModelScope.launch {
        prefs.update { it.copy(dayClosingCompletedDateIso = dateIso) }
    }
}
internal fun ExecutingViewModel.deleteTask(taskId: Long) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.deleteTask(taskId)
            prefs.update {
                it.copy(
                    skippedTaskKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore
                        .removeTaskKeys(it.skippedTaskKeys, taskId)
                )
            }
        }
        refreshWidgets(WidgetRefreshDomain.TASKS)
    }
}
internal fun ExecutingViewModel.rolloverTasks(taskIds: List<Long>, targetDateIso: String) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.rolloverTasks(taskIds, targetDateIso)
            if (taskIds.isNotEmpty()) {
                prefs.update { current ->
                    var nextKeys = current.skippedTaskKeys
                    taskIds.distinct().forEach { tid ->
                        nextKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.removeTaskKeys(nextKeys, tid)
                    }
                    current.copy(skippedTaskKeys = nextKeys)
                }
            }
        }
        refreshWidgets(WidgetRefreshDomain.TASKS)
        _messages.tryEmit("Moved ${taskIds.size} tasks to $targetDateIso")
    }
}
internal fun ExecutingViewModel.savePlannerBlock(block: PlannerBlockEntity) {
    viewModelScope.launch {
        val result = savePlannerBlockGuarded(block)
        if (result.isFailure) {
            _messages.tryEmit(
                result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not save time block. Please try again."
            )
        }
    }
}
internal suspend fun ExecutingViewModel.savePlannerBlockGuarded(block: PlannerBlockEntity): Result<Long> {
    val highest = currentHighestObservedDate()
    return try {
        val id = mutationMutex.withLock {
            withContext(Dispatchers.IO) {
                repo.savePlannerBlock(block, highestObservedDate = highest)
            }.also {
                refreshWidgets(WidgetRefreshDomain.PLANNER)
            }
        }
        Result.success(id)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}
internal fun ExecutingViewModel.deletePlannerBlock(id: Long) {
    viewModelScope.launch {
        repo.deletePlannerBlock(id)
        refreshWidgets(WidgetRefreshDomain.PLANNER)
    }
}
internal suspend fun ExecutingViewModel.saveJournalEntryImmediate(entry: JournalEntryEntity): Long {
    return repo.saveJournalEntry(entry)
}
internal fun ExecutingViewModel.deleteJournalEntry(id: Long) {
    viewModelScope.launch {
        val attachments = repo.getVoiceAttachmentsForJournal(id)
        attachments.forEach { att ->
            VoiceJournalStorage.deleteAttachmentFile(app, att.relativePath)
        }
        diaryAttachments.value.filter { it.journalEntryId == id }.forEach { att ->
            `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, att.relativePath)
        }
        repo.deleteJournalEntry(id)
        _messages.tryEmit("Journal entry deleted")
    }
}
internal fun ExecutingViewModel.saveDailyDebrief(
    dateIso: String,
    wentWell: String,
    struggled: String,
    learned: String,
    improveTomorrow: String,
    moodLevel: Int?,
    onSaved: () -> Unit = {}
) {
    viewModelScope.launch {
        repo.saveDailyDebrief(dateIso, wentWell, struggled, learned, improveTomorrow, moodLevel)
        if (moodLevel != null) {
            val moodTracker = trackers.value.firstOrNull { it.key == "mood" }
            if (moodTracker != null) {
                repo.logTrackerValue(moodTracker.id, dateIso, moodLevel.toDouble())
            }
        }
        _messages.tryEmit("Daily debrief saved to Journal")
        onSaved()
    }
}
internal fun ExecutingViewModel.setTrackerEnabled(tracker: PersonalTrackerEntity, enabled: Boolean) {
    viewModelScope.launch { repo.setTrackerEnabled(tracker, enabled) }
}
internal fun ExecutingViewModel.saveCustomTracker(tracker: PersonalTrackerEntity) {
    viewModelScope.launch {
        repo.saveCustomTracker(tracker)
        _messages.tryEmit("Tracker saved")
    }
}
internal fun ExecutingViewModel.deleteCustomTracker(id: Long) {
    viewModelScope.launch { repo.deleteCustomTracker(id) }
}
internal fun ExecutingViewModel.logTrackerValue(trackerId: Long, dateIso: String, value: Double, note: String = "") {
    viewModelScope.launch {
        logTrackerValueAwait(trackerId, dateIso, value, note)
    }
}
internal suspend fun ExecutingViewModel.logTrackerValueAwait(
    trackerId: Long,
    dateIso: String,
    value: Double,
    note: String = ""
): String? {
    val key = "tracker_log_${trackerId}_$dateIso"
    if (!activeActionKeys.add(key)) return null
    return try {
        mutationMutex.withLock {
            val highest = currentHighestObservedDate()
            val cupMl = settings.value.waterCupSizeMl
            val outcome = repo.logTrackerValueWithLinkedHabits(
                trackerId = trackerId,
                dateIso = dateIso,
                value = value,
                note = note,
                highestObservedDate = highest,
                waterCupSizeMl = cupMl
            )
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
                blockReasonMessage(outcome.blockReason) ?: "Could not save tracker log"
            } else {
                refreshWidgets(WidgetRefreshDomain.TRACKERS)
                val t = trackers.value.firstOrNull { it.id == trackerId }
                val label = t?.let {
                    "${it.name}: ${LinkedTrackerEngine.formatQuantity(value, it.unit)}"
                } ?: "Tracker updated"
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = label,
                        dateIso = dateIso,
                        trackerOutcome = outcome
                    )
                )
                null
            }
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        val msg = "Could not save tracker log. Please try again."
        _messages.tryEmit(msg)
        msg
    } finally {
        activeActionKeys.remove(key)
    }
}
internal fun ExecutingViewModel.deleteTrackerLog(trackerId: Long, dateIso: String) {
    viewModelScope.launch {
        mutationMutex.withLock {
            val highest = currentHighestObservedDate()
            val outcome = repo.deleteTrackerLogWithLinkedHabits(trackerId, dateIso, highest)
            if (outcome.applied) {
                refreshWidgets(WidgetRefreshDomain.TRACKERS)
                val t = trackers.value.firstOrNull { it.id == trackerId }
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Cleared ${t?.name ?: "tracker"} record",
                        dateIso = dateIso,
                        trackerOutcome = outcome
                    )
                )
            }
        }
    }
}
internal fun ExecutingViewModel.updateTrackerTarget(tracker: PersonalTrackerEntity, dailyTarget: Double?) {
    viewModelScope.launch {
        repo.updateTracker(tracker.copy(dailyTarget = dailyTarget))
        _messages.tryEmit("Target updated")
    }
}
internal fun ExecutingViewModel.incrementTrackerQuickly(trackerId: Long, dateIso: String, delta: Double, clampToScale: Boolean = true) {
    viewModelScope.launch {
        mutationMutex.withLock {
            val highest = currentHighestObservedDate()
            val cupMl = settings.value.waterCupSizeMl
            val outcome = repo.incrementTrackerValueWithLinkedHabits(
                trackerId = trackerId,
                dateIso = dateIso,
                delta = delta,
                clampToScale = clampToScale,
                highestObservedDate = highest,
                waterCupSizeMl = cupMl
            )
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
            } else {
                refreshWidgets(WidgetRefreshDomain.TRACKERS)
                val t = trackers.value.firstOrNull { it.id == trackerId }
                val label = t?.let {
                    "${it.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newTrackerValue, it.unit)}"
                } ?: "Tracker updated"
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = label,
                        dateIso = dateIso,
                        trackerOutcome = outcome
                    )
                )
            }
        }
    }
}
internal fun ExecutingViewModel.quickLogWater(deltaLitres: Double? = null) {
    viewModelScope.launch {
        mutationMutex.withLock {
            val water = trackers.value.firstOrNull { it.key == "water" } ?: return@launch
            val cupMl = settings.value.waterCupSizeMl
            val step = deltaLitres ?: LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, cupMl)
            val todayIso = clock.today().toString()
            val highest = currentHighestObservedDate()
            val outcome = repo.incrementTrackerValueWithLinkedHabits(
                trackerId = water.id,
                dateIso = todayIso,
                delta = step,
                clampToScale = true,
                highestObservedDate = highest,
                waterCupSizeMl = cupMl
            )
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
            } else {
                refreshWidgets(WidgetRefreshDomain.TRACKERS)
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "${water.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newTrackerValue, water.unit)}",
                        dateIso = todayIso,
                        trackerOutcome = outcome
                    )
                )
            }
        }
    }
}
internal fun ExecutingViewModel.ensureFocusRecoveryOnStart() {
    viewModelScope.launch {
        FocusSessionCoordinator.recoverOnStart(app)
        GuidedRoutineEngine.sessionMutex.withLock {
            val snap = prefs.getSnapshot()
            if (snap.guidedRoutineStateJson.isNotBlank()) {
                val decoded = GuidedRoutineEngine.decodeState(snap.guidedRoutineStateJson)
                val todayIso = clock.today().toString()
                val isValidRoutine = decoded != null &&
                    decoded.dateIso == todayIso &&
                    db.routineDao().getRoutine(decoded.routineId) != null
                if (decoded != null && isValidRoutine) {
                    val recovered = GuidedRoutineEngine.recoverOnProcessOrReboot(
                        state = decoded,
                        elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                        wallClockMs = System.currentTimeMillis()
                    )
                    prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(recovered)) }
                    GuidedRoutineForegroundService.sync(app, recovered, prefs.getSnapshot())
                } else {
                    prefs.update { it.copy(guidedRoutineStateJson = "") }
                    GuidedRoutineForegroundService.stop(app)
                }
            }
        }
        val snap = prefs.getSnapshot()
        val limits = FocusStoreCodec.decodeAppLimits(snap.focusAppLimitsJson)
        val hasLimits = snap.focusProtectionEnabled && limits.any { it.enabled && !it.paused }
        val hasUsage = FocusCapabilities.hasUsageStatsPermission(app)
        FocusUsageSyncWorker.syncSchedule(app, hasLimits && hasUsage)
    }
}
internal fun ExecutingViewModel.syncFocusUsageSnapshot() {
    viewModelScope.launch {
        if (FocusCapabilities.hasUsageStatsPermission(app)) {
            FocusCapabilities.syncTodayUsageToPreferences(app, prefs)
        }
    }
}
internal fun ExecutingViewModel.clearFocusDistractionStats() {
    viewModelScope.launch {
        prefs.update {
            it.copy(
                focusDailyUsageHistoryJson = "",
                focusInterruptionsJson = ""
            )
        }
        _messages.tryEmit("Local distraction statistics cleared")
    }
}
internal fun ExecutingViewModel.selectFocusProfile(profile: FocusProfile) {
    viewModelScope.launch {
        val cur = prefs.getSnapshot()
        if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
            prefs.update {
                it.copy(
                    activeFocusProfileId = profile.id,
                    activeFocusBlockerMode = profile.blockerMode.name,
                    activeFocusAmbientSound = profile.ambientSound.name,
                    activeFocusAmbientVolume = profile.ambientVolume
                )
            }
        } else {
            val plannedSec = if (profile.mode == FocusModeType.STOPWATCH) 0 else profile.durationMinutes * 60
            prefs.update {
                it.copy(
                    activeFocusProfileId = profile.id,
                    activeFocusMode = profile.mode.name,
                    activeFocusPhase = FocusSessionPhase.WORK.name,
                    activeFocusPlannedSeconds = plannedSec,
                    activeFocusCycleIndex = 1,
                    activeFocusCyclesTotal = profile.cyclesBeforeLongBreak,
                    activeFocusAutoStartBreak = profile.autoStartBreaks,
                    activeFocusAutoStartNext = profile.autoStartNextSession,
                    activeFocusBlockerMode = profile.blockerMode.name,
                    activeFocusAmbientSound = profile.ambientSound.name,
                    activeFocusAmbientVolume = profile.ambientVolume,
                    defaultPomodoroWorkMin = profile.durationMinutes.coerceIn(5, 180),
                    defaultShortBreakMin = profile.shortBreakMinutes.coerceIn(1, 60),
                    defaultLongBreakMin = profile.longBreakMinutes.coerceIn(5, 90)
                )
            }
        }
        FocusTileService.requestRefresh(app)
    }
}
internal fun ExecutingViewModel.setDefaultFocusProfile(profileId: String) {
    viewModelScope.launch {
        val clean = profileId.trim().ifBlank { "deep_work" }
        prefs.update { it.copy(focusDefaultProfileId = clean) }
        FocusTileService.requestRefresh(app)
        _messages.tryEmit("Default Focus profile updated")
    }
}
