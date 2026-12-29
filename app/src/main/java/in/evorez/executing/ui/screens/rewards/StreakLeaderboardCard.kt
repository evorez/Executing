package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.LeaderboardEntrant
import `in`.evorez.executing.domain.engine.LeaderboardRow
import `in`.evorez.executing.domain.engine.StreakLeaderboard
import `in`.evorez.executing.domain.engine.StreakLeaderboardEngine
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Streak leaderboard, built from data this device can actually prove.
 *
 * The ordering comes from [StreakLeaderboardEngine] — current genuine streak first, then longest
 * streak, then qualifying days, then the period score, then the freshest log, then a stable id — so
 * the numbers here are the real ones, not a rank tier dressed up as a position.
 *
 * It says out loud that only the signed-in record is verified locally: peer rows have to come from a
 * server, and inventing them would be the dishonest version of this feature.
 */
@Composable
fun StreakLeaderboardCard(
    entrants: List<LeaderboardEntrant>,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val board: StreakLeaderboard = remember(entrants, today) {
        StreakLeaderboardEngine.rank(entrants = entrants, today = today)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.ui_leaderboard_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.ui_leaderboard_rules),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            board.rows.forEach { row ->
                LeaderboardRowLine(
                    row = row,
                    isSelfLabel = stringResource(R.string.ui_leaderboard_you),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (board.rows.isEmpty() && board.inactiveRows.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.ui_leaderboard_inactive),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Text(
                text = stringResource(R.string.ui_leaderboard_local_only),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun LeaderboardRowLine(
    row: LeaderboardRow,
    isSelfLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.ui_leaderboard_rank, row.rank),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (row.isSelf) "${row.displayName} · $isSelfLabel" else row.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.ui_leaderboard_streak_days, row.streakDays),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Text(
            text = row.qualifyingDays.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            textAlign = TextAlign.End
        )
    }
}
