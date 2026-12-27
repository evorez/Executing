package `in`.evorez.executing.platform.refresh

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind

enum class WidgetRefreshDomain {
    HABITS,
    TASKS,
    PLANNER,
    TRACKERS,
    FOCUS,
    GOALS,
    APPEARANCE,
    FULL
}

data class PlatformRefreshRequest(
    val widgetDomains: Set<WidgetRefreshDomain> = emptySet(),
    val rescheduleReminders: Boolean = false,
    val reminderHabitIds: Set<Long> = emptySet(),
    val forceFullReminderReschedule: Boolean = false
) {
    val isEmpty: Boolean
        get() = widgetDomains.isEmpty() && !rescheduleReminders && reminderHabitIds.isEmpty() && !forceFullReminderReschedule

    fun merge(other: PlatformRefreshRequest): PlatformRefreshRequest {
        val mergedDomains = if (WidgetRefreshDomain.FULL in widgetDomains || WidgetRefreshDomain.FULL in other.widgetDomains) {
            setOf(WidgetRefreshDomain.FULL)
        } else {
            widgetDomains + other.widgetDomains
        }
        val fullReminders = rescheduleReminders || other.rescheduleReminders
        val forceFull = forceFullReminderReschedule || other.forceFullReminderReschedule
        return PlatformRefreshRequest(
            widgetDomains = mergedDomains,
            rescheduleReminders = fullReminders,
            reminderHabitIds = if (fullReminders) emptySet() else (reminderHabitIds + other.reminderHabitIds),
            forceFullReminderReschedule = forceFull
        )
    }
}

object PlatformRefreshPolicy {

    const val PROVIDER_HABIT_CHECKLIST = "in.evorez.executing.widget.HabitChecklistWidgetReceiver"
    const val PROVIDER_DAILY_PROGRESS = "in.evorez.executing.widget.DailyProgressWidgetReceiver"
    const val PROVIDER_TOP_PRIORITIES = "in.evorez.executing.widget.TopPrioritiesWidgetReceiver"
    const val PROVIDER_QUICK_FOCUS = "in.evorez.executing.widget.QuickFocusWidgetReceiver"
    const val PROVIDER_QUICK_INBOX = "in.evorez.executing.widget.QuickInboxWidgetReceiver"

    val ALL_GALLERY_PROVIDERS = setOf(
        "in.evorez.executing.widget.AuraGalleryWidgetReceiver",
        "in.evorez.executing.widget.MochiGalleryWidgetReceiver",
        "in.evorez.executing.widget.VertexGalleryWidgetReceiver",
        "in.evorez.executing.widget.NeonGalleryWidgetReceiver",
        "in.evorez.executing.widget.LuminaGalleryWidgetReceiver",
        "in.evorez.executing.widget.ClassicGalleryWidgetReceiver"
    )

    val ALL_PROVIDERS = setOf(
        PROVIDER_HABIT_CHECKLIST,
        PROVIDER_DAILY_PROGRESS,
        PROVIDER_TOP_PRIORITIES,
        PROVIDER_QUICK_FOCUS,
        PROVIDER_QUICK_INBOX
    ) + ALL_GALLERY_PROVIDERS

    fun classifySettingsChange(previous: AppSettings, updated: AppSettings): PlatformRefreshRequest {
        if (previous == updated) return PlatformRefreshRequest()

        val remindersChanged =
            previous.notificationsEnabled != updated.notificationsEnabled ||
                previous.habitRemindersEnabled != updated.habitRemindersEnabled ||
                previous.plannerRemindersEnabled != updated.plannerRemindersEnabled ||
                previous.dailyDebriefReminderEnabled != updated.dailyDebriefReminderEnabled ||
                previous.dailyDebriefTimeMinutes != updated.dailyDebriefTimeMinutes ||
                previous.morningPlanningReminderEnabled != updated.morningPlanningReminderEnabled ||
                previous.morningPlanningTimeMinutes != updated.morningPlanningTimeMinutes ||
                previous.weeklyReviewReminderEnabled != updated.weeklyReviewReminderEnabled ||
                previous.weeklyReviewDayOfWeek != updated.weeklyReviewDayOfWeek ||
                previous.weeklyReviewTimeMinutes != updated.weeklyReviewTimeMinutes ||
                previous.eveningInboxReviewEnabled != updated.eveningInboxReviewEnabled ||
                previous.eveningInboxReviewTimeMinutes != updated.eveningInboxReviewTimeMinutes ||
                previous.quietHoursEnabled != updated.quietHoursEnabled ||
                previous.quietHoursStartMinutes != updated.quietHoursStartMinutes ||
                previous.quietHoursEndMinutes != updated.quietHoursEndMinutes ||
                previous.quietHoursWeekdaysMask != updated.quietHoursWeekdaysMask ||
                previous.morningSummaryEnabled != updated.morningSummaryEnabled ||
                previous.morningSummaryTimeMinutes != updated.morningSummaryTimeMinutes ||
                previous.atRiskPredictorAlertsEnabled != updated.atRiskPredictorAlertsEnabled ||
                previous.hideNotificationContent != updated.hideNotificationContent

        val focusWidgetChanged =
            previous.activeFocusRunning != updated.activeFocusRunning ||
                previous.activeFocusMode != updated.activeFocusMode ||
                previous.activeFocusPhase != updated.activeFocusPhase ||
                previous.activeFocusStartEpochMs != updated.activeFocusStartEpochMs ||
                previous.activeFocusAccumulatedMs != updated.activeFocusAccumulatedMs ||
                previous.activeFocusPlannedSeconds != updated.activeFocusPlannedSeconds ||
                previous.activeFocusLabel != updated.activeFocusLabel

        val widgetAppearanceOrDataChanged =
            previous.appEdition != updated.appEdition ||
                previous.baseAppearance != updated.baseAppearance ||
                previous.accentPalette != updated.accentPalette ||
                previous.editionAccentIds != updated.editionAccentIds ||
                previous.editionVibrancies != updated.editionVibrancies ||
                previous.accentIntensity != updated.accentIntensity ||
                previous.waterCupSizeMl != updated.waterCupSizeMl ||
                previous.weekStartDay != updated.weekStartDay ||
                previous.hideNotificationContent != updated.hideNotificationContent ||
                previous.appLockEnabled != updated.appLockEnabled ||
                previous.scoreWeights != updated.scoreWeights ||
                previous.rankUnlockRecords != updated.rankUnlockRecords ||
                previous.disciplineModeEnabled != updated.disciplineModeEnabled

        val domains = buildSet {
            if (widgetAppearanceOrDataChanged) add(WidgetRefreshDomain.APPEARANCE)
            else if (focusWidgetChanged) add(WidgetRefreshDomain.FOCUS)
        }

        return PlatformRefreshRequest(
            widgetDomains = domains,
            rescheduleReminders = remindersChanged,
            forceFullReminderReschedule = remindersChanged
        )
    }

    fun kindDependsOnDomain(kind: UniversalWidgetKind, domain: WidgetRefreshDomain): Boolean {
        return when (domain) {
            WidgetRefreshDomain.FULL, WidgetRefreshDomain.APPEARANCE -> true
            WidgetRefreshDomain.FOCUS -> kind in FOCUS_WIDGET_KINDS
            WidgetRefreshDomain.TRACKERS -> kind in TRACKER_WIDGET_KINDS
            WidgetRefreshDomain.TASKS -> kind in TASK_WIDGET_KINDS
            WidgetRefreshDomain.PLANNER -> kind in PLANNER_WIDGET_KINDS
            WidgetRefreshDomain.GOALS -> kind in GOAL_WIDGET_KINDS
            WidgetRefreshDomain.HABITS -> kind !in PURE_FOCUS_ONLY_KINDS
        }
    }

    fun targetProvidersForDomains(
        domains: Set<WidgetRefreshDomain>,
        installedWidgetKindsByProvider: Map<String, Set<UniversalWidgetKind>>
    ): Set<String> {
        if (domains.isEmpty()) return emptySet()
        val installedProviders = installedWidgetKindsByProvider.keys
        if (installedProviders.isEmpty()) return emptySet()

        if (WidgetRefreshDomain.FULL in domains || WidgetRefreshDomain.APPEARANCE in domains) {
            return installedProviders
        }

        val targets = mutableSetOf<String>()
        for (domain in domains) {
            when (domain) {
                WidgetRefreshDomain.HABITS -> {
                    targets += PROVIDER_HABIT_CHECKLIST
                    targets += PROVIDER_DAILY_PROGRESS
                    targets += PROVIDER_TOP_PRIORITIES
                    targets += PROVIDER_QUICK_INBOX
                }
                WidgetRefreshDomain.TASKS -> {
                    targets += PROVIDER_DAILY_PROGRESS
                    targets += PROVIDER_TOP_PRIORITIES
                }
                WidgetRefreshDomain.FOCUS -> {
                    targets += PROVIDER_QUICK_FOCUS
                }
                WidgetRefreshDomain.PLANNER,
                WidgetRefreshDomain.TRACKERS,
                WidgetRefreshDomain.GOALS -> Unit
                WidgetRefreshDomain.APPEARANCE,
                WidgetRefreshDomain.FULL -> Unit
            }
            for ((provider, kinds) in installedWidgetKindsByProvider) {
                if (provider in ALL_GALLERY_PROVIDERS && kinds.any { kindDependsOnDomain(it, domain) }) {
                    targets += provider
                }
            }
        }
        return targets.intersect(installedProviders)
    }

    fun diffAlarmSignatures(
        previousSignatures: Map<Int, String>,
        nextSignatures: Map<Int, String>,
        force: Boolean
    ): AlarmDiffResult {
        if (force) {
            return AlarmDiffResult(
                codesToCancel = (previousSignatures.keys + nextSignatures.keys).toSet(),
                codesToSchedule = nextSignatures.keys.toSet()
            )
        }
        val toCancel = previousSignatures.keys.filter { it !in nextSignatures }.toSet()
        val toSchedule = nextSignatures.filter { (code, sig) -> previousSignatures[code] != sig }.keys
        return AlarmDiffResult(
            codesToCancel = toCancel,
            codesToSchedule = toSchedule
        )
    }

    data class AlarmDiffResult(
        val codesToCancel: Set<Int>,
        val codesToSchedule: Set<Int>
    )

    private val PURE_FOCUS_ONLY_KINDS = setOf(
        UniversalWidgetKind.MOCHI_QUICK_FOCUS
    )

    private val FOCUS_WIDGET_KINDS = setOf(
        UniversalWidgetKind.MOCHI_QUICK_FOCUS,
        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
        UniversalWidgetKind.LUMINA_BEST_TIME,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.AURA_STAT_TRIO
    )

    private val TRACKER_WIDGET_KINDS = setOf(
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
        UniversalWidgetKind.JOURNAL_REFLECTION,
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU
    )

    private val TASK_WIDGET_KINDS = setOf(
        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
        UniversalWidgetKind.STREAK_REWARDS_BADGE,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU
    )

    private val PLANNER_WIDGET_KINDS = setOf(
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS
    )

    private val GOAL_WIDGET_KINDS = setOf(
        UniversalWidgetKind.GOALS_PROGRESS,
        UniversalWidgetKind.AURA_STAT_TRIO
    )
}
