package net.luis.sudoku.domain

import net.luis.sudoku.core.GameSession
import net.luis.sudoku.difficulty.Difficulty
import net.luis.sudoku.grid.GridSize
import net.luis.sudoku.grid.Variant
import net.luis.sudoku.key.PuzzleKey

/**
 * Fixed 9x9 boards for the hint tests, so the hint is checked on the same positions every run instead of on
 * whatever the generator produces.
 *
 * Generated once and kept here. A hint is a statement about one position, and a fixture that moved with the
 * generator would stop testing the position a failure was found on. The same puzzles are walked in the Lib's
 * `HintEngineTest`, where they were picked to reach 34 techniques between them, the chains and ALS techniques
 * included.
 */
object HintFixtures {

	/**
	 * The board a hint once explained wrongly: it drew a pointing pair on 9 in box 2 while marking r1c8, which a
	 * different pointing pair, on 2 in box 6, solves.
	 */
	const val REPORTED = "059700000030065018102040570008000600043002000500400300975030062000009030300000890"

	/**
	 * The board of the reported hint loop: an AIC on 3 and 4 (r7c4, r7c1, r7c7, r1c7, r1c4) removes the 3
	 * from r1c4, a technique above [TechniqueCandidates.MAX_LEVEL]. Placed digits are written as givens.
	 */
	const val CHAIN_LOOP = "000010096000760100061052000804607000039104600176500204012075060090006000600001503"

	/** The player's notes on [CHAIN_LOOP] as the screenshot showed them, r1c4 still holding the 3. */
	val CHAIN_LOOP_NOTES: Map<String, String> = mapOf(
		"11" to "2357", "12" to "25", "13" to "3578", "14" to "348", "16" to "38", "17" to "3478",
		"21" to "349", "22" to "48", "23" to "38", "26" to "389", "28" to "25", "29" to "25",
		"31" to "379", "34" to "3489", "37" to "3478", "38" to "3478", "39" to "78",
		"42" to "25", "45" to "23", "47" to "39", "48" to "135", "49" to "159",
		"51" to "25", "55" to "28", "58" to "578", "59" to "578",
		"65" to "389", "66" to "389", "68" to "38",
		"71" to "34", "74" to "38", "77" to "489", "79" to "89",
		"81" to "3457", "83" to "3578", "84" to "238", "85" to "348", "87" to "478", "88" to "12478", "89" to "1278",
		"92" to "48", "93" to "78", "94" to "29", "95" to "49", "98" to "2478"
	)

	val WALKED: List<String> = listOf(
		"000060080100000200040002307504600001009070002020001008097000000050090010000053004",
		"010000000074200500026083000001820003000004020203106040080040000050038069000000007",
		"000015000009000008020070006000900802687200400002000030904700000005000010700020000",
		"080400209905000000070000800000900001800600000000540600760000020100806074000000510",
		"200400000083071400001806007600008700000000001009040500000000630500007100030014000",
		"004800000000960000071500309000001405049006080000700000000000002307000048098000000"
	)

	fun session(givens: String): GameSession = GameSession.fromGivens(
		PuzzleKey.of(GridSize.NINE, Variant.CLASSIC, Difficulty.ONE, 0L),
		IntArray(givens.length) { givens[it] - '0' }
	)

	/** The row-major index of r[row]c[column], both counted from 1 as a player reads them. */
	fun cell(row: Int, column: Int): Int = (row - 1) * 9 + column - 1
}
