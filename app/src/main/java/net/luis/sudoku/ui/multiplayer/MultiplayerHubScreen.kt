package net.luis.sudoku.ui.multiplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.ui.common.ActionTile
import net.luis.sudoku.ui.common.SectionHeader

/**
 * Multiplayer item 2: the two things multiplayer can mean, as a choice rather than as one screen holding
 * both.
 *
 * Creating and joining used to share a single scrolling form, where "Create match" sat halfway down above
 * a pair of text fields that belonged to a different action entirely - the join fields read as further
 * configuration of the match being created. Each half is its own destination now (item 3), and this is
 * where the player says which one they are doing.
 */
@Composable
fun MultiplayerHubScreen(
	onCreateGame: () -> Unit,
	onJoinGame: () -> Unit,
	modifier: Modifier = Modifier
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 16.dp, vertical = 8.dp)
	) {
		// Two large tiles rather than two bars: creating and joining are the whole screen, and each carries
		// its own explanation inside it instead of in a caption under it.
		SectionHeader(stringResource(R.string.multiplayer_hub_header))
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			ActionTile(
				title = stringResource(R.string.multiplayer_create_game),
				subtitle = stringResource(R.string.multiplayer_create_game_note),
				iconPainter = painterResource(R.drawable.ic_multiplayer),
				onClick = onCreateGame,
				container = MaterialTheme.colorScheme.primaryContainer,
				badgeContainer = MaterialTheme.colorScheme.primary,
				badgeContent = MaterialTheme.colorScheme.onPrimary,
				modifier = Modifier.fillMaxWidth()
			)
			ActionTile(
				title = stringResource(R.string.multiplayer_join_game),
				subtitle = stringResource(R.string.multiplayer_join_game_note),
				iconPainter = painterResource(R.drawable.ic_import),
				onClick = onJoinGame,
				modifier = Modifier.fillMaxWidth()
			)
		}
	}
}
