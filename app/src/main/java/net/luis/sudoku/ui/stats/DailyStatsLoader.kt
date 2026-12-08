package net.luis.sudoku.ui.stats

import kotlinx.coroutines.CancellationException
import net.luis.sudoku.data.remote.ApiClient
import net.luis.sudoku.data.remote.dto.StatsEntryResponse

/**
 * Reads a player's daily puzzle statistics for the stats screen and a profile.
 *
 * Every failure is silent and reads as "nothing to show": the section is extra, a server older than the
 * route answers 404, and the top bar's warning is already the app's one report of an unreachable server.
 */
object DailyStatsLoader {

	suspend fun load(apiClient: ApiClient, baseUrl: String, token: String, playerId: String): List<StatsEntryResponse> =
		try {
			apiClient.playerDailyStats(baseUrl, token, playerId).filter { it.gamesPlayed > 0 }
		} catch (e: CancellationException) {
			throw e
		} catch (e: Exception) {
			emptyList()
		}
}
