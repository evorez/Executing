package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.ui.*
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
import androidx.compose.material.icons.outlined.CloudQueue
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
import `in`.evorez.executing.domain.engine.TopPriorityEngine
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
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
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

internal enum class MochiStatusPeriod(val label: String, val days: Long) {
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
    onOpenPremiumPlans: () -> Unit = {},
    focusCallbacks: FocusControllerCallbacks? = null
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
    val rescuedDates = settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today, rescuedDates).currentStreak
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

    val showBottomNav = !showCreateHabit && (!showFocusScreen || settings.focusShowInNavbar)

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
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar,
                    isFocusSelected = showFocusScreen,
                    onSelectFocus = {
                        widgetEditMode = false
                        showCreateHabit = false
                        editingHabitId = null
                        showFocusScreen = true
                    }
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
                            CompositionLocalProvider(LocalExecutingBottomClearance provides bottomClearance) {
                                FocusScreen(
                                    settings = settings,
                                    habits = activeHabits,
                                    tasks = allTasks,
                                    goals = goals,
                                    sessions = focusSessions,
                                    onBack = { showFocusScreen = false },
                                    onStartOrResume = { m, p, sec, hId, _, _, lbl ->
                                        onStartOrResumeFocus(m, p, sec, hId, lbl)
                                    },
                                    onPause = onPauseFocus,
                                    onFinish = onFinishFocus,
                                    onCancel = onCancelFocus,
                                    onUpdateSettings = onUpdateSettings,
                                    showBackButton = !settings.focusShowInNavbar,
                                    focusCallbacks = focusCallbacks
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
                                            val delta = `in`.evorez.executing.domain.engine.LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
                                            onLogTrackerValue(water.id, todayIso, cur + delta)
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

internal data class MochiWidgetHostContext(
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
internal fun MochiWidgetSlot(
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
