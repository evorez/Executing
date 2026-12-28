package `in`.evorez.executing.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.LeaderboardEntrant
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.screens.rewards.StreakLeaderboardCard
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Previews for the streak leaderboard, in two editions, so the card can be judged in Android Studio
 * without a build + install.
 *
 * The four rows below are sample people: they exist only in this file. The shipped card never
 * invents a competitor — it shows the signed-in record until a server supplies real rows — and this
 * preview is what the layout will look like once that happens.
 */
private val PREVIEW_TODAY: LocalDate = LocalDate.of(2026, 12, 24)

private fun previewEntrant(
    id: String,
    name: String,
    current: Int,
    longest: Int,
    qualifyingDays: Int,
    lastQualifying: LocalDate,
    rescued: Int = 0,
    self: Boolean = false
) = LeaderboardEntrant(
    participantId = id,
    displayName = name,
    streak = ExecutionStreakSummary(
        currentExecutionStreak = current,
        longestExecutionStreak = longest,
        totalQualifyingDays = qualifyingDays,
        lastQualifyingDateIso = lastQualifying.toString(),
        currentUninterruptedStreak = current,
        rescuedDaysCount = rescued
    ),
    periodScore = current,
    isSelf = self
)

private val PREVIEW_BOARD = listOf(
    previewEntrant("a", "Aarav", current = 41, longest = 64, qualifyingDays = 210, lastQualifying = PREVIEW_TODAY),
    previewEntrant("m", "You", current = 12, longest = 30, qualifyingDays = 96, lastQualifying = PREVIEW_TODAY, self = true),
    // a broken streak inside the two-day grace window: still listed
    previewEntrant("s", "Sana", current = 9, longest = 22, qualifyingDays = 74, lastQualifying = PREVIEW_TODAY.minusDays(2)),
    // rescued days are subtracted, so 7 shows as 5
    previewEntrant("r", "Rehan", current = 7, longest = 11, qualifyingDays = 40, lastQualifying = PREVIEW_TODAY.minusDays(1), rescued = 2)
)

@Composable
private fun LeaderboardPreview(settings: AppSettings) {
    val colors = ExecutingTheme.colors
    ExecutingTheme(settings = settings) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StreakLeaderboardCard(entrants = PREVIEW_BOARD, today = PREVIEW_TODAY)
        }
    }
}

@Preview(name = "Leaderboard · Classic Light", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun PreviewLeaderboardClassicLight() = LeaderboardPreview(
    AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.WHITE)
)

@Preview(name = "Leaderboard · Classic AMOLED", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun PreviewLeaderboardClassicAmoled() = LeaderboardPreview(
    AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.AMOLED)
)

@Preview(name = "Leaderboard · Aura", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun PreviewLeaderboardAura() = LeaderboardPreview(
    AppSettings(appEdition = AppEdition.AURA, baseAppearance = BaseAppearance.AMOLED)
)
