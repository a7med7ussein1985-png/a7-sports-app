package com.a7.sports

/**
 * Local search. Everything here works on data the phone already holds: the fixtures loaded by the app, the team names
 * that come with them, and the scorer tables already saved in the disk cache. No function in this file makes a network
 * call, so search keeps working offline and costs no data.
 */

/** One team row in the results. */
data class TeamHit(val id: Int, val name: String)

/** One player row in the results. [team] may be blank when the source did not name the club. */
data class PlayerHit(val name: String, val team: String)

data class SearchResults(
    val teams: List<TeamHit> = emptyList(),
    val players: List<PlayerHit> = emptyList(),
    val matches: List<Match> = emptyList()
) {
    val isEmpty: Boolean get() = teams.isEmpty() && players.isEmpty() && matches.isEmpty()
}

/** True when [q] is contained in any of [texts], ignoring case and surrounding spaces. */
fun hit(q: String, vararg texts: String): Boolean {
    val k = q.trim().lowercase()
    if (k.isEmpty()) return false
    return texts.any { it.lowercase().contains(k) }
}

/**
 * Searches teams, players and matches already on the device.
 * [all] is the match list the screens already hold, [players] comes from the cached scorer tables, and [ar] is the
 * language the member is reading in, so both the Arabic and the English team names are matched either way.
 */
fun localSearch(q: String, all: List<Match>, players: List<PlayerHit>, ar: Boolean, limit: Int = 40): SearchResults {
    if (q.isBlank()) return SearchResults()
    val teams = LinkedHashMap<Int, String>()
    for (m in all) {
        if (m.homeId != 0 && hit(q, m.home, Names.team(m.home, ar), Names.team(m.home, !ar))) teams.putIfAbsent(m.homeId, m.home)
        if (m.awayId != 0 && hit(q, m.away, Names.team(m.away, ar), Names.team(m.away, !ar))) teams.putIfAbsent(m.awayId, m.away)
    }
    val teamHits = teams.entries.take(limit).map { TeamHit(it.key, it.value) }
    val playerHits = players
        .filter { hit(q, it.name, it.team) }
        .distinctBy { it.name + "|" + it.team }
        .take(limit)
    val matchHits = all.filter { m ->
        hit(q, m.home, m.away, Names.team(m.home, ar), Names.team(m.away, ar), m.compName, compLabel(m, ar), m.venue ?: "")
    }.take(limit)
    return SearchResults(teamHits, playerHits, matchHits)
}
