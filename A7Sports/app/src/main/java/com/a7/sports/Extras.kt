package com.a7.sports

import android.content.Context
import android.speech.tts.TextToSpeech
import org.json.JSONObject
import java.io.File
import java.util.Locale

/** Local crash log: the file stays on the phone and is only shared when the member taps share. */
object CrashLog {
    private const val MAX_CHARS = 60_000
    private fun file(c: Context) = File(c.applicationContext.filesDir, "crash.txt")

    fun install(c: Context) {
        val app = c.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val f = file(app)
                val old = if (f.exists()) f.readText() else ""
                val entry = "time: " + System.currentTimeMillis() + "\nthread: " + t.name + "\n" + e.stackTraceToString() + "\n"
                f.writeText((old + entry).takeLast(MAX_CHARS))
            } catch (e: Exception) {}
            previous?.uncaughtException(t, e)
        }
    }
    fun read(c: Context): String = try { file(c).takeIf { it.exists() }?.readText() ?: "" } catch (e: Exception) { "" }
    fun clear(c: Context) { try { file(c).delete() } catch (e: Exception) {} }
}

/** Checks the public releases page for a newer version. Message only: nothing is downloaded or installed. */
object Updates {
    const val RELEASES_PAGE = "https://github.com/a7med7ussein1985-png/a7-sports-app/releases"
    private const val API = "https://api.github.com/repos/a7med7ussein1985-png/a7-sports-app/releases/latest"

    /** Returns the newer tag name, or null when the app is up to date. Throws when the check cannot reach the page. */
    fun newerTag(c: Context): String? {
        Net.init(c)
        val body = Net.get(API, headers = mapOf("Accept" to "application/vnd.github+json"), ttl = 6 * 3600_000L, key = "upd_latest") { it.trimStart().startsWith("{") }
        val tag = JSONObject(body).optString("tag_name").ifBlank { null } ?: return null
        return if (isNewer(tag, BuildConfig.VERSION_NAME)) tag else null
    }
}

/** Reads a news headline or summary aloud with the phone's own text-to-speech engine. */
object Speech {
    private var engine: TextToSpeech? = null

    fun say(c: Context, text: String) {
        val app = c.applicationContext
        val ar = c.resources.configuration.locales[0].language == "ar"
        stop()
        var made: TextToSpeech? = null
        made = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                made?.language = if (ar) Locale("ar") else Locale.ENGLISH
                made?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "a7news")
            }
        }
        engine = made
    }
    fun stop() {
        try { engine?.stop(); engine?.shutdown() } catch (e: Exception) {}
        engine = null
    }
}
