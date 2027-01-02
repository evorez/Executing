package `in`.evorez.executing.ui.screens.home

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.TopPriorityItem
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.resolveSemanticCategoryColor
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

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
    onDismissVariableReward: () -> Unit = {},
    focusSessions: List<`in`.evorez.executing.data.db.FocusSessionEntity> = emptyList()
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
    var showTodaysExecution by rememberSaveable { mutableStateOf(false) }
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

    if (settings.appEdition != AppEdition.CLASSIC) Column(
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
    // iOS 18 base appearance (CLASSIC only): the classic list below stays intact as the fallback.
    if (settings.appEdition == AppEdition.CLASSIC) {
        val ios18 = `in`.evorez.executing.ui.theme.Ios18Light
        val ios18Haptics = haptics
        val ios18WeeklyActivity = remember(allHabits, allLogs, today) {
            (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                val stats = ExecutionStatsCalculator.computeStats(allHabits, allLogs, day, day, today = today)
                val summary = stats.completionSummary
                if (summary.scheduledCount <= 0) 0.08f
                else summary.fraction.coerceIn(0.08f, 1f)
            }
        }
        val ios18PreviousWeekRate = remember(allHabits, allLogs, today, settings.scoreWeights) {
            val start = today.minusDays(7)
            val end = today.minusDays(1)
            ExecutionScoreCalculator.calculateForRange(
                startDate = start,
                endDate = end,
                habits = allHabits,
                logs = allLogs,
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                today = today
            ).totalScore
        }
        val ios18ScoreToday = todayUnifiedStats.periodScore.totalScore
        val ios18ScoreDelta = if (ios18ScoreToday != null && ios18PreviousWeekRate != null) {
            ios18ScoreToday - ios18PreviousWeekRate
        } else { null }
        val ios18WaterTracker = remember(trackers) {
            trackers.firstOrNull {
                it.key == "water" || it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
            }
        }
        val ios18WaterLogs = remember(ios18WaterTracker, trackerLogs, todayIso) {
            val trackerId = ios18WaterTracker?.id ?: return@remember emptyList()
            trackerLogs.filter { it.trackerId == trackerId && it.dateIso == todayIso }
        }
        val ios18WaterCups = remember(ios18WaterLogs, ios18WaterTracker, settings.waterCupSizeMl) {
            val tracker = ios18WaterTracker ?: return@remember 0
            val cupDelta = LinkedTrackerEngine
                .waterCupDeltaInTrackerUnit(tracker, settings.waterCupSizeMl)
                .takeIf { it > 0.0 } ?: 1.0
            val value = ios18WaterLogs.firstOrNull()?.value ?: 0.0
            (value / cupDelta).toInt().coerceAtLeast(0)
        }
        val ios18WaterTargetCups = remember(ios18WaterTracker, settings.waterCupSizeMl) {
            val tracker = ios18WaterTracker ?: return@remember 8
            val cupDelta = LinkedTrackerEngine
                .waterCupDeltaInTrackerUnit(tracker, settings.waterCupSizeMl)
                .takeIf { it > 0.0 } ?: 1.0
            ((tracker.dailyTarget ?: (8.0 * cupDelta)) / cupDelta).toInt().coerceAtLeast(1)
        }
        val ios18FocusMinutes = remember(focusSessions, today) {
            val todayIsoFocus = today.toString()
            var total = 0
            for (session in focusSessions) {
                if (session.dateIso == todayIsoFocus && session.phase == `in`.evorez.executing.domain.model.FocusSessionPhase.WORK) {
                    total += session.elapsedSeconds
                }
            }
            total / 60
        }
        val ios18NextUpTitle = when {
            smartNextRecommendation != null -> smartNextRecommendation.title
            settings.activeFocusRunning -> settings.activeFocusLabel.ifBlank { "Deep Work" }
            else -> ""
        }
        val ios18NextUpSubtitle = when {
            settings.activeFocusRunning -> settings.activeFocusLabel.trim().ifBlank { "Deep Work" }
            smartNextRecommendation != null -> smartNextRecommendation.reasonTag
            else -> ""
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ios18.canvas)
                .executingTopSafePadding()
        ) {
            ExecutingHeaderBarRow(
                modifier = Modifier.padding(horizontal = 0.dp),
                horizontalPadding = 16.dp,
                verticalPadding = 6.dp,
                leftContent = { maxLeftWidth ->
                    ExecutingTopLeftBrand(
                        editionSuffix = null,
                        textColor = ios18.ink,
                        iconSize = 30.dp,
                        fontSize = 17.sp,
                        letterSpacing = 0.85.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxWidth = maxLeftWidth
                    )
                },
                centerBadge = {},
                rightContent = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val ios18ProfileLabel = stringResource(R.string.a11y_profile)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ios18.card)
                                .border(0.5.dp, ios18.cardStroke, CircleShape)
                                .clickable { ios18Haptics.buttonPress(); showProfileSheet = true }
                                .semantics { contentDescription = ios18ProfileLabel },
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
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.a11y_profile),
                                    tint = ios18.violet,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            )
            Ios18HomeBody(
                palette = ios18,
                settingsGreetingEnabled = settings.showGreetings,
                greetingText = run {
                    val trimmedName = settings.userName.trim()
                    val timeWord = when (nowMinutes / 60) {
                        in 4..11 -> "Good morning"
                        in 12..16 -> "Good afternoon"
                        else -> "Good evening"
                    }
                    if (trimmedName.isNotEmpty()) "$timeWord, $trimmedName" else timeWord
                },
                selectedDate = selectedDate,
                today = today,
                weekDays = weekDays,
                completedCount = completedToday,
                scheduledCount = effectiveScheduledToday,
                todayRatePercent = todayRatePercent,
                scorePercent = ios18ScoreToday ?: todayRatePercent,
                scoreDeltaPercent = ios18ScoreDelta,
                streakDays = topCurrentStreak,
                weeklyActivity = ios18WeeklyActivity,
                nextUpTitle = ios18NextUpTitle,
                nextUpSubtitle = ios18NextUpSubtitle,
                focusPaused = !settings.activeFocusRunning && settings.activeFocusAccumulatedMs > 0L,
                waterCups = ios18WaterCups,
                waterTargetCups = ios18WaterTargetCups,
                focusMinutes = ios18FocusMinutes,
                focusGoalMinutes = settings.focusDailyGoalMinutes,
                hasQuickActions = phase4Actions != null,
                onSelectDate = { iso -> selectedDateIso = iso; weekOffset = 0 },
                onResetToday = { selectedDateIso = todayIso; weekOffset = 0 },
                onOpenStreakDetails = { phase4Actions?.openStreakDetails?.invoke() },
                onOpenFocus = onOpenFocus,
                onOpenTasks = onOpenTasks,
                onOpenStats = onOpenStats,
                onQuickCapture = { phase4Actions?.openQuickCapture?.invoke() },
                onOpenInbox = { phase4Actions?.openInbox?.invoke() },
                onOpenTimetable = { phase4Actions?.openTimetableImport?.invoke() },
                onDismissNextUp = { smartNextRecommendation?.let { phase4Actions?.dismissSmartNextAction?.invoke(it.key) } },
                onAddWater = {
                    val tracker = ios18WaterTracker
                    if (tracker != null) {
                        onLogTrackerValue(
                            tracker.id,
                            todayIso,
                            (trackerLogs.firstOrNull { it.trackerId == tracker.id && it.dateIso == todayIso }?.value ?: 0.0) +
                                LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, settings.waterCupSizeMl)
                        )
                        ios18Haptics.habitCheck(true)
                    }
                },
                isViewingToday = isViewingToday,
                bottomClearance = bottomClearance
            )
        }
    } else LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = densityTokens.horizontalMargin,
            end = densityTokens.horizontalMargin,
            top = 4.dp,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
            item(key = "classic_home_top_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.CLASSIC,
                    layout = classicWidgetLayout,
                    data = classicBoardData,
                    editMode = widgetEditMode,
                    sectionTitle = "PINNED TOP",
                    lazyListState = homeListState,
                    placement = UniversalWidgetPlacement.HOME_TOP,
                    showHeaderWhenEmpty = false,
                    onEnterEditMode = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                            widgetEditMode = true
                        }
                    },
                    onExitEditMode = { widgetEditMode = false },
                    onOpenGalleryForPlacement = openGalleryForSlot,
                    onReplaceWidget = openReplaceForWidget,
                    onUpdateLayout = { next ->
                        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                    },
                    onToggleHabitToday = onToggleHabit,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus,
                    onOpenHabits = onOpenTasks,
                    onOpenInsights = onOpenStats,
                    onOpenGoals = onOpenGoals,
                    onLogHydration = logHydrationClassic,
                    onToggleDiscipline = {
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
                    }
                )
            }

            if (settings.showGreetings) {
                item(key = "classic_compact_greeting") {
                    val trimmedName = settings.userName.trim()
                    val timeWord = when (nowMinutes / 60) {
                        in 4..11 -> "Good morning"
                        in 12..16 -> "Good afternoon"
                        else -> "Good evening"
                    }
                    val greetingText = if (trimmedName.isNotEmpty()) "$timeWord, $trimmedName" else timeWord
                    val dateLabel = remember(selectedDate, today) {
                        val fmt = java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)
                        if (selectedDate == today) "Today · ${selectedDate.format(fmt)}" else selectedDate.format(fmt)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            // P3: single iOS-style large title + one muted caption. No slogans.
                            Text(
                                text = greetingText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textTertiary
                            )
                        }
                        if (!isViewingToday || weekOffset != 0) {
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = colors.accentSoft,
                                border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable {
                                        haptics.calendarSelect()
                                        selectedDateIso = todayIso
                                        weekOffset = 0
                                    }
                            ) {
                                Text(stringResource(R.string.a11y_today),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "week_strip") {
                    ExecutingCard(customPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.calendarSelect()
                                        weekOffset -= 1
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.a11y_previous_week),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val weekLabel = remember(weekDays) {
                                        val fmt = java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
                                        "${weekDays.first().format(fmt)} – ${weekDays.last().format(fmt)}"
                                    }
                                    Text(
                                        text = weekLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary
                                    )
                                    if (!settings.showGreetings && (!isViewingToday || weekOffset != 0)) {
                                        Surface(
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.accentSoft,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                                .clickable {
                                                    haptics.calendarSelect()
                                                    selectedDateIso = todayIso
                                                    weekOffset = 0
                                                }
                                        ) {
                                            Text(stringResource(R.string.a11y_today),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.accent,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.calendarSelect()
                                        weekOffset += 1
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.a11y_next_week),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                weekDays.forEach { d ->
                                    val iso = d.toString()
                                    val isFuture = d.isAfter(today)
                                    val isToday = d == today
                                    val isSelected = iso == selectedDateIso
                                    val daySummary = remember(allHabits, allLogs, d, today, isFuture) {
                                        if (isFuture) null
                                        else {
                                            val dLogs = allLogs.filter { it.dateIso == iso }.associateBy { it.habitId }
                                            ExecutionStatsCalculator.summarizeDay(allHabits, dLogs, d, today)
                                        }
                                    }
                                    val isFull = daySummary != null && daySummary.scheduledCount > 0 &&
                                        daySummary.completedCount == daySummary.scheduledCount
                                    val isPartial = daySummary != null && daySummary.completedCount > 0 && !isFull

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) colors.accentSoft.copy(alpha = 0.7f) else Color.Transparent)
                                            .clickable {
                                                haptics.calendarSelect()
                                                selectedDateIso = iso
                                            }
                                            .padding(vertical = 5.dp)
                                            .alpha(if (isFuture && !isSelected) 0.55f else 1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                isSelected -> colors.accent
                                                isToday -> colors.textPrimary
                                                else -> colors.textTertiary
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isFull -> emeraldTint
                                                        isSelected -> colors.accent
                                                        isPartial -> colors.accentSoft
                                                        else -> colors.surface
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday && !isSelected) ExecutingBorders.standard else ExecutingBorders.hairline,
                                                    color = when {
                                                        isFull -> emeraldTint
                                                        isSelected -> colors.accent
                                                        isToday -> colors.accentBorder
                                                        else -> colors.border
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when {
                                                isFull -> Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = stringResource(R.string.a11y_completed),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                else -> Text(
                                                    text = d.dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = when {
                                                        isSelected -> colors.onAccent
                                                        isPartial -> colors.accent
                                                        isToday -> colors.textPrimary
                                                        else -> colors.textSecondary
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

            item(key = "progress_ring") {
                ExecutingCard(
                    elevated = true,
                    customPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = completionFraction,
                            centerLabel = todayRatePercent?.let { "$it%" } ?: "",
                            centerSubLabel = if (todayRatePercent == null) "No Data" else null,
                            size = 86.dp,
                            strokeWidth = 6.dp,
                            progressColor = if (completionFraction >= 1f) emeraldTint else colors.accent
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                `in`.evorez.executing.ui.components.ExecutingAnimatedCounter(
                                    valueText = if (effectiveScheduledToday == 0) "No tasks" else "$completedToday / $effectiveScheduledToday",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.textPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = streakScale.value
                                            scaleY = streakScale.value
                                        }
                                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                                        .background(if (topCurrentStreak > 0) flameAmber.copy(alpha = 0.16f) else colors.surfaceMuted)
                                        .border(
                                            ExecutingBorders.hairline,
                                            if (topCurrentStreak > 0) flameAmber.copy(alpha = 0.45f) else colors.borderSubtle,
                                            RoundedCornerShape(ExecutingRadii.pill)
                                        )
                                        .clickable {
                                            haptics.buttonPress()
                                            phase4Actions?.openStreakDetails?.invoke()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = stringResource(R.string.a11y_streak),
                                        tint = if (topCurrentStreak > 0) flameAmber else colors.textTertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    `in`.evorez.executing.ui.components.ExecutingAnimatedCounter(
                                        valueText = "${topCurrentStreak}d",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (topCurrentStreak > 0) flameAmber else colors.textSecondary
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    effectiveScheduledToday == 0 -> if (isViewingToday) "no tasks scheduled today" else "nothing scheduled for this day"
                                    isViewingToday -> "tasks completed today"
                                    else -> "tasks completed on ${selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
                item(key = "home_at_risk_banner") {
                    `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                        habits = activeHabits,
                        logs = allLogs,
                        dismissedKeys = settings.dismissedRiskHabitKeys,
                        onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                        onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                    )
                }
            }

            if (smartNextRecommendation != null && phase4Actions != null) {
                item(key = "smart_next_action_card") {
                    SmartNextActionCard(
                        recommendation = smartNextRecommendation,
                        onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                        onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                        onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                    )
                }
            }

            if (phase4Actions != null) {
                item(key = "smart_productivity_strip") {
                    `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
                }
            }

            if (topPriorityItems.isNotEmpty()) {
                item(key = "top_3_section") {
                    ExecutingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Brush.verticalGradient(listOf(colors.accent, lavenderTint)))
                                )
                                Text(stringResource(R.string.ui_top_3_priorities), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                            Text(stringResource(R.string.ui_all_tasks),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable(onClick = onOpenTasks)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            topPriorityItems.forEachIndexed { idx, priorityItem ->
                                when (priorityItem) {
                                    is TopPriorityItem.HabitPriority -> {
                                        val task = priorityItem.habit
                                        val log = todayLogsMap[task.id]
                                        val dayState = HabitScheduleEngine.resolveDayState(task, selectedDate, log, today)
                                        val isDone = dayState == HabitDayState.COMPLETED
                                        val isSkipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                                        val catTint = resolveSemanticCategoryColor(task.iconKey, task.category, colors.isDark, colors.accent)
                                        val selectedIso = selectedDate.toString()

                                        ExecutingSwipeActionRow(
                                            enabled = isViewingToday && phase4Actions != null,
                                            isCompleted = isDone,
                                            isSkipped = isSkipped,
                                            shape = RoundedCornerShape(12.dp),
                                            liteMode = settings.liteMode,
                                            reduceMotion = reducedMotion,
                                            onSwipeComplete = {
                                                tickPulseCounter++
                                                streakBannerTarget = task.id to task.name
                                                phase4Actions?.swipeCompleteHabit?.invoke(task, selectedIso)
                                            },
                                            onSwipeSkip = {
                                                phase4Actions?.swipeSkipHabit?.invoke(task, selectedIso)
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(colors.surfaceElevated.copy(alpha = 0.55f))
                                                    .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(12.dp))
                                                    .combinedClickable(
                                                        onClick = { onOpenHabitDetail(task.id) },
                                                        onLongClick = {
                                                            if (isViewingToday && (task.type == HabitType.NUMERICAL || task.type == HabitType.DURATION)) {
                                                                haptics.buttonPress()
                                                                onOpenHabitNumericLog(task)
                                                            }
                                                        }
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "0${idx + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum",
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isDone) colors.textTertiary else catTint
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                TaskIconTile(
                                                    iconKey = task.iconKey,
                                                    category = task.category,
                                                    emoji = task.emoji,
                                                    colorKey = task.colorKey,
                                                    customColorHex = task.customColorHex,
                                                    isCompleted = isDone,
                                                    size = 30.dp,
                                                    habitName = task.name
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = task.name,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else null
                                                    ),
                                                    color = if (isDone || isSkipped) colors.textTertiary else colors.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isViewingToday && !isDone && phase4Actions != null &&
                                                    (task.type == HabitType.NUMERICAL || task.type == HabitType.DURATION)
                                                ) {
                                                    val linkedTr = task.linkedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                                                    val curVal = log?.recordedValue ?: 0.0
                                                    HabitSmartQuickActionPill(
                                                        habit = task,
                                                        log = log,
                                                        linkedTracker = linkedTr,
                                                        waterCupSizeMl = settings.waterCupSizeMl,
                                                        onToggleBoolean = { onToggleHabit(task) },
                                                        onQuickIncrement = { delta ->
                                                            phase4Actions.incrementHabitQuickly(task, today.toString(), delta)
                                                        },
                                                        onOpenQuickLog = {
                                                            phase4Actions.openQuickLogForHabit(task, today.toString())
                                                        },
                                                        onLaunchFocus = {
                                                            phase4Actions.launchFocusForHabit(task, curVal)
                                                        }
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDone) emeraldTint else colors.surfaceMuted)
                                                        .border(ExecutingBorders.hairline, if (isDone) emeraldTint else colors.border, CircleShape)
                                                        .clickable(enabled = isViewingToday) {
                                                            val willComplete = !isDone
                                                            haptics.habitCheck(willComplete)
                                                            if (willComplete) {
                                                                tickPulseCounter++
                                                                streakBannerTarget = task.id to task.name
                                                            }
                                                            onToggleHabit(task)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = stringResource(R.string.a11y_complete_task, task.name),
                                                        tint = if (isDone) Color.White else colors.textTertiary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    is TopPriorityItem.TaskPriority -> {
                                        val taskEntity = priorityItem.task
                                        val isDone = taskEntity.isCompleted
                                        val isSkipped = !isDone && "${taskEntity.id}|${taskEntity.dateIso}" in settings.skippedTaskKeys
                                        ExecutingSwipeActionRow(
                                            enabled = isViewingToday && phase4Actions != null,
                                            isCompleted = isDone,
                                            isSkipped = isSkipped,
                                            shape = RoundedCornerShape(12.dp),
                                            liteMode = settings.liteMode,
                                            reduceMotion = reducedMotion,
                                            onSwipeComplete = {
                                                tickPulseCounter++
                                                streakBannerTarget = taskEntity.id to taskEntity.title
                                                phase4Actions?.swipeCompleteTask?.invoke(taskEntity)
                                            },
                                            onSwipeSkip = {
                                                phase4Actions?.swipeSkipTask?.invoke(taskEntity)
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(colors.surfaceElevated.copy(alpha = 0.55f))
                                                    .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(12.dp))
                                                    .clickable(onClick = onOpenTasks)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "0${idx + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum",
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isDone) colors.textTertiary else colors.accent
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = taskEntity.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else null
                                                    ),
                                                    color = if (isDone || isSkipped) colors.textTertiary else colors.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (!isDone && !isSkipped && phase4Actions != null) {
                                                    IconButton(
                                                        onClick = {
                                                            haptics.buttonPress()
                                                            phase4Actions.launchFocusForTask(taskEntity)
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Timer,
                                                            contentDescription = stringResource(R.string.a11y_focus_task, taskEntity.title),
                                                            tint = colors.accent,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDone) emeraldTint else colors.surfaceMuted)
                                                        .border(ExecutingBorders.hairline, if (isDone) emeraldTint else colors.border, CircleShape)
                                                        .clickable(enabled = isViewingToday && phase4Actions != null) {
                                                            haptics.habitCheck(!isDone)
                                                            phase4Actions?.swipeCompleteTask?.invoke(taskEntity)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = stringResource(R.string.a11y_complete_task, taskEntity.title),
                                                        tint = if (isDone) Color.White else colors.textTertiary,
                                                        modifier = Modifier.size(14.dp)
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
            }

            if (scheduledToday.isEmpty()) {
                item(key = "home_empty_today_card") {
                    ExecutingCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // P15 cleanup: no marketing headline here — the empty state says exactly
                            // what is true and the two buttons below are the actions.
                            Text(
                                text = if (isViewingToday) {
                                    "Nothing scheduled for today yet."
                                } else {
                                    "Nothing scheduled for this day yet."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenHabitCreator,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Text(stringResource(R.string.ui_create_habit), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenTasks,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(stringResource(R.string.ui_open_tasks), color = colors.textPrimary, maxLines = 1)
                                }
                            }
                            if (phase4Actions != null) {
                                TextButton(
                                    onClick = { phase4Actions.openSmartPaste(selectedDateIso) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(stringResource(R.string.ui_paste_multiple), color = colors.accent)
                                }
                            }
                        }
                    }
                }
            } else if (completedToday >= effectiveScheduledToday && effectiveScheduledToday > 0) {
                item(key = "home_all_done_today_card") {
                    ExecutingCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = emeraldTint, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.ui_today_s_done_well_executed),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = emeraldTint
                                )
                            }
                            Text(
                                text = "All $completedToday scheduled items completed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (phase4Actions != null) phase4Actions.openDayClosing() else onOpenDebrief()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(stringResource(R.string.ui_review_day), color = colors.textPrimary, maxLines = 1)
                                }
                                Button(
                                    onClick = onOpenTasks,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Text(stringResource(R.string.ui_plan_tomorrow), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "classic_home_middle_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.CLASSIC,
                    layout = classicWidgetLayout,
                    data = classicBoardData,
                    editMode = widgetEditMode,
                    sectionTitle = "Inside Feed",
                    lazyListState = homeListState,
                    placement = UniversalWidgetPlacement.HOME_MIDDLE,
                    showHeaderWhenEmpty = false,
                    onEnterEditMode = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                            widgetEditMode = true
                        }
                    },
                    onExitEditMode = { widgetEditMode = false },
                    onOpenGalleryForPlacement = openGalleryForSlot,
                    onReplaceWidget = openReplaceForWidget,
                    onUpdateLayout = { next ->
                        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                    },
                    onToggleHabitToday = onToggleHabit,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus,
                    onOpenHabits = onOpenTasks,
                    onOpenInsights = onOpenStats,
                    onOpenGoals = onOpenGoals,
                    onLogHydration = logHydrationClassic,
                    onToggleDiscipline = {
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
                    }
                )
            }

            // Base Appearance Today's Execution section: compacted by default behind > toggle
            if (scheduledToday.isNotEmpty()) {
                val remainingToday = scheduledToday.filter { t ->
                    val st = HabitScheduleEngine.resolveDayState(t, selectedDate, todayLogsMap[t.id], today)
                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                }
                val doneListToday = scheduledToday.filter { t ->
                    HabitScheduleEngine.resolveDayState(t, selectedDate, todayLogsMap[t.id], today) == HabitDayState.COMPLETED
                }
                val skippedListToday = scheduledToday.filter { t ->
                    HabitScheduleEngine.resolveDayState(t, selectedDate, todayLogsMap[t.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
                }
                item(key = "todays_execution") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExecutingCard(customPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        showTodaysExecution = !showTodaysExecution
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.ui_today_s_execution_2), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Text(
                                        text = if (remainingToday.isEmpty()) "All done" else "${remainingToday.size} active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (remainingToday.isEmpty()) emeraldTint else colors.accent
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${doneListToday.size}/${scheduledToday.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                        color = if (remainingToday.isEmpty()) emeraldTint else colors.textSecondary
                                    )
                                    Icon(
                                        imageVector = if (showTodaysExecution) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = if (showTodaysExecution) "Collapse today's execution" else "Expand today's execution",
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showTodaysExecution) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingToday.isNotEmpty()) {
                                    ExecutingCard(customPadding = PaddingValues(0.dp)) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            remainingToday.forEachIndexed { idx, task ->
                                                val dayState = HabitScheduleEngine.resolveDayState(task, selectedDate, todayLogsMap[task.id], today)
                                                val isSkipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                                                val selectedIso = selectedDate.toString()
                                                ExecutingSwipeActionRow(
                                                    enabled = isViewingToday && phase4Actions != null,
                                                    isCompleted = false,
                                                    isSkipped = isSkipped,
                                                    shape = RoundedCornerShape(14.dp),
                                                    liteMode = settings.liteMode,
                                                    reduceMotion = reducedMotion,
                                                    onSwipeComplete = {
                                                        tickPulseCounter++
                                                        streakBannerTarget = task.id to task.name
                                                        phase4Actions?.swipeCompleteHabit?.invoke(task, selectedIso)
                                                    },
                                                    onSwipeSkip = {
                                                        phase4Actions?.swipeSkipHabit?.invoke(task, selectedIso)
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(colors.surface)
                                                            .combinedClickable(
                                                                onClick = { onOpenHabitDetail(task.id) },
                                                                onLongClick = {
                                                                    if (isViewingToday && (task.type == HabitType.NUMERICAL || task.type == HabitType.DURATION)) {
                                                                        haptics.buttonPress()
                                                                        onOpenHabitNumericLog(task)
                                                                    }
                                                                }
                                                            )
                                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        TaskIconTile(
                                                            iconKey = task.iconKey,
                                                            category = task.category,
                                                            emoji = task.emoji,
                                                            colorKey = task.colorKey,
                                                            customColorHex = task.customColorHex,
                                                            isCompleted = false,
                                                            size = 30.dp,
                                                            habitName = task.name
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = task.name,
                                                            style = MaterialTheme.typography.titleSmall.copy(
                                                                textDecoration = if (isSkipped) TextDecoration.LineThrough else null
                                                            ),
                                                            color = if (isSkipped) colors.textTertiary else colors.textPrimary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isViewingToday && phase4Actions != null &&
                                                            (task.type == HabitType.NUMERICAL || task.type == HabitType.DURATION)
                                                        ) {
                                                            val linkedTr = task.linkedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                                                            val curVal = todayLogsMap[task.id]?.recordedValue ?: 0.0
                                                            HabitSmartQuickActionPill(
                                                                habit = task,
                                                                log = todayLogsMap[task.id],
                                                                linkedTracker = linkedTr,
                                                                waterCupSizeMl = settings.waterCupSizeMl,
                                                                onToggleBoolean = { onToggleHabit(task) },
                                                                onQuickIncrement = { delta ->
                                                                    phase4Actions.incrementHabitQuickly(task, today.toString(), delta)
                                                                },
                                                                onOpenQuickLog = {
                                                                    phase4Actions.openQuickLogForHabit(task, today.toString())
                                                                },
                                                                onLaunchFocus = {
                                                                    phase4Actions.launchFocusForHabit(task, curVal)
                                                                }
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.surfaceMuted)
                                                                .border(ExecutingBorders.hairline, colors.border, CircleShape)
                                                                .clickable(enabled = isViewingToday) {
                                                                    haptics.habitCheck(true)
                                                                    tickPulseCounter++
                                                                    streakBannerTarget = task.id to task.name
                                                                    onToggleHabit(task)
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Check,
                                                                contentDescription = stringResource(R.string.a11y_complete_task, task.name),
                                                                tint = colors.textTertiary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (idx < remainingToday.lastIndex) {
                                                    ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (doneListToday.isNotEmpty()) {
                                    ExecutingCard(customPadding = PaddingValues(0.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.buttonPress()
                                                    showCompletedExecution = !showCompletedExecution
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Completed (${doneListToday.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = emeraldTint
                                            )
                                            Icon(
                                                imageVector = if (showCompletedExecution) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = if (showCompletedExecution) "Collapse completed" else "Expand completed",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = showCompletedExecution) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                doneListToday.forEach { task ->
                                                    ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                                    val selectedIso = selectedDate.toString()
                                                    ExecutingSwipeActionRow(
                                                        enabled = isViewingToday && phase4Actions != null,
                                                        isCompleted = true,
                                                        isSkipped = false,
                                                        shape = RoundedCornerShape(14.dp),
                                                        liteMode = settings.liteMode,
                                                        reduceMotion = reducedMotion,
                                                        onSwipeSkip = {
                                                            phase4Actions?.swipeSkipHabit?.invoke(task, selectedIso)
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(colors.surface)
                                                                .clickable { onOpenHabitDetail(task.id) }
                                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            TaskIconTile(
                                                                iconKey = task.iconKey,
                                                                category = task.category,
                                                                emoji = task.emoji,
                                                                colorKey = task.colorKey,
                                                                customColorHex = task.customColorHex,
                                                                isCompleted = true,
                                                                size = 28.dp,
                                                                habitName = task.name
                                                            )
                                                            Spacer(modifier = Modifier.width(10.dp))
                                                            Text(
                                                                text = task.name,
                                                                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                                                color = colors.textTertiary,
                                                                modifier = Modifier.weight(1f),
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(emeraldTint)
                                                                    .clickable(enabled = isViewingToday) {
                                                                        haptics.habitCheck(false)
                                                                        onToggleHabit(task)
                                                                    },
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = stringResource(R.string.a11y_undo_task, task.name),
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (skippedListToday.isNotEmpty()) {
                                    var showSkippedExecution by rememberSaveable { mutableStateOf(false) }
                                    ExecutingCard(customPadding = PaddingValues(0.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.buttonPress()
                                                    showSkippedExecution = !showSkippedExecution
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Skipped (${skippedListToday.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.skipped
                                            )
                                            Icon(
                                                imageVector = if (showSkippedExecution) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = if (showSkippedExecution) "Collapse skipped" else "Expand skipped",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = showSkippedExecution) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                skippedListToday.forEach { task ->
                                                    ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                                    val selectedIso = selectedDate.toString()
                                                    ExecutingSwipeActionRow(
                                                        enabled = isViewingToday && phase4Actions != null,
                                                        isCompleted = false,
                                                        isSkipped = true,
                                                        shape = RoundedCornerShape(14.dp),
                                                        liteMode = settings.liteMode,
                                                        reduceMotion = reducedMotion,
                                                        onSwipeComplete = {
                                                            tickPulseCounter++
                                                            streakBannerTarget = task.id to task.name
                                                            phase4Actions?.swipeCompleteHabit?.invoke(task, selectedIso)
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(colors.surface)
                                                                .clickable { onOpenHabitDetail(task.id) }
                                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            TaskIconTile(
                                                                iconKey = task.iconKey,
                                                                category = task.category,
                                                                emoji = task.emoji,
                                                                colorKey = task.colorKey,
                                                                customColorHex = task.customColorHex,
                                                                isCompleted = false,
                                                                size = 28.dp,
                                                                habitName = task.name
                                                            )
                                                            Text(
                                                                text = task.name,
                                                                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                                                color = colors.textTertiary,
                                                                modifier = Modifier.weight(1f),
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (isViewingToday && phase4Actions != null) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(999.dp),
                                                                    color = colors.surfaceMuted,
                                                                    border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(999.dp))
                                                                        .clickable {
                                                                            haptics.buttonPress()
                                                                            phase4Actions.unskipHabit(task, selectedIso)
                                                                        }
                                                                ) {
                                                                    Text(stringResource(R.string.ui_restore),
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                                        color = colors.accent,
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                            }
                        }
                    }
                }
            }

            item(key = "classic_universal_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.CLASSIC,
                    layout = classicWidgetLayout,
                    data = classicBoardData,
                    editMode = widgetEditMode,
                    sectionTitle = "WIDGETS",
                    lazyListState = homeListState,
                    placement = UniversalWidgetPlacement.HOME_BOTTOM,
                    showHeaderWhenEmpty = true,
                    onEnterEditMode = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                            widgetEditMode = true
                        }
                    },
                    onExitEditMode = { widgetEditMode = false },
                    onOpenGalleryForPlacement = openGalleryForSlot,
                    onReplaceWidget = openReplaceForWidget,
                    onUpdateLayout = { next ->
                        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                    },
                    onToggleHabitToday = onToggleHabit,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus,
                    onOpenHabits = onOpenTasks,
                    onOpenInsights = onOpenStats,
                    onOpenGoals = onOpenGoals,
                    onLogHydration = logHydrationClassic,
                    onToggleDiscipline = {
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
                    }
                )
            }

            item(key = "home_personal_growth_strip") {
                val inheritedGrowth = `in`.evorez.executing.ui.screens.rewards.LocalHomePersonalGrowthState.current
                `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(
                    settings = settings,
                    state = `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthState(
                        activeCommitments = activeCommitments,
                        lastVariableRewardOutcome = lastVariableRewardOutcome,
                        onCompleteCommitment = onCompleteCommitment,
                        onDismissCommitment = onDismissCommitment,
                        onDismissVariableReward = onDismissVariableReward,
                        onOpenRanksAndRewards = onOpenRanksAndRewards,
                        feedbackMilestoneBand = inheritedGrowth.feedbackMilestoneBand,
                        onRecordFeedbackMilestone = inheritedGrowth.onRecordFeedbackMilestone,
                        onDismissFeedbackPermanently = inheritedGrowth.onDismissFeedbackPermanently
                    )
                )
            }

            item(key = "classic_daily_quote") {
                `in`.evorez.executing.ui.components.DailyQuoteFooter(
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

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
