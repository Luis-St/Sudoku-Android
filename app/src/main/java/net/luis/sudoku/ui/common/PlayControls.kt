package net.luis.sudoku.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.luis.sudoku.R
import net.luis.sudoku.domain.InputMode
import net.luis.sudoku.ui.theme.LocalAppShapes

/**
 * Pen and pencil as one two-segment switch over the board: a single control with two states, rather than two
 * buttons that happen to sit next to each other.
 *
 * @param penFill the pen segment's fill while it is on - the pen ink's accent under dual ink, the theme's
 *   mode accent otherwise (see `InkColors.accentOf`)
 */
@Composable
fun InputModeSwitch(
	mode: InputMode,
	penFill: Color,
	pencilFill: Color,
	onSelect: (InputMode) -> Unit,
	modifier: Modifier = Modifier
) {
	val shapes = LocalAppShapes.current
	Row(
		modifier = modifier
			.clip(RoundedCornerShape(shapes.controlCorner))
			.background(MaterialTheme.colorScheme.surfaceContainerHigh)
			.padding(4.dp),
		horizontalArrangement = Arrangement.spacedBy(4.dp)
	) {
		ModeSegment(stringResource(R.string.mode_pen), mode == InputMode.PEN, penFill) { onSelect(InputMode.PEN) }
		ModeSegment(stringResource(R.string.mode_pencil), mode == InputMode.PENCIL, pencilFill) { onSelect(InputMode.PENCIL) }
	}
}

@Composable
private fun ModeSegment(label: String, selected: Boolean, fill: Color, onClick: () -> Unit) {
	val shapes = LocalAppShapes.current
	val corner = (shapes.controlCorner - 4.dp).coerceAtLeast(0.dp)
	val ink = if (fill.luminance() > 0.45f) Color(0xFF1A1A1A) else Color.White
	Box(
		modifier = Modifier
			.widthIn(min = 76.dp)
			.heightIn(min = 40.dp)
			.clip(RoundedCornerShape(corner))
			.background(if (selected) fill else Color.Transparent)
			.semantics {
				this.selected = selected
				this.role = Role.Tab
			}
			.clickable(onClick = onClick)
			.padding(horizontal = 14.dp, vertical = 8.dp),
		contentAlignment = Alignment.Center
	) {
		Text(
			label,
			style = MaterialTheme.typography.labelLarge,
			// The off segment stays neutral, dual ink included: a fill colour is picked to carry a label, not to
			// be one, and on a dark track it is barely there.
			color = if (selected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
			maxLines = 1
		)
	}
}

/** The board's clock, in a small tonal pill so it reads as a status rather than as loose text. */
@Composable
fun TimerPill(text: String, modifier: Modifier = Modifier) = StatusPill(text, modifier)

/**
 * A short status over a board: the clock, a duel bank, the lives left in a race.
 *
 * @param active fills the pill in the accent, for the one of several that is currently running
 */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, active: Boolean = false) {
	Box(
		modifier = modifier
			.clip(RoundedCornerShape(LocalAppShapes.current.chipCorner))
			.background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
			.padding(horizontal = 12.dp, vertical = 6.dp)
	) {
		Text(
			text = text,
			style = MaterialTheme.typography.titleSmall,
			color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
		)
	}
}
