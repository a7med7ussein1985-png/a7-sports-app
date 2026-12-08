package com.a7.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseTest {
    private val sample = """
        {"matches":[
          {"id":123,"utcDate":"2026-12-10T15:00:00Z","status":"FINISHED",
           "competition":{"code":"PL","name":"Premier League","emblem":null},
           "homeTeam":{"id":57,"name":"Arsenal FC","shortName":"Arsenal","crest":"https://example.com/a.png"},
           "awayTeam":{"id":61,"name":"Chelsea FC","shortName":"Chelsea","crest":null},
           "score":{"fullTime":{"home":2,"away":1}}},
          {"id":124,"utcDate":"2026-12-11T18:30:00Z","status":"TIMED",
           "competition":{"code":"PL","name":"Premier League","emblem":null},
           "homeTeam":{"id":65,"name":"Manchester City FC","shortName":"Man City","crest":null},
           "awayTeam":{"id":66,"name":"Manchester United FC","shortName":"Man Utd","crest":null},
           "score":{"fullTime":{"home":null,"away":null}}}
        ]}
    """.trimIndent()

    @Test
    fun parsesMatchesInKickoffOrder() {
        val list = Api.parseMatches(sample)
        assertEquals(2, list.size)
        assertEquals(123L, list[0].id)
        assertEquals(57, list[0].homeId)
        assertEquals(61, list[0].awayId)
        assertEquals("Arsenal", list[0].home)
        assertEquals("Chelsea", list[0].away)
        assertEquals(2, list[0].homeScore)
        assertEquals(1, list[0].awayScore)
        assertEquals("PL", list[0].compCode)
        assertEquals("FINISHED", list[0].status)
    }

    @Test
    fun missingScoresStayNull() {
        val list = Api.parseMatches(sample)
        assertNull(list[1].homeScore)
        assertNull(list[1].awayScore)
        assertEquals("TIMED", list[1].status)
    }
}
