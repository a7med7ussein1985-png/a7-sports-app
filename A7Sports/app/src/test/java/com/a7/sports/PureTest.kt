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
}
