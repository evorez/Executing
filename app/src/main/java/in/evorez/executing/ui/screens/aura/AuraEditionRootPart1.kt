package `in`.evorez.executing.ui.screens.aura

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Month

internal enum class AuraInsightsRange(val label: String, val days: Long) {
    D7("7D", 7L),
    D14("14D", 14L),
    D30("30D", 30L),
    W12("12W", 84L),
    W52("52W", 364L)
}

internal enum class AuraPlannerMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

@Composable
fun AuraEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    focusSessions: List<FocusSessionEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onOpenNumericLog: (HabitEntity, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSavePlannerBlock: (PlannerBlockEntity) -> Unit,
    onDeletePlannerBlock: (Long) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenAppearanceStudio: () -> Unit,
    onOpenTemplates: () -> Unit = {},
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
    val haptics = LocalExecutingHaptics.current
    val palette = remember(resolved.isDark, resolved.editionAccentId, resolved.accentIntensity) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.AURA,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        buildAuraPalette(resolved.isDark, accentOverride = accentOverride)
    }

    var currentTab by rememberSaveable { mutableStateOf(AuraTab.TODAY) }
    var showFocusTab by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) { LocalDate.parse(selectedDateIso) }

    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var editorDefaultTopThree by remember { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    var showPlannerCreator by remember { mutableStateOf(false) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }
    val auraPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val widgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.AURA)
    }
    val rawBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, allBlocks, focusSessions, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            allBlocks = allBlocks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val sharedBoardMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawBoardData)
    val boardData = remember(rawBoardData, sharedBoardMetrics) {
        rawBoardData.copy(precomputedMetrics = sharedBoardMetrics)
    }

    val logHydration: () -> Unit = {
        val todayIso = LocalDate.now().toString()
        val water = trackers.firstOrNull {
            it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
        } ?: trackers.firstOrNull()
        if (water != null) {
            val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
            val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
            onLogTrackerValue(water.id, todayIso, cur + delta)
            haptics.habitCheck(true)
        }
    }

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && (searchOpen || widgetEditMode || currentTab != AuraTab.TODAY)) {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            widgetEditMode -> widgetEditMode = false
            else -> currentTab = AuraTab.TODAY
        }
    }

    val userInitials = remember(settings.userName) {
        settings.userName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "E" }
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
    val updateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit = { next ->
        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
    }
    val widgetCtx = AuraWidgetHostContext(
        layout = widgetLayout,
        data = boardData,
        editMode = widgetEditMode,
        onEnterEditMode = {
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                widgetEditMode = true
            }
        },
        onExitEditMode = { widgetEditMode = false },
        onOpenGalleryForPlacement = openGalleryForSlot,
        onReplaceWidget = openReplaceForWidget,
        onUpdateLayout = updateWidgetLayout,
        onToggleHabitToday = { h ->
            val today = LocalDate.now()
            haptics.habitCheck(true)
            onToggleHabitOnDate(h, today)
        },
        onToggleTask = { t ->
            haptics.habitCheck(!t.isCompleted)
            onToggleTask(t)
        },
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = onOpenFocus,
        onOpenHabits = { currentTab = AuraTab.HABITS },
        onOpenInsights = { currentTab = AuraTab.INSIGHTS },
        onOpenGoals = onOpenGoals,
        onLogHydration = logHydration,
        onToggleDiscipline = {
            haptics.buttonPress()
            onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
        }
    )

    CompositionLocalProvider(LocalAuraColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = !searchOpen,
            litePillBackgroundColor = palette.cardBg,
            litePillBorderColor = palette.cardBorder,
            glassTintColor = Color.Transparent,
            resetKey = currentTab to showFocusTab,
            floatingActionContent = if (!searchOpen && !showFocusTab && (currentTab == AuraTab.HABITS || currentTab == AuraTab.PLANNER)) {
                {
                    AuraGradientFab(
                        onClick = {
                            haptics.buttonPress()
                            if (currentTab == AuraTab.HABITS) {
                                editingHabit = null
                                editorDefaultTopThree = false
                                showHabitEditor = true
                            } else {
                                showPlannerCreator = true
                            }
                        }
                    )
                }
            } else null,
            navBarContent = { onInteractionChanged ->
                AuraBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        haptics.segmentSwitch()
                        showFocusTab = false
                        currentTab = tab
                    },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar,
                    isFocusSelected = showFocusTab,
                    onSelectFocus = {
                        haptics.segmentSwitch()
                        showFocusTab = true
                    }
                )
            }
        ) { bottomClearance ->
            AuraWaveBackdrop {
                if (showFocusTab && !searchOpen) {
                    CompositionLocalProvider(LocalExecutingBottomClearance provides bottomClearance) {
                        FocusScreen(
                            settings = settings,
                            habits = activeHabits,
                            tasks = allTasks,
                            goals = goals,
                            sessions = focusSessions,
                            onBack = { showFocusTab = false },
                            onStartOrResume = { m, p, sec, hId, tId, gId, lbl ->
                                focusCallbacks?.onStartOrResume?.invoke(m, p, sec, hId, tId, gId, lbl) ?: onOpenFocus()
                            },
                            onPause = { focusCallbacks?.onPause?.invoke() },
                            onFinish = { c, u -> focusCallbacks?.onFinish?.invoke(c, u, false) },
                            onCancel = { focusCallbacks?.onCancel?.invoke() },
                            onUpdateSettings = onUpdateSettings,
                            showBackButton = false,
                            focusCallbacks = focusCallbacks
                        )
                    }
                } else {
                Column(modifier = Modifier.fillMaxSize().executingTopSafePadding()) {
                    AuraTopBrandBar(
                        showAvatar = currentTab == AuraTab.TODAY,
                        userInitials = userInitials,
                        avatarBitmap = avatarBitmap,
                        onToggleTheme = {
                            onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                        },
                        onSearchClick = {
                            haptics.buttonPress()
                            searchOpen = !searchOpen
                        },
                        onAvatarOrProfileClick = onOpenSettings,
                        onProfilePhotoClick = { auraPhotoController.openActionMenu() },
                        onOpenSettings = onOpenSettings,
                        onOpenAppearanceStudio = onOpenAppearanceStudio,
                        onOpenTemplates = onOpenTemplates,
                        onOpenFocus = onOpenFocus,
                        onOpenGoals = onOpenGoals,
                        onOpenRoutines = onOpenRoutines,
                        onOpenBackup = onOpenBackup,
                        showRankBadge = currentTab == AuraTab.TODAY && !searchOpen,
                        rankingState = rankingState,
                        rewardsSnapshot = rewardsSnapshot,
                        onOpenRanksAndRewards = onOpenRanksAndRewards,
                        onOpenPremiumPlans = onOpenPremiumPlans
                    )

                    if (searchOpen) {
                        val searchTodayIso = remember { LocalDate.now().toString() }
                        val searchTodayLogs = remember(allLogs, searchTodayIso) {
                            allLogs.filter { it.dateIso == searchTodayIso }.associateBy { it.habitId }
                        }
                        AuraSearchPanel(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            activeHabits = activeHabits,
                            todayLogsMap = searchTodayLogs,
                            todayIso = searchTodayIso,
                            onClose = {
                                searchOpen = false
                                searchQuery = ""
                            },
                            onSelectHabit = { habit ->
                                searchOpen = false
                                searchQuery = ""
                                onOpenHabitDetail(habit.id)
                            }
                        )
                    } else {
                        when (currentTab) {
                            AuraTab.TODAY -> AuraHomeTab(
                                settings = settings,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onQuickAdd = {
                                    editingHabit = null
                                    editorDefaultTopThree = false
                                    showHabitEditor = true
                                }
                            )

                            AuraTab.HABITS -> AuraHabitsTab(
                                selectedDate = selectedDate,
                                onSelectDate = { selectedDateIso = it.toString() },
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                trackers = trackers,
                                trackerLogs = trackerLogs,
                                journalEntries = journalEntries,
                                appLockEnabled = settings.appLockEnabled,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onToggleHabitOnDate = { h, d ->
                                    haptics.habitCheck(true)
                                    onToggleHabitOnDate(h, d)
                                },
                                onToggleTask = onToggleTask,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = { longPressedHabit = it },
                                onQuickAddForDate = { d ->
                                    selectedDateIso = d.toString()
                                    editingHabit = null
                                    editorDefaultTopThree = false
                                    showHabitEditor = true
                                },
                                onOpenJournal = onOpenJournal
                            )

                            AuraTab.PLANNER -> AuraPlannerTab(
                                selectedDate = selectedDate,
                                onSelectDate = { selectedDateIso = it.toString() },
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                allBlocks = allBlocks,
                                trackers = trackers,
                                trackerLogs = trackerLogs,
                                journalEntries = journalEntries,
                                appLockEnabled = settings.appLockEnabled,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onToggleHabitOnDate = { h, d ->
                                    haptics.habitCheck(true)
                                    onToggleHabitOnDate(h, d)
                                },
                                onToggleTask = onToggleTask,
                                onToggleBlockCompleted = { block ->
                                    haptics.habitCheck(!block.isCompleted)
                                    onSavePlannerBlock(block.copy(isCompleted = !block.isCompleted))
                                },
                                onDeleteBlock = { onDeletePlannerBlock(it.id) },
                                onOpenFocus = onOpenFocus,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onOpenCreateBlock = { showPlannerCreator = true },
                                onOpenJournal = onOpenJournal
                            )

                            AuraTab.INSIGHTS -> AuraInsightsTab(
                                settings = settings,
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                journalEntries = journalEntries,
                                trackerLogs = trackerLogs,
                                focusSessions = focusSessions,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onShowScoreInfo = { showScoreInfoDialog = true },
                                onOpenHabitDetail = onOpenHabitDetail
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showHabitEditor) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            defaultDateIso = selectedDateIso,
            defaultScheduleType = ScheduleType.ONCE,
            defaultTopThree = editorDefaultTopThree,
            trackers = trackers,
            habitLogs = allLogs,
            trackerLogs = trackerLogs,
            waterCupSizeMl = settings.waterCupSizeMl,
            onDismiss = {
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveHabit(saved)
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            }
        )
    }

    if (showPlannerCreator) {
        AuraPlannerBlockSheet(
            date = selectedDate,
            onDismiss = { showPlannerCreator = false },
            onSave = { block ->
                onSavePlannerBlock(block)
            }
        )
    }

    longPressedHabit?.let { habit ->
        TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { longPressedHabit = null },
            onEdit = {
                longPressedHabit = null
                editingHabit = habit
                editorDefaultTopThree = habit.isTopThree
                showHabitEditor = true
            },
            onDetails = {
                longPressedHabit = null
                onOpenHabitDetail(habit.id)
            },
            onDelete = {
                longPressedHabit = null
                habitPendingDelete = habit
            }
        )
    }

    habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            containerColor = palette.cardBg,
            title = { Text("Delete \"${habit.name}\"?", color = palette.inkPrimary) },
            text = {
                Text(stringResource(R.string.ui_this_removes_the_habit_and_its_logged_history),
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(habit)
                    habitPendingDelete = null
                }) {
                    Text(stringResource(R.string.a11y_delete), color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
                }
            }
        )
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.a11y_execution_score), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.ui_your_execution_score_0_100_combines_habit_completion_rate),
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfoDialog = false }) {
                    Text(stringResource(R.string.ui_got_it), color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.AURA,
            currentLayout = widgetLayout,
            data = boardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(widgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
                showWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(widgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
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

internal data class AuraWidgetHostContext(
    val layout: List<UniversalWidgetInstance>,
    val data: UniversalWidgetBoardData,
    val editMode: Boolean,
    val onEnterEditMode: () -> Unit,
    val onExitEditMode: () -> Unit,
    val onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    val onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    val onUpdateLayout: (List<UniversalWidgetInstance>) -> Unit,
    val onToggleHabitToday: (HabitEntity) -> Unit,
    val onToggleTask: (TaskEntity) -> Unit,
    val onOpenHabitDetail: (Long) -> Unit,
    val onOpenFocus: () -> Unit,
    val onOpenHabits: () -> Unit,
    val onOpenInsights: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onLogHydration: () -> Unit,
    val onToggleDiscipline: () -> Unit
)

@Composable
internal fun AuraWidgetSlot(
    ctx: AuraWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.AURA,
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
        onToggleTask = ctx.onToggleTask,
        onOpenHabitDetail = ctx.onOpenHabitDetail,
        onOpenFocus = ctx.onOpenFocus,
        onOpenHabits = ctx.onOpenHabits,
        onOpenInsights = ctx.onOpenInsights,
        onOpenGoals = ctx.onOpenGoals,
        onLogHydration = ctx.onLogHydration,
        onToggleDiscipline = ctx.onToggleDiscipline
    )
}

@Composable
internal fun AuraSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeHabits: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>,
    todayIso: String,
    onClose: () -> Unit,
    onSelectHabit: (HabitEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val today = remember(todayIso) { runCatching { LocalDate.parse(todayIso) }.getOrDefault(LocalDate.now()) }
    val filtered = remember(query, activeHabits) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) activeHabits
        else activeHabits.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.ui_search_habits_priorities), color = palette.inkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_close_search), tint = palette.inkSecondary)
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            items(filtered, key = { it.id }) { habit ->
                val dayState = HabitScheduleEngine.resolveDayState(habit, today, todayLogsMap[habit.id], today)
                val isDone = dayState == HabitDayState.COMPLETED
                val isSkipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = phase4Actions != null,
                    isCompleted = isDone,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(22.dp),
                    liteMode = appSettings.liteMode,
                    reduceMotion = reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, todayIso) },
                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, todayIso) },
                    onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, todayIso) }
                ) {
                    AuraCard(onClick = { onSelectHabit(habit) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val customAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                                    colorKey = habit.colorKey,
                                    customColorHex = habit.customColorHex,
                                    isDark = palette.isDark
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(customAccent?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: palette.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (habit.emoji.isNotBlank()) {
                                        Text(text = habit.emoji, fontSize = 18.sp)
                                    } else {
                                        Icon(
                                            imageVector = auraIconForHabit(habit),
                                            contentDescription = null,
                                            tint = customAccent ?: palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = when {
                                            isSkipped -> "${habit.name} · Skipped"
                                            isDone -> "${habit.name} · Done"
                                            else -> habit.name
                                        },
                                        color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                    Text(habit.category.ifBlank { "General" }, color = palette.inkSecondary, fontSize = 12.sp)
                                }
                            }
                            if (isSkipped && phase4Actions != null) {
                                TextButton(onClick = { phase4Actions.unskipHabit(habit, todayIso) }) {
                                    Text(stringResource(R.string.ui_restore), color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            } else {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SCREEN 1 — TODAY (Aura Glass + Universal All-Widget Board)
// =========================================================================
@Composable
