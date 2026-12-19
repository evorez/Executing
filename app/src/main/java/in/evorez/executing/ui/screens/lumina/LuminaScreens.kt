package `in`.evorez.executing.ui.screens.lumina

import android.content.ComponentName
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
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
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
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
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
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
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
fun LuminaEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    onToggleTask: (TaskEntity) -> Unit = {},
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark, resolved.editionAccentId, resolved.accentIntensity) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.LUMINA,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        buildLuminaPalette(resolved.isDark, accentOverride = accentOverride)
    }
    var currentTab by rememberSaveable { mutableStateOf(LuminaTab.TODAY) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }

    val luminaWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.LUMINA)
    }
    val rawLuminaBoardData = remember(settings, activeHabits, allHabits, allLogs, focusSessions, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val sharedLuminaMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawLuminaBoardData)
    val luminaBoardData = remember(rawLuminaBoardData, sharedLuminaMetrics) {
        rawLuminaBoardData.copy(precomputedMetrics = sharedLuminaMetrics)
    }
    val luminaWidgetCtx = LuminaWidgetHostContext(
        layout = luminaWidgetLayout,
        data = luminaBoardData,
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
            onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.LUMINA, next) }
        },
        onToggleHabitToday = { h -> onToggleHabitOnDate(h, LocalDate.now().toString()) },
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = { currentTab = LuminaTab.FOCUS },
        onOpenHabits = { currentTab = LuminaTab.CALENDAR },
        onOpenInsights = { currentTab = LuminaTab.INSIGHTS },
        onOpenGoals = onOpenGoals,
        onLogHydration = {
            val todayIso = LocalDate.now().toString()
            val water = trackers.firstOrNull {
                it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
            } ?: trackers.firstOrNull()
            if (water != null) {
                val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
                val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
                onLogTrackerValue(water.id, todayIso, cur + delta)
            }
        },
        onToggleDiscipline = {
            onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
        }
    )
    val dismissSnackbar = LocalDismissSnackbar.current
    LaunchedEffect(currentTab, showCreateHabit) {
        dismissSnackbar()
    }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingHabit = remember(editingHabitId, allHabits) {
        editingHabitId?.let { id -> allHabits.firstOrNull { it.id == id } }
    }

    val hasPendingReminders = remember(activeHabits, allLogs) {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val logMap = allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        activeHabits.any { h ->
            val st = HabitScheduleEngine.resolveDayState(h, today, logMap[h.id], today)
            HabitScheduleEngine.isScheduledOn(h, today) &&
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }

    val showBottomNav = !showCreateHabit

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && !showCreateHabit && currentTab != LuminaTab.TODAY) {
        currentTab = LuminaTab.TODAY
    }

    val currentSettings = ExecutingTheme.settings
    val effectiveLuminaSettings = remember(currentSettings, currentTab, showCreateHabit) {
        if (currentTab == LuminaTab.TODAY && !showCreateHabit) {
            currentSettings.copy(autoHideNavOnScroll = false)
        } else {
            currentSettings
        }
    }

    CompositionLocalProvider(
        LocalLuminaColors provides palette,
        LocalAppSettings provides effectiveLuminaSettings
    ) {
        EditionFloatingPillShell(
            showNavBar = showBottomNav,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.40f else 0.34f),
            resetKey = currentTab to showCreateHabit,
            navBarContent = { onInteractionChanged ->
                LuminaBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            CompositionLocalProvider(LocalLuminaBottomClearance provides bottomClearance) {
                LuminaSunriseBackdrop(
                    glowStyle = settings.luminaGlowStyle,
                    glowIntensity = settings.luminaGlowIntensity
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!showCreateHabit && currentTab == LuminaTab.TODAY) {
                            LuminaTopHeader(
                                profilePhotoPath = settings.profilePhotoPath,
                                hasPendingReminders = hasPendingReminders,
                                onToggleTheme = {
                                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                                },
                                onLongPressThemeToggle = onOpenAppearanceStudio,
                                onBellClick = onOpenNotifications,
                                onAvatarClick = {
                                    showCreateHabit = false
                                    currentTab = LuminaTab.PROFILE
                                },
                                rankingState = rankingState,
                                rewardsSnapshot = rewardsSnapshot,
                                onOpenRanksAndRewards = onOpenRanksAndRewards
                            )
                        }

                        if (showCreateHabit) {
                            LuminaCreateHabitScreen(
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
                        } else {
                            when (currentTab) {
                                LuminaTab.TODAY -> LuminaTodayTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    journalEntries = journalEntries,
                                    trackerLogs = trackerLogs,
                                    focusSessions = focusSessions,
                                    selectedDateIso = selectedDateIso,
                                    widgetCtx = luminaWidgetCtx,
                                    onSelectDate = { selectedDateIso = it },
                                    onToggleHabit = onToggleHabitOnDate,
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
                                    onOpenInsights = { currentTab = LuminaTab.INSIGHTS }
                                )

                                LuminaTab.CALENDAR -> LuminaCalendarTab(
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    trackers = trackers,
                                    trackerLogs = trackerLogs,
                                    journalEntries = journalEntries,
                                    appLockEnabled = settings.appLockEnabled,
                                    selectedDateIso = selectedDateIso,
                                    widgetCtx = luminaWidgetCtx,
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
                                    onAddHabitForDate = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenJournal = onOpenJournal
                                )

                                LuminaTab.INSIGHTS -> LuminaInsightsTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    journalEntries = journalEntries,
                                    trackerLogs = trackerLogs,
                                    focusSessions = focusSessions,
                                    widgetCtx = luminaWidgetCtx,
                                    onJumpToCalendar = { currentTab = LuminaTab.CALENDAR },
                                    onOpenHabitDetail = onOpenHabitDetail
                                )

                                LuminaTab.FOCUS -> LuminaFocusTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    focusSessions = focusSessions,
                                    onStartOrResumeFocus = onStartOrResumeFocus,
                                    onPauseFocus = onPauseFocus,
                                    onFinishFocus = onFinishFocus,
                                    onCancelFocus = onCancelFocus
                                )

                                LuminaTab.PROFILE -> LuminaProfileTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    goals = goals,
                                    focusSessions = focusSessions,
                                    onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                    onOpenGoals = onOpenGoals,
                                    onOpenJournal = onOpenJournal,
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
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.LUMINA,
            currentLayout = luminaWidgetLayout,
            data = luminaBoardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(luminaWidgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.LUMINA, next) }
                showWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(luminaWidgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.LUMINA, next) }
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

private data class LuminaWidgetHostContext(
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
    val onOpenGoals: () -> Unit,
    val onLogHydration: () -> Unit,
    val onToggleDiscipline: () -> Unit
)

@Composable
private fun LuminaWidgetSlot(
    ctx: LuminaWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.LUMINA,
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
        onOpenGoals = ctx.onOpenGoals,
        onLogHydration = ctx.onLogHydration,
        onToggleDiscipline = ctx.onToggleDiscipline
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaTodayTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    selectedDateIso: String,
    widgetCtx: LuminaWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenCreateHabit: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekDays = remember(selectedDate, firstDayOfWeek) {
        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }

    val topPriorityResolution = remember(allHabits, selectedLogsMap, allTasks, settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val scheduledHabits = remember(allHabits, selectedLogsMap, selectedDate, topPriorityHabitIds) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val completedCount = remember(scheduledHabits, selectedLogsMap, selectedDate, today) {
        scheduledHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val completionFraction = if (scheduledHabits.isEmpty()) 0f else completedCount.toFloat() / scheduledHabits.size.toFloat()
    val completionPercent = (completionFraction * 100).toInt()

    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val energyScore: Int? = remember(
        allHabits,
        selectedLogsMap,
        allTasks,
        journalEntries,
        trackerLogs,
        selectedDate,
        selectedDateIso,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForDate(
            date = selectedDate,
            habits = allHabits,
            logsForDate = selectedLogsMap.values.toList(),
            tasksForDate = allTasks.filter { it.dateIso == selectedDateIso },
            journalEntriesForDate = journalEntries.filter { it.dateIso == selectedDateIso },
            trackerLogsForDate = trackerLogs.filter { it.dateIso == selectedDateIso },
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val weekCurve = remember(allHabits, logsByDate, weekDays, today) {
        weekDays.map { day ->
            val iso = day.toString()
            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekDelta: Int? = if (hasHistory && thisWeekSummary.ratePercent != null && prevWeekSummary.ratePercent != null && prevWeekSummary.scheduledCount >= 4) {
        thisWeekSummary.ratePercent - prevWeekSummary.ratePercent
    } else null

    val bestTimeLabel: String? = remember(allHabits, allLogs, focusSessions) {
        ExecutionStatsCalculator.computeBestTimeWindow(allHabits, allLogs, focusSessions)
    }

    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val nowMinutes = remember(today) { LocalTime.now().let { it.hour * 60 + it.minute } }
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

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "lumina_home_top_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "lumina_week_strip") {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
                    if (selectedDate != today) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violet.copy(alpha = 0.14f),
                                modifier = Modifier.clickable {
                                    haptics.calendarSelect()
                                    onSelectDate(today.toString())
                                }
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.violet,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val iso = day.toString()
                            val isSelected = iso == selectedDateIso
                            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                            val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                            val allDone = dSched.isNotEmpty() && dSched.all { h ->
                                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(palette.violet, palette.indigo))
                                        else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDate(iso)
                                    }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.inkSecondary
                                )
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else palette.inkPrimary
                                )
                                if (allDone) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else palette.emerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (isSelected) palette.violet else Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 7.dp else 14.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 0.dp else 1.5.dp,
                                                color = if (isSelected) Color.Transparent else palette.inkMuted.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "lumina_hero_bento") {
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(0.95f).height(168.dp),
                        cornerRadius = 22.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LuminaProgressRing(
                                progress = completionFraction,
                                percentText = if (scheduledHabits.isEmpty()) "No Data" else "$completionPercent%",
                                subtitleText = if (scheduledHabits.isEmpty()) "No tasks" else "Complete",
                                ringSize = 122.dp,
                                strokeWidth = 12.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.25f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminaGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp),
                                cornerRadius = 18.dp,
                                onClick = { phase4Actions?.openStreakDetails?.invoke() }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(palette.peachSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "$bestStreak days",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Current Streak",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            LuminaGlassCard(modifier = Modifier.weight(1f).height(76.dp), cornerRadius = 18.dp) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.sky, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = energyScore?.let { "$it/100" } ?: "—",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Energy & Focus",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.fillMaxWidth().height(82.dp),
                            cornerRadius = 18.dp,
                            onClick = onOpenInsights
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Weekly Trend",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = when {
                                            weekDelta == null -> "—"
                                            weekDelta > 0 -> "↑ +$weekDelta%"
                                            weekDelta < 0 -> "↓ $weekDelta%"
                                            else -> "0%"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            weekDelta == null -> palette.inkMuted
                                            weekDelta > 0 -> palette.emerald
                                            weekDelta < 0 -> palette.orange
                                            else -> palette.inkSecondary
                                        }
                                    )
                                }
                                LuminaMiniSparkline(
                                    points = weekCurve,
                                    lineColor = palette.violet,
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                )
                            }
                        }
                    }
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "lumina_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        item(key = "lumina_home_middle_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "lumina_today_habits") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (selectedDate == today) "Today" else formatFriendlyDateWithDay(selectedDate),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "$completedCount of ${scheduledHabits.size} completed",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violet,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onOpenCreateHabit()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("New", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }

                    if (scheduledHabits.isEmpty()) {
                        LuminaGlassCard(cornerRadius = 20.dp, onClick = onOpenCreateHabit) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(28.dp))
                                Text("Make today count.", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Create a habit or import a list to begin.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                                if (phase4Actions != null) {
                                    TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                                        Text("Paste Multiple →", color = palette.violet)
                                    }
                                }
                            }
                        }
                        } else {
                            val remainingHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            val completedHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            val skippedHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            var completedExpanded by rememberSaveable { mutableStateOf(false) }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingHabits.isNotEmpty()) {
                                    LuminaGlassCard(cornerRadius = 18.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.7f))
                                        ) {
                                            remainingHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, allLogs, today) {
                                                    StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                }
                                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                val curRecVal = selectedLogsMap[habit.id]?.recordedValue ?: 0.0
                                                LuminaCompactHabitRow(
                                                    habit = habit,
                                                    isDone = false,
                                                    isSkipped = selectedLogsMap[habit.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    trailingExtra = if (canCompleteSel && phase4Actions != null &&
                                                        (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                                    ) {
                                                        {
                                                            HabitSmartQuickActionPill(
                                                                habit = habit,
                                                                log = selectedLogsMap[habit.id],
                                                                linkedTracker = null,
                                                                waterCupSizeMl = settings.waterCupSizeMl,
                                                                onToggleBoolean = { onToggleHabit(habit, selectedDateIso) },
                                                                onQuickIncrement = { delta ->
                                                                    phase4Actions.incrementHabitQuickly(habit, selectedDateIso, delta)
                                                                },
                                                                onOpenQuickLog = {
                                                                    phase4Actions.openQuickLogForHabit(habit, selectedDateIso)
                                                                },
                                                                onLaunchFocus = {
                                                                    phase4Actions.launchFocusForHabit(habit, curRecVal)
                                                                }
                                                            )
                                                        }
                                                    } else null,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaCompactHabitRow
                                                        haptics.habitCheck(true)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    }
                                                )
                                                if (idx < remainingHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LuminaGlassCard(cornerRadius = 18.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.emerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Today's done. Well executed.",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.emerald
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
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White)
                                                ) {
                                                    Text("Plan Tomorrow")
                                                }
                                            }
                                        }
                                    }
                                }

                                if (completedHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedHabits.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = completedExpanded) {
                                        LuminaGlassCard(cornerRadius = 18.dp) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoft.copy(alpha = 0.7f))
                                            ) {
                                                completedHabits.forEachIndexed { idx, habit ->
                                                    val hStreak = remember(habit, allLogs, today) {
                                                        StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                    }
                                                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                    LuminaCompactHabitRow(
                                                        habit = habit,
                                                        isDone = true,
                                                        dateIso = selectedDateIso,
                                                        streakDays = hStreak,
                                                        canComplete = canCompleteSel,
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onCheck = {
                                                            if (!canCompleteSel) return@LuminaCompactHabitRow
                                                            haptics.habitCheck(false)
                                                            onToggleHabit(habit, selectedDateIso)
                                                        }
                                                    )
                                                    if (idx < completedHabits.lastIndex) {
                                                        HorizontalDivider(
                                                            color = palette.divider,
                                                            modifier = Modifier.padding(horizontal = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (skippedHabits.isNotEmpty()) {
                                    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptics.buttonPress()
                                                    skippedExpanded = !skippedExpanded
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Skipped (${skippedHabits.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.inkSecondary
                                            )
                                            Icon(
                                                imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = null,
                                                tint = palette.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = skippedExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoft.copy(alpha = 0.7f))
                                            ) {
                                                skippedHabits.forEachIndexed { idx, habit ->
                                                    val hStreak = remember(habit, allLogs, today) {
                                                        StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                    }
                                                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                    LuminaCompactHabitRow(
                                                        habit = habit,
                                                        isDone = false,
                                                        isSkipped = true,
                                                        dateIso = selectedDateIso,
                                                        streakDays = hStreak,
                                                        canComplete = canCompleteSel,
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onCheck = {
                                                            if (!canCompleteSel) return@LuminaCompactHabitRow
                                                            phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                                                ?: onToggleHabit(habit, selectedDateIso)
                                                        }
                                                    )
                                                    if (idx < skippedHabits.lastIndex) {
                                                        HorizontalDivider(
                                                            color = palette.divider,
                                                            modifier = Modifier.padding(horizontal = 10.dp)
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

        item(key = "lumina_insights") {
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        onClick = onOpenInsights
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Color(0xFFEAB308), modifier = Modifier.size(17.dp))
                                Text(
                                    text = bestTimeLabel?.let { "Best time: ${it.lowercase()}" } ?: "Building pattern",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = bestTimeLabel?.let {
                                    "Your completed logs and focus sessions peak in the ${it.lowercase()}."
                                } ?: "Complete a few habits or focus sessions to uncover your peak time of day.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        tint = palette.emeraldSoft,
                        borderColor = palette.emerald.copy(alpha = 0.28f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(17.dp))
                                Text(
                                    text = if (completionPercent >= 70) "On track!" else "Keep going!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = "You've completed $completionPercent% of today's habits.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.emerald.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(completionFraction.coerceAtLeast(0.04f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.emerald)
                                    )
                                }
                                Text(
                                    text = "$completionPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                        }
                    }
            }
        }

        item(key = "lumina_universal_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "Widgets",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }
    }
}

@Composable
private fun LuminaCompactHabitRow(
    habit: HabitEntity,
    isDone: Boolean,
    isSkipped: Boolean = false,
    dateIso: String = LocalDate.now().toString(),
    streakDays: Int = 0,
    canComplete: Boolean = true,
    trailingExtra: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    onCheck: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val phase4Actions = LocalPhase4Actions.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = ExecutingTheme.settings.liteMode
    val iconRes = remember(habit.iconKey, habit.category, habit.name) {
        fluentHabitIconRes(habit.iconKey, habit.category, habit.name)
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isDone,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(12.dp),
        liteMode = liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardSoft.copy(alpha = 0.92f))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            trailingExtra?.invoke()
            if (canComplete) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isDone) palette.emerald else Color.Transparent)
                        .border(
                            width = if (isDone) 0.dp else 1.5.dp,
                            color = if (isDone) Color.Transparent else palette.inkMuted,
                            shape = CircleShape
                        )
                        .clickable(onClick = onCheck),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaTodayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    isDone: Boolean,
    dateIso: String = log?.dateIso ?: LocalDate.now().toString(),
    streakDays: Int = 0,
    canComplete: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onCheck: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val palette = LocalLuminaColors.current
    val phase4Actions = LocalPhase4Actions.current
    val haptics = LocalExecutingHaptics.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = ExecutingTheme.settings.liteMode
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    val progress = HabitScheduleEngine.progressFraction(habit, log)
    val visual = luminaHabitVisual(habit.iconKey, habit.colorKey, habit.name)
    val iconRes = remember(habit.iconKey, habit.category, habit.name) {
        fluentHabitIconRes(habit.iconKey, habit.category, habit.name)
    }

    val subtitle = when (habit.type) {
        HabitType.NUMERICAL -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
            val unitLabel = habit.unit.ifBlank { "times" }
            "$cur of $tgt $unitLabel"
        }
        HabitType.DURATION -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
            if (cur > 0) "$cur of $tgt min" else "$tgt min · Anytime today"
        }
        else -> {
            val rem = habit.reminderTimeMinutes ?: habit.startTimeMinutes
            if (rem != null) "Target: ${formatTime12Hour(rem)}" else habit.category
        }
    }

    val chipText = when {
        habit.type == HabitType.DURATION && (habit.reminderTimeMinutes ?: habit.startTimeMinutes) != null ->
            formatTime12Hour((habit.reminderTimeMinutes ?: habit.startTimeMinutes)!!)
        habit.type == HabitType.NUMERICAL && (habit.reminderTimeMinutes ?: habit.startTimeMinutes) != null ->
            formatTime12Hour((habit.reminderTimeMinutes ?: habit.startTimeMinutes)!!)
        else -> null
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isDone,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(14.dp),
        liteMode = liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardSoft.copy(alpha = 0.92f))
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (habit.type != HabitType.BOOLEAN) {
                LuminaSegmentedProgressDots(
                    fraction = progress,
                    accentColor = visual.tint,
                    segments = if (habit.type == HabitType.NUMERICAL) 6 else 4
                )
            }

            if (chipText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardSoft
                ) {
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.peachSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(11.dp))
                        Text("${streakDays}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.orange)
                    }
                }
            }

            trailingExtra?.invoke()

            if (isSkipped && canComplete && phase4Actions != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.violetSoft,
                    modifier = Modifier.clickable {
                        haptics.buttonPress()
                        phase4Actions.unskipHabit(habit, dateIso)
                    }
                ) {
                    Text(
                        text = "Restore",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.violet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (canComplete) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isDone) palette.emerald else Color.Transparent)
                        .border(
                            width = if (isDone) 0.dp else 1.8.dp,
                            color = if (isDone) Color.Transparent else palette.inkMuted.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable(onClick = onCheck),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaCalendarTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: LuminaWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onDeleteHabit: (Long) -> Unit = {},
    onAddHabitForDate: () -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalLuminaColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val calListState = rememberLazyListState()
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val luminaCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    LaunchedEffect(selectedDate) {
        if (luminaCalController.selectedDate != selectedDate) {
            luminaCalController.selectDate(selectedDate)
        }
    }
    val visibleMonth = luminaCalController.visibleMonth
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    val selectedDayLogs = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }
    val selectedDayHabits = remember(allHabits, selectedDayLogs, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
    }

    val currentStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    val monthRate = remember(allHabits, allLogs, visibleMonth, today) {
        ExecutionStatsCalculator.summarizeRange(
            allHabits,
            allLogs,
            visibleMonth.atDay(1),
            visibleMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it },
            today
        ).ratePercent ?: 0
    }
    val totalActiveDays = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.dateIso }.distinct().size
    }

    val milestoneTarget = when {
        bestStreak >= 30 -> 30
        bestStreak >= 14 -> 14
        else -> 7
    }
    val milestoneUnlocked = bestStreak >= milestoneTarget
    val luminaTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.violet,
            onAccent = resolveAccentOnColor(palette.violet),
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.cardBg.copy(alpha = 0.72f),
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val luminaMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val luminaMoodByDate = remember(trackerLogs, luminaMoodTrackerId) {
        if (luminaMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == luminaMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val luminaJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val luminaTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = calListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                UniversalJournalPillChip(style = luminaTimelineStyle, onClick = onOpenJournal)
            }
            Text(
                text = "Build consistency and grow your streaks over time.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Tasks",
                style = luminaTimelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = luminaTimelineState,
                    style = luminaTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = calListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalLuminaBottomClearance.current),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "lumina_habits_widgets") {
                Column(
                    modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Tasks & Habits",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                    LuminaWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.PLANNER_TOP,
                        sectionTitle = "Planner",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = luminaTimelineState,
                style = luminaTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    haptics.habitCheck(true)
                    onToggleHabit(h, d.toString())
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = { d ->
                    onSelectDate(d.toString())
                    onAddHabitForDate()
                },
                keyPrefix = "lumina_tl",
                moodByDate = luminaMoodByDate,
                journalsByDate = luminaJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {

        // Compact weekly calendar by default; expands smoothly into Lumina Monthly Calendar
        item {
            val luminaCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerCornerRadius = 22.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardBg,
                navButtonIcon = palette.inkPrimary,
                accent = palette.violet,
                onAccent = resolveAccentOnColor(palette.violet),
                selectedBg = palette.violet,
                selectedBorder = palette.violet,
                selectedText = resolveAccentOnColor(palette.violet),
                todayBorder = palette.violet.copy(alpha = 0.65f),
                todayText = palette.violet,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkPrimary,
                futureMutedText = palette.inkSecondary,
                allDoneBg = palette.emerald.copy(alpha = 0.14f),
                allDoneText = palette.inkPrimary,
                partialBg = palette.violet.copy(alpha = 0.12f),
                missedBg = Color.Transparent,
                plannedBg = palette.cardBg.copy(alpha = 0.65f),
                primaryDotColor = palette.emerald,
                secondaryDotColor = palette.violet,
                tertiaryDotColor = palette.inkMuted,
                cellCornerRadius = 12.dp,
                cellAspectSquare = false,
                cellHeight = 40.dp,
                useShortWeekdayLabels = true
            )
            UniversalExpandableCalendar(
                controller = luminaCalController,
                style = luminaCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logsByDate, luminaJournalsByDate),
                onDateSelected = { d -> onSelectDate(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { date ->
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, date)
                    val doneCount = dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        date.isAfter(today) && dSched.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        dSched.isNotEmpty() && doneCount == dSched.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        dSched.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = dSched.isNotEmpty(),
                        hasSecondaryDot = luminaJournalsByDate.containsKey(iso),
                        showCheckmarkOnAllDone = true
                    )
                }
            )
        }

        val selJournals = luminaJournalsByDate[selectedDateIso].orEmpty()
        if (selJournals.isNotEmpty()) {
            item(key = "lumina_cal_journals") {
                LuminaGlassCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                color = palette.violet,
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.cardSoft)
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
                                            color = palette.violet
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

        // Selected Date Tasks (flat pending list + single collapsed completed expansion, no nested expandables)
        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (manageTaskActions) palette.violetSoft else palette.cardSoft,
                                border = BorderStroke(1.dp, if (manageTaskActions) palette.violet else palette.cardBorder),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        manageTaskActions = !manageTaskActions
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (manageTaskActions) Icons.Outlined.Check else Icons.Outlined.Settings,
                                        contentDescription = if (manageTaskActions) "Done managing tasks" else "Manage tasks",
                                        tint = if (manageTaskActions) palette.violet else palette.inkSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violetSoft,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onAddHabitForDate()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet, modifier = Modifier.size(14.dp))
                                    Text("Add Habit", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.violet)
                                }
                            }
                        }
                    }

                    val selectedDayTasks = tasksByDate[selectedDateIso].orEmpty()
                    if (selectedDayHabits.isEmpty() && selectedDayTasks.isEmpty()) {
                        Text(
                            text = "No habits or tasks scheduled on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    } else {
                            val luminaPhase4 = LocalPhase4Actions.current
                            val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                            val remainingDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            val completedDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            val skippedDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingDayHabits.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.cardSoft.copy(alpha = 0.55f))
                                    ) {
                                        remainingDayHabits.forEachIndexed { idx, habit ->
                                            val hStreak = remember(habit, logsByHabit, today) {
                                                StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                                            }
                                            val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                            LuminaTodayHabitRow(
                                                habit = habit,
                                                log = selectedDayLogs[habit.id],
                                                isDone = false,
                                                dateIso = selectedDateIso,
                                                streakDays = hStreak,
                                                canComplete = canCompleteSel,
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onLongClick = {
                                                    haptics.buttonPress()
                                                    longPressedHabit = habit
                                                },
                                                onCheck = {
                                                    if (!canCompleteSel) return@LuminaTodayHabitRow
                                                    haptics.habitCheck(true)
                                                    onToggleHabit(habit, selectedDateIso)
                                                },
                                                trailingExtra = if (manageTaskActions) {
                                                    {
                                                        IconButton(
                                                            onClick = {
                                                                haptics.buttonPress()
                                                                onEditHabit(habit)
                                                            },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                haptics.buttonPress()
                                                                onDeleteHabit(habit.id)
                                                            },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                        }
                                                    }
                                                } else null
                                            )
                                            if (idx < remainingDayHabits.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.divider,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (completedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedDayHabits.size})",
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
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.55f))
                                        ) {
                                            completedDayHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, logsByHabit, today) {
                                                    StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                                                }
                                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                LuminaTodayHabitRow(
                                                    habit = habit,
                                                    log = selectedDayLogs[habit.id],
                                                    isDone = true,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaTodayHabitRow
                                                        haptics.habitCheck(false)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    },
                                                    trailingExtra = if (manageTaskActions) {
                                                        {
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onEditHabit(habit)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onDeleteHabit(habit.id)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    } else null
                                                )
                                                if (idx < completedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedDayTasks.isNotEmpty()) {
                                    Text(
                                        text = "Tasks (${selectedDayTasks.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.cardSoft.copy(alpha = 0.55f)),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        selectedDayTasks.forEachIndexed { idx, task ->
                                            val isSkipped = !task.isCompleted &&
                                                "${task.id}|${task.dateIso}" in (luminaPhase4?.skippedTaskKeys.orEmpty())
                                            `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                                enabled = canCompleteSel && luminaPhase4 != null,
                                                isCompleted = task.isCompleted,
                                                isSkipped = isSkipped,
                                                shape = RoundedCornerShape(14.dp),
                                                liteMode = resolved.liteMode,
                                                reduceMotion = ExecutingTheme.reduceMotion,
                                                onSwipeComplete = { luminaPhase4?.swipeCompleteTask?.invoke(task) },
                                                onSwipeSkip = { luminaPhase4?.swipeSkipTask?.invoke(task) },
                                                onSwipeUnskip = { luminaPhase4?.unskipTask?.invoke(task) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(palette.cardSoft.copy(alpha = 0.92f))
                                                        .clickable(enabled = canCompleteSel) {
                                                            haptics.habitCheck(!task.isCompleted)
                                                            onToggleTask(task)
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                                        ),
                                                        color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isSkipped && canCompleteSel && luminaPhase4 != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = palette.violetSoft,
                                                            modifier = Modifier.clickable {
                                                                haptics.buttonPress()
                                                                luminaPhase4.unskipTask(task)
                                                            }
                                                        ) {
                                                            Text(
                                                                text = "Restore",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = palette.violet,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                    if (canCompleteSel) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(CircleShape)
                                                                .background(if (task.isCompleted) palette.emerald else Color.Transparent)
                                                                .border(
                                                                    width = if (task.isCompleted) 0.dp else 1.8.dp,
                                                                    color = if (task.isCompleted) Color.Transparent else palette.inkMuted.copy(alpha = 0.5f),
                                                                    shape = CircleShape
                                                                )
                                                                .clickable {
                                                                    haptics.habitCheck(!task.isCompleted)
                                                                    onToggleTask(task)
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (task.isCompleted) {
                                                                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (idx < selectedDayTasks.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.divider,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (skippedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                skippedExpanded = !skippedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Skipped (${skippedDayHabits.size})",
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
                                    AnimatedVisibility(visible = skippedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.55f))
                                        ) {
                                            skippedDayHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, logsByHabit, today) {
                                                    StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                                                }
                                                LuminaTodayHabitRow(
                                                    habit = habit,
                                                    log = selectedDayLogs[habit.id],
                                                    isDone = false,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaTodayHabitRow
                                                        haptics.habitCheck(true)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    },
                                                    trailingExtra = if (manageTaskActions) {
                                                        {
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onEditHabit(habit)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onDeleteHabit(habit.id)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    } else null
                                                )
                                                if (idx < skippedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 12.dp)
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

        // 4-Stat Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = palette.orange,
                    value = "$currentStreak days",
                    label = "Current Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.EmojiEvents,
                    iconTint = Color(0xFFEAB308),
                    value = "$bestStreak days",
                    label = "Best Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.violet,
                    value = "$monthRate%",
                    label = "Completion Rate"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.CalendarToday,
                    iconTint = palette.indigo,
                    value = "$totalActiveDays days",
                    label = "Total Days Active"
                )
            }
        }

        // Consistency Champion Milestone Banner
        item {
            LuminaGlassCard(
                cornerRadius = 22.dp,
                borderColor = palette.violet.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(palette.violet, palette.indigo))),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$milestoneTarget",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "DAYS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Consistency Champion",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (milestoneUnlocked) {
                                "You've reached a $milestoneTarget+ day streak! Keep the momentum going."
                            } else {
                                "Reach a $milestoneTarget-day streak ($bestStreak/$milestoneTarget days so far)."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (milestoneUnlocked) palette.emeraldSoft else palette.violetSoft
                    ) {
                        Text(
                            text = if (milestoneUnlocked) "✓ Unlocked" else "$bestStreak/$milestoneTarget",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (milestoneUnlocked) palette.emerald else palette.violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
        }
    }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = formatFriendlyDateWithDay(targetDate),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick actions for this date",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    LuminaGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            haptics.buttonPress()
                            onSelectDate(targetDate.toString())
                            onAddHabitForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet)
                            Text("Create Task / Habit for this date", color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        LuminaGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                haptics.buttonPress()
                                onSelectDate(today.toString())
                                longPressedDate = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.inkSecondary)
                                Text("Jump to Today", color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text("Close", color = palette.violet)
                }
            }
        )
    }
}

@Composable
private fun LuminaInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: LuminaWidgetHostContext,
    onJumpToCalendar: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val insightsListState = rememberLazyListState()
    var weeklyScope by rememberSaveable { mutableStateOf(true) }

    val periodDays = if (weeklyScope) 7 else 30
    val periodStart = remember(today, periodDays) { today.minusDays(periodDays.toLong() - 1) }
    val prevStart = remember(periodStart, periodDays) { periodStart.minusDays(periodDays.toLong()) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val currentSummary = remember(allHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, periodStart, today, today)
    }
    val previousSummary = remember(allHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate: Int? = if (hasHistory) currentSummary.ratePercent else null
    val rateDelta: Int? = if (hasHistory && currentRate != null && previousSummary.ratePercent != null && previousSummary.scheduledCount >= 4) {
        currentRate - previousSummary.ratePercent
    } else null

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }
    val periodFocusMinutes = remember(focusSessions, periodStart, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, periodStart, today).totalMinutes
    }
    val energyScore: Int? = remember(
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        periodStart,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = allHabits,
            logs = allLogs,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val trendPoints = remember(allHabits, allLogs, weeklyScope, today) {
        if (weeklyScope) {
            (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val rate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, d, d, today).ratePercent ?: 0
                d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() } to rate
            }
        } else {
            (3 downTo 0).map { w ->
                val end = today.minusDays((w * 7).toLong())
                val start = end.minusDays(6)
                val rate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, start, end, today).ratePercent ?: 0
                "W${4 - w}" to rate
            }
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "General" } }.map { (cat, list) ->
            val rate = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent
            Triple(cat, list.first(), rate)
        }.sortedByDescending { it.third ?: -1 }.take(4)
    }

    val habitPerformances = remember(activeHabits, logsByHabit, periodStart, today) {
        activeHabits.mapNotNull { h ->
            val hLogs = logsByHabit[h.id].orEmpty()
            if (!ExecutionStatsCalculator.hasSufficientHistory(h, hLogs, today)) return@mapNotNull null
            val summary = ExecutionStatsCalculator.summarizeRange(listOf(h), hLogs, periodStart, today, today)
            val rate = summary.ratePercent ?: return@mapNotNull null
            if (summary.scheduledCount < 3) return@mapNotNull null
            h to rate
        }.sortedByDescending { it.second }
    }
    val mostConsistent = habitPerformances.firstOrNull()
    val needsAttention = habitPerformances.lastOrNull()?.takeIf { habitPerformances.size > 1 && it.second < 80 }

    LazyColumn(
        state = insightsListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Discover your patterns, track your progress, and fuel your growth.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        item(key = "lumina_insights_widgets") {
            LuminaWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = insightsListState,
                showHeaderWhenEmpty = false
            )
        }

        // Weekly | Monthly Segmented Bar + Calendar shortcut (matches 1165.png)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(true to "Weekly", false to "Monthly").forEach { (isWeekly, label) ->
                            val sel = weeklyScope == isWeekly
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) palette.violet else Color.Transparent)
                                    .clickable {
                                        haptics.segmentSwitch()
                                        weeklyScope = isWeekly
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
                LuminaCircleIconBtn(Icons.Outlined.CalendarToday, onClick = onJumpToCalendar)
            }
        }

        // Top Bento Stats (Ring + 2x2 Grid)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(
                    modifier = Modifier.weight(0.92f).height(166.dp),
                    cornerRadius = 22.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val hasPeriodData = currentRate != null
                        LuminaProgressRing(
                            progress = if (hasPeriodData) (currentRate ?: 0) / 100f else 0f,
                            percentText = if (hasPeriodData) "${currentRate}%" else "—",
                            subtitleText = when {
                                !hasPeriodData -> "No tasks yet"
                                !hasHistory -> "${currentSummary.completedCount}/${currentSummary.scheduledCount} done"
                                else -> "Completion"
                            },
                            deltaText = if (hasHistory && hasPeriodData && rateDelta != null) {
                                when {
                                    rateDelta > 0 -> "↑ +$rateDelta%"
                                    rateDelta < 0 -> "↓ $rateDelta%"
                                    else -> "0%"
                                }
                            } else null,
                            ringSize = 124.dp,
                            strokeWidth = 11.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.28f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.LocalFireDepartment,
                            tint = palette.orange,
                            bg = palette.peachSoft,
                            value = "$bestStreak days",
                            label = "Current Streak"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.EmojiEvents,
                            tint = palette.sky,
                            bg = Color(0xFFE0F2FE),
                            value = "$bestAllTimeStreak days",
                            label = "Best Streak"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Check,
                            tint = palette.violet,
                            bg = palette.violetSoft,
                            value = "${currentSummary.completedCount}",
                            label = "Total Completed"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Spa,
                            tint = palette.emerald,
                            bg = palette.emeraldSoft,
                            value = energyScore?.let { "$it/100" } ?: "—",
                            label = "Energy Score"
                        )
                    }
                }
            }
        }

        // Completion Trend Line Chart (matches 1165.png)
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Completion Trend",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (weeklyScope) "This Week" else "Last 4 Weeks",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        val trendPillBg = when {
                            rateDelta == null -> palette.cardSoft
                            rateDelta > 0 -> palette.emeraldSoft
                            rateDelta < 0 -> palette.peachSoft
                            else -> palette.cardSoft
                        }
                        val trendPillText = when {
                            rateDelta == null -> "Collecting data"
                            rateDelta > 0 -> "↑ +$rateDelta% vs. prev"
                            rateDelta < 0 -> "↓ $rateDelta% vs. prev"
                            else -> "0% vs. prev"
                        }
                        val trendPillColor = when {
                            rateDelta == null -> palette.inkSecondary
                            rateDelta > 0 -> palette.emerald
                            rateDelta < 0 -> palette.orange
                            else -> palette.inkSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = trendPillBg
                        ) {
                            Text(
                                text = trendPillText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = trendPillColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LuminaCompletionTrendChart(
                        points = trendPoints,
                        modifier = Modifier.fillMaxWidth().height(148.dp)
                    )
                }
            }
        }

        // Concise Habit Breakdown
        if (activeHabits.isNotEmpty()) {
            item(key = "lumina_habit_breakdown") {
                LuminaGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Habit Breakdown",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        activeHabits.take(6).forEach { habit ->
                            val hLogs = logsByHabit[habit.id].orEmpty()
                            val hasEnough = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
                            val hRate = if (hasEnough) {
                                ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, periodStart, today, today).ratePercent
                            } else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHabitDetail(habit.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.violetSoft)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(((hRate ?: 0) / 100f).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.violet)
                                    )
                                }
                                Text(
                                    text = hRate?.let { "$it%" } ?: "—",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (hRate != null) palette.violet else palette.inkMuted,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Secondary Insights collapsed under More Insights
        item(key = "lumina_more_insights_toggle") {
            LuminaGlassCard(
                cornerRadius = 18.dp,
                onClick = {
                    haptics.buttonPress()
                    moreInsightsExpanded = !moreInsightsExpanded
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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
                        tint = palette.violet,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            // Habit Categories + Consistency Heatmap Row (equal height)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Habit Categories",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Completion Rate",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            if (categoryRates.isEmpty()) {
                                Text("Add habits to see category rates.", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            } else {
                                categoryRates.forEach { (cat, sampleHabit, rate) ->
                                    val catIconRes = fluentHabitIconRes(sampleHabit.iconKey, sampleHabit.category, sampleHabit.name)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = catIconRes),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = cat.take(10),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.width(56.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.violetSoft)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(((rate ?: 0) / 100f).coerceIn(0f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(palette.violet)
                                            )
                                        }
                                        Text(
                                            text = rate?.let { "$it%" } ?: "—",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Consistency",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Your habit activity by day",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            LuminaConsistencyHeatmap(
                                activeHabits = allHabits,
                                allLogs = allLogs,
                                today = today
                            )
                        }
                    }
                }
            }

            // Smart Insights Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Smart Insights",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.emeraldSoft,
                            borderColor = palette.emerald.copy(alpha = 0.25f),
                            onClick = { mostConsistent?.first?.let { onOpenHabitDetail(it.id) } }
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Most consistent", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = mostConsistent?.first?.name ?: "Collecting data",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.emerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mostConsistent?.let { "${it.second}% completion rate" }
                                        ?: "Complete ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE}+ active days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.violetSoft.copy(alpha = 0.7f),
                            borderColor = palette.violet.copy(alpha = 0.22f)
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Focus momentum", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = "$periodFocusMinutes minutes",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.violet,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${focusSessions.size} total deep sessions logged",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.width(176.dp).fillMaxHeight(),
                            cornerRadius = 18.dp,
                            tint = palette.peachSoft,
                            borderColor = palette.orange.copy(alpha = 0.25f),
                            onClick = { needsAttention?.first?.let { onOpenHabitDetail(it.id) } }
                        ) {
                            Column(modifier = Modifier.fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Needs attention", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = needsAttention?.first?.name ?: "All steady!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.orange,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = needsAttention?.let { "At ${it.second}% — try an easier target" }
                                        ?: if (mostConsistent == null) "More history needed" else "No lagging habits right now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Insights Summary Card with Mountain Summit Flag Art
            item {
                LuminaGlassCard(cornerRadius = 22.dp) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LuminaMiniMountainFlagArt(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .width(120.dp)
                                .height(74.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Insights Summary",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = if ((currentRate ?: 0) >= 70) "You're building strong, consistent habits!" else "Small daily steps build lasting momentum.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.violet
                            )
                            val deltaStr = rateDelta?.let { if (it >= 0) "+$it%" else "$it%" } ?: "—"
                            Text(
                                text = "Completion rate is ${currentRate?.let { "$it%" } ?: "—"} ($deltaStr vs previous period) with $periodFocusMinutes focus minutes.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LuminaFocusTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    focusSessions: List<FocusSessionEntity>,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    var selectedPresetMin by rememberSaveable { mutableIntStateOf(settings.defaultPomodoroWorkMin.coerceIn(5, 120)) }
    var linkedHabitId by rememberSaveable(settings.activeFocusLinkedHabitId) {
        mutableStateOf(settings.activeFocusLinkedHabitId.takeIf { it > 0L })
    }
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var autoFinishSentForEpoch by remember(settings.activeFocusStartEpochMs) { mutableStateOf(false) }

    LaunchedEffect(settings.activeFocusRunning, settings.activeFocusStartEpochMs) {
        while (settings.activeFocusRunning) {
            tickMs = System.currentTimeMillis()
            val elapsed = FocusTimerEngine.computeElapsedMillis(
                isRunning = true,
                startEpochMs = settings.activeFocusStartEpochMs,
                accumulatedMs = settings.activeFocusAccumulatedMs,
                nowEpochMs = tickMs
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
        nowEpochMs = tickMs
    )
    val remainingSec = FocusTimerEngine.computeRemainingSeconds(
        mode = FocusModeType.POMODORO,
        plannedSeconds = plannedSeconds,
        elapsedMillis = elapsedMs
    )
    val progress = ((plannedSeconds - remainingSec).toFloat() / plannedSeconds.toFloat()).coerceIn(0f, 1f)
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val todayFocusMin = remember(focusSessions, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, today, today).totalMinutes
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Block distractions and build deep daily momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Preset Pills
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    val sel = selectedPresetMin == mins && !isRunning && settings.activeFocusAccumulatedMs == 0L
                    Surface(
                        modifier = Modifier.weight(1f).clickable(enabled = !isRunning && settings.activeFocusAccumulatedMs == 0L) {
                            haptics.segmentSwitch()
                            selectedPresetMin = mins
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) palette.violet else palette.cardBg,
                        border = BorderStroke(1.dp, if (sel) palette.violet else palette.cardBorder)
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) Color.White else palette.inkPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Central Focus Ring
        item {
            LuminaGlassCard(cornerRadius = 26.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LuminaProgressRing(
                        progress = if (isRunning || settings.activeFocusAccumulatedMs > 0L) progress else 0f,
                        percentText = FocusTimerEngine.formatMmSs(remainingSec),
                        subtitleText = if (isRunning) "Focusing now" else if (settings.activeFocusAccumulatedMs > 0L) "Paused" else "Ready",
                        ringSize = 186.dp,
                        strokeWidth = 14.dp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(palette.violet, palette.indigo)))
                                .clickable {
                                    haptics.buttonPress()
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
                                }
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isRunning) "Pause" else if (settings.activeFocusAccumulatedMs > 0L) "Resume" else "Start Focus",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        if (isRunning || settings.activeFocusAccumulatedMs > 0L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.emeraldSoft,
                                border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable {
                                    haptics.saveSuccess()
                                    onFinishFocus(true, true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(18.dp))
                                    Text("Finish", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.emerald)
                                }
                            }

                            LuminaCircleIconBtn(Icons.Outlined.Refresh) {
                                haptics.buttonPress()
                                onCancelFocus()
                            }
                        }
                    }
                }
            }
        }

        // Optional Habit Link
        if (activeHabits.isNotEmpty()) {
            item {
                LuminaGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Link to a Habit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeHabits.take(6).forEach { h ->
                                val sel = linkedHabitId == h.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violet else palette.cardSoft,
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        linkedHabitId = if (sel) null else h.id
                                    }
                                ) {
                                    Text(
                                        text = h.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) Color.White else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(palette.violetSoft), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.violet, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text("Focused Today", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${focusSessions.size} lifetime sessions", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Text(
                        text = "$todayFocusMin min",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.violet
                    )
                }
            }
        }
    }
}

@Composable
private fun LuminaProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current

    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath) }
        } else null
    }

    val luminaPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(settings)
        if (updated.notificationsEnabled) {
            onEnsureRemindersEnabled()
        } else {
            onUpdateSettings { s -> s.copy(notificationsEnabled = false) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val luminaPhase4 = LocalPhase4Actions.current
            val luminaMaxAura = luminaPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LuminaGlassCard(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MaxAuraAvatarFrame(
                            enabled = luminaMaxAura,
                            size = 64.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(palette.violetSoft)
                                    .border(2.dp, palette.violet.copy(alpha = 0.45f), CircleShape)
                                    .clickable { luminaPhotoController.openActionMenu() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap!!.asImageBitmap(),
                                        contentDescription = "Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.violet, modifier = Modifier.size(38.dp))
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = settings.userName.ifBlank { "Tap to set your name" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.inkPrimary
                            )
                        }

                        LuminaCircleIconBtn(Icons.Outlined.Edit) { showNameDialog = true }
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = luminaPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = luminaPhase4?.featuredBadgeRank,
                    maxAuraActive = luminaMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // Appearance
        item(key = "lumina_settings_appearance") {
            Text(
                text = "APPEARANCE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = palette.violet
                            )
                            Text("Dark Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = {
                                haptics.segmentSwitch()
                                onUpdateSettings { s -> s.withUnifiedDarkMode(it) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.Palette, "Appearance Studio", "Customize theme & visual style", onOpenAppearanceStudio)
                    if (palette.isDark) {
                        HorizontalDivider(color = palette.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "AMOLED Glow",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LuminaGlowStyle.entries.forEach { glowOption ->
                                    val selected = settings.luminaGlowStyle == glowOption
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) palette.violetSoft else palette.cardSoft)
                                            .border(
                                                width = if (selected) 1.4.dp else 1.dp,
                                                color = if (selected) palette.violet else palette.cardBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                onUpdateSettings { it.copy(luminaGlowStyle = glowOption) }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = glowOption.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) palette.inkPrimary else palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Lite Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Simplify surfaces for speed", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.liteMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(liteMode = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                }
            }
        }

        // Notifications
        item(key = "lumina_settings_notifications") {
            Text(
                text = "NOTIFICATIONS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.violet)
                            Text("Habit Reminders", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.segmentSwitch()
                                if (enabled) {
                                    if (notifController.hasSystemPermission) {
                                        onEnsureRemindersEnabled()
                                    } else {
                                        notifController.requestEnable()
                                    }
                                } else {
                                    onUpdateSettings { s -> s.copy(notificationsEnabled = false) }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.NotificationsActive, "Reminder Schedule", "Daily briefing, quiet hours & alerts", onOpenNotifications)
                }
            }
        }

        // Focus & Behavior
        item(key = "lumina_settings_behavior") {
            Text(
                text = "FOCUS & BEHAVIOR",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.violet)
                            Text("Sound Effects", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = palette.violet)
                            Text("Haptic Feedback", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { s ->
                                    s.copy(
                                        hapticsEnabled = enabled,
                                        hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                    )
                                }
                                if (enabled) {
                                    haptics.updateConfig(true, HapticIntensity.STANDARD)
                                    haptics.buttonPress()
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.violet), checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.AutoAwesome, "Habit Templates", "Browse starter templates", onOpenTemplates)
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.TrackChanges, "Goals & Milestones", "Track long-term goals", onOpenGoals)
                    HorizontalDivider(color = palette.divider)
                    LuminaNavListRow(Icons.Outlined.Book, "Journal & Reflections", "Write daily reflections", onOpenJournal)
                }
            }
        }

        // Data, Backup & About
        item(key = "lumina_settings_data_about") {
            Text(
                text = "DATA, BACKUP & ABOUT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    LuminaNavListRow(Icons.Outlined.Backup, "Backup & Restore", "", onOpenBackup)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Settings, "All Settings & About", "", onOpenSettings)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", "", onOpenRanksAndRewards)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.AutoAwesome, "Executing Premium", "Free", onOpenPremiumPlans)
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = palette.cardBg,
            title = { Text("Your Display Name", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings { it.copy(userName = draftName.trim()) }
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun LuminaCircleIconBtn(icon: ImageVector, onClick: () -> Unit) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(palette.cardSoft)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable {
                haptics.buttonPress()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LuminaSegmentedProgressDots(
    fraction: Float,
    accentColor: Color,
    segments: Int
) {
    val palette = LocalLuminaColors.current
    val filled = (fraction.coerceIn(0f, 1f) * segments).toInt()
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(segments) { idx ->
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (idx < filled) accentColor else palette.violetSoft)
            )
        }
    }
}

@Composable
private fun LuminaCalendarStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier, cornerRadius = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp),
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun LuminaInsightsMiniStat(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier.height(79.dp), cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LuminaMiniSparkline(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()
        val coords = points.mapIndexed { idx, p ->
            val x = pad + (w - pad * 2) * (idx.toFloat() / (points.size - 1).toFloat())
            val y = h - pad - (h - pad * 2) * p.coerceIn(0f, 1f)
            Offset(x, y)
        }
        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val midX = (prev.x + cur.x) / 2f
                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = coords.last())
        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = coords.last())
    }
}

@Composable
private fun LuminaCompletionTrendChart(
    points: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 6.dp, start = 12.dp, end = 12.dp)) {
                if (points.size < 2) return@Canvas
                val w = size.width
                val h = size.height

                // Horizontal faint guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = palette.divider,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, (_, pct) ->
                    val x = w * (idx.toFloat() / (points.size - 1).toFloat())
                    val y = h - h * (pct.coerceIn(0, 100) / 100f)
                    Offset(x, y)
                }
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val cur = coords[i]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }
                val area = Path().apply {
                    addPath(path)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.25f), Color.Transparent))
                )
                drawPath(
                    path = path,
                    color = palette.violet,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                coords.forEach { c ->
                    drawCircle(color = palette.violet, radius = 4.dp.toPx(), center = c)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = c)
                }
            }

            // Percentage labels across top
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val maxPct = points.maxOfOrNull { it.second } ?: 0
                points.forEach { (_, pct) ->
                    val isPeak = pct == maxPct && maxPct > 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPeak) palette.violet else Color.Transparent
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = if (isPeak) Color.White else palette.inkSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, (label, _) ->
                val isLast = idx == points.lastIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLast) palette.violet else Color.Transparent
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.5.sp
                        ),
                        color = if (isLast) Color.White else palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LuminaConsistencyHeatmap(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    today: LocalDate
) {
    val palette = LocalLuminaColors.current
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val offset = (4 - row) * 7 + (6 - col)
                    val date = today.minusDays(offset.toLong())
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(activeHabits, dLogs, date)
                    val rate = if (dSched.isEmpty()) 0f
                    else dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }.toFloat() / dSched.size.toFloat()

                    val cellColor = when {
                        rate >= 0.8f -> palette.violet
                        rate >= 0.5f -> palette.violet.copy(alpha = 0.55f)
                        rate > 0f -> palette.violet.copy(alpha = 0.26f)
                        else -> palette.violetSoft
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Low", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(palette.violetSoft, palette.violet.copy(alpha = 0.28f), palette.violet.copy(alpha = 0.58f), palette.violet).forEach { c ->
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
                }
            }
            Text("High", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
        }
    }
}

@Composable
private fun LuminaNavListRow(
    icon: ImageVector,
    title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(palette.violetSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}
