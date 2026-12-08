package net.luis.sudoku.ui.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.data.remote.dto.StatsEntryResponse
import net.luis.sudoku.ui.common.ProgressRow

/**
 * One row per tier: the grid and difficulty, the solve rate as a bar, and the best time.
 *
 * Shared by the ordinary per-tier statistics and the daily puzzle's, on the player's own stats screen and on
 * a profile, so a daily reads exactly like a normal game does.
 */
@Composable
fun TierStatsRows(entries: List<StatsEntryResponse>) {
	Column {
		entries.forEachIndexed { index, entry ->
			// Space, not a rule: chrome separates its rows by spacing and tone, never by dividers.
			if (index > 0) Spacer(modifier = Modifier.height(16.dp))

			val label = ("${entry.size}×${entry.size} " + (entry.variant ?: "")).trim() +
				" " + stringResource(R.string.stats_tier_difficulty_suffix, entry.difficulty)
			// gamesPlayed can be 0 for a tier a server reports but the player never attempted: guard the
			// division rather than rendering NaN, which would silently blank the bar.
			val fraction = if (entry.gamesPlayed > 0) entry.solved.toFloat() / entry.gamesPlayed else 0f

			ProgressRow(
				label = label,
				value = stringResource(R.string.stats_tier_solved_fraction, entry.solved, entry.gamesPlayed),
				fraction = fraction
			)
			entry.bestTimeMs?.let { best ->
				Text(
					text = stringResource(R.string.stats_tier_best, formatTierTime(best)),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}

private fun formatTierTime(millis: Long): String {
	val totalSeconds = millis / 1000
	return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
