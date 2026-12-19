package net.luis.sudoku.ui.generator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.difficulty.Difficulty
import net.luis.sudoku.grid.GridSize
import net.luis.sudoku.grid.Variant
import net.luis.sudoku.domain.DifficultyOptions
import net.luis.sudoku.ui.common.PanelShape
import net.luis.sudoku.ui.common.AppPanel
import net.luis.sudoku.ui.common.AppIconButton
import net.luis.sudoku.ui.common.difficultyLabel
import net.luis.sudoku.ui.common.sizeLabel
import net.luis.sudoku.ui.common.variantLabel
import net.luis.sudoku.ui.common.ChoiceChips
import net.luis.sudoku.ui.common.GradientButton
import net.luis.sudoku.ui.common.InfoDialog
import net.luis.sudoku.ui.common.SectionCard

/**
 * UI item 6: pick size, variant and difficulty from dropdowns, each with an info button explaining both
 * what the option is for and what the currently selected value means, then start.
 *
 * Stateless with respect to the game: it only produces a choice and hands it to [onStart], which routes
 * to the play destination carrying the three values (see `Routes.playGenerated`). That keeps the
 * generator out of `GameViewModel`'s lifecycle entirely.
 */
@Composable
fun GeneratorScreen(
	onStart: (GridSize, Variant, Difficulty) -> Unit,
	modifier: Modifier = Modifier
) {
	var size by remember { mutableStateOf(GridSize.NINE) }
	var variant by remember { mutableStateOf(Variant.CLASSIC) }
	var difficulty by remember { mutableStateOf(Difficulty.FIVE) }
	var info by remember { mutableStateOf<InfoTopic?>(null) }

	// Not every variant exists at every size; a size change that orphans the selection resets it.
	val supportedVariants = Variant.values().filter { it.isSupportedAt(size) }
	if (variant !in supportedVariants) variant = supportedVariants.first()

	// Nor does every grid reach every band, and the reachable ones are not a run from one upwards - a 6x6
	// grid makes 1, 2, 3, 7 and 8 and nothing between, and a 16x16 jigsaw stops at 8 where a 16x16 classic
	// reaches all fifteen. Offering a band the grid cannot produce would let the player ask for one thing and
	// be handed another without a word, since the generator snaps the request onto what it can actually
	// build. So the list is this size and variant's own, and a change to either re-snaps the selection.
	val supportedDifficulties = DifficultyOptions.supportedAt(size, variant)
	if (difficulty !in supportedDifficulties) difficulty = DifficultyOptions.snap(size, variant, difficulty)

	Column(modifier = modifier.fillMaxSize()) {
		Column(
			modifier = Modifier
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 16.dp, vertical = 8.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp)
		) {
			OptionGroup(label = stringResource(R.string.label_size), onInfo = { info = InfoTopic.SIZE }) {
				ChoiceChips(
					options = GridSize.values().toList(),
					selected = size,
					optionLabel = ::sizeLabel,
					onSelect = { size = it }
				)
				// Generator item 7: warn *before* generating, not after the board turns out to be unreadable. The
				// check is against the device's real width, so the same 16x16 warns on a compact phone and stays
				// silent on a tablet - the size alone is not the problem, the size here is.
				// Right under the sizes: the start button is pinned, so a warning further down can be scrolled past unseen.
				if (isCrampedOnThisScreen(size)) {
					SmallScreenWarning(size, modifier = Modifier.padding(top = 8.dp))
				}
			}
			OptionGroup(label = stringResource(R.string.label_variant), onInfo = { info = InfoTopic.VARIANT }) {
				ChoiceChips(
					options = supportedVariants,
					selected = variant,
					optionLabel = ::variantLabel,
					onSelect = { variant = it }
				)
			}
			OptionGroup(label = stringResource(R.string.label_difficulty), onInfo = { info = InfoTopic.DIFFICULTY }) {
				ChoiceChips(
					options = supportedDifficulties,
					selected = difficulty,
					optionLabel = ::difficultyLabel,
					onSelect = { difficulty = it }
				)
				Text(
					text = difficultyDetail(difficulty),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(top = 12.dp)
				)
			}
		}

		// The start button is pinned under the scrolling options, so it is reachable without scrolling past
		// fifteen difficulty chips first.
		Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
			GradientButton(
				text = stringResource(R.string.generator_start),
				onClick = { onStart(size, variant, difficulty) },
				icon = Icons.Filled.PlayArrow
			)
			Text(
				text = stringResource(R.string.generator_overwrites_warning),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
				modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
			)
		}
	}

	info?.let { topic ->
		InfoDialog(
			title = stringResource(topic.titleRes),
			body = stringResource(topic.bodyRes) + "\n\n" + when (topic) {
				InfoTopic.SIZE -> stringResource(R.string.generator_info_current, sizeLabel(size)) + "\n" + sizeDetail(size)
				InfoTopic.VARIANT -> stringResource(R.string.generator_info_current, variantLabel(variant)) + "\n" + variantDetail(variant)
				InfoTopic.DIFFICULTY -> stringResource(R.string.generator_info_current, difficultyLabel(difficulty)) + "\n" + difficultyDetail(difficulty)
			},
			onDismiss = { info = null }
		)
	}
}

/**
 * Whether this grid would be uncomfortably small on the device actually in hand (generator item 7).
 *
 * [MIN_COMFORTABLE_CELL_DP] is the width a cell needs for its digit and its notes to stay readable without
 * zooming. Below 12x12 nothing warns: a 9x9 clears the bar on every phone, so a warning there would only be
 * noise. The board takes the screen width minus the screen's own horizontal padding.
 */
@Composable
private fun isCrampedOnThisScreen(size: GridSize): Boolean {
	if (size.n() < WARN_FROM_EDGE_LENGTH) return false
	val availableWidth = LocalConfiguration.current.screenWidthDp - SCREEN_HORIZONTAL_PADDING_DP
	return availableWidth < size.n() * MIN_COMFORTABLE_CELL_DP
}

/** Only the two large sizes can be cramped; 4x4 through 9x9 fit any phone this app runs on. */
private const val WARN_FROM_EDGE_LENGTH = 12

/**
 * Roughly the narrowest a cell can be and still hold a legible digit *and* a 4x4 block of notes without
 * zooming. Deliberately generous: at 12x12 a typical phone lands a little under it, which is exactly the
 * case worth warning about, while a tablet clears it at both sizes and stays quiet.
 */
private const val MIN_COMFORTABLE_CELL_DP = 36

/** What the play screen's own horizontal padding takes off the board's width. */
private const val SCREEN_HORIZONTAL_PADDING_DP = 24

@Composable
private fun SmallScreenWarning(size: GridSize, modifier: Modifier = Modifier) {
	AppPanel(
		modifier = modifier.fillMaxWidth(),
		shape = PanelShape.INLINE,
		color = MaterialTheme.colorScheme.tertiaryContainer,
		contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
		outlined = false
	) {
		Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
			Icon(
				imageVector = Icons.Filled.Warning,
				contentDescription = null,
				modifier = Modifier.size(18.dp)
			)
			Text(
				text = stringResource(R.string.generator_small_screen_warning, size.n()),
				style = MaterialTheme.typography.bodySmall,
				modifier = Modifier.padding(start = 8.dp)
			)
		}
	}
}

private enum class InfoTopic(val titleRes: Int, val bodyRes: Int) {
	SIZE(R.string.label_size, R.string.generator_info_size),
	VARIANT(R.string.label_variant, R.string.generator_info_variant),
	DIFFICULTY(R.string.label_difficulty, R.string.generator_info_difficulty)
}

/** One titled option card with its info button - the repeated unit of this screen. */
@Composable
private fun OptionGroup(label: String, onInfo: () -> Unit, content: @Composable () -> Unit) {
	SectionCard(title = null) {
		Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
			Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
			AppIconButton(
				icon = Icons.Filled.Info,
				contentDescription = stringResource(R.string.action_info),
				onClick = onInfo,
				iconSize = 20.dp,
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.size(36.dp)
			)
		}
		content()
	}
}

@Composable
private fun sizeDetail(size: GridSize): String = stringResource(R.string.generator_info_size_detail, size.n(), size.n() * size.n())

@Composable
private fun variantDetail(variant: Variant): String = when (variant) {
	Variant.CLASSIC -> stringResource(R.string.generator_info_variant_classic)
	Variant.CHAOS -> stringResource(R.string.generator_info_variant_chaos)
	else -> stringResource(R.string.generator_info_variant)
}

@Composable
private fun difficultyDetail(difficulty: Difficulty): String =
	if (difficulty.isLisa) stringResource(R.string.generator_info_difficulty_lisa)
	else stringResource(R.string.generator_info_difficulty_tier, difficulty.index())
