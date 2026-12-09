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
    val transfer = listOf("transfer", "signs", "signing", "loan", "deal", "contract", "صفقة", "انتقال", "يوقع", "التعاقد", "تعاقد", "إعارة")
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
