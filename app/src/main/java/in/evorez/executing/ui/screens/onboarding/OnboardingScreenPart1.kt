package `in`.evorez.executing.ui.screens.onboarding

import `in`.evorez.executing.ui.updateSettings
import `in`.evorez.executing.ui.clearOnboardingError
import `in`.evorez.executing.ui.inspectBackupFormat
import `in`.evorez.executing.ui.restoreBackup
import `in`.evorez.executing.ui.restoreEncryptedBackup
import `in`.evorez.executing.ui.validateBackup
import `in`.evorez.executing.ui.validateEncryptedBackup
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.screens.settings.EncryptedBackupDecryptPasswordDialog
import `in`.evorez.executing.ui.screens.settings.readableBackupMessage
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OnboardingHabitPreset(
    val id: String,
    val name: String,
    val category: String,
    val type: HabitType,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val durationMinutes: Int = 20,
    val iconKey: String = "bolt",
    val colorKey: String = "ACCENT",
    val isQuitHabit: Boolean = false,
    val scheduleType: `in`.evorez.executing.domain.model.ScheduleType = `in`.evorez.executing.domain.model.ScheduleType.DAILY,
    val scheduleDaysMask: Int = 0b1111111,
    val frequencyTarget: Int = 1
)

internal val ObsidianSurface = Color(0xFF111218)
internal val CrimsonPrimary = Color(0xFFC81E3A)
internal val CrimsonGlow = Color(0xFFE02848)
internal val CrimsonDeep = Color(0xFF7D0F22)

@Composable
fun OnboardingScreen(
    currentBase: BaseAppearance,
    currentAccent: AccentPalette,
    onPreviewAppearance: (BaseAppearance, AccentPalette) -> Unit,
    onComplete: (
        appearance: BaseAppearance,
        accent: AccentPalette,
        userName: String,
        selectedHabits: List<OnboardingHabitPreset>,
        enableNotifications: Boolean
    ) -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: ExecutingViewModel? = remember(context) {
        (context as? ComponentActivity)?.let { activity ->
            runCatching { ViewModelProvider(activity)[ExecutingViewModel::class.java] }.getOrNull()
        }
    }
    val liveSettings = if (viewModel != null) viewModel.settings.collectAsStateWithLifecycle().value else null
    val entitlementState = if (viewModel != null) viewModel.entitlementState.collectAsStateWithLifecycle().value else EntitlementState()

    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion

    // 0: Welcome, 1: Demo, 2: Personalization, 3: Style, 4: First Plan, 5: Ready
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var restoredInterruptedStep by rememberSaveable { mutableStateOf(false) }
    var selectedGoalIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    LaunchedEffect(liveSettings?.onboardingLastStep, liveSettings?.onboardingCompleted) {
        val s = liveSettings ?: return@LaunchedEffect
        if (!restoredInterruptedStep && !s.onboardingCompleted) {
            restoredInterruptedStep = true
            if (s.onboardingLastStep in 1..4) {
                currentPage = s.onboardingLastStep
            }
            if (s.onboardingPersonaIds.isNotEmpty() && selectedGoalIds.isEmpty()) {
                selectedGoalIds = s.onboardingPersonaIds
            }
        }
    }
    LaunchedEffect(currentPage) {
        val s = liveSettings
        if (s != null && !s.onboardingCompleted && s.onboardingLastStep != currentPage) {
            viewModel?.updateSettings { cur ->
                if (!cur.onboardingCompleted) cur.copy(onboardingLastStep = currentPage) else cur
            }
        }
    }

    var selectedEdition by rememberSaveable { mutableStateOf(liveSettings?.appEdition ?: AppEdition.CLASSIC) }
    var selectedBase by rememberSaveable { mutableStateOf(currentBase) }
    var selectedAccent by rememberSaveable { mutableStateOf(currentAccent) }

    // Screen 5 draft habits & selections preserved across rotation and back navigation
    var savedDraftsEncoded by rememberSaveable { mutableStateOf("") }
    val draftHabits = remember {
        mutableStateListOf<OnboardingStarterDraft>().apply {
            addAll(OnboardingEngine.decodeStarterDrafts(savedDraftsEncoded))
        }
    }
    var selectedHabitIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selectedPersonaId by rememberSaveable { mutableStateOf("recommended") }
    var initializedRecommendationsKey by rememberSaveable { mutableStateOf<String?>(null) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    val onboardingError = if (viewModel != null) viewModel.onboardingError.collectAsStateWithLifecycle().value else null
    LaunchedEffect(onboardingError) {
        if (onboardingError != null) {
            isSubmitting = false
        }
    }

    // Screen 1 backup restore state
    var backupStatusError by remember { mutableStateOf<String?>(null) }
    var pendingPlainJson by remember { mutableStateOf<String?>(null) }
    var pendingPlainPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var pendingEncryptedEnvelope by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var pendingEncryptedPassword by remember { mutableStateOf<CharArray?>(null) }
    var decryptError by remember { mutableStateOf<String?>(null) }
    var isBackupBusy by remember { mutableStateOf(false) }

    val personaGoalsKey = remember(selectedGoalIds) { selectedGoalIds.sorted().joinToString(",") }
    LaunchedEffect(personaGoalsKey) {
        if (selectedPersonaId == "recommended" && (initializedRecommendationsKey != personaGoalsKey || draftHabits.isEmpty())) {
            val generated = OnboardingV2Catalog.starterDraftsForSelectedPersonas(selectedGoalIds)
            val customKeep = draftHabits.filter { it.isCustom }
            draftHabits.clear()
            draftHabits.addAll(generated)
            draftHabits.addAll(customKeep)
            selectedHabitIds = OnboardingEngine.defaultSelectedIds(generated) +
                customKeep.map { it.id }
            savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
            initializedRecommendationsKey = personaGoalsKey
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        AppLockManager.clearSuppressRelock()
        if (uri == null || viewModel == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBackupBusy = true
            backupStatusError = null
            try {
                val readResult = withContext(Dispatchers.IO) {
                    val declaredSize = context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.SIZE),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        val col = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (col >= 0 && cursor.moveToFirst() && !cursor.isNull(col)) cursor.getLong(col) else null
                    }
                    if (declaredSize != null && declaredSize > BackupManager.MAX_ENCRYPTED_BACKUP_BYTES) {
                        error("Backup file exceeds the ${BackupManager.MAX_ENCRYPTED_BACKUP_BYTES / (1024L * 1024L)} MB safety limit.")
                    }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BackupManager.readBoundedBackupUtf8(stream, BackupManager.MAX_ENCRYPTED_BACKUP_BYTES).getOrThrow()
                    } ?: error("Could not read selected backup file.")
                }

                when (viewModel.inspectBackupFormat(readResult)) {
                    BackupInputFormat.ENCRYPTED_PORTABLE -> {
                        pendingEncryptedPassword?.fill('\u0000')
                        pendingEncryptedPassword = null
                        pendingEncryptedPreview = null
                        decryptError = null
                        pendingEncryptedEnvelope = readResult
                    }
                    BackupInputFormat.PLAINTEXT_JSON -> {
                        when (val validation = withContext(Dispatchers.Default) { viewModel.validateBackup(readResult) }) {
                            is BackupValidationResult.Valid -> {
                                pendingPlainJson = readResult
                                pendingPlainPreview = validation.preview
                            }
                            is BackupValidationResult.Invalid -> {
                                backupStatusError = validation.reason
                            }
                        }
                    }
                    BackupInputFormat.UNKNOWN -> {
                        backupStatusError = "Selected file is not a valid EXECUTING .execbak or .json backup."
                    }
                }
            } catch (err: Throwable) {
                backupStatusError = "Could not read backup file: ${err.readableBackupMessage()}"
            } finally {
                isBackupBusy = false
            }
        }
    }

    BackHandler(enabled = currentPage > 0 && !isSubmitting && !isBackupBusy) {
        haptics.buttonPress()
        currentPage -= 1
    }

    val isPage1 = currentPage == 0
    val isDarkPreview = when (selectedBase) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> isSystemInDarkTheme()
    }
    val page4Style = remember(selectedEdition, isDarkPreview, selectedAccent, colors) {
        onboardingEditionSurfaceStyle(
            edition = selectedEdition,
            isDark = isDarkPreview,
            accentColor = accentPreviewColor(selectedAccent),
            fallback = colors
        )
    }
    val isStyledStep = currentPage == 4 || currentPage == 5
    val containerBrush = when {
        // Page 1 follows the live theme now: the airy wash comes from AiryBackdrop. The old
        // hardcoded obsidian gradient kept the page dark in Base Light, which rendered the
        // theme-coloured headline (near-black) on navy — invisible text in white mode.
        isPage1 -> Brush.verticalGradient(listOf(colors.background, colors.surfaceRecessed))
        isStyledStep -> Brush.verticalGradient(listOf(page4Style.bgTop, page4Style.bgBottom))
        else -> Brush.verticalGradient(listOf(colors.background, colors.surfaceRecessed))
    }

    val safeInsets = rememberSafeAreaInsets()
    val effectiveDarkBar = when {
        isStyledStep -> isDarkPreview
        else -> colors.isDark
    }
    ExecutingSystemBarsEffect(
        lightStatusBars = !effectiveDarkBar,
        lightNavigationBars = !effectiveDarkBar
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerBrush)
    ) {
        if (isPage1) {
            OnboardingPage1Atmosphere(reduceMotion = reduceMotion)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = safeInsets.top,
                    start = safeInsets.start,
                    end = safeInsets.end,
                    bottom = safeInsets.effectiveBottomWithIme
                )
        ) {
            // Top bar: Back (steps 2-6) + Step Progress + Skip
            OnboardingTopChrome(
                currentPage = currentPage,
                totalPages = OnboardingV2Catalog.TOTAL_STEPS,
                onDarkObsidian = false,
                overridePrimaryInk = if (isStyledStep) page4Style.inkPrimary else null,
                overrideMutedInk = if (isStyledStep) page4Style.inkSecondary else null,
                overrideAccent = if (isStyledStep) page4Style.accent else null,
                canGoBack = currentPage > 0 && !isSubmitting,
                onBack = {
                    haptics.buttonPress()
                    if (currentPage > 0) currentPage -= 1
                },
                onSkip = {
                    if (!isSubmitting) {
                        haptics.buttonPress()
                        isSubmitting = true
                        onSkip()
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        }
                    },
                    label = "onboardingPage"
                ) { page ->
                    when (page) {
                        0 -> OnboardingScreen1WelcomeV2(
                            isBackupBusy = isBackupBusy,
                            backupError = backupStatusError,
                            onDismissError = { backupStatusError = null },
                            onGetStarted = {
                                haptics.buttonPress()
                                currentPage = 1
                            },
                            onRestoreBackup = {
                                if (viewModel == null) {
                                    backupStatusError = "Backup restore is unavailable in preview mode."
                                } else {
                                    haptics.buttonPress()
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    runCatching {
                                        openBackupLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                                    }.onFailure { err ->
                                        AppLockManager.clearSuppressRelock()
                                        backupStatusError = "Unable to open file picker: ${err.readableBackupMessage()}"
                                    }
                                }
                            }
                        )

                        1 -> OnboardingScreen2DemoV2(
                            onContinue = {
                                haptics.buttonPress()
                                currentPage = 2
                            }
                        )

                        2 -> OnboardingScreen3PersonalizationV2(
                            selectedGoalIds = selectedGoalIds,
                            onToggleGoal = { goalId ->
                                haptics.buttonPress()
                                val next = if (goalId in selectedGoalIds) {
                                    selectedGoalIds - goalId
                                } else {
                                    selectedGoalIds + goalId
                                }
                                selectedGoalIds = next
                                viewModel?.updateSettings { it.copy(onboardingPersonaIds = next) }
                            },
                            onContinue = {
                                haptics.buttonPress()
                                selectedPersonaId = "recommended"
                                currentPage = 3
                            },
                            onSkipRecommendations = {
                                haptics.buttonPress()
                                selectedGoalIds = emptySet()
                                selectedPersonaId = "custom"
                                draftHabits.clear()
                                selectedHabitIds = emptyList()
                                savedDraftsEncoded = ""
                                currentPage = 3
                            }
                        )

                        3 -> OnboardingScreen4StyleV2(
                            entitlementState = entitlementState,
                            selectedEdition = selectedEdition,
                            selectedBase = selectedBase,
                            selectedAccent = selectedAccent,
                            onSelectEdition = { edition ->
                                haptics.segmentSwitch()
                                selectedEdition = edition
                                if (OnboardingEngine.isEditionUnlocked(edition, entitlementState)) {
                                    viewModel?.updateSettings { it.copy(appEdition = edition) }
                                }
                            },
                            onSelectBase = { base ->
                                haptics.segmentSwitch()
                                selectedBase = base
                                onPreviewAppearance(base, selectedAccent)
                                viewModel?.updateSettings { it.copy(baseAppearance = base) }
                            },
                            onSelectAccent = { accent ->
                                haptics.segmentSwitch()
                                selectedAccent = accent
                                onPreviewAppearance(selectedBase, accent)
                                viewModel?.updateSettings { it.copy(accentPalette = accent) }
                            },
                            onContinue = {
                                haptics.buttonPress()
                                currentPage = 4
                            }
                        )

                        4 -> OnboardingPage4FirstMission(
                            selectedEdition = selectedEdition,
                            selectedBase = selectedBase,
                            editionStyle = page4Style,
                            selectedPersonaId = selectedPersonaId,
                            draftHabits = draftHabits,
                            selectedHabitIds = selectedHabitIds,
                            isSubmitting = isSubmitting,
                            onboardingError = onboardingError,
                            onDismissError = { viewModel?.clearOnboardingError() },
                            onSelectPersona = { personaId ->
                                haptics.segmentSwitch()
                                selectedPersonaId = personaId
                                val nextDrafts = when (personaId) {
                                    "recommended" -> OnboardingV2Catalog.starterDraftsForSelectedPersonas(selectedGoalIds)
                                    "custom" -> emptyList()
                                    else -> OnboardingEngine.starterDraftsForPersonaPack(personaId)
                                }
                                draftHabits.clear()
                                draftHabits.addAll(nextDrafts)
                                selectedHabitIds = nextDrafts.map { it.id }
                                savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                            },
                            onToggleHabit = { habitId ->
                                haptics.buttonPress()
                                selectedHabitIds = if (habitId in selectedHabitIds) {
                                    selectedHabitIds - habitId
                                } else {
                                    selectedHabitIds + habitId
                                }
                            },
                            onRenameHabit = { habitId, newName ->
                                val idx = draftHabits.indexOfFirst { it.id == habitId }
                                if (idx >= 0) {
                                    draftHabits[idx] = draftHabits[idx].copy(name = newName)
                                    savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                                }
                            },
                            onAdjustTarget = { habitId, delta ->
                                haptics.segmentSwitch()
                                val idx = draftHabits.indexOfFirst { it.id == habitId }
                                if (idx >= 0) {
                                    draftHabits[idx] = OnboardingEngine.adjustDraftTarget(draftHabits[idx], delta)
                                    savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                                }
                            },
                            onChangeSchedule = { habitId, schedType, mask, freq ->
                                haptics.segmentSwitch()
                                val idx = draftHabits.indexOfFirst { it.id == habitId }
                                if (idx >= 0) {
                                    draftHabits[idx] = draftHabits[idx].copy(
                                        scheduleType = schedType,
                                        scheduleDaysMask = mask,
                                        frequencyTarget = freq
                                    )
                                    savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                                }
                            },
                            onChangeAppearance = { habitId, iconKey, colorKey ->
                                haptics.segmentSwitch()
                                val idx = draftHabits.indexOfFirst { it.id == habitId }
                                if (idx >= 0) {
                                    draftHabits[idx] = draftHabits[idx].copy(
                                        iconKey = iconKey,
                                        colorKey = colorKey
                                    )
                                    savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                                }
                            },
                            onAddCustomHabit = { customName ->
                                val trimmed = customName.trim()
                                if (trimmed.isNotEmpty() && draftHabits.none { it.name.equals(trimmed, ignoreCase = true) }) {
                                    haptics.buttonPress()
                                    val newDraft = OnboardingStarterDraft(
                                        id = "custom_${System.currentTimeMillis()}_${draftHabits.size}",
                                        name = trimmed,
                                        category = "Personal",
                                        type = HabitType.BOOLEAN,
                                        iconKey = "bolt",
                                        colorKey = "ACCENT",
                                        isCustom = true
                                    )
                                    draftHabits.add(newDraft)
                                    selectedHabitIds = selectedHabitIds + newDraft.id
                                    savedDraftsEncoded = OnboardingEngine.encodeStarterDrafts(draftHabits)
                                }
                            },
                            onStartEmpty = {
                                haptics.buttonPress()
                                selectedHabitIds = emptyList()
                                currentPage = 5
                            },
                            onStartExecuting = {
                                haptics.buttonPress()
                                currentPage = 5
                            }
                        )

                        else -> OnboardingScreen6ReadyV2(
                            entitlementState = entitlementState,
                            selectedEdition = selectedEdition,
                            selectedBase = selectedBase,
                            selectedAccent = selectedAccent,
                            chosenHabits = draftHabits.filter { it.id in selectedHabitIds && it.name.trim().isNotEmpty() },
                            isSubmitting = isSubmitting,
                            onboardingError = onboardingError,
                            onDismissError = { viewModel?.clearOnboardingError() },
                            onStartExecuting = {
                                if (!isSubmitting) {
                                    haptics.buttonPress()
                                    isSubmitting = true
                                    viewModel?.clearOnboardingError()
                                    val chosenPresets = draftHabits
                                        .filter { it.id in selectedHabitIds && it.name.trim().isNotEmpty() }
                                        .map { draft ->
                                            OnboardingHabitPreset(
                                                id = draft.id,
                                                name = draft.name.trim(),
                                                category = draft.category,
                                                type = draft.type,
                                                targetValue = draft.targetValue,
                                                unit = draft.unit,
                                                durationMinutes = draft.durationMinutes,
                                                iconKey = draft.iconKey,
                                                colorKey = draft.colorKey,
                                                isQuitHabit = draft.type == HabitType.AVOIDANCE,
                                                scheduleType = draft.scheduleType,
                                                scheduleDaysMask = draft.scheduleDaysMask,
                                                frequencyTarget = draft.frequencyTarget
                                            )
                                        }
                                    onComplete(selectedBase, selectedAccent, "", chosenPresets, false)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Encrypted backup password dialog for Page 1 Restore Backup
    if (pendingEncryptedEnvelope != null && pendingEncryptedPreview == null && viewModel != null) {
        EncryptedBackupDecryptPasswordDialog(
            isBusy = isBackupBusy,
            errorMessage = decryptError,
            onSubmit = { chars ->
                val rawEnvelope = pendingEncryptedEnvelope ?: return@EncryptedBackupDecryptPasswordDialog
                scope.launch {
                    isBackupBusy = true
                    decryptError = null
                    val validation = viewModel.validateEncryptedBackup(rawEnvelope, chars)
                    isBackupBusy = false
                    if (validation.isSuccess) {
                        pendingEncryptedPassword?.fill('\u0000')
                        pendingEncryptedPassword = chars
                        pendingEncryptedPreview = validation.getOrThrow().preview
                    } else {
                        chars.fill('\u0000')
                        decryptError = validation.exceptionOrNull()?.readableBackupMessage()
                            ?: "Incorrect password or corrupted backup."
                    }
                }
            },
            onDismiss = {
                pendingEncryptedEnvelope = null
                pendingEncryptedPassword?.fill('\u0000')
                pendingEncryptedPassword = null
                decryptError = null
            }
        )
    }

    // Backup preview & confirm restore dialog (plain JSON or decrypted .execbak)
    val activePreview = pendingEncryptedPreview ?: pendingPlainPreview
    if (activePreview != null && viewModel != null) {
        val isEncrypted = pendingEncryptedPreview != null
        OnboardingBackupConfirmDialog(
            preview = activePreview,
            isBusy = isBackupBusy,
            onConfirm = {
                scope.launch {
                    isBackupBusy = true
                    val res = if (isEncrypted) {
                        val envelope = pendingEncryptedEnvelope ?: return@launch
                        val pw = pendingEncryptedPassword ?: return@launch
                        viewModel.restoreEncryptedBackup(envelope, pw).also {
                            pw.fill('\u0000')
                        }
                    } else {
                        val raw = pendingPlainJson ?: return@launch
                        viewModel.restoreBackup(raw)
                    }
                    isBackupBusy = false
                    pendingEncryptedEnvelope = null
                    pendingEncryptedPreview = null
                    pendingEncryptedPassword = null
                    pendingPlainJson = null
                    pendingPlainPreview = null
                    if (res.isSuccess) {
                        isSubmitting = true
                        onSkip()
                    } else {
                        backupStatusError = "Restore failed (existing state preserved): ${
                            res.exceptionOrNull()?.readableBackupMessage() ?: "Unknown error"
                        }"
                    }
                }
            },
            onDismiss = {
                if (!isBackupBusy) {
                    pendingEncryptedEnvelope = null
                    pendingEncryptedPreview = null
                    pendingEncryptedPassword?.fill('\u0000')
                    pendingEncryptedPassword = null
                    pendingPlainJson = null
                    pendingPlainPreview = null
                }
            }
        )
    }
}

@Composable
internal fun OnboardingTopChrome(
    currentPage: Int,
    totalPages: Int,
    onDarkObsidian: Boolean,
    overridePrimaryInk: Color? = null,
    overrideMutedInk: Color? = null,
    overrideAccent: Color? = null,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val primaryInk = overridePrimaryInk ?: if (onDarkObsidian) Color.White else colors.textPrimary
    val mutedInk = overrideMutedInk ?: if (onDarkObsidian) Color(0xFFB4B6C2) else colors.textSecondary
    val trackColor = if (onDarkObsidian) Color.White.copy(alpha = 0.14f) else (overrideMutedInk ?: colors.border).copy(alpha = 0.25f)
    val progressColor = overrideAccent ?: if (onDarkObsidian) CrimsonGlow else colors.accent
    val progress by animateFloatAsState(
        targetValue = (currentPage + 1).toFloat() / totalPages.toFloat(),
        animationSpec = ExecutingMotionTokens.microSpec(ExecutingTheme.motionPolicy),
        label = "onboardingProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (canGoBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.a11y_back),
                        tint = primaryInk
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            Text(
                text = "Step ${currentPage + 1} of $totalPages",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = mutedInk
            )

            TextButton(
                onClick = onSkip,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.ui_skip),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = mutedInk
                )
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = progressColor,
            trackColor = trackColor
        )
    }
}

@Composable
internal fun OnboardingPage1Atmosphere(reduceMotion: Boolean) {
    val colors = ExecutingTheme.colors
    val active = rememberLifecycleAnimationActive()
    val pulse = if (!reduceMotion && active) {
        val transition = rememberInfiniteTransition(label = "page1CrimsonGlow")
        transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "crimsonBreath"
        ).value
    } else {
        1f
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    // Derived from the live accent token: airy Sapphire wash in Base Light,
                    // native edition/dark glow everywhere else.
                    colors.accent.copy(alpha = 0.13f * pulse),
                    colors.accent.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.24f),
                radius = w * 0.82f
            ),
            radius = w * 0.82f,
            center = Offset(w * 0.5f, h * 0.24f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accent.copy(alpha = 0.07f),
                    colors.accent.copy(alpha = 0f)
                ),
                center = Offset(w * 0.84f, h * 0.72f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.84f, h * 0.72f)
        )
    }
}
