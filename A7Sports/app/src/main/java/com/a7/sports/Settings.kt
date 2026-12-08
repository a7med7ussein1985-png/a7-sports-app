package com.a7.sports

import android.content.Context
import android.content.res.Configuration
import java.text.SimpleDateFormat
import java.util.*

data class Region(val code: String, val en: String, val ar: String, val tz: String, val lat: Double, val lon: Double)

object S {
    val regions = listOf(
        Region("EG", "Egypt", "مصر", "Africa/Cairo", 30.04, 31.24), Region("SA", "Saudi Arabia", "السعودية", "Asia/Riyadh", 24.71, 46.68),
        Region("AE", "UAE", "الإمارات", "Asia/Dubai", 25.20, 55.27), Region("QA", "Qatar", "قطر", "Asia/Qatar", 25.29, 51.53),
        Region("KW", "Kuwait", "الكويت", "Asia/Kuwait", 29.37, 47.98), Region("BH", "Bahrain", "البحرين", "Asia/Bahrain", 26.22, 50.58),
        Region("OM", "Oman", "عُمان", "Asia/Muscat", 23.59, 58.41), Region("JO", "Jordan", "الأردن", "Asia/Amman", 31.95, 35.93),
        Region("IQ", "Iraq", "العراق", "Asia/Baghdad", 33.31, 44.36), Region("LB", "Lebanon", "لبنان", "Asia/Beirut", 33.89, 35.50),
        Region("PS", "Palestine", "فلسطين", "Asia/Hebron", 31.77, 35.21), Region("LY", "Libya", "ليبيا", "Africa/Tripoli", 32.89, 13.19),
        Region("SD", "Sudan", "السودان", "Africa/Khartoum", 15.50, 32.56), Region("TN", "Tunisia", "تونس", "Africa/Tunis", 36.80, 10.18),
        Region("DZ", "Algeria", "الجزائر", "Africa/Algiers", 36.75, 3.06), Region("MA", "Morocco", "المغرب", "Africa/Casablanca", 34.02, -6.84),
        Region("TR", "Turkey", "تركيا", "Europe/Istanbul", 41.01, 28.97), Region("GB", "United Kingdom", "بريطانيا", "Europe/London", 51.50, -0.12),
        Region("FR", "France", "فرنسا", "Europe/Paris", 48.86, 2.35), Region("DE", "Germany", "ألمانيا", "Europe/Berlin", 52.52, 13.40),
        Region("US", "USA", "أمريكا", "America/New_York", 40.71, -74.00)
    )
    fun nearest(lat: Double, lon: Double): Region = regions.minByOrNull {
        val dx = (it.lat - lat); val dy = (it.lon - lon) * Math.cos(Math.toRadians(lat)); dx * dx + dy * dy
    }!!
    fun applyRegion(c: Context, r: Region) { setRegion(c, r.code); setTz(c, r.tz) }
    private fun p(c: Context) = Reminders.prefs(c)
    fun lang(c: Context) = p(c).getString("lang", "sys")!!
    fun setLang(c: Context, v: String) = p(c).edit().putString("lang", v).apply()
    fun theme(c: Context) = p(c).getString("theme", "dark")!!
    fun setTheme(c: Context, v: String) = p(c).edit().putString("theme", v).apply()
    fun region(c: Context) = p(c).getString("region", "EG")!!
    fun setRegion(c: Context, v: String) = p(c).edit().putString("region", v).apply()
    fun tz(c: Context) = p(c).getString("tz", "auto")!!
    fun setTz(c: Context, v: String) = p(c).edit().putString("tz", v).apply()
    fun timeZone(c: Context): TimeZone = tz(c).let { if (it == "auto") TimeZone.getDefault() else TimeZone.getTimeZone(it) }
    fun notif(c: Context) = p(c).getBoolean("notif", true)
    fun setNotif(c: Context, v: Boolean) = p(c).edit().putBoolean("notif", v).apply()
    fun lead(c: Context) = p(c).getInt("lead", 30)
    fun setLead(c: Context, v: Int) = p(c).edit().putInt("lead", v).apply()
    fun tone(c: Context) = p(c).getString("tone", "")!!
    fun setTone(c: Context, v: String) = p(c).edit().putString("tone", v).apply()
    fun key(c: Context) = p(c).getString("tsdbkey", "")!!
    fun introSound(c: Context) = p(c).getBoolean("introsound", true)
    fun setIntroSound(c: Context, v: Boolean) = p(c).edit().putBoolean("introsound", v).apply()
    fun autoFav(c: Context) = p(c).getBoolean("autofav", true)
    fun setAutoFav(c: Context, v: Boolean) = p(c).edit().putBoolean("autofav", v).apply()
    fun gpsAsked(c: Context) = p(c).getBoolean("gpsasked", false)
    fun setGpsAsked(c: Context) = p(c).edit().putBoolean("gpsasked", true).apply()
    fun accent(c: Context) = p(c).getString("accent", "green")!!
    fun setAccent(c: Context, v: String) = p(c).edit().putString("accent", v).apply()
    fun font(c: Context) = p(c).getFloat("font", 1f)
    fun setFont(c: Context, v: Float) = p(c).edit().putFloat("font", v).apply()
    fun saver(c: Context) = p(c).getBoolean("saver", false)
    fun setSaver(c: Context, v: Boolean) = p(c).edit().putBoolean("saver", v).apply()
    fun pred(c: Context, id: Long) = p(c).getString("pr$id", "")!!
    fun setPred(c: Context, id: Long, v: String) = p(c).edit().putString("pr$id", v).apply()
    fun allPreds(c: Context): Map<Long, String> = p(c).all.filterKeys { it.startsWith("pr") && it.drop(2).toLongOrNull() != null }.entries.associate { it.key.drop(2).toLong() to it.value.toString() }
    fun alerts(c: Context) = p(c).getBoolean("alerts", true)
    fun setAlerts(c: Context, v: Boolean) = p(c).edit().putBoolean("alerts", v).apply()
    fun setKey(c: Context, v: String) = p(c).edit().putString("tsdbkey", v.trim()).apply()

    fun wrap(c: Context): Context {
        val l = lang(c)
        if (l == "sys") return c
        val loc = Locale(l)
        Locale.setDefault(loc)
        val cfg = Configuration(c.resources.configuration)
        cfg.setLocale(loc)
        cfg.setLayoutDirection(loc)
        return c.createConfigurationContext(cfg)
    }

    /** Date formatter with Latin digits in both languages and the user's chosen time zone. */
    fun df(c: Context, pattern: String): SimpleDateFormat {
        val ar = c.resources.configuration.locales[0].language == "ar"
        return SimpleDateFormat(pattern, Locale.forLanguageTag(if (ar) "ar-u-nu-latn" else "en-US")).apply { timeZone = timeZone(c) }
    }
}
