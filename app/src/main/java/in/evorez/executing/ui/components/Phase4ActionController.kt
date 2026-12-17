package `in`.evorez.executing.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.SmartNextRecommendation

@Immutable
data class Phase4Actions(
    val openQuickLogForHabit: (HabitEntity, String) -> Unit = { _, _ -> },
    val openQuickLogForTracker: (PersonalTrackerEntity, String) -> Unit = { _, _ -> },
    val incrementHabitQuickly: (HabitEntity, String, Double) -> Unit = { _, _, _ -> },
    val incrementTrackerQuickly: (Long, String, Double) -> Unit = { _, _, _ -> },
    val launchFocusForHabit: (HabitEntity, Double) -> Unit = { _, _ -> },
    val openDayClosing: () -> Unit = {},
    val dismissSmartNextAction: (String) -> Unit = {},
    val executeSmartNextAction: (SmartNextRecommendation) -> Unit = {},
    val openSmartNextDetails: (SmartNextRecommendation) -> Unit = {},
    val linkHabitToTracker: (Long, Long, LinkResolutionStrategy, String) -> Unit = { _, _, _, _ -> },
    val unlinkHabitFromTracker: (Long) -> Unit = {},
    val openStreakDetails: () -> Unit = {},
    val openSmartPaste: (String?) -> Unit = {},
    val featuredBadgeRank: DisciplineRank? = null,
    val highestEarnedRank: DisciplineRank = DisciplineRank.UNRANKED,
    val isMaxAuraActive: Boolean = false
)

val LocalPhase4Actions = staticCompositionLocalOf<Phase4Actions?> { null }
