package net.luis.sudoku.domain

import net.luis.sudoku.learn.LearnAsset
import net.luis.sudoku.learn.LearnPuzzle
import net.luis.sudoku.learn.LearnTechniques
import net.luis.sudoku.solver.Technique
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Covers [trainsByErasing], [eliminationMarksOf] and [isEraseComplete], against every shipped position.
 *
 * The level split is the owner's: levels 4 to 7 keep being solved by a digit, so the split is pinned here, and
 * every erase exercise has to be one the player can actually finish, which the bundled assets are checked for.
 */
class LearnEraseTaskTest {

	private val positions: List<Pair<String, LearnPuzzle>> = LearnTechniques.taught().flatMap { technique ->
		val asset = LearnAsset.read(File("src/main/assets/learn/${LearnAsset.fileNameOf(technique)}").readText())
		asset.exercises().mapIndexed { index, puzzle -> "$technique exercise ${index + 1}" to puzzle }
	}

	@Test
	fun `placing techniques and levels 4 to 7 keep the digit`() {
		for (technique in LearnTechniques.taught()) {
			if (technique.placesDigit() || technique.level() < 8) {
				assertFalse("$technique must stay a digit exercise", trainsByErasing(technique))
			}
		}
		assertFalse(trainsByErasing(Technique.POINTING))
		assertFalse(trainsByErasing(Technique.X_WING))
		assertFalse(trainsByErasing(Technique.TWO_STRING_KITE))
		assertFalse(trainsByErasing(Technique.BUG_PLUS_ONE))
	}

	@Test
	fun `elimination techniques from level 8 are erase exercises`() {
		assertTrue(trainsByErasing(Technique.SWORDFISH))
		assertTrue(trainsByErasing(Technique.XY_WING))
		assertTrue(trainsByErasing(Technique.AIC))
		assertTrue(trainsByErasing(Technique.ALS_CHAIN))
		assertEquals(26, LearnTechniques.taught().count { trainsByErasing(it) })
	}

	@Test
	fun `every erase exercise rules out shipped notes and never a solution`() {
		val failures = mutableListOf<String>()
		for ((label, puzzle) in this.positions) {
			if (!trainsByErasing(puzzle.technique())) {
				continue
			}
			val eliminations = eliminationMarksOf(puzzle.explanation())
			val pencil = puzzle.pencilMarks()
			val solution = puzzle.solution()
			if (eliminations.all { it == 0 }) {
				failures += "$label rules nothing out"
			}
			for (cell in eliminations.indices) {
				if (eliminations[cell] and pencil[cell].inv() != 0) {
					failures += "$label rules out a note cell $cell does not have"
				}
				if (eliminations[cell] and (1 shl solution[cell]) != 0) {
					failures += "$label rules out the solution of cell $cell"
				}
			}
		}
		assertTrue("${failures.size} failures:\n" + failures.joinToString("\n"), failures.isEmpty())
	}

	@Test
	fun `erasing every ruled out note completes the exercise and nothing less does`() {
		val (_, puzzle) = this.positions.first { trainsByErasing(it.second.technique()) }
		val eliminations = eliminationMarksOf(puzzle.explanation())
		val marks = puzzle.pencilMarks()
		assertFalse(isEraseComplete(marks, eliminations))

		val ruledOut = eliminations.indices.flatMap { cell -> (1..9).filter { eliminations[cell] and (1 shl it) != 0 }.map { cell to it } }
		for ((index, note) in ruledOut.withIndex()) {
			marks[note.first] = marks[note.first] and (1 shl note.second).inv()
			assertEquals(index == ruledOut.lastIndex, isEraseComplete(marks, eliminations))
		}
	}

	@Test
	fun `nothing to erase is never complete`() {
		assertFalse(isEraseComplete(IntArray(81), IntArray(81)))
	}
}
