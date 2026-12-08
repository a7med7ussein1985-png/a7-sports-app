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

/** True when the headline mentions one of the team names (case-insensitive; names under 3 characters are ignored). */
fun mentionsTeam(title: String, names: List<String>): Boolean {
    val t = title.lowercase()
    return names.any { n -> val k = n.trim().lowercase(); k.length >= 3 && t.contains(k) }
}
