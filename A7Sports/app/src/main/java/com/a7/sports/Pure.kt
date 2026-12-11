package com.a7.sports

// Plain functions with no Android imports, so they can be unit-tested on the JVM.

/** True when the release tag (for example "v1.2") is a higher version than the installed one (for example "1.1"). */
fun isNewer(latest: String, current: String): Boolean {
    fun parts(v: String): List<Int> = v.trim().removePrefix("v").removePrefix("V")
        .split(".", "-", "+").map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
    val a = parts(latest); val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

/** One CSV field: quoted when it holds a comma, quote or line break. */
fun csvField(v: String): String =
    if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

/** Standings as plain CSV text (header row first). */
fun standingsCsv(rows: List<StandRow>): String {
    val head = "Pos,Team,Played,Won,Drawn,Lost,GD,Points"
    val body = rows.map { r ->
        listOf(r.pos, r.team, r.played, r.won, r.draw, r.lost, r.gd, r.pts).joinToString(",") { csvField(it.toString()) }
    }
    return (listOf(head) + body).joinToString("\n")
}

/** Rough topic label for a news headline, used for the category chips. Returns "transfer", "injury", "match" or null. */
fun newsCategory(title: String): String? {
    val t = title.lowercase()
    val transfer = listOf("transfer", "sign", "loan", "deal", "contract", "صفقة", "انتقال", "يوقع", "التعاقد", "تعاقد", "إعارة")
    val injury = listOf("injur", "ruled out", "sidelined", "إصابة", "مصاب", "يغيب", "غياب")
    val match = listOf("match", "result", "score", "win", "draw", "defeat", "مباراة", "نتيجة", "فوز", "تعادل", "خسارة", "لقاء")
    return when {
        transfer.any { t.contains(it) } -> "transfer"
        injury.any { t.contains(it) } -> "injury"
        match.any { t.contains(it) } -> "match"
        else -> null
    }
}

/** What a screen should show. Kept here so the mapping can be unit-tested without a phone. */
enum class UiState { LOADING, EMPTY, ERROR, CONTENT }

/** Decides between a loading spinner, an empty message, an error with retry, and the content itself. */
fun uiState(hasContent: Boolean, loading: Boolean, failed: Boolean): UiState = when {
    hasContent -> UiState.CONTENT
    loading -> UiState.LOADING
    failed -> UiState.ERROR
    else -> UiState.EMPTY
}

/** Favourite ids in the order the member saved them; ids with no saved place go last, by id. */
fun favOrder(saved: List<Int>, ids: Set<Int>): List<Int> =
    ids.sortedWith(compareBy<Int>({ val i = saved.indexOf(it); if (i < 0) Int.MAX_VALUE else i }, { it }))

/** Favourites as they are written to storage. */
fun favSerialize(ids: Collection<Int>): Set<String> = ids.map { it.toString() }.toSet()

/** Favourites as they are read back; anything that is not a number is dropped. */
fun favParse(raw: Set<String>?): Set<Int> = raw.orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

/** True when the headline mentions one of the team names (case-insensitive; names under 3 characters are ignored). */
fun mentionsTeam(title: String, names: List<String>): Boolean {
    val t = title.lowercase()
    return names.any { n -> val k = n.trim().lowercase(); k.length >= 3 && t.contains(k) }
}

// ---- Competition ordering: the global leagues a fan looks for first, then the local ones. ----

/** Global competitions, in the order a football fan checks them. Matched on the English name from the feed. */
private val GLOBAL_ORDER = listOf(
    "premier league", "primera", "la liga", "serie a", "bundesliga", "ligue 1",
    "champions league", "europa league", "conference league", "eredivisie", "primeira", "championship"
)

/** Local competitions: the Egyptian league first, then the rest of the Arab and African ones. */
private val LOCAL_ORDER = listOf(
    "premier league egypt", "egyptian", "egypt", "saudi", "uae", "qatar", "morocco", "tunisia", "algeria", "caf", "africa"
)

/** True when a competition is a local (Arab or African) one rather than a global league. */
fun isLocalComp(name: String): Boolean = LOCAL_ORDER.any { name.lowercase().contains(it) }

/**
 * Sort key for a competition. Global leagues come first in fan order, then the local ones, then anything unknown
 * last, so the Egyptian league is grouped with the local section instead of being lost at the end of a global list.
 */
fun competitionRank(name: String): Int {
    val n = name.lowercase()
    // A local marker wins over a global one, so "CAF Champions League" is grouped with the local competitions.
    val l = LOCAL_ORDER.indexOfFirst { n.contains(it) }
    if (l >= 0) return 100 + l
    val g = GLOBAL_ORDER.indexOfFirst { n.contains(it) }
    if (g >= 0) return g
    return 500
}

/** Competitions in display order: global first, then local, each group in its own order. */
fun orderedComps(names: Collection<String>): List<String> =
    names.distinct().sortedWith(compareBy({ competitionRank(it) }, { it }))

/** True when a cached file is older than [maxAgeMs], so the cache can be trimmed without touching fresh entries. */
fun isStale(lastModified: Long, now: Long, maxAgeMs: Long): Boolean =
    lastModified > 0 && now - lastModified > maxAgeMs

/** The tab to open on: the last one the member used, or Home when the saved value is not a tab we know. */
fun startTab(saved: Int, tabCount: Int): Int = if (saved in 0 until tabCount) saved else 0

/** Live means the provider says the match is being played: it has a score and no closing word yet. */
fun live365(statusText: String, hasScore: Boolean): Boolean {
    if (!hasScore) return false
    val t = statusText.trim()
    if (t.isEmpty()) return false
    if (t.contains("انتهت") || t.contains("تأجل") || t.contains("لم تبدأ") || t.contains("ملغ")) return false
    return t.contains("شوط") || t.contains("الشوط") || t.contains("دقيقة") || t.contains("جارية") || t.contains("ركلات")
}

/** The Arabic label for an event: the hand-kept dictionary first, the provider's own wording second. */
fun eventLabel(dict: Map<String, String>, typeId: Int, providerName: String): String =
    dict[typeId.toString()] ?: if (providerName.isBlank()) "حدث" else providerName

/** A plain link to the provider's site. No mapping means the general matches page, never a guessed address. */
fun koraUrl(shape: String, fallback: String, id: Int?): String =
    if (id == null || id <= 0) fallback else shape.replace("{id}", id.toString())

/** Club names compare with case, spacing and common club words ignored. */
fun normTeam(s: String): String = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
    .removePrefix("fc").removeSuffix("fc").removeSuffix("sc").removeSuffix("club")

/**
 * Team pairs from the Kora Plus matches listing, with the address of each match page.
 * Deliberately forgiving: it looks only for the two team names and the match link inside each match block,
 * and a page that has changed shape yields no entries instead of an error.
 */
fun koraPairs(html: String): Map<String, String> {
    val out = HashMap<String, String>()
    val block = Regex("<article[^>]*class=\"match\"[^>]*>(.*?)</article>", RegexOption.DOT_MATCHES_ALL)
    val names = Regex("<div class=\"team-name\">([^<]+)</div>")
    val href = Regex("href=\"(/matchdetails/[0-9]+[^\"]*)\"")
    block.findAll(html).forEach { m ->
        val body = m.groupValues[1]
        val t = names.findAll(body).map { it.groupValues[1].trim() }.toList()
        val h = href.find(body)?.groupValues?.get(1) ?: return@forEach
        if (t.size >= 2 && t[0].isNotBlank() && t[1].isNotBlank()) out[normTeam(t[0]) + "|" + normTeam(t[1])] = "https://koraplus.com" + h
    }
    return out
}

/** Which part of the table a row sits in. Named zones, because colour alone is not a message. */
enum class Zone { TITLE, MIDDLE, RELEGATION, NONE }

/** Top four and bottom three, the usual shape of a league table; nothing when the table is too short to mean anything. */
fun zoneOf(pos: Int, size: Int): Zone = when {
    size < 8 -> Zone.NONE
    pos <= 4 -> Zone.TITLE
    pos > size - 3 -> Zone.RELEGATION
    else -> Zone.MIDDLE
}

/** A comparable key for a headline: case, punctuation and spacing dropped, so the same story from two sources matches. */
fun titleKey(title: String): String =
    title.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

/** Drops a story that already appeared from another source, keeping the first one. Order is preserved. */
fun dedupeByTitle(items: List<Pair<String, String>>): List<Pair<String, String>> {
    val seen = HashSet<String>()
    return items.filter { (title, _) ->
        val k = titleKey(title).take(60)
        if (k.isBlank()) false else seen.add(k)
    }
}

/** The news list with the same story kept once, whichever source printed it first. */
fun dedupeNews(items: List<NewsItem>): List<NewsItem> {
    val seen = HashSet<String>()
    return items.filter { n ->
        val k = titleKey(n.title).take(60)
        k.isNotBlank() && seen.add(k)
    }
}

/**
 * A club's last five finished results as W/D/L letters, newest first, worked out from matches already on the phone.
 * No network call: when the app has not seen that club's matches the list is simply empty.
 */
fun lastFive(teamName: String, matches: List<Match>, take: Int = 5): List<Char> {
    val key = Names.norm(teamName)
    if (key.isBlank()) return emptyList()
    return matches.asSequence()
        .filter { it.status == "FINISHED" && it.homeScore != null && it.awayScore != null }
        .filter { Names.norm(it.home) == key || Names.norm(it.away) == key }
        .sortedByDescending { it.kickoff.time }
        .take(take)
        .map { m ->
            val atHome = Names.norm(m.home) == key
            val gf = if (atHome) m.homeScore ?: 0 else m.awayScore ?: 0
            val ga = if (atHome) m.awayScore ?: 0 else m.homeScore ?: 0
            if (gf > ga) 'W' else if (gf == ga) 'D' else 'L'
        }.toList()
}

/**
 * WCAG 2.1 contrast ratio between two ARGB colours, from 1.0 (no contrast) to 21.0 (black on white).
 * Body text needs 4.5 and large text or a shape needs 3, so the theme can be checked instead of eyeballed.
 */
fun contrastRatio(a: Int, b: Int): Double {
    fun channel(c: Int): Double {
        val v = c / 255.0
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    fun lum(c: Int): Double =
        0.2126 * channel((c shr 16) and 0xFF) + 0.7152 * channel((c shr 8) and 0xFF) + 0.0722 * channel(c and 0xFF)
    val la = lum(a)
    val lb = lum(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/**
 * A rough suggestion for a prediction, worked out from the two teams' last five results already on the phone.
 * It is a hint, not a forecast: the caller shows it as an estimate and the member still picks.
 */
fun formSuggestion(homeForm: List<Char>, awayForm: List<Char>): String? {
    fun points(f: List<Char>): Int = f.count { it == 'W' } * 3 + f.count { it == 'D' }
    if (homeForm.isEmpty() && awayForm.isEmpty()) return null
    val h = points(homeForm)
    val a = points(awayForm)
    return when {
        h >= a + 3 -> "1"
        a >= h + 3 -> "2"
        else -> "X"
    }
}
