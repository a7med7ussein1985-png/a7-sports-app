package com.a7.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PureTest {
    @Test
    fun newerVersionIsDetected() {
        assertTrue(isNewer("v1.2", "1.1"))
        assertTrue(isNewer("2.0", "1.9.9"))
        assertFalse(isNewer("1.0", "1.0"))
        assertFalse(isNewer("v1.0", "1.0.1"))
        assertTrue(isNewer("1.0.1", "1.0"))
    }

    @Test
    fun csvFieldQuotesOnlyWhenNeeded() {
        assertEquals("Arsenal", csvField("Arsenal"))
        assertEquals("\"Hello, FC\"", csvField("Hello, FC"))
        assertEquals("\"Say \"\"hi\"\"\"", csvField("Say \"hi\""))
    }

    @Test
    fun standingsCsvHasHeaderAndQuotedTeam() {
        val rows = listOf(StandRow(1, "Hello, FC", null, 2, 2, 0, 0, 3, 6))
        val lines = standingsCsv(rows).split("\n")
        assertEquals("Pos,Team,Played,Won,Drawn,Lost,GD,Points", lines[0])
        assertEquals("1,\"Hello, FC\",2,2,0,0,3,6", lines[1])
    }

    @Test
    fun newsCategoryFindsTopics() {
        assertEquals("transfer", newsCategory("Club sign new striker"))
        assertEquals("injury", newsCategory("Star ruled out for weeks"))
        assertEquals("match", newsCategory("Match report and highlights"))
        assertNull(newsCategory("Weather update for fans"))
    }

    @Test fun mentionsTeamFindsFollowedName() {
        assertTrue(mentionsTeam("Arsenal win again", listOf("Arsenal")))
        assertTrue(mentionsTeam("ARSENAL win again", listOf("arsenal")))
        assertFalse(mentionsTeam("Chelsea draw", listOf("Arsenal")))
        assertFalse(mentionsTeam("Ab news", listOf("ab")))
        assertFalse(mentionsTeam("anything", emptyList()))
    }

    @Test
    fun globalLeaguesComeFirstInFanOrder() {
        assertEquals(0, competitionRank("Premier League"))
        assertTrue(competitionRank("Primera Division") < competitionRank("Serie A"))
        assertTrue(competitionRank("Serie A") < competitionRank("Bundesliga"))
        assertTrue(competitionRank("Bundesliga") < competitionRank("Ligue 1"))
    }

    @Test
    fun egyptianLeagueSitsWithTheLocalOnesNotTheGlobalList() {
        assertTrue(isLocalComp("Egyptian Premier League"))
        assertTrue(competitionRank("Egyptian Premier League") >= 100)
        assertTrue(competitionRank("Premier League") < competitionRank("Egyptian Premier League"))
        assertTrue(competitionRank("Saudi Pro League") >= 100)
        assertTrue(isLocalComp("CAF Champions League"))
        assertFalse(isLocalComp("Premier League"))
    }

    @Test
    fun orderedCompsPutsGlobalThenLocalThenUnknown() {
        val out = orderedComps(listOf("Saudi Pro League", "Premier League", "Egyptian Premier League", "Serie A"))
        assertEquals(listOf("Premier League", "Serie A", "Egyptian Premier League", "Saudi Pro League"), out)
    }

    @Test fun cache_trim_only_drops_old_files() {
        val now = 1_000_000_000_000L
        val day = 24L * 60 * 60 * 1000
        assertTrue(isStale(now - 10 * day, now, 7 * day))
        assertFalse(isStale(now - 2 * day, now, 7 * day))
        assertFalse(isStale(0L, now, 7 * day))
    }

    @Test fun start_tab_falls_back_home() {
        assertEquals(2, startTab(2, 5))
        assertEquals(0, startTab(9, 5))
        assertEquals(0, startTab(-1, 5))
    }

    @Test fun live_only_while_the_match_is_being_played() {
        assertTrue(live365("الشوط الثاني", true))
        assertTrue(live365("الشوط الأول", true))
        assertFalse(live365("انتهت", true))
        assertFalse(live365("تأجلت", true))
        assertFalse(live365("الشوط الثاني", false))
        assertFalse(live365("", true))
    }

    @Test fun substitution_is_arabic_not_the_provider_english() {
        val dict = mapOf("1000" to "تبديل", "1" to "هدف")
        assertEquals("تبديل", eventLabel(dict, 1000, "Substitution"))
        assertEquals("هدف", eventLabel(dict, 1, "هدف"))
        assertEquals("بطاقة حمراء", eventLabel(dict, 3, "بطاقة حمراء"))
    }

    @Test fun kora_link_falls_back_when_there_is_no_number() {
        val shape = "https://koraplus.com/matches?competitionId={id}"
        val fallback = "https://koraplus.com/matches"
        assertEquals("https://koraplus.com/matches?competitionId=215", koraUrl(shape, fallback, 215))
        assertEquals(fallback, koraUrl(shape, fallback, null))
        assertEquals(fallback, koraUrl(shape, fallback, 0))
    }

    @Test fun club_names_match_across_the_two_sources() {
        assertEquals(normTeam("Al Ahly"), normTeam("al ahly"))
        assertEquals(normTeam("Pyramids FC"), normTeam("Pyramids"))
        assertTrue(normTeam("Zamalek SC") != normTeam("Al Ahly"))
    }

    @Test fun kora_listing_reader_is_forgiving() {
        val html = "<article class=\"match\" data-is-live=\"0\"><div class=\"team\"><div class=\"team-name\">غزل المحلة</div></div>" +
            "<a class=\"center-block\" href=\"/matchdetails/200901077/x\"><span class=\"score\">1</span></a>" +
            "<div class=\"team\"><div class=\"team-name\">الأهلي</div></div></article>"
        val p = koraPairs(html)
        assertEquals(1, p.size)
        assertEquals("https://koraplus.com/matchdetails/200901077/x", p[normTeam("غزل المحلة") + "|" + normTeam("الأهلي")])
        assertTrue(koraPairs("<html>changed shape</html>").isEmpty())
    }

    @Test fun arabic_names_cover_the_egyptian_clubs() {
        assertEquals("غزل المحلة", Names.team("Ghazl El Mahalla", true))
        assertEquals("الأهلي", Names.team("Al Ahly", true))
        assertEquals("بلدية المحلة", Names.team("Baladeyet El Mahalla", true))
        assertEquals("Real Madrid", Names.team("Real Madrid", false))
        assertEquals("Some Unmapped Club", Names.team("Some Unmapped Club", true))
    }

    @Test fun table_zones_are_named_and_bounded() {
        assertEquals(Zone.TITLE, zoneOf(1, 20))
        assertEquals(Zone.TITLE, zoneOf(4, 20))
        assertEquals(Zone.MIDDLE, zoneOf(10, 20))
        assertEquals(Zone.RELEGATION, zoneOf(18, 20))
        assertEquals(Zone.NONE, zoneOf(1, 5))
    }

    @Test fun the_same_headline_from_two_sources_appears_once() {
        val a = NewsItem("Al Ahly win the derby!", "https://a.example/1", "", null)
        val b = NewsItem("al ahly win the derby", "https://b.example/2", "", null)
        val c = NewsItem("Zamalek sign a new keeper", "https://c.example/3", "", null)
        val out = dedupeNews(listOf(a, b, c))
        assertEquals(2, out.size)
        assertEquals("https://a.example/1", out[0].link)
    }

    @Test fun last_five_reads_results_newest_first() {
        fun m(id: Long, hs: Int?, as_: Int?, day: Int) = Match(id, java.util.Date(1_700_000_000_000L + day * 86_400_000L), "FINISHED",
            1, 2, "PL", "Premier League", null, "Al Ahly", null, "Zamalek", null, hs, as_)
        val list = listOf(m(1, 2, 1, 1), m(2, 0, 0, 2), m(3, 1, 3, 3), m(4, 5, 0, 4), m(5, 1, 1, 5), m(6, 9, 9, 6))
        // newest first: the sixth match is dropped, so the oldest kept is day 2
        assertEquals(listOf('D', 'D', 'W', 'L', 'D'), lastFive("Al Ahly", list))
        assertEquals(emptyList<Char>(), lastFive("Unknown Club", list))
    }
}
