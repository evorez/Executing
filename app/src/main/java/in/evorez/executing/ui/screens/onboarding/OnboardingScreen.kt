package `in`.evorez.executing.ui.screens.onboarding

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.OnboardingEditionSpec
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingPriorityArea
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingBrandRed
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.premium.EditionCompactThumbnail
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.screens.settings.EncryptedBackupDecryptPasswordDialog
import `in`.evorez.executing.ui.screens.settings.readableBackupMessage
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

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

private val ObsidianSurface = Color(0xFF111218)
private val CrimsonPrimary = Color(0xFFC81E3A)
private val CrimsonGlow = Color(0xFFE02848)
private val CrimsonDeep = Color(0xFF7D0F22)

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
private fun OnboardingTopChrome(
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
                        contentDescription = "Back",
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
                Text(
                    text = "Skip",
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
private fun OnboardingPage1Atmosphere(reduceMotion: Boolean) {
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

@Composable
private fun OnboardingPage1Beginning(
    isBackupBusy: Boolean,
    backupError: String?,
    onDismissError: () -> Unit,
    onGetStarted: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val heroReveal = remember { Animatable(if (policy.isOff) 1f else 0f) }
    LaunchedEffect(policy.isOff) {
        if (policy.isOff) {
            heroReveal.snapTo(1f)
        } else if (heroReveal.value < 1f) {
            heroReveal.animateTo(
                targetValue = 1f,
                animationSpec = ExecutingMotionTokens.contentSpec(policy)
            )
        }
    }

    // P3 Part 2: the welcome page is built strictly from semantic theme tokens, so Base Light
    // (WHITE + Sapphire) reads as the airy iOS look while Dark / AMOLED and the special editions
    // keep their own palette with zero white flashes or crimson leftovers.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    val v = heroReveal.value
                    alpha = v
                    val s = 0.96f + 0.04f * v
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Token-derived halo + logo tile (no hardcoded black disc, no crimson canvas art).
            Box(
                modifier = Modifier.size(112.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = colors.accent.copy(alpha = 0.07f))
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.18f),
                        radius = size.minDimension * 0.34f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.cardLarge))
                        .background(colors.surface)
                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.cardLarge)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = "Executing logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.sm))
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "EXECUTING",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textTertiary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Less intention.\nMore execution.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Build better habits, organize your day, and turn goals into progress.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Honest value pillars only. No fabricated user counts, no fake star ratings.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OnboardingValuePillar(icon = Icons.Outlined.CenterFocusStrong, label = "Distraction-free focus")
                OnboardingValuePillar(icon = Icons.Outlined.Lock, label = "Encrypted, local-first")
                OnboardingValuePillar(icon = Icons.Outlined.CheckCircle, label = "Built for daily execution")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (backupError != null) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.card),
                    color = colors.dangerSoft,
                    border = BorderStroke(ExecutingBorders.hairline, colors.danger.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = backupError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Dismiss",
                                tint = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onGetStarted,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    disabledContainerColor = colors.accent.copy(alpha = 0.45f),
                    disabledContentColor = colors.onAccent.copy(alpha = 0.75f)
                )
            ) {
                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onRestoreBackup,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                border = BorderStroke(ExecutingBorders.hairline, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = colors.textSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBackupBusy) "Reading Backup…" else "Restore Backup",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

/** One honest, token-driven value pillar row (laurel badge + label). */
@Composable
private fun OnboardingValuePillar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.card),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        shadowElevation = if (ExecutingTheme.resolved.shadowsEnabled) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
    }
}


@Composable
private fun OnboardingPage2Priorities(
    selectedPriorityIds: List<String>,
    limitMessage: String?,
    onTogglePriority: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = ExecutingTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Your Priorities",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent
                )
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accentBorder)
                ) {
                    val policy = ExecutingTheme.motionPolicy
                    AnimatedContent(
                        targetState = selectedPriorityIds.size,
                        transitionSpec = {
                            if (policy.isOff) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(ExecutingMotionTokens.microSpec(policy)) togetherWith
                                    fadeOut(ExecutingMotionTokens.microSpec(policy))
                            }
                        },
                        label = "priorityCount"
                    ) { count ->
                        Text(
                            text = "$count / ${OnboardingEngine.MAX_PRIORITY_SELECTIONS} selected",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Text(
                text = "What matters most to you?",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )

            Text(
                text = "Choose up to three areas to personalize your experience.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            AnimatedVisibility(visible = limitMessage != null) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accentBorder)
                ) {
                    Text(
                        text = limitMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OnboardingPriorityArea.entries.forEach { area ->
                    val isSelected = area.id in selectedPriorityIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .semantics {
                                selected = isSelected
                                contentDescription = "${area.title}, ${if (isSelected) "selected" else "not selected"}"
                            }
                            .clickable(role = Role.Checkbox) { onTogglePriority(area.id) },
                        shape = RoundedCornerShape(ExecutingRadii.md),
                        color = if (isSelected) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.accent else colors.border
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) colors.accent else colors.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = priorityIcon(area),
                                    contentDescription = null,
                                    tint = if (isSelected) colors.onAccent else colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = area.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = area.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            val checkScale by animateFloatAsState(
                                targetValue = if (isSelected) 1f else 0.85f,
                                animationSpec = ExecutingMotionTokens.pressSpring(ExecutingTheme.motionPolicy),
                                label = "priorityCheckScale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = checkScale
                                        scaleY = checkScale
                                    }
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.accent else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) colors.accent else colors.border,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = colors.onAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = if (selectedPriorityIds.isEmpty()) "Continue without selecting" else "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
            ) {
                Text("Skip setup and go to Home", color = colors.textSecondary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingPage3MakeItYours(
    entitlementState: EntitlementState,
    selectedEdition: AppEdition,
    selectedBase: BaseAppearance,
    selectedAccent: AccentPalette,
    onSelectEdition: (AppEdition) -> Unit,
    onSelectBase: (BaseAppearance) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val editions = remember(entitlementState) { OnboardingEngine.editionCatalog(entitlementState) }
    val initialPage = remember(editions, selectedEdition) {
        editions.indexOfFirst { it.edition == selectedEdition }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { editions.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.settledPage) {
        val focusedSpec = editions.getOrNull(pagerState.settledPage)
        if (focusedSpec != null && focusedSpec.isUnlocked && focusedSpec.edition != selectedEdition) {
            onSelectEdition(focusedSpec.edition)
        }
    }

    val isDarkPreview = when (selectedBase) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> isSystemInDarkTheme()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Make It Yours",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent
            )
            Text(
                text = "Choose your experience.",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "One system. Six ways to make it yours.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIndex ->
            val spec = editions[pageIndex]
            val isSelected = spec.edition == selectedEdition
            val pagePolicy = ExecutingTheme.motionPolicy
            val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                .let { kotlin.math.abs(it).coerceIn(0f, 1f) }
            Box(
                modifier = Modifier.graphicsLayer {
                    if (!pagePolicy.isOff) {
                        val s = 1f - 0.06f * pageOffset
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.24f * pageOffset
                    }
                }
            ) {
                OnboardingEditionCard(
                    spec = spec,
                    isSelected = isSelected,
                    isDarkPreview = isDarkPreview,
                    accentColor = accentPreviewColor(selectedAccent),
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pageIndex) }
                        if (spec.isUnlocked) {
                            onSelectEdition(spec.edition)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Carousel page dots (>= 48dp touch height)
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            editions.forEachIndexed { idx, spec ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .semantics {
                            contentDescription = "Preview ${spec.title} edition"
                            selected = active
                        }
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(idx) }
                            if (spec.isUnlocked) onSelectEdition(spec.edition)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 20.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.accent else colors.border)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Light / Dark / System + Accent Tone controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.lg),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            BaseAppearance.WHITE to "Light",
                            BaseAppearance.AMOLED to "Dark",
                            BaseAppearance.SYSTEM to "System"
                        ).forEach { (base, label) ->
                            val picked = selectedBase == base
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable { onSelectBase(base) },
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = if (picked) colors.accent else colors.surface,
                                border = BorderStroke(1.dp, if (picked) colors.accent else colors.border)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (picked) colors.onAccent else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Accent Tone",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AccentPalette.entries.forEach { accent ->
                            val picked = selectedAccent == accent
                            val swatchColor = accentPreviewColor(accent)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics {
                                        contentDescription = "${accent.label} accent"
                                        selected = picked
                                    }
                                    .clickable { onSelectAccent(accent) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (picked) 2.5.dp else 1.dp,
                                            color = if (picked) colors.textPrimary else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (picked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Continue with ${editions.firstOrNull { it.edition == selectedEdition }?.title ?: "Classic"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun OnboardingEditionCard(
    spec: OnboardingEditionSpec,
    isSelected: Boolean,
    isDarkPreview: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ExecutingRadii.xl))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ExecutingRadii.xl),
        color = if (isSelected) colors.accentSoft.copy(alpha = 0.55f) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingEditionMiniPreview(
                edition = spec.edition,
                isDark = isDarkPreview,
                accentColor = accentColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                if (!spec.isUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary)
                            Text("Pro", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                } else if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.accent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onAccent)
                            Text("Selected", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.onAccent)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight miniature component preview representing each of the 6 Editions without
 * mounting full Home screen graphs in the pager.
 */
internal data class OnboardingEditionSurfaceStyle(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardAltBg: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val cardRadius: androidx.compose.ui.unit.Dp,
    val headerFont: FontFamily
)

internal fun onboardingEditionSurfaceStyle(
    edition: AppEdition,
    isDark: Boolean,
    accentColor: Color,
    fallback: `in`.evorez.executing.ui.theme.ExecutingColors
): OnboardingEditionSurfaceStyle {
    return when (edition) {
        AppEdition.CLASSIC -> OnboardingEditionSurfaceStyle(
            bgTop = fallback.background,
            bgBottom = fallback.surfaceRecessed,
            cardBg = fallback.surfaceElevated,
            cardAltBg = fallback.surface,
            border = fallback.border,
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.14f),
            inkPrimary = fallback.textPrimary,
            inkSecondary = fallback.textSecondary,
            cardRadius = 16.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.VERTEX -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF090B0E) else Color(0xFFF2F4F8),
            bgBottom = if (isDark) Color(0xFF0E1218) else Color(0xFFE9EDF4),
            cardBg = if (isDark) Color(0xFF141820) else Color.White,
            cardAltBg = if (isDark) Color(0xFF1A202B) else Color(0xFFF7F9FC),
            border = if (isDark) Color(0xFF283142) else Color(0xFFD5DCE8),
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.15f),
            inkPrimary = if (isDark) Color(0xFFF4F6FA) else Color(0xFF11151E),
            inkSecondary = if (isDark) Color(0xFF98A3B8) else Color(0xFF535E73),
            cardRadius = 8.dp,
            headerFont = FontFamily.Monospace
        )
        AppEdition.NEON -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF060612) else Color(0xFF0E1124),
            bgBottom = if (isDark) Color(0xFF0B0E24) else Color(0xFF141834),
            cardBg = Color(0xFF121735),
            cardAltBg = Color(0xFF181E42),
            border = Color(0xFF00E5FF).copy(alpha = 0.36f),
            accent = Color(0xFF00E5FF),
            onAccent = Color(0xFF050814),
            accentSoft = Color(0xFF00E5FF).copy(alpha = 0.16f),
            inkPrimary = Color(0xFFF4F8FF),
            inkSecondary = Color(0xFF9CA8D2),
            cardRadius = 10.dp,
            headerFont = FontFamily.Monospace
        )
        AppEdition.LUMINA -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF0F1224) else Color(0xFFF5F1FC),
            bgBottom = if (isDark) Color(0xFF161A33) else Color(0xFFEDE7FA),
            cardBg = if (isDark) Color(0xFF1C213D) else Color(0xFFFFFFFF),
            cardAltBg = if (isDark) Color(0xFF242B4D) else Color(0xFFF7F4FD),
            border = if (isDark) Color(0xFF394170) else Color(0xFFE0D6F6),
            accent = Color(0xFF8B5CF6),
            onAccent = Color.White,
            accentSoft = Color(0xFF8B5CF6).copy(alpha = 0.16f),
            inkPrimary = if (isDark) Color(0xFFF4F2FF) else Color(0xFF1C1732),
            inkSecondary = if (isDark) Color(0xFFB3AFD6) else Color(0xFF5F5880),
            cardRadius = 20.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.MOCHI -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF181523) else Color(0xFFFFF7F1),
            bgBottom = if (isDark) Color(0xFF201C2F) else Color(0xFFFDF0E8),
            cardBg = if (isDark) Color(0xFF262138) else Color.White,
            cardAltBg = if (isDark) Color(0xFF2E2944) else Color(0xFFFFF2EA),
            border = if (isDark) Color(0xFF3F3859) else Color(0xFFF1DDD0),
            accent = Color(0xFFFF7A59),
            onAccent = Color.White,
            accentSoft = Color(0xFFFF7A59).copy(alpha = 0.17f),
            inkPrimary = if (isDark) Color(0xFFFDF8F5) else Color(0xFF281D2B),
            inkSecondary = if (isDark) Color(0xFFC2B7CC) else Color(0xFF6B5C70),
            cardRadius = 22.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.AURA -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF12110F) else Color(0xFFFAF6EE),
            bgBottom = if (isDark) Color(0xFF181613) else Color(0xFFF3EDE1),
            cardBg = if (isDark) Color(0xFF1E1C18) else Color(0xFFFFFDF9),
            cardAltBg = if (isDark) Color(0xFF26231E) else Color(0xFFF5EFE4),
            border = if (isDark) Color(0xFF35312A) else Color(0xFFE4DACB),
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.14f),
            inkPrimary = if (isDark) Color(0xFFF7F3EA) else Color(0xFF1E1B16),
            inkSecondary = if (isDark) Color(0xFFB7AF9F) else Color(0xFF6B6256),
            cardRadius = 14.dp,
            headerFont = FontFamily.Serif
        )
    }
}

/**
 * Lightweight miniature component preview representing each of the 6 Editions without
 * mounting full Home screen graphs in the pager.
 */
@Composable
private fun OnboardingEditionMiniPreview(
    edition: AppEdition,
    isDark: Boolean,
    @Suppress("UNUSED_PARAMETER") accentColor: Color
) {
    EditionCompactThumbnail(
        edition = edition,
        isDark = isDark,
        height = 186.dp
    )
}

@Composable
private fun OnboardingPage4FirstMission(
    selectedEdition: AppEdition,
    selectedBase: BaseAppearance,
    editionStyle: OnboardingEditionSurfaceStyle,
    selectedPersonaId: String,
    draftHabits: List<OnboardingStarterDraft>,
    selectedHabitIds: List<String>,
    isSubmitting: Boolean,
    onboardingError: String?,
    onDismissError: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onRenameHabit: (String, String) -> Unit,
    onAdjustTarget: (String, Int) -> Unit,
    onChangeSchedule: (String, `in`.evorez.executing.domain.model.ScheduleType, Int, Int) -> Unit,
    onChangeAppearance: (String, String, String) -> Unit,
    onAddCustomHabit: (String) -> Unit,
    onStartEmpty: () -> Unit,
    onStartExecuting: () -> Unit
) {
    val milestone = remember { OnboardingEngine.sevenDayMilestonePreview() }
    val editionTitle = remember(selectedEdition) {
        OnboardingEngine.editionCatalog().firstOrNull { it.edition == selectedEdition }?.title ?: "Classic"
    }
    val baseLabel = when (selectedBase) {
        BaseAppearance.WHITE -> "Light"
        BaseAppearance.AMOLED -> "Dark"
        BaseAppearance.SYSTEM -> "System"
    }
    var editingHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingText by rememberSaveable { mutableStateOf("") }
    var expandedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCustom by rememberSaveable { mutableStateOf(false) }
    var customHabitName by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your First Mission",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = editionStyle.accent
                )
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = editionStyle.accentSoft,
                    border = BorderStroke(1.dp, editionStyle.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "$editionTitle · $baseLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = editionStyle.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Start small.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = editionStyle.headerFont,
                    fontWeight = FontWeight.Bold
                ),
                color = editionStyle.inkPrimary
            )

            Text(
                text = "Toggle, rename, or customize your starter plan. You can edit everything later.",
                style = MaterialTheme.typography.bodyMedium,
                color = editionStyle.inkSecondary
            )

            // 7-day milestone preview grounded in DisciplineRank.INITIATE
            Surface(
                shape = RoundedCornerShape(editionStyle.cardRadius),
                color = editionStyle.accentSoft,
                border = BorderStroke(1.dp, editionStyle.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    `in`.evorez.executing.ui.components.DisciplineRankBadge(
                        rank = `in`.evorez.executing.domain.engine.DisciplineRank.INITIATE,
                        size = 48.dp,
                        unlocked = true,
                        showLockIndicator = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = milestone.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = editionStyle.inkPrimary
                        )
                        Text(
                            text = "${milestone.subtitle} · Unlocks after ${milestone.targetDays} qualifying days",
                            style = MaterialTheme.typography.bodySmall,
                            color = editionStyle.inkSecondary
                        )
                    }
                }
            }

            // Persona Starter Pack selector (no extra questionnaire)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val personaChoices = listOf(
                    "recommended" to "Recommended",
                    "student" to "Student",
                    "developer" to "Developer",
                    "fitness" to "Fitness",
                    "creator" to "Creator",
                    "minimalist" to "Minimalist",
                    "custom" to "Build Your Own"
                )
                personaChoices.forEach { (pid, label) ->
                    val active = selectedPersonaId == pid
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (active) editionStyle.accent else editionStyle.cardAltBg,
                        border = BorderStroke(1.dp, if (active) editionStyle.accent else editionStyle.border),
                        modifier = Modifier.clickable { onSelectPersona(pid) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) editionStyle.onAccent else editionStyle.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val p4Policy = ExecutingTheme.motionPolicy
                draftHabits.forEach { draft ->
                    val isSelected = draft.id in selectedHabitIds
                    val isEditing = editingHabitId == draft.id
                    val cardBg by androidx.compose.animation.animateColorAsState(
                        targetValue = if (isSelected) editionStyle.cardBg else editionStyle.cardAltBg,
                        animationSpec = ExecutingMotionTokens.microSpec(p4Policy),
                        label = "p4CardBg"
                    )
                    val cardBorder by androidx.compose.animation.animateColorAsState(
                        targetValue = if (isSelected) editionStyle.accent else editionStyle.border,
                        animationSpec = ExecutingMotionTokens.microSpec(p4Policy),
                        label = "p4CardBorder"
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.85f,
                        animationSpec = ExecutingMotionTokens.pressSpring(p4Policy),
                        label = "p4CheckScale"
                    )
                    Surface(
                        shape = RoundedCornerShape(editionStyle.cardRadius),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = "Toggle ${draft.name}"
                                        }
                                        .clickable(role = Role.Checkbox) { onToggleHabit(draft.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                            }
                                            .clip(CircleShape)
                                            .background(if (isSelected) editionStyle.accent else Color.Transparent)
                                            .border(1.5.dp, if (isSelected) editionStyle.accent else editionStyle.border, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = editionStyle.onAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                if (isEditing) {
                                    OutlinedTextField(
                                        value = editingText,
                                        onValueChange = { editingText = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (editingText.trim().isNotEmpty()) {
                                                    onRenameHabit(draft.id, editingText.trim())
                                                }
                                                editingHabitId = null
                                            }
                                        ),
                                        colors = executingTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (editingText.trim().isNotEmpty()) {
                                                onRenameHabit(draft.id, editingText.trim())
                                            }
                                            editingHabitId = null
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = "Save name", tint = editionStyle.accent)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { onToggleHabit(draft.id) },
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = draft.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = editionStyle.inkPrimary
                                        )
                                        val schedSuffix = when {
                                            draft.scheduleType == `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS && draft.scheduleDaysMask == 0b0011111 -> "weekdays"
                                            draft.scheduleType == `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY -> "${draft.frequencyTarget}x/wk"
                                            else -> "daily"
                                        }
                                        val targetLabel = when (draft.type) {
                                            HabitType.DURATION -> "${draft.durationMinutes} min · $schedSuffix"
                                            HabitType.NUMERICAL -> "${draft.targetValue.toInt()} ${draft.unit} · $schedSuffix".trim()
                                            else -> "${draft.category} · $schedSuffix"
                                        }
                                        Text(
                                            text = targetLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = editionStyle.inkSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingHabitId = draft.id
                                            editingText = draft.name
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit habit name",
                                            tint = editionStyle.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if ((draft.type == HabitType.DURATION || draft.type == HabitType.NUMERICAL) && isSelected && !isEditing) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "Target:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = editionStyle.inkSecondary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { onAdjustTarget(draft.id, -1) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(editionStyle.cardAltBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease target", tint = editionStyle.inkPrimary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = if (draft.type == HabitType.DURATION) "${draft.durationMinutes} min" else "${draft.targetValue.toInt()} ${draft.unit}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = editionStyle.inkPrimary
                                    )
                                    IconButton(
                                        onClick = { onAdjustTarget(draft.id, 1) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(editionStyle.cardAltBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Increase target", tint = editionStyle.inkPrimary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            if (isSelected && !isEditing) {
                                val isExpanded = expandedHabitId == draft.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        `in`.evorez.executing.ui.components.TaskIconTile(
                                            iconKey = draft.iconKey,
                                            category = draft.category,
                                            habitName = draft.name,
                                            colorKey = draft.colorKey,
                                            size = 24.dp
                                        )
                                        Text(
                                            text = when (draft.scheduleType) {
                                                `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
                                                `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY -> "${draft.frequencyTarget}x/wk"
                                                else -> "Daily"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = editionStyle.inkSecondary
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            expandedHabitId = if (isExpanded) null else draft.id
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 32.dp)
                                    ) {
                                        Text(
                                            text = if (isExpanded) "Hide options" else "Customize",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = editionStyle.accent
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 48.dp, end = 4.dp, top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                Triple("Daily", `in`.evorez.executing.domain.model.ScheduleType.DAILY, 0b1111111 to 1),
                                                Triple("Weekdays", `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS, 0b0011111 to 1),
                                                Triple("5x/wk", `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY, 0b1111111 to 5),
                                                Triple("3x/wk", `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY, 0b1111111 to 3)
                                            ).forEach { (label, st, maskFreq) ->
                                                val isSchedActive = draft.scheduleType == st &&
                                                    (st != `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY || draft.frequencyTarget == maskFreq.second) &&
                                                    (st != `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS || draft.scheduleDaysMask == maskFreq.first)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isSchedActive) editionStyle.accentSoft else editionStyle.cardAltBg)
                                                        .border(
                                                            1.dp,
                                                            if (isSchedActive) editionStyle.accent else editionStyle.border,
                                                            RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            onChangeSchedule(draft.id, st, maskFreq.first, maskFreq.second)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (isSchedActive) editionStyle.accent else editionStyle.inkSecondary
                                                    )
                                                }
                                            }
                                        }

                                        // Icon choices
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf("water", "book", "bolt", "walk", "meditate", "dumbbell", "moon", "focus").forEach { iconOpt ->
                                                val activeIcon = draft.iconKey.equals(iconOpt, ignoreCase = true)
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (activeIcon) editionStyle.accentSoft else editionStyle.cardAltBg)
                                                        .border(
                                                            1.dp,
                                                            if (activeIcon) editionStyle.accent else editionStyle.border,
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable {
                                                            onChangeAppearance(draft.id, iconOpt, draft.colorKey)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    `in`.evorez.executing.ui.components.TaskIconTile(
                                                        iconKey = iconOpt,
                                                        category = draft.category,
                                                        habitName = draft.name,
                                                        colorKey = draft.colorKey,
                                                        size = 22.dp
                                                    )
                                                }
                                            }
                                        }

                                        // Color swatches
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                "ACCENT" to editionStyle.accent,
                                                "EMERALD" to Color(0xFF10B981),
                                                "SKY" to Color(0xFF0EA5E9),
                                                "AMBER" to Color(0xFFF59E0B),
                                                "VIOLET" to Color(0xFF8B5CF6),
                                                "ROSE" to Color(0xFFF43F5E)
                                            ).forEach { (colorKeyOpt, dotColor) ->
                                                val activeColor = draft.colorKey.equals(colorKeyOpt, ignoreCase = true)
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                        .border(
                                                            width = if (activeColor) 2.dp else 1.dp,
                                                            color = if (activeColor) editionStyle.inkPrimary else Color.Transparent,
                                                            shape = CircleShape
                                                        )
                                                        .clickable {
                                                            onChangeAppearance(draft.id, draft.iconKey, colorKeyOpt)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showAddCustom) {
                Surface(
                    shape = RoundedCornerShape(editionStyle.cardRadius),
                    color = editionStyle.cardBg,
                    border = BorderStroke(1.dp, editionStyle.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customHabitName,
                            onValueChange = { customHabitName = it },
                            placeholder = { Text("e.g., Morning Mobility") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (customHabitName.trim().isNotEmpty()) {
                                        onAddCustomHabit(customHabitName)
                                        customHabitName = ""
                                        showAddCustom = false
                                    }
                                }
                            ),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddCustomHabit(customHabitName)
                                customHabitName = ""
                                showAddCustom = false
                            },
                            enabled = customHabitName.trim().isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = editionStyle.accent, contentColor = editionStyle.onAccent)
                        ) {
                            Text("Add")
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showAddCustom = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(1.dp, editionStyle.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = editionStyle.inkPrimary)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Custom Habit")
                }
            }

            if (onboardingError != null) {
                Surface(
                    shape = RoundedCornerShape(editionStyle.cardRadius),
                    color = CrimsonDeep.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, CrimsonGlow.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = onboardingError,
                            style = MaterialTheme.typography.bodySmall,
                            color = editionStyle.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", tint = editionStyle.inkPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onStartExecuting,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = editionStyle.accent,
                    contentColor = editionStyle.onAccent
                )
            ) {
                Text(
                    text = if (isSubmitting) "Starting…" else "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            TextButton(
                onClick = onStartEmpty,
                enabled = !isSubmitting,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Start without adding habits",
                    style = MaterialTheme.typography.labelLarge,
                    color = editionStyle.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun OnboardingBackupConfirmDialog(
    preview: BackupPreview,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val dateLabel = remember(preview.exportedAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(preview.exportedAtMillis))
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = {
            Text(
                text = if (preview.isEncryptedPortable) "Restore Encrypted Backup" else "Restore Backup",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Exported: $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text(
                    text = "${preview.habitCount} habits · ${preview.taskCount} tasks · ${preview.habitLogCount} logs · ${preview.journalCount} journal entries",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )
                Text(
                    text = "Your restored settings and edition will be preserved, and you'll land straight on your Home dashboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(if (isBusy) "Restoring…" else "Restore & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

internal fun accentPreviewColor(accent: AccentPalette): Color {
    return runCatching { Color(android.graphics.Color.parseColor(accent.hexPreview)) }
        .getOrElse { CrimsonPrimary }
}

private fun priorityIcon(area: OnboardingPriorityArea): ImageVector = when (area) {
    OnboardingPriorityArea.HEALTH_FITNESS -> Icons.Outlined.FitnessCenter
    OnboardingPriorityArea.FOCUS_PRODUCTIVITY -> Icons.Outlined.CenterFocusStrong
    OnboardingPriorityArea.STUDY_LEARNING -> Icons.Outlined.AutoStories
    OnboardingPriorityArea.DISCIPLINE -> Icons.Outlined.Shield
    OnboardingPriorityArea.SLEEP_RECOVERY -> Icons.Outlined.Bedtime
    OnboardingPriorityArea.CAREER_GROWTH -> Icons.Outlined.TrendingUp
    OnboardingPriorityArea.PERSONAL_DEVELOPMENT -> Icons.Outlined.Bolt
    OnboardingPriorityArea.MENTAL_WELLBEING -> Icons.Outlined.SelfImprovement
}
