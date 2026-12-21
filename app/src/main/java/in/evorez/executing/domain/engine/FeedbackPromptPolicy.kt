package `in`.evorez.executing.domain.engine

/**
 * Pure, offline milestone feedback eligibility engine.
 * Never prompts during onboarding, never gates features, never asks on failures,
 * and never forces external store reviews.
 */
object FeedbackPromptPolicy {

    const val MIN_GENUINE_COMPLETIONS = 14
    const val MIN_STREAK_DAYS = 7

    private val MILESTONE_BANDS = listOf(14, 30, 60, 100, 200)

    fun currentMilestoneBand(totalGenuineCompletions: Int, maxStreakDays: Int): Int {
        val fromCompletions = MILESTONE_BANDS.lastOrNull { totalGenuineCompletions >= it } ?: 0
        val fromStreak = if (maxStreakDays >= MIN_STREAK_DAYS) 14 else 0
        return maxOf(fromCompletions, fromStreak)
    }

    fun shouldShow(
        onboardingCompleted: Boolean,
        feedbackPromptDismissed: Boolean,
        lastPromptedMilestoneBand: Int,
        totalGenuineCompletions: Int,
        maxStreakDays: Int,
        hasActiveFailureBanner: Boolean = false
    ): Boolean {
        if (!onboardingCompleted) return false
        if (feedbackPromptDismissed) return false
        if (hasActiveFailureBanner) return false
        val band = currentMilestoneBand(totalGenuineCompletions, maxStreakDays)
        if (band <= 0) return false
        return band > lastPromptedMilestoneBand
    }
}
