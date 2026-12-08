package net.luis.sudoku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionRulesTest {

	@Test
	fun newerServerIsAnnounced() {
		assertTrue(AppVersionRules.shouldAnnounce("2.3.2", "2.4.0", null))
	}

	@Test
	fun sameOrOlderServerIsNotAnnounced() {
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", "2.3.2", null))
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", "2.3.1", null))
	}

	@Test
	fun versionIsAnnouncedOnlyOnce() {
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", "2.4.0", "2.4.0"))
		assertTrue(AppVersionRules.shouldAnnounce("2.3.2", "2.5.0", "2.4.0"))
	}

	@Test
	fun rolledBackServerDoesNotReannounce() {
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", "2.4.0", "2.5.0"))
	}

	@Test
	fun comparesNumericallyNotLexically() {
		assertTrue(AppVersionRules.shouldAnnounce("2.9.0", "2.10.0", null))
	}

	@Test
	fun unparseableVersionsAnnounceNothing() {
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", "unknown", null))
		assertFalse(AppVersionRules.shouldAnnounce("2.3.2", null, null))
		assertTrue(AppVersionRules.shouldAnnounce("2.3.2", "2.4.0", "garbage"))
	}

	@Test
	fun parseHandlesSuffixesAndMissingParts() {
		assertEquals(listOf(2, 4, 0), AppVersionRules.parse("v2.4.0-beta"))
		assertNull(AppVersionRules.parse(""))
		assertEquals(0, AppVersionRules.compare(listOf(2, 4), listOf(2, 4, 0)))
	}
}
