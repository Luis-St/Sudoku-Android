package net.luis.sudoku.ui.multiplayer.duel

import net.luis.sudoku.ui.common.StatusPill
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import net.luis.sudoku.R
import net.luis.sudoku.domain.LockTarget
import net.luis.sudoku.ui.board.BoardScreen
import net.luis.sudoku.ui.common.AppLoadingScreen
import net.luis.sudoku.ui.common.AppTextButton
import net.luis.sudoku.ui.common.AppDialog
import net.luis.sudoku.ui.common.LeaveWhenAlreadyOver
import net.luis.sudoku.ui.common.MatchOverDialog
import net.luis.sudoku.ui.common.PlayLayout
import net.luis.sudoku.ui.input.NumberPad
import net.luis.sudoku.ui.multiplayer.MatchStatusHolder
import net.luis.sudoku.ui.multiplayer.PublishMatchStatus
import net.luis.sudoku.ui.theme.LocalBoardPalette

/**
 * feature-spec §10.2: shared board, server-owned time banks. Backgrounding forfeits here (`ON_STOP`
 * sends `BACKGROUNDED`) - the exact opposite of single-player's pause-on-minimize rule (§7/A3), which is
 * why this uses its own lifecycle observer rather than reusing `GameScreen`'s.
 */
@Composable
fun DuelScreen(
	baseUrl: String,
	token: String,
	matchId: String,
	stake: Int = 0,
	onLeave: () -> Unit,
	matchStatus: MatchStatusHolder? = null,
	modifier: Modifier = Modifier
) {
	val viewModel: DuelViewModel = hiltViewModel<DuelViewModel, DuelViewModel.Factory>(
		creationCallback = { factory -> factory.create(baseUrl, token, matchId) }
	)

	val lifecycleOwner = LocalLifecycleOwner.current
	DisposableEffect(lifecycleOwner) {
		val observer = LifecycleEventObserver { _, event ->
			if (event == Lifecycle.Event.ON_STOP) viewModel.onBackgrounded()
		}
		lifecycleOwner.lifecycle.addObserver(observer)
		onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
	}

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

	// Already over when this screen opened it: no board is coming, so there is nothing here to stay for. The
	// stake was settled server-side when the match ended, with or without this screen being open for it.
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
			// A chess clock: the side whose time is running is the filled one, so whose turn it is can be seen
			// from the corner of the eye. The sentence between them still says it in words.
			Row(
				modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				StatusPill(stringResource(R.string.duel_you_bank, formatMs(viewModel.myBankMs)), active = viewModel.isMyTurn)
				Text(
					text = stringResource(if (viewModel.isMyTurn) R.string.duel_your_turn else R.string.duel_opponent_turn),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center,
					modifier = Modifier.weight(1f)
				)
				StatusPill(stringResource(R.string.duel_them_bank, formatMs(viewModel.opponentBankMs)), active = !viewModel.isMyTurn)
			}

			// Stakes are duel-only (feature-spec §10.2) - escrowed server-side, winner takes the whole pot.
			if (stake > 0) {
				Text(
					text = stringResource(R.string.duel_stake_display, stake),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
					textAlign = TextAlign.Center
				)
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
				mistakeDigits = viewModel.mistake?.let { mapOf(it) }.orEmpty()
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
		// Result, then why, then what happened to the stake: the three things a duel ends with.
		MatchOverDialog(
			title = stringResource(R.string.dialog_duel_over_title),
			reason = reason,
			youWon = viewModel.iWon,
			onLeave = onLeave,
			extra = stakeSettlement(stake, viewModel.iWon)
		)
	}
}

/** The stake line under a finished duel, or nothing at all when the match was free to join. */
private fun stakeSettlement(stake: Int, iWon: Boolean?): (@Composable () -> Unit)? {
	if (stake <= 0) {
		return null
	}
	return {
		Text(
			when (iWon) {
				true -> stringResource(R.string.duel_pot_won, stake)
				false -> stringResource(R.string.duel_pot_lost, stake)
				// Nobody won it, so nobody was paid: a tied stalemate, or a match the server abandoned.
				// Saying "paid out" here was the old dialog's other wrong half.
				null -> stringResource(R.string.duel_stakes_refunded)
			}
		)
	}
}

private fun formatMs(millis: Long): String {
	val totalSeconds = millis / 1000
	return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/** The same reading `GameScreen`/`CoopScreen` take: which mode the app is currently drawing in. */
