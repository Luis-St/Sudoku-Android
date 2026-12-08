package net.luis.sudoku.ui.learn

import androidx.compose.ui.graphics.Color
import net.luis.sudoku.domain.DiagramTone
import net.luis.sudoku.ui.theme.BoardPalette

/**
 * The colours a technique's diagram is drawn in, on the lesson board and in a hint on the play board alike.
 *
 * Five fills rather than one per role (see [DiagramTone]). Four come from the board theme
 * ([net.luis.sudoku.ui.theme.DiagramFills]), and the fifth is the theme's conflict colour. In Classic they are:
 *
 * - the pattern is the pale blue the lesson board has always drawn a cover set in;
 * - the second set is the orange of a wing's pivot, the warm half against the cool one;
 * - what only supports the argument is the lesson's receding grey;
 * - a cell losing a candidate is the board's own conflict red, the colour of "this cannot be";
 * - the solved cell is the green the lesson has always drawn an assumed-true link in.
 *
 * The lines are the board's accent ([BoardPalette.tintHighlight]) and a struck candidate its error red, both
 * read straight from the palette.
 */
object LearnRoleColors {

	/** The fill for [tone], from the board theme in scope. */
	fun of(tone: DiagramTone, palette: BoardPalette): Color = when (tone) {
		DiagramTone.PATTERN -> palette.diagram.pattern
		DiagramTone.SECONDARY -> palette.diagram.secondary
		DiagramTone.CONTEXT -> palette.diagram.context
		DiagramTone.TARGET -> palette.diagram.target
		DiagramTone.ELIMINATED -> palette.conflict
	}

	/**
	 * The ink a digit standing on a coloured cell is written in.
	 *
	 * A fill replaces the board's background under the glyph, and the board's inks are chosen against that
	 * background and nothing else. One ink per mode, held against every fill in that mode, is what keeps a
	 * lesson readable on all of them.
	 */
	fun inkOn(palette: BoardPalette): Color = palette.given

	/** The outline a focused row, column or region is drawn with. */
	fun unitOutline(palette: BoardPalette): Color = palette.tintHighlight
}
