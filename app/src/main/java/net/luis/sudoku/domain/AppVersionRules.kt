package net.luis.sudoku.domain

/**
 * Whether the server's build is a client release this device has not been told about yet.
 *
 * It rests on the rule that every client release bumps the server to the same number, so the version
 * `GET /health` reports is also the newest client there is. A server ahead of the installed app therefore
 * means an update exists.
 *
 * Pure and separate from the request, because the comparison is the part that can be wrong: a string
 * compare would put 2.10.0 before 2.9.0.
 */
object AppVersionRules {

	/**
	 * `true` when [server] is newer than both the [installed] app and the [lastAnnounced] version.
	 *
	 * Newer than the last announced one rather than merely different from it, so a server that is rolled
	 * back to an older build never brings an already dismissed version back. Anything unparseable, such as
	 * the server's `unknown` fallback, announces nothing: a question the app cannot answer is not worth a
	 * popup.
	 */
	fun shouldAnnounce(installed: String, server: String?, lastAnnounced: String?): Boolean {
		val serverVersion = parse(server) ?: return false
		val installedVersion = parse(installed) ?: return false
		if (compare(serverVersion, installedVersion) <= 0) return false
		val announced = parse(lastAnnounced) ?: return true
		return compare(serverVersion, announced) > 0
	}

	/**
	 * The numeric parts of `x.y.z`, read up to the first non-numeric suffix (`2.4.0-beta` is `2.4.0`).
	 *
	 * @return `null` for anything without at least one leading number
	 */
	fun parse(version: String?): List<Int>? {
		val core = version?.trim()?.removePrefix("v")?.substringBefore('-')?.substringBefore('+') ?: return null
		val parts = core.split('.').map { it.toIntOrNull() ?: return null }
		return parts.takeIf { it.isNotEmpty() }
	}

	/** Part by part, a missing part counting as zero, so 2.4 and 2.4.0 are the same version. */
	fun compare(a: List<Int>, b: List<Int>): Int {
		for (i in 0 until maxOf(a.size, b.size)) {
			val result = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
			if (result != 0) return result
		}
		return 0
	}
}
