package `in`.evorez.executing.ui.screens.mochi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.LocalExecutingColors
import `in`.evorez.executing.ui.theme.LocalResolvedAppearance
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.applyResolvedAppearanceToColors
import `in`.evorez.executing.ui.theme.buildMochiExecutingColors
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private enum class MochiStatusPeriod(val label: String, val days: Long) {
    WEEK("This week", 7L),
    MONTH("30 days", 30L),
    QUARTER("90 days", 90L)
}

@Composable
fun MochiEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onLogTrackerValue: (Long, String, Double) -> Unit,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val mochiAccentOverride = remember(isDark, resolved.editionAccentId, resolved.accentIntensity) {
        ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.MOCHI,
            isDark = isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
    }
    val palette = remember(isDark, mochiAccentOverride) {
        buildMochiPalette(darkMode = isDark, accentOverride = mochiAccentOverride)
    }
    val mochiExecutingColors = remember(resolved, isDark, mochiAccentOverride) {
        applyResolvedAppearanceToColors(buildMochiExecutingColors(isDark, mochiAccentOverride), resolved)
    }
    var currentTab by rememberSaveable { mutableStateOf(MochiTab.HABITS) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var showFocusScreen by rememberSaveable { mutableStateOf(false) }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAchievements by rememberSaveable { mutableStateOf(false) }

    val dismissSnackbar = LocalDismissSnackbar.current
    LaunchedEffect(currentTab, showCreateHabit, showFocusScreen, showWidgetGallery, showAchievements) {
        dismissSnackbar()
    }

    val editingHabit = remember(editingHabitId, allHabits) {
        editingHabitId?.let { id -> allHabits.firstOrNull { it.id == id } }
    }

    val widgetLayout = remember(settings.universalWidgetLayoutsJson, settings.mochiWidgetLayoutJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.MOCHI)
    }
    val rawBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, focusSessions, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val sharedMochiMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawBoardData)
    val boardData = remember(rawBoardData, sharedMochiMetrics) {
        rawBoardData.copy(precomputedMetrics = sharedMochiMetrics)
    }

    val phase4Actions = LocalPhase4Actions.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val mochiWidgetCtx = MochiWidgetHostContext(
        layout = widgetLayout,
        data = boardData,
        editMode = widgetEditMode,
        onEnterEditMode = {
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                widgetEditMode = true
            }
        },
        onExitEditMode = { widgetEditMode = false },
        onOpenGalleryForPlacement = { slot ->
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                galleryTargetPlacement = slot
                replacingWidgetId = null
                showWidgetGallery = true
            }
        },
        onReplaceWidget = { id, slot ->
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                galleryTargetPlacement = slot
                replacingWidgetId = id
                showWidgetGallery = true
            }
        },
        onUpdateLayout = { next ->
            onUpdateSettings { s ->
                UniversalWidgetLayoutStore.encodeForEdition(s, AppEdition.MOCHI, next)
            }
        },
        onToggleHabitToday = { h -> onToggleHabitOnDate(h, todayIso) },
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = { showFocusScreen = true },
        onOpenHabits = { currentTab = MochiTab.PLAN },
        onOpenInsights = { currentTab = MochiTab.STATUS },
        onLogHydration = {
            val water = trackers.firstOrNull { it.key == "water" }
            if (water != null) {
                val cur = trackerLogs.firstOrNull {
                    it.trackerId == water.id && it.dateIso == todayIso
                }?.value ?: 0.0
                val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
                onLogTrackerValue(water.id, todayIso, cur + delta)
            } else {
                onOpenTrackers()
            }
        }
    )
    val hasPendingReminders = remember(activeHabits, allLogs, todayIso) {
        val logMap = allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        activeHabits.any { h ->
            val st = HabitScheduleEngine.resolveDayState(h, today, logMap[h.id], today)
            HabitScheduleEngine.isScheduledOn(h, today) &&
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }

    val showBottomNav = !showCreateHabit && !showFocusScreen

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && (showCreateHabit || showFocusScreen || widgetEditMode || currentTab != MochiTab.HABITS)) {
        when {
            showCreateHabit -> {
                showCreateHabit = false
                editingHabitId = null
            }
            showFocusScreen -> showFocusScreen = false
            widgetEditMode -> widgetEditMode = false
            else -> currentTab = MochiTab.HABITS
        }
    }

    val currentSettings = ExecutingTheme.settings
    val effectiveMochiSettings = remember(currentSettings, currentTab, showCreateHabit, showFocusScreen) {
        if (currentTab == MochiTab.HABITS && !showCreateHabit && !showFocusScreen) {
            currentSettings.copy(autoHideNavOnScroll = false)
        } else {
            currentSettings
        }
    }

    CompositionLocalProvider(
        LocalMochiColors provides palette,
        LocalResolvedAppearance provides resolved,
        LocalExecutingColors provides mochiExecutingColors,
        LocalAppSettings provides effectiveMochiSettings
    ) {
        EditionFloatingPillShell(
            showNavBar = showBottomNav,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (isDark) 0.72f else 0.56f),
            resetKey = Triple(currentTab, showCreateHabit, showFocusScreen),
            navBarContent = { onInteractionChanged ->
                MochiBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        widgetEditMode = false
                        showCreateHabit = false
                        showFocusScreen = false
                        editingHabitId = null
                        currentTab = tab
                    },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            CompositionLocalProvider(LocalMochiBottomClearance provides bottomClearance) {
                MochiBackdrop {
                    Column(modifier = Modifier.fillMaxSize()) {
                        val headerDateLabel = remember(selectedDateIso) {
                            val d = runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
                            d.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
                        }

                        if (!showFocusScreen && !showCreateHabit && currentTab != MochiTab.PROFILE && currentTab != MochiTab.STATUS) {
                            MochiTopHeader(
                                dateSubtitle = headerDateLabel,
                                streakCount = bestStreak,
                                profilePhotoPath = settings.profilePhotoPath,
                                userName = settings.userName,
                                hasPendingReminders = hasPendingReminders,
                                onStreakClick = {
                                    showCreateHabit = false
                                    if (phase4Actions != null) {
                                        phase4Actions.openStreakDetails()
                                    } else {
                                        currentTab = MochiTab.STATUS
                                    }
                                },
                                onCalendarClick = {
                                    showCreateHabit = false
                                    currentTab = MochiTab.PLAN
                                },
                                onToggleTheme = {
                                    onUpdateSettings { it.withUnifiedDarkMode(!isDark) }
                                },
                                onLongPressThemeToggle = onOpenAppearanceStudio,
                                onWidgetsClick = {
                                    if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                                        showWidgetGallery = true
                                    }
                                },
                                onAvatarClick = {
                                    showCreateHabit = false
                                    currentTab = MochiTab.PROFILE
                                },
                                showRankBadge = currentTab == MochiTab.HABITS,
                                rankingState = rankingState,
                                rewardsSnapshot = rewardsSnapshot,
                                onOpenRanksAndRewards = onOpenRanksAndRewards
                            )
                        }

                        if (showCreateHabit) {
                            MochiCreateHabitScreen(
                                initial = editingHabit,
                                defaultDateIso = selectedDateIso,
                                trackers = trackers,
                                habitLogs = allLogs,
                                trackerLogs = trackerLogs,
                                waterCupSizeMl = settings.waterCupSizeMl,
                                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                onBack = {
                                    showCreateHabit = false
                                    editingHabitId = null
                                },
                                onSave = { entity ->
                                    onSaveHabit(entity)
                                    showCreateHabit = false
                                    editingHabitId = null
                                }
                            )
                        } else if (showFocusScreen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .executingTopSafePadding()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MochiClayCard(
                                        cornerRadius = 14.dp,
                                        padding = PaddingValues(0.dp),
                                        onClick = { showFocusScreen = false },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = palette.inkPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Focus",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.inkPrimary
                                    )
                                }
                                MochiFocusTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    focusSessions = focusSessions,
                                    onStartOrResumeFocus = onStartOrResumeFocus,
                                    onPauseFocus = onPauseFocus,
                                    onFinishFocus = onFinishFocus,
                                    onCancelFocus = onCancelFocus
                                )
                            }
                        } else {
                            when (currentTab) {
                                MochiTab.HABITS -> MochiHabitsTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    focusSessions = focusSessions,
                                    trackers = trackers,
                                    trackerLogs = trackerLogs,
                                    journalEntries = journalEntries,
                                    widgetCtx = mochiWidgetCtx,
                                    selectedDateIso = selectedDateIso,
                                    onSelectDate = { selectedDateIso = it },
                                    onToggleHabit = onToggleHabitOnDate,
                                    onToggleTask = onToggleTask,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { h ->
                                        editingHabitId = h.id
                                        showCreateHabit = true
                                    },
                                    onDeleteHabit = onDeleteHabit,
                                    onOpenCreateHabit = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenAddForDate = { d ->
                                        selectedDateIso = d.toString()
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenJournal = onOpenJournal,
                                    onOpenFocus = { showFocusScreen = true },
                                    onLogHydration = {
                                        val water = trackers.firstOrNull { it.key == "water" }
                                        if (water != null) {
                                            val cur = trackerLogs.firstOrNull {
                                                it.trackerId == water.id && it.dateIso == todayIso
                                            }?.value ?: 0.0
                                            onLogTrackerValue(water.id, todayIso, cur + 1.0)
                                        } else {
                                            onOpenTrackers()
                                        }
                                    }
                                )

                                MochiTab.PLAN -> MochiPlanTab(
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    journalEntries = journalEntries,
                                    appLockEnabled = settings.appLockEnabled,
                                    selectedDateIso = selectedDateIso,
                                    widgetCtx = mochiWidgetCtx,
                                    onSelectDate = { selectedDateIso = it },
                                    onToggleHabit = onToggleHabitOnDate,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { h ->
                                        editingHabitId = h.id
                                        showCreateHabit = true
                                    },
                                    onDeleteHabit = onDeleteHabit,
                                    onToggleTask = onToggleTask,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onOpenCreateHabit = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    }
                                )

                                MochiTab.STATUS -> MochiStatusTab(
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    focusSessions = focusSessions,
                                    widgetCtx = mochiWidgetCtx,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onOpenWeeklyReview = onOpenWeeklyReview,
                                    onOpenTrackers = onOpenTrackers,
                                    onOpenGoals = onOpenGoals
                                )

                                MochiTab.PROFILE -> MochiProfileTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    goals = goals,
                                    focusSessions = focusSessions,
                                    onOpenAchievements = { showAchievements = true },
                                    onOpenWidgetGallery = {
                                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                                            galleryTargetPlacement = UniversalWidgetPlacement.HOME_BOTTOM
                                            replacingWidgetId = null
                                            showWidgetGallery = true
                                        }
                                    },
                                    onOpenGoals = onOpenGoals,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onOpenTrackers = onOpenTrackers,
                                    onOpenTemplates = onOpenTemplates,
                                    onOpenNotifications = onOpenNotifications,
                                    onOpenAppearanceStudio = onOpenAppearanceStudio,
                                    onOpenBackup = onOpenBackup,
                                    onOpenSettings = onOpenSettings,
                                    onUpdateSettings = onUpdateSettings,
                                    onOpenRanksAndRewards = onOpenRanksAndRewards,
                                    onOpenPremiumPlans = onOpenPremiumPlans
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        CompositionLocalProvider(LocalMochiColors provides palette) {
            UniversalWidgetGallerySheet(
                hostEdition = AppEdition.MOCHI,
                currentLayout = widgetLayout,
                data = boardData,
                initialPlacement = galleryTargetPlacement,
                replacingWidgetId = replacingWidgetId,
                onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                    val next = UniversalWidgetLayoutStore.addWidget(widgetLayout, kind, useOriginStyle, slot)
                    onUpdateSettings { s ->
                        UniversalWidgetLayoutStore.encodeForEdition(
                            s.copy(showClayWidgets = true),
                            AppEdition.MOCHI,
                            next
                        )
                    }
                    showWidgetGallery = false
                },
                onReplaceWidget = { targetId, newKind, useOriginStyle ->
                    val next = UniversalWidgetLayoutStore.replaceWidget(widgetLayout, targetId, newKind, useOriginStyle)
                    onUpdateSettings { s ->
                        UniversalWidgetLayoutStore.encodeForEdition(
                            s.copy(showClayWidgets = true),
                            AppEdition.MOCHI,
                            next
                        )
                    }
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

    if (showAchievements) {
        CompositionLocalProvider(LocalMochiColors provides palette) {
            MochiAchievementsSheet(
                activeHabits = activeHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                bestStreak = bestStreak,
                onDismiss = { showAchievements = false }
            )
        }
    }
}

private data class MochiWidgetHostContext(
    val layout: List<UniversalWidgetInstance>,
    val data: UniversalWidgetBoardData,
    val editMode: Boolean,
    val onEnterEditMode: () -> Unit,
    val onExitEditMode: () -> Unit,
    val onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    val onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    val onUpdateLayout: (List<UniversalWidgetInstance>) -> Unit,
    val onToggleHabitToday: (HabitEntity) -> Unit,
    val onOpenHabitDetail: (Long) -> Unit,
    val onOpenFocus: () -> Unit,
    val onOpenHabits: () -> Unit,
    val onOpenInsights: () -> Unit,
    val onLogHydration: () -> Unit
)

@Composable
private fun MochiWidgetSlot(
    ctx: MochiWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.MOCHI,
        layout = ctx.layout,
        data = ctx.data,
        editMode = ctx.editMode,
        sectionTitle = sectionTitle,
        lazyListState = lazyListState,
        placement = placement,
        showHeaderWhenEmpty = showHeaderWhenEmpty,
        onEnterEditMode = ctx.onEnterEditMode,
        onExitEditMode = ctx.onExitEditMode,
        onOpenGalleryForPlacement = ctx.onOpenGalleryForPlacement,
        onReplaceWidget = ctx.onReplaceWidget,
        onUpdateLayout = ctx.onUpdateLayout,
        onToggleHabitToday = ctx.onToggleHabitToday,
        onOpenHabitDetail = ctx.onOpenHabitDetail,
        onOpenFocus = ctx.onOpenFocus,
        onOpenHabits = ctx.onOpenHabits,
        onOpenInsights = ctx.onOpenInsights,
        onLogHydration = ctx.onLogHydration
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MochiHabitsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    widgetCtx: MochiWidgetHostContext,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenCreateHabit: () -> Unit,
    onOpenAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateAndHabit, selectedDateIso) {
        logsByDateAndHabit[selectedDateIso].orEmpty()
    }
    val scheduledHabits = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
            .sortedWith(compareByDescending<HabitEntity> { it.isTopThree }.thenBy { it.sortOrder }.thenBy { it.id })
    }
    val completedCount = remember(scheduledHabits, selectedLogsMap, selectedDate, today) {
        scheduledHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val completionFraction = if (scheduledHabits.isEmpty()) 0f else completedCount.toFloat() / scheduledHabits.size.toFloat()
    val canCompleteSelectedDate = remember(selectedDateIso, today) {
        HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso, today)
    }

    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val weekFractions = remember(allHabits, logsByDateAndHabit, weekDays, today) {
        weekDays.map { d ->
            val dIso = d.toString()
            val dLogs = logsByDateAndHabit[dIso].orEmpty()
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekDelta: Int? = if (thisWeekSummary.ratePercent != null && prevWeekSummary.ratePercent != null) {
        thisWeekSummary.ratePercent - prevWeekSummary.ratePercent
    } else null

    val todayLogsMap = remember(logsByDateAndHabit, todayIso) {
        logsByDateAndHabit[todayIso].orEmpty()
    }
    val todaySched = remember(allHabits, todayLogsMap, today) {
        HabitScheduleEngine.habitsForDate(allHabits, todayLogsMap, today)
    }
    val todayDone = remember(todaySched, todayLogsMap, today) {
        todaySched.count { h ->
            HabitScheduleEngine.resolveDayState(h, today, todayLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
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
        widgetCtx.data.allBlocks,
        widgetCtx.data.trackers,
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
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }
    val mochiTimelineStyle = remember(palette) {
        UniversalTimelineStyle(
            accent = palette.purpleBottom,
            onAccent = resolveAccentOnColor(palette.purpleBottom),
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.clayElevated,
            cardBorder = palette.cardBorder,
            chipBg = palette.clayWell,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = settings.liteMode
        )
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val mochiMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val mochiMoodByDate = remember(trackerLogs, mochiMoodTrackerId) {
        if (mochiMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == mochiMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val mochiJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val showMochiTopWidgets = settings.showClayWidgets ||
        settings.widgetCustomizationEnabled ||
        UniversalWidgetLayoutStore.hasUserSetWidgetsForEdition(settings, AppEdition.MOCHI)
    val mochiTimelineStartIndex = if (showMochiTopWidgets) 1 else 0
    val mochiTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = listState,
        timelineStartIndex = mochiTimelineStartIndex,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = mochiTimelineStyle,
                onSelectTimeline = { showTimelineView = it },
                trailingContent = {
                    UniversalJournalPillChip(style = mochiTimelineStyle, onClick = onOpenJournal)
                }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = mochiTimelineState,
                    style = mochiTimelineStyle
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalMochiBottomClearance.current),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            if (showMochiTopWidgets) {
                item(key = "mochi_home_top_widgets") {
                    Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                        MochiWidgetSlot(
                            ctx = widgetCtx,
                            placement = UniversalWidgetPlacement.HOME_TOP,
                            sectionTitle = "Pinned Top",
                            lazyListState = listState,
                            showHeaderWhenEmpty = false
                        )
                    }
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = mochiTimelineState,
                style = mochiTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    if ((h.type == HabitType.NUMERICAL || h.type == HabitType.DURATION)) {
                        onOpenNumericLog(h, d.toString())
                    } else {
                        haptics.habitCheck(true)
                        onToggleHabit(h, d.toString())
                    }
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onOpenAddForDate,
                keyPrefix = "mochi_tl",
                moodByDate = mochiMoodByDate,
                journalsByDate = mochiJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = settings.appLockEnabled,
                showJournalPreviews = settings.canShowJournalPreviews()
            )
        } else {

        // 1. Clean Borderless 7-Day Clay Pill Strip matching 1576.png
        item(key = "mochi_calendar_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedDate != today) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatFriendlyDateWithDay(selectedDate, today),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.purpleBottom.copy(alpha = 0.14f),
                            modifier = Modifier.clickable {
                                haptics.calendarSelect()
                                onSelectDate(today.toString())
                            }
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.purpleBottom,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                MochiClayWeekStrip(
                    selectedDate = selectedDate,
                    today = today,
                    dayCompletionRatio = { day ->
                        val iso = day.toString()
                        val dLogs = logsByDateAndHabit[iso].orEmpty()
                        val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                        if (dSched.isEmpty()) null
                        else dSched.count { h ->
                            HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                        }.toFloat() / dSched.size.toFloat()
                    },
                    onSelectDate = { day ->
                        onSelectDate(day.toString())
                    }
                )
            }
        }

        // 2. Today's Progress Airy Clay Section matching 1576.png
        item(key = "mochi_today_progress") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDate == today) "Today's Progress" else "${formatFriendlyDateWithDay(selectedDate, today)} Progress",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$completedCount / ${scheduledHabits.size}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.clayElevated,
                            shadowElevation = 0.dp,
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                onOpenFocus()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Adjust, contentDescription = "Open Focus", tint = palette.purpleBottom, modifier = Modifier.size(14.dp))
                                Text("Focus", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.purpleBottom,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable {
                                    haptics.buttonPress()
                                    onOpenCreateHabit()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add habit", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                MochiClayProgressBar(progress = completionFraction, height = 14.dp)
            }
        }

        if (showMochiTopWidgets) {
            item(key = "mochi_home_middle_widgets") {
                MochiWidgetSlot(
                    ctx = widgetCtx,
                    placement = UniversalWidgetPlacement.HOME_MIDDLE,
                    sectionTitle = "Inside Feed",
                    lazyListState = listState,
                    showHeaderWhenEmpty = false
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "mochi_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        // 3. Habit Rows OR Floating Clay Empty State (matches 1576.png bottom-right)
        if (scheduledHabits.isEmpty()) {
            item(key = "mochi_empty_state") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MochiClayClipboard3D(size = 124.dp)
                    Text(
                        text = "Make today count.",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = if (activeHabits.isEmpty()) {
                            "Create your first habit and start building consistency."
                        } else {
                            "Nothing scheduled for this day. Add a habit or import a list."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MochiClayButton(
                        text = "+ Create Habit",
                        onClick = onOpenCreateHabit,
                        modifier = Modifier.fillMaxWidth(0.70f)
                    )
                    if (phase4Actions != null) {
                        TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                            Text("Paste Multiple →", color = palette.purpleBottom)
                        }
                    }
                }
            }
        } else {
            val pendingHabits = scheduledHabits.filter { h ->
                val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedHabits = scheduledHabits.filter { h ->
                HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
            }
            val skippedHabits = scheduledHabits.filter { h ->
                HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            if (pendingHabits.isEmpty()) {
                item(key = "mochi_all_done_state") {
                    MochiClayCard(
                        cornerRadius = 20.dp,
                        padding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.mint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Today's done. Well executed.",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (phase4Actions != null) {
                                    OutlinedButton(
                                        onClick = { phase4Actions.openDayClosing() },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text("Review Day")
                                    }
                                }
                                Button(
                                    onClick = onOpenCreateHabit,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.purpleBottom, contentColor = Color.White)
                                ) {
                                    Text("Plan Tomorrow")
                                }
                            }
                        }
                    }
                }
            } else {
                items(pendingHabits, key = { "mochi_pending_${it.id}" }) { habit ->
                    MochiHabitRowCard(
                        habit = habit,
                        log = selectedLogsMap[habit.id],
                        isCompleted = false,
                        canComplete = canCompleteSelectedDate,
                        dateIso = selectedDateIso,
                        allLogs = allLogs,
                        onCheckToggle = {
                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                onOpenNumericLog(habit, selectedDateIso)
                            } else {
                                onToggleHabit(habit, selectedDateIso)
                            }
                        },
                        onOpenDetail = { onOpenHabitDetail(habit.id) },
                        onEdit = { onEditHabit(habit) },
                        onDelete = { onDeleteHabit(habit.id) },
                        showDetails = false
                    )
                }
            }

            if (completedHabits.isNotEmpty()) {
                item(key = "mochi_completed_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            completedExpanded = !completedExpanded
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Completed (${completedHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (completedExpanded) {
                    items(completedHabits, key = { "mochi_done_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = true,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = {
                                // Direct uncheck for completed items across all habit types
                                onToggleHabit(habit, selectedDateIso)
                            },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = false
                        )
                    }
                }
            }

            if (skippedHabits.isNotEmpty()) {
                item(key = "mochi_skipped_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            skippedExpanded = !skippedExpanded
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Skipped (${skippedHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (skippedExpanded) {
                    items(skippedHabits, key = { "mochi_skipped_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = false,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = {
                                phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                    ?: onToggleHabit(habit, selectedDateIso)
                            },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = false
                        )
                    }
                }
            }
        }

        // 4. Universal Modular Widget Board (shows full board when enabled, or compact Gallery launcher when customization is on)
        if (showMochiTopWidgets) {
            item(key = "mochi_widget_board") {
                Spacer(modifier = Modifier.height(2.dp))
                MochiWidgetSlot(
                    ctx = widgetCtx,
                    placement = UniversalWidgetPlacement.HOME_BOTTOM,
                    sectionTitle = "Widgets",
                    lazyListState = listState,
                    showHeaderWhenEmpty = true
                )
            }
        } else if (settings.widgetCustomizationEnabled) {
            item(key = "mochi_widget_board") {
                Spacer(modifier = Modifier.height(2.dp))
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = { widgetCtx.onOpenGalleryForPlacement(UniversalWidgetPlacement.HOME_BOTTOM) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Widget Gallery",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Pin & drag widgets from any theme here",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.purpleBottom,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = "+ Gallery",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MochiHabitRowCard(
    habit: HabitEntity,
    log: HabitLogEntity?,
    isCompleted: Boolean,
    canComplete: Boolean,
    dateIso: String = log?.dateIso ?: LocalDate.now().toString(),
    allLogs: List<HabitLogEntity>,
    onCheckToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showDetails: Boolean = true
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    var showMenu by remember { mutableStateOf(false) }

    val subtitle = remember(habit, log, isCompleted) {
        when (habit.type) {
            HabitType.NUMERICAL, HabitType.DURATION -> {
                val target = HabitScheduleEngine.effectiveTargetValue(habit)
                val targetInt = if (target % 1.0 == 0.0) target.toInt().toString() else target.toString()
                val cur = log?.recordedValue ?: if (isCompleted) target else 0.0
                val curInt = if (cur % 1.0 == 0.0) cur.toInt().toString() else cur.toString()
                val unitLabel = habit.unit.ifBlank { if (habit.type == HabitType.DURATION) "min" else "times" }
                "$curInt / $targetInt $unitLabel"
            }
            HabitType.AVOIDANCE -> if (isCompleted) "Avoided today" else "Stay clean today"
            HabitType.BOOLEAN -> {
                val rem = habit.reminderTimeMinutes?.let { formatTime12Hour(it) }
                rem ?: habit.category.ifBlank { "Daily habit" }
            }
        }
    }

    val streak = remember(habit.id, allLogs) {
        StreakCalculator.calculate(
            habit,
            allLogs.filter { it.habitId == habit.id },
            LocalDate.now()
        ).currentStreak
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isCompleted,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(22.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        MochiClayCard(
            cornerRadius = 22.dp,
            elevated = true,
            padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpenDetail,
                    onLongClick = {
                        haptics.buttonPress()
                        showMenu = true
                    }
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MochiClayIcon3D(
                    iconKey = habit.iconKey,
                    category = habit.category,
                    size = 44.dp,
                    habitName = habit.name
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (showDetails && streak > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.clayWell,
                                border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.25f)),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    MochiClayFlame3D(size = 13.dp, animate = false)
                                    Text(
                                        text = "${streak}d",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.flameOrange
                                    )
                                }
                            }
                        }
                    }
                    if (showDetails) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (canComplete && !isCompleted && phase4Actions != null &&
                    (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                ) {
                    HabitSmartQuickActionPill(
                        habit = habit,
                        log = log,
                        linkedTracker = null,
                        waterCupSizeMl = appSettings.waterCupSizeMl,
                        onToggleBoolean = onCheckToggle,
                        onQuickIncrement = { delta ->
                            phase4Actions.incrementHabitQuickly(habit, dateIso, delta)
                        },
                        onOpenQuickLog = {
                            phase4Actions.openQuickLogForHabit(habit, dateIso)
                        },
                        onLaunchFocus = {
                            phase4Actions.launchFocusForHabit(habit, log?.recordedValue ?: 0.0)
                        }
                    )
                }

                if (isSkipped && canComplete && phase4Actions != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.purpleSoft,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            phase4Actions.unskipHabit(habit, dateIso)
                        }
                    ) {
                        Text(
                            text = "Restore",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.purpleBottom,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                if (canComplete) {
                    MochiClayCheckmark(
                        checked = isCompleted,
                        enabled = true,
                        onClick = onCheckToggle,
                        size = 32.dp
                    )
                }
            }
        }
    }

    if (showMenu) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showMenu = false },
            onEdit = onEdit,
            onDetails = onOpenDetail,
            onDelete = onDelete
        )
    }
}

@Composable
private fun MochiPlanTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: MochiWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenCreateHabit: () -> Unit
) {
    val palette = LocalMochiColors.current
    val today = rememberCurrentLocalDate()
    val planListState = rememberLazyListState()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val canCompleteSelectedDate = remember(selectedDate, today) {
        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    }
    val calController = rememberUniversalCalendarController(
        initialSelectedDate = selectedDate,
        initialExpanded = false
    )
    LaunchedEffect(selectedDate) {
        if (calController.selectedDate != selectedDate) calController.selectDate(selectedDate)
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }
    val scheduledHabits = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
    }
    val dayTasks = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val selJournals = remember(journalsByDate, selectedDateIso) { journalsByDate[selectedDateIso].orEmpty() }
    var planCompletedExpanded by rememberSaveable { mutableStateOf(false) }
    var planSkippedExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        state = planListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mochi_plan_habits_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HABITS_TOP,
                sectionTitle = "Habits Widgets",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "mochi_plan_cal") {
            UniversalExpandableCalendar(
                controller = calController,
                style = UniversalCalendarStyle(
                    containerBg = palette.clayElevated,
                    containerBorder = palette.cardBorder,
                    containerCornerRadius = 24.dp,
                    titleColor = palette.inkPrimary,
                    weekdayColor = palette.inkMuted,
                    navButtonBg = palette.clayWell,
                    navButtonIcon = palette.inkPrimary,
                    accent = palette.purpleBottom,
                    onAccent = resolveAccentOnColor(palette.purpleBottom),
                    selectedBg = palette.purpleBottom,
                    selectedBorder = Color.White.copy(alpha = 0.45f),
                    selectedText = resolveAccentOnColor(palette.purpleBottom),
                    todayBorder = palette.purpleTop,
                    todayText = palette.purpleBottom,
                    defaultCellBg = palette.clayWell,
                    defaultCellBorder = Color.Transparent,
                    defaultCellText = palette.inkPrimary,
                    futureMutedText = palette.inkMuted,
                    allDoneBg = palette.mint.copy(alpha = 0.20f),
                    allDoneText = palette.inkPrimary,
                    partialBg = palette.purpleSoft,
                    missedBg = palette.rose.copy(alpha = 0.14f),
                    plannedBg = palette.gold.copy(alpha = 0.16f),
                    primaryDotColor = palette.mint,
                    secondaryDotColor = palette.flameOrange,
                    tertiaryDotColor = palette.purpleBottom,
                    cellCornerRadius = 12.dp
                ),
                visualCacheKey = Triple(allHabits, logsByDate, journalsByDate),
                dayVisualFor = { day: LocalDate ->
                    val iso = day.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                    val done = dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        dSched.isEmpty() -> CalendarCompletionStatus.NONE
                        day.isAfter(today) -> CalendarCompletionStatus.PLANNED
                        done == dSched.size -> CalendarCompletionStatus.ALL_DONE
                        done > 0 -> CalendarCompletionStatus.PARTIAL
                        day.isBefore(today) -> CalendarCompletionStatus.MISSED
                        else -> CalendarCompletionStatus.SCHEDULED
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasSecondaryDot = journalsByDate.containsKey(iso)
                    )
                },
                onDateSelected = { onSelectDate(it.toString()) }
            )
        }

        item(key = "mochi_plan_actions") {
            val planJournalStyle = remember(palette) {
                UniversalTimelineStyle(
                    accent = palette.purpleBottom,
                    onAccent = resolveAccentOnColor(palette.purpleBottom),
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.clayElevated,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.clayWell,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = false
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MochiClayButton(
                    text = "+ New Habit",
                    onClick = onOpenCreateHabit,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
                MochiClayButton(
                    text = "Routines",
                    onClick = onOpenRoutines,
                    secondary = true,
                    height = 44.dp,
                    modifier = Modifier.weight(0.75f)
                )
                UniversalJournalPillChip(style = planJournalStyle, onClick = onOpenJournal)
            }
        }

        item(key = "mochi_plan_top_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "Planner Widgets",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "mochi_plan_day_header") {
            Text(
                text = formatFriendlyDateWithDay(selectedDate, today),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
        }

        if (scheduledHabits.isEmpty() && dayTasks.isEmpty()) {
            item(key = "mochi_plan_empty") {
                MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MochiClayClipboard3D(size = 84.dp)
                        Text("Clear schedule", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("No habits or tasks scheduled for this date.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            val pendingPlanHabits = scheduledHabits.filter {
                val st = HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedPlanHabits = scheduledHabits.filter {
                HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today) == HabitDayState.COMPLETED
            }
            val skippedPlanHabits = scheduledHabits.filter {
                HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            items(pendingPlanHabits, key = { "plan_habit_${it.id}" }) { habit ->
                MochiHabitRowCard(
                    habit = habit,
                    log = selectedLogsMap[habit.id],
                    isCompleted = false,
                    canComplete = canCompleteSelectedDate,
                    dateIso = selectedDateIso,
                    allLogs = allLogs,
                    onCheckToggle = {
                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                            onOpenNumericLog(habit, selectedDateIso)
                        } else {
                            onToggleHabit(habit, selectedDateIso)
                        }
                    },
                    onOpenDetail = { onOpenHabitDetail(habit.id) },
                    onEdit = { onEditHabit(habit) },
                    onDelete = { onDeleteHabit(habit.id) },
                    showDetails = true
                )
            }

            items(dayTasks, key = { "plan_task_${it.id}" }) { task ->
                val phase4Actions = LocalPhase4Actions.current
                val appSettings = ExecutingTheme.settings
                val reduceMotion = ExecutingTheme.reduceMotion
                val isSkipped = !task.isCompleted &&
                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = canCompleteSelectedDate && phase4Actions != null,
                    isCompleted = task.isCompleted,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(20.dp),
                    liteMode = appSettings.liteMode,
                    reduceMotion = reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                    onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                ) {
                    MochiClayCard(cornerRadius = 20.dp, padding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary
                                )
                                Text("Task", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                            if (isSkipped && canCompleteSelectedDate && phase4Actions != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.purpleSoft,
                                    modifier = Modifier.clickable { phase4Actions.unskipTask(task) }
                                ) {
                                    Text(
                                        text = "Restore",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.purpleBottom,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (canCompleteSelectedDate) {
                                MochiClayCheckmark(
                                    checked = task.isCompleted,
                                    enabled = true,
                                    onClick = { onToggleTask(task) },
                                    size = 30.dp
                                )
                            }
                        }
                    }
                }
            }

            if (completedPlanHabits.isNotEmpty()) {
                item(key = "mochi_plan_completed_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable { planCompletedExpanded = !planCompletedExpanded }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Completed (${completedPlanHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (planCompletedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (planCompletedExpanded) {
                    items(completedPlanHabits, key = { "plan_done_habit_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = true,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = true
                        )
                    }
                }
            }

            if (skippedPlanHabits.isNotEmpty()) {
                item(key = "mochi_plan_skipped_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable { planSkippedExpanded = !planSkippedExpanded }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Skipped (${skippedPlanHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (planSkippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (planSkippedExpanded) {
                    items(skippedPlanHabits, key = { "plan_skipped_habit_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = false,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = true
                        )
                    }
                }
            }
        }

        if (selJournals.isNotEmpty()) {
            item(key = "mochi_plan_journals") {
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Journal (${selJournals.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Open →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.purpleBottom,
                                modifier = Modifier.clickable { onOpenJournal() }
                            )
                        }
                        if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (appLockEnabled) {
                                        "${selJournals.size} private reflection(s)"
                                    } else {
                                        "${selJournals.size} journal ${if (selJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            selJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.clayWell)
                                        .clickable { onOpenJournal() }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.style.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.purpleBottom
                                        )
                                        entry.moodLevel?.let { lvl ->
                                            Text(text = MoodEmojis.emojiFor(lvl), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun MochiStatusTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: MochiWidgetHostContext,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val statusListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(MochiStatusPeriod.WEEK) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val summary = remember(allHabits, allLogs, period, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(period.days - 1), today, today)
    }
    val prevSummary = remember(allHabits, allLogs, period, today) {
        ExecutionStatsCalculator.summarizeRange(
            allHabits,
            allLogs,
            today.minusDays(period.days * 2 - 1),
            today.minusDays(period.days),
            today
        )
    }
    val ratePercent: Int? = if (hasHistory) summary.ratePercent else null
    val delta: Int? = if (hasHistory && ratePercent != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4) {
        ratePercent - prevSummary.ratePercent
    } else null
    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).longestStreak
        } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val weekFractions = remember(allHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = (logsByDate[d.toString()] ?: emptyList()).associateBy { it.habitId }
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }

    LazyColumn(
        state = statusListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "mochi_status_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Your progress overview",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
                MochiClayCard(
                    cornerRadius = 14.dp,
                    padding = PaddingValues(0.dp),
                    onClick = {
                        haptics.buttonPress()
                        onOpenWeeklyReview()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Assessment,
                            contentDescription = "Weekly Review",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item(key = "mochi_status_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = statusListState,
                showHeaderWhenEmpty = false
            )
        }

        // Hero Consistency Clay Card (#DCCBF7 with glossy Fluent Emoji 3D Bullseye)
        item(key = "mochi_consistency_hero") {
            val deltaLabel = when {
                !hasHistory || ratePercent == null -> "Collecting data (${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days needed)"
                delta == null -> "No prior period comparison yet"
                delta > 0 -> "↑ +$delta% vs prior period"
                delta < 0 -> "↓ $delta% vs prior period"
                else -> "Steady vs prior period"
            }
            val deltaColor = when {
                delta == null -> palette.inkSecondary
                delta > 0 -> Color(0xFF1EA861)
                delta < 0 -> palette.flameOrange
                else -> palette.inkSecondary
            }
            MochiClayCard(
                cornerRadius = 26.dp,
                tinted = if (palette.isDark) null else palette.claySoftLavender,
                padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Consistency",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = ratePercent?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = deltaColor
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.mochi_fluent_bullseye_3d),
                        contentDescription = "Consistency target",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                }
            }
        }

        // 3 Compact Centred Clay Stat Tiles with Fluent Emoji 3D Icons
        item(key = "mochi_stat_trio") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_fire_3d),
                            contentDescription = "Day Streak",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${bestStreak}d / ${bestAllTimeStreak}d",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Streak / Best",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_check_3d),
                            contentDescription = "Done",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${summary.completedCount}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mochi_fluent_calendar_3d),
                            contentDescription = "Total",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${summary.scheduledCount}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Weekly Activity Rounded Purple Pill Bar Chart Card
        item(key = "mochi_weekly_activity") {
            MochiClayCard(
                cornerRadius = 26.dp,
                padding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Activity",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.segmentSwitch()
                                val entries = MochiStatusPeriod.entries
                                period = entries[(entries.indexOf(period) + 1) % entries.size]
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkSecondary
                        )
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = "Change period",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                MochiClayWeeklyChart(dayValues = weekFractions, chartHeight = 136.dp)
            }
        }

        items(activeHabits, key = { "mochi_stat_habit_${it.id}" }) { habit ->
            val hLogs = allLogs.filter { it.habitId == habit.id }
            val hStreak = StreakCalculator.calculate(habit, hLogs, today).currentStreak
            val hSummary = ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, today.minusDays(29), today, today)
            val hasHabitHistory = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
            MochiClayCard(
                cornerRadius = 20.dp,
                padding = PaddingValues(14.dp),
                onClick = { onOpenHabitDetail(habit.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MochiClayIcon3D(iconKey = habit.iconKey, category = habit.category, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(habit.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text(
                            text = if (hasHabitHistory) {
                                hSummary.ratePercent?.let { "$it% · 30-day rate" } ?: "No scheduled days"
                            } else {
                                "Collecting history"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayWell,
                        border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.25f)),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MochiClayFlame3D(size = 15.dp, animate = hStreak > 0 && !ExecutingTheme.reduceMotion)
                            Text(
                                text = "${hStreak}d",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        item(key = "mochi_more_insights_toggle") {
            MochiClayCard(
                cornerRadius = 20.dp,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = {
                    haptics.buttonPress()
                    moreInsightsExpanded = !moreInsightsExpanded
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "More Insights",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            item(key = "mochi_insights_shortcuts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MochiClayButton(
                        text = "Weekly Review",
                        onClick = onOpenWeeklyReview,
                        secondary = true,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                    MochiClayButton(
                        text = "Trackers",
                        onClick = onOpenTrackers,
                        secondary = true,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiFocusTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    focusSessions: List<FocusSessionEntity>,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var autoFinishSentForEpoch by remember(settings.activeFocusStartEpochMs) { mutableStateOf(false) }
    LaunchedEffect(settings.activeFocusRunning, settings.activeFocusStartEpochMs) {
        while (settings.activeFocusRunning) {
            nowMs = System.currentTimeMillis()
            val elapsed = FocusTimerEngine.computeElapsedMillis(
                isRunning = true,
                startEpochMs = settings.activeFocusStartEpochMs,
                accumulatedMs = settings.activeFocusAccumulatedMs,
                nowEpochMs = nowMs
            )
            if (FocusTimerEngine.isCountdownFinished(FocusModeType.POMODORO, settings.activeFocusPlannedSeconds, elapsed)) {
                if (!autoFinishSentForEpoch) {
                    autoFinishSentForEpoch = true
                    haptics.saveSuccess()
                    onFinishFocus(true, true)
                }
                break
            }
            delay(250L)
        }
    }

    var selectedPresetMin by rememberSaveable { mutableIntStateOf(settings.defaultPomodoroWorkMin.coerceIn(5, 120)) }
    var linkedHabitId by rememberSaveable(settings.activeFocusLinkedHabitId) {
        mutableStateOf(settings.activeFocusLinkedHabitId.takeIf { it > 0L })
    }

    val isRunning = settings.activeFocusRunning
    val plannedSeconds = if (isRunning || settings.activeFocusAccumulatedMs > 0L) {
        settings.activeFocusPlannedSeconds.coerceAtLeast(60)
    } else {
        selectedPresetMin * 60
    }
    val elapsedMs = FocusTimerEngine.computeElapsedMillis(
        isRunning = isRunning,
        startEpochMs = settings.activeFocusStartEpochMs,
        accumulatedMs = settings.activeFocusAccumulatedMs,
        nowEpochMs = nowMs
    )
    val remainingSec = FocusTimerEngine.computeRemainingSeconds(
        mode = FocusModeType.POMODORO,
        plannedSeconds = plannedSeconds,
        elapsedMillis = elapsedMs
    )
    val progress = (1f - (remainingSec.toFloat() / plannedSeconds.toFloat())).coerceIn(0f, 1f)
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val todayFocusMin = remember(focusSessions, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, today, today).totalMinutes
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mochi_focus_presets") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    val sel = selectedPresetMin == mins && !isRunning && settings.activeFocusAccumulatedMs == 0L
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) palette.purpleBottom else palette.clayElevated,
                        border = BorderStroke(1.dp, if (sel) Color.White.copy(alpha = 0.25f) else palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = !isRunning && settings.activeFocusAccumulatedMs == 0L) {
                                haptics.segmentSwitch()
                                selectedPresetMin = mins
                            }
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) Color.White else palette.inkPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }

        item(key = "mochi_focus_ring") {
            MochiClayCard(
                cornerRadius = 28.dp,
                padding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val inset = stroke / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val tl = Offset(inset, inset)
                            drawArc(
                                color = palette.clayWell,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            val sweep = 360f * (if (isRunning || settings.activeFocusAccumulatedMs > 0L) progress else 0f)
                            drawArc(
                                brush = Brush.sweepGradient(listOf(palette.purpleTop, palette.purpleBottom, palette.purpleTop)),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = FocusTimerEngine.formatMmSs(remainingSec),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (isRunning) "Focusing now" else if (settings.activeFocusAccumulatedMs > 0L) "Paused" else "Ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    MochiClayButton(
                        text = if (isRunning) "Pause" else if (settings.activeFocusAccumulatedMs > 0L) "Resume" else "Start Focus",
                        onClick = {
                            if (isRunning) {
                                onPauseFocus()
                            } else {
                                val linkedName = activeHabits.firstOrNull { it.id == linkedHabitId }?.name ?: "Focus"
                                onStartOrResumeFocus(
                                    FocusModeType.POMODORO,
                                    FocusSessionPhase.WORK,
                                    plannedSeconds,
                                    linkedHabitId,
                                    linkedName
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isRunning || settings.activeFocusAccumulatedMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MochiClayButton(
                                text = "Finish",
                                secondary = true,
                                height = 44.dp,
                                modifier = Modifier.weight(1f),
                                onClick = { onFinishFocus(true, true) }
                            )
                            MochiClayButton(
                                text = "Reset",
                                secondary = true,
                                height = 44.dp,
                                modifier = Modifier.weight(1f),
                                onClick = onCancelFocus
                            )
                        }
                    }
                }
            }
        }

        if (activeHabits.isNotEmpty()) {
            item(key = "mochi_focus_link") {
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(16.dp)) {
                    Text("Link Habit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeHabits.take(6).forEach { h ->
                            val sel = linkedHabitId == h.id
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purpleBottom else palette.clayWell,
                                shadowElevation = 0.dp,
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    linkedHabitId = if (sel) null else h.id
                                }
                            ) {
                                Text(
                                    text = h.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (sel) Color.White else palette.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "mochi_focus_today") {
            MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focused Today", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Text("$todayFocusMin min", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.purpleBottom)
                }
            }
        }
    }
}

@Composable
private fun MochiProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onOpenAchievements: () -> Unit,
    onOpenWidgetGallery: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val totalDone = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val overallSuccess = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }

    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var avatarBitmap by remember(settings.profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }
    val photoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { path ->
            onUpdateSettings { it.copy(profilePhotoPath = path) }
        }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Centered 3D Clay Profile Avatar + Name (airier clay layout matching 1576.png + no top header 2!)
        item(key = "mochi_profile_hero") {
            val mochiPhase4 = LocalPhase4Actions.current
            val mochiMaxAura = mochiPhase4?.isMaxAuraActive == true
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    MaxAuraAvatarFrame(
                        enabled = mochiMaxAura,
                        size = 92.dp,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        MochiClayAvatarFrame(
                            profilePhotoPath = settings.profilePhotoPath,
                            userName = settings.userName,
                            size = 92.dp,
                            onClick = { photoController.openActionMenu() }
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(38.dp)
                            .clickable {
                                haptics.buttonPress()
                                onOpenSettings()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.inkPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable {
                        nameDraft = settings.userName
                        showNameDialog = true
                    }
                ) {
                    Text(
                        text = settings.userName.ifBlank { "Builder" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit name", tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                }
                ProfileFeaturedBadgeStrip(
                    highestRank = mochiPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = mochiPhase4?.featuredBadgeRank,
                    maxAuraActive = mochiMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // 2. 3-tile Clay Lifetime Row (Streak / Done / Success matching 1576.png)
        item(key = "mochi_profile_stats") {
            val phase4Actions = LocalPhase4Actions.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MochiClayCard(
                    cornerRadius = 22.dp,
                    padding = PaddingValues(14.dp),
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                ) {
                    MochiClayFlame3D(size = 24.dp, animate = bestStreak > 0)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$bestStreak", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text("Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp), modifier = Modifier.weight(1f)) {
                    MochiClayIcon3D(iconKey = "done_green", size = 24.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$totalDone", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text("Done", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp), modifier = Modifier.weight(1f)) {
                    MochiClayIcon3D(iconKey = "target", size = 24.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$overallSuccess%", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = palette.inkPrimary)
                    Text("Success", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
            }
        }

        // 3. Appearance
        item(key = "mochi_settings_appearance") {
            Text(
                text = "APPEARANCE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                MochiToggleRow(
                    icon = if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                    title = "Dark Mode",
                    subtitle = "Switch app light or dark theme",
                    checked = palette.isDark,
                    onCheckedChange = { dark ->
                        haptics.segmentSwitch()
                        onUpdateSettings { it.withUnifiedDarkMode(dark) }
                    }
                )
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiNavListRow(Icons.Outlined.Palette, "Appearance Studio", "Theme, widgets & visual style", onOpenAppearanceStudio)
                if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                    HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                    MochiNavListRow(Icons.Outlined.Widgets, "Widget Gallery", "Add or customize dashboard widgets", onOpenWidgetGallery)
                }
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.Bolt,
                    title = "Lite Mode",
                    subtitle = "Simplify surfaces for speed",
                    checked = settings.liteMode,
                    onCheckedChange = { enabled ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(liteMode = enabled) }
                    }
                )
            }
        }

        // 4. Notifications & Behavior
        item(key = "mochi_settings_notifications_behavior") {
            Text(
                text = "NOTIFICATIONS & BEHAVIOR",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                MochiNavListRow(Icons.Outlined.NotificationsActive, "Notifications", "Manage alerts and quiet hours", onOpenNotifications)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Sound Effects",
                    subtitle = "Play sound on completion",
                    checked = settings.focusSoundEnabled,
                    onCheckedChange = { enabled ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                    }
                )
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 8.dp))
                MochiToggleRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Vibration feedback on taps",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings {
                            it.copy(
                                hapticsEnabled = enabled,
                                hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                            )
                        }
                    }
                )
            }
        }

        // 5. Data, Backup & About
        item(key = "mochi_settings_data_about") {
            Text(
                text = "DATA, BACKUP & ABOUT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(vertical = 6.dp)) {
                MochiNavListRow(Icons.Outlined.Backup, "Data & Backup", "Back up and restore your data", onOpenBackup)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Settings, "All Settings & About", "Manage preferences and app info", onOpenSettings)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", "Discipline ranks and milestone rewards", onOpenRanksAndRewards)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.EmojiEvents, "Achievements", "View unlocked milestones", onOpenAchievements)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.AutoAwesome, "Premium Plans", "₹49 first mo · ₹499/yr · ₹799 lifetime", onOpenPremiumPlans)
            }
        }

        // 6. Productivity Suite
        item(key = "mochi_profile_suite") {
            Text(
                text = "WORKSPACE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(vertical = 6.dp)) {
                MochiNavListRow(Icons.Outlined.TrackChanges, "Goals & Milestones", "Track long-term goals", onOpenGoals)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Repeat, "Routines", "Manage daily routines", onOpenRoutines)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.Book, "Journal & Reflections", "Write daily reflections", onOpenJournal)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.TrendingUp, "Personal Trackers", "Track health & personal metrics", onOpenTrackers)
                HorizontalDivider(color = palette.divider, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                MochiNavListRow(Icons.Outlined.AutoAwesome, "Habit Templates", "Browse habit starter packs", onOpenTemplates)
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = palette.clayElevated,
            title = { Text("Your Name", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text("Display name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = nameDraft.trim()) }
                    showNameDialog = false
                }) { Text("Save", color = palette.purpleBottom, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel", color = palette.inkSecondary) }
            }
        )
    }
}

@Composable
private fun MochiNavListRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.purpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.purpleBottom, modifier = Modifier.size(18.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun MochiToggleRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMochiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.purpleSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.purpleBottom, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = resolveAccentOnColor(palette.purpleBottom),
                checkedTrackColor = palette.purpleBottom
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MochiAchievementsSheet(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    bestStreak: Int,
    onDismiss: () -> Unit
) {
    val palette = LocalMochiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalCompleted = remember(allLogs) { allLogs.count { it.state == HabitDayState.COMPLETED } }
    val totalFocusMin = remember(focusSessions) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions).totalMinutes
    }

    val milestones = listOf(
        Triple("First Step", "Complete 1 habit", totalCompleted >= 1),
        Triple("7-Day Rhythm", "Reach a 7-day active streak", bestStreak >= 7),
        Triple("Consistency Builder", "Complete 25 habits total", totalCompleted >= 25),
        Triple("Deep Focus", "Log 60 minutes of focus time", totalFocusMin >= 60),
        Triple("Habit Architect", "Maintain 3+ active habits", activeHabits.size >= 3)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.claySurface,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MochiClayTrophy3D(size = 96.dp, animate = true)
            Text(
                text = "Achievements",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
            Text(
                text = "${milestones.count { it.third }} of ${milestones.size} real milestones unlocked",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )

            milestones.forEach { (title, desc, unlocked) ->
                MochiClayCard(
                    cornerRadius = 20.dp,
                    selectedBorder = unlocked,
                    padding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (unlocked) palette.mintSoft else palette.clayWell,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = if (unlocked) "Unlocked" else "In progress",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (unlocked) palette.mint else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
