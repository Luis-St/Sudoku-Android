package net.luis.sudoku.ui.multiplayer.race

import net.luis.sudoku.ui.common.StatusPill
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import net.luis.sudoku.R
import net.luis.sudoku.domain.LockTarget
import net.luis.sudoku.ui.board.BoardScreen
import net.luis.sudoku.ui.common.AppLoadingScreen
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.AppProgressBar
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.LeaveWhenAlreadyOver
import net.luis.sudoku.ui.common.MatchOverDialog
import net.luis.sudoku.ui.common.PlayLayout
import net.luis.sudoku.ui.input.NumberPad
import net.luis.sudoku.ui.multiplayer.MatchStatusHolder
import net.luis.sudoku.ui.multiplayer.PublishMatchStatus
import net.luis.sudoku.ui.theme.LocalBoardPalette

/** feature-spec §10.1: same puzzle, independent boards - progress shown as a percentage, never content. */
@Composable
fun RaceScreen(
	baseUrl: String,
	token: String,
	matchId: String,
	onLeave: () -> Unit,
	matchStatus: MatchStatusHolder? = null,
	modifier: Modifier = Modifier
) {
	val viewModel: RaceViewModel = hiltViewModel<RaceViewModel, RaceViewModel.Factory>(
		creationCallback = { factory -> factory.create(baseUrl, token, matchId) }
	)

	// Connection status goes to the top app bar, not over the board - see MatchStatusHolder. Published
	// before the early returns below, so a drop is reported while this screen is showing a spinner.
	val gracePause by viewModel.gracePause
	PublishMatchStatus(matchStatus, gracePause, viewModel.disconnected)

	// The socket never opened: nothing can be played, so the only thing on offer is going back.
	viewModel.connectionError?.let { message ->
		AppDialog(
			onDismissRequest = onLeave,
			title = { Text(stringResource(R.string.dialog_error_title)) },
			text = { Text(stringResource(R.string.error_match_connect, message)) },
			confirmButton = { AppTextButton(text = stringResource(R.string.action_leave), onClick = onLeave) }
		)
		return
	}

	// Already over when this screen opened it: no board is coming, so there is nothing here to stay for.
	LeaveWhenAlreadyOver(ended = viewModel.endReason != null, started = viewModel.ready, onLeave = onLeave)

	if (!viewModel.ready) {
		AppLoadingScreen(modifier)
		return
	}

	// General item 1: the board follows the app's mode and the player's bought theme, like every other
	// board. Pinning it to the light palette here drew near-black grid lines and near-black digits on a
	// dark screen - readable in exactly one of the two modes.
	val palette = LocalBoardPalette.current
	val lockedDigit = (viewModel.lock.target as? LockTarget.Digit)?.digit

	PlayLayout(
		modifier = modifier.padding(12.dp),
		board = {
			Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
				Text(
					text = stringResource(R.string.race_opponent_progress_header),
					style = MaterialTheme.typography.titleSmall,
					color = MaterialTheme.colorScheme.primary,
					modifier = Modifier.weight(1f)
				)
				viewModel.livesLeft?.let { StatusPill(stringResource(R.string.race_lives, it)) }
			}
			viewModel.opponentProgress.forEach { (userId, percent) ->
				Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
					AppProgressBar(progress = { percent / 100f }, modifier = Modifier.weight(1f))
					Text(
						text = stringResource(R.string.race_percent_suffix, percent),
						style = MaterialTheme.typography.labelLarge,
						modifier = Modifier.padding(start = 12.dp)
					)
				}
			}

			BoardScreen(
				cells = viewModel.cells,
				edgeLength = viewModel.edgeLength,
				lock = viewModel.lock,
				activeIndex = viewModel.activeIndex,
				peersOfActive = viewModel.peersOfActive(),
				peersOf = viewModel::peersOf,
				regionOf = viewModel::regionOf,
				palette = palette,
				onCellTap = viewModel::onCellTap,
				mistakeDigits = viewModel.mistake?.let { mapOf(it) }.orEmpty(),
				modifier = Modifier.padding(top = 8.dp)
			)
		},
		input = {
			NumberPad(
				edgeLength = viewModel.edgeLength,
				cells = viewModel.cells,
				lockedDigit = lockedDigit,
				// Beta item 1: which ink the pad is drawn in - what a tap on it would write.
				mode = viewModel.lock.mode,
				onDigitTap = { digit -> viewModel.onNumberTap(digit, longPress = false) },
				onDigitLongPress = { digit -> viewModel.onNumberTap(digit, longPress = true) },
				modifier = Modifier.padding(top = 12.dp)
			)
		}
	)

	viewModel.endReason?.let { reason ->
		// The result first, and only when there is one: the lives running out ends a race with nobody
		// having won it.
		MatchOverDialog(
			title = stringResource(R.string.dialog_race_over_title),
			reason = reason,
			youWon = viewModel.iWon,
			onLeave = onLeave
		)
	}
}

/** The same reading `GameScreen`/`CoopScreen` take: which mode the app is currently drawing in. */
