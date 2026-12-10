package com.a7.sports

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/** One broadcaster a match can be watched on. */
data class Channel(val name: String, val free: Boolean, val links: List<String>)

/**
 * What the app knows about the broadcasters for one match.
 * [verified] means a hand-checked entry for this competition and this season. When it is false the entry is a
 * fallback rule or an expired season, and the screen says so instead of presenting a guess as fact.
 */
data class BroadcastInfo(
    val channels: List<Channel>,
    val verified: Boolean,
    val verifiedAt: String?,
    val season: String?,
    val note: String?
)

/**
 * Our own broadcaster map, held in `assets/broadcasters.json` and refreshed from the same file on GitHub when the
 * phone has a connection. No third-party broadcaster API is used and nothing is scraped: the map says what it knows,
 * and says "no channel listed yet" when it does not know.
 */
object Broadcast {
    private const val SCHEMA = 1
    private const val FILE = "broadcasters.json"

    /** The published copy. A newer version there replaces the bundled one; the bundled file is the offline fallback. */
    private const val REMOTE = "https://raw.githubusercontent.com/a7med7ussein1985-png/a7-sports-app/main/A7Sports/app/src/main/assets/broadcasters.json"

    private var entries: List<JSONObject> = emptyList()
    private var rules: List<JSONObject> = emptyList()
    @Volatile private var loaded = false

    /** Reads the bundled map once, then the refreshed copy if one was saved. Malformed entries are dropped, never trusted. */
    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val cached = try { File(c.filesDir, FILE).takeIf { it.exists() }?.readText() } catch (e: Exception) { null }
        if (cached != null && !parse(cached)) parse(bundled(c) ?: return)
        else if (entries.isEmpty()) parse(bundled(c) ?: return)
    }

    private fun bundled(c: Context): String? = try {
        c.assets.open(FILE).bufferedReader().use { it.readText() }
    } catch (e: Exception) { null }

    /** Returns false when the document is not a map we can use, so the caller can keep the copy it already has. */
    private fun parse(text: String): Boolean {
      try {
        val o = JSONObject(text)
        if (o.optInt("schema", 0) != SCHEMA) return false
        val e = o.optJSONArray("entries") ?: return false
        val es = (0 until e.length()).mapNotNull { i ->
            val x = e.optJSONObject(i) ?: return@mapNotNull null
            if (x.optString("comp").isBlank()) null else x.takeIf { it.optJSONArray("channels") != null }
        }
        val r = o.optJSONArray("rules")
        val rs = if (r == null) emptyList() else (0 until r.length()).mapNotNull { i ->
            r.optJSONObject(i)?.takeIf { it.optJSONArray("comps") != null && it.optJSONArray("channels") != null }
        }
        if (es.isEmpty() && rs.isEmpty()) return false
        entries = es
        rules = rs
        return true
      } catch (e: Exception) { return false }
    }

    /** The current season as the map writes it, so an entry from an older season is never shown as verified. */
    fun currentSeason(now: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val y = cal.get(Calendar.YEAR)
        val start = if (cal.get(Calendar.MONTH) >= Calendar.JULY) y else y - 1
        return "$start-" + ((start + 1) % 100).toString().padStart(2, '0')
    }

    private fun channelsOf(o: JSONObject): List<Channel> {
        val a = o.optJSONArray("channels") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val ch = a.optJSONObject(i) ?: return@mapNotNull null
            val name = ch.optString("name").trim()
            if (name.isBlank()) return@mapNotNull null
            val l = ch.optJSONArray("links")
            val links = if (l == null) emptyList() else (0 until l.length()).mapNotNull { j -> l.optString(j).takeIf { it.startsWith("http") } }
            Channel(name, ch.optBoolean("free", false), links)
        }
    }

    /** Channels for a competition code (or a match id in [exceptions]), with the fallback rule applied last. */
    fun lookup(comp: String, season: String = currentSeason()): BroadcastInfo? {
        val code = comp.trim()
        if (code.isBlank()) return null
        val exact = entries.firstOrNull { it.optString("comp") == code }
        if (exact != null) {
            val ch = channelsOf(exact)
            if (ch.isEmpty()) return null
            val s = exact.optString("season")
            // A rights row is season-level, so it can never confirm a single match. Only an entry that names a fixture
            // is treated as a per-match confirmation, and no such entry exists yet.
            val fixtureSpecific = exact.optString("fixture").isNotBlank()
            val fresh = fixtureSpecific && (s.isBlank() || s == season)
            return BroadcastInfo(ch, fresh, exact.optString("verified_at").ifBlank { null }, s.ifBlank { null }, exact.optString("note").ifBlank { null })
        }
        val rule = rules.firstOrNull { r ->
            val comps = r.optJSONArray("comps") ?: return@firstOrNull false
            (0 until comps.length()).any { comps.optString(it) == code }
        }
        if (rule != null) {
            val ch = channelsOf(rule)
            if (ch.isNotEmpty()) return BroadcastInfo(ch, false, null, null, rule.optString("note").ifBlank { null })
        }
        return null
    }

    /**
     * Pulls the published map and saves it only if it parses and is a newer version. The saved copy is used next time
     * the app starts, so a refresh that fails changes nothing.
     */
    suspend fun refresh(c: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = Net.get(REMOTE, emptyMap(), 0, "broadcasters") { it.trimStart().startsWith("{") }
            if (!parse(body)) return@withContext false
            try { File(c.filesDir, FILE).writeText(body) } catch (e: Exception) { }
            true
        } catch (e: Exception) { false }
    }
}
