package com.a7.sports

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Saved news: only the headline, source, date and link are kept on the phone (no article text). */
object SavedNews {
    private const val KEY = "saved_news"
    private const val MAX = 100

    fun list(c: Context): List<NewsItem> {
        val raw = Reminders.prefs(c).getString(KEY, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                NewsItem(o.optString("t"), o.optString("l"), o.optString("d"), null, o.optString("s"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun has(c: Context, link: String): Boolean = list(c).any { it.link == link }

    /** Saves the item, or removes it if already saved. Returns true when it is now saved. */
    fun toggle(c: Context, n: NewsItem): Boolean {
        val cur = list(c).toMutableList()
        val idx = cur.indexOfFirst { it.link == n.link }
        val nowSaved = idx < 0
        if (idx >= 0) cur.removeAt(idx) else cur.add(0, n)
        val a = JSONArray()
        cur.take(MAX).forEach { a.put(JSONObject().put("t", it.title).put("l", it.link).put("d", it.date).put("s", it.source)) }
        Reminders.prefs(c).edit().putString(KEY, a.toString()).apply()
        return nowSaved
    }
}
