package com.a7.sports

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves and restores the app settings as one file the member picks.
 * The TheSportsDB key and the reminder flags (r<digits>) are left out.
 */
object Backup {
    private val reminderKey = Regex("^r\\d+$")
    private fun skipKey(k: String) = k == "tsdbkey" || reminderKey.matches(k)

    fun export(c: Context): String {
        val items = JSONObject()
        Reminders.prefs(c).all.forEach { (k, v) ->
            if (skipKey(k) || v == null) return@forEach
            val o = JSONObject()
            when (v) {
                is Set<*> -> o.put("t", "set").put("v", JSONArray(v.map { it.toString() }))
                is Boolean -> o.put("t", "bool").put("v", v)
                is Int -> o.put("t", "int").put("v", v)
                is Long -> o.put("t", "long").put("v", v)
                is Float -> o.put("t", "float").put("v", v.toDouble())
                is String -> o.put("t", "str").put("v", v)
                else -> return@forEach
            }
            items.put(k, o)
        }
        return JSONObject().put("app", "a7-settings").put("version", 1).put("items", items).toString(2)
    }

    /** Restores settings from a file made by export. Returns how many were restored, or -1 if the file is not valid. */
    fun restore(c: Context, text: String): Int {
        val ed = Reminders.prefs(c).edit()
        var n = 0
        try {
            val root = JSONObject(text)
            if (root.optString("app") != "a7-settings") return -1
            val items = root.getJSONObject("items")
            val keys = items.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (skipKey(k)) continue
                val o = items.getJSONObject(k)
                when (o.optString("t")) {
                    "set" -> { val a = o.getJSONArray("v"); ed.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet()) }
                    "bool" -> ed.putBoolean(k, o.getBoolean("v"))
                    "int" -> ed.putInt(k, o.getInt("v"))
                    "long" -> ed.putLong(k, o.getLong("v"))
                    "float" -> ed.putFloat(k, o.getDouble("v").toFloat())
                    "str" -> ed.putString(k, o.getString("v"))
                    else -> continue
                }
                n++
            }
        } catch (e: Exception) {
            return -1
        }
        ed.commit()
        return n
    }
}
