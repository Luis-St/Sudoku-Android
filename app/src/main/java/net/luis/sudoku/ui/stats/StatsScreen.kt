package net.luis.sudoku.ui.stats

import androidx.compose.ui.text.style.TextAlign
import net.luis.sudoku.ui.common.SectionHeader
import net.luis.sudoku.ui.common.AppPanel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import net.luis.sudoku.R
import net.luis.sudoku.ui.common.AppDivider
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.ProgressRow
import net.luis.sudoku.ui.common.SectionCard

/**
 * feature-spec §7 (personal) / §9.7 (server aggregates, once connected), rebuilt for UI item 8: the flat
 * list of `label: value` lines is now stat tiles plus progress bars.
 *
 * Per-tier solve rate is the one number worth a bar - it is a genuine fraction (solved of played) and is
 * comparable within a tier, which is exactly the comparison the server-side aggregate supports. Counts
 * like "hints used" get no bar, because they have no meaningful maximum to fill against.
 */
@Composable
fun StatsScreen(modifier: Modifier = Modifier, viewModel: StatsViewModel = hiltViewModel()) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 16.dp, vertical = 8.dp)
	) {
		viewModel.localStatistics?.let { stats ->
			SectionHeader(stringResource(R.string.stats_header))
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
					StatTile(stringResource(R.string.stats_tile_played), stats.gamesPlayed.toString(), Modifier.weight(1f))
					StatTile(stringResource(R.string.stats_tile_won), stats.gamesWon.toString(), Modifier.weight(1f))
				}
				Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
					StatTile(stringResource(R.string.stats_tile_hints), stats.totalHintsUsed.toString(), Modifier.weight(1f))
					StatTile(stringResource(R.string.stats_tile_lives_lost), stats.totalLivesLost.toString(), Modifier.weight(1f))
				}
				SectionCard(title = null) {
					ProgressRow(
						label = stringResource(R.string.stats_win_rate_label),
						value = "%.0f%%".format(stats.winRate * 100),
						fraction = stats.winRate.toFloat()
					)
				}
			}
		}

		SectionCard(title = stringResource(R.string.learn_stat_mastered), modifier = Modifier.padding(top = 20.dp)) {
			ProgressRow(
				label = stringResource(R.string.learn_stat_mastered),
				value = stringResource(R.string.learn_mastered_counter, viewModel.techniquesMastered, viewModel.techniqueCount),
				fraction = if (viewModel.techniqueCount > 0) viewModel.techniquesMastered.toFloat() / viewModel.techniqueCount else 0f
			)
		}

		if (viewModel.serverStatsByTier.isNotEmpty()) {
			SectionCard(title = stringResource(R.string.stats_by_tier_header), modifier = Modifier.padding(top = 20.dp)) {
				TierStatsRows(viewModel.serverStatsByTier)
			}
		} else if (!viewModel.serverConnected) {
			// Only when there is no server to have asked. A connected player whose server did not answer is
			// told nothing here (issue 2.3.0/5), and telling them to go and connect one would be wrong twice
			// over: they have, and it is not what went wrong.
			Text(
				text = stringResource(R.string.stats_no_server_note),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(top = 16.dp)
			)
		}

		if (viewModel.dailyStatsByTier.isNotEmpty()) {
			SectionCard(title = stringResource(R.string.stats_daily_header), modifier = Modifier.padding(top = 20.dp)) {
				TierStatsRows(viewModel.dailyStatsByTier)
			}
		}
	}

	viewModel.errorMessage?.let { message ->
		AppDialog(
			onDismissRequest = viewModel::dismissError,
			title = { Text(stringResource(R.string.dialog_error_title)) },
			text = { Text(message) },
			confirmButton = { AppTextButton(text = stringResource(R.string.action_ok), onClick = viewModel::dismissError) }
		)
	}
}

/** One lifetime number, large, with its name under it. Shared with the finished game's summary. */
@Composable
internal fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
	AppPanel(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
			Text(value, style = MaterialTheme.typography.headlineSmall)
			Text(
				text = label,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center
			)
		}
	}
}
