package com.a7.sports

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.app.PendingIntent
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Free replacement for server push: Android runs this about every 15 minutes, even when the app is closed. Alerts are not instant. */
object Alerts {
    fun schedule(c: Context) {
        val wm = WorkManager.getInstance(c)
        if (S.alerts(c)) wm.enqueueUniquePeriodicWork("a7alerts", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<AlertWorker>(15, TimeUnit.MINUTES).build())
        else wm.cancelUniqueWork("a7alerts")
    }
}

class AlertWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val c = S.wrap(applicationContext)
        if (!S.alerts(c)) return Result.success()
        Net.init(c)
        val ms = try { Api.matchesFresh() } catch (e: Exception) { return Result.success() }
        val favs = Favs.get(c)
        val ar = c.resources.configuration.locales[0].language == "ar"
        val pr = Reminders.prefs(c)
        for (m in ms) {
            val cur = "${m.status}:${m.homeScore}:${m.awayScore}"
            val key = "snap${m.id}"
            val prev = pr.getString(key, null)
            pr.edit().putString(key, cur).apply()
            if (prev == null || prev == cur) continue
            if (m.homeId !in favs && m.awayId !in favs) continue
            if (!Favs.wanted(c, m.homeId, m.awayId)) continue
            val h = Names.team(m.home, ar); val a = Names.team(m.away, ar)
            val ps = prev.split(":")
            val live = m.status == "IN_PLAY" || m.status == "PAUSED"
            val title = when {
                m.status == "FINISHED" && ps[0] != "FINISHED" -> c.getString(R.string.alert_ft)
                live && (ps[0] == "TIMED" || ps[0] == "SCHEDULED") && m.homeScore == 0 && m.awayScore == 0 -> c.getString(R.string.alert_start)
                ps.getOrNull(1) != "${m.homeScore}" || ps.getOrNull(2) != "${m.awayScore}" -> c.getString(R.string.alert_goal)
                else -> null
            } ?: continue
            Reminders.alert(c, (m.id % 1_000_000).toInt() + 5, title + "  " + h + " " + (m.homeScore ?: 0) + " - " + (m.awayScore ?: 0) + " " + a, compLabel(m, ar))
        }
        NextMatchWidget.refresh(c)
        return Result.success()
    }
}

class NextMatchWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, mgr: AppWidgetManager, ids: IntArray) {
        Net.init(c)
        ids.forEach { mgr.updateAppWidget(it, views(c)) }
    }
    companion object {
        fun views(c0: Context): RemoteViews {
            val c = S.wrap(c0)
            val ar = c.resources.configuration.locales[0].language == "ar"
            val all = (Api.matchesCached() ?: emptyList()).sortedBy { it.kickoff }
            val favs = Favs.get(c)
            val now = System.currentTimeMillis()
            val cand = all.filter { it.kickoff.time > now - 2 * 3600_000L }
            val m = cand.firstOrNull { it.homeId in favs || it.awayId in favs } ?: cand.firstOrNull()
            val rv = RemoteViews(c.packageName, R.layout.widget_next)
            if (m != null) {
                val live = m.status == "IN_PLAY" || m.status == "PAUSED"
                rv.setTextViewText(R.id.w_head, "A7 SPORTS  " + compLabel(m, ar))
                rv.setTextViewText(R.id.w_title, Names.team(m.home, ar) + (if (m.homeScore != null) " ${m.homeScore} - ${m.awayScore} " else " - ") + Names.team(m.away, ar))
                rv.setTextViewText(R.id.w_sub, if (live) "LIVE" else S.df(c, "EEE d/M HH:mm").format(m.kickoff))
            } else rv.setTextViewText(R.id.w_title, c.getString(R.string.no_matches))
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.w_root, pi)
            return rv
        }
        fun refresh(c: Context) {
            val mgr = AppWidgetManager.getInstance(c)
            val ids = mgr.getAppWidgetIds(ComponentName(c, NextMatchWidget::class.java))
            ids.forEach { mgr.updateAppWidget(it, views(c)) }
        }
    }
}
