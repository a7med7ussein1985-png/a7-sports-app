package com.a7.sports

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** One thing that happened in a match: a goal, a card, a substitution. */
data class GEvent(val kind: Int, val label: String, val minute: String, val player: String, val home: Boolean)

/** A match as the events provider lists it. Names are the provider's own Arabic names. */
data class GGame(
    val id: Long, val compId: Int, val comp: String, val home: String, val away: String,
    val hs: Int?, val asc: Int?, val status: String, val live: Boolean, val started: Boolean, val kickoff: Long
)

/**
 * Match events and today's fixtures from 365scores' public web feed, in Arabic.
 * It is a plain read-only JSON endpoint with no key. Nothing is scraped and no page is parsed:
 * a failure leaves the screen with the cached copy or an honest "not available" line.
 */
object S365 {
    private const val BASE = "https://webws.365scores.com/web"
    private const val Q = "appTypeId=5&langId=27&timezoneName=Africa/Cairo&userCountryId=1&sports=1"
    private const val LIVE_TTL = 60_000L
    private const val IDLE_TTL = 10 * 60_000L

    var games by mutableStateOf<List<GGame>>(emptyList())
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)
    private var last = 0L
    private val eventCache = HashMap<Long, Pair<Long, List<GEvent>>>()
    /** Goals keyed by game id, so a score card can name the scorer without a network call of its own. */
    var goals by mutableStateOf<Map<Long, List<GEvent>>>(emptyMap())

    private fun iso(s: String): Long = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(s.take(19))?.time ?: 0L
    } catch (e: Exception) { 0L }

    private fun parse(body: String): List<GGame> {
        val arr = JSONObject(body).optJSONArray("games") ?: return emptyList()
        val out = mutableListOf<GGame>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val h = o.optJSONObject("homeCompetitor") ?: continue
            val a = o.optJSONObject("awayCompetitor") ?: continue
            val text = o.optString("statusText")
            val hs = if (h.isNull("score")) null else h.optDouble("score").toInt()
            val asc = if (a.isNull("score")) null else a.optDouble("score").toInt()
            val started = hs != null && asc != null
            out += GGame(
                o.optLong("id"), o.optInt("competitionId"), o.optString("competitionDisplayName"),
                h.optString("name"), a.optString("name"), hs, asc, text,
                live365(text, started), started, iso(o.optString("startTime"))
            )
        }
        return out
    }

    private fun parseEvents(body: String): List<GEvent> {
        val root = JSONObject(body)
        val g = root.optJSONObject("game") ?: return emptyList()
        val members = HashMap<Long, String>()
        val mem = g.optJSONArray("members")
        if (mem != null) for (i in 0 until mem.length()) {
            val m = mem.optJSONObject(i) ?: continue
            members[m.optLong("id")] = m.optString("name")
        }
        val homeId = g.optJSONObject("homeCompetitor")?.optLong("id") ?: 0L
        val arr = g.optJSONArray("events") ?: return emptyList()
        val out = mutableListOf<GEvent>()
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val t = e.optJSONObject("eventType") ?: continue
            val kind = t.optInt("id")
            val name = t.optString("name")
            out += GEvent(
                kind, eventLabel(Maps365.eventTypes, kind, name),
                e.optString("gameTimeDisplay"),
                members[e.optLong("playerId")] ?: "",
                e.optLong("competitorId") == homeId
            )
        }
        return out
    }

    suspend fun refresh(force: Boolean = false) {
        if (loading) return
        if (!force && System.currentTimeMillis() - last < 45_000L && games.isNotEmpty()) return
        loading = true
        try {
            withContext(Dispatchers.IO) {
                try {
                    val body = Net.get("$BASE/games/current/?$Q", ttl = LIVE_TTL, key = "s365:current") { it.trimStart().startsWith("{") }
                    val list = parse(body)
                    if (list.isNotEmpty()) { games = list; failed = false; last = System.currentTimeMillis() }
                    else failed = true
                    // name the scorers for the matches in play, so their cards can show who scored
                    val live = games.filter { it.live }.take(6)
                    val g = HashMap(goals)
                    for (m in live) {
                        val ev = events(m.id) ?: continue
                        g[m.id] = ev.filter { it.kind == 1 }
                    }
                    goals = g
                } catch (e: Exception) { failed = games.isEmpty() }
            }
        } finally { loading = false }
    }

    /** Events for one game, cached 60 seconds while it is being played and 10 minutes otherwise. */
    suspend fun events(gameId: Long): List<GEvent>? = withContext(Dispatchers.IO) {
        val g = games.firstOrNull { it.id == gameId }
        val ttl = if (g?.live == true) LIVE_TTL else IDLE_TTL
        eventCache[gameId]?.let { (at, list) -> if (System.currentTimeMillis() - at < ttl) return@withContext list }
        try {
            val body = Net.get("$BASE/game/?$Q&gameId=$gameId", ttl = ttl, key = "s365:game:$gameId") { it.trimStart().startsWith("{") }
            val list = parseEvents(body)
            eventCache[gameId] = System.currentTimeMillis() to list
            list
        } catch (e: Exception) { eventCache[gameId]?.second }
    }


    /** The league table as the provider has it, in Arabic. Empty when the competition has no table yet. */
    fun table(compId: Int): List<StandRow> {
        val body = Net.get("$BASE/standings/?$Q&competitions=$compId&live=false&withSeasons=true", ttl = IDLE_TTL, key = "s365:standings:$compId") { it.trimStart().startsWith("{") }
        val st = JSONObject(body).optJSONArray("standings")?.optJSONObject(0) ?: return emptyList()
        val rows = st.optJSONArray("rows") ?: return emptyList()
        val out = mutableListOf<StandRow>()
        for (i in 0 until rows.length()) {
            val r = rows.optJSONObject(i) ?: continue
            val c = r.optJSONObject("competitor") ?: continue
            out += StandRow(
                i + 1, c.optString("name"), null,
                r.optInt("gamePlayed"), r.optInt("gamesWon"), r.optInt("gamesEven"), r.optInt("gamesLost"),
                r.optDouble("ratio", 0.0).toInt(), r.optDouble("points", 0.0).toInt()
            )
        }
        return out
    }

    /** The competition's scorers table, in Arabic, as the provider ranks it. */
    fun scorers(compId: Int): List<Scorer> {
        val body = Net.get("$BASE/stats/?$Q&competitions=$compId", ttl = IDLE_TTL, key = "s365:stats:$compId") { it.trimStart().startsWith("{") }
        val tables = JSONObject(body).optJSONObject("stats")?.optJSONObject("athletesStats")?.optJSONArray("tables") ?: return emptyList()
        val rows = tables.optJSONObject(0)?.optJSONArray("rows") ?: return emptyList()
        val out = mutableListOf<Scorer>()
        for (i in 0 until rows.length()) {
            val r = rows.optJSONObject(i) ?: continue
            val name = r.optJSONObject("entity")?.optString("name") ?: continue
            val goals = r.optJSONArray("stats")?.optJSONObject(0)?.optString("value")?.toIntOrNull() ?: 0
            out += Scorer(name, "", goals, null, null)
        }
        return out
    }

    fun liveGames(): List<GGame> = games.filter { it.live }

    /** The provider's game for one of our matches, matched on the club names in the hand-kept map. */
    fun gameFor(m: Match): GGame? = games.firstOrNull { g ->
        sameClub(g.home, m.home) && sameClub(g.away, m.away)
    }

    private fun sameClub(providerName: String, ourName: String): Boolean {
        val mapped = Maps365.teams[providerName] ?: providerName
        return normTeam(mapped) == normTeam(ourName)
    }

    /** The last goal in one of our matches, for the scorer line on the card. */
    fun lastGoal(m: Match): GEvent? {
        val g = gameFor(m) ?: return null
        return (goals[g.id] ?: emptyList()).lastOrNull()
    }
}

/** Hand-maintained maps: club names, event labels and the Kora Plus numbers. One JSON file each. */
object Maps365 {
    var teams: Map<String, String> = emptyMap()
    var eventTypes: Map<String, String> = emptyMap()
    var koraShape: String = "https://koraplus.com/matches?competitionId={id}"
    var koraFallback: String = "https://koraplus.com/matches"
    var koraComps: Map<String, Int> = emptyMap()
    var koraNames: Map<String, Int> = emptyMap()
    var koraTeamShape: String = "https://koraplus.com/team/{id}/x"
    var koraTeams: Map<String, Int> = emptyMap()
    private var loaded = false

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        teams = read(c, "match_teams.json")?.optJSONObject("teams")?.let { o -> o.keys().asSequence().associateWith { o.optString(it) } } ?: emptyMap()
        eventTypes = read(c, "event_types.json")?.optJSONObject("types")?.let { o -> o.keys().asSequence().associateWith { o.optString(it) } } ?: emptyMap()
        read(c, "koraplus.json")?.let { o ->
            koraShape = o.optString("shape", koraShape)
            koraFallback = o.optString("fallback", koraFallback)
            o.optJSONObject("competitions")?.let { k -> koraComps = k.keys().asSequence().associateWith { k.optInt(it) } }
            o.optJSONObject("names")?.let { k -> koraNames = k.keys().asSequence().associateWith { k.optInt(it) } }
            o.optJSONObject("teams")?.let { k -> koraTeams = k.keys().asSequence().associateWith { k.optInt(it) } }
            koraTeamShape = o.optString("teamShape", koraTeamShape)
        }
    }

    private fun read(c: Context, name: String): JSONObject? = try {
        JSONObject(c.assets.open(name).bufferedReader().use { it.readText() })
    } catch (e: Exception) { null }

    /** The Kora Plus link for a competition code or name, or the general matches page when there is no mapping. */
    fun koraFor(compCode: String, compName: String): String {
        val id = koraComps[compCode] ?: koraNames.entries.firstOrNull { compName.contains(it.key) }?.value
        return koraUrl(koraShape, koraFallback, id)
    }

    /** The Kora Plus page for one club, or null when that club has no number yet. */
    fun koraTeamFor(ourName: String): String? {
        val id = koraTeams.entries.firstOrNull { normTeam(it.key) == normTeam(ourName) }?.value ?: return null
        return koraUrl(koraTeamShape, koraFallback, id)
    }
}

/**
 * The addresses of individual matches on Kora Plus, read from their matches listing at most once every 10 minutes.
 * Their match pages are never read: only the listing, and only for the link. When the page changes shape the map comes
 * back empty and callers fall back to the competition link.
 */
object KoraIndex {
    private const val LISTING = "https://koraplus.com/matches"
    private const val TTL = 10 * 60_000L
    var pairs by mutableStateOf<Map<String, String>>(emptyMap())
    private var last = 0L

    suspend fun refresh(force: Boolean = false) {
        if (!force && System.currentTimeMillis() - last < TTL && pairs.isNotEmpty()) return
        withContext(Dispatchers.IO) {
            try {
                val html = Net.get(LISTING, ttl = TTL, key = "kora:matches") { it.contains("team-name") || it.contains("matchdetails") }
                val p = koraPairs(html)
                if (p.isNotEmpty()) { pairs = p; last = System.currentTimeMillis() }
            } catch (e: Exception) { }
        }
    }

    /** The match page for a pair of Arabic club names, either way round, or null when it is not in the listing. */
    fun linkFor(home: String, away: String): String? =
        pairs[normTeam(home) + "|" + normTeam(away)] ?: pairs[normTeam(away) + "|" + normTeam(home)]
}
