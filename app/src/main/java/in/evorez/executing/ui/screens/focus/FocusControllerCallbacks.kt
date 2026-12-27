package `in`.evorez.executing.ui.screens.focus

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusAnalyticsEngine
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.FocusPremiumPolicy
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCompletionSummary
import `in`.evorez.executing.domain.model.FocusHeatmapCell
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTipCard
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTourSheet
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

@androidx.compose.runtime.Immutable
data class FocusControllerCallbacks(
    val plannerBlocks: List<PlannerBlockEntity> = emptyList(),
    val onStartOrResume: (FocusModeType, FocusSessionPhase, Int, Long?, Long?, Long?, String) -> Unit,
    val onPause: () -> Unit,
    val onFinish: (completed: Boolean, updateLinkedHabit: Boolean, completeLinkedTask: Boolean) -> Unit,
    val onCancel: () -> Unit,
    val onExtendFocus: (Int) -> Unit,
    val onSkipBreak: () -> Unit,
    val onSelectProfile: (FocusProfile) -> Unit,
    val onSetDefaultProfile: (String) -> Unit = {},
    val onSaveProfile: (FocusProfile) -> Unit,
    val onDeleteProfile: (String) -> Unit,
    val onSaveSchedule: (FocusScheduleRule) -> Unit,
    val onDeleteSchedule: (String) -> Unit,
    val onSkipScheduleToday: (String) -> Unit = {},
    val onSetAmbientSound: (FocusAmbientSound, Float) -> Unit,
    val onShowToast: (String) -> Unit = {}
)

internal enum class FocusSectionTab(val label: String) {
    TIMER("Focus"),
    ANALYTICS("Insights"),
    PROFILES("Profiles"),
    SCHEDULES("Schedule")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
