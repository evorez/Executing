package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import `in`.evorez.executing.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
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
import java.time.LocalDate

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
    onOpenPremiumPlans: () -> Unit = {},
    focusCallbacks: FocusControllerCallbacks? = null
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

    val showBottomNav = !showCreateHabit && (currentTab != LuminaTab.FOCUS || settings.focusShowInNavbar)
    LaunchedEffect(settings.focusShowInNavbar, currentTab) {
        if (!settings.focusShowInNavbar && currentTab == LuminaTab.FOCUS) {
            // Keep Focus reachable via action buttons; when user toggles navbar off while on Today/etc., bar hides Focus cleanly
        }
    }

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
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar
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

                                LuminaTab.FOCUS -> CompositionLocalProvider(
                                    LocalExecutingBottomClearance provides bottomClearance
                                ) {
                                    FocusScreen(
                                        settings = settings,
                                        habits = activeHabits,
                                        tasks = allTasks,
                                        goals = goals,
                                        sessions = focusSessions,
                                        onBack = { currentTab = LuminaTab.TODAY },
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

internal data class LuminaWidgetHostContext(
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
internal fun LuminaWidgetSlot(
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
