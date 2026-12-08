package com.a7.sports

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat

object Reminders {
    
    fun prefs(c: Context) = c.getSharedPreferences("a7", Context.MODE_PRIVATE)
    fun isSet(c: Context, id: Long) = prefs(c).getBoolean("r$id", false)

    fun set(c: Context, m: Match, on: Boolean) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            c, m.id.toInt(),
            Intent(c, ReminderReceiver::class.java).putExtra("t", "${m.home} - ${m.away}").putExtra("id", m.id.toInt()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (on && !S.notif(c)) return
        if (on) {
            val at = m.kickoff.time - S.lead(c) * 60_000L
            if (at > System.currentTimeMillis()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else am.cancel(pi)
        prefs(c).edit().putBoolean("r${m.id}", on).apply()
    }

    fun toneUri(c: Context): android.net.Uri {
        val t = S.tone(c)
        return if (t.isBlank()) android.net.Uri.parse("android.resource://" + c.packageName + "/" + R.raw.a7_chime) else android.net.Uri.parse(t)
    }
    fun channelId(c: Context) = "m" + S.tone(c).hashCode().toString().replace("-", "n")
    fun ensureChannel(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(channelId(c), "Match reminders", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(toneUri(c), android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        nm.createNotificationChannel(ch)
    }
    fun show(c: Context, id: Int, title: String) {
        if (!S.notif(c)) return
        ensureChannel(c)
        val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, channelId(c))
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title).setContentText(c.getString(R.string.kickoff_soon))
            .setContentIntent(open).setAutoCancel(true).build()
        try { (c.getSystemService(NotificationManager::class.java)).notify(id, n) } catch (_: SecurityException) {}
    }
}

fun Reminders.alert(c: Context, id: Int, title: String, text: String) {
    if (!S.notif(c)) return
    ensureChannel(c)
    val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    val n = NotificationCompat.Builder(c, channelId(c))
        .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
        .setContentTitle(title).setContentText(text)
        .setContentIntent(open).setAutoCancel(true).build()
    try { (c.getSystemService(NotificationManager::class.java)).notify(id, n) } catch (_: SecurityException) {}
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Reminders.show(c, i.getIntExtra("id", 0), i.getStringExtra("t") ?: "")
    }
}

object Favs {
    fun get(c: Context): Set<Int> = Reminders.prefs(c).getStringSet("favs", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
    fun name(c: Context, id: Int): String = Reminders.prefs(c).getString("favn_$id", "") ?: ""
    fun toggle(c: Context, id: Int, name: String): Set<Int> {
        val s = get(c).toMutableSet()
        val e = Reminders.prefs(c).edit()
        if (!s.add(id)) { s.remove(id); e.remove("favn_$id"); e.remove("favat_$id") } else { e.putString("favn_$id", name); e.putLong("favat_$id", System.currentTimeMillis()) }
        e.putStringSet("favs", s.map { it.toString() }.toSet()).apply()
        return s
    }
    /** When the team was added to favourites (0 if unknown). */
    fun addedAt(c: Context, id: Int): Long = Reminders.prefs(c).getLong("favat_$id", 0L)
    /** The followed teams in the saved order (teams with no saved place go last, by id). */
    fun ordered(c: Context, ids: Set<Int>): List<Int> {
        val saved = (Reminders.prefs(c).getString("favorder", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        return ids.sortedWith(compareBy<Int>({ val i = saved.indexOf(it); if (i < 0) Int.MAX_VALUE else i }, { it }))
    }
    /** Moves one followed team up (up = true) or down in the saved order. */
    fun move(c: Context, current: List<Int>, id: Int, up: Boolean) {
        val l = current.toMutableList()
        val i = l.indexOf(id); val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in l.indices) return
        java.util.Collections.swap(l, i, j)
        Reminders.prefs(c).edit().putString("favorder", l.joinToString(",")).apply()
    }
    /** True when a match involves a followed team that is not muted. */
    fun wanted(c: Context, homeId: Int, awayId: Int): Boolean {
        val f = get(c); val mu = S.muted(c)
        return (homeId in f && homeId !in mu) || (awayId in f && awayId !in mu)
    }
    /** Schedules the reminder for every upcoming match of a favorite team (muted teams are skipped). */
    fun sync(c: Context, ms: List<Match>) {
        if (!S.autoFav(c)) return
        ms.filter { wanted(c, it.homeId, it.awayId) && it.kickoff.time > System.currentTimeMillis() && !Reminders.isSet(c, it.id) }
            .forEach { Reminders.set(c, it, true) }
    }
}
