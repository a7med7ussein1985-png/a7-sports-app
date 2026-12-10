package com.a7.sports

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

data class Match(
    val id: Long, val kickoff: Date, val status: String, val homeId: Int, val awayId: Int,
    val compCode: String, val compName: String, val compLogo: String?,
    val home: String, val homeLogo: String?, val away: String, val awayLogo: String?,
    val homeScore: Int?, val awayScore: Int?,
    val venue: String? = null, val round: Int? = null
)
data class NewsItem(val title: String, val link: String, val date: String, val image: String?, val source: String = "")
data class StandRow(val pos: Int, val team: String, val crest: String?, val played: Int, val won: Int, val draw: Int, val lost: Int, val gd: Int, val pts: Int)
data class Scorer(val name: String, val team: String, val goals: Int, val assists: Int?, val pens: Int?)
data class Detail(val venue: String?, val matchday: Int?, val stage: String?, val referee: String?)

/** Disk cache so screens open instantly and keep working when a source is down. */
object Net {
    private var dir: File? = null
    @Volatile var lastWasNetwork = false
    fun init(c: Context) { dir = File(c.cacheDir, "net").apply { mkdirs() } }
    private fun f(key: String) = File(dir ?: File("/tmp"), Integer.toHexString(key.hashCode()) + ".txt")
    fun peek(key: String): String? = try { f(key).takeIf { it.exists() }?.readText() } catch (e: Exception) { null }
    fun clear() { dir?.listFiles()?.forEach { it.delete() } }

    /** Drops cache files older than [maxAgeMs] so the folder cannot grow without limit on a small phone. */
    fun trim(maxAgeMs: Long = 7L * 24 * 60 * 60 * 1000) {
        val now = System.currentTimeMillis()
        try { dir?.listFiles()?.forEach { f -> if (isStale(f.lastModified(), now, maxAgeMs)) f.delete() } } catch (e: Exception) { }
    }

    fun get(url: String, headers: Map<String, String> = emptyMap(), ttl: Long = 0, key: String = url, ok: (String) -> Boolean = { true }): String {
        val file = f(key)
        lastWasNetwork = false
        if (ttl > 0 && file.exists() && System.currentTimeMillis() - file.lastModified() < ttl) return file.readText()
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 10000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) A7Sports")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            val body = c.inputStream.bufferedReader().use { it.readText() }
            lastWasNetwork = true
            if (!ok(body)) throw IllegalStateException("bad body")
            try { file.writeText(body) } catch (_: Exception) {}
            return body
        } catch (e: Exception) {
            if (file.exists()) return file.readText()
            throw e
        }
    }
}

object Config {
    const val fdBase = "https://api.football-data.org/v4"
    /**
     * Set this to the deployed proxy Worker's base once it exists, e.g. "https://a7-sports-proxy.example.workers.dev/v4".
     * While it is blank the app talks to the provider directly and needs its own key; when it is set the app sends no
     * key at all, because the Worker holds it on the server.
     */
    const val workerBase = "https://a7-sports-proxy.ahmedhusseincfc.workers.dev/v4"
    val base: String get() = if (workerBase.isNotBlank()) workerBase else fdBase
}

/**
 * The football-data.org token in use. Nothing is shipped in the public build: CI builds with no key at all, so the APK
 * on the download link carries no credential. A key can come from two places, in this order: the member's own token
 * typed in Settings, stored on the phone only, or a local build that passes -PFOOTBALL_DATA_KEY. With neither, the app
 * makes no football-data call and shows what it already has, rather than failing or inventing anything.
 */
object Fd {
    var key by mutableStateOf(BuildConfig.FD_KEY)
    /** True when the proxy Worker carries the key, so no key is needed on the phone. */
    val viaWorker: Boolean get() = Config.workerBase.isNotBlank()
    val hasKey: Boolean get() = viaWorker || key.isNotBlank()
    fun resolve(c: Context) { key = S.fdKey(c).trim().ifBlank { BuildConfig.FD_KEY } }
}

object Api {
    private fun fd(path: String, ttl: Long, key: String = path): String {
        if (!Fd.hasKey) throw IllegalStateException("no football-data key on this build or phone")
        // Through the Worker the app sends no credential of its own: the Worker adds the key server-side.
        val headers = if (Fd.viaWorker) emptyMap() else mapOf("X-Auth-Token" to Fd.key)
        return Net.get(Config.base + path, headers, ttl, "fd:$key") { it.trimStart().startsWith("{") }
    }

    /** Optional text field: JSON null or blank becomes null (optString would give the word "null"). */
    private fun nullableStr(o: JSONObject, k: String): String? = if (o.isNull(k)) null else o.optString(k).ifBlank { null }

    fun parseMatches(body: String): List<Match> {
        val arr = JSONObject(body).getJSONArray("matches")
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return (0 until arr.length()).map { i ->
            val m = arr.getJSONObject(i)
            val comp = m.getJSONObject("competition")
            val h = m.getJSONObject("homeTeam"); val a = m.getJSONObject("awayTeam")
            val ft = m.getJSONObject("score").getJSONObject("fullTime")
            Match(
                m.getLong("id"), iso.parse(m.getString("utcDate"))!!, m.getString("status"),
                h.optInt("id", 0), a.optInt("id", 0),
                comp.optString("code"), comp.getString("name"), nullableStr(comp, "emblem"),
                h.optString("shortName", h.optString("name")), nullableStr(h, "crest"),
                a.optString("shortName", a.optString("name")), nullableStr(a, "crest"),
                if (ft.isNull("home")) null else ft.getInt("home"),
                if (ft.isNull("away")) null else ft.getInt("away")
            )
        }.sortedBy { it.kickoff }
    }

    fun matchesUrl(): String {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val a = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val b = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { add(Calendar.DAY_OF_YEAR, 8) }
        return "/matches?dateFrom=${f.format(a.time)}&dateTo=${f.format(b.time)}"
    }
    fun matchesCached(): List<Match>? = Net.peek("fd:fd_matches")?.let { try { parseMatches(it) } catch (e: Exception) { null } }
    fun matchesFresh(): List<Match> = parseMatches(fd(matchesUrl(), 45_000, "fd_matches"))

    private fun parseStandings(body: String): List<StandRow> {
        val st = JSONObject(body).getJSONArray("standings")
        if (st.length() == 0) return emptyList()
        val t = st.getJSONObject(0).getJSONArray("table")
        return (0 until t.length()).map { i ->
            val r = t.getJSONObject(i); val tm = r.getJSONObject("team")
            StandRow(r.getInt("position"), tm.optString("shortName", tm.optString("name")), tm.optString("crest").ifBlank { null },
                r.getInt("playedGames"), r.getInt("won"), r.getInt("draw"), r.getInt("lost"), r.getInt("goalDifference"), r.getInt("points"))
        }
    }
    fun standingsCached(code: String) = Net.peek("fd:st_$code")?.let { try { parseStandings(it) } catch (e: Exception) { null } }
    fun standings(code: String): List<StandRow> = parseStandings(fd("/competitions/$code/standings", 15 * 60_000L, "st_$code"))

    private fun parseScorers(body: String): List<Scorer> {
        val a = JSONObject(body).getJSONArray("scorers")
        return (0 until a.length()).map { i ->
            val s = a.getJSONObject(i)
            Scorer(s.getJSONObject("player").optString("name"), s.getJSONObject("team").optString("shortName", s.getJSONObject("team").optString("name")),
                s.optInt("goals"), if (s.isNull("assists")) null else s.optInt("assists"), if (s.isNull("penalties")) null else s.optInt("penalties"))
        }
    }
    fun scorersCached(code: String) = Net.peek("fd:sc_$code")?.let { try { parseScorers(it) } catch (e: Exception) { null } }
    fun scorers(code: String): List<Scorer> = parseScorers(fd("/competitions/$code/scorers?limit=20", 30 * 60_000L, "sc_$code"))

    /**
     * Players from the scorer tables already saved on this phone. Reads the disk cache only, never the network, so the
     * local search stays free and works offline. Leagues whose scorers were never opened contribute nothing.
     */
    fun cachedPlayers(): List<PlayerHit> {
        val codes = listOf("PL", "PD", "SA", "BL1", "FL1", "CL", "DED", "PPL")
        return codes.flatMap { code -> (scorersCached(code) ?: emptyList()).map { PlayerHit(it.name, it.team) } }
    }

    fun detail(id: Long): Detail {
        val j = JSONObject(fd("/matches/$id", 5 * 60_000L, "m_$id"))
        val refs = j.optJSONArray("referees")
        return Detail(
            j.optString("venue").ifBlank { null },
            if (j.isNull("matchday")) null else j.optInt("matchday"),
            j.optString("stage").ifBlank { null },
            if (refs != null && refs.length() > 0) refs.getJSONObject(0).optString("name").ifBlank { null } else null
        )
    }

    fun parseNews(body: String, source: String): List<NewsItem> {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setInput(body.reader())
        val out = mutableListOf<NewsItem>()
        var t = ""; var l = ""; var d = ""; var img: String? = null; var inItem = false
        while (p.eventType != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> { inItem = true; t = ""; l = ""; d = ""; img = null }
                    "title" -> if (inItem) t = p.nextText()
                    "link" -> if (inItem) l = p.nextText()
                    "pubDate" -> if (inItem) d = p.nextText()
                    else -> if (inItem && (p.name.endsWith("thumbnail") || p.name == "enclosure" || p.name == "media:content")) img = p.getAttributeValue(null, "url") ?: img
                }
                XmlPullParser.END_TAG -> if (p.name == "item") { if (t.isNotBlank() && l.isNotBlank()) out += NewsItem(t.trim(), l.trim(), d, img?.replace("http://", "https://"), source); inItem = false }
            }
            p.next()
        }
        return out
    }
    fun newsCached(url: String, source: String) = Net.peek(url)?.let { try { parseNews(it, source) } catch (e: Exception) { null } }
    fun news(url: String, source: String): List<NewsItem> = parseNews(Net.get(url, ttl = 10 * 60_000L) { it.contains("<item") }, source)
}

/** Shared match state so every screen opens instantly from cache, then refreshes. */
object Store {
    var fd by mutableStateOf<List<Match>?>(null)
    var fdError by mutableStateOf(false)
    /** When the list was last replaced by a fresh answer. Zero means it has not happened yet in this run. */
    var lastAt by mutableStateOf(0L)
    fun loadCached() { if (fd == null) fd = Api.matchesCached() }
    suspend fun refresh() {
        try {
            fd = withContext(Dispatchers.IO) { Api.matchesFresh() }; fdError = false
            lastAt = System.currentTimeMillis()
        } catch (e: Exception) { if (fd == null) fdError = true }
    }
    fun all(): List<Match> = ((fd ?: emptyList()) + Tsdb.matches).distinctBy { it.id }.sortedBy { it.kickoff }
}

data class LeagueDef(val id: String, val en: String, val ar: String, val country: String, val season: String)

/** Arab and African leagues from TheSportsDB (v1 API). The shared test key returns only a few rows; a personal key can be set in Settings. */
object Tsdb {
    val leagues = listOf(
        LeagueDef("4829", "Egyptian Premier League", "الدوري المصري الممتاز", "EG", "2026-2027"),
        LeagueDef("4668", "Saudi Pro League", "دوري روشن السعودي", "SA", "2026-2027"),
        LeagueDef("4678", "UAE Pro League", "دوري أدنوك للمحترفين", "AE", "2026-2027"),
        LeagueDef("4663", "Qatar Stars League", "دوري نجوم قطر", "QA", "2026-2027"),
        LeagueDef("4520", "Moroccan Botola", "البطولة المغربية", "MA", "2026-2027"),
        LeagueDef("4828", "Tunisian Ligue 1", "الدوري التونسي", "TN", "2026-2027"),
        LeagueDef("4753", "Algerian Ligue 1", "الدوري الجزائري", "DZ", "2026-2027"),
        LeagueDef("5945", "CAF Super Cup", "السوبر الأفريقي", "AF", "2026")
    )
    var key = "123"
    var matches by mutableStateOf<List<Match>>(emptyList())
    var loading by mutableStateOf(false)
    private var last = 0L
    private const val ID_OFFSET = 10_000_000_000L

    private fun get(path: String, ttl: Long = 15 * 60_000L): JSONObject {
        val body = Net.get("https://www.thesportsdb.com/api/v1/json/$key/$path", ttl = ttl, key = "tsdb:$path") { it.trimStart().startsWith("{") }
        return JSONObject(body)
    }

    private fun parse(arr: JSONArray, lg: LeagueDef): List<Match> {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val out = mutableListOf<Match>()
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            val ts = e.optString("strTimestamp")
            if (ts.isBlank() || ts == "null") continue
            val k = try { iso.parse(ts.take(19)) } catch (x: Exception) { null } ?: continue
            val hs = e.optString("intHomeScore").toIntOrNull(); val a = e.optString("intAwayScore").toIntOrNull()
            val st = e.optString("strStatus")
            val status = when {
                st == "FT" || st == "AET" || st == "PEN" || st.contains("Finished", true) -> "FINISHED"
                st.contains("Postp", true) || e.optString("strPostponed") == "yes" -> "POSTPONED"
                hs == null || st == "NS" || st.isBlank() || st == "null" || st.contains("Not Started", true) -> "TIMED"
                else -> "IN_PLAY"
            }
            val eventId = e.optString("idEvent").toLongOrNull() ?: continue
            out += Match(
                ID_OFFSET + eventId, k, status,
                10_000_000 + (e.optString("idHomeTeam").toIntOrNull() ?: 0), 10_000_000 + (e.optString("idAwayTeam").toIntOrNull() ?: 0),
                "T" + lg.id, lg.en, e.optString("strLeagueBadge").ifBlank { null },
                e.optString("strHomeTeam"), e.optString("strHomeTeamBadge").ifBlank { null },
                e.optString("strAwayTeam"), e.optString("strAwayTeamBadge").ifBlank { null },
                hs, a, e.optString("strVenue").ifBlank { null }.takeIf { it != "null" }, e.optString("intRound").toIntOrNull()
            )
        }
        return out
    }

    /** Loads leagues one at a time (the free key is rate limited). Cached calls cost no pause. Home-region league goes first. */
    suspend fun refresh(region: String, force: Boolean = false) {
        if (loading) return
        if (!force && System.currentTimeMillis() - last < 15 * 60_000L && matches.isNotEmpty()) return
        loading = true
        try {
            withContext(Dispatchers.IO) {
                val acc = LinkedHashMap<String, List<Match>>()
                var failed = false
                for (lg in leagues.sortedBy { if (it.country == region) 0 else 1 }) {
                    try {
                        val list = mutableListOf<Match>()
                        val nx = get("eventsnextleague.php?id=${lg.id}").optJSONArray("events")
                        if (Net.lastWasNetwork) delay(1800)
                        if (nx != null) list += parse(nx, lg)
                        val r = nx?.optJSONObject(0)?.optString("intRound")?.toIntOrNull()
                        if (r != null) for (rr in listOf(r, r - 1)) if (rr > 0) {
                            val ev = get("eventsround.php?id=${lg.id}&r=$rr&s=${lg.season}").optJSONArray("events")
                            if (Net.lastWasNetwork) delay(1800)
                            if (ev != null) list += parse(ev, lg)
                        }
                        acc[lg.id] = list.distinctBy { it.id }
                        matches = acc.values.flatten()
                    } catch (e: Exception) { failed = true; if (e is IllegalStateException) break }
                }
                if (!failed) last = System.currentTimeMillis()
            }
        } finally { loading = false }
    }

    fun table(lg: LeagueDef): List<StandRow> {
        val arr = get("lookuptable.php?l=${lg.id}&s=${lg.season}", 20 * 60_000L).optJSONArray("table") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val r = arr.getJSONObject(i)
            StandRow(r.optString("intRank").toIntOrNull() ?: (i + 1), r.optString("strTeam"), r.optString("strBadge").ifBlank { null }?.let { "$it/tiny" },
                r.optString("intPlayed").toIntOrNull() ?: 0, r.optString("intWin").toIntOrNull() ?: 0, r.optString("intDraw").toIntOrNull() ?: 0,
                r.optString("intLoss").toIntOrNull() ?: 0, r.optString("intGoalDifference").toIntOrNull() ?: 0, r.optString("intPoints").toIntOrNull() ?: 0)
        }
    }
}

data class Feed(val name: String, val url: String, val local: Boolean)
val FEEDS = listOf(
    Feed("اليوم السابع", "https://www.youm7.com/rss/SectionRss?SectionID=298", true),
    Feed("Sky News Arabia", "https://www.skynewsarabia.com/web/rss/sport.xml", true),
    Feed("CNN Arabic", "https://arabic.cnn.com/api/v1/rss/sport/rss.xml", true),
    Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/rss.xml", false),
    Feed("BBC Africa", "https://feeds.bbci.co.uk/sport/africa/rss.xml", false),
    Feed("Sky Sports", "https://www.skysports.com/rss/12040", false),
    Feed("CBS Sports", "https://www.cbssports.com/rss/headlines/soccer/", false),
    Feed("FourFourTwo", "https://www.fourfourtwo.com/feeds/all", false),
    Feed("talkSPORT", "https://talksport.com/football/feed/", false),
    Feed("Mirror", "https://www.mirror.co.uk/sport/football/?service=rss", false),
    Feed("Telegraph", "https://www.telegraph.co.uk/football/rss.xml", false),
    Feed("Football Italia", "https://www.football-italia.net/feed", false),
    Feed("Marca", "https://e00-marca.uecdn.es/rss/futbol/primera-division.xml", false)
)

/** Loads feeds in parallel; a dead feed is skipped, so one failing source never empties the list. Items are interleaved across sources. */
suspend fun loadNews(feeds: List<Feed>): List<NewsItem> = coroutineScope {
    val lists = feeds.map { f ->
        async(Dispatchers.IO) { withTimeoutOrNull(12_000) { try { Api.news(f.url, f.name) } catch (e: Exception) { emptyList<NewsItem>() } } ?: emptyList() }
    }.awaitAll()
    val out = mutableListOf<NewsItem>()
    var i = 0
    while (out.size < 80 && lists.any { i < it.size }) { lists.forEach { if (i < it.size) out += it[i] }; i++ }
    out
}
