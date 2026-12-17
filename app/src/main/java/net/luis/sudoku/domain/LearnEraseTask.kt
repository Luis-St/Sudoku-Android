package net.luis.sudoku.domain

import net.luis.sudoku.solver.CellRole
import net.luis.sudoku.solver.Explanation
import net.luis.sudoku.solver.StepKind
import net.luis.sudoku.solver.Technique

/**
 * The technique level from which an elimination technique is trained by erasing notes instead of by writing a digit.
 *
 * Every learn exercise ships a single placement target, and for a technique that only eliminates that target is the
 * placement its eliminations unlock. Up to level 7 that placement is almost always one single away, so writing it
 * is a fair test of the technique and the exercises keep working exactly as they always have. From level 8 on the
 * walk from the eliminations to the target regularly needs further eliminations, which the player had no way to
 * write down: the exercise asked for a digit the notes on the board did not support. Those exercises ask for what
 * the technique itself concludes instead, the notes it rules out.
 */
const val LEARN_ERASE_FROM_LEVEL = 8

/** Whether exercises of [technique] are solved by erasing the notes it rules out, see [LEARN_ERASE_FROM_LEVEL]. */
fun trainsByErasing(technique: Technique): Boolean =
	!technique.placesDigit() && technique.level() >= LEARN_ERASE_FROM_LEVEL

/**
 * Per cell, the notes the explanation's conclusion rules out, bit `d` for digit `d`.
 *
 * Read from the shipped explanation rather than from a fresh solver run, because the explanation is the argument
 * the walkthrough and the summary draw: the notes the player is asked to erase are exactly the ones struck there.
 * Every bundled exercise carries exactly one elimination step, and none of its notes is a cell's solution.
 */
fun eliminationMarksOf(explanation: Explanation, cellCount: Int = 81): IntArray {
	val marks = IntArray(cellCount)
	for (step in explanation.steps()) {
		if (step.kind() != StepKind.ELIMINATION) {
			continue
		}
		for (cell in step.cells()) {
			if (cell.role() == CellRole.TARGET && cell.cell() in marks.indices) {
				marks[cell.cell()] = marks[cell.cell()] or cell.digits()
			}
		}
	}
	return marks
}

/** Whether every note of [eliminations] is gone from [pencilMarks], and there was at least one to erase. */
fun isEraseComplete(pencilMarks: IntArray, eliminations: IntArray): Boolean =
	eliminations.any { it != 0 } && eliminations.indices.none { index -> pencilMarks[index] and eliminations[index] != 0 }
