package `in`.evorez.executing.ui.screens.home

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.TopPriorityItem
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    reviews: List<ReviewRecordEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    onToggleHabit: (HabitEntity) -> Unit,
    onToggleTopThree: (HabitEntity) -> Unit,
    onLogHabitDelta: (HabitEntity, Double) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitCreator: () -> Unit,
    onOpenHabitNumericLog: (HabitEntity) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFocus: () -> Unit = {},
    onOpenWeeklyReview: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogMood: (Int) -> Unit,
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    onSaveHabit: (HabitEntity) -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAppearanceStudio: () -> Unit = {},
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    activeCommitments: List<CommitmentChallengeEntity> = emptyList(),
    onCompleteCommitment: (CommitmentChallengeEntity) -> Unit = {},
    onDismissCommitment: (CommitmentChallengeEntity) -> Unit = {},
    lastVariableRewardOutcome: VariableRewardOutcome? = null,
    onDismissVariableReward: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val reducedMotion = ExecutingTheme.reduceMotion
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }

    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val isViewingToday = selectedDate == today

    val todayLogsMap = remember(allLogs, selectedDateIso) {
        allLogs.filter { it.dateIso == selectedDateIso }.associateBy { it.habitId }
    }
    val classicTasksForDate = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
            .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.title })
    }

    val scheduledToday = remember(allHabits, todayLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, todayLogsMap, selectedDate)
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }

    val topPriorityResolution = remember(selectedDate, allHabits, todayLogsMap, allTasks, settings.skippedTaskKeys, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = todayLogsMap,
            allTasks = allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityItems = topPriorityResolution.topPriorities

    val todayUnifiedStats = remember(allHabits, allLogs, selectedDate, today) {
        ExecutionStatsCalculator.computeStats(allHabits, allLogs, selectedDate, selectedDate, today = today)
    }
    val todaySummary = todayUnifiedStats.completionSummary
    val completedToday = todaySummary.completedCount
    val effectiveScheduledToday = todaySummary.scheduledCount
    val completionFraction = todaySummary.fraction
    val todayRatePercent = todaySummary.ratePercent
    val topCurrentStreak = remember(todayUnifiedStats) {
        todayUnifiedStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
    }

    var tickPulseCounter by remember { mutableIntStateOf(0) }
    var streakBannerTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val streakScale = remember { Animatable(1f) }
    val homePolicy = ExecutingTheme.motionPolicy
    LaunchedEffect(tickPulseCounter, topCurrentStreak, homePolicy.isOff) {
        if (tickPulseCounter > 0 && !homePolicy.isOff && !reducedMotion) {
            val tokens = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.tokensFor(homePolicy)
            streakScale.snapTo(1f)
            streakScale.animateTo(
                targetValue = tokens.completionPulseScale.coerceAtLeast(1.06f),
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec(homePolicy)
            )
            streakScale.animateTo(
                targetValue = 1f,
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.bounceSpring(homePolicy)
            )
        } else {
            streakScale.snapTo(1f)
        }
    }
    LaunchedEffect(streakBannerTarget, tickPulseCounter) {
        if (streakBannerTarget != null) {
            delay(2500L)
            streakBannerTarget = null
        }
    }

    val weekDays = remember(today, weekOffset) {
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(weekOffset.toLong())
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val bottomClearance = LocalExecutingBottomClearance.current

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else {
            null
        }
    }

    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    var photoErrorNote by rememberSaveable { mutableStateOf<String?>(null) }
    var showTodaysExecution by rememberSaveable { mutableStateOf(true) }
    var showCompletedExecution by rememberSaveable { mutableStateOf(false) }
    val profilePhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { updatedPath ->
            photoErrorNote = null
            onUpdateSettings { it.copy(profilePhotoPath = updatedPath) }
        },
        onError = { msg -> photoErrorNote = msg }
    )

    // Curated semantic hues for refined multi-color polish (non-monotonous, non-rainbow)
    val flameAmber = Color(0xFFFF9F43)
    val emeraldTint = if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669)
    val lavenderTint = if (colors.isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val indigoTint = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingHeaderBarRow(
            modifier = Modifier.executingTopSafePadding(),
            horizontalPadding = 16.dp,
            verticalPadding = 8.dp,
            leftContent = { maxLeftWidth ->
                ExecutingTopLeftBrand(
                    editionSuffix = null,
                    textColor = colors.textPrimary,
                    iconSize = 36.dp,
                    fontSize = 18.sp,
                    letterSpacing = 0.85.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxWidth = maxLeftWidth
                )
            },
            centerBadge = {
                HomeRankHeaderBadge(
                    rankingState = rankingState,
                    rewardsSnapshot = rewardsSnapshot,
                    isDark = colors.isDark,
                    onClick = onOpenRanksAndRewards,
                    fillWidth = false
                )
            },
            rightContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val themeToggleInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .border(ExecutingBorders.hairline, colors.borderSubtle, CircleShape)
                            .combinedClickable(
                                interactionSource = themeToggleInteraction,
                                indication = ripple(bounded = true, radius = 18.dp),
                                onClick = {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.withUnifiedDarkMode(!colors.isDark) }
                                },
                                onLongClick = {
                                    haptics.segmentSwitch()
                                    onOpenAppearanceStudio()
                                }
                            )
                            .semantics {
                                contentDescription = if (colors.isDark) {
                                    "Switch to Light mode. Long press to open Appearance Studio"
                                } else {
                                    "Switch to Dark mode. Long press to open Appearance Studio"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = if (colors.isDark) flameAmber else colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                            .border(ExecutingBorders.hairline, colors.accentBorder, CircleShape)
                            .clickable {
                                haptics.buttonPress()
                                showProfileSheet = true
                            }
                            .semantics { contentDescription = "Open Profile & Settings" },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = avatarBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.a11y_profile_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (settings.userName.trim().isNotEmpty()) {
                            Text(
                                text = settings.userName.trim().first().uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = stringResource(R.string.a11y_profile),
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = streakBannerTarget != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            streakBannerTarget?.let { (hId, hName) ->
                val bannerPhase4 = LocalPhase4Actions.current
                val liveStreak = (todayUnifiedStats.habitStats[hId]?.currentStreak ?: 0).coerceAtLeast(1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(flameAmber.copy(alpha = 0.16f))
                        .border(ExecutingBorders.hairline, flameAmber.copy(alpha = 0.45f), RoundedCornerShape(ExecutingRadii.pill))
                        .clickable {
                            haptics.buttonPress()
                            bannerPhase4?.openStreakDetails?.invoke()
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = flameAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$liveStreak day streak · $hName",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    val homeListState = rememberLazyListState()
    val classicWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.CLASSIC)
    }
    val rawClassicBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, allBlocks, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            allBlocks = allBlocks,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val classicBoardMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawClassicBoardData)
    val classicBoardData = remember(rawClassicBoardData, classicBoardMetrics) {
        rawClassicBoardData.copy(precomputedMetrics = classicBoardMetrics)
    }

    val openGalleryForSlot: (UniversalWidgetPlacement) -> Unit = { slot ->
        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
            galleryTargetPlacement = slot
            replacingWidgetId = null
            showWidgetGallery = true
        }
    }
    val openReplaceForWidget: (String, UniversalWidgetPlacement) -> Unit = { id, slot ->
        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
            galleryTargetPlacement = slot
            replacingWidgetId = id
            showWidgetGallery = true
        }
    }
    val logHydrationClassic: () -> Unit = {
        val water = trackers.firstOrNull {
            it.key == "water" || it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
        } ?: trackers.firstOrNull()
        if (water != null) {
            val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
            val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
            onLogTrackerValue(water.id, todayIso, cur + delta)
            haptics.habitCheck(true)
        }
    }
    val phase4Actions = LocalPhase4Actions.current
    val nowMinutes = remember(today) { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
    val smartNextRecommendation = remember(
        settings.showSmartNextAction,
        settings.showDayClosingPrompt,
        settings.dismissedNextActionDateIso,
        settings.dismissedNextActionKeys,
        settings.dayClosingCompletedDateIso,
        settings.waterCupSizeMl,
        settings.activeFocusRunning,
        settings.activeFocusAccumulatedMs,
        settings.activeFocusLinkedHabitId,
        settings.activeFocusLinkedTaskId,
        settings.activeFocusLinkedGoalId,
        settings.activeFocusLabel,
        activeHabits,
        allLogs,
        allTasks,
        allBlocks,
        trackers,
        today,
        nowMinutes
    ) {
        if (!settings.showSmartNextAction) null
        else SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = nowMinutes,
            habits = activeHabits,
            habitLogs = allLogs,
            tasks = allTasks,
            blocks = allBlocks,
            trackers = trackers,
            settings = settings
        )
    }

    val densityTokens = ExecutingTheme.density
    val homeHorizontalInset = densityTokens.horizontalMargin
    val homeSectionGap = densityTokens.listSpacing
    val homeTopInset = 4.dp
    ClassicHomeBody(
        settings = settings,
        today = today,
        selectedDate = selectedDate,
        scheduledToday = scheduledToday,
        todayLogsMap = todayLogsMap,
        completedCount = completedToday,
        totalCount = effectiveScheduledToday,
        streakDays = topCurrentStreak,
        topPriorityHabits = topPriorityItems.filterIsInstance<TopPriorityItem.HabitPriority>().map { it.habit },
        allTasks = classicTasksForDate,
        onSelectDate = { date -> selectedDateIso = date.toString() },
        onOpenHabitDetail = onOpenHabitDetail,
        onToggleHabit = onToggleHabit,
        onOpenTasks = onOpenTasks,
        onCustomizeWidgets = {
            galleryTargetPlacement = UniversalWidgetPlacement.HOME_BOTTOM
            replacingWidgetId = null
            showWidgetGallery = true
        },
        bottomClearance = bottomClearance,
        // The quick-access strip every edition carries; the CLASSIC list renders it as its
        // first row so the screen stays one calm list.
        header = { `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip() }
    )

    if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.CLASSIC,
            currentLayout = classicWidgetLayout,
            data = classicBoardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(classicWidgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                showWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(classicWidgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                replacingWidgetId = null
                showWidgetGallery = false
            },
            onDismiss = {
                replacingWidgetId = null
                showWidgetGallery = false
            }
        )
    }
        }

    if (showProfileSheet) {
        var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }
        var draftPhotoPath by rememberSaveable(settings.profilePhotoPath) { mutableStateOf(settings.profilePhotoPath) }
        var sheetBitmap by remember { mutableStateOf(avatarBitmap) }

        LaunchedEffect(settings.profilePhotoPath) {
            draftPhotoPath = settings.profilePhotoPath
        }

        LaunchedEffect(draftPhotoPath) {
            sheetBitmap = if (draftPhotoPath.isNotBlank()) {
                withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(draftPhotoPath) }
            } else null
        }

        val launchSafePhotoPicker = {
            if (sheetBitmap != null) {
                profilePhotoController.openActionMenu()
            } else {
                profilePhotoController.launchPicker()
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            containerColor = colors.surfaceElevated,
            shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.a11y_profile),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.Start)
                )

                val profilePhase4 = LocalPhase4Actions.current
                val profileMaxAura = profilePhase4?.isMaxAuraActive == true
                MaxAuraAvatarFrame(
                    enabled = profileMaxAura,
                    size = 84.dp,
                    liteMode = settings.liteMode,
                    reduceMotion = reducedMotion
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                            .border(ExecutingBorders.standard, colors.accentBorder, CircleShape)
                            .clickable { launchSafePhotoPicker() },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = sheetBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.a11y_profile_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.a11y_choose_photo),
                                tint = colors.accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { launchSafePhotoPicker() }) {
                        Text(
                            text = if (sheetBitmap != null) "Photo options" else "Choose from Photos",
                            color = colors.accent
                        )
                    }
                    if (sheetBitmap != null && draftPhotoPath.isNotBlank()) {
                        TextButton(onClick = {
                            draftPhotoPath = ""
                            sheetBitmap = null
                        }) {
                            Text(stringResource(R.string.a11y_remove), color = colors.textSecondary)
                        }
                    }
                }

                photoErrorNote?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning
                    )
                }

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text(stringResource(R.string.ui_your_name)) },
                    placeholder = { Text(stringResource(R.string.ui_used_in_your_home_greeting)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                ProfileFeaturedBadgeStrip(
                    highestRank = rankingState.highestEarnedRank,
                    featuredRank = profilePhase4?.featuredBadgeRank,
                    maxAuraActive = profileMaxAura,
                    liteMode = settings.liteMode,
                    reduceMotion = reducedMotion,
                    onClick = {
                        showProfileSheet = false
                        onOpenRanksAndRewards()
                    }
                )

                ExecutingCard(
                    onClick = {
                        haptics.buttonPress()
                        showProfileSheet = false
                        onOpenPremiumPlans()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        `in`.evorez.executing.ui.components.premium.ExecutingMonogramMark(size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_executing_premium),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_free),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                ExecutingCard(
                    onClick = {
                        haptics.buttonPress()
                        showProfileSheet = false
                        profilePhase4?.openLibrary?.invoke()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceRecessed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_executing_library),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_books_applied_learning),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                ExecutingCard(
                    onClick = {
                        haptics.buttonPress()
                        showProfileSheet = false
                        onOpenSettings()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceRecessed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.a11y_settings),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_appearance_lite_mode_backup_preferences),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics.saveSuccess()
                        val clean = draftName.trim()
                        onUpdateSettings {
                            it.copy(
                                userName = clean,
                                profilePhotoPath = draftPhotoPath
                            )
                        }
                        showProfileSheet = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.ui_save_profile))
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
