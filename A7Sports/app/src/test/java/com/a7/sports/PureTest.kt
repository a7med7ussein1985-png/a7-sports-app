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
}
