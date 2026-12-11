package com.a7.sports

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.app.PendingIntent
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Free replacement for server push: Android runs this about every 15 minutes, even when the app is closed. Alerts are not instant. */
object Alerts {
    fun schedule(c: Context) {
        val wm = WorkManager.getInstance(c)
        // 15 minutes is the shortest interval Android allows. The work only runs while the phone has a connection,
        // so it does not wake up to fail on a dead network and then wait another quarter of an hour.
        val req = PeriodicWorkRequestBuilder<AlertWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        if (S.alerts(c)) wm.enqueueUniquePeriodicWork("a7alerts", ExistingPeriodicWorkPolicy.KEEP, req)
        else wm.cancelUniqueWork("a7alerts")
    }
}

class AlertWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val c = S.wrap(applicationContext)
        if (!S.alerts(c)) return Result.success()
        Net.init(c)
        Fd.resolve(c)
        val ms = try { Api.matchesFresh() } catch (e: Exception) { return Result.success() }
        // Data saver: keep the one call the alerts are built from, drop the two that are only extra detail.
        val saver = S.saver(c)
        // The Arabic event feed names the scorer, so a goal alert can say who scored and when.
        if (!saver) try { S365.refresh(force = true) } catch (e: Exception) { }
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
            val scorer = if (title == c.getString(R.string.alert_goal)) S365.lastGoal(m)?.let { g ->
                (g.minute + " " + g.player).trim().ifBlank { null }
            } else null
            Reminders.alert(
                c, (m.id % 1_000_000).toInt() + 5,
                title + "  " + h + " " + (m.homeScore ?: 0) + " - " + (m.awayScore ?: 0) + " " + a + (scorer?.let { " - $it" } ?: ""),
                compLabel(m, ar)
            )
        }
        if (!saver) try { newsAlerts(c, favs) } catch (e: Exception) { }
        NextMatchWidget.refresh(c)
        return Result.success()
    }
}

/**
 * Alerts for new headlines that name a followed team. The first run only records the headlines already in the feeds,
 * so the member does not get a burst of old news. Up to 300 links are remembered on the device.
 */
private suspend fun newsAlerts(c: Context, favs: Set<Int>) {
    if (favs.isEmpty()) return
    val pr = Reminders.prefs(c)
    // Scores are checked every 15 minutes, but the feeds are only read every 90 minutes so the phone does not spend
    // data on headlines that rarely change.
    val now = System.currentTimeMillis()
    if (now - pr.getLong("news_checked", 0L) < 90 * 60_000L) return
    val names = favs.flatMap { id -> val n = Favs.name(c, id); if (n.isBlank()) emptyList<String>() else listOf(n, Names.team(n, true)) }
    if (names.isEmpty()) return
    val feeds = FEEDS + listOfNotNull(S.feedUrl(c).takeIf { it.isNotBlank() }?.let { Feed(c.getString(R.string.custom_feed_name), it, false) })
    val items: List<NewsItem> = try { loadNews(feeds) } catch (e: Exception) { return }
    if (items.isEmpty()) return
    val first = !pr.contains("news_seen")
    val seen = (pr.getString("news_seen", "") ?: "").split("\n").filter { it.isNotBlank() }
    val fresh = items.filter { it.link !in seen }
    if (!first) {
        fresh.filter { mentionsTeam(it.title, names) }.take(3).forEach { n ->
            Reminders.alert(c, (n.link.hashCode() and 0x3fffffff) % 1_000_000 + 3_000_000, c.getString(R.string.news_alert_title), n.title)
        }
    }
    pr.edit().putLong("news_checked", now).putString("news_seen", (seen + fresh.map { it.link }).takeLast(300).joinToString("\n")).apply()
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
            // A followed team's match comes first, then the next match after it, so the widget carries two lines.
            val first = cand.firstOrNull { it.homeId in favs || it.awayId in favs } ?: cand.firstOrNull()
            val second = cand.firstOrNull { it.id != first?.id }
            val rv = RemoteViews(c.packageName, R.layout.widget_next)
            if (first != null) {
                val live = first.status == "IN_PLAY" || first.status == "PAUSED"
                rv.setTextViewText(R.id.w_head, "A7 SPORTS  " + compLabel(first, ar))
                rv.setTextViewText(R.id.w_title, Names.team(first.home, ar) + (if (first.homeScore != null) " ${first.homeScore} - ${first.awayScore} " else " - ") + Names.team(first.away, ar))
                rv.setTextViewText(R.id.w_sub, if (live) c.getString(R.string.status_live) else S.df(c, "EEE d/M HH:mm").format(first.kickoff))
                if (second != null) {
                    rv.setViewVisibility(R.id.w_second, View.VISIBLE)
                    rv.setTextViewText(R.id.w_title2, Names.team(second.home, ar) + (if (second.homeScore != null) " ${second.homeScore} - ${second.awayScore} " else " - ") + Names.team(second.away, ar))
                    rv.setTextViewText(R.id.w_sub2, compLabel(second, ar) + "  " + S.df(c, "EEE d/M HH:mm").format(second.kickoff))
                } else rv.setViewVisibility(R.id.w_second, View.GONE)
            } else {
                val offline = !isOnline(c)
                rv.setTextViewText(R.id.w_head, "A7 SPORTS")
                rv.setTextViewText(R.id.w_title, c.getString(if (offline) R.string.offline_title else R.string.no_matches))
                rv.setTextViewText(R.id.w_sub, c.getString(if (offline) R.string.widget_offline_note else R.string.widget_empty_note))
            }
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
