package `in`.evorez.executing.ui
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.PlayBillingEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.WelcomeBackAction
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.display.LauncherIconVariant
import `in`.evorez.executing.platform.export.MarkdownExportWorker
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.inbox.InboxTileService
import `in`.evorez.executing.platform.routines.GuidedRoutineForegroundService
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.ui.screens.onboarding.OnboardingHabitPreset
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.updateSmartPasteDraft(draft: SmartPasteDraft?) {
    _smartPasteDraft.value = draft
}
internal fun ExecutingViewModel.onGenuineForegroundVisit(isUnlocked: Boolean) {
    if (!isUnlocked) return
    viewModelScope.launch {
        val snap = prefs.getSnapshot()
        if (!snap.onboardingCompleted) return@launch
        val nowMs = System.currentTimeMillis()
        val suggestion = ComebackEngine.evaluateWelcomeBack(
            lastForegroundVisitEpochMs = snap.lastForegroundVisitEpochMs,
            nowEpochMs = nowMs,
            activeHabits = activeHabits.value,
            allLogs = allLogs.value,
            welcomeBackEnabled = snap.welcomeBackEnabled,
            promptedInactivityKey = snap.welcomeBackPromptedInactivityKey
        )
        if (suggestion != null && _welcomeBackSuggestion.value == null) {
            _welcomeBackSuggestion.value = suggestion
        }
        prefs.update { it.copy(lastForegroundVisitEpochMs = nowMs) }
        reconcilePersonalGrowthState()
    }
}
internal fun ExecutingViewModel.resolveWelcomeBack(
    action: WelcomeBackAction,
    approvedSkipHabitIds: Set<Long> = emptySet()
) {
    val current = _welcomeBackSuggestion.value ?: return
    _welcomeBackSuggestion.value = null
    viewModelScope.launch {
        prefs.update { cur ->
            cur.copy(welcomeBackPromptedInactivityKey = current.inactivityKey)
        }
        if (action == WelcomeBackAction.FRESH_START) {
            val allowedIds = current.simplifyCandidateHabitIds.toSet()
            val explicitToSkip = approvedSkipHabitIds.intersect(allowedIds)
            if (explicitToSkip.isNotEmpty()) {
                val todayIso = clock.today().toString()
                val highest = currentHighestObservedDate()
                val cupMl = settings.value.waterCupSizeMl
                mutationMutex.withLock {
                    explicitToSkip.forEach { hid ->
                        repo.setHabitExplicitStateGuarded(
                            habitId = hid,
                            dateIso = todayIso,
                            state = HabitDayState.INTENTIONALLY_SKIPPED,
                            value = 0.0,
                            highestObservedDate = highest,
                            waterCupSizeMl = cupMl
                        )
                    }
                }
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                        reminderHabitIds = explicitToSkip
                    )
                )
                _messages.tryEmit("Approved Fresh Start: ${explicitToSkip.size} habit(s) paused for today only — all history preserved")
            } else {
                _messages.tryEmit("Fresh Start active — all schedules, streaks & history preserved")
            }
        }
    }
}
internal fun ExecutingViewModel.markRankCelebrationPresented(rank: DisciplineRank) {
    viewModelScope.launch {
        prefs.markRanksCelebrated(setOf(rank.id))
        prefs.update { cur ->
            if (cur.pendingInitiationCelebrationRankId == rank.id) {
                cur.copy(gamificationV2 = cur.gamificationV2.copy(pendingInitiationCelebrationRankId = ""))
            } else cur
        }
    }
}
internal fun ExecutingViewModel.dismissRankCelebration() {
    val current = _pendingRankCelebrationQueue.value
    val dismissed = current.firstOrNull()
    if (dismissed != null) {
        _pendingRankCelebrationQueue.value = current.drop(1)
        markRankCelebrationPresented(dismissed)
    }
}
internal fun ExecutingViewModel.setFeaturedBadgeRank(rank: DisciplineRank?) {
    viewModelScope.launch {
        if (rank == null || rank == DisciplineRank.UNRANKED) {
            prefs.setFeaturedBadgeRankId("")
            _messages.tryEmit("Featured profile badge reset to your highest earned rank.")
            return@launch
        }
        val isUnlocked = _rankingState.value.unlockedBadges.any { it.rank == rank }
        if (!isUnlocked) {
            _messages.tryEmit("Unlock ${rank.title} (${rank.requiredDays}d) before featuring this badge.")
            return@launch
        }
        prefs.setFeaturedBadgeRankId(rank.id)
        _messages.tryEmit("${rank.title} equipped as featured profile badge.")
    }
}
internal fun ExecutingViewModel.setMaxAuraEnabled(enabled: Boolean) {
    viewModelScope.launch {
        if (!rewardsSnapshot.value.hasMaxAuraHolderCosmetic) {
            _messages.tryEmit("Earn 365 genuine qualifying days to unlock Max Aura.")
            return@launch
        }
        prefs.setMaxAuraEnabled(enabled)
        _messages.tryEmit(if (enabled) "Max Aura visual treatment enabled." else "Max Aura visual treatment paused.")
    }
}
internal fun ExecutingViewModel.claimReward(rewardId: String, claimAsAlternative: Boolean = false) {
    viewModelScope.launch {
        val snap = prefs.getSnapshot()
        val consumed = snap.consumedRewardClaims
        val nowMs = clock.nowMillis()
        val result = withContext(Dispatchers.IO) {
            repo.claimTemporaryPremiumReward(
                rewardId = rewardId,
                consumedRewardClaims = consumed,
                billingSnapshot = BillingEntitlementBridge.snapshot.value,
                featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
                entitlementAuthority = PlayBillingEntitlementAuthority,
                verificationProvider = ProductionRewardVerificationProvider,
                localEditionPass = snap.parsedLocalTemporaryEditionPass(),
                claimAsAlternative = claimAsAlternative,
                onClaimConsumed = { claimedId -> prefs.recordConsumedRewardClaim(claimedId) }
            )
        }
        when (result) {
            is RewardClaimResult.PendingVerification ->
                _messages.tryEmit("Reward claim submitted and awaiting server verification.")
            is RewardClaimResult.Activated -> {
                val def = RewardRegistry.findById(rewardId)
                val pass = if (def != null && def.grantedEdition != null) {
                    TemporaryEditionPassEngine.activatePass(
                        definition = def,
                        currentEdition = snap.appEdition,
                        nowMillis = nowMs
                    )
                } else null
                if (pass != null) {
                    prefs.update { cur ->
                        cur.copy(
                            appEdition = pass.grantedEdition,
                            gamificationV2 = cur.gamificationV2.copy(
                                localTemporaryEditionPassJson = EntitlementResolver.encodeEditionPass(pass)
                            )
                        )
                    }
                    if (snap.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key) {
                        LauncherIconManager.applyIconVariant(app, snap.launcherIconKey, pass.grantedEdition)
                    }
                    _messages.tryEmit("${pass.grantedEdition.label} Edition unlocked for ${def?.durationHours ?: 24}h.")
                } else {
                    _messages.tryEmit("Temporary Premium reward activated.")
                }
            }
            is RewardClaimResult.ActivatedAlternative -> {
                prefs.update { cur ->
                    cur.copy(
                        gamificationV2 = cur.gamificationV2.copy(
                            unlockedAlternativeCosmeticIds = cur.unlockedAlternativeCosmeticIds + result.cosmetic.cosmeticId
                        )
                    )
                }
                _messages.tryEmit("Unlocked ${result.cosmetic.title} in your Rewards Vault.")
            }
            is RewardClaimResult.PreservedDueToActiveEntitlement ->
                _messages.tryEmit("Reward preserved while ${result.activeTier.displayName} is active.")
            is RewardClaimResult.AlreadyClaimed ->
                _messages.tryEmit("This reward has already been claimed.")
            is RewardClaimResult.NotEarned ->
                _messages.tryEmit("Complete the required milestone before claiming this reward.")
            is RewardClaimResult.AutoUnlockedNotManuallyClaimable ->
                _messages.tryEmit("Badges and permanent cosmetics unlock automatically.")
            is RewardClaimResult.Rejected ->
                _messages.tryEmit(result.reason)
        }
    }
}
internal fun ExecutingViewModel.startEntitlementResolution() {
    viewModelScope.launch {
        combine(
            rewardRecords,
            settings,
            currentDate,
            _nowMillis
        ) { records, currentSettings, _, nowMs ->
            Triple(records, currentSettings.parsedLocalTemporaryEditionPass(), nowMs)
        }.collect { (records, localPass, nowMs) ->
            // Billing snapshot + verified Play authority come from the manager defaults, so a
            // purchase reported by PlayBillingGateway survives every recompute (rewards included).
            EntitlementManager.recompute(
                rewardRecords = records,
                nowMillis = nowMs,
                localEditionPass = localPass
            )
        }
    }
}
internal fun ExecutingViewModel.startEditionEntitlementReconciliation() {
    viewModelScope.launch {
        combine(settings, entitlementState) { currentSettings, entitlement ->
            currentSettings.appEdition to entitlement
        }
            .distinctUntilChanged()
            .collect { (edition, entitlement) ->
                if (entitlement.isEditionAccessible(edition)) return@collect
                prefs.update { current ->
                    if (current.appEdition == edition) {
                        current.copy(appEdition = AppEdition.CLASSIC)
                    } else {
                        current
                    }
                }
                _messages.tryEmit(
                    "${edition.label} Edition requires Executing Premium — switched to Classic. " +
                        "Your data and preferences are unchanged."
                )
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        widgetDomains = setOf(WidgetRefreshDomain.FULL),
                        rescheduleReminders = false
                    )
                )
            }
    }
}
internal suspend fun ExecutingViewModel.reconcileTemporaryEditionPassExpiry(currentSettings: AppSettings, nowMs: Long) {
    val pass = currentSettings.parsedLocalTemporaryEditionPass() ?: return
    val outcome = TemporaryEditionPassEngine.reconcileExpiry(
        pass = pass,
        currentEdition = currentSettings.appEdition,
        lastManualEditionSelectMillis = currentSettings.lastManualEditionSelectMillis,
        nowMillis = nowMs
    )
    if (outcome.expiredRewardId != null) {
        val nextEdition = outcome.restoredEdition ?: currentSettings.appEdition
        prefs.update { cur ->
            cur.copy(
                appEdition = nextEdition,
                gamificationV2 = cur.gamificationV2.copy(localTemporaryEditionPassJson = "")
            )
        }
        if (outcome.restoredEdition != null) {
            if (currentSettings.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key) {
                LauncherIconManager.applyIconVariant(app, currentSettings.launcherIconKey, outcome.restoredEdition)
            }
            _messages.tryEmit(
                "${pass.grantedEdition.label} trial ended — restored ${outcome.restoredEdition.label} Edition."
            )
        }
    }
}
internal fun ExecutingViewModel.refreshCurrentDate() {
    val nowMs = clock.nowMillis()
    val observedZone = clock.zoneId()
    val observedToday = clock.today()
    val dateOrZoneChanged = observedToday != _currentDate.value || observedZone != lastObservedZoneId
    val localPassExpired = loadedSettings.value?.parsedLocalTemporaryEditionPass()?.isActive(nowMs) == false
    val hasExpiryBoundaryCrossed = localPassExpired || rewardRecords.value.any { record ->
        record.status == RewardLifecycleStatus.ACTIVE &&
            record.expiresAtMillis != null &&
            nowMs >= record.expiresAtMillis
    }
    if (dateOrZoneChanged || hasExpiryBoundaryCrossed) {
        _nowMillis.value = nowMs
    }
    val currentLoaded = loadedSettings.value
    if (currentLoaded != null && localPassExpired) {
        viewModelScope.launch {
            reconcileTemporaryEditionPassExpiry(currentLoaded, nowMs)
        }
    }
    if (dateOrZoneChanged) {
        lastObservedZoneId = observedZone
        _currentDate.value = observedToday
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.FULL),
                rescheduleReminders = true,
                forceFullReminderReschedule = true
            )
        )
    }
    val highest = parseIsoDateOrNull(currentLoaded?.streakHighestObservedDateIso.orEmpty())
    if (highest == null || observedToday.isAfter(highest)) {
        viewModelScope.launch {
            prefs.recordObservedDateIfHigher(observedToday.toString())
        }
    }
}
internal fun ExecutingViewModel.parseIsoDateOrNull(raw: String): LocalDate? {
    if (raw.isBlank()) return null
    return runCatching { LocalDate.parse(raw) }.getOrNull()
}
internal fun ExecutingViewModel.currentHighestObservedDate(): LocalDate? =
    parseIsoDateOrNull(settings.value.streakHighestObservedDateIso)

internal fun blockReasonMessage(reason: HabitScheduleEngine.CompletionDateBlockReason): String? = when (reason) {
    HabitScheduleEngine.CompletionDateBlockReason.ALLOWED -> null
    HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE ->
        "Future dates are locked until they arrive."
    HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY ->
        "Only today's and yesterday's items can be updated."
    HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED ->
        "Device date appears rolled back; restore automatic date & time to log completions."
    HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT ->
        "Invalid date for completion."
}
internal fun ExecutingViewModel.emitBlockReason(reason: HabitScheduleEngine.CompletionDateBlockReason) {
    blockReasonMessage(reason)?.let { _messages.tryEmit(it) }
}
internal fun ExecutingViewModel.enqueuePlatformRefresh(request: PlatformRefreshRequest) {
    if (request.isEmpty) return
    val shouldLaunch = synchronized(refreshStateLock) {
        pendingRefreshRequest = pendingRefreshRequest.merge(request)
        if (refreshDrainJob?.isActive == true) {
            false
        } else {
            true
        }
    }
    if (!shouldLaunch) return
    refreshDrainJob = viewModelScope.launch(Dispatchers.IO) {
        // Brief coalescing window for rapid taps so bursts become 1 targeted refresh
        if (!request.forceFullReminderReschedule && WidgetRefreshDomain.FULL !in request.widgetDomains) {
            delay(85L)
        }
        while (true) {
            val batch = synchronized(refreshStateLock) {
                val next = pendingRefreshRequest
                if (next.isEmpty) {
                    refreshDrainJob = null
                    null
                } else {
                    pendingRefreshRequest = PlatformRefreshRequest()
                    next
                }
            } ?: break

            if (batch.widgetDomains.isNotEmpty()) {
                runCatching { WidgetRefresher.refreshForDomains(app, batch.widgetDomains) }
                if (WidgetRefreshDomain.HABITS in batch.widgetDomains ||
                    WidgetRefreshDomain.APPEARANCE in batch.widgetDomains ||
                    WidgetRefreshDomain.FULL in batch.widgetDomains
                ) {
                    InboxTileService.requestRefresh(app)
                }
            }
            when {
                batch.rescheduleReminders -> {
                    runCatching {
                        ReminderScheduler.rescheduleAll(app, force = batch.forceFullReminderReschedule)
                    }
                }
                batch.reminderHabitIds.isNotEmpty() -> {
                    runCatching {
                        ReminderScheduler.rescheduleHabitReminders(app, batch.reminderHabitIds)
                    }
                }
            }
        }
    }
}
internal fun ExecutingViewModel.refreshWidgets(domain: WidgetRefreshDomain) {
    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(domain)))
}
internal suspend fun ExecutingViewModel.reconcileSkippedTaskKeysWithLiveTasks() {
    runCatching {
        mutationMutex.withLock {
            val snapshot = prefs.getSnapshot()
            if (snapshot.skippedTaskKeys.isEmpty()) return@withLock
            val validTasksById = withContext(Dispatchers.IO) {
                db.taskDao().getAllTasks().associate { it.id to (it.dateIso to it.isCompleted) }
            }
            val reconciled = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.sanitize(
                keys = snapshot.skippedTaskKeys,
                validTasksById = validTasksById
            )
            if (reconciled != snapshot.skippedTaskKeys) {
                prefs.update { it.copy(skippedTaskKeys = reconciled) }
            }
        }
    }
}
internal fun ExecutingViewModel.refreshHabitAndOptionalReminder(habit: HabitEntity) {
    val hasReminder = habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE
    enqueuePlatformRefresh(
        PlatformRefreshRequest(
            widgetDomains = setOf(WidgetRefreshDomain.HABITS),
            reminderHabitIds = if (hasReminder && habit.id > 0L) setOf(habit.id) else emptySet()
        )
    )
}
internal fun ExecutingViewModel.refreshPlatformFull(forceAlarms: Boolean = false) {
    enqueuePlatformRefresh(
        PlatformRefreshRequest(
            widgetDomains = setOf(WidgetRefreshDomain.FULL),
            rescheduleReminders = true,
            forceFullReminderReschedule = forceAlarms
        )
    )
}
internal fun ExecutingViewModel.updateSettings(transform: (AppSettings) -> AppSettings) {
    viewModelScope.launch {
        val previous = prefs.getSnapshot()
        val nowMs = clock.nowMillis()
        prefs.update { cur ->
            val transformed = transform(cur)
            if (transformed.appEdition != cur.appEdition &&
                transformed.localTemporaryEditionPassJson == cur.localTemporaryEditionPassJson
            ) {
                transformed.copy(gamificationV2 = transformed.gamificationV2.copy(lastManualEditionSelectMillis = nowMs))
            } else {
                transformed
            }
        }
        val updated = prefs.getSnapshot()
        if (previous.appEdition != updated.appEdition &&
            updated.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key
        ) {
            LauncherIconManager.applyIconVariant(app, updated.launcherIconKey, updated.appEdition)
        }
        if (previous.markdownAutoExportEnabled != updated.markdownAutoExportEnabled ||
            previous.markdownExportUri != updated.markdownExportUri ||
            previous.markdownAutoExportTimeMinutes != updated.markdownAutoExportTimeMinutes
        ) {
            MarkdownExportWorker.syncSchedule(app, updated)
        }
        val req = PlatformRefreshPolicy.classifySettingsChange(previous, updated)
        enqueuePlatformRefresh(req)
    }
}
internal fun ExecutingViewModel.clearOnboardingError() {
    _onboardingError.value = null
}
internal fun ExecutingViewModel.completeOnboarding(
    appearance: BaseAppearance,
    accent: AccentPalette,
    userName: String,
    selectedHabits: List<OnboardingHabitPreset>,
    enableNotifications: Boolean,
    onResult: (Result<Unit>) -> Unit = {}
) {
    viewModelScope.launch {
        val result = completeOnboardingGuarded(
            appearance = appearance,
            accent = accent,
            userName = userName,
            selectedHabits = selectedHabits,
            enableNotifications = enableNotifications
        )
        onResult(result)
    }
}
internal suspend fun ExecutingViewModel.completeOnboardingGuarded(
    appearance: BaseAppearance,
    accent: AccentPalette,
    userName: String,
    selectedHabits: List<OnboardingHabitPreset>,
    enableNotifications: Boolean
): Result<Unit> {
    return onboardingMutex.withLock {
        _onboardingError.value = null
        val snapshot = prefs.getSnapshot()
        if (snapshot.onboardingCompleted) {
            return@withLock Result.success(Unit)
        }
        val safeEdition = if (OnboardingEngine.isEditionUnlocked(snapshot.appEdition, entitlementState.value)) {
            snapshot.appEdition
        } else {
            AppEdition.CLASSIC
        }
        val writeResult = runCatching {
            val todayIso = clock.today().toString()
            val existingHabits = repo.getAllHabits()
            val rawCandidates = selectedHabits.mapIndexed { idx, preset ->
                HabitEntity(
                    name = preset.name.trim(),
                    description = if (preset.isQuitHabit) "Successful when not reached" else "",
                    category = preset.category,
                    iconKey = preset.iconKey,
                    colorKey = preset.colorKey,
                    type = preset.type,
                    targetValue = preset.targetValue,
                    unit = preset.unit,
                    durationMinutes = preset.durationMinutes,
                    scheduleType = preset.scheduleType,
                    scheduleDaysMask = preset.scheduleDaysMask,
                    frequencyTarget = preset.frequencyTarget.coerceIn(1, 7),
                    startDateIso = todayIso,
                    sortOrder = existingHabits.size + idx
                )
            }
            val deduped = OnboardingEngine.deduplicateHabitsForInsert(rawCandidates, existingHabits)
            repo.saveHabitsAtomically(deduped)
            prefs.update {
                it.copy(
                    onboardingCompleted = true,
                    onboardingLastStep = 0,
                    appEdition = safeEdition,
                    baseAppearance = appearance,
                    accentPalette = accent,
                    userName = userName.ifBlank { it.userName },
                    notificationsEnabled = enableNotifications || it.notificationsEnabled,
                    habitRemindersEnabled = if (enableNotifications) true else it.habitRemindersEnabled,
                    plannerRemindersEnabled = if (enableNotifications) true else it.plannerRemindersEnabled
                )
            }
        }
        if (writeResult.isFailure) {
            _onboardingError.value = "Could not save your starter setup. Nothing was partially saved — please try again."
            _messages.tryEmit("Could not save onboarding setup. Please try again.")
            return@withLock Result.failure(writeResult.exceptionOrNull() ?: IllegalStateException("Onboarding save failed"))
        }
        refreshPlatformFull(forceAlarms = enableNotifications)
        Result.success(Unit)
    }
}
internal fun ExecutingViewModel.performUndo(action: PendingUndoAction) {
    val highest = currentHighestObservedDate()
    viewModelScope.launch {
        mutationMutex.withLock {
            var skippedBecauseModified = false
            action.habitOutcome?.let { hOut ->
                action.habitId?.let { hid ->
                    val restored = repo.restoreHabitLog(
                        habitId = hid,
                        dateIso = action.dateIso,
                        previous = hOut.previousLog,
                        highestObservedDate = highest,
                        linkedTrackerId = hOut.linkedTrackerId,
                        previousTrackerLog = hOut.previousTrackerLog,
                        previousSiblingHabitLogs = hOut.previousSiblingHabitLogs,
                        expectedRecordedValue = hOut.newRecordedValue
                    )
                    if (!restored) skippedBecauseModified = true
                }
            }
            action.trackerOutcome?.let { tOut ->
                val restored = repo.restoreTrackerAndHabitLogs(
                    outcome = tOut,
                    highestObservedDate = highest,
                    requireUnmodifiedSinceOutcome = true
                )
                if (!restored) skippedBecauseModified = true
            }
            var taskRestoredCleanly = true
            action.previousTask?.let { prevTask ->
                val current = db.taskDao().getTask(prevTask.id)
                if (current != null &&
                    current.title == prevTask.title &&
                    current.notes == prevTask.notes &&
                    current.dateIso == prevTask.dateIso &&
                    current.isCompleted != prevTask.isCompleted
                ) {
                    repo.saveTask(prevTask)
                } else {
                    taskRestoredCleanly = false
                    skippedBecauseModified = true
                }
            }
            if (taskRestoredCleanly) {
                action.skipKeyDeltaAdd?.let { addKey ->
                    val parsed = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.parseKey(addKey)
                    val liveTask = parsed?.let { db.taskDao().getTask(it.first) }
                    if (parsed != null && liveTask != null && liveTask.dateIso == parsed.second && !liveTask.isCompleted) {
                        prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys + addKey) }
                    } else {
                        skippedBecauseModified = true
                    }
                }
                action.skipKeyDeltaRemove?.let { removeKey ->
                    val parsed = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.parseKey(removeKey)
                    val liveTask = parsed?.let { db.taskDao().getTask(it.first) }
                    if (parsed != null && liveTask != null && liveTask.dateIso == parsed.second) {
                        prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - removeKey) }
                    } else {
                        skippedBecauseModified = true
                    }
                }
            }
            action.previousBlock?.let { prevBlock ->
                val current = db.plannerBlockDao().getBlock(prevBlock.id)
                if (current != null &&
                    current.title == prevBlock.title &&
                    current.notes == prevBlock.notes &&
                    current.dateIso == prevBlock.dateIso &&
                    current.isCompleted != prevBlock.isCompleted
                ) {
                    repo.savePlannerBlock(prevBlock)
                } else {
                    skippedBecauseModified = true
                }
            }
            action.smartPasteSnapshots?.let { snapshots ->
                val outcome = repo.undoSmartPasteBatch(snapshots)
                if (outcome.protectedCount > 0 && outcome.removedCount == 0) {
                    skippedBecauseModified = true
                } else if (outcome.protectedCount > 0) {
                    _messages.tryEmit(
                        "Undid ${outcome.removedCount} task${if (outcome.removedCount == 1) "" else "s"} (${outcome.protectedCount} edited or completed kept)"
                    )
                }
            }
            action.inboxConversionSnapshot?.let { snapshot ->
                repo.undoInboxConversion(snapshot)
            }
            action.restoredInboxItems?.takeIf { it.isNotEmpty() }?.let { deleted ->
                repo.restoreInboxItems(deleted)
            }
            action.timetableImportBatchId?.let { batchId ->
                repo.deleteTimetableBatch(batchId)
            }
            action.gamificationEventKey?.let { gKey ->
                revokeGamificationEvent(gKey)
            }
            if (skippedBecauseModified) {
                _messages.tryEmit("Undo skipped: newer edit already saved")
            }
            val domains = buildSet {
                if (action.habitOutcome != null || action.smartPasteSnapshots != null || action.inboxConversionSnapshot != null || action.restoredInboxItems != null) {
                    add(WidgetRefreshDomain.HABITS)
                }
                if (action.trackerOutcome != null) add(WidgetRefreshDomain.TRACKERS)
                if (action.previousTask != null || action.skipKeyDeltaAdd != null || action.skipKeyDeltaRemove != null) add(WidgetRefreshDomain.TASKS)
                if (action.previousBlock != null || action.timetableImportBatchId != null) add(WidgetRefreshDomain.PLANNER)
            }
            val reminderHabitIds = buildSet {
                action.habitId?.takeIf { it > 0L }?.let { add(it) }
            }
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = domains,
                    reminderHabitIds = reminderHabitIds
                )
            )
        }
    }
}
internal fun ExecutingViewModel.rolloverOnceTasks(taskIds: List<Long>, targetDateIso: String) {
    viewModelScope.launch {
        repo.rolloverOnceTasks(taskIds, targetDateIso)
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                reminderHabitIds = taskIds.toSet()
            )
        )
        _messages.tryEmit("Moved ${taskIds.size} tasks to $targetDateIso")
    }
}
internal fun ExecutingViewModel.ensureRemindersEnabled() {
    viewModelScope.launch {
        val current = settings.value
        if (!current.notificationsEnabled || !current.habitRemindersEnabled || !current.plannerRemindersEnabled) {
            prefs.update {
                it.copy(
                    notificationsEnabled = true,
                    habitRemindersEnabled = true,
                    plannerRemindersEnabled = true
                )
            }
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    rescheduleReminders = true,
                    forceFullReminderReschedule = true
                )
            )
        }
    }
}
internal fun ExecutingViewModel.saveRoutine(routine: RoutineEntity, habitIds: List<Long>) {
    viewModelScope.launch {
        repo.saveRoutine(routine, habitIds)
        _messages.tryEmit("Routine saved")
    }
}
internal fun ExecutingViewModel.saveRoutineWithSteps(routine: RoutineEntity, steps: List<RoutineHabitCrossRef>) {
    viewModelScope.launch {
        repo.saveRoutineWithSteps(routine, steps)
        _messages.tryEmit("Routine saved")
    }
}
internal fun ExecutingViewModel.startGuidedRoutine(routineWithHabits: RoutineWithHabits) {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val cur = prefs.getSnapshot()
            if (GuidedRoutineEngine.shouldYieldToActiveFocus(cur.activeFocusRunning)) {
                FocusSessionCoordinator.pause(app)
            }
            val latestRoutine = db.routineDao().getRoutine(routineWithHabits.routine.id) ?: return@withLock
            val latestCrossRefs = db.routineDao().getAllCrossRefs()
            val todayIso = clock.today().toString()
            val todayCompletedIds = db.habitLogDao().getLogsForDate(todayIso)
                .filter { it.state == HabitDayState.COMPLETED }
                .map { it.habitId }
                .toSet()
            val started = GuidedRoutineEngine.start(
                sessionId = "gr_${System.currentTimeMillis()}",
                routineWithHabits = routineWithHabits.copy(routine = latestRoutine),
                crossRefs = latestCrossRefs,
                dateIso = todayIso,
                alreadyCompletedHabitIdsToday = todayCompletedIds,
                elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                wallClockMs = System.currentTimeMillis()
            )
            prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(started)) }
            GuidedRoutineForegroundService.sync(app, started, prefs.getSnapshot())
        }
    }
}
internal fun ExecutingViewModel.pauseGuidedRoutine() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            prefs.update { cur ->
                val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                val updated = GuidedRoutineEngine.pause(state, nowRt, nowWall)
                cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
            }
            val updatedSnap = prefs.getSnapshot()
            GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
        }
    }
}
internal fun ExecutingViewModel.resumeGuidedRoutine() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val curSnap = prefs.getSnapshot()
            if (GuidedRoutineEngine.shouldYieldToActiveFocus(curSnap.activeFocusRunning)) {
                FocusSessionCoordinator.pause(app)
            }
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            prefs.update { cur ->
                val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                val updated = GuidedRoutineEngine.resume(state, nowRt, nowWall)
                cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
            }
            val updatedSnap = prefs.getSnapshot()
            GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
        }
    }
}
internal fun ExecutingViewModel.addGuidedRoutineExtraTime(seconds: Int = 60) {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            prefs.update { cur ->
                val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                val updated = GuidedRoutineEngine.addExtraSeconds(state, seconds)
                cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
            }
        }
    }
}
internal fun ExecutingViewModel.completeGuidedRoutineStep() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            val curSettings = prefs.getSnapshot()
            val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
            val currentStep = state.currentStep ?: return@withLock
            val (nextState, newlyCredited) = GuidedRoutineEngine.completeCurrentStep(state, nowRt, nowWall)

            if (newlyCredited) {
                val habit = allHabits.value.firstOrNull { it.id == currentStep.habitId }
                    ?: db.habitDao().getHabit(currentStep.habitId)
                if (habit != null) {
                    val safeDate = state.dateIso.ifBlank { clock.today().toString() }
                    val existingLog = db.habitLogDao().getLog(habit.id, safeDate)
                    if (existingLog?.state != HabitDayState.COMPLETED) {
                        repo.toggleHabitCompletionGuarded(
                            habit = habit,
                            dateIso = safeDate,
                            highestObservedDate = currentHighestObservedDate(),
                            waterCupSizeMl = curSettings.waterCupSizeMl
                        )
                        enqueuePlatformRefresh(
                            PlatformRefreshRequest(
                                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                                reminderHabitIds = setOf(habit.id)
                            )
                        )
                    }
                }
            }
            prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(nextState)) }
            GuidedRoutineForegroundService.sync(app, nextState, prefs.getSnapshot())
        }
    }
}
internal fun ExecutingViewModel.skipGuidedRoutineStep() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            val curSettings = prefs.getSnapshot()
            val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
            val outcome = GuidedRoutineEngine.skipCurrentStep(state, nowRt, nowWall)
            if (outcome.partialDurationCreditHabitId != null && outcome.partialDurationDeltaSeconds > 0) {
                val habit = allHabits.value.firstOrNull { it.id == outcome.partialDurationCreditHabitId }
                    ?: db.habitDao().getHabit(outcome.partialDurationCreditHabitId)
                if (habit != null && habit.type == HabitType.DURATION) {
                    repo.incrementHabitValueGuarded(
                        habitId = habit.id,
                        dateIso = state.dateIso.ifBlank { clock.today().toString() },
                        delta = outcome.partialDurationDeltaSeconds / 60.0,
                        highestObservedDate = currentHighestObservedDate(),
                        waterCupSizeMl = curSettings.waterCupSizeMl
                    )
                }
            }
            prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(outcome.state)) }
            GuidedRoutineForegroundService.sync(app, outcome.state, prefs.getSnapshot())
        }
    }
}
internal fun ExecutingViewModel.previousGuidedRoutineStep() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val nowRt = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            prefs.update { cur ->
                val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                val updated = GuidedRoutineEngine.previousStep(state, nowRt, nowWall)
                cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
            }
            val updatedSnap = prefs.getSnapshot()
            GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
        }
    }
}
internal fun ExecutingViewModel.tickGuidedRoutine() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            val curSettings = prefs.getSnapshot()
            val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
            if (state.phase != GuidedRoutinePhase.RUNNING_STEP && state.phase != GuidedRoutinePhase.TRANSITION_COUNTDOWN) return@withLock
            val outcome = GuidedRoutineEngine.tick(state, SystemClock.elapsedRealtime(), System.currentTimeMillis())
            if (outcome.state != state) {
                if (outcome.partialDurationCreditHabitId != null && outcome.partialDurationDeltaSeconds > 0) {
                    val habit = allHabits.value.firstOrNull { it.id == outcome.partialDurationCreditHabitId }
                        ?: db.habitDao().getHabit(outcome.partialDurationCreditHabitId)
                    if (habit != null && habit.type == HabitType.DURATION) {
                        repo.incrementHabitValueGuarded(
                            habitId = habit.id,
                            dateIso = state.dateIso.ifBlank { clock.today().toString() },
                            delta = outcome.partialDurationDeltaSeconds / 60.0,
                            highestObservedDate = currentHighestObservedDate(),
                            waterCupSizeMl = curSettings.waterCupSizeMl
                        )
                    }
                }
                prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(outcome.state)) }
                GuidedRoutineForegroundService.sync(app, outcome.state, prefs.getSnapshot())
            }
        }
    }
}
internal fun ExecutingViewModel.stopGuidedRoutine() {
    viewModelScope.launch {
        GuidedRoutineEngine.sessionMutex.withLock {
            prefs.update { it.copy(guidedRoutineStateJson = "") }
            GuidedRoutineForegroundService.stop(app)
        }
    }
}
internal fun ExecutingViewModel.toggleFavoriteQuote(quoteId: String) {
    val numericId = quoteId.toIntOrNull() ?: return
    viewModelScope.launch {
        prefs.update { cur ->
            cur.copy(favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.toggleFavoriteIds(cur.favoriteQuoteIds, numericId))
        }
    }
}
internal fun ExecutingViewModel.refreshDailyQuote() {
    viewModelScope.launch {
        val todayIso = clock.today().toString()
        prefs.update { cur ->
            val baseOffset = if (cur.dailyQuoteRefreshDateIso == todayIso) cur.dailyQuoteRefreshOffset else 0
            cur.copy(
                dailyQuoteRefreshDateIso = todayIso,
                dailyQuoteRefreshOffset = baseOffset + 1
            )
        }
    }
}
