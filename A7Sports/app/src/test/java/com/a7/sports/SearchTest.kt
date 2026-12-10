package com.a7.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** The local search must work from what is already on the phone, so these tests run with plain lists and no network. */
class SearchTest {
    private val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    private fun match(id: Long, home: String, away: String, comp: String, homeId: Int = 10, awayId: Int = 11): Match =
        Match(id, iso.parse("2026-12-10T15:00:00Z") as Date, "TIMED", homeId, awayId, "PL", comp, null,
            home, null, away, null, null, null)

    private val matches = listOf(
        match(1L, "Arsenal", "Chelsea", "Premier League"),
        match(2L, "Al Ahly", "Zamalek", "Egyptian Premier League", 20, 21)
    )

    @Test
    fun findsATeamByItsEnglishName() {
        val r = localSearch("arsenal", matches, emptyList(), false)
        assertEquals(1, r.teams.size)
        assertEquals(10, r.teams[0].id)
        assertEquals("Arsenal", r.teams[0].name)
    }

    @Test
    fun findsAMatchByItsCompetition() {
        val r = localSearch("egyptian", matches, emptyList(), false)
        assertEquals(1, r.matches.size)
        assertEquals(2L, r.matches[0].id)
    }

    @Test
    fun findsAPlayerFromTheCachedScorers() {
        val players = listOf(PlayerHit("Mohamed Salah", "Liverpool"), PlayerHit("Erling Haaland", "Man City"))
        val r = localSearch("salah", emptyList(), players, false)
        assertEquals(1, r.players.size)
        assertEquals("Mohamed Salah", r.players[0].name)
    }

    @Test
    fun findsTheSameTeamWhileReadingArabic() {
        val r = localSearch("ahly", matches, emptyList(), true)
        assertTrue(r.teams.isNotEmpty())
        assertEquals(20, r.teams[0].id)
    }

    @Test
    fun blankOrMissingQueryGivesNothing() {
        assertTrue(localSearch("   ", matches, emptyList(), false).isEmpty)
        assertTrue(localSearch("barcelona", matches, emptyList(), false).isEmpty)
        assertFalse(localSearch("zamalek", matches, emptyList(), false).isEmpty)
    }

    @Test
    fun resultsAreNotDuplicated() {
        val r = localSearch("premier", matches, emptyList(), false)
        assertEquals(2, r.matches.size)
        assertTrue(r.teams.isEmpty())
    }
}
